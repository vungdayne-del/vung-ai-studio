package vn.vung.localbrain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/** Lớp trung gian cho llama.cpp (giai đoạn 2), sau này có thể thêm LiteRT-LM. */
interface ModelEngine {
    val isReady: Boolean
    /** Trả về từng token. Hủy coroutine đang thu thập để dừng sinh. */
    fun generate(history: List<Message>): Flow<String>
}

object NoModelEngine : ModelEngine {
    override val isReady = false
    override fun generate(history: List<Message>): Flow<String> = emptyFlow()
}
