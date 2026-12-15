package com.vungai.studio.data.ai

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URLEncoder

enum class ProviderId(val label: String, val keyHint: String) {
    GEMINI("Gemini (Google)", "Khóa API từ Google AI Studio"),
    OPENAI("OpenAI", "Khóa API từ platform.openai.com"),
    ELEVENLABS("ElevenLabs", "Khóa API từ elevenlabs.io"),
    PEXELS("Pexels (tìm ảnh)", "Khóa API từ pexels.com/api"),
}

/** Tên mô hình có thể sửa trong Cấu hình, vì nhà cung cấp đổi/ngừng mô hình theo thời gian. */
enum class ModelSlot(val provider: ProviderId, val label: String, val default: String) {
    GEMINI_TEXT(ProviderId.GEMINI, "Mô hình viết kịch bản", "gemini-2.0-flash"),
    OPENAI_TEXT(ProviderId.OPENAI, "Mô hình viết kịch bản", "gpt-4o-mini"),
    OPENAI_TTS(ProviderId.OPENAI, "Mô hình giọng đọc", "gpt-4o-mini-tts"),
    ELEVEN_TTS(ProviderId.ELEVENLABS, "Mô hình giọng đọc", "eleven_multilingual_v2"),
}

data class Voice(val id: String, val name: String)

data class ImageResult(val id: String, val thumbUrl: String, val imageUrl: String, val author: String)

object GeminiClient {
    private const val BASE = "https://generativelanguage.googleapis.com/v1beta"

    fun generate(key: String, model: String, prompt: String): String {
        val body = JSONObject().put(
            "contents",
            JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))),
        )
        val resp = JSONObject(
            String(Http.request("POST", "$BASE/models/$model:generateContent", mapOf("x-goog-api-key" to key), body.toString()), Charsets.UTF_8),
        )
        val parts = resp.optJSONArray("candidates")?.optJSONObject(0)
            ?.optJSONObject("content")?.optJSONArray("parts")
            ?: throw IOException("Gemini không trả về nội dung (có thể bị bộ lọc an toàn chặn).")
        return buildString {
            for (i in 0 until parts.length()) append(parts.getJSONObject(i).optString("text"))
        }.trim()
    }

    fun test(key: String) {
        Http.request("GET", "$BASE/models?pageSize=1", mapOf("x-goog-api-key" to key))
    }
}

object OpenAiClient {
    private const val BASE = "https://api.openai.com/v1"

    /** OpenAI không có API liệt kê giọng; đây là danh sách giọng đọc chuẩn của dịch vụ. */
    val voices = listOf("alloy", "ash", "ballad", "coral", "echo", "fable", "nova", "onyx", "sage", "shimmer")
        .map { Voice(it, it) }

    private fun auth(key: String) = mapOf("Authorization" to "Bearer $key")

    fun generate(key: String, model: String, prompt: String): String {
        val body = JSONObject()
            .put("model", model)
            .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt)))
        val resp = JSONObject(String(Http.request("POST", "$BASE/chat/completions", auth(key), body.toString()), Charsets.UTF_8))
        return resp.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content")?.trim()
            ?.takeIf { it.isNotEmpty() } ?: throw IOException("OpenAI không trả về nội dung.")
    }

    fun synthesize(key: String, model: String, voice: String, text: String, speed: Float): ByteArray {
        val body = JSONObject()
            .put("model", model)
            .put("input", text)
            .put("voice", voice)
            .put("response_format", "mp3")
            .put("speed", speed.coerceIn(0.25f, 4.0f).toDouble())
        return Http.request("POST", "$BASE/audio/speech", auth(key), body.toString(), readTimeoutMs = 180_000)
    }

    fun test(key: String) {
        Http.request("GET", "$BASE/models", auth(key))
    }
}

object ElevenLabsClient {
    private const val BASE = "https://api.elevenlabs.io/v1"

    private fun auth(key: String) = mapOf("xi-api-key" to key)

    fun voices(key: String): List<Voice> {
        val resp = JSONObject(String(Http.request("GET", "$BASE/voices", auth(key)), Charsets.UTF_8))
        val arr = resp.optJSONArray("voices") ?: return emptyList()
        return (0 until arr.length()).map {
            val v = arr.getJSONObject(it)
            Voice(v.getString("voice_id"), v.optString("name", v.getString("voice_id")))
        }
    }

    fun synthesize(key: String, model: String, voiceId: String, text: String, speed: Float): ByteArray {
        val body = JSONObject()
            .put("text", text)
            .put("model_id", model)
            .put("voice_settings", JSONObject().put("speed", speed.coerceIn(0.7f, 1.2f).toDouble()))
        return Http.request(
            "POST", "$BASE/text-to-speech/$voiceId?output_format=mp3_44100_128",
            auth(key), body.toString(), readTimeoutMs = 180_000,
        )
    }

    fun test(key: String) {
        voices(key)
    }
}

object PexelsClient {
    private const val BASE = "https://api.pexels.com/v1"

