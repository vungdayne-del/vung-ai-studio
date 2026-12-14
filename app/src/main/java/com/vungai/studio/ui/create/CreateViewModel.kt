package com.vungai.studio.ui.create

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vungai.studio.data.MediaStorage
import com.vungai.studio.data.OutOfSpaceException
import com.vungai.studio.data.SettingsRepository
import com.vungai.studio.data.db.AppDatabase
import com.vungai.studio.data.db.MediaEntity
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
import java.io.File
import java.io.IOException

class CreateViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = SettingsRepository(app)
    private val dao = AppDatabase.get(app).mediaDao()
    private val storage = MediaStorage(app)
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

    init {
        viewModelScope.launch { _config.value = repo.config.first() }
        viewModelScope.launch {
            val restored = withContext(Dispatchers.IO) {
                dao.getAll()
                    .filter { File(it.path).exists() }
                    .map { MediaItem(path = it.path, isVideo = it.isVideo, id = it.id) }
            }
            // Chỉ khôi phục nếu người dùng chưa kịp thêm gì trong lúc đang tải.
            _media.update { current -> if (current.isEmpty()) restored else current }
            refreshUsage()
        }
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
                dao.replaceAll(
                    snapshot.mapIndexed { i, m -> MediaEntity(m.id, m.path, m.isVideo, i) },
                )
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
            if (from < 0 || to !in list.indices) {
                list
            } else {
                list.toMutableList().apply { add(to, removeAt(from)) }
            }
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

    /**
     * Giai đoạn 2: chỉ kiểm tra dữ liệu đầu vào. Việc gửi yêu cầu tới nhà cung cấp AI
     * thuộc Giai đoạn 3, nên ở đây không giả lập trạng thái thành công.
     */
    fun onCreateVideoClicked() {
        if (_importing.value) {
            showMessage("Đang sao chép tài liệu, hãy chờ giây lát.")
            return
        }
        if (_media.value.isEmpty()) {
            showMessage("Hãy thêm ít nhất một ảnh hoặc video trước khi tạo.")
            return
        }
        showMessage("Chưa thể tạo video: chưa kết nối nhà cung cấp AI (Giai đoạn 3). Không có yêu cầu nào được gửi đi.")
    }
}
