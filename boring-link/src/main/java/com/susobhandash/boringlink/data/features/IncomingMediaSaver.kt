package com.susobhandash.boringlink.data.features

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import com.susobhandash.boringlink.core.protocol.LinkFrameCodec
import java.io.InputStream

data class SavedDownloadResult(
    val uri: Uri,
    val displayName: String,
    val bytesWritten: Long
)

/**
 * Streams incoming files directly into Downloads/BoringLink via scoped MediaStore.Downloads
 * without requiring legacy storage permissions on Android 14+.
 */
object IncomingMediaSaver {

    fun saveStreamToDownloads(
        context: Context,
        rawFileName: String,
        mimeType: String,
        expectedBytes: Long,
        inputStream: InputStream,
        onProgress: (Long) -> Unit = {}
    ): Result<SavedDownloadResult> = runCatching {
        val safeName = sanitizeFileName(rawFileName)
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, safeName)
            put(MediaStore.Downloads.MIME_TYPE, mimeType.ifBlank { "application/octet-stream" })
            put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/BoringLink")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("Unable to create entry in Downloads/BoringLink")

        try {
            val outStream = resolver.openOutputStream(uri)
                ?: error("Unable to open output stream for $safeName")
            var written = 0L
            outStream.use { output ->
                LinkFrameCodec.copyPayloadToStream(
                    input = inputStream,
                    output = output,
                    byteCount = expectedBytes
                ) { soFar ->
                    written = soFar
                    onProgress(soFar)
                }
            }
            val doneValues = ContentValues().apply {
                put(MediaStore.Downloads.IS_PENDING, 0)
            }
            resolver.update(uri, doneValues, null, null)
            SavedDownloadResult(uri = uri, displayName = safeName, bytesWritten = written)
        } catch (t: Throwable) {
            runCatching { resolver.delete(uri, null, null) }
            throw t
        }
    }

    fun sanitizeFileName(raw: String): String {
        val leaf = raw.substringAfterLast('/').substringAfterLast('\\').trim()
        val cleaned = leaf.replace(Regex("[^A-Za-z0-9._ -]"), "_").trim('.')
        return cleaned.ifEmpty { "boringlink_${System.currentTimeMillis()}" }.take(120)
    }
}