    fun search(key: String, query: String, perPage: Int = 18): List<ImageResult> {
        val q = URLEncoder.encode(query, "UTF-8")
        val resp = JSONObject(
            String(Http.request("GET", "$BASE/search?query=$q&per_page=$perPage", mapOf("Authorization" to key)), Charsets.UTF_8),
        )
        val arr = resp.optJSONArray("photos") ?: return emptyList()
        return (0 until arr.length()).map {
            val p = arr.getJSONObject(it)
            val src = p.getJSONObject("src")
            ImageResult(
                id = p.get("id").toString(),
                thumbUrl = src.getString("medium"),
                imageUrl = src.getString("large"),
                author = p.optString("photographer"),
            )
        }
    }

    fun test(key: String) {
        search(key, "space", perPage = 1)
    }
}

/** Điểm vào duy nhất: thêm nhà cung cấp mới chỉ cần thêm nhánh ở đây. */
object AiGateway {
    fun generateText(p: ProviderId, key: String, model: String, prompt: String): String = when (p) {
        ProviderId.GEMINI -> GeminiClient.generate(key, model, prompt)
        ProviderId.OPENAI -> OpenAiClient.generate(key, model, prompt)
        else -> throw IOException("${p.label} không hỗ trợ viết kịch bản.")
    }

    fun listVoices(p: ProviderId, key: String): List<Voice> = when (p) {
        ProviderId.ELEVENLABS -> ElevenLabsClient.voices(key)
        ProviderId.OPENAI -> OpenAiClient.voices
        else -> throw IOException("${p.label} không hỗ trợ giọng đọc.")
    }

    /** Tự chia văn bản dài thành nhiều đoạn rồi nối các tệp MP3 lại. */
    fun synthesize(p: ProviderId, key: String, model: String, voiceId: String, text: String, speed: Float): ByteArray {
        val out = ByteArrayOutputStream()
        for (chunk in splitText(text, 3500)) {
            val bytes = when (p) {
                ProviderId.ELEVENLABS -> ElevenLabsClient.synthesize(key, model, voiceId, chunk, speed)
                ProviderId.OPENAI -> OpenAiClient.synthesize(key, model, voiceId, chunk, speed)
                else -> throw IOException("${p.label} không hỗ trợ giọng đọc.")
            }
            out.write(bytes)
        }
        return out.toByteArray()
    }

    fun test(p: ProviderId, key: String) = when (p) {
        ProviderId.GEMINI -> GeminiClient.test(key)
        ProviderId.OPENAI -> OpenAiClient.test(key)
        ProviderId.ELEVENLABS -> ElevenLabsClient.test(key)
        ProviderId.PEXELS -> PexelsClient.test(key)
    }

    fun splitText(text: String, max: Int): List<String> {
        val chunks = mutableListOf<String>()
        val current = StringBuilder()
        for (para in text.split(Regex("\n\\s*\n"))) {
            val p = para.trim()
            if (p.isEmpty()) continue
            if (current.isNotEmpty() && current.length + p.length + 2 > max) {
                chunks += current.toString()
                current.clear()
            }
            if (p.length > max) {
                // Đoạn quá dài: cắt theo câu.
                for (sentence in p.split(Regex("(?<=[.!?。])\\s+"))) {
                    if (current.isNotEmpty() && current.length + sentence.length + 1 > max) {
                        chunks += current.toString()
                        current.clear()
                    }
                    current.append(sentence.take(max)).append(' ')
                }
            } else {
                if (current.isNotEmpty()) current.append("\n\n")
                current.append(p)
            }
        }
        if (current.isNotBlank()) chunks += current.toString().trim()
        return chunks
    }
}

object ScriptPrompt {
    fun build(topic: String, languageName: String, seconds: Int, template: String, voiceStyle: String): String {
        val words = (seconds * 2.5).toInt().coerceAtLeast(30)
        return """
            Bạn là biên kịch video khoa học. Viết LỜI THUYẾT MINH bằng $languageName cho một video dài khoảng $seconds giây (khoảng $words từ).
            Chủ đề / mô tả: $topic
            Phong cách video: $template. Giọng điệu: $voiceStyle.
            Quy tắc:
            - Chỉ trả về lời thuyết minh thuần văn bản, chia thành các đoạn ngắn (mỗi đoạn một cảnh), cách nhau một dòng trống.
            - Không dùng markdown, không tiêu đề, không chỉ dẫn hình ảnh, không ghi chú trong ngoặc.
            - Mở đầu thu hút, kết thúc gọn.
            - Chỉ nêu những điều khoa học đã được xác lập. Không bịa số liệu, không bịa trích dẫn hay nguồn. Nếu là giả thuyết, nói rõ đó là giả thuyết.
        """.trimIndent()
    }

    fun keywords(description: String): String =
        "Từ mô tả sau, hãy đưa ra MỘT cụm từ khóa tìm ảnh bằng tiếng Anh (2-4 từ), chỉ trả về cụm từ đó, không giải thích.\nMô tả: $description"
}
