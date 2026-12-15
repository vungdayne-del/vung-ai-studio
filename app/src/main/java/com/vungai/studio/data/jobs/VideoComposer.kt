@file:OptIn(UnstableApi::class)

package com.vungai.studio.data.jobs

import android.content.Context
import android.media.MediaMetadataRetriever
import android.os.Handler
import android.os.Looper
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.vungai.studio.model.AspectOption
import com.vungai.studio.model.QualityOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class Scene(val path: String, val isVideo: Boolean)

/** Ghép ảnh/video + giọng đọc thành MP4 ngay trên điện thoại bằng Media3 Transformer. */
object VideoComposer {

    fun durationMs(file: File): Long = runCatching {
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(file.absolutePath)
            r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } finally {
            r.release()
        }
    }.getOrDefault(0L)

    fun dimensions(aspect: AspectOption, quality: QualityOption): Pair<Int, Int> {
        val s = when (quality) {
            QualityOption.Q720 -> 720
            QualityOption.Q1080 -> 1080
            QualityOption.Q2K -> 1440
        }
        val (w, h) = when (aspect) {
            AspectOption.V916 -> s to s * 16 / 9
            AspectOption.SQ11 -> s to s
            AspectOption.H169 -> s * 16 / 9 to s
            AspectOption.P45 -> s to s * 5 / 4
        }
        return (w / 2 * 2) to (h / 2 * 2)
    }

    /** Chia thời lượng giọng đọc cho các cảnh: video giữ độ dài thật (tối đa bằng ô thời gian), ảnh nhận phần còn lại. */
    private fun planDurations(scenes: List<Scene>, totalMs: Long): List<Long> {
        val slot = totalMs / scenes.size
        val videoMs = scenes.map { if (it.isVideo) minOf(durationMs(File(it.path)).takeIf { d -> d > 0 } ?: slot, slot) else 0L }
        val images = scenes.count { !it.isVideo }
        val remaining = totalMs - videoMs.sum()
        val perImage = if (images > 0) remaining / images else 0L
        return scenes.mapIndexed { i, s -> if (s.isVideo) videoMs[i] else perImage }
    }

    suspend fun compose(
        context: Context,
        scenes: List<Scene>,
        audio: File,
        output: File,
        width: Int,
        height: Int,
        onProgress: (Int) -> Unit,
    ) {
        val audioMs = durationMs(audio)
        require(audioMs > 0) { "Không đọc được độ dài giọng đọc." }
        val durations = planDurations(scenes, audioMs)
        val presentation: List<Effect> =
            listOf(Presentation.createForWidthAndHeight(width, height, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP))

        val items = scenes.mapIndexed { i, scene ->
            val uri = android.net.Uri.fromFile(File(scene.path))
            if (scene.isVideo) {
                val mi = MediaItem.Builder().setUri(uri)
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder().setEndPositionMs(durations[i]).build(),
                    ).build()
                EditedMediaItem.Builder(mi).setRemoveAudio(true).setEffects(Effects(emptyList(), presentation)).build()
            } else {
                EditedMediaItem.Builder(MediaItem.fromUri(uri))
                    .setDurationUs(durations[i] * 1000)
                    .setFrameRate(30)
                    .setEffects(Effects(emptyList(), presentation))
                    .build()
            }
        }
        val audioItem = EditedMediaItem.Builder(MediaItem.fromUri(android.net.Uri.fromFile(audio))).build()
        val composition = Composition.Builder(
            listOf(EditedMediaItemSequence(items), EditedMediaItemSequence(listOf(audioItem))),
        ).build()

        output.parentFile?.mkdirs()
        if (output.exists()) output.delete()

        withContext(Dispatchers.Main) {
            coroutineScope {
                var transformer: Transformer? = null
                val poll = launch {
                    val holder = ProgressHolder()
                    while (isActive) {
                        val t = transformer
                        if (t != null && t.getProgress(holder) != Transformer.PROGRESS_STATE_NOT_STARTED) {
                            onProgress(holder.progress)
                        }
                        delay(500)
                    }
                }
                try {
                    suspendCancellableCoroutine { cont ->
                        val t = Transformer.Builder(context)
                            .setVideoMimeType(MimeTypes.VIDEO_H264)
                            .setAudioMimeType(MimeTypes.AUDIO_AAC)
                            .addListener(object : Transformer.Listener {
                                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                                    if (cont.isActive) cont.resume(Unit)
                                }

                                override fun onError(
                                    composition: Composition,
                                    exportResult: ExportResult,
                                    exportException: ExportException,
                                ) {
                                    if (cont.isActive) cont.resumeWithException(exportException)
                                }
                            })
                            .build()
                        transformer = t
                        cont.invokeOnCancellation { Handler(Looper.getMainLooper()).post { t.cancel() } }
                        t.start(composition, output.absolutePath)
                    }
                } finally {
                    poll.cancel()
                }
            }
        }
    }
}
