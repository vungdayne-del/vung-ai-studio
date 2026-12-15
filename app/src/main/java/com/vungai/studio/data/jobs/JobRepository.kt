package com.vungai.studio.data.jobs

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.io.File

class JobRepository(private val context: Context) {
    private val dao = JobDatabase.get(context).jobDao()
    private val wm get() = WorkManager.getInstance(context)

    fun observeAll() = dao.observeAll()

    suspend fun enqueue(job: JobEntity) {
        dao.upsert(job)
        start(job.id)
    }

    private fun start(id: String) {
        val req = OneTimeWorkRequestBuilder<GenerateWorker>()
            .setInputData(workDataOf("jobId" to id))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        wm.enqueueUniqueWork("job_$id", ExistingWorkPolicy.REPLACE, req)
    }

    /** Hủy có hiệu lực ngay với tác vụ chưa chạy; với tác vụ đang gọi API, bước hiện tại sẽ dừng khi xong lời gọi. */
    suspend fun cancel(id: String) {
        wm.cancelUniqueWork("job_$id")
        dao.get(id)?.takeIf { JobStatus.isActive(it.status) }
            ?.let { dao.upsert(it.copy(status = JobStatus.CANCELED, stage = "Đã hủy")) }
    }

    /** Tạo lại: giữ kịch bản và giọng đọc đã có để không gọi (và tính phí) lại bước đã xong. */
    suspend fun retry(id: String) {
        val j = dao.get(id) ?: return
        dao.upsert(j.copy(status = JobStatus.QUEUED, stage = "Đang chờ", progress = 0, error = ""))
        start(id)
    }

    suspend fun delete(id: String) {
        cancel(id)
        dao.get(id)?.let { j ->
            File(j.outputPath).takeIf { j.outputPath.isNotBlank() }?.delete()
            File(j.audioPath).takeIf { j.audioPath.isNotBlank() }?.delete()
        }
        dao.delete(id)
    }

    companion object {
        /** Lưu bản sao vào thư viện của điện thoại. Trả về vị trí để báo cho người dùng, hoặc null nếu lỗi. */
        fun saveToGallery(context: Context, file: File): String? = runCatching {
            if (Build.VERSION.SDK_INT >= 29) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, "VungAI_${System.currentTimeMillis()}.mp4")
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/VungAIStudio")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching null
                resolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Movies/VungAIStudio"
            } else {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: return@runCatching null
                val target = File(dir, "VungAI_${System.currentTimeMillis()}.mp4")
                file.copyTo(target)
                target.absolutePath
            }
        }.getOrNull()
    }
}
