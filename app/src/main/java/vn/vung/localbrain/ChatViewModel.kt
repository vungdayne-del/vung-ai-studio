package vn.vung.localbrain

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDb.get(app).messages()
    private val engine: ModelEngine = NoModelEngine
    private val chatId = MutableStateFlow(0L) // 0 = đang tải
    private var job: Job? = null

    val modelReady get() = engine.isReady
    val partial = MutableStateFlow<String?>(null)
    val messages = chatId.flatMapLatest { dao.observe(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init { viewModelScope.launch { chatId.value = dao.latestChat() ?: 1L } }

    fun newChat() {
        stop()
        if (messages.value.isNotEmpty()) chatId.value = System.currentTimeMillis()
    }

    fun send(text: String): Boolean {
        val id = chatId.value
        if (id == 0L || text.isBlank() || job?.isActive == true) return false
        job = viewModelScope.launch {
            dao.insert(Message(chatId = id, fromUser = true, text = text.trim()))
            if (!engine.isReady) return@launch // không tạo câu trả lời giả
            val reply = StringBuilder()
            try {
                engine.generate(dao.observe(id).first()).collect {
                    partial.value = reply.append(it).toString()
                }
            } finally {
                partial.value = null
                if (reply.isNotEmpty()) kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                    dao.insert(Message(chatId = id, fromUser = false, text = reply.toString()))
                }
            }
        }
        return true
    }

    fun stop() { job?.cancel() }
}
