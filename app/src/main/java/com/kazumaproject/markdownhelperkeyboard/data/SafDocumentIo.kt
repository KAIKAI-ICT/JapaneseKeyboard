package com.kazumaproject.markdownhelperkeyboard.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException

/**
 * Shared Storage Access Framework I/O helper running off the main thread
 * with explicit null-stream checks and bounded reads to avoid OOM on oversized files.
 */
object SafDocumentIo {
    const val DEFAULT_MAX_IMPORT_BYTES = 20 * 1024 * 1024 // 20 MiB

    suspend fun writeTextSafely(
        context: Context,
        uri: Uri,
        content: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val out = context.contentResolver.openOutputStream(uri)
                ?: throw IOException("保存先ファイルを開けませんでした")
            out.use { stream ->
                stream.write(content.toByteArray(Charsets.UTF_8))
                stream.flush()
            }
        }
    }

    suspend fun readTextBoundedSafely(
        context: Context,
        uri: Uri,
        maxBytes: Int = DEFAULT_MAX_IMPORT_BYTES
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IOException("選択したファイルを開けませんでした")
            input.use { stream ->
                val buffer = ByteArray(16 * 1024)
                val out = ByteArrayOutputStream()
                var total = 0
                while (true) {
                    val read = stream.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) {
                        throw IOException("ファイルサイズが大きすぎます（上限 ${maxBytes / (1024 * 1024)} MB）")
                    }
                    out.write(buffer, 0, read)
                }
                out.toString(Charsets.UTF_8.name())
            }
        }
    }
}
