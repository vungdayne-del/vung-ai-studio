package com.vungai.studio.data

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import java.io.File
import java.io.IOException
import java.util.UUID

class OutOfSpaceException : IOException("Hết bộ nhớ trống trên thiết bị")

/** Sao chép tài liệu người dùng chọn vào bộ nhớ riêng của app để còn dùng được sau khi khởi động lại. */
class MediaStorage(private val context: Context) {

    private val dir: File get() = File(context.filesDir, "media").apply { mkdirs() }

    /** Trả về (tệp đã sao chép, là video). Ném [IOException] nếu thất bại. */
    fun import(uri: Uri): Pair<File, Boolean> {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri).orEmpty()
        val isVideo = mime.startsWith("video/")
        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
            ?: if (isVideo) "mp4" else "jpg"
        val target = File(dir, "${UUID.randomUUID()}.$ext")
        try {
            resolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            } ?: throw IOException("Không đọc được tệp đã chọn")
        } catch (e: IOException) {
            target.delete()
            if (dir.usableSpace < 5L * 1024 * 1024) throw OutOfSpaceException()
            throw e
        }
        return target to isVideo
    }

    /** Lưu dữ liệu ảnh tải từ Internet. */
    fun saveBytes(bytes: ByteArray, ext: String): File {
        val target = File(dir, "${UUID.randomUUID()}.$ext")
        try {
            target.writeBytes(bytes)
        } catch (e: IOException) {
            target.delete()
            if (dir.usableSpace < 5L * 1024 * 1024) throw OutOfSpaceException()
            throw e
        }
        return target
    }

    fun delete(path: String) {
        File(path).delete()
    }

    /** Dung lượng các tệp tài liệu đang lưu, tính bằng byte. */
    fun usedBytes(): Long = dir.listFiles()?.sumOf { it.length() } ?: 0L
}
