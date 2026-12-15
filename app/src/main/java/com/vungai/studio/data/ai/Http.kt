package com.vungai.studio.data.ai

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class HttpException(val code: Int, message: String) : IOException(message)

/** Máy khách HTTP tối giản, không thêm thư viện ngoài. Không ghi khóa API vào nhật ký hay thông báo lỗi. */
object Http {
    fun request(
        method: String,
        url: String,
        headers: Map<String, String> = emptyMap(),
        jsonBody: String? = null,
        readTimeoutMs: Int = 90_000,
    ): ByteArray {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
            conn.connectTimeout = 15_000
            conn.readTimeout = readTimeoutMs
            headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            if (jsonBody != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val bytes = stream?.use { it.readBytes() } ?: ByteArray(0)
            if (code !in 200..299) {
                throw HttpException(code, "HTTP $code: ${String(bytes, Charsets.UTF_8).take(300)}")
            }
            return bytes
        } finally {
            conn.disconnect()
        }
    }

    /** Biến lỗi kỹ thuật thành câu tiếng Việt dễ hiểu. */
    fun friendly(e: Throwable): String = when {
        e is HttpException && (e.code == 401 || e.code == 403) ->
            "Khóa API không hợp lệ hoặc không có quyền (HTTP ${e.code})."
        e is HttpException && e.code == 429 ->
            "Đã vượt giới hạn hoặc hết hạn mức của nhà cung cấp (HTTP 429)."
        e is HttpException && e.code == 404 ->
            "Không tìm thấy mô hình hoặc điểm cuối API (HTTP 404). Hãy kiểm tra tên mô hình."
        e is HttpException -> e.message ?: "Lỗi HTTP ${e.code}"
        e is java.net.UnknownHostException || e is java.net.SocketTimeoutException ->
            "Không kết nối được mạng hoặc máy chủ phản hồi quá chậm."
        else -> e.message ?: e.javaClass.simpleName
    }
}
