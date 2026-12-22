package com.susobhandash.boringlauncher.data.backup

import android.content.Context
import com.susobhandash.boringlauncher.core.model.DeviceFormFactor
import com.susobhandash.boringlauncher.core.model.GridSpec
import com.susobhandash.boringlauncher.core.model.HomePlacementSolver
import com.susobhandash.boringlauncher.core.model.LayoutProfile
import com.susobhandash.boringlauncher.core.model.LayoutProfileCodec
import com.susobhandash.boringlauncher.core.model.LayoutProfileScope
import com.susobhandash.boringlauncher.core.model.LayoutProfileStyle
import com.susobhandash.boringlauncher.data.db.LauncherDao
import com.susobhandash.boringlauncher.data.db.PlacementItemType
import com.susobhandash.boringlauncher.data.preferences.LauncherPreferences
import com.susobhandash.boringlauncher.data.preferences.LauncherPreferencesRepository
import com.susobhandash.boringlauncher.data.workspace.LauncherWorkspaceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Device-local atomic JSON store for saved orientation-scoped layout & style profiles.
 * Third-party APP_WIDGETs are skipped cleanly on capture/apply because Android host IDs
 * cannot be reliably re-bound across independent profile snapshots.
 */
class LayoutProfileStore(
    context: Context,
    private val preferencesRepository: LauncherPreferencesRepository,
    private val workspaceRepository: LauncherWorkspaceRepository
) {
    private val mutex = Mutex()
    private val dir = File(context.applicationContext.filesDir, "layout_profiles")
    private val file = File(dir, "profiles.json")

    private val _profiles = MutableStateFlow<List<LayoutProfile>>(emptyList())
    val profiles: StateFlow<List<LayoutProfile>> = _profiles.asStateFlow()

    suspend fun loadIfNeeded() = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (_profiles.value.isNotEmpty() || !file.exists()) return@withLock
            val raw = runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
            _profiles.value = LayoutProfileCodec.decodeList(raw)
                .sortedByDescending { it.updatedAtEpochMs }
        }
    }

    suspend fun captureAndSave(
        name: String,
        scope: LayoutProfileScope,
        formFactor: DeviceFormFactor,
        grid: GridSpec,
        prefs: LauncherPreferences,
        overwriteId: String? = null
    ): LayoutProfile = withContext(Dispatchers.IO) {
        val allPlacements = workspaceRepository.getPlacementsSnapshot(formFactor)
        val skippedTopLevel = allPlacements.count { it.itemType == PlacementItemType.APP_WIDGET.name }
        val keptPlacements = allPlacements.filterNot { it.itemType == PlacementItemType.APP_WIDGET.name }
        val keptPlacementIds = keptPlacements.map { it.id }.toSet()

        val folderIds = keptPlacements
            .filter { it.itemType == PlacementItemType.FOLDER.name }
            .mapNotNull { it.folderId }
            .toSet()
        val folders = workspaceRepository.getAllFoldersSnapshot().filter { it.id in folderIds }
        val folderItems = workspaceRepository.getAllFolderItemsSnapshot().filter { it.folderId in folderIds }

        val allStackItems = workspaceRepository.getAllWidgetStackItemsSnapshot()
        val scopedStackItems = allStackItems.filter { it.stackPlacementId in keptPlacementIds }
        val skippedStackWidgets = scopedStackItems.count { it.itemType == PlacementItemType.APP_WIDGET.name }
        val keptStackItems = scopedStackItems.filterNot { it.itemType == PlacementItemType.APP_WIDGET.name }
        val keptStackIds = keptStackItems.map { it.id }.toSet()

        val notes = workspaceRepository.getAllScribbleNotesSnapshot().filter { note ->
            when {
                note.placementId <= LauncherDao.STACK_SCRIBBLE_ID_OFFSET -> {
                    val itemId = -note.placementId + LauncherDao.STACK_SCRIBBLE_ID_OFFSET
                    itemId in keptStackIds
                }
                note.placementId < 0L -> false
                else -> note.placementId in keptPlacementIds
            }
        }

        val profile = LayoutProfile(
            id = overwriteId ?: UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "${scope.displayName} Profile" },
            scope = scope,
            updatedAtEpochMs = System.currentTimeMillis(),
            grid = grid,
            style = LayoutProfileStyle(
                surfaceStyle = prefs.surfaceStyle,
                iconShape = prefs.iconShape,
                iconScale = prefs.iconScale,
                drawerIconScale = prefs.drawerIconScale,
                iconPackPackage = prefs.iconPackPackage,
                useSeparateDrawerIconPack = prefs.useSeparateDrawerIconPack,
                drawerIconPackPackage = prefs.drawerIconPackPackage,
                themedIconsEnabled = prefs.themedIconsEnabled,
                fontPreset = prefs.fontPreset,
                customFontName = prefs.customFontName,
                fontScale = prefs.fontScale,
                showHomeLabels = prefs.showHomeLabels,
                neonPrimaryArgb = prefs.neonPrimaryArgb,
                dockEnabled = prefs.dockEnabled,
                dockStyle = prefs.dockStyle,
                dockBackground = prefs.dockBackground,
                dockOpacity = prefs.dockOpacity,
                dockCorners = prefs.dockCorners,
                dockShowLabels = prefs.dockShowLabels,
                wallpaperScrimAlpha = prefs.wallpaperScrimAlpha,
                wallpaperBlurDp = prefs.wallpaperBlurDp,
                adaptiveSmokedFrost = prefs.adaptiveSmokedFrost
            ),
            placements = keptPlacements,
            folders = folders,
            folderItems = folderItems,
            widgetStackItems = keptStackItems,
            scribbleNotes = notes,
            skippedAppWidgetsCount = skippedTopLevel + skippedStackWidgets
        )

        mutex.withLock {
            val current = _profiles.value.toMutableList()
            val idx = current.indexOfFirst { it.id == profile.id }
            if (idx >= 0) current[idx] = profile else current.add(0, profile)
            val sorted = current.sortedByDescending { it.updatedAtEpochMs }
            persistLocked(sorted)
            _profiles.value = sorted
        }
        profile
    }

    suspend fun renameProfile(id: String, newName: String) = withContext(Dispatchers.IO) {
        val cleaned = newName.trim()
        if (cleaned.isEmpty()) return@withContext
        mutex.withLock {
            val updated = _profiles.value.map {
                if (it.id == id) it.copy(name = cleaned, updatedAtEpochMs = System.currentTimeMillis()) else it
            }.sortedByDescending { it.updatedAtEpochMs }
            persistLocked(updated)
            _profiles.value = updated
        }
    }

    suspend fun deleteProfile(id: String) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val updated = _profiles.value.filterNot { it.id == id }
            persistLocked(updated)
            _profiles.value = updated
        }
    }

    suspend fun applyProfile(
        profile: LayoutProfile,
        targetFormFactor: DeviceFormFactor
    ) = withContext(Dispatchers.IO) {
        val safeGrid = profile.grid.copy(
            columns = profile.grid.columns.coerceIn(
                GridSpec.MIN_GRID_COLUMNS,
                com.susobhandash.boringlauncher.core.model.DeviceProfileDefaults.maxColumnsFor(targetFormFactor)
            ),
            rows = profile.grid.rows.coerceIn(
                GridSpec.MIN_GRID_ROWS,
                com.susobhandash.boringlauncher.core.model.DeviceProfileDefaults.maxRowsFor(targetFormFactor)
            ),
            dockCapacity = profile.grid.dockCapacity.coerceIn(
                1,
                com.susobhandash.boringlauncher.core.model.DeviceProfileDefaults.maxDockFor(targetFormFactor)
            )
        )
        val reflowed = HomePlacementSolver.reflowPlacementsToGrid(profile.placements, safeGrid)
        workspaceRepository.replaceScopePlacementsFromProfile(
            formFactor = targetFormFactor,
            folders = profile.folders,
            folderItems = profile.folderItems,
            placements = reflowed,
            scribbleNotes = profile.scribbleNotes,
            widgetStackItems = profile.widgetStackItems
        )
        val s = profile.style
        preferencesRepository.applyProfileStyleAndGrid(
            formFactor = targetFormFactor,
            grid = safeGrid,
            surfaceStyle = s.surfaceStyle,
            iconShape = s.iconShape,
            iconScale = s.iconScale,
            drawerIconScale = s.drawerIconScale,
            iconPackPackage = s.iconPackPackage,
            useSeparateDrawerIconPack = s.useSeparateDrawerIconPack,
            drawerIconPackPackage = s.drawerIconPackPackage,
            themedIconsEnabled = s.themedIconsEnabled,
            fontPreset = s.fontPreset,
            customFontName = s.customFontName,
            fontScale = s.fontScale,
            showHomeLabels = s.showHomeLabels,
            neonPrimaryArgb = s.neonPrimaryArgb,
            dockEnabled = s.dockEnabled,
            dockStyle = s.dockStyle,
            dockBackground = s.dockBackground,
            dockOpacity = s.dockOpacity,
            dockCorners = s.dockCorners,
            dockShowLabels = s.dockShowLabels,
            wallpaperScrimAlpha = s.wallpaperScrimAlpha,
            wallpaperBlurDp = s.wallpaperBlurDp,
            adaptiveSmokedFrost = s.adaptiveSmokedFrost
        )
    }

    private fun persistLocked(list: List<LayoutProfile>) {
        if (!dir.exists()) dir.mkdirs()
        val tmp = File(dir, "profiles.json.tmp")
        tmp.writeText(LayoutProfileCodec.encodeList(list), Charsets.UTF_8)
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
            tmp.delete()
        }
    }
}
