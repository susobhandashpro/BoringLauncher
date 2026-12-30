package com.susobhandash.boringlink.data.launcher

import android.content.Context
import android.net.Uri
import android.os.Bundle
import com.susobhandash.utilities.link.LinkContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets

data class LauncherBridgeStatus(
    val installed: Boolean,
    val syncEnabled: Boolean,
    val signatureMatched: Boolean,
    val versionName: String? = null,
    val versionCode: Int = 0,
    val message: String? = null
)

/**
 * On-device IPC client communicating with BoringLauncher's signature-guarded ContentProvider.
 * Uses ParcelFileDescriptor streams for backup payloads to avoid Binder 1 MB transaction limits.
 */
class LauncherSyncClient(private val context: Context) {

    private val providerUri = Uri.parse("content://${LinkContract.PROVIDER_AUTHORITY}")
    private val backupUri = Uri.parse(LinkContract.BACKUP_URI_STRING)

    suspend fun queryStatus(): LauncherBridgeStatus = withContext(Dispatchers.IO) {
        val pkgInstalled = runCatching {
            context.packageManager.getPackageInfo(LinkContract.BORING_LAUNCHER_PACKAGE, 0)
            true
        }.getOrDefault(false)

        if (!pkgInstalled) {
            return@withContext LauncherBridgeStatus(
                installed = false,
                syncEnabled = false,
                signatureMatched = false,
                message = "BoringLauncher is not installed on this device."
            )
        }

        try {
            val result: Bundle = context.contentResolver.call(
                providerUri,
                LinkContract.METHOD_STATUS,
                null,
                null
            ) ?: return@withContext LauncherBridgeStatus(
                installed = true,
                syncEnabled = false,
                signatureMatched = false,
                message = "BoringLauncher bridge did not respond (update BoringLauncher to latest build)."
            )

            val syncEnabled = result.getBoolean(LinkContract.EXTRA_SYNC_ENABLED, false)
            val versionName = result.getString(LinkContract.EXTRA_VERSION_NAME)
            val versionCode = result.getInt(LinkContract.EXTRA_VERSION_CODE, 0)
            LauncherBridgeStatus(
                installed = true,
                syncEnabled = syncEnabled,
                signatureMatched = true,
                versionName = versionName,
                versionCode = versionCode,
                message = if (syncEnabled) {
                    "Ready (BoringLauncher $versionName)"
                } else {
                    "Enable \"Allow BoringLink sync\" in BoringLauncher → Settings → Backup & Restore."
                }
            )
        } catch (_: SecurityException) {
            LauncherBridgeStatus(
                installed = true,
                syncEnabled = false,
                signatureMatched = false,
                message = "Signing mismatch — install BoringLauncher and BoringLink from the same GitHub Release."
            )
        } catch (e: Exception) {
            LauncherBridgeStatus(
                installed = true,
                syncEnabled = false,
                signatureMatched = false,
                message = e.message ?: "Unable to reach BoringLauncher bridge."
            )
        }
    }

    suspend fun exportBackupPayload(): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            val status = queryStatus()
            require(status.installed) { status.message ?: "BoringLauncher not installed" }
            require(status.signatureMatched) { status.message ?: "Signature mismatch" }
            require(status.syncEnabled) { status.message ?: "Sync disabled in BoringLauncher" }

            context.contentResolver.openInputStream(backupUri)?.use { input ->
                val bytes = input.readBytes()
                require(bytes.isNotEmpty()) { "BoringLauncher returned an empty backup payload" }
                bytes
            } ?: error("Unable to open BoringLauncher backup stream")
        }
    }

    suspend fun importBackupPayload(payloadBytes: ByteArray): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val status = queryStatus()
            require(status.installed) { status.message ?: "BoringLauncher not installed" }
            require(status.signatureMatched) { status.message ?: "Signature mismatch" }
            require(status.syncEnabled) { status.message ?: "Sync disabled in BoringLauncher" }

            val startedAt = System.currentTimeMillis()
            val stream = context.contentResolver.openOutputStream(backupUri, "w")
                ?: error("Unable to open BoringLauncher restore stream")
            stream.use { output ->
                output.write(payloadBytes)
                output.flush()
            }

            // Poll briefly for async restore report from BoringLauncher's pipe worker
            repeat(30) {
                val reportBundle = runCatching {
                    context.contentResolver.call(
                        providerUri,
                        LinkContract.METHOD_LAST_IMPORT_REPORT,
                        null,
                        null
                    )
                }.getOrNull()
                val reportTs = reportBundle?.getLong(LinkContract.EXTRA_REPORT_TIMESTAMP_MS, 0L) ?: 0L
                if (reportTs >= startedAt - 2_000L) {
                    val err = reportBundle?.getString(LinkContract.EXTRA_REPORT_ERROR)
                    if (!err.isNullOrBlank()) error(err)
                    val summary = reportBundle?.getString(LinkContract.EXTRA_REPORT_SUMMARY)
                    if (!summary.isNullOrBlank()) return@runCatching summary
                }
                Thread.sleep(100)
            }
            val parsedText = runCatching {
                String(payloadBytes, StandardCharsets.UTF_8).length
            }.getOrDefault(payloadBytes.size)
            "Sent launcher backup (${parsedText / 1024} KB) to BoringLauncher"
        }
    }
}
