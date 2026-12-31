package com.susobhandash.boringlauncher.data.wallpaper

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.DocumentsContract
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import java.io.File
import java.io.FileOutputStream
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.susobhandash.boringlauncher.core.model.WallpaperScheduleMode
import com.susobhandash.boringlauncher.core.model.WallpaperSourceMode
import com.susobhandash.boringlauncher.core.model.WallpaperTarget
import com.susobhandash.boringlauncher.data.preferences.LauncherPreferences
import com.susobhandash.boringlauncher.data.preferences.LauncherPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import kotlin.math.max

data class MuzeiProviderInfo(
    val authority: String,
    val label: String,
    val packageName: String
)

/**
 * Coordinates SAF local-folder and Muzei/Backdrops art provider wallpaper scanning,
 * WorkManager scheduling, and WallpaperManager updates.
 * Includes strict cooldown/mutex guards so queued or missed background work never cycles rapidly on unlock.
 */
data class FrostedWallpaperSnapshot(
    val revision: Long = 0L,
    val backdrop: ImageBitmap? = null,
    val ambientColors: List<Color> = emptyList(),
    val lightMaterial: ImageBitmap? = null,
    val darkMaterial: ImageBitmap? = null,
    val materialScrimAlpha: Float = 0f
)

data class WallpaperWidgetAction(val busy: Boolean = false, val message: String? = null)

class WallpaperEngine(
    private val context: Context,
    private val preferencesRepository: LauncherPreferencesRepository
) {
    val library = WallpaperLibrary(context)
    private val widgetActionMutex = Mutex()
    private val _widgetAction = MutableStateFlow(WallpaperWidgetAction())
    val widgetAction = _widgetAction.asStateFlow()

    /** Widget actions share one busy guard and report success inside all Next tiles. */
    suspend fun performWidgetAction(action: suspend () -> Result<String>): Result<String> {
        if (!widgetActionMutex.tryLock()) return Result.failure(IllegalStateException("Wallpaper change in progress"))
        return backdropScope.async {
            try {
                _widgetAction.value = WallpaperWidgetAction(busy = true)
                val result = try { action() } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                    catch (error: Exception) { Result.failure(error) }
                _widgetAction.value = WallpaperWidgetAction(message = result.getOrNull()?.let { "Applied" })
                if (result.isSuccess) backdropScope.launch {
                    val shown = _widgetAction.value
                    delay(2200)
                    if (_widgetAction.value === shown) _widgetAction.value = WallpaperWidgetAction()
                }
                result
            } finally {
                if (_widgetAction.value.busy) _widgetAction.value = WallpaperWidgetAction()
                widgetActionMutex.unlock()
            }
        }.await()
    }

    suspend fun applyPreviousWallpaper(): Result<String> {
        library.load()
        val id = library.state.value.previousId ?: return Result.failure(IllegalStateException("No previous applied wallpaper yet"))
        return applySavedWallpaper(id)
    }

    suspend fun applySavedWallpaper(id: String): Result<String> = withContext(Dispatchers.IO) {
        applyMutex.withLock {
            runCatching {
                val prefs = preferencesRepository.preferences.first()
                val (bitmap, title) = library.decode(id)
                try {
                    val manager = WallpaperManager.getInstance(context)
                    val flags = when (prefs.wallpaperTarget) {
                        WallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                        WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
                        WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                    }
                    val home = flags and WallpaperManager.FLAG_SYSTEM != 0
                    if (home) lastInternalApplyRealtimeMs = SystemClock.elapsedRealtime()
                    val directId = manager.setBitmap(bitmap, null, true, flags)
                    val trackedId = runCatching {
                        manager.getWallpaperId(if (home) WallpaperManager.FLAG_SYSTEM else WallpaperManager.FLAG_LOCK)
                    }.getOrDefault(directId).let { if (it > 0) it else directId }
                    if (home) {
                        lastInternalApplyRealtimeMs = SystemClock.elapsedRealtime()
                        if (trackedId > 0) lastAppliedWallpaperId = trackedId
                    }
                    preferencesRepository.recordWallpaperApplied(prefs.wallpaperLastSlot, prefs.wallpaperLastIndex,
                        System.currentTimeMillis(), trackedId.takeIf { home && it > 0 })
                    if (home) {
                        runCatching { cacheFrostedBackdrop(bitmap) }.onFailure { purgeFrostedBackdropCache() }
                        updateAmbientColorsFrom(runCatching { manager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) }.getOrNull())
                        publishFrostedSnapshot()
                    }
                    // Restored JPEG is already the saved image: keep its stable identity.
                    val historyFailure = runCatching { library.recordRestored(id, trackedId, flags) }.exceptionOrNull()
                    if (historyFailure != null) runCatching { library.invalidateHistory() }
                    "Applied $title" + (historyFailure?.let { " • History unavailable: ${it.message}" } ?: "")
                } finally { bitmap.recycle() }
            }
        }
    }

    private val wallpaperRequests = AtomicLong(0L)
    private val _frostedSnapshot = MutableStateFlow(FrostedWallpaperSnapshot())
    val frostedSnapshot: StateFlow<FrostedWallpaperSnapshot> = _frostedSnapshot.asStateFlow()

    // Called only under applyMutex, after both image and palette have finished updating.
    private fun publishFrostedSnapshot() {
        val previous = _frostedSnapshot.value
        val next = FrostedWallpaperSnapshot(
            previous.revision, _frostedBackdrop.value, _wallpaperAmbientColors.value,
            lightMaterialBackdrop, darkMaterialBackdrop, materialScrimAlpha
        )
        if (next != previous) _frostedSnapshot.value = next.copy(revision = previous.revision + 1)
    }

    private var materialScrimAlpha = 0f
    private var lightMaterialBackdrop: ImageBitmap? = null
    private var darkMaterialBackdrop: ImageBitmap? = null

    private fun prepareMaterialBackdrops(bitmap: Bitmap) {
        // Prepare both before exposing the new source. Snapshot publication happens under applyMutex.
        val light = FrostedMaterialRenderer.prepare(bitmap, light = true, scrimAlpha = materialScrimAlpha).asImageBitmap()
        val dark = FrostedMaterialRenderer.prepare(bitmap, light = false, scrimAlpha = materialScrimAlpha).asImageBitmap()
        lightMaterialBackdrop = light
        darkMaterialBackdrop = dark
        _frostedBackdrop.value = bitmap.asImageBitmap()
    }

    private val applyMutex = Mutex()
    private val previewMutex = Mutex()
    private val muzeiSyncMutex = Mutex()
    private val backdropScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    init { backdropScope.launch { library.load() } }
    private val _frostedBackdrop = MutableStateFlow<ImageBitmap?>(null)
    val frostedBackdrop: StateFlow<ImageBitmap?> = _frostedBackdrop.asStateFlow()
    private val _nextWallpaperPreview = MutableStateFlow<ImageBitmap?>(null)
    val nextWallpaperPreview: StateFlow<ImageBitmap?> = _nextWallpaperPreview.asStateFlow()
    private val _muzeiPoolCount = MutableStateFlow(0)
    val muzeiPoolCount: StateFlow<Int> = _muzeiPoolCount.asStateFlow()
    private val _wallpaperAmbientColors = MutableStateFlow<List<Color>>(emptyList())
    val wallpaperAmbientColors: StateFlow<List<Color>> = _wallpaperAmbientColors.asStateFlow()

    @Volatile
    private var lastScheduleSignature: String? = null
    @Volatile
    private var lastMuzeiFailureReason: String? = null
    @Volatile
    private var lastMuzeiSourceHint: String? = null
    @Volatile
    private var lastAppliedWallpaperId: Int = -1
    @Volatile
    private var lastInternalApplyRealtimeMs: Long = -1L
    @Volatile
    private var lastPreviewKey: String? = null
    @Volatile
    private var lastPreviewCandidateUri: String? = null

    private val colorsChangedListener = WallpaperManager.OnColorsChangedListener { colors, which ->
        if (which and WallpaperManager.FLAG_SYSTEM != 0) {
            val request = wallpaperRequests.incrementAndGet()
            backdropScope.launch {
                delay(120) // Coalesce provider/system colour callbacks from one wallpaper change.
                if (request == wallpaperRequests.get()) {
                    handleSystemWallpaperSync(colorsFromCallback = colors, requestRevision = request)
                }
            }
        }
    }

    init {
        backdropScope.launch {
            preferencesRepository.preferences.map { it.wallpaperScrimAlpha }.distinctUntilChanged().collect { dim ->
                applyMutex.withLock {
                    if (materialScrimAlpha != dim) {
                        materialScrimAlpha = dim
                        _frostedBackdrop.value?.asAndroidBitmap()?.let(::prepareMaterialBackdrops)
                        publishFrostedSnapshot()
                    }
                }
            }
        }
        runCatching {
            val wm = WallpaperManager.getInstance(context)
            updateAmbientColorsFrom(wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM))
            wm.addOnColorsChangedListener(colorsChangedListener, Handler(Looper.getMainLooper()))
        }
        backdropScope.launch {
            loadOrBuildInitialBackdrop()
        }
    }

    suspend fun syncExternalWallpaperIfChanged() = withContext(Dispatchers.IO) {
        handleSystemWallpaperSync(forceBackdropRebuildIfMissing = false)
    }

    fun discoverMuzeiProviders(): List<MuzeiProviderInfo> {
        val pm = context.packageManager
        val muzeiPublicProvider = runCatching {
            pm.resolveContentProvider(MUZEI_PUBLIC_AUTHORITY, PackageManager.ComponentInfoFlags.of(0))
        }.getOrNull() ?: return emptyList()

        return listOf(
            MuzeiProviderInfo(
                authority = MUZEI_PUBLIC_AUTHORITY,
                label = "Muzei (Backdrops)",
                packageName = muzeiPublicProvider.packageName
            )
        )
    }

    suspend fun diagnoseMuzeiProvider(authority: String): String? =
        withContext(Dispatchers.IO) {
            listMuzeiArtworks(authority)
            lastMuzeiFailureReason ?: lastMuzeiSourceHint
        }

    suspend fun listMuzeiArtworks(authority: String): List<WallpaperCandidate> =
        withContext(Dispatchers.IO) {
            lastMuzeiFailureReason = null
            lastMuzeiSourceHint = null
            if (authority != MUZEI_PUBLIC_AUTHORITY) {
                lastMuzeiFailureReason =
                    "Select Muzei (Backdrops) and choose Backdrops inside Muzei → Sources."
                return@withContext emptyList()
            }

            val baseUri = Uri.parse("content://$MUZEI_PUBLIC_AUTHORITY")
            val artworkUri = Uri.withAppendedPath(baseUri, "artwork")
            val queryUris = listOf(artworkUri, baseUri)
            val candidates = mutableListOf<WallpaperCandidate>()
            val observedSources = linkedSetOf<String>()
            var securityDenied = false

            for (contentUri in queryUris) {
                if (candidates.isNotEmpty()) break
                when (
                    queryProviderUri(
                        contentUri = contentUri,
                        sourceFilter = null,
                        out = candidates,
                        observedSources = observedSources
                    )
                ) {
                    QueryStatus.SECURITY_DENIED -> securityDenied = true
                    QueryStatus.OK, QueryStatus.FAILED -> Unit
                }
            }

            if (candidates.isEmpty() && !securityDenied) {
                candidates += WallpaperCandidate(
                    uriString = artworkUri.toString(),
                    displayName = "Current Muzei artwork",
                    subfolderTag = null
                )
            }

            if (candidates.isEmpty()) {
                lastMuzeiFailureReason = if (securityDenied) {
                    "Open Muzei → Sources → select Backdrops so Muzei syncs wallpapers, then tap Rotate Wallpaper Now."
                } else {
                    "Open Muzei → Sources → Backdrops to ensure readable artworks are cached, or use Local Folder."
                }
            } else if (observedSources.isNotEmpty() &&
                observedSources.all { it.startsWith("com.google.android.apps.muzei.gallery") }
            ) {
                lastMuzeiSourceHint =
                    "Muzei is currently set to My Photos (${candidates.size} gallery wallpapers). Open Muzei → Sources → choose Backdrops to feed Backdrops wallpapers."
            }
            _muzeiPoolCount.value = candidates.size
            candidates
        }

    private data class MuzeiArtworkState(
        val count: Int,
        val latestId: Long,
        val supportsNextArtwork: Boolean
    )

    private fun queryMuzeiState(): MuzeiArtworkState? = runCatching {
        val artworkUri = Uri.parse("content://$MUZEI_PUBLIC_AUTHORITY/artwork")
        context.contentResolver.query(
            artworkUri,
            arrayOf("_id", "supports_next_artwork"),
            null,
            null,
            null
        )?.use { cursor ->
            val idCol = cursor.getColumnIndex("_id")
            val nextCol = cursor.getColumnIndex("supports_next_artwork")
            var latestId = -1L
            var supportsNext = false
            var count = 0
            while (cursor.moveToNext()) {
                count++
                if (count == 1) {
                    if (idCol >= 0) latestId = cursor.getLong(idCol)
                    if (nextCol >= 0) supportsNext = cursor.getInt(nextCol) == 1
                }
            }
            MuzeiArtworkState(
                count = count,
                latestId = latestId,
                supportsNextArtwork = supportsNext
            )
        }
    }.getOrNull()

    private fun sendMuzeiNextArtworkBroadcast(): Boolean = runCatching {
        val intent = Intent(MUZEI_TASKER_FIRE_ACTION).apply {
            component = ComponentName(MUZEI_PACKAGE, MUZEI_TASKER_RECEIVER)
        }
        context.sendBroadcast(intent)
        true
    }.getOrDefault(false)

    private suspend fun requestAndAwaitNewMuzeiArtwork(
        timeoutMs: Long = MUZEI_SINGLE_ADVANCE_WAIT_MS
    ): Long? {
        val before = queryMuzeiState()
        if (before != null && !before.supportsNextArtwork && before.count > 0) return null
        if (!sendMuzeiNextArtworkBroadcast()) return null
        val beforeId = before?.latestId ?: -1L
        val deadline = SystemClock.elapsedRealtime() + timeoutMs
        while (SystemClock.elapsedRealtime() < deadline) {
            delay(MUZEI_POLL_INTERVAL_MS)
            val after = queryMuzeiState() ?: continue
            if (after.latestId != beforeId && after.latestId > 0L) {
                return after.latestId
            }
        }
        return null
    }

    /**
     * Batch-triggers Muzei's exported Tasker Next-Artwork receiver so sources like Backdrops
     * populate additional artworks into Muzei's public `content://com.google.android.apps.muzei/artwork` table.
     */
    suspend fun syncMoreMuzeiArtworks(
        batchCount: Int = MUZEI_BATCH_LOAD_COUNT,
        onProgress: ((added: Int, total: Int) -> Unit)? = null
    ): Result<Int> = withContext(Dispatchers.IO) {
        muzeiSyncMutex.withLock {
            val initial = queryMuzeiState()
                ?: return@withContext Result.failure(
                    IllegalStateException("Open Muzei → Sources → Backdrops first so Muzei is initialized.")
                )
            if (!initial.supportsNextArtwork && initial.count > 0) {
                return@withContext Result.failure(
                    IllegalStateException("Current Muzei source does not report Next Artwork support.")
                )
            }

            var added = 0
            var misses = 0
            var latestCount = initial.count
            val targetSteps = batchCount.coerceIn(1, 50)
            for (step in 0 until targetSteps) {
                val newId = requestAndAwaitNewMuzeiArtwork(timeoutMs = MUZEI_BATCH_STEP_WAIT_MS)
                val current = queryMuzeiState()
                if (current != null) latestCount = current.count
                if (newId != null) {
                    added++
                    misses = 0
                    onProgress?.invoke(added, latestCount)
                } else {
                    misses++
                    if (misses >= 2) break
                }
            }
            val refreshed = listMuzeiArtworks(MUZEI_PUBLIC_AUTHORITY)
            _muzeiPoolCount.value = refreshed.size
            previewMutex.withLock {
                runCatching {
                    val prefs = preferencesRepository.preferences.first()
                    refreshNextWallpaperPreviewFromCandidates(refreshed, prefs)
                }
            }
            Result.success(refreshed.size)
        }
    }

    private enum class QueryStatus { OK, SECURITY_DENIED, FAILED }

    private fun queryProviderUri(
        contentUri: Uri,
        sourceFilter: String?,
        out: MutableList<WallpaperCandidate>,
        observedSources: MutableSet<String>? = null,
        maxResults: Int = MAX_MUZEI_CANDIDATES
    ): QueryStatus = try {
        val seenImageKeys = mutableSetOf<String>()
        context.contentResolver.query(contentUri, null, null, null, null)?.use { cursor ->
            val idCol = cursor.getColumnIndex("_id")
            val titleCol = cursor.getColumnIndex("title")
            val sourceCol = cursor.getColumnIndex("sourceComponentName")
            val componentCol = cursor.getColumnIndex("component_name")
            val persistentUriCol = cursor.getColumnIndex("persistent_uri")
            val imageUriCamelCol = cursor.getColumnIndex("imageUri")
            val imageUriSnakeCol = cursor.getColumnIndex("image_uri")
            val dataCol = cursor.getColumnIndex("_data")
            while (cursor.moveToNext() && out.size < maxResults) {
                val src = (if (sourceCol >= 0) cursor.getString(sourceCol) else null)
                    ?: (if (componentCol >= 0) cursor.getString(componentCol) else null)
                if (sourceFilter != null && src != null && !src.startsWith(sourceFilter)) {
                    continue
                }
                if (!src.isNullOrBlank()) {
                    observedSources?.add(src)
                }
                val rowId = if (idCol >= 0) cursor.getLong(idCol) else -1L
                val title = if (titleCol >= 0) cursor.getString(titleCol) else null
                val rowContentUri = if (rowId >= 0L) {
                    ContentUris.withAppendedId(contentUri, rowId).toString()
                } else {
                    null
                }
                val persistent = if (persistentUriCol >= 0) cursor.getString(persistentUriCol) else null
                val imageUri = (if (imageUriCamelCol >= 0) cursor.getString(imageUriCamelCol) else null)
                    ?: (if (imageUriSnakeCol >= 0) cursor.getString(imageUriSnakeCol) else null)
                val dataPath = if (dataCol >= 0) cursor.getString(dataCol) else null

                val dedupeKey = listOfNotNull(
                    persistent?.takeIf { it.isNotBlank() },
                    imageUri?.takeIf { it.isNotBlank() },
                    dataPath?.takeIf { it.isNotBlank() },
                    rowContentUri
                ).firstOrNull() ?: continue
                if (!seenImageKeys.add(dedupeKey)) continue

                val resolvedUri = listOfNotNull(
                    rowContentUri,
                    persistent?.takeIf { it.isNotBlank() && !it.isHttpScheme() },
                    imageUri?.takeIf { it.isNotBlank() && !it.isHttpScheme() },
                    dataPath?.takeIf { it.isNotBlank() }?.let { Uri.fromFile(File(it)).toString() }
                ).firstOrNull() ?: continue

                out += WallpaperCandidate(
                    uriString = resolvedUri,
                    displayName = title?.takeIf { it.isNotBlank() } ?: "Artwork #${rowId.coerceAtLeast(1)}",
                    subfolderTag = null
                )
            }
        }
        QueryStatus.OK
    } catch (_: SecurityException) {
        QueryStatus.SECURITY_DENIED
    } catch (_: Throwable) {
        QueryStatus.FAILED
    }

    private fun String.isHttpScheme(): Boolean =
        startsWith("http://", ignoreCase = true) || startsWith("https://", ignoreCase = true)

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

    suspend fun refreshNextWallpaperPreview(overridePrefs: LauncherPreferences? = null) =
        withContext(Dispatchers.IO) {
            previewMutex.withLock {
                val prefs = overridePrefs ?: preferencesRepository.preferences.first()
                if (prefs.wallpaperSourceMode == WallpaperSourceMode.MANUAL) {
                    lastPreviewKey = null
                    lastPreviewCandidateUri = null
                    _nextWallpaperPreview.value = null
                    return@withLock
                }

                val candidates = when (prefs.wallpaperSourceMode) {
                    WallpaperSourceMode.MANUAL -> emptyList()
                    WallpaperSourceMode.LOCAL_FOLDER -> {
                        val folderUri = prefs.wallpaperFolderUri ?: return@withLock
                        listImagesInFolder(folderUri)
                    }
                    WallpaperSourceMode.MUZEI_PROVIDER -> {
                        val authority = prefs.wallpaperMuzeiAuthority ?: MUZEI_PUBLIC_AUTHORITY
                        listMuzeiArtworks(authority)
                    }
                }
                refreshNextWallpaperPreviewFromCandidates(
                    candidates = candidates,
                    prefs = prefs,
                    skipIfCached = true
                )
            }
        }

    suspend fun applyNextWallpaper(forceAdvance: Boolean): Result<String> = withContext(Dispatchers.IO) {
        applyMutex.withLock {
            val prefs = preferencesRepository.preferences.first()
            if (prefs.wallpaperSourceMode == WallpaperSourceMode.MANUAL) {
                return@withLock Result.failure(IllegalStateException("Wallpaper source is set to Manual"))
            }
            if (!forceAdvance && !prefs.wallpaperEngineEnabled) {
                return@withLock Result.success("Auto-rotation is disabled")
            }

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

            var candidates = when (prefs.wallpaperSourceMode) {
                WallpaperSourceMode.MANUAL -> emptyList()
                WallpaperSourceMode.LOCAL_FOLDER -> {
                    val folderUri = prefs.wallpaperFolderUri
                        ?: return@withLock Result.failure(IllegalStateException("No wallpaper folder selected"))
                    listImagesInFolder(folderUri)
                }
                WallpaperSourceMode.MUZEI_PROVIDER -> {
                    val authority = prefs.wallpaperMuzeiAuthority
                        ?: return@withLock Result.failure(IllegalStateException("Select Muzei (Backdrops) source in Settings"))
                    listMuzeiArtworks(authority)
                }
            }

            if (candidates.isEmpty() && prefs.wallpaperSourceMode == WallpaperSourceMode.MUZEI_PROVIDER) {
                val authority = prefs.wallpaperMuzeiAuthority ?: MUZEI_PUBLIC_AUTHORITY
                if (requestAndAwaitNewMuzeiArtwork(timeoutMs = MUZEI_SINGLE_ADVANCE_WAIT_MS) != null) {
                    candidates = listMuzeiArtworks(authority)
                }
            }

            if (candidates.isEmpty()) {
                val errMsg = if (prefs.wallpaperSourceMode == WallpaperSourceMode.MUZEI_PROVIDER) {
                    lastMuzeiFailureReason ?: "Open Muzei → Sources → Backdrops, then try again"
                } else {
                    "No images found in selected folder"
                }
                return@withLock Result.failure(IllegalStateException(errMsg))
            }

            val previewUriSnapshot = if (forceAdvance) lastPreviewCandidateUri else null
            val baseAttempts = WallpaperPlanner.pickWallpaperAttemptOrder(
                candidates = candidates,
                mode = prefs.wallpaperScheduleMode,
                hourOfDay = currentHour,
                lastIndex = prefs.wallpaperLastIndex,
                forceAdvanceInSameSlot = forceAdvance,
                lastSlot = prefs.wallpaperLastSlot
            )
            val attempts = WallpaperPlanner.prioritizeUri(baseAttempts, previewUriSnapshot)
            if (attempts.isEmpty()) {
                return@withLock Result.failure(IllegalStateException("Unable to select wallpaper"))
            }

            var pick: WallpaperPick? = null
            var bitmap: Bitmap? = null
            for (attempt in attempts) {
                val decoded = decodeScaledBitmap(Uri.parse(attempt.candidate.uriString))
                if (decoded != null) {
                    pick = attempt
                    bitmap = decoded
                    break
                }
            }
            if ((pick == null || bitmap == null) && prefs.wallpaperSourceMode == WallpaperSourceMode.MUZEI_PROVIDER) {
                val authority = prefs.wallpaperMuzeiAuthority ?: MUZEI_PUBLIC_AUTHORITY
                if (requestAndAwaitNewMuzeiArtwork(timeoutMs = MUZEI_SINGLE_ADVANCE_WAIT_MS) != null) {
                    val retriedCandidates = listMuzeiArtworks(authority)
                    if (retriedCandidates.isNotEmpty()) {
                        candidates = retriedCandidates
                        val retryAttempts = WallpaperPlanner.pickWallpaperAttemptOrder(
                            candidates = retriedCandidates,
                            mode = prefs.wallpaperScheduleMode,
                            hourOfDay = currentHour,
                            lastIndex = prefs.wallpaperLastIndex,
                            forceAdvanceInSameSlot = forceAdvance,
                            lastSlot = prefs.wallpaperLastSlot
                        )
                        for (attempt in retryAttempts) {
                            val decoded = decodeScaledBitmap(Uri.parse(attempt.candidate.uriString))
                            if (decoded != null) {
                                pick = attempt
                                bitmap = decoded
                                break
                            }
                        }
                    }
                }
            }
            if (pick == null || bitmap == null) {
                val msg = if (prefs.wallpaperSourceMode == WallpaperSourceMode.MUZEI_PROVIDER) {
                    "No readable Muzei artwork files available (${attempts.size} checked)"
                } else {
                    "Could not decode ${attempts.first().candidate.displayName}"
                }
                return@withLock Result.failure(IllegalStateException(msg))
            }

            val wallpaperManager = WallpaperManager.getInstance(context)
            val flags = when (prefs.wallpaperTarget) {
                WallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
                WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
            }

            if (flags and WallpaperManager.FLAG_SYSTEM != 0) {
                lastInternalApplyRealtimeMs = SystemClock.elapsedRealtime()
            }
            val applied = runCatching {
                wallpaperManager.setBitmap(bitmap, null, true, flags)
            }

            if (applied.isFailure) {
                bitmap.recycle()
                return@withLock Result.failure(
                    applied.exceptionOrNull() ?: IllegalStateException("Failed to apply wallpaper")
                )
            }

            // Update persisted state & Frosted backdrop strictly AFTER setBitmap succeeds.
            val home = flags and WallpaperManager.FLAG_SYSTEM != 0
            val directSetId = applied.getOrDefault(0)
            val trackedId = runCatching {
                wallpaperManager.getWallpaperId(
                    if (home) WallpaperManager.FLAG_SYSTEM else WallpaperManager.FLAG_LOCK
                )
            }.getOrDefault(directSetId).let { if (it > 0) it else directSetId }
            if (home) {
                lastInternalApplyRealtimeMs = SystemClock.elapsedRealtime()
                if (trackedId > 0) {
                    lastAppliedWallpaperId = trackedId
                }
                runCatching { cacheFrostedBackdrop(bitmap) }.onFailure { purgeFrostedBackdropCache() }
                updateAmbientColorsFrom(
                    runCatching { wallpaperManager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) }.getOrNull()
                )
            }
            if (prefs.wallpaperTarget != WallpaperTarget.LOCK) publishFrostedSnapshot()
            val historyFailure = runCatching { library.recordApplied(bitmap, pick.candidate.displayName, trackedId, flags) }.exceptionOrNull()
            if (historyFailure != null) runCatching { library.invalidateHistory() }
            bitmap.recycle()

            // Top up small Muzei pools AFTER applying the previewed wallpaper, then re-anchor the index.
            var finalCandidates = candidates
            var resolvedIndex = pick.indexInPool
            if (prefs.wallpaperSourceMode == WallpaperSourceMode.MUZEI_PROVIDER &&
                candidates.size < MUZEI_AUTO_FEED_THRESHOLD
            ) {
                val authority = prefs.wallpaperMuzeiAuthority ?: MUZEI_PUBLIC_AUTHORITY
                if (requestAndAwaitNewMuzeiArtwork(timeoutMs = MUZEI_SINGLE_ADVANCE_WAIT_MS) != null) {
                    val reloaded = listMuzeiArtworks(authority)
                    if (reloaded.isNotEmpty()) {
                        finalCandidates = reloaded
                        WallpaperPlanner.resolveIndexForUri(
                            candidates = reloaded,
                            mode = prefs.wallpaperScheduleMode,
                            hourOfDay = currentHour,
                            uriString = pick.candidate.uriString
                        )?.let { resolvedIndex = it }
                    }
                }
            }

            lastPreviewKey = null
            lastPreviewCandidateUri = null
            preferencesRepository.recordWallpaperApplied(
                slot = pick.slotTag,
                index = resolvedIndex,
                appliedAtEpochMs = nowMs,
                systemWallpaperId = if (home) trackedId.takeIf { it > 0 } else null
            )

            val updatedPrefs = prefs.copy(
                wallpaperLastSlot = pick.slotTag,
                wallpaperLastIndex = resolvedIndex,
                wallpaperLastAppliedEpochMs = nowMs
            )
            backdropScope.launch {
                previewMutex.withLock {
                    runCatching {
                        refreshNextWallpaperPreviewFromCandidates(
                            candidates = finalCandidates,
                            prefs = updatedPrefs,
                            skipIfCached = true
                        )
                    }
                }
            }

            Result.success("Applied ${pick.candidate.displayName}" + (historyFailure?.let { " • History unavailable: ${it.message}" } ?: ""))
        }
    }

    private fun refreshNextWallpaperPreviewFromCandidates(
        candidates: List<WallpaperCandidate>,
        prefs: LauncherPreferences,
        skipIfCached: Boolean = false
    ) {
        if (candidates.isEmpty() || prefs.wallpaperSourceMode == WallpaperSourceMode.MANUAL) {
            lastPreviewKey = null
            lastPreviewCandidateUri = null
            _nextWallpaperPreview.value = null
            return
        }
        val attempts = WallpaperPlanner.pickWallpaperAttemptOrder(
            candidates = candidates,
            mode = prefs.wallpaperScheduleMode,
            hourOfDay = LocalTime.now().hour,
            lastIndex = prefs.wallpaperLastIndex,
            forceAdvanceInSameSlot = true,
            lastSlot = prefs.wallpaperLastSlot
        )
        val firstCandidate = attempts.firstOrNull()?.candidate ?: return
        val expectedKey = "${prefs.wallpaperSourceMode}|${firstCandidate.uriString}|${prefs.wallpaperLastIndex}"
        if (skipIfCached && expectedKey == lastPreviewKey && _nextWallpaperPreview.value != null) {
            return
        }
        for (attempt in attempts.take(6)) {
            val thumb = decodeScaledBitmap(
                uri = Uri.parse(attempt.candidate.uriString),
                maxDimPx = NEXT_PREVIEW_MAX_DIM_PX
            )
            if (thumb != null) {
                lastPreviewKey = expectedKey
                lastPreviewCandidateUri = attempt.candidate.uriString
                _nextWallpaperPreview.value = thumb.asImageBitmap()
                return
            }
        }
        lastPreviewKey = null
        lastPreviewCandidateUri = null
        _nextWallpaperPreview.value = null
    }

    fun syncSchedule(prefs: LauncherPreferences) {
        val workManager = WorkManager.getInstance(context)
        val hasSource = when (prefs.wallpaperSourceMode) {
            WallpaperSourceMode.MANUAL -> false
            WallpaperSourceMode.LOCAL_FOLDER -> !prefs.wallpaperFolderUri.isNullOrBlank()
            WallpaperSourceMode.MUZEI_PROVIDER -> !prefs.wallpaperMuzeiAuthority.isNullOrBlank()
        }
        if (!prefs.wallpaperEngineEnabled || !hasSource) {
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
        val sourceKey = when (prefs.wallpaperSourceMode) {
            WallpaperSourceMode.MANUAL -> ""
            WallpaperSourceMode.LOCAL_FOLDER -> prefs.wallpaperFolderUri
            WallpaperSourceMode.MUZEI_PROVIDER -> prefs.wallpaperMuzeiAuthority
        }
        val signature = "${prefs.wallpaperSourceMode}|$sourceKey|${prefs.wallpaperScheduleMode}|$intervalHours"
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

    private fun decodeScaledBitmap(uri: Uri, maxDimPx: Int = MAX_WALLPAPER_DIM_PX): Bitmap? {
        val scheme = uri.scheme?.lowercase()
        if (scheme == "http" || scheme == "https") {
            return null
        }

        // Primary ImageDecoder path (works best for SAF documents)
        val decodedByImageDecoder = runCatching {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val maxSide = max(info.size.width, info.size.height)
                if (maxSide > maxDimPx) {
                    val scale = maxDimPx.toFloat() / maxSide.toFloat()
                    decoder.setTargetSize(
                        (info.size.width * scale).toInt().coerceAtLeast(1),
                        (info.size.height * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
        }.getOrNull()
        if (decodedByImageDecoder != null) return decodedByImageDecoder

        // Stream fallback for MuzeiArtProvider.openFile() ParcelFileDescriptor streams
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val bytes = stream.readBytes()
                decodeSampledBytes(bytes, maxDimPx)
            }
        }.getOrNull()
    }

    private fun decodeSampledBytes(bytes: ByteArray, maxDimPx: Int = MAX_WALLPAPER_DIM_PX): Bitmap? {
        if (bytes.isEmpty()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val maxSide = max(bounds.outWidth, bounds.outHeight)
        var sampleSize = 1
        while (maxSide / sampleSize > maxDimPx * 2) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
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

    private fun updateAmbientColorsFrom(colors: android.app.WallpaperColors?) {
        if (colors == null) { _wallpaperAmbientColors.value = emptyList(); return }
        val palette = listOfNotNull(
            colors.primaryColor.toArgb().let(::Color),
            colors.secondaryColor?.toArgb()?.let(::Color),
            colors.tertiaryColor?.toArgb()?.let(::Color)
        ).distinct()
        if (palette.isNotEmpty()) {
            _wallpaperAmbientColors.value = palette
        }
    }

    private suspend fun loadOrBuildInitialBackdrop() {
        handleSystemWallpaperSync(forceBackdropRebuildIfMissing = true)
    }

    private suspend fun handleSystemWallpaperSync(
        colorsFromCallback: android.app.WallpaperColors? = null,
        forceBackdropRebuildIfMissing: Boolean = false,
        requestRevision: Long = wallpaperRequests.get()
    ) {
        applyMutex.withLock {
            if (requestRevision != wallpaperRequests.get()) return
            try {
                val wm = runCatching { WallpaperManager.getInstance(context) }.getOrNull() ?: return
                val currentSystemId = runCatching { wm.getWallpaperId(WallpaperManager.FLAG_SYSTEM) }.getOrDefault(-1)
                val prefs = preferencesRepository.preferences.first()
                val elapsedSinceInternal = if (lastInternalApplyRealtimeMs > 0L) {
                    (SystemClock.elapsedRealtime() - lastInternalApplyRealtimeMs).coerceAtLeast(0L)
                } else {
                    Long.MAX_VALUE
                }
                // Sidecar library only: never favourite an old copied image as a new external wallpaper.
                if (elapsedSinceInternal > 12_000L) {
                    runCatching {
                        library.reconcileSystemIds(
                            currentSystemId,
                            wm.getWallpaperId(WallpaperManager.FLAG_LOCK)
                        )
                    }
                }
                val isMuzeiLiveWallpaper = runCatching {
                    wm.wallpaperInfo?.packageName == MUZEI_PACKAGE
                }.getOrDefault(false)

                when (
                    WallpaperSyncDecider.evaluate(
                        sourceMode = prefs.wallpaperSourceMode,
                        inMemorySystemId = lastAppliedWallpaperId,
                        persistedSystemId = prefs.wallpaperLastSystemId,
                        currentSystemId = currentSystemId,
                        fromColorsCallback = colorsFromCallback != null,
                        elapsedSinceInternalApplyMs = elapsedSinceInternal,
                        isMuzeiLiveWallpaper = isMuzeiLiveWallpaper
                    )
                ) {
                    WallpaperSyncDecision.INTERNAL_OR_MUZEI_UPDATE -> {
                        if (currentSystemId > 0) {
                            lastAppliedWallpaperId = currentSystemId
                            preferencesRepository.updateWallpaperLastSystemId(currentSystemId)
                        }
                        updateAmbientColorsFrom(
                            runCatching { wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) }.getOrNull()
                        )
                        // Rebuild backdrop for Muzei live-wallpaper updates without wiping an active backdrop to null.
                        if (isMuzeiLiveWallpaper || _frostedBackdrop.value == null) {
                            if (!rebuildBackdropWithoutWiping(wm = wm, prefs = prefs)) purgeFrostedBackdropCache()
                        }
                        return
                    }

                    WallpaperSyncDecision.EXTERNAL_RESET_TO_MANUAL -> {
                        if (currentSystemId > 0) {
                            lastAppliedWallpaperId = currentSystemId
                        }
                        if (currentSystemId > 0) preferencesRepository.updateWallpaperLastSystemId(currentSystemId)

                        updateAmbientColorsFrom(
                            runCatching { wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) }.getOrNull()
                        )
                        val captured = rebuildBackdropWithoutWiping(wm = wm, prefs = prefs, allowMuzeiFallback = false)
                        if (!captured) {
                            // Purge stale previous-wallpaper bitmap so Frosted cards use live translucent ambient glass
                            // rather than leaking an unrelated old wallpaper's blurred imagery.
                            purgeFrostedBackdropCache()
                        }
                        return
                    }

                    WallpaperSyncDecision.INIT_KNOWN_ID -> {
                        if (currentSystemId > 0) {
                            lastAppliedWallpaperId = currentSystemId
                            preferencesRepository.updateWallpaperLastSystemId(currentSystemId)
                        }
                    }

                    WallpaperSyncDecision.NO_OP -> Unit
                }

                if (colorsFromCallback != null) {
                    updateAmbientColorsFrom(runCatching { wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) }.getOrNull())
                }

                if (forceBackdropRebuildIfMissing && _frostedBackdrop.value == null) {
                    val cacheFile = File(context.filesDir, FROSTED_BACKDROP_FILE)
                    if (cacheFile.exists()) {
                        val decoded = runCatching { BitmapFactory.decodeFile(cacheFile.absolutePath) }.getOrNull()
                        if (decoded != null) {
                            prepareMaterialBackdrops(decoded)
                            return
                        }
                    }
                    if (!rebuildBackdropWithoutWiping(wm = wm, prefs = prefs)) purgeFrostedBackdropCache()
                }
            } finally {
                // A new request invalidates in-flight captures. Its queued update will publish instead.
                if (requestRevision == wallpaperRequests.get()) publishFrostedSnapshot()
            }
        }
    }

    private fun purgeFrostedBackdropCache() {
        lightMaterialBackdrop = null
        darkMaterialBackdrop = null
        _frostedBackdrop.value = null
        runCatching {
            val cacheFile = File(context.filesDir, FROSTED_BACKDROP_FILE)
            if (cacheFile.exists()) {
                cacheFile.delete()
            }
        }
    }

    private fun rebuildBackdropWithoutWiping(
        wm: WallpaperManager,
        prefs: LauncherPreferences,
        allowMuzeiFallback: Boolean = true
    ): Boolean {
        if (tryCaptureSystemWallpaperBackdrop(wm)) {
            return true
        }
        if (allowMuzeiFallback && prefs.wallpaperSourceMode == WallpaperSourceMode.MUZEI_PROVIDER) {
            return tryCaptureMuzeiProviderBackdrop()
        }
        return false
    }

    private fun tryCaptureMuzeiProviderBackdrop(): Boolean {
        val artworkUri = Uri.parse("content://$MUZEI_PUBLIC_AUTHORITY/artwork")
        val candidates = mutableListOf<WallpaperCandidate>()
        queryProviderUri(artworkUri, sourceFilter = null, out = candidates, maxResults = 4)
        for (candidate in candidates) {
            val bmp = decodeScaledBitmap(Uri.parse(candidate.uriString))
            if (bmp != null) {
                cacheFrostedBackdrop(bmp)
                bmp.recycle()
                return true
            }
        }
        val liveBmp = decodeScaledBitmap(artworkUri) ?: return false
        cacheFrostedBackdrop(liveBmp)
        liveBmp.recycle()
        return true
    }

    // Broad storage/internal wallpaper permissions are intentionally omitted to keep BoringLauncher
    // offline and minimally privileged; failures are caught safely and fall back to ambient colors.
    @android.annotation.SuppressLint("MissingPermission")
    private fun tryCaptureSystemWallpaperBackdrop(wm: WallpaperManager): Boolean {
        runCatching {
            wm.getWallpaperFile(WallpaperManager.FLAG_SYSTEM)?.use { pfd ->
                BitmapFactory.decodeFileDescriptor(pfd.fileDescriptor)
            }
        }.getOrNull()?.let { bmp ->
            cacheFrostedBackdrop(bmp)
            bmp.recycle()
            return true
        }
        val drawable = runCatching { wm.peekDrawable() ?: wm.peekFastDrawable() ?: wm.drawable }.getOrNull()
            ?: return false
        val w = drawable.intrinsicWidth.coerceIn(1, 540)
        val h = drawable.intrinsicHeight.coerceIn(1, 1200)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, w, h)
        drawable.draw(canvas)
        cacheFrostedBackdrop(bmp)
        bmp.recycle()
        return true
    }

    private fun cacheFrostedBackdrop(source: Bitmap) {
        val targetWidth = 320
        val scale = (targetWidth.toFloat() / source.width.coerceAtLeast(1).toFloat()).coerceAtMost(1f)
        val w = (source.width * scale).toInt().coerceIn(64, 420)
        val h = (source.height * scale).toInt().coerceIn(64, 960)
        val scaled = Bitmap.createScaledBitmap(source, w, h, true)
        val blurred = fastBoxBlur(scaled, radius = 22, passes = 3)
        if (scaled !== source && scaled !== blurred) {
            scaled.recycle()
        }
        prepareMaterialBackdrops(blurred)
        updateAmbientColorsFrom(runCatching { android.app.WallpaperColors.fromBitmap(blurred) }.getOrNull())
        runCatching {
            FileOutputStream(File(context.filesDir, FROSTED_BACKDROP_FILE)).use { out ->
                blurred.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
        }
    }

    private fun fastBoxBlur(src: Bitmap, radius: Int, passes: Int): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        val temp = IntArray(w * h)
        val div = radius * 2 + 1
        repeat(passes) {
            // Horizontal pass
            for (y in 0 until h) {
                val rowOff = y * w
                var rSum = 0
                var gSum = 0
                var bSum = 0
                for (i in -radius..radius) {
                    val px = pixels[rowOff + i.coerceIn(0, w - 1)]
                    rSum += (px ushr 16) and 0xFF
                    gSum += (px ushr 8) and 0xFF
                    bSum += px and 0xFF
                }
                for (x in 0 until w) {
                    temp[rowOff + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                    val addPx = pixels[rowOff + (x + radius + 1).coerceAtMost(w - 1)]
                    val remPx = pixels[rowOff + (x - radius).coerceAtLeast(0)]
                    rSum += ((addPx ushr 16) and 0xFF) - ((remPx ushr 16) and 0xFF)
                    gSum += ((addPx ushr 8) and 0xFF) - ((remPx ushr 8) and 0xFF)
                    bSum += (addPx and 0xFF) - (remPx and 0xFF)
                }
            }
            // Vertical pass
            for (x in 0 until w) {
                var rSum = 0
                var gSum = 0
                var bSum = 0
                for (i in -radius..radius) {
                    val px = temp[i.coerceIn(0, h - 1) * w + x]
                    rSum += (px ushr 16) and 0xFF
                    gSum += (px ushr 8) and 0xFF
                    bSum += px and 0xFF
                }
                for (y in 0 until h) {
                    pixels[y * w + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                    val addPx = temp[(y + radius + 1).coerceAtMost(h - 1) * w + x]
                    val remPx = temp[(y - radius).coerceAtLeast(0) * w + x]
                    rSum += ((addPx ushr 16) and 0xFF) - ((remPx ushr 16) and 0xFF)
                    gSum += ((addPx ushr 8) and 0xFF) - ((remPx ushr 8) and 0xFF)
                    bSum += (addPx and 0xFF) - (remPx and 0xFF)
                }
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    companion object {
        private const val MUZEI_PACKAGE = "net.nurik.roman.muzei"
        private const val MUZEI_TASKER_RECEIVER = "com.google.android.apps.muzei.tasker.TaskerActionReceiver"
        private const val MUZEI_TASKER_FIRE_ACTION = "com.twofortyfouram.locale.intent.action.FIRE_SETTING"
        private const val MUZEI_PUBLIC_AUTHORITY = "com.google.android.apps.muzei"
        private const val FROSTED_BACKDROP_FILE = "frosted_backdrop.jpg"
        private const val WORK_NAME = "boring_launcher_wallpaper_rotation"
        private const val MAX_WALLPAPER_DIM_PX = 2560
        private const val NEXT_PREVIEW_MAX_DIM_PX = 320
        private const val MAX_MUZEI_CANDIDATES = 200
        private const val MUZEI_AUTO_FEED_THRESHOLD = 20
        private const val MUZEI_BATCH_LOAD_COUNT = 25
        private const val MUZEI_POLL_INTERVAL_MS = 220L
        private const val MUZEI_SINGLE_ADVANCE_WAIT_MS = 1_400L
        private const val MUZEI_BATCH_STEP_WAIT_MS = 2_200L
        private const val MIN_AUTO_SWITCH_COOLDOWN_MS = 120_000L // 2 minutes anti-bounce guard
        private const val INTERVAL_TOLERANCE_MS = 120_000L // 2 minutes WorkManager jitter margin
    }
}
