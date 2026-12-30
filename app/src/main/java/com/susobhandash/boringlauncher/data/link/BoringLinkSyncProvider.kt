package com.susobhandash.boringlauncher.data.link

import android.content.ContentProvider
import android.content.ContentValues
import android.content.UriMatcher
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Binder
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.os.Process
import com.susobhandash.boringlauncher.BoringApplication
import com.susobhandash.boringlauncher.BuildConfig
import com.susobhandash.utilities.link.LinkContract
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.FileNotFoundException
import java.nio.charset.StandardCharsets

/**
 * Signature-verified local IPC provider exposing BoringLauncher's portable JSON backup/restore
 * strictly to BoringLink when the user opts in inside BoringLauncher Settings.
 * Introduces zero network permissions into BoringLauncher.
 */
class BoringLinkSyncProvider : ContentProvider() {

    private data class ImportReportSnapshot(
        val summary: String?,
        val error: String?,
        val timestampMs: Long
    )

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var lastImportReport: ImportReportSnapshot? = null

    private val uriMatcher = UriMatcher(UriMatcher.NO_MATCH).apply {
        addURI(LinkContract.PROVIDER_AUTHORITY, "backup", CODE_BACKUP)
    }

    override fun onCreate(): Boolean = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        verifyTrustedCaller()
        val app = context?.applicationContext as? BoringApplication ?: return null
        return when (method) {
            LinkContract.METHOD_STATUS -> {
                val enabled = runBlocking { app.preferencesRepository.preferences.first().boringLinkSyncEnabled }
                Bundle().apply {
                    putBoolean(LinkContract.EXTRA_AVAILABLE, true)
                    putBoolean(LinkContract.EXTRA_SYNC_ENABLED, enabled)
                    putInt(LinkContract.EXTRA_VERSION_CODE, BuildConfig.VERSION_CODE)
                    putString(LinkContract.EXTRA_VERSION_NAME, BuildConfig.VERSION_NAME)
                }
            }

            LinkContract.METHOD_LAST_IMPORT_REPORT -> {
                val snap = lastImportReport ?: return Bundle()
                Bundle().apply {
                    putString(LinkContract.EXTRA_REPORT_SUMMARY, snap.summary)
                    putString(LinkContract.EXTRA_REPORT_ERROR, snap.error)
                    putLong(LinkContract.EXTRA_REPORT_TIMESTAMP_MS, snap.timestampMs)
                }
            }

            else -> super.call(method, arg, extras)
        }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        verifyTrustedCaller()
        if (uriMatcher.match(uri) != CODE_BACKUP) {
            throw FileNotFoundException("Unsupported URI: $uri")
        }
        val app = context?.applicationContext as? BoringApplication
            ?: throw IllegalStateException("Application unavailable")

        val enabled = runBlocking { app.preferencesRepository.preferences.first().boringLinkSyncEnabled }
        if (!enabled) {
            throw SecurityException("Allow BoringLink sync is disabled in BoringLauncher Settings")
        }

        val normalizedMode = mode.lowercase()
        val pipe = ParcelFileDescriptor.createReliablePipe()
        return if (normalizedMode.startsWith("w")) {
            val readFd = pipe[0]
            val writeFd = pipe[1]
            ioScope.launch {
                try {
                    val rawJson = ParcelFileDescriptor.AutoCloseInputStream(readFd).use { input ->
                        input.readBytes().toString(StandardCharsets.UTF_8)
                    }
                    val report = app.backupManager.restoreBackupJson(rawJson)
                    lastImportReport = ImportReportSnapshot(
                        summary = "Restored ${report.placementCount} items, ${report.folderCount} folders, ${report.categoryCount} categories",
                        error = null,
                        timestampMs = System.currentTimeMillis()
                    )
                } catch (t: Throwable) {
                    lastImportReport = ImportReportSnapshot(
                        summary = null,
                        error = t.message ?: "Backup import failed",
                        timestampMs = System.currentTimeMillis()
                    )
                }
            }
            writeFd
        } else {
            val readFd = pipe[0]
            val writeFd = pipe[1]
            ioScope.launch {
                runCatching {
                    val (json, _) = app.backupManager.createBackupPayload()
                    ParcelFileDescriptor.AutoCloseOutputStream(writeFd).use { out ->
                        out.write(json.toByteArray(StandardCharsets.UTF_8))
                        out.flush()
                    }
                }.onFailure { t ->
                    runCatching { writeFd.closeWithError(t.message ?: "Export failed") }
                }
            }
            readFd
        }
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? = null

    override fun getType(uri: Uri): String? =
        if (uriMatcher.match(uri) == CODE_BACKUP) "application/json" else null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int = 0

    private fun verifyTrustedCaller() {
        val ctx = context ?: throw SecurityException("Missing provider context")
        val callingUid = Binder.getCallingUid()
        if (callingUid == Process.myUid()) return

        val pm = ctx.packageManager
        if (pm.checkSignatures(Process.myUid(), callingUid) != PackageManager.SIGNATURE_MATCH) {
            throw SecurityException("Caller signing certificate does not match BoringLauncher")
        }
        val callerPackages = pm.getPackagesForUid(callingUid).orEmpty()
        if (LinkContract.BORING_LINK_PACKAGE !in callerPackages) {
            throw SecurityException("Untrusted caller package for BoringLink bridge")
        }
    }

    companion object {
        private const val CODE_BACKUP = 1
    }
}
