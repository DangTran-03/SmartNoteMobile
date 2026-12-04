package com.example.smartnote.data.storage

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

data class StoredImage(val path: String, val mime: String)

/** Quản lý file ảnh trong bộ nhớ riêng của app. DB chỉ lưu đường dẫn tương đối (attachments/<uuid>). */
class AttachmentStorage(context: Context) {
    private val appContext = context.applicationContext
    private val dir: File get() = File(appContext.filesDir, DIR_NAME)

    /** Copy ảnh từ Uri vào bộ nhớ riêng. Trả null nếu không phải ảnh, quá lớn hoặc lỗi đọc. */
    suspend fun import(uri: Uri): StoredImage? = withContext(Dispatchers.IO) {
        val mime = appContext.contentResolver.getType(uri)
        if (mime == null || !mime.startsWith("image/")) return@withContext null
        dir.mkdirs()
        val name = UUID.randomUUID().toString()
        val target = File(dir, name)
        try {
            val input = appContext.contentResolver.openInputStream(uri) ?: return@withContext null
            input.use { src ->
                target.outputStream().use { out ->
                    val buffer = ByteArray(8 * 1024)
                    var total = 0L
                    while (true) {
                        val n = src.read(buffer)
                        if (n < 0) break
                        total += n
                        if (total > MAX_BYTES) throw IOException("Ảnh quá lớn")
                        out.write(buffer, 0, n)
                    }
                }
            }
            StoredImage("$DIR_NAME/$name", mime)
        } catch (e: Exception) {
            target.delete()
            null
        }
    }

    fun file(relativePath: String): File = File(appContext.filesDir, relativePath)

    fun delete(relativePath: String) {
        file(relativePath).delete()
    }

    /** Dùng cho "Xóa toàn bộ dữ liệu". */
    fun deleteAll() {
        dir.deleteRecursively()
    }

    private companion object {
        const val DIR_NAME = "attachments"
        const val MAX_BYTES = 20L * 1024 * 1024
    }
}