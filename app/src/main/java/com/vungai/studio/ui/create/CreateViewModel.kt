package com.vungai.studio.ui.create

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vungai.studio.data.SettingsRepository
import com.vungai.studio.model.MediaItem
import com.vungai.studio.model.VideoConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CreateViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = SettingsRepository(app)

    private val _config = MutableStateFlow(VideoConfig())
    val config: StateFlow<VideoConfig> = _config.asStateFlow()

    private val _media = MutableStateFlow<List<MediaItem>>(emptyList())
    val media: StateFlow<List<MediaItem>> = _media.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    init {
        viewModelScope.launch { _config.value = repo.config.first() }
    }

    fun updateConfig(transform: (VideoConfig) -> VideoConfig) {
        _config.update(transform)
        val snapshot = _config.value
        viewModelScope.launch { repo.save(snapshot) }
    }

    fun addMedia(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val resolver = getApplication<Application>().contentResolver
        val items = uris.map { uri ->
            MediaItem(uri = uri, isVideo = resolver.getType(uri)?.startsWith("video/") == true)
        }
        _media.update { current ->
            val known = current.map { it.uri }.toSet()
            current + items.filter { it.uri !in known }
        }
    }

    fun removeMedia(id: String) = _media.update { list -> list.filterNot { it.id == id } }

    fun move(id: String, delta: Int) = _media.update { list ->
        val from = list.indexOfFirst { it.id == id }
        val to = from + delta
        if (from < 0 || to !in list.indices) {
            list
        } else {
            list.toMutableList().apply { add(to, removeAt(from)) }
        }
    }

    fun reverse() = _media.update { it.reversed() }

    fun clearMedia() = _media.update { emptyList() }

    fun showMessage(text: String) {
        _message.value = text
    }

    fun consumeMessage() {
        _message.value = null
    }

    /**
     * Giai đoạn 1: chỉ kiểm tra dữ liệu đầu vào. Việc gửi yêu cầu tới nhà cung cấp AI
     * thuộc Giai đoạn 3, nên ở đây không giả lập trạng thái thành công.
     */
    fun onCreateVideoClicked() {
        if (_media.value.isEmpty()) {
            showMessage("Hãy thêm ít nhất một ảnh hoặc video trước khi tạo.")
            return
        }
        showMessage("Chưa thể tạo video: chưa kết nối nhà cung cấp AI (Giai đoạn 3). Không có yêu cầu nào được gửi đi.")
    }
}
