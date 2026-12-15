package com.vungai.studio.ui.create

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vungai.studio.data.MediaStorage
import com.vungai.studio.data.OutOfSpaceException
import com.vungai.studio.data.SettingsRepository
import com.vungai.studio.data.ai.AiGateway
import com.vungai.studio.data.ai.AiSettings
import com.vungai.studio.data.ai.Http
import com.vungai.studio.data.ai.ImageResult
import com.vungai.studio.data.ai.PexelsClient
import com.vungai.studio.data.ai.ProviderId
import com.vungai.studio.data.ai.ScriptPrompt
import com.vungai.studio.data.db.AppDatabase
import com.vungai.studio.data.db.MediaEntity
import com.vungai.studio.data.jobs.JobEntity
import com.vungai.studio.data.jobs.JobRepository
import com.vungai.studio.data.jobs.JobStatus
import com.vungai.studio.model.MediaItem
import com.vungai.studio.model.VideoConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.UUID

data class SearchState(
    val loading: Boolean = false,
    val results: List<ImageResult> = emptyList(),
    val error: String? = null,
    val note: String? = null,
)

/** Yêu cầu đã qua kiểm tra, đang chờ người dùng xác nhận chi phí. */
data class PendingJob(val summary: String, val entity: JobEntity)

class CreateViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = SettingsRepository(app)
    private val dao = AppDatabase.get(app).mediaDao()
    private val storage = MediaStorage(app)
    private val ai = AiSettings.get(app)
    private val jobs = JobRepository(app)
    private val saveLock = Mutex()

    private val _config = MutableStateFlow(VideoConfig())
    val config: StateFlow<VideoConfig> = _config.asStateFlow()

    private val _media = MutableStateFlow<List<MediaItem>>(emptyList())
    val media: StateFlow<List<MediaItem>> = _media.asStateFlow()

    private val _importing = MutableStateFlow(false)
    val importing: StateFlow<Boolean> = _importing.asStateFlow()

    private val _usedBytes = MutableStateFlow(0L)
    val usedBytes: StateFlow<Long> = _usedBytes.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _topic = MutableStateFlow("")
    val topic: StateFlow<String> = _topic.asStateFlow()

    private val _useOwnScript = MutableStateFlow(false)
    val useOwnScript: StateFlow<Boolean> = _useOwnScript.asStateFlow()

    private val _search = MutableStateFlow(SearchState())
    val search: StateFlow<SearchState> = _search.asStateFlow()

    private val _pending = MutableStateFlow<PendingJob?>(null)
    val pending: StateFlow<PendingJob?> = _pending.asStateFlow()

    init {
        viewModelScope.launch { _config.value = repo.config.first() }
        viewModelScope.launch {
            val restored = withContext(Dispatchers.IO) {
                dao.getAll()
                    .filter { File(it.path).exists() }
                    .map { MediaItem(path = it.path, isVideo = it.isVideo, id = it.id) }
            }
            _media.update { current -> if (current.isEmpty()) restored else current }
            refreshUsage()
        }
    }

    fun setTopic(v: String) {
        _topic.value = v
    }

    fun setUseOwnScript(v: Boolean) {
        _useOwnScript.value = v
    }

    fun updateConfig(transform: (VideoConfig) -> VideoConfig) {
        _config.update(transform)
        val snapshot = _config.value
        viewModelScope.launch { repo.save(snapshot) }
    }

    private fun persist() {
        val snapshot = _media.value
        viewModelScope.launch(Dispatchers.IO) {
            saveLock.withLock {
                dao.replaceAll(snapshot.mapIndexed { i, m -> MediaEntity(m.id, m.path, m.isVideo, i) })
            }
        }
    }

    private suspend fun refreshUsage() {
        _usedBytes.value = withContext(Dispatchers.IO) { storage.usedBytes() }
    }

    fun addMedia(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _importing.value = true
            var failed = 0
            var outOfSpace = false
            val added = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri ->
                    try {
                        val (file, isVideo) = storage.import(uri)
                        MediaItem(path = file.absolutePath, isVideo = isVideo)
                    } catch (e: OutOfSpaceException) {
                        outOfSpace = true
                        null
                    } catch (e: IOException) {
                        failed++
                        null
                    }
                }
            }
            _media.update { it + added }
            persist()
            refreshUsage()
            _importing.value = false
            when {
                outOfSpace -> showMessage("Hết bộ nhớ trống: một số tệp chưa được thêm. Hãy giải phóng dung lượng rồi thử lại.")
                failed > 0 -> showMessage("Không đọc được $failed tệp đã chọn.")
            }
        }
    }

    // ---- Tìm ảnh trên Internet (Pexels) ----

    fun searchImages(query: String) {
        val q = query.trim()
        if (q.isEmpty()) {
            _search.value = SearchState(error = "Hãy nhập từ khóa hoặc mô tả.")
            return
        }
        val key = ai.apiKey(ProviderId.PEXELS)
        if (key == null) {
            _search.value = SearchState(error = "Chưa có khóa Pexels. Thêm ở tab Cấu hình.")
            return
        }
        viewModelScope.launch {
            _search.value = SearchState(loading = true)
            _search.value = try {
                val res = withContext(Dispatchers.IO) { PexelsClient.search(key, q) }
                SearchState(results = res, note = if (res.isEmpty()) "Không có kết quả." else null)
            } catch (e: Exception) {
                SearchState(error = Http.friendly(e))
            }
        }
    }

    /** Nhờ AI chuyển mô tả thành từ khóa tìm ảnh rồi tìm trên Pexels. Gọi một lần API văn bản. */
    fun aiSearchImages(description: String) {
        val d = description.trim()
        if (d.isEmpty()) {
            _search.value = SearchState(error = "Hãy nhập mô tả để AI gợi ý từ khóa.")
            return
        }
        val provider = ai.scriptProvider
        val key = ai.apiKey(provider)
        if (key == null) {
            _search.value = SearchState(error = "Chưa có khóa ${provider.label}. Thêm ở tab Cấu hình.")
            return
        }
        viewModelScope.launch {
            _search.value = SearchState(loading = true)
            try {
                val kw = withContext(Dispatchers.IO) {
                    AiGateway.generateText(provider, key, ai.textModelFor(provider), ScriptPrompt.keywords(d))
                }.lineSequence().first().trim().trim('"').take(80)
                searchImages(kw)
                _search.update { it.copy(note = "Từ khóa do AI gợi ý: $kw") }
            } catch (e: Exception) {
                _search.value = SearchState(error = Http.friendly(e))
            }
        }
    }

    fun addRemoteImage(r: ImageResult) {
        viewModelScope.launch {
            try {
                _importing.value = true
                val file = withContext(Dispatchers.IO) { storage.saveBytes(Http.request("GET", r.imageUrl), "jpg") }
                _media.update { it + MediaItem(path = file.absolutePath, isVideo = false) }
                persist()
                refreshUsage()
                showMessage("Đã thêm ảnh của ${r.author.ifBlank { "Pexels" }} (Pexels).")
            } catch (e: OutOfSpaceException) {
                showMessage("Hết bộ nhớ trống, chưa thêm được ảnh.")
            } catch (e: Exception) {
                showMessage("Không tải được ảnh: ${Http.friendly(e)}")
            } finally {
                _importing.value = false
            }
        }
    }

    // ---- Quản lý tài liệu ----

    private fun deleteFiles(items: List<MediaItem>) {
        viewModelScope.launch(Dispatchers.IO) {
            items.forEach { storage.delete(it.path) }
            refreshUsage()
        }
    }

    fun removeMedia(id: String) {
        val removed = _media.value.filter { it.id == id }
        _media.update { list -> list.filterNot { it.id == id } }
        persist()
        deleteFiles(removed)
    }

    fun move(id: String, delta: Int) {
        _media.update { list ->
            val from = list.indexOfFirst { it.id == id }
            val to = from + delta
            if (from < 0 || to !in list.indices) list else list.toMutableList().apply { add(to, removeAt(from)) }
        }
        persist()
    }

    fun reverse() {
        _media.update { it.reversed() }
        persist()
    }

    fun clearMedia() {
        val removed = _media.value
        _media.value = emptyList()
        persist()
        deleteFiles(removed)
    }

    fun showMessage(text: String) {
        _message.value = text
    }

    fun consumeMessage() {
        _message.value = null
    }

    // ---- Nút TẠO VIDEO ----

    /** Kiểm tra đầu vào, cấu hình và dịch vụ AI; nếu hợp lệ thì chờ người dùng xác nhận chi phí. */
    fun onCreateVideoClicked() {
        val c = _config.value
        val text = _topic.value.trim()
        val own = _useOwnScript.value
        val tts = ai.ttsProvider
        val scriptP = ai.scriptProvider
        when {
            _importing.value -> return showMessage("Đang sao chép tài liệu, hãy chờ giây lát.")
            _media.value.isEmpty() -> return showMessage("Hãy thêm ít nhất một ảnh hoặc video trước khi tạo.")
            text.isEmpty() -> return showMessage(
                if (own) "Hãy nhập lời thuyết minh vào ô nội dung." else "Hãy nhập chủ đề hoặc mô tả cho video.",
            )
            !own && ai.apiKey(scriptP) == null -> return showMessage(
                "Chưa có khóa API ${scriptP.label} để viết kịch bản. Thêm ở tab Cấu hình, hoặc chọn \"Tôi đã có lời thuyết minh\".",
            )
            ai.apiKey(tts) == null -> return showMessage("Chưa có khóa API ${tts.label} cho giọng đọc. Thêm ở tab Cấu hình.")
            ai.voiceId(tts) == null -> return showMessage("Chưa chọn giọng đọc. Vào Cấu hình → Giọng đọc, tải danh sách và chọn một giọng.")
        }
        val mediaJson = JSONArray().apply {
            _media.value.forEach { put(JSONObject().put("path", it.path).put("isVideo", it.isVideo)) }
        }.toString()
        val job = JobEntity(
            id = UUID.randomUUID().toString(),
            createdAt = System.currentTimeMillis(),
            topic = text,
            useOwnScript = own,
            mediaJson = mediaJson,
            seconds = c.effectiveSeconds,
            quality = c.quality.name,
            aspect = c.aspect.name,
            language = c.language.name,
            template = c.template.label,
            voiceStyle = c.voice.label,
            speed = c.voiceSpeed,
            scriptProvider = scriptP.name,
            ttsProvider = tts.name,
            voiceId = ai.voiceId(tts)!!,
            status = JobStatus.QUEUED,
            stage = "Đang chờ",
            progress = 0,
            scriptText = "",
            audioPath = "",
            outputPath = "",
            error = "",
        )
        val calls = buildList {
            if (!own) add("${scriptP.label} (viết kịch bản)")
            add("${tts.label} (giọng đọc)")
        }.joinToString(" và ")
        _pending.value = PendingJob(
            "Sẽ gọi $calls bằng khóa API của bạn. Các dịch vụ này có thể tính phí theo tài khoản của bạn; " +
                "ứng dụng không biết mức giá thực tế. Hủy giữa chừng không đảm bảo hoàn phí các lời gọi đã gửi.",
            job,
        )
    }

    fun confirmPending() {
        val p = _pending.value ?: return
        _pending.value = null
        viewModelScope.launch {
            jobs.enqueue(p.entity)
            showMessage("Đã bắt đầu. Theo dõi tiến trình ở tab Lịch sử.")
        }
    }

    fun dismissPending() {
        _pending.value = null
    }
}
