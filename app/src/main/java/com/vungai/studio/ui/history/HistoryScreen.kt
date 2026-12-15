package com.vungai.studio.ui.history

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vungai.studio.data.jobs.JobEntity
import com.vungai.studio.data.jobs.JobRepository
import com.vungai.studio.data.jobs.JobStatus
import com.vungai.studio.ui.theme.VungColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val repo = remember { JobRepository(ctx) }
    val jobs by repo.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()

    if (jobs.isEmpty()) {
        Column(modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center) {
            Text("Lịch sử", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Chưa có video nào. Các lần tạo video sẽ hiện ở đây cùng tiến trình và kết quả.",
                color = VungColors.Muted, modifier = Modifier.padding(top = 8.dp),
            )
        }
        return
    }
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(jobs, key = { it.id }) { job ->
            JobCard(job, ctx, onCancel = { scope.launch { repo.cancel(job.id) } },
                onRetry = { scope.launch { repo.retry(job.id) } },
                onDelete = { scope.launch { repo.delete(job.id) } },
                onSave = {
                    scope.launch {
                        val where = withContext(Dispatchers.IO) { JobRepository.saveToGallery(ctx, File(job.outputPath)) }
                        Toast.makeText(
                            ctx,
                            if (where != null) "Đã lưu vào $where" else "Không lưu được video.",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                })
        }
    }
}

private fun statusLabel(s: String) = when (s) {
    JobStatus.QUEUED -> "Đang chờ"
    JobStatus.RUNNING -> "Đang xử lý"
    JobStatus.SUCCEEDED -> "Hoàn tất"
    JobStatus.FAILED -> "Thất bại"
    JobStatus.CANCELED -> "Đã hủy"
    else -> s
}

private fun open(ctx: Context, path: String) {
    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", File(path))
    val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, "video/mp4").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    try {
        ctx.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(ctx, "Không có ứng dụng nào để mở video.", Toast.LENGTH_LONG).show()
    }
}

@Composable
private fun JobCard(
    job: JobEntity,
    ctx: Context,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDelete: () -> Unit,
    onSave: () -> Unit,
) {
    var showScript by remember { mutableStateOf(false) }
    val date = remember(job.createdAt) { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(job.createdAt)) }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = VungColors.Surface,
        border = BorderStroke(1.dp, VungColors.Border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(job.topic.take(90), style = MaterialTheme.typography.titleSmall, maxLines = 2)
            Text(
                "$date · ${job.seconds} giây (dự kiến) · ${job.quality.removePrefix("Q")} · ${statusLabel(job.status)}",
                color = VungColors.Muted, fontSize = 12.sp,
            )
            if (JobStatus.isActive(job.status)) {
                Text(job.stage, fontSize = 13.sp)
                LinearProgressIndicator(progress = { job.progress / 100f }, modifier = Modifier.fillMaxWidth())
            }
            if (job.error.isNotBlank()) {
                Text(job.error, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
            }
            if (showScript && job.scriptText.isNotBlank()) {
                Text(job.scriptText, fontSize = 13.sp, color = VungColors.Muted)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                when (job.status) {
                    JobStatus.QUEUED, JobStatus.RUNNING -> TextButton(onClick = onCancel) { Text("Hủy") }
                    JobStatus.SUCCEEDED -> {
                        TextButton(onClick = { open(ctx, job.outputPath) }) { Text("Mở") }
                        TextButton(onClick = onSave) { Text("Lưu vào Thư viện") }
                    }
                    else -> TextButton(onClick = onRetry) { Text("Tạo lại") }
                }
                if (job.scriptText.isNotBlank()) {
                    TextButton(onClick = { showScript = !showScript }) { Text(if (showScript) "Ẩn lời" else "Xem lời") }
                }
                if (!JobStatus.isActive(job.status)) TextButton(onClick = onDelete) { Text("Xóa") }
            }
        }
    }
}
