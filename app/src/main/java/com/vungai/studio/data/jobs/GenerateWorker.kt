package com.vungai.studio.data.jobs

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.vungai.studio.data.ai.AiGateway
import com.vungai.studio.data.ai.AiSettings
import com.vungai.studio.data.ai.Http
import com.vungai.studio.data.ai.ProviderId
import com.vungai.studio.data.ai.ScriptPrompt
import com.vungai.studio.model.AspectOption
import com.vungai.studio.model.QualityOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File

/**
 * Quy trình thật, từng bước: (1) kịch bản bằng AI hoặc dùng văn bản của người dùng,
 * (2) giọng đọc qua API, (3) ghép video trên máy. Mỗi bước lưu kết quả để có thể tiếp tục nếu bị gián đoạn.
 */
class GenerateWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    private val progressScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val dao get() = JobDatabase.get(applicationContext).jobDao()

    /** Cập nhật trừ khi người dùng đã hủy, để một bước chạy muộn không ghi đè trạng thái "Đã hủy". */
    private suspend fun update(id: String, f: (JobEntity) -> JobEntity) {
        val cur = dao.get(id) ?: return
        if (cur.status == JobStatus.CANCELED) return
        dao.upsert(f(cur))
    }

    override suspend fun doWork(): Result {
        val id = inputData.getString("jobId") ?: return Result.failure()
        if (dao.get(id) == null) return Result.failure()
        return try {
            run(id)
            Result.success()
        } catch (e: CancellationException) {
            withContext(NonCancellable) {
                dao.get(id)?.let { dao.upsert(it.copy(status = JobStatus.CANCELED, stage = "Đã hủy")) }
            }
            throw e
        } catch (e: Throwable) {
            withContext(NonCancellable) {
                update(id) { it.copy(status = JobStatus.FAILED, stage = "Thất bại", error = Http.friendly(e)) }
            }
            Result.failure()
        }
    }

    private suspend fun run(id: String) {
        val settings = AiSettings.get(applicationContext)
        update(id) { it.copy(status = JobStatus.RUNNING, error = "", stage = "Bắt đầu", progress = 0) }

        // 1. Kịch bản
        var job = dao.get(id)!!
        if (job.scriptText.isBlank()) {
            if (job.useOwnScript) {
                job = job.copy(scriptText = job.topic.trim())
            } else {
                update(id) { it.copy(stage = "Đang viết kịch bản bằng AI", progress = 5) }
                val provider = ProviderId.valueOf(job.scriptProvider)
                val key = settings.apiKey(provider) ?: error("Thiếu khóa API của ${provider.label}.")
                val prompt = ScriptPrompt.build(
                    job.topic, com.vungai.studio.model.LanguageOption.valueOf(job.language).label,
                    job.seconds, job.template, job.voiceStyle,
                )
                val text = withContext(Dispatchers.IO) {
                    AiGateway.generateText(provider, key, settings.textModelFor(provider), prompt)
                }
                job = job.copy(scriptText = text)
            }
            update(id) { job.copy(stage = "Đã có kịch bản", progress = 20) }
        }

        // 2. Giọng đọc
        job = dao.get(id)!!
        val audioFile = File(applicationContext.filesDir, "audio/$id.mp3")
        if (!audioFile.exists() || audioFile.length() == 0L) {
            update(id) { it.copy(stage = "Đang tạo giọng đọc", progress = 25) }
            val provider = ProviderId.valueOf(job.ttsProvider)
            val key = settings.apiKey(provider) ?: error("Thiếu khóa API của ${provider.label}.")
            val bytes = withContext(Dispatchers.IO) {
                AiGateway.synthesize(provider, key, settings.ttsModelFor(provider), job.voiceId, job.scriptText, job.speed)
            }
            withContext(Dispatchers.IO) {
                audioFile.parentFile?.mkdirs()
                audioFile.writeBytes(bytes)
            }
        }
        update(id) { it.copy(audioPath = audioFile.absolutePath, stage = "Đã có giọng đọc", progress = 45) }

        // 3. Ghép video
        job = dao.get(id)!!
        val arr = JSONArray(job.mediaJson)
        val scenes = (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Scene(o.getString("path"), o.getBoolean("isVideo"))
        }.filter { File(it.path).exists() }
        require(scenes.isNotEmpty()) { "Các ảnh/video của dự án không còn trên máy." }

        val (w, h) = VideoComposer.dimensions(AspectOption.valueOf(job.aspect), QualityOption.valueOf(job.quality))
        val out = File(applicationContext.filesDir, "videos/$id.mp4")
        update(id) { it.copy(stage = "Đang ghép video (${w}x$h)", progress = 50) }
        VideoComposer.compose(applicationContext, scenes, audioFile, out, w, h) { p ->
            // Lưu tiến trình, giới hạn tần suất ghi bằng cách chỉ ghi khi đổi theo bước 5%.
            val mapped = 50 + p / 2
            if (mapped % 5 == 0) {
                progressScope.launch { update(id) { it.copy(progress = mapped) } }
            }
        }
        update(id) {
            it.copy(
                status = JobStatus.SUCCEEDED, stage = "Hoàn tất", progress = 100,
                outputPath = out.absolutePath, error = "",
            )
        }
    }
}
