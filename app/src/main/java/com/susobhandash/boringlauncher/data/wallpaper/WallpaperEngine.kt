package com.susobhandash.boringlauncher.data.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.provider.DocumentsContract
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.susobhandash.boringlauncher.core.model.WallpaperScheduleMode
import com.susobhandash.boringlauncher.core.model.WallpaperTarget
import com.susobhandash.boringlauncher.data.preferences.LauncherPreferences
import com.susobhandash.boringlauncher.data.preferences.LauncherPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import kotlin.math.max

/**
 * Coordinates SAF local-folder wallpaper scanning, WorkManager scheduling, and WallpaperManager updates.
 * Includes strict cooldown/mutex guards so queued or missed background work never cycles rapidly on unlock.
 */
class WallpaperEngine(
    private val context: Context,
    private val preferencesRepository: LauncherPreferencesRepository
) {
    private val applyMutex = Mutex()
    @Volatile
    private var lastScheduleSignature: String? = null

    suspend fun listImagesInFolder(treeUriString: String): List<WallpaperCandidate> =
        withContext(Dispatchers.IO) {
            val treeUri = runCatching { Uri.parse(treeUriString) }.getOrNull()
                ?: return@withContext emptyList()
            val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
                ?: return@withContext emptyList()

            val results = mutableListOf<WallpaperCandidate>()
            scanDirectory(
                treeUri = treeUri,
                parentDocId = rootDocId,
                subfolderTag = null,
                allowSubfolderScan = true,
                out = results
            )
            results
        }

    fun resolveFolderDisplayName(treeUri: Uri): String {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return "Selected folder"
        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
        val name = runCatching {
            context.contentResolver.query(
                docUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
        return name?.takeIf { it.isNotBlank() }
            ?: docId.substringAfterLast(':').substringAfterLast('/').ifEmpty { "Wallpaper folder" }
    }

    suspend fun applyNextWallpaper(forceAdvance: Boolean): Result<String> = withContext(Dispatchers.IO) {
        applyMutex.withLock {
            val prefs = preferencesRepository.preferences.first()
            val folderUri = prefs.wallpaperFolderUri
                ?: return@withLock Result.failure(IllegalStateException("No wallpaper folder selected"))

            val nowMs = System.currentTimeMillis()
            val elapsedMs = (nowMs - prefs.wallpaperLastAppliedEpochMs).coerceAtLeast(0L)
            val currentHour = LocalTime.now().hour
            val currentDayNightTag = WallpaperPlanner.resolveDayNightSlot(currentHour).name

            if (!forceAdvance) {
                when (prefs.wallpaperScheduleMode) {
                    WallpaperScheduleMode.DAY_NIGHT -> {
                        if (prefs.wallpaperLastSlot == currentDayNightTag ||
                            elapsedMs < MIN_AUTO_SWITCH_COOLDOWN_MS
                        ) {
                            return@withLock Result.success("Already up to date ($currentDayNightTag)")
                        }
                    }

                    WallpaperScheduleMode.INTERVAL -> {
                        val minIntervalMs = (prefs.wallpaperIntervalHours * 3_600_000L) - INTERVAL_TOLERANCE_MS
                        if (prefs.wallpaperLastAppliedEpochMs > 0L && elapsedMs < minIntervalMs) {
                            return@withLock Result.success("Interval not elapsed yet")
                        }
                    }
                }
            }

            val candidates = listImagesInFolder(folderUri)
            if (candidates.isEmpty()) {
                return@withLock Result.failure(IllegalStateException("No images found in selected folder"))
            }

            val pick = WallpaperPlanner.pickNextWallpaper(
                candidates = candidates,
                mode = prefs.wallpaperScheduleMode,
                hourOfDay = currentHour,
                lastIndex = prefs.wallpaperLastIndex,
                forceAdvanceInSameSlot = forceAdvance,
                lastSlot = prefs.wallpaperLastSlot
            ) ?: return@withLock Result.failure(IllegalStateException("Unable to select wallpaper"))

            val uri = Uri.parse(pick.candidate.uriString)
            val bitmap = decodeScaledBitmap(uri)
                ?: return@withLock Result.failure(
                    IllegalStateException("Could not decode ${pick.candidate.displayName}")
                )

            val wallpaperManager = WallpaperManager.getInstance(context)
            val flags = when (prefs.wallpaperTarget) {
                WallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
                WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
            }

            // Record timestamp & slot BEFORE calling setBitmap so any configuration reload triggered
            // by wallpaper change sees the updated state immediately.
            preferencesRepository.recordWallpaperApplied(pick.slotTag, pick.indexInPool, nowMs)

            val applied = runCatching {
                wallpaperManager.setBitmap(bitmap, null, true, flags)
            }
            bitmap.recycle()

            if (applied.isFailure) {
                return@withLock Result.failure(
                    applied.exceptionOrNull() ?: IllegalStateException("Failed to apply wallpaper")
                )
            }

            Result.success("Applied ${pick.candidate.displayName}")
        }
    }

    fun syncSchedule(prefs: LauncherPreferences) {
        val workManager = WorkManager.getInstance(context)
        if (!prefs.wallpaperEngineEnabled || prefs.wallpaperFolderUri.isNullOrBlank()) {
            if (lastScheduleSignature != "DISABLED") {
                workManager.cancelUniqueWork(WORK_NAME)
                lastScheduleSignature = "DISABLED"
            }
            return
        }

        val intervalHours = when (prefs.wallpaperScheduleMode) {
            WallpaperScheduleMode.DAY_NIGHT -> 1L
            WallpaperScheduleMode.INTERVAL -> prefs.wallpaperIntervalHours.toLong().coerceAtLeast(1L)
        }
        val signature = "${prefs.wallpaperFolderUri}|${prefs.wallpaperScheduleMode}|$intervalHours"
        if (signature == lastScheduleSignature) return

        val policy = if (lastScheduleSignature == null) {
            ExistingPeriodicWorkPolicy.KEEP
        } else {
            ExistingPeriodicWorkPolicy.UPDATE
        }
        lastScheduleSignature = signature

        val request = PeriodicWorkRequestBuilder<WallpaperRotationWorker>(
            intervalHours,
            TimeUnit.HOURS
        )
            .setInitialDelay(15L, TimeUnit.MINUTES)
            .build()

        workManager.enqueueUniquePeriodicWork(
            WORK_NAME,
            policy,
            request
        )
    }

    private fun decodeScaledBitmap(uri: Uri): Bitmap? {
        return runCatching {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val maxSide = max(info.size.width, info.size.height)
                if (maxSide > MAX_WALLPAPER_DIM_PX) {
                    val scale = MAX_WALLPAPER_DIM_PX.toFloat() / maxSide.toFloat()
                    decoder.setTargetSize(
                        (info.size.width * scale).toInt().coerceAtLeast(1),
                        (info.size.height * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
        }.getOrNull()
    }

    private fun scanDirectory(
        treeUri: Uri,
        parentDocId: String,
        subfolderTag: String?,
        allowSubfolderScan: Boolean,
        out: MutableList<WallpaperCandidate>
    ) {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)

                while (cursor.moveToNext()) {
                    val docId = if (idCol >= 0) cursor.getString(idCol) else continue
                    val name = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                    val mime = if (mimeCol >= 0) cursor.getString(mimeCol) else null

                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        if (allowSubfolderScan &&
                            (name.equals("day", ignoreCase = true) ||
                                name.equals("night", ignoreCase = true))
                        ) {
                            scanDirectory(
                                treeUri = treeUri,
                                parentDocId = docId,
                                subfolderTag = name.lowercase(),
                                allowSubfolderScan = false,
                                out = out
                            )
                        }
                    } else if (WallpaperPlanner.isSupportedImage(name, mime)) {
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        out += WallpaperCandidate(
                            uriString = docUri.toString(),
                            displayName = name,
                            subfolderTag = subfolderTag
                        )
                    }
                }
            }
        }
    }

    companion object {
        private const val WORK_NAME = "boring_launcher_wallpaper_rotation"
        private const val MAX_WALLPAPER_DIM_PX = 2560
        private const val MIN_AUTO_SWITCH_COOLDOWN_MS = 120_000L // 2 minutes anti-bounce guard
        private const val INTERVAL_TOLERANCE_MS = 120_000L // 2 minutes WorkManager jitter margin
    }
}
