package com.susobhandash.boringlauncher.data.preferences

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.compose.ui.text.font.FontFamily
import java.io.File

/**
 * Persists and validates user-imported `.ttf` / `.otf` font files locally inside app storage.
 */
object CustomFontStorage {

    private const val FONTS_DIR = "fonts"
    private const val CUSTOM_FONT_FILENAME = "custom_user_font.ttf"
    private const val MAX_BACKUP_FONT_BYTES = 12 * 1024 * 1024

    fun importFontFromUri(context: Context, uri: Uri): Result<String> = runCatching {
        val fontsDir = File(context.filesDir, FONTS_DIR).apply { mkdirs() }
        val tempFile = File(fontsDir, "temp_import.ttf")
        val targetFile = File(fontsDir, CUSTOM_FONT_FILENAME)

        context.contentResolver.openInputStream(uri)?.use { input ->
            tempFile.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: error("Unable to open selected font file")

        // Validate that Android can parse the font before committing it
        val parsed = Typeface.createFromFile(tempFile)
        if (parsed == Typeface.DEFAULT) {
            tempFile.delete()
            error("Unsupported or invalid font file")
        }

        if (targetFile.exists()) targetFile.delete()
        if (!tempFile.renameTo(targetFile)) {
            tempFile.copyTo(targetFile, overwrite = true)
            tempFile.delete()
        }

        resolveDisplayName(context, uri) ?: "Custom Font"
    }

    fun loadCustomFontFamily(context: Context): FontFamily? {
        val file = File(File(context.filesDir, FONTS_DIR), CUSTOM_FONT_FILENAME)
        if (!file.exists()) return null
        val typeface = runCatching { Typeface.createFromFile(file) }.getOrNull() ?: return null
        return FontFamily(typeface)
    }

    fun exportFontBase64(context: Context): String? {
        val file = File(File(context.filesDir, FONTS_DIR), CUSTOM_FONT_FILENAME)
        if (!file.exists() || file.length() <= 0L || file.length() > MAX_BACKUP_FONT_BYTES) return null
        return runCatching {
            Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
        }.getOrNull()
    }

    fun importFontFromBase64(context: Context, encoded: String?): Boolean {
        if (encoded.isNullOrBlank()) return false
        return runCatching {
            val bytes = Base64.decode(encoded, Base64.DEFAULT)
            if (bytes.isEmpty() || bytes.size > MAX_BACKUP_FONT_BYTES) return false
            val fontsDir = File(context.filesDir, FONTS_DIR).apply { mkdirs() }
            val tempFile = File(fontsDir, "temp_backup_import.ttf")
            val targetFile = File(fontsDir, CUSTOM_FONT_FILENAME)
            tempFile.writeBytes(bytes)
            val parsed = Typeface.createFromFile(tempFile)
            if (parsed == Typeface.DEFAULT) {
                tempFile.delete()
                return false
            }
            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            true
        }.getOrDefault(false)
    }

    fun clearCustomFont(context: Context) {
        val file = File(File(context.filesDir, FONTS_DIR), CUSTOM_FONT_FILENAME)
        if (file.exists()) {
            file.delete()
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()
    }
}
