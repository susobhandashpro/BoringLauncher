package com.susobhandash.boringlauncher.ui.home

import android.app.Activity
import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.provider.AlarmClock
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.susobhandash.boringlauncher.core.model.AppKey
import com.susobhandash.boringlauncher.core.model.DeviceFormFactor
import com.susobhandash.boringlauncher.core.model.DeviceProfileDefaults
import com.susobhandash.boringlauncher.core.model.DockBackgroundPreset
import com.susobhandash.boringlauncher.core.model.DockCornerPreset
import com.susobhandash.boringlauncher.core.model.DockStylePreset
import com.susobhandash.boringlauncher.core.model.DrawerViewMode
import com.susobhandash.boringlauncher.core.model.FontFamilyPreset
import com.susobhandash.boringlauncher.core.model.GridSpec
import com.susobhandash.boringlauncher.core.model.HomePlacementSolver
import com.susobhandash.boringlauncher.core.model.IconShapePreset
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.core.model.SurfaceStyle
import com.susobhandash.boringlauncher.core.model.WallpaperScheduleMode
import com.susobhandash.boringlauncher.core.model.WallpaperTarget
import com.susobhandash.boringlauncher.data.apps.InstalledAppsRepository
import com.susobhandash.boringlauncher.data.db.AppOverrideEntity
import com.susobhandash.boringlauncher.data.db.BuiltinWidgetType
import com.susobhandash.boringlauncher.data.db.FolderEntity
import com.susobhandash.boringlauncher.data.db.FolderItemEntity
import com.susobhandash.boringlauncher.data.db.HomePlacementEntity
import com.susobhandash.boringlauncher.data.db.PlacementContainer
import com.susobhandash.boringlauncher.data.db.PlacementItemType
import com.susobhandash.boringlauncher.data.db.ScribbleNoteEntity
import com.susobhandash.boringlauncher.data.preferences.LauncherPreferences
import com.susobhandash.boringlauncher.data.wallpaper.WallpaperEngine
import com.susobhandash.boringlauncher.data.widgets.LauncherWidgetHost
import com.susobhandash.boringlauncher.data.widgets.WidgetProviderEntry
import com.susobhandash.boringlauncher.data.workspace.LauncherWorkspaceRepository
import com.susobhandash.boringlauncher.system.LauncherSystemActions
import com.susobhandash.boringlauncher.system.TorchController
import com.susobhandash.boringlauncher.ui.components.AppActionSheet
import com.susobhandash.boringlauncher.ui.components.AppIconTile
import com.susobhandash.boringlauncher.ui.drawer.AppDrawerOverlay
import com.susobhandash.boringlauncher.ui.folders.FolderActionSheet
import com.susobhandash.boringlauncher.ui.folders.FolderPopupDialog
import com.susobhandash.boringlauncher.ui.folders.FolderTile
import com.susobhandash.boringlauncher.ui.settings.LauncherSettingsSheet
import com.susobhandash.boringlauncher.ui.shelf.LeftShelfPage
import com.susobhandash.boringlauncher.ui.shelf.SHELF_NOTE_PLACEMENT_ID
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.ui.theme.FrostedGlassBackdropLayer
import com.susobhandash.boringlauncher.ui.theme.adaptiveCardCorner
import com.susobhandash.boringlauncher.ui.theme.neonGlowBorder
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics
import com.susobhandash.boringlauncher.ui.theme.rememberExpressivePressShape
import com.susobhandash.boringlauncher.ui.theme.rememberSurfaceBrushes
import com.susobhandash.boringlauncher.ui.theme.tactilePressScale
import com.susobhandash.boringlauncher.ui.widgets.ClockWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.ClockWidgetConfig
import com.susobhandash.boringlauncher.ui.widgets.HostedAppWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.PhotoSliderConfig
import com.susobhandash.boringlauncher.ui.widgets.PhotoSliderWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.QuickActionsWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.ScribbleEditorDialog
import com.susobhandash.boringlauncher.ui.widgets.ScribblePadWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.WidgetActionSheet
import com.susobhandash.boringlauncher.ui.widgets.WidgetAppearanceConfig
import com.susobhandash.boringlauncher.ui.widgets.WidgetPickerSheet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

private data class SelectedAppTarget(
    val app: InstalledApp,
    val placement: HomePlacementEntity?
)

private data class OpenFolderState(
    val folderId: Long,
    val placement: HomePlacementEntity,
    val startInCustomizeMode: Boolean = false
)

private data class FolderActionTarget(
    val folder: FolderEntity,
    val placement: HomePlacementEntity
)

private data class PendingMoveCollision(
    val moving: HomePlacementEntity?,
    val movingDrawerApp: InstalledApp? = null,
    val target: HomePlacementEntity,
    val targetContainer: PlacementContainer,
    val pageIndex: Int,
    val column: Int,
    val row: Int,
    val dockSlot: Int
)

private sealed interface DragSource {
    data class Placed(val placement: HomePlacementEntity) : DragSource
    data class DrawerApp(val app: InstalledApp) : DragSource
}

private data class DragSession(
    val source: DragSource,
    val pointerWindowPos: Offset,
    val label: String,
    val spanCols: Int = 1,
    val spanRows: Int = 1,
    val grabColOffset: Int = 0,
    val grabRowOffset: Int = 0
) {
    val isApp: Boolean
        get() = when (source) {
            is DragSource.Placed -> source.placement.itemType == PlacementItemType.APP.name
            is DragSource.DrawerApp -> true
        }
    val placementIdOrNull: Long?
        get() = (source as? DragSource.Placed)?.placement?.id
    val appKeyOrNull: String?
        get() = when (source) {
            is DragSource.Placed -> if (source.placement.itemType == PlacementItemType.APP.name) {
                AppKey.build(source.placement.userSerial, source.placement.packageName, source.placement.activityName)
            } else {
                null
            }
            is DragSource.DrawerApp -> source.app.appKey
        }
    val isFolder: Boolean
        get() = source is DragSource.Placed && source.placement.itemType == PlacementItemType.FOLDER.name
}

/**
 * Adaptive Home screen supporting:
 * - True long-press drag-and-drop across Home pages and Dock (apps, folders, widgets)
 * - Live draggable edge-resize handles on Folders and Widgets
 * - Fixed-position action sheets for muscle memory, inside-border folder labels & custom shapes/bgs
 * - Pull-down-at-top App Drawer dismissal & accordion Launcher Settings
 */
@Composable
fun HomeShellScreen(
    preferences: LauncherPreferences,
    appsRepository: InstalledAppsRepository,
    workspaceRepository: LauncherWorkspaceRepository,
    widgetHost: LauncherWidgetHost,
    torchController: TorchController,
    wallpaperEngine: WallpaperEngine,
    isDefaultHome: Boolean,
    isAccessibilityEnabled: Boolean,
    onSelectSurfaceStyle: (SurfaceStyle) -> Unit,
    onSetReducedEffects: (Boolean) -> Unit,
    onSetCompactDrawerLabels: (Boolean) -> Unit,
    onSelectNeonPrimary: (Long) -> Unit,
    onSelectIconPack: (String?) -> Unit,
    onSetUseSeparateDrawerIconPack: (Boolean) -> Unit,
    onSelectDrawerIconPack: (String?) -> Unit,
    onSetThemedIcons: (Boolean) -> Unit,
    onSelectIconShape: (IconShapePreset) -> Unit,
    onSetIconScale: (Float) -> Unit,
    onSelectFontPreset: (FontFamilyPreset) -> Unit,
    onImportCustomFont: () -> Unit,
    onSetFontScale: (Float) -> Unit,
    onSetShowHomeLabels: (Boolean) -> Unit,
    onSetDockEnabled: (Boolean) -> Unit,
    onSelectDockStyle: (DockStylePreset) -> Unit,
    onSelectDockBackground: (DockBackgroundPreset) -> Unit,
    onSetDockOpacity: (Float) -> Unit,
    onSelectDockCorners: (DockCornerPreset) -> Unit,
    onSetDockShowLabels: (Boolean) -> Unit,
    onSelectDrawerViewMode: (DrawerViewMode) -> Unit,
    onSelectLastDrawerCategory: (Long?) -> Unit,
    onSetShowDrawerCategoryLabels: (Boolean) -> Unit,
    onSetWallpaperEnabled: (Boolean) -> Unit,
    onSelectWallpaperSourceMode: (com.susobhandash.boringlauncher.core.model.WallpaperSourceMode) -> Unit,
    onPickWallpaperFolder: () -> Unit,
    onSelectMuzeiProvider: (String?, String?) -> Unit,
    onSelectWallpaperMode: (WallpaperScheduleMode) -> Unit,
    onSelectWallpaperInterval: (Int) -> Unit,
    onSelectWallpaperTarget: (WallpaperTarget) -> Unit,
    onSelectWallpaperScrim: (Float) -> Unit,
    onSelectWallpaperBlur: (Float) -> Unit,
    onApplyWallpaperNow: () -> Unit,
    onSetShelfEnabled: (Boolean) -> Unit,
    onToggleShelfCardHidden: (String, Boolean) -> Unit,
    onUpdateGrid: (DeviceFormFactor, GridSpec) -> Unit,
    onSetDoubleTapToLock: (Boolean) -> Unit,
    onSetSwipeDownNotifications: (Boolean) -> Unit,
    onRequestAddAppWidget: (WidgetProviderEntry, DeviceFormFactor, GridSpec, Int, Boolean) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onRequestDefaultHome: () -> Unit,
    onOpenHomeSettings: () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val formFactor = remember(configuration.smallestScreenWidthDp) {
        DeviceProfileDefaults.resolveFormFactor(configuration.smallestScreenWidthDp)
    }
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val storedGrid = preferences.gridFor(formFactor)
    val activeGrid = remember(storedGrid, formFactor, isLandscape) {
        if (formFactor == DeviceFormFactor.TABLET && isLandscape) {
            storedGrid.copy(columns = maxOf(storedGrid.columns, 7), rows = minOf(storedGrid.rows, 5))
        } else {
            storedGrid
        }
    }

    val apps by appsRepository.apps.collectAsStateWithLifecycle()
    val appsByKey = remember(apps) { apps.associateBy { it.appKey } }
    val placements by workspaceRepository.observePlacements(formFactor)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val foldersMap by workspaceRepository.observeFoldersMap()
        .collectAsStateWithLifecycle(initialValue = emptyMap())
    val folderItemsMap by workspaceRepository.observeFolderItemsMap()
        .collectAsStateWithLifecycle(initialValue = emptyMap())
    val categories by workspaceRepository.observeCategories()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val overrides by workspaceRepository.observeOverridesMap()
        .collectAsStateWithLifecycle(initialValue = emptyMap())
    val scribbleNotes by workspaceRepository.observeScribbleNotesMap()
        .collectAsStateWithLifecycle(initialValue = emptyMap())
    val isTorchOn by torchController.isTorchOn.collectAsStateWithLifecycle()

    var showSettings by remember { mutableStateOf(false) }
    var showWidgetPicker by remember { mutableStateOf(false) }
    var widgetPickerForShelf by remember { mutableStateOf(false) }
    var showDrawer by remember { mutableStateOf(false) }
    var pendingPhotoSliderPlacementId by remember { mutableStateOf<Long?>(null) }
    var showAccessibilityPrompt by remember { mutableStateOf(false) }
    var selectedTarget by remember { mutableStateOf<SelectedAppTarget?>(null) }
    var openFolderState by remember { mutableStateOf<OpenFolderState?>(null) }
    var folderActionTarget by remember { mutableStateOf<FolderActionTarget?>(null) }
    var widgetActionTarget by remember { mutableStateOf<HomePlacementEntity?>(null) }
    var editingScribblePlacementId by remember { mutableStateOf<Long?>(null) }
    var movingPlacement by remember { mutableStateOf<HomePlacementEntity?>(null) }
    var resizingPlacementId by remember { mutableStateOf<Long?>(null) }
    var pendingCollision by remember { mutableStateOf<PendingMoveCollision?>(null) }
    val folderBoundsMap = remember { mutableStateMapOf<Long, Rect>() }

    var homeGridBounds by remember { mutableStateOf<Rect?>(null) }
    var dockBounds by remember { mutableStateOf<Rect?>(null) }
    var dragSession by remember { mutableStateOf<DragSession?>(null) }
    var dragPagingTarget by remember { mutableStateOf<Int?>(null) }
    var dragReleasePending by remember { mutableStateOf(false) }
    var showHomePageMenu by remember { mutableStateOf(false) }
    var holdArmedForDrag by remember { mutableStateOf(false) }

    val hasShelf = preferences.shelfEnabled
    val shelfOffset = if (hasShelf) 1 else 0
    val totalPagerPages = activeGrid.pageCount + shelfOffset
    val pagerState = rememberPagerState(
        initialPage = shelfOffset,
        pageCount = { totalPagerPages }
    )
    val isOnShelf = hasShelf && pagerState.currentPage == 0
    val currentHomePage = if (hasShelf) {
        (pagerState.currentPage - 1).coerceIn(0, activeGrid.pageCount - 1)
    } else {
        pagerState.currentPage.coerceIn(0, activeGrid.pageCount - 1)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val tokens = BoringThemeTokens.surfaces
    val haptics = rememberBoringHaptics()
    val quietEffects = BoringThemeTokens.reducedEffects
    val density = LocalDensity.current

    val photoSliderFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        val targetId = pendingPhotoSliderPlacementId
        pendingPhotoSliderPlacementId = null
        if (treeUri != null && targetId != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            scope.launch {
                val folderName = wallpaperEngine.resolveFolderDisplayName(treeUri)
                val existingJson = placements.firstOrNull { it.id == targetId }?.widgetConfigJson
                val updated = PhotoSliderConfig.parse(existingJson).copy(
                    folderUri = treeUri.toString(),
                    folderName = folderName
                )
                workspaceRepository.updateWidgetConfig(targetId, updated.toJson())
            }
        }
    }

    val homePlacements = remember(placements) {
        placements.filter { it.container == PlacementContainer.HOME.name }
    }
    val shelfPlacements = remember(placements) {
        placements.filter { it.container == PlacementContainer.SHELF.name }
            .sortedBy { it.row }
    }
    val dockPlacements = remember(placements) {
        placements.filter { it.container == PlacementContainer.DOCK.name }
            .associateBy { it.dockSlot }
    }
    val foldersList = remember(foldersMap) { foldersMap.values.toList() }

    LaunchedEffect(hasShelf) {
        if (hasShelf && pagerState.currentPage == 0 && homePlacements.isNotEmpty()) {
            pagerState.scrollToPage(1)
        }
    }

    LaunchedEffect(preferences.dockEnabled) {
        if (!preferences.dockEnabled) {
            dockBounds = null
        }
    }

    val dragTarget = remember(
        dragSession,
        homeGridBounds,
        dockBounds,
        activeGrid,
        currentHomePage,
        isOnShelf,
        preferences.dockEnabled,
        pagerState.isScrollInProgress,
        dragPagingTarget
    ) {
        val active = dragSession ?: return@remember null
        if (pagerState.isScrollInProgress || dragPagingTarget != null) return@remember null
        val allowDock = preferences.dockEnabled && (active.isApp || active.isFolder) &&
            active.spanCols == 1 && active.spanRows == 1
        DropTargetSolver.resolveTarget(
            windowPos = active.pointerWindowPos,
            homeGridBounds = if (isOnShelf) null else homeGridBounds,
            dockBounds = dockBounds,
            grid = activeGrid,
            currentPage = currentHomePage,
            allowDock = allowDock,
            spanCols = active.spanCols,
            spanRows = active.spanRows,
            grabColOffset = active.grabColOffset,
            grabRowOffset = active.grabRowOffset
        )
    }

    fun edgeDirection(): Int {
        val session = dragSession ?: return 0
        if (dragReleasePending) return 0
        val bounds = homeGridBounds ?: return 0
        val margin = with(density) { 36.dp.toPx() }
        if (session.pointerWindowPos.y !in bounds.top..bounds.bottom) return 0
        return when {
            session.pointerWindowPos.x < bounds.left + margin && pagerState.settledPage > shelfOffset -> -1
            session.pointerWindowPos.x > bounds.right - margin && pagerState.settledPage < totalPagerPages - 1 -> 1
            else -> 0
        }
    }
    val dragEdgeDirection = edgeDirection()
    // Key only by session identity and page topology, NEVER currentPage/direction.
    LaunchedEffect(dragSession?.source, shelfOffset, totalPagerPages) {
        if (dragSession == null) return@LaunchedEffect
        while (dragSession != null) {
            val direction = snapshotFlow { edgeDirection() }.first { it != 0 }
            delay(360L)
            if (edgeDirection() != direction) continue
            val destination = (pagerState.settledPage + direction).coerceIn(shelfOffset, totalPagerPages - 1)
            if (destination == pagerState.settledPage) continue
            dragPagingTarget = destination
            try {
                pagerState.animateScrollToPage(destination, animationSpec = tween(if (quietEffects) 0 else 300))
                // Explicitly settle the offset before resolving the destination footprint.
                pagerState.scrollToPage(destination)
                haptics.tick()
            } finally {
                // Cancellation (Back, gesture cancellation, topology change) must never
                // strand the pager at a fractional offset either. No placement is saved here.
                withContext(NonCancellable) {
                    pagerState.scrollToPage(destination.coerceIn(0, pagerState.pageCount - 1))
                }
                dragPagingTarget = null
            }
            delay(520L) // intentional dwell before traversing another complete page
        }
    }

    fun startPlacedDrag(placement: HomePlacementEntity, winPos: Offset) {
        haptics.dragStart()
        dragReleasePending = false
        movingPlacement = null
        resizingPlacementId = null
        val spanCols = placement.spanCols.coerceIn(1, activeGrid.columns)
        val spanRows = placement.spanRows.coerceIn(1, activeGrid.rows)
        val bounds = homeGridBounds
        var grabCol = 0
        var grabRow = 0
        if (bounds != null && placement.container == PlacementContainer.HOME.name && (spanCols > 1 || spanRows > 1)) {
            val relX = ((winPos.x - bounds.left) / bounds.width.coerceAtLeast(1f)).coerceIn(0f, 0.999f)
            val relY = ((winPos.y - bounds.top) / bounds.height.coerceAtLeast(1f)).coerceIn(0f, 0.999f)
            val pointerCol = (relX * activeGrid.columns).toInt().coerceIn(0, activeGrid.columns - 1)
            val pointerRow = (relY * activeGrid.rows).toInt().coerceIn(0, activeGrid.rows - 1)
            grabCol = (pointerCol - placement.column).coerceIn(0, spanCols - 1)
            grabRow = (pointerRow - placement.row).coerceIn(0, spanRows - 1)
        }
        dragSession = DragSession(
            source = DragSource.Placed(placement),
            pointerWindowPos = winPos,
            label = resolvePlacementTitle(placement, foldersMap, appsByKey, widgetHost),
            spanCols = spanCols,
            spanRows = spanRows,
            grabColOffset = grabCol,
            grabRowOffset = grabRow
        )
    }

    fun finishDragDrop(finalWindowPos: Offset) {
        val session = dragSession ?: return
        if (dragPagingTarget != null || pagerState.isScrollInProgress) {
            if (!dragReleasePending) {
                dragReleasePending = true
                scope.launch {
                    snapshotFlow { dragPagingTarget == null && !pagerState.isScrollInProgress }.first { it }
                    if (dragSession?.source == session.source) finishDragDrop(finalWindowPos)
                }
            }
            return
        }
        dragReleasePending = false
        dragSession = null
        val allowDock = preferences.dockEnabled && (session.isApp || session.isFolder) &&
            session.spanCols == 1 && session.spanRows == 1
        val target = DropTargetSolver.resolveTarget(
            windowPos = finalWindowPos,
            homeGridBounds = if (isOnShelf) null else homeGridBounds,
            dockBounds = dockBounds,
            grid = activeGrid,
            currentPage = (pagerState.settledPage - shelfOffset).coerceIn(0, activeGrid.pageCount - 1),
            allowDock = allowDock,
            spanCols = session.spanCols,
            spanRows = session.spanRows,
            grabColOffset = session.grabColOffset,
            grabRowOffset = session.grabRowOffset
        )
        if (target == null) return

        when (val source = session.source) {
            is DragSource.DrawerApp -> {
                showDrawer = false
                val drawerApp = source.app
                when (target) {
                    is DragDropTarget.HomeCell -> {
                        val pageItems = homePlacements.filter { it.pageIndex == target.pageIndex }
                        val occupant = pageItems.firstOrNull { item ->
                            target.column in item.column until (item.column + item.spanCols) &&
                                target.row in item.row until (item.row + item.spanRows)
                        }
                        if (occupant?.itemType == PlacementItemType.FOLDER.name && occupant.folderId != null) {
                            scope.launch {
                                val added = workspaceRepository.addAppToFolder(occupant.folderId, drawerApp)
                                val folderTitle = foldersMap[occupant.folderId]?.title ?: "Folder"
                                snackbarHostState.showSnackbar(
                                    if (added) "Added ${drawerApp.label} to $folderTitle"
                                    else "${drawerApp.label} is already in $folderTitle"
                                )
                            }
                        } else if (occupant == null) {
                            scope.launch {
                                val placed = workspaceRepository.addAppToHomeAtSlot(
                                    app = drawerApp,
                                    formFactor = formFactor,
                                    grid = activeGrid,
                                    pageIndex = target.pageIndex,
                                    column = target.column,
                                    row = target.row
                                )
                                snackbarHostState.showSnackbar(
                                    if (placed) "Added ${drawerApp.label} to Home"
                                    else "Slot is not available"
                                )
                            }
                        } else if (occupant.itemType == PlacementItemType.APP.name) {
                            pendingCollision = PendingMoveCollision(
                                moving = null,
                                movingDrawerApp = drawerApp,
                                target = occupant,
                                targetContainer = PlacementContainer.HOME,
                                pageIndex = target.pageIndex,
                                column = target.column,
                                row = target.row,
                                dockSlot = -1
                            )
                        } else {
                            scope.launch {
                                snackbarHostState.showSnackbar("Drop on a folder or empty slot")
                            }
                        }
                    }

                    is DragDropTarget.DockSlot -> {
                        val occupant = dockPlacements[target.slot]
                        if (occupant?.itemType == PlacementItemType.FOLDER.name && occupant.folderId != null) {
                            scope.launch {
                                val added = workspaceRepository.addAppToFolder(occupant.folderId, drawerApp)
                                val folderTitle = foldersMap[occupant.folderId]?.title ?: "Folder"
                                snackbarHostState.showSnackbar(
                                    if (added) "Added ${drawerApp.label} to $folderTitle"
                                    else "${drawerApp.label} is already in $folderTitle"
                                )
                            }
                        } else if (occupant == null) {
                            scope.launch {
                                val placed = workspaceRepository.addAppToDockAtSlot(
                                    app = drawerApp,
                                    formFactor = formFactor,
                                    dockSlot = target.slot
                                )
                                if (placed) {
                                    snackbarHostState.showSnackbar("Added ${drawerApp.label} to Dock")
                                }
                            }
                        } else if (occupant.itemType == PlacementItemType.APP.name) {
                            pendingCollision = PendingMoveCollision(
                                moving = null,
                                movingDrawerApp = drawerApp,
                                target = occupant,
                                targetContainer = PlacementContainer.DOCK,
                                pageIndex = 0,
                                column = -1,
                                row = -1,
                                dockSlot = target.slot
                            )
                        }
                    }
                }
            }

            is DragSource.Placed -> {
                val moving = source.placement
                when (target) {
                    is DragDropTarget.HomeCell -> {
                        if (moving.spanCols > 1 || moving.spanRows > 1) {
                            if (moving.container == PlacementContainer.HOME.name &&
                                target.pageIndex == moving.pageIndex &&
                                target.column == moving.column &&
                                target.row == moving.row
                            ) {
                                return
                            }
                            scope.launch {
                                val moved = workspaceRepository.moveOrSwapToHomeSlot(
                                    moving = moving,
                                    pageIndex = target.pageIndex,
                                    column = target.column,
                                    row = target.row,
                                    occupant = null,
                                    grid = activeGrid,
                                    formFactor = formFactor
                                )
                                if (!moved) {
                                    snackbarHostState.showSnackbar("Not enough free grid space at that spot")
                                }
                            }
                            return
                        }

                        val pageItems = homePlacements.filter { it.pageIndex == target.pageIndex }
                        val occupant = pageItems.firstOrNull { item ->
                            target.column in item.column until (item.column + item.spanCols) &&
                                target.row in item.row until (item.row + item.spanRows)
                        }
                        if (occupant?.id == moving.id) return

                        if (occupant != null &&
                            moving.itemType == PlacementItemType.APP.name &&
                            occupant.itemType == PlacementItemType.FOLDER.name &&
                            occupant.folderId != null
                        ) {
                            scope.launch {
                                workspaceRepository.moveHomeAppIntoFolder(moving, occupant.folderId)
                                val folderTitle = foldersMap[occupant.folderId]?.title ?: "Folder"
                                snackbarHostState.showSnackbar("Added ${session.label} to $folderTitle")
                            }
                            return
                        }

                        if (occupant != null &&
                            moving.itemType == PlacementItemType.APP.name &&
                            occupant.itemType == PlacementItemType.APP.name
                        ) {
                            pendingCollision = PendingMoveCollision(
                                moving = moving,
                                target = occupant,
                                targetContainer = PlacementContainer.HOME,
                                pageIndex = target.pageIndex,
                                column = target.column,
                                row = target.row,
                                dockSlot = -1
                            )
                            return
                        }
                        scope.launch {
                            val moved = workspaceRepository.moveOrSwapToHomeSlot(
                                moving = moving,
                                pageIndex = target.pageIndex,
                                column = target.column,
                                row = target.row,
                                occupant = occupant,
                                grid = activeGrid,
                                formFactor = formFactor
                            )
                            if (!moved) {
                                snackbarHostState.showSnackbar("Not enough free grid space at that spot")
                            }
                        }
                    }

                    is DragDropTarget.DockSlot -> {
                        val occupant = dockPlacements[target.slot]
                        if (occupant?.id == moving.id) return

                        if (occupant != null &&
                            moving.itemType == PlacementItemType.APP.name &&
                            occupant.itemType == PlacementItemType.FOLDER.name &&
                            occupant.folderId != null
                        ) {
                            scope.launch {
                                workspaceRepository.moveHomeAppIntoFolder(moving, occupant.folderId)
                                val folderTitle = foldersMap[occupant.folderId]?.title ?: "Folder"
                                snackbarHostState.showSnackbar("Added ${session.label} to $folderTitle")
                            }
                            return
                        }

                        if (occupant != null && moving.itemType == PlacementItemType.APP.name) {
                            pendingCollision = PendingMoveCollision(
                                moving = moving,
                                target = occupant,
                                targetContainer = PlacementContainer.DOCK,
                                pageIndex = 0,
                                column = -1,
                                row = -1,
                                dockSlot = target.slot
                            )
                            return
                        }
                        scope.launch {
                            workspaceRepository.moveOrSwapToDockSlot(
                                moving = moving,
                                dockSlot = target.slot,
                                occupant = occupant
                            )
                        }
                    }
                }
            }
        }
    }

    fun triggerDoubleTapLock() {
        if (!preferences.doubleTapToLockEnabled) return
        if (!LauncherSystemActions.lockScreen()) {
            showAccessibilityPrompt = true
        }
    }

    fun triggerLockFromWidget() {
        if (!LauncherSystemActions.lockScreen()) {
            showAccessibilityPrompt = true
        }
    }

    fun triggerSwipeDownNotifications() {
        if (!preferences.swipeDownNotificationsEnabled) return
        if (!LauncherSystemActions.expandNotifications()) {
            showAccessibilityPrompt = true
        }
    }

    val isDraggingFromDrawer = dragSession?.source is DragSource.DrawerApp
    val shouldBlurHomeBackdrop = !BoringThemeTokens.reducedEffects && (preferences.surfaceStyle == SurfaceStyle.FROSTED ||
        preferences.surfaceStyle == SurfaceStyle.NEON) &&
        ((showDrawer && !isDraggingFromDrawer) || showSettings || showWidgetPicker || openFolderState != null)
    val homeBlurDp by animateDpAsState(
        targetValue = when {
            !shouldBlurHomeBackdrop -> 0.dp
            preferences.surfaceStyle == SurfaceStyle.FROSTED -> 34.dp
            else -> 26.dp
        },
        animationSpec = tween(durationMillis = 220),
        label = "frostedHomeBlur"
    )
    val effectiveWindowBlurDp = if (BoringThemeTokens.reducedEffects) 0.dp else maxOf(homeBlurDp, preferences.wallpaperBlurDp.dp)
    val windowBlurPx = with(density) { effectiveWindowBlurDp.toPx().roundToInt() }
    val hostActivity = context as? Activity
    val hostView = LocalView.current
    LaunchedEffect(hostView, pagerState.currentPage, pagerState.currentPageOffsetFraction, totalPagerPages) {
        val token = hostView.windowToken ?: return@LaunchedEffect
        val wm = runCatching { WallpaperManager.getInstance(context) }.getOrNull() ?: return@LaunchedEffect
        if (totalPagerPages <= 1) {
            runCatching {
                wm.setWallpaperOffsetSteps(1f, 1f)
                wm.setWallpaperOffsets(token, 0.5f, 0.5f)
            }
        } else {
            val step = 1f / (totalPagerPages - 1).toFloat()
            val fraction = ((pagerState.currentPage + pagerState.currentPageOffsetFraction) /
                (totalPagerPages - 1).toFloat()).coerceIn(0f, 1f)
            runCatching {
                wm.setWallpaperOffsetSteps(step, 1f)
                wm.setWallpaperOffsets(token, fraction, 0.5f)
            }
        }
    }
    LaunchedEffect(hostActivity, windowBlurPx) {
        val window = hostActivity?.window ?: return@LaunchedEffect
        runCatching {
            if (windowBlurPx > 0) {
                window.addFlags(
                    WindowManager.LayoutParams.FLAG_BLUR_BEHIND or
                        WindowManager.LayoutParams.FLAG_DIM_BEHIND
                )
            } else {
                window.clearFlags(
                    WindowManager.LayoutParams.FLAG_BLUR_BEHIND or
                        WindowManager.LayoutParams.FLAG_DIM_BEHIND
                )
            }
            val attrs = window.attributes
            attrs.blurBehindRadius = windowBlurPx
            // SurfaceFlinger culls Dim Layer if alpha == 0 (dimAmount == 0f); keep minimal non-zero
            // dim so Dim Layer composes KawaseDualFilterV2 blur while focused without darkening glass.
            attrs.dimAmount = if (windowBlurPx > 0) 0.01f else 0f
            window.attributes = attrs
            window.setBackgroundDrawable(
                ColorDrawable(
                    if (windowBlurPx > 0) 0x01000000 else android.graphics.Color.TRANSPARENT
                )
            )
            window.setBackgroundBlurRadius(windowBlurPx)
            if (window.decorView.isAttachedToWindow) {
                runCatching { window.windowManager.updateViewLayout(window.decorView, attrs) }
            }
            window.decorView.requestLayout()
        }
    }
    DisposableEffect(hostActivity) {
        onDispose {
            val window = hostActivity?.window ?: return@onDispose
            runCatching {
                window.clearFlags(
                    WindowManager.LayoutParams.FLAG_BLUR_BEHIND or
                        WindowManager.LayoutParams.FLAG_DIM_BEHIND
                )
                val attrs = window.attributes
                attrs.blurBehindRadius = 0
                attrs.dimAmount = 0f
                window.attributes = attrs
                window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
                window.setBackgroundBlurRadius(0)
            }
        }
    }

    BackHandler(enabled = true) {
        when {
            dragSession != null -> dragSession = null
            pendingCollision != null -> pendingCollision = null
            resizingPlacementId != null -> resizingPlacementId = null
            editingScribblePlacementId != null -> editingScribblePlacementId = null
            widgetActionTarget != null -> widgetActionTarget = null
            openFolderState != null -> openFolderState = null
            folderActionTarget != null -> folderActionTarget = null
            selectedTarget != null -> selectedTarget = null
            movingPlacement != null -> movingPlacement = null
            showAccessibilityPrompt -> showAccessibilityPrompt = false
            showWidgetPicker -> showWidgetPicker = false
            showSettings -> showSettings = false
            showDrawer -> showDrawer = false
            isOnShelf || currentHomePage != 0 -> scope.launch { pagerState.animateScrollToPage(shelfOffset) }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (preferences.wallpaperScrimAlpha > 0f) {
                    Modifier.background(Color.Black.copy(alpha = preferences.wallpaperScrimAlpha))
                } else {
                    Modifier
                }
            )
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
            .pointerInput(
                showDrawer,
                showSettings,
                openFolderState,
                showWidgetPicker,
                dragSession != null,
                resizingPlacementId,
                preferences.swipeDownNotificationsEnabled
            ) {
                var verticalDrag = 0f
                var handled = false
                detectVerticalDragGestures(
                    onDragStart = {
                        verticalDrag = 0f
                        handled = false
                    },
                    onVerticalDrag = { _, dragAmount ->
                        if (handled ||
                            showDrawer ||
                            showSettings ||
                            showWidgetPicker ||
                            openFolderState != null ||
                            dragSession != null ||
                            resizingPlacementId != null
                        ) {
                            return@detectVerticalDragGestures
                        }
                        verticalDrag += dragAmount
                        if (verticalDrag < -90f) {
                            handled = true
                            showDrawer = true
                        } else if (verticalDrag > 95f) {
                            handled = true
                            triggerSwipeDownNotifications()
                        }
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = if (formFactor == DeviceFormFactor.TABLET) 1080.dp else 560.dp)
                .align(Alignment.Center)
                .then(
                    if (homeBlurDp > 0.5.dp) Modifier.blur(homeBlurDp) else Modifier
                )
                .padding(
                    horizontal = if (formFactor == DeviceFormFactor.TABLET) 28.dp else 16.dp,
                    vertical = 10.dp
                ),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .onGloballyPositioned { homeGridBounds = it.boundsInWindow() }
            ) {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = if (dragSession != null || holdArmedForDrag) totalPagerPages - 1 else 1,
                    pageSpacing = 16.dp,
                    userScrollEnabled = dragSession == null && resizingPlacementId == null && !holdArmedForDrag,
                    modifier = Modifier.fillMaxSize()
                ) { pagerIdx ->
                    if (hasShelf && pagerIdx == 0) {
                        LeftShelfPage(
                            modifier = Modifier.clipToBounds(),
                            hiddenCardIds = preferences.shelfHiddenCardIds,
                            appsByKey = appsByKey,
                            overrides = overrides,
                            appsRepository = appsRepository,
                            widgetHost = widgetHost,
                            shelfWidgets = shelfPlacements,
                            scribbleNoteContent = scribbleNotes[SHELF_NOTE_PLACEMENT_ID]?.content.orEmpty(),
                            scribbleUpdatedAtMs = scribbleNotes[SHELF_NOTE_PLACEMENT_ID]?.updatedAtEpochMs ?: 0L,
                            isTorchOn = isTorchOn,
                            torchAvailable = torchController.isAvailable,
                            onToggleCardHidden = onToggleShelfCardHidden,
                            onToggleTorch = { torchController.toggle() },
                            onOpenSystemSettings = { openAndroidSettings(context) },
                            onLockScreen = { triggerLockFromWidget() },
                            onExpandNotifications = { LauncherSystemActions.expandNotifications() },
                            onOpenSystemClock = { openSystemClock(context) },
                            onEditShelfScribble = { editingScribblePlacementId = SHELF_NOTE_PLACEMENT_ID },
                            onLaunchApp = { app -> appsRepository.launchApp(app) },
                            onAddShelfWidget = {
                                widgetPickerForShelf = true
                                showWidgetPicker = true
                            },
                            onResizeShelfWidgetRows = { placement, newRows ->
                                scope.launch {
                                    workspaceRepository.updateWidgetConfig(placement.id, placement.widgetConfigJson)
                                    workspaceRepository.resizeHomePlacement(
                                        placement = placement.copy(container = PlacementContainer.HOME.name),
                                        formFactor = formFactor,
                                        grid = activeGrid,
                                        newSpanCols = placement.spanCols,
                                        newSpanRows = newRows
                                    )
                                }
                            },
                            onRemoveShelfWidget = { placement ->
                                scope.launch {
                                    if (placement.appWidgetId > 0) {
                                        widgetHost.deleteAppWidgetId(placement.appWidgetId)
                                    }
                                    workspaceRepository.removePlacement(placement.id)
                                }
                            }
                        )
                    } else {
                        val pageIndex = pagerIdx - shelfOffset
                        val pageItems = remember(homePlacements, pageIndex) {
                            homePlacements.filter { it.pageIndex == pageIndex }
                        }
                        val pageOffset = ((pagerState.currentPage - pagerIdx) +
                            pagerState.currentPageOffsetFraction).let { abs(it).coerceIn(0f, 1f) }
                    val isFlatMaterial = preferences.surfaceStyle == SurfaceStyle.MATERIAL
                    val isFluidExpressive = preferences.surfaceStyle == SurfaceStyle.FLUID_EXPRESSIVE
                    val pageScale = when {
                        dragSession != null || quietEffects -> 1f
                        isFlatMaterial -> 1f
                        isFluidExpressive -> 1f - (pageOffset * 0.08f)
                        else -> 1f - (pageOffset * 0.05f)
                    }
                    val pageAlpha = when {
                        dragSession != null || quietEffects -> 1f
                        isFlatMaterial -> 1f - (pageOffset * 0.14f)
                        isFluidExpressive -> 1f - (pageOffset * 0.42f)
                        else -> 1f - (pageOffset * 0.35f)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (dragSession != null) Modifier.border(
                                1.dp, tokens.cardBorder.copy(alpha = 0.55f), RoundedCornerShape(20.dp)
                            ) else Modifier)
                            .graphicsLayer {
                                scaleX = pageScale
                                scaleY = pageScale
                                alpha = pageAlpha
                            }
                    ) {
                        HomeGridPage(
                        grid = activeGrid,
                        pageIndex = pageIndex,
                        pagePlacements = pageItems,
                        foldersMap = foldersMap,
                        folderItemsMap = folderItemsMap,
                        overrides = overrides,
                        scribbleNotes = scribbleNotes,
                        showHomeLabels = preferences.showHomeLabels,
                        appsByKey = appsByKey,
                        appsRepository = appsRepository,
                        widgetHost = widgetHost,
                        isTorchOn = isTorchOn,
                        torchAvailable = torchController.isAvailable,
                        movingPlacement = movingPlacement,
                        resizingPlacementId = resizingPlacementId,
                        activeDragPlacementId = dragSession?.placementIdOrNull,
                        openFolderPlacementId = openFolderState?.placement?.id,
                        isDraggingApp = dragSession?.isApp == true,
                        highlightedTarget = (dragTarget as? DragDropTarget.HomeCell)
                            ?.takeIf { it.pageIndex == pageIndex },
                        onFolderBoundsChanged = { placementId, bounds ->
                            folderBoundsMap[placementId] = bounds
                        },
                        onTapApp = { app -> appsRepository.launchApp(app) },
                        onLongPressApp = { app, placement ->
                            selectedTarget = SelectedAppTarget(app, placement)
                        },
                        onTapFolder = { folder, placement ->
                            openFolderState = OpenFolderState(folder.id, placement)
                        },
                        onLongPressFolder = { folder, placement ->
                            folderActionTarget = FolderActionTarget(folder, placement)
                        },
                        onOpenSystemClock = { openSystemClock(context) },
                        onToggleTorch = { torchController.toggle() },
                        onOpenSystemSettings = { openAndroidSettings(context) },
                        onLockFromWidget = { triggerLockFromWidget() },
                        onEditScribble = { placementId -> editingScribblePlacementId = placementId },
                        onPickPhotoSliderFolder = { placementId ->
                            pendingPhotoSliderPlacementId = placementId
                            photoSliderFolderLauncher.launch(null)
                        },
                        onLongPressWidget = { placement -> widgetActionTarget = placement },
                        onHoldArmed = { armed -> holdArmedForDrag = armed },
                        onStartDrag = { placement, winPos -> startPlacedDrag(placement, winPos) },
                        onMoveDrag = { winPos ->
                            dragSession = dragSession?.copy(pointerWindowPos = winPos)
                        },
                        onEndDrag = { winPos -> finishDragDrop(winPos) },
                        onCancelDrag = { dragSession = null; dragReleasePending = false },
                        onResizeBounds = { placement, col, row, spanCols, spanRows ->
                            scope.launch {
                                workspaceRepository.resizeHomePlacementBounds(
                                    placement = placement,
                                    formFactor = formFactor,
                                    grid = activeGrid,
                                    newColumn = col,
                                    newRow = row,
                                    newSpanCols = spanCols,
                                    newSpanRows = spanRows
                                )
                            }
                        },
                        onDismissResize = { resizingPlacementId = null },
                        onDoubleTapEmpty = {
                            if (resizingPlacementId != null) {
                                resizingPlacementId = null
                            } else {
                                triggerDoubleTapLock()
                            }
                        },
                        onLongPressEmpty = {
                            if (resizingPlacementId != null) {
                                resizingPlacementId = null
                            } else if (movingPlacement == null) {
                                showSettings = true
                            }
                        },
                        onSelectMoveTarget = { col, row, occupant ->
                            val moving = movingPlacement ?: return@HomeGridPage
                            if (occupant != null && occupant.id != moving.id &&
                                moving.itemType == PlacementItemType.APP.name &&
                                (occupant.itemType == PlacementItemType.APP.name ||
                                    occupant.itemType == PlacementItemType.FOLDER.name)
                            ) {
                                pendingCollision = PendingMoveCollision(
                                    moving = moving,
                                    target = occupant,
                                    targetContainer = PlacementContainer.HOME,
                                    pageIndex = pageIndex,
                                    column = col,
                                    row = row,
                                    dockSlot = -1
                                )
                                return@HomeGridPage
                            }
                            scope.launch {
                                val moved = workspaceRepository.moveOrSwapToHomeSlot(
                                    moving = moving,
                                    pageIndex = pageIndex,
                                    column = col,
                                    row = row,
                                    occupant = occupant,
                                    grid = activeGrid,
                                    formFactor = formFactor
                                )
                                if (!moved) {
                                    snackbarHostState.showSnackbar("Not enough free grid space at that spot")
                                }
                                movingPlacement = null
                            }
                        }
                    )
                    }
                    }
                }

                if (dragSession != null) {
                    val destination = dragPagingTarget?.minus(shelfOffset)?.plus(1)
                    Surface(
                        shape = RoundedCornerShape(50), color = tokens.cardContainer.copy(alpha = 0.96f),
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp)
                    ) {
                        Text(
                            text = if (destination != null) "Moving to page $destination"
                                else "Page ${pagerState.settledPage - shelfOffset + 1} of ${activeGrid.pageCount} · Hold at an edge to switch",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.contentOnOverlay,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                    if (dragEdgeDirection != 0 || dragPagingTarget != null) {
                        Box(Modifier.align(if (dragEdgeDirection < 0) Alignment.CenterStart else Alignment.CenterEnd)
                            .width(5.dp).fillMaxHeight(0.68f).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)))
                    }
                }

                if (!isOnShelf && homePlacements.isEmpty() && dockPlacements.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = tokens.cardContainer,
                        border = BorderStroke(1.dp, tokens.cardBorder),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 24.dp)
                    ) {
                        Text(
                            text = "Swipe up for apps • Hold empty space for settings",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.contentOnOverlay,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box {
                    Box(Modifier.combinedClickable(
                        onClick = { showHomePageMenu = true },
                        onLongClick = { showHomePageMenu = true }
                    ).semantics { contentDescription = "Home pages and page options" }.heightIn(min = 48.dp).padding(vertical = 10.dp)) {
                        PageIndicatorRow(
                            pageCount = activeGrid.pageCount,
                            currentPage = if (isOnShelf) -1 else currentHomePage,
                            showShelfIndicator = hasShelf, shelfActive = isOnShelf
                        )
                    }
                    DropdownMenu(expanded = showHomePageMenu, onDismissRequest = { showHomePageMenu = false }) {
                        DropdownMenuItem(text = { Text("Add home page") }, enabled = storedGrid.pageCount < 8,
                            onClick = {
                                showHomePageMenu = false
                                val nextCount = (storedGrid.pageCount + 1).coerceAtMost(8)
                                onUpdateGrid(formFactor, storedGrid.copy(pageCount = nextCount))
                                scope.launch {
                                    snapshotFlow { pagerState.pageCount }.first { it >= nextCount + shelfOffset }
                                    pagerState.animateScrollToPage(shelfOffset + nextCount - 1)
                                }
                            })
                        DropdownMenuItem(text = { Text("Launcher settings") }, onClick = {
                            showHomePageMenu = false; showSettings = true
                        })
                    }
                }
                val drawerPillInteraction = remember { MutableInteractionSource() }
                val drawerPillShape = rememberExpressivePressShape(
                    interactionSource = drawerPillInteraction,
                    restingCorner = 16.dp,
                    pressedCorner = 9.dp,
                    flatCorner = 10.dp
                )
                Box(Modifier.size(48.dp).clickable(
                    interactionSource = drawerPillInteraction, indication = null,
                    onClick = { haptics.tap(); showDrawer = true }
                ), contentAlignment = Alignment.Center) {
                Surface(
                    shape = drawerPillShape,
                    color = tokens.badgeContainer,
                    border = BorderStroke(1.dp, tokens.cardBorder),
                    modifier = Modifier
                        .tactilePressScale(drawerPillInteraction, pressedScale = 0.90f)
                        .neonGlowBorder(drawerPillShape, glowRadius = 8.dp, strokeWidth = 1.2.dp)
                        .clip(drawerPillShape)

                ) {
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowUp,
                        contentDescription = "Open app drawer",
                        tint = tokens.badgeContent,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .size(18.dp)
                    )
                }
                }
            }

            Spacer(modifier = Modifier.height(if (preferences.dockEnabled) 8.dp else 4.dp))

            if (preferences.dockEnabled) {
                AdaptiveDockBar(
                    dockCapacity = activeGrid.dockCapacity,
                    formFactor = formFactor,
                    dockStyle = preferences.dockStyle,
                    dockBackground = preferences.dockBackground,
                    dockOpacity = preferences.dockOpacity,
                    dockCorners = preferences.dockCorners,
                    dockShowLabels = preferences.dockShowLabels,
                    dockPlacements = dockPlacements,
                foldersMap = foldersMap,
                folderItemsMap = folderItemsMap,
                overrides = overrides,
                appsByKey = appsByKey,
                appsRepository = appsRepository,
                movingPlacement = movingPlacement,
                activeDragPlacementId = dragSession?.placementIdOrNull,
                openFolderPlacementId = openFolderState?.placement?.id,
                isDraggingApp = dragSession?.isApp == true,
                highlightedSlot = (dragTarget as? DragDropTarget.DockSlot)?.slot,
                onFolderBoundsChanged = { placementId, bounds ->
                    folderBoundsMap[placementId] = bounds
                },
                onTapApp = { app -> appsRepository.launchApp(app) },
                onLongPressApp = { app, placement ->
                    selectedTarget = SelectedAppTarget(app, placement)
                },
                onTapFolder = { folder, placement ->
                    openFolderState = OpenFolderState(folder.id, placement)
                },
                onLongPressFolder = { folder, placement ->
                    folderActionTarget = FolderActionTarget(folder, placement)
                },
                onStartDrag = { placement, winPos -> startPlacedDrag(placement, winPos) },
                onMoveDrag = { winPos ->
                    dragSession = dragSession?.copy(pointerWindowPos = winPos)
                },
                onEndDrag = { winPos -> finishDragDrop(winPos) },
                onCancelDrag = { dragSession = null; dragReleasePending = false },
                onDoubleTapEmpty = { triggerDoubleTapLock() },
                onLongPressEmpty = {
                    if (movingPlacement == null) showSettings = true
                },
                onSelectMoveTarget = { slot, occupant ->
                    val moving = movingPlacement ?: return@AdaptiveDockBar
                    if (moving.itemType == PlacementItemType.APP_WIDGET.name ||
                        moving.itemType == PlacementItemType.BUILTIN_WIDGET.name
                    ) {
                        scope.launch {
                            snackbarHostState.showSnackbar("Widgets can only be placed on the home grid")
                        }
                        movingPlacement = null
                        return@AdaptiveDockBar
                    }
                    if (occupant != null && occupant.id != moving.id &&
                        moving.itemType == PlacementItemType.APP.name
                    ) {
                        pendingCollision = PendingMoveCollision(
                            moving = moving,
                            target = occupant,
                            targetContainer = PlacementContainer.DOCK,
                            pageIndex = 0,
                            column = -1,
                            row = -1,
                            dockSlot = slot
                        )
                        return@AdaptiveDockBar
                    }
                    scope.launch {
                        workspaceRepository.moveOrSwapToDockSlot(
                            moving = moving,
                            dockSlot = slot,
                            occupant = occupant
                        )
                        movingPlacement = null
                    }
                },
                modifier = Modifier.onGloballyPositioned { dockBounds = it.boundsInWindow() }
                )
            }
        }

        val drawerEnter = when (preferences.surfaceStyle) {
            SurfaceStyle.FLUID_EXPRESSIVE -> slideInVertically(
                initialOffsetY = { it / 2 },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + scaleIn(
                initialScale = 0.94f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeIn(tween(180))

            SurfaceStyle.MATERIAL -> slideInVertically(
                initialOffsetY = { it / 3 },
                animationSpec = tween(170)
            ) + fadeIn(tween(150))

            else -> slideInVertically(
                initialOffsetY = { it / 2 },
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
            ) + fadeIn()
        }
        val drawerExit = when (preferences.surfaceStyle) {
            SurfaceStyle.FLUID_EXPRESSIVE -> slideOutVertically(
                targetOffsetY = { it / 2 },
                animationSpec = spring(stiffness = Spring.StiffnessMedium)
            ) + scaleOut(targetScale = 0.96f) + fadeOut(tween(150))

            SurfaceStyle.MATERIAL -> slideOutVertically(
                targetOffsetY = { it / 3 },
                animationSpec = tween(150)
            ) + fadeOut(tween(140))

            else -> slideOutVertically(
                targetOffsetY = { it / 2 },
                animationSpec = spring(stiffness = Spring.StiffnessMedium)
            ) + fadeOut()
        }

        AnimatedVisibility(
            visible = showDrawer,
            enter = drawerEnter,
            exit = drawerExit
        ) {
            AppDrawerOverlay(
                formFactor = formFactor,
                apps = apps,
                categories = categories,
                overrides = overrides,
                appsRepository = appsRepository,
                preferredViewMode = preferences.drawerViewMode,
                lastSelectedCategoryId = preferences.lastDrawerCategoryId,
                showCategoryLabels = preferences.showDrawerCategoryLabels,
                isDraggingOut = dragSession?.source is DragSource.DrawerApp,
                onSelectViewMode = onSelectDrawerViewMode,
                onSelectCategory = onSelectLastDrawerCategory,
                onToggleCategoryLabels = onSetShowDrawerCategoryLabels,
                onRequestDefaultHome = onRequestDefaultHome,
                onLaunchApp = { app ->
                    haptics.tap()
                    appsRepository.launchApp(app)
                    showDrawer = false
                },
                onLongPressApp = { app ->
                    haptics.longPress()
                    selectedTarget = SelectedAppTarget(app, placement = null)
                },
                onStartDragApp = { app, winPos ->
                    haptics.dragStart()
                    dragReleasePending = false
                    movingPlacement = null
                    resizingPlacementId = null
                    val customLabel = overrides[app.appKey]?.customLabel ?: app.label
                    dragSession = DragSession(
                        source = DragSource.DrawerApp(app),
                        pointerWindowPos = winPos,
                        label = customLabel
                    )
                },
                onMoveDragApp = { winPos ->
                    dragSession = dragSession?.copy(pointerWindowPos = winPos)
                },
                onEndDragApp = { winPos ->
                    finishDragDrop(winPos)
                },
                onCancelDragApp = { dragSession = null; dragReleasePending = false },
                onCreateCategory = { name, iconKey ->
                    scope.launch { workspaceRepository.createCategory(name, iconKey) }
                },
                onUpdateCategory = { id, newName, iconKey ->
                    scope.launch { workspaceRepository.updateCategory(id, newName, iconKey) }
                },
                onDeleteCategory = { id ->
                    scope.launch { workspaceRepository.deleteCategory(id) }
                },
                onAssignCategoriesBatch = { changes ->
                    scope.launch {
                        workspaceRepository.assignAppCategoriesBatch(changes)
                        snackbarHostState.showSnackbar(
                            "Updated ${changes.size} app categor${if (changes.size == 1) "y" else "ies"}"
                        )
                    }
                },
                onDismiss = { showDrawer = false }
            )
        }

        // Floating drag ghost rendered above Home, Dock, and transparent Drawer layer
        dragSession?.let { activeDrag ->
            val liftOffsetY = with(density) { 48.dp.toPx() }
            val visuals = BoringThemeTokens.visuals
            val dragAppKey = activeDrag.appKeyOrNull
            val dragOverride = dragAppKey?.let { overrides[it] }
            val dragRenderConfig = visuals.renderConfigFor(
                customIconPack = dragOverride?.customIconPack,
                customIconDrawable = dragOverride?.customIconDrawable,
                useDrawerIconPack = activeDrag.source is DragSource.DrawerApp
            )
            val dragIcon by produceState<ImageBitmap?>(
                initialValue = null,
                key1 = dragAppKey,
                key2 = dragRenderConfig
            ) {
                value = dragAppKey?.let { appsRepository.getAppIcon(it, dragRenderConfig) }
            }

            val ghostScale by animateFloatAsState(
                targetValue = 1.04f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "dragGhostLift"
            )

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = tokens.cardContainer,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                shadowElevation = 14.dp,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (activeDrag.pointerWindowPos.x - 160f).roundToInt().coerceAtLeast(16),
                            (activeDrag.pointerWindowPos.y - liftOffsetY - 40f).roundToInt().coerceAtLeast(16)
                        )
                    }
                    .graphicsLayer {
                        scaleX = ghostScale
                        scaleY = ghostScale
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    if (dragIcon != null) {
                        Image(
                            bitmap = dragIcon!!,
                            contentDescription = activeDrag.label,
                            modifier = Modifier
                                .size(26.dp)
                                .clip(visuals.iconShape)
                        )
                    } else {
                        Icon(
                            imageVector = if (activeDrag.isFolder) {
                                Icons.Outlined.Folder
                            } else {
                                Icons.Outlined.Widgets
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = activeDrag.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.contentOnOverlay,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Floating non-layout-shifting status banners for move & resize modes
        AnimatedVisibility(
            visible = movingPlacement != null || resizingPlacementId != null,
            enter = fadeIn(tween(150)) + slideInVertically(initialOffsetY = { -it / 2 }),
            exit = fadeOut(tween(130)) + slideOutVertically(targetOffsetY = { -it / 2 }),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp, start = 16.dp, end = 16.dp)
        ) {
            if (movingPlacement != null) {
                val movingLabel = resolvePlacementTitle(
                    placement = movingPlacement!!,
                    foldersMap = foldersMap,
                    appsByKey = appsByKey,
                    widgetHost = widgetHost
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = tokens.cardContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tap a slot to place $movingLabel",
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.contentOnOverlay
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(onClick = { movingPlacement = null }) {
                            Text("Cancel")
                        }
                    }
                }
            } else if (resizingPlacementId != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = tokens.cardContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Drag edges to resize",
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.contentOnOverlay
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(onClick = { resizingPlacementId = null }) {
                            Text("Done")
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 96.dp)
        )

        if (showSettings) {
            LauncherSettingsSheet(
                formFactor = formFactor,
                storedGrid = storedGrid,
                preferences = preferences,
                iconPackManager = appsRepository.iconPackManager,
                wallpaperEngine = wallpaperEngine,
                isDefaultHome = isDefaultHome,
                isAccessibilityEnabled = isAccessibilityEnabled,
                onSelectSurfaceStyle = onSelectSurfaceStyle,
                onSetReducedEffects = onSetReducedEffects,
                onSetCompactDrawerLabels = onSetCompactDrawerLabels,
                onSelectNeonPrimary = onSelectNeonPrimary,
                onSelectIconPack = onSelectIconPack,
                onSetUseSeparateDrawerIconPack = onSetUseSeparateDrawerIconPack,
                onSelectDrawerIconPack = onSelectDrawerIconPack,
                onSetThemedIcons = onSetThemedIcons,
                onSelectIconShape = onSelectIconShape,
                onSetIconScale = onSetIconScale,
                onSelectFontPreset = onSelectFontPreset,
                onImportCustomFont = onImportCustomFont,
                onSetFontScale = onSetFontScale,
                onSetShowHomeLabels = onSetShowHomeLabels,
                onSetShowDrawerCategoryLabels = onSetShowDrawerCategoryLabels,
                onSetDockEnabled = onSetDockEnabled,
                onSelectDockStyle = onSelectDockStyle,
                onSelectDockBackground = onSelectDockBackground,
                onSetDockOpacity = onSetDockOpacity,
                onSelectDockCorners = onSelectDockCorners,
                onSetDockShowLabels = onSetDockShowLabels,
                onSetWallpaperEnabled = onSetWallpaperEnabled,
                onSelectWallpaperSourceMode = onSelectWallpaperSourceMode,
                onPickWallpaperFolder = onPickWallpaperFolder,
                onSelectMuzeiProvider = onSelectMuzeiProvider,
                onSelectWallpaperMode = onSelectWallpaperMode,
                onSelectWallpaperInterval = onSelectWallpaperInterval,
                onSelectWallpaperTarget = onSelectWallpaperTarget,
                onSelectWallpaperScrim = onSelectWallpaperScrim,
                onSelectWallpaperBlur = onSelectWallpaperBlur,
                onApplyWallpaperNow = onApplyWallpaperNow,
                onSetShelfEnabled = onSetShelfEnabled,
                onUpdateGrid = { updated -> onUpdateGrid(formFactor, updated) },
                onSetDoubleTapToLock = onSetDoubleTapToLock,
                onSetSwipeDownNotifications = onSetSwipeDownNotifications,
                onCreateEmptyFolder = {
                    scope.launch {
                        val id = workspaceRepository.createEmptyFolderOnHome(
                            title = "Folder",
                            formFactor = formFactor,
                            grid = activeGrid,
                            preferredPage = currentHomePage
                        )
                        if (id == null) {
                            snackbarHostState.showSnackbar("Home grid is full")
                        }
                    }
                },
                onOpenWidgetPicker = {
                    widgetPickerForShelf = false
                    showWidgetPicker = true
                },
                onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                onRequestDefaultHome = onRequestDefaultHome,
                onOpenHomeSettings = onOpenHomeSettings,
                onDismiss = { showSettings = false }
            )
        }

        if (showWidgetPicker) {
            WidgetPickerSheet(
                activeGrid = activeGrid,
                widgetHost = widgetHost,
                includeBuiltins = !widgetPickerForShelf,
                onSelectBuiltinWidget = { type ->
                    scope.launch {
                        val id = workspaceRepository.addBuiltinWidget(
                            type = type,
                            formFactor = formFactor,
                            grid = activeGrid,
                            preferredPage = currentHomePage
                        )
                        if (id == null) {
                            snackbarHostState.showSnackbar("No free home grid space for ${type.displayName}")
                        }
                    }
                },
                onSelectAppWidget = { entry ->
                    onRequestAddAppWidget(
                        entry,
                        formFactor,
                        activeGrid,
                        currentHomePage,
                        widgetPickerForShelf
                    )
                },
                onDismiss = {
                    widgetPickerForShelf = false
                    showWidgetPicker = false
                }
            )
        }

        selectedTarget?.let { target ->
            val override = overrides[target.app.appKey]
            AppActionSheet(
                app = target.app,
                placement = target.placement,
                categories = categories,
                folders = foldersList,
                override = override,
                appsRepository = appsRepository,
                onDismiss = { selectedTarget = null },
                onLaunchShortcut = { shortcut ->
                    appsRepository.launchShortcut(shortcut)
                    showDrawer = false
                },
                onAddToHome = if (target.placement == null) {
                    {
                        scope.launch {
                            val added = workspaceRepository.addAppToHome(
                                app = target.app,
                                formFactor = formFactor,
                                grid = activeGrid,
                                preferredPage = pagerState.currentPage
                            )
                            snackbarHostState.showSnackbar(
                                if (added) "Added ${target.app.label} to Home"
                                else "Home grid is full"
                            )
                        }
                    }
                } else null,
                onAddToDock = if (target.placement == null) {
                    {
                        scope.launch {
                            val added = workspaceRepository.addAppToDock(
                                app = target.app,
                                formFactor = formFactor,
                                dockCapacity = activeGrid.dockCapacity
                            )
                            snackbarHostState.showSnackbar(
                                if (added) "Added ${target.app.label} to Dock"
                                else "Dock is full"
                            )
                        }
                    }
                } else null,
                onAddToFolder = if (target.placement == null) {
                    { folder ->
                        scope.launch {
                            val added = workspaceRepository.addAppToFolder(folder.id, target.app)
                            snackbarHostState.showSnackbar(
                                if (added) "Added ${target.app.label} to ${folder.title}"
                                else "${target.app.label} is already in ${folder.title}"
                            )
                        }
                    }
                } else null,
                onCreateFolderFromApp = target.placement?.let { placement ->
                    {
                        scope.launch {
                            workspaceRepository.createFolderFromApp(
                                title = "Folder",
                                sourcePlacement = placement
                            )
                        }
                    }
                },
                onStartMove = target.placement?.let { placement ->
                    { movingPlacement = placement }
                },
                onRemovePlacement = target.placement?.let { placement ->
                    {
                        scope.launch { workspaceRepository.removePlacement(placement.id) }
                    }
                },
                onAssignCategory = { categoryId ->
                    scope.launch { workspaceRepository.assignAppCategory(target.app.appKey, categoryId) }
                },
                onCustomizeAppearance = { pack, drawable, label ->
                    scope.launch {
                        workspaceRepository.setAppCustomPresentation(
                            appKey = target.app.appKey,
                            customIconPack = pack,
                            customIconDrawable = drawable,
                            customLabel = label
                        )
                    }
                },
                onToggleHidden = {
                    scope.launch {
                        workspaceRepository.setAppHidden(
                            appKey = target.app.appKey,
                            hidden = override?.isHidden != true
                        )
                    }
                },
                onOpenAppInfo = { appsRepository.openAppInfo(target.app) },
                onUninstall = { appsRepository.requestUninstall(target.app) }
            )
        }

        folderActionTarget?.let { target ->
            FolderActionSheet(
                folder = target.folder,
                canResizeOnHome = target.placement.container == PlacementContainer.HOME.name,
                onOpen = { openFolderState = OpenFolderState(target.folder.id, target.placement) },
                onStartEdgeResize = { resizingPlacementId = target.placement.id },
                onCustomize = {
                    openFolderState = OpenFolderState(
                        folderId = target.folder.id,
                        placement = target.placement,
                        startInCustomizeMode = true
                    )
                },
                onStartMove = { movingPlacement = target.placement },
                onDissolveFolder = {
                    scope.launch {
                        workspaceRepository.dissolveFolder(target.placement, target.folder.id)
                    }
                },
                onDismiss = { folderActionTarget = null }
            )
        }

        openFolderState?.let { state ->
            val liveFolder = foldersMap[state.folderId]
            val livePlacement = placements.firstOrNull { it.id == state.placement.id } ?: state.placement
            if (liveFolder != null) {
                FolderPopupDialog(
                    folder = liveFolder,
                    placement = livePlacement,
                    folderItems = folderItemsMap[liveFolder.id].orEmpty(),
                    allApps = apps,
                    appsByKey = appsByKey,
                    overrides = overrides,
                    activeHomeGrid = activeGrid,
                    appsRepository = appsRepository,
                    sourceBoundsInWindow = folderBoundsMap[livePlacement.id],
                    startInCustomizeMode = state.startInCustomizeMode,
                    onLaunchApp = { app -> appsRepository.launchApp(app) },
                    onRemoveFolderItem = { item ->
                        scope.launch { workspaceRepository.removeAppFromFolder(item.id) }
                    },
                    onAddAppToFolder = { app ->
                        scope.launch { workspaceRepository.addAppToFolder(liveFolder.id, app) }
                    },
                    onUpdateFolder = { title, coverStyle, glyphKey, customCoverAppKey, popupCols, popupRows, shape, bgStyle, bgColor ->
                        scope.launch {
                            workspaceRepository.updateFolder(
                                folderId = liveFolder.id,
                                title = title,
                                coverStyle = coverStyle,
                                glyphKey = glyphKey,
                                customCoverAppKey = customCoverAppKey,
                                popupColumns = popupCols,
                                popupRows = popupRows,
                                folderShape = shape,
                                backgroundStyle = bgStyle,
                                customBgColorArgb = bgColor
                            )
                        }
                    },
                    onResizeHomeFootprint = { newCols, newRows ->
                        scope.launch {
                            val ok = workspaceRepository.resizeFolderHomeFootprint(
                                placement = livePlacement,
                                formFactor = formFactor,
                                grid = activeGrid,
                                newSpanCols = newCols,
                                newSpanRows = newRows
                            )
                            if (!ok) {
                                snackbarHostState.showSnackbar("Adjacent cells are occupied or out of grid")
                            }
                        }
                    },
                    onDismiss = { openFolderState = null }
                )
            }
        }

        widgetActionTarget?.let { target ->
            val livePlacement = placements.firstOrNull { it.id == target.id } ?: target
            val title = resolvePlacementTitle(livePlacement, foldersMap, appsByKey, widgetHost)
            WidgetActionSheet(
                placement = livePlacement,
                activeGrid = activeGrid,
                title = title,
                onStartEdgeResize = { resizingPlacementId = livePlacement.id },
                onResize = { newCols, newRows ->
                    scope.launch {
                        val ok = workspaceRepository.resizeHomePlacement(
                            placement = livePlacement,
                            formFactor = formFactor,
                            grid = activeGrid,
                            newSpanCols = newCols,
                            newSpanRows = newRows
                        )
                        if (!ok) {
                            snackbarHostState.showSnackbar("Adjacent cells are occupied or out of grid")
                        }
                    }
                },
                onToggleTransparentBackground = { transparent ->
                    scope.launch {
                        val updatedJson = WidgetAppearanceConfig.withTransparentBackground(
                            raw = livePlacement.widgetConfigJson,
                            transparent = transparent
                        )
                        workspaceRepository.updateWidgetConfig(livePlacement.id, updatedJson)
                    }
                },
                onUpdateClockConfig = { newConfig ->
                    scope.launch {
                        workspaceRepository.updateWidgetConfig(livePlacement.id, newConfig.toJson())
                    }
                },
                onUpdatePhotoSliderConfig = { newConfig ->
                    scope.launch {
                        workspaceRepository.updateWidgetConfig(livePlacement.id, newConfig.toJson())
                    }
                },
                onPickPhotoSliderFolder = {
                    pendingPhotoSliderPlacementId = livePlacement.id
                    photoSliderFolderLauncher.launch(null)
                },
                onEditScribble = { editingScribblePlacementId = livePlacement.id },
                onStartMove = { movingPlacement = livePlacement },
                onRemove = {
                    scope.launch {
                        if (livePlacement.itemType == PlacementItemType.APP_WIDGET.name &&
                            livePlacement.appWidgetId > 0
                        ) {
                            widgetHost.deleteAppWidgetId(livePlacement.appWidgetId)
                        }
                        workspaceRepository.removePlacement(livePlacement.id)
                    }
                },
                onDismiss = { widgetActionTarget = null }
            )
        }

        editingScribblePlacementId?.let { scribbleId ->
            val currentContent = scribbleNotes[scribbleId]?.content.orEmpty()
            ScribbleEditorDialog(
                initialContent = currentContent,
                onContentChanged = { updated ->
                    scope.launch { workspaceRepository.saveScribbleNote(scribbleId, updated) }
                },
                onDismiss = { editingScribblePlacementId = null }
            )
        }

        pendingCollision?.let { collision ->
            val targetIsFolder = collision.target.itemType == PlacementItemType.FOLDER.name
            val targetFolderTitle = foldersMap[collision.target.folderId]?.title ?: "Folder"
            val drawerApp = collision.movingDrawerApp
            val movingPlacementItem = collision.moving
            AlertDialog(
                onDismissRequest = { pendingCollision = null },
                title = {
                    Text(if (targetIsFolder) "Add to $targetFolderTitle?" else "Group into Folder?")
                },
                text = {
                    Text(
                        when {
                            drawerApp != null ->
                                "Create a folder containing ${drawerApp.label} and the existing app?"
                            targetIsFolder ->
                                "Choose whether to move this app inside $targetFolderTitle or swap slots."
                            else ->
                                "Choose whether to group these two apps into a folder or swap their slots."
                        }
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            scope.launch {
                                if (drawerApp != null) {
                                    workspaceRepository.groupDrawerAppWithPlacementIntoFolder(
                                        title = "Folder",
                                        drawerApp = drawerApp,
                                        targetAppPlacement = collision.target
                                    )
                                } else if (movingPlacementItem != null) {
                                    if (targetIsFolder && collision.target.folderId != null) {
                                        workspaceRepository.moveHomeAppIntoFolder(
                                            movingApp = movingPlacementItem,
                                            folderId = collision.target.folderId
                                        )
                                    } else {
                                        workspaceRepository.groupPlacementsIntoFolder(
                                            title = "Folder",
                                            movingApp = movingPlacementItem,
                                            targetApp = collision.target
                                        )
                                    }
                                }
                                pendingCollision = null
                                movingPlacement = null
                            }
                        }
                    ) {
                        Text(if (targetIsFolder) "Add to Folder" else "Create Folder")
                    }
                },
                dismissButton = {
                    Row {
                        if (movingPlacementItem != null) {
                            TextButton(
                                onClick = {
                                    scope.launch {
                                        if (collision.targetContainer == PlacementContainer.HOME) {
                                            workspaceRepository.moveOrSwapToHomeSlot(
                                                moving = movingPlacementItem,
                                                pageIndex = collision.pageIndex,
                                                column = collision.column,
                                                row = collision.row,
                                                occupant = collision.target,
                                                grid = activeGrid,
                                                formFactor = formFactor
                                            )
                                        } else {
                                            workspaceRepository.moveOrSwapToDockSlot(
                                                moving = movingPlacementItem,
                                                dockSlot = collision.dockSlot,
                                                occupant = collision.target
                                            )
                                        }
                                        pendingCollision = null
                                        movingPlacement = null
                                    }
                                }
                            ) {
                                Text("Swap")
                            }
                        }
                        TextButton(onClick = { pendingCollision = null }) {
                            Text("Cancel")
                        }
                    }
                }
            )
        }

        if (showAccessibilityPrompt) {
            AlertDialog(
                onDismissRequest = { showAccessibilityPrompt = false },
                title = { Text("Enable Gesture Service") },
                text = {
                    Text(
                        "Double-tap to lock screen (without disabling fingerprint/face unlock) and swipe-down notifications use BoringLauncher's Accessibility Gesture Service. BoringLauncher never reads screen content."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showAccessibilityPrompt = false
                            onOpenAccessibilitySettings()
                        }
                    ) {
                        Text("Open Accessibility Settings")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAccessibilityPrompt = false }) {
                        Text("Later")
                    }
                }
            )
        }
    }
}

@Composable
private fun HomeGridPage(
    grid: GridSpec,
    pageIndex: Int,
    pagePlacements: List<HomePlacementEntity>,
    foldersMap: Map<Long, FolderEntity>,
    folderItemsMap: Map<Long, List<FolderItemEntity>>,
    overrides: Map<String, AppOverrideEntity>,
    scribbleNotes: Map<Long, ScribbleNoteEntity>,
    showHomeLabels: Boolean,
    appsByKey: Map<String, InstalledApp>,
    appsRepository: InstalledAppsRepository,
    widgetHost: LauncherWidgetHost,
    isTorchOn: Boolean,
    torchAvailable: Boolean,
    movingPlacement: HomePlacementEntity?,
    resizingPlacementId: Long?,
    activeDragPlacementId: Long?,
    openFolderPlacementId: Long?,
    isDraggingApp: Boolean,
    highlightedTarget: DragDropTarget.HomeCell?,
    onFolderBoundsChanged: (Long, Rect) -> Unit,
    onTapApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp, HomePlacementEntity) -> Unit,
    onTapFolder: (FolderEntity, HomePlacementEntity) -> Unit,
    onLongPressFolder: (FolderEntity, HomePlacementEntity) -> Unit,
    onOpenSystemClock: () -> Unit,
    onToggleTorch: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onLockFromWidget: () -> Unit,
    onEditScribble: (Long) -> Unit,
    onPickPhotoSliderFolder: (Long) -> Unit,
    onLongPressWidget: (HomePlacementEntity) -> Unit,
    onHoldArmed: (Boolean) -> Unit,
    onStartDrag: (HomePlacementEntity, Offset) -> Unit,
    onMoveDrag: (Offset) -> Unit,
    onEndDrag: (Offset) -> Unit,
    onCancelDrag: () -> Unit,
    onResizeBounds: (HomePlacementEntity, Int, Int, Int, Int) -> Unit,
    onDismissResize: () -> Unit,
    onDoubleTapEmpty: () -> Unit,
    onLongPressEmpty: () -> Unit,
    onSelectMoveTarget: (Int, Int, HomePlacementEntity?) -> Unit
) {
    val tokens = BoringThemeTokens.surfaces
    val inMoveMode = movingPlacement != null
    val occupiedCells = remember(pagePlacements, pageIndex) {
        HomePlacementSolver.occupiedCellsOnPage(pagePlacements, pageIndex)
    }
    val density = LocalDensity.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val gap = 8.dp
        val cellWidth = (maxWidth - gap * (grid.columns - 1)) / grid.columns
        val cellHeight = (maxHeight - gap * (grid.rows - 1)) / grid.rows
        val cellStepWidthPx = with(density) { (cellWidth + gap).toPx() }
        val cellStepHeightPx = with(density) { (cellHeight + gap).toPx() }

        val highlightedCell = highlightedTarget?.let { it.column to it.row }
        val isSingleHoverHighlight = highlightedTarget != null &&
            highlightedTarget.spanCols == 1 && highlightedTarget.spanRows == 1

        for (row in 0 until grid.rows) {
            for (col in 0 until grid.columns) {
                val isHovered = isSingleHoverHighlight && highlightedCell == (col to row)
                val isOccupied = (col to row) in occupiedCells
                if (isOccupied && !isHovered) continue

                Box(
                    modifier = Modifier
                        .offset(x = (cellWidth + gap) * col, y = (cellHeight + gap) * row)
                        .size(width = cellWidth, height = cellHeight)
                        .clip(RoundedCornerShape(18.dp))
                        .then(
                            if (isHovered) {
                                Modifier
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.24f))
                                    .border(
                                        width = 1.5.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(18.dp)
                                    )
                            } else if (inMoveMode) {
                                Modifier
                                    .border(
                                        width = 1.dp,
                                        color = tokens.slotOutline,
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .clickable { onSelectMoveTarget(col, row, null) }
                            } else if (!isOccupied) {
                                Modifier.pointerInput(pageIndex, col, row, resizingPlacementId) {
                                    detectTapGestures(
                                        onTap = {
                                            if (resizingPlacementId != null) onDismissResize()
                                        },
                                        onDoubleTap = { onDoubleTapEmpty() },
                                        onLongPress = { onLongPressEmpty() }
                                    )
                                }
                            } else {
                                Modifier
                            }
                        )
                )
            }
        }

        // Full-span preview highlight when dragging a multi-cell folder or widget
        if (highlightedTarget != null && (highlightedTarget.spanCols > 1 || highlightedTarget.spanRows > 1)) {
            val validDrop = HomePlacementSolver.canPlaceWithSpan(
                placements = pagePlacements,
                grid = grid,
                pageIndex = pageIndex,
                column = highlightedTarget.column,
                row = highlightedTarget.row,
                spanCols = highlightedTarget.spanCols,
                spanRows = highlightedTarget.spanRows,
                excludePlacementId = activeDragPlacementId
            )
            val spanW = cellWidth * highlightedTarget.spanCols + gap * (highlightedTarget.spanCols - 1)
            val spanH = cellHeight * highlightedTarget.spanRows + gap * (highlightedTarget.spanRows - 1)
            val highlightColor = if (validDrop) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            Box(
                modifier = Modifier
                    .offset(
                        x = (cellWidth + gap) * highlightedTarget.column,
                        y = (cellHeight + gap) * highlightedTarget.row
                    )
                    .size(width = spanW, height = spanH)
                    .clip(RoundedCornerShape(22.dp))
                    .background(highlightColor.copy(alpha = 0.20f))
                    .border(2.dp, highlightColor.copy(alpha = 0.85f), RoundedCornerShape(22.dp))
            )
        }

        for (placement in pagePlacements) {
            val spanCols = placement.spanCols.coerceIn(1, grid.columns)
            val spanRows = placement.spanRows.coerceIn(1, grid.rows)
            val itemWidth = cellWidth * spanCols + gap * (spanCols - 1)
            val itemHeight = cellHeight * spanRows + gap * (spanRows - 1)
            val itemModifier = Modifier
                .offset(x = (cellWidth + gap) * placement.column, y = (cellHeight + gap) * placement.row)
                .size(width = itemWidth, height = itemHeight)
            val isMoveSource = movingPlacement?.id == placement.id
            val isDraggingThis = activeDragPlacementId == placement.id
            val isResizingThis = resizingPlacementId == placement.id
            val gestureModifier = itemModifier.alpha(if (isDraggingThis) 0.35f else 1f)

            when (placement.itemType) {
                PlacementItemType.FOLDER.name -> {
                    val folder = placement.folderId?.let { foldersMap[it] } ?: continue
                    val memberApps = folderItemsMap[folder.id].orEmpty().mapNotNull { item ->
                        appsByKey[AppKey.build(item.userSerial, item.packageName, item.activityName)]
                    }
                    val isFolderDropTarget = isDraggingApp &&
                        !isDraggingThis &&
                        highlightedCell != null &&
                        highlightedCell.first in placement.column until (placement.column + spanCols) &&
                        highlightedCell.second in placement.row until (placement.row + spanRows)
                    val isFolderOpened = openFolderPlacementId == placement.id
                    val dropSwellScale by animateFloatAsState(
                        targetValue = if (isFolderDropTarget) 1.08f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "folderDropSwell"
                    )

                    Box(
                        modifier = gestureModifier
                            .graphicsLayer {
                                scaleX = dropSwellScale
                                scaleY = dropSwellScale
                            }
                            .alpha(if (isFolderOpened) 0.10f else 1f)
                            .onGloballyPositioned { onFolderBoundsChanged(placement.id, it.boundsInWindow()) }
                    ) {
                        DraggablePlacementBox(
                            enabled = !inMoveMode && !isResizingThis,
                            placementKey = placement.id,
                            onHoldArmed = onHoldArmed,
                            onLongPress = { onLongPressFolder(folder, placement) },
                            onDragStart = { pos -> onStartDrag(placement, pos) },
                            onDragMove = onMoveDrag,
                            onDragEnd = onEndDrag,
                            onDragCancel = onCancelDrag,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            FolderTile(
                                folder = folder,
                                memberApps = memberApps,
                                overrides = overrides,
                                appsRepository = appsRepository,
                                spanCols = spanCols,
                                spanRows = spanRows,
                                showLabel = showHomeLabels,
                                isMoveSource = isMoveSource,
                                enableClickModifier = !isResizingThis,
                                onClick = {
                                    if (inMoveMode) {
                                        onSelectMoveTarget(placement.column, placement.row, placement)
                                    } else {
                                        onTapFolder(folder, placement)
                                    }
                                },
                                onLongPress = {},
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (isFolderDropTarget) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.20f))
                                    .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(22.dp)),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                ) {
                                    Text(
                                        text = "Add",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        if (isResizingThis) {
                            EdgeResizeOverlay(
                                placement = placement,
                                grid = grid,
                                cellStepWidthPx = cellStepWidthPx,
                                cellStepHeightPx = cellStepHeightPx,
                                onResizeBounds = { c, r, w, h ->
                                    onResizeBounds(placement, c, r, w, h)
                                }
                            )
                        }
                    }
                }

                PlacementItemType.APP_WIDGET.name -> {
                    val widgetAppearance = WidgetAppearanceConfig.parse(placement.widgetConfigJson)
                    Box(modifier = gestureModifier) {
                        HostedAppWidgetCard(
                            appWidgetId = placement.appWidgetId,
                            widgetHost = widgetHost,
                            inMoveMode = inMoveMode,
                            isMoveSource = isMoveSource,
                            dragAndMenuEnabled = !inMoveMode && !isResizingThis,
                            transparentBackground = widgetAppearance.transparentBackground,
                            onHoldArmed = onHoldArmed,
                            onMoveSelect = {
                                onSelectMoveTarget(placement.column, placement.row, placement)
                            },
                            onLongPress = {
                                if (!inMoveMode) onLongPressWidget(placement)
                            },
                            onDragStart = { rawX, rawY ->
                                onStartDrag(placement, Offset(rawX, rawY))
                            },
                            onDragMove = { rawX, rawY ->
                                onMoveDrag(Offset(rawX, rawY))
                            },
                            onDragEnd = { rawX, rawY ->
                                onEndDrag(Offset(rawX, rawY))
                            },
                            onDragCancel = onCancelDrag,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isResizingThis) {
                            EdgeResizeOverlay(
                                placement = placement,
                                grid = grid,
                                cellStepWidthPx = cellStepWidthPx,
                                cellStepHeightPx = cellStepHeightPx,
                                onResizeBounds = { c, r, w, h ->
                                    onResizeBounds(placement, c, r, w, h)
                                }
                            )
                        }
                    }
                }

                PlacementItemType.BUILTIN_WIDGET.name -> {
                    val widgetType = BuiltinWidgetType.entries
                        .firstOrNull { it.name == placement.builtinWidgetType }
                        ?: BuiltinWidgetType.CLOCK
                    val widgetAppearance = WidgetAppearanceConfig.parse(placement.widgetConfigJson)

                    Box(modifier = gestureModifier) {
                        DraggablePlacementBox(
                            enabled = !inMoveMode && !isResizingThis,
                            placementKey = placement.id,
                            onHoldArmed = onHoldArmed,
                            onLongPress = { onLongPressWidget(placement) },
                            onDragStart = { pos -> onStartDrag(placement, pos) },
                            onDragMove = onMoveDrag,
                            onDragEnd = onEndDrag,
                            onDragCancel = onCancelDrag,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            when (widgetType) {
                                BuiltinWidgetType.CLOCK -> ClockWidgetCard(
                                    config = ClockWidgetConfig.parse(placement.widgetConfigJson),
                                    isMoveSource = isMoveSource,
                                    onOpenSystemClock = {
                                        if (inMoveMode) {
                                            onSelectMoveTarget(placement.column, placement.row, placement)
                                        } else {
                                            onOpenSystemClock()
                                        }
                                    },
                                    onLongPress = {},
                                    modifier = Modifier.fillMaxSize()
                                )

                                BuiltinWidgetType.QUICK_ACTIONS -> QuickActionsWidgetCard(
                                    spanCols = spanCols,
                                    spanRows = spanRows,
                                    isTorchOn = isTorchOn,
                                    torchAvailable = torchAvailable,
                                    isMoveSource = isMoveSource,
                                    transparentBackground = widgetAppearance.transparentBackground,
                                    onToggleTorch = {
                                        if (inMoveMode) {
                                            onSelectMoveTarget(placement.column, placement.row, placement)
                                        } else {
                                            onToggleTorch()
                                        }
                                    },
                                    onOpenSystemSettings = {
                                        if (inMoveMode) {
                                            onSelectMoveTarget(placement.column, placement.row, placement)
                                        } else {
                                            onOpenSystemSettings()
                                        }
                                    },
                                    onLockScreen = {
                                        if (inMoveMode) {
                                            onSelectMoveTarget(placement.column, placement.row, placement)
                                        } else {
                                            onLockFromWidget()
                                        }
                                    },
                                    onLongPress = {},
                                    modifier = Modifier.fillMaxSize()
                                )

                                BuiltinWidgetType.SCRIBBLE_PAD -> ScribblePadWidgetCard(
                                    content = scribbleNotes[placement.id]?.content.orEmpty(),
                                    updatedAtEpochMs = scribbleNotes[placement.id]?.updatedAtEpochMs ?: 0L,
                                    isMoveSource = isMoveSource,
                                    transparentBackground = widgetAppearance.transparentBackground,
                                    onOpenEditor = {
                                        if (inMoveMode) {
                                            onSelectMoveTarget(placement.column, placement.row, placement)
                                        } else {
                                            onEditScribble(placement.id)
                                        }
                                    },
                                    onLongPress = {},
                                    modifier = Modifier.fillMaxSize()
                                )

                                BuiltinWidgetType.PHOTO_SLIDER -> PhotoSliderWidgetCard(
                                    config = PhotoSliderConfig.parse(placement.widgetConfigJson),
                                    isMoveSource = isMoveSource,
                                    onChooseFolder = {
                                        if (inMoveMode) {
                                            onSelectMoveTarget(placement.column, placement.row, placement)
                                        } else {
                                            onPickPhotoSliderFolder(placement.id)
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        if (isResizingThis) {
                            EdgeResizeOverlay(
                                placement = placement,
                                grid = grid,
                                cellStepWidthPx = cellStepWidthPx,
                                cellStepHeightPx = cellStepHeightPx,
                                onResizeBounds = { c, r, w, h ->
                                    onResizeBounds(placement, c, r, w, h)
                                }
                            )
                        }
                    }
                }

                else -> {
                    val app = appsByKey[
                        AppKey.build(placement.userSerial, placement.packageName, placement.activityName)
                    ] ?: continue
                    DraggablePlacementBox(
                        enabled = !inMoveMode && resizingPlacementId == null,
                        placementKey = placement.id,
                        onHoldArmed = onHoldArmed,
                        onLongPress = { onLongPressApp(app, placement) },
                        onDragStart = { pos -> onStartDrag(placement, pos) },
                        onDragMove = onMoveDrag,
                        onDragEnd = onEndDrag,
                        onDragCancel = onCancelDrag,
                        modifier = gestureModifier
                    ) {
                        AppIconTile(
                            app = app,
                            override = overrides[app.appKey],
                            appsRepository = appsRepository,
                            labelOverride = placement.customLabel,
                            showLabel = showHomeLabels,
                            labelColor = Color.White,
                            isMoveSource = isMoveSource,
                            enableLongPress = false,
                            onClick = {
                                if (inMoveMode) {
                                    onSelectMoveTarget(placement.column, placement.row, placement)
                                } else {
                                    onTapApp(app)
                                }
                            },
                            onLongPress = {},
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PageIndicatorRow(
    pageCount: Int,
    currentPage: Int,
    showShelfIndicator: Boolean = false,
    shelfActive: Boolean = false
) {
    val tokens = BoringThemeTokens.surfaces
    val style = tokens.style
    val isExpressive = style == SurfaceStyle.FLUID_EXPRESSIVE
    val isNeon = style == SurfaceStyle.NEON
    val isFlat = style == SurfaceStyle.MATERIAL

    val pillShape = RoundedCornerShape(999.dp)
    Surface(
        shape = pillShape,
        color = Color.Transparent,
        border = null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showShelfIndicator) {
                val shelfWidth by animateDpAsState(
                    targetValue = if (shelfActive) 16.dp else 6.dp,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "shelfIndicatorWidth"
                )
                Box(
                    modifier = Modifier
                        .width(shelfWidth)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(
                            if (shelfActive) MaterialTheme.colorScheme.primary
                            else tokens.badgeContent.copy(alpha = 0.40f)
                        )
                )
            }
            repeat(pageCount) { index ->
                val active = index == currentPage
                val targetWidth = when {
                    !active -> 6.dp
                    isExpressive || isNeon -> 24.dp
                    isFlat -> 14.dp
                    else -> 18.dp
                }
                val width by animateDpAsState(
                    targetValue = targetWidth,
                    animationSpec = when {
                        isFlat -> tween(130)
                        isExpressive -> spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                        else -> spring(stiffness = Spring.StiffnessMediumLow)
                    },
                    label = "pageIndicatorWidth"
                )
                val height by animateDpAsState(
                    targetValue = if (active && isExpressive) 8.dp else 6.dp,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
                    label = "pageIndicatorHeight"
                )
                Box(
                    modifier = Modifier
                        .width(width)
                        .height(height)
                        .clip(CircleShape)
                        .background(
                            when {
                                active && (isExpressive || isNeon) -> MaterialTheme.colorScheme.primary
                                active -> tokens.badgeContent
                                else -> tokens.badgeContent.copy(alpha = 0.36f)
                            }
                        )
                )
            }
        }
    }
}

@Composable
private fun AdaptiveDockBar(
    dockCapacity: Int,
    formFactor: DeviceFormFactor,
    dockStyle: DockStylePreset,
    dockBackground: DockBackgroundPreset,
    dockOpacity: Float,
    dockCorners: DockCornerPreset,
    dockShowLabels: Boolean,
    dockPlacements: Map<Int, HomePlacementEntity>,
    foldersMap: Map<Long, FolderEntity>,
    folderItemsMap: Map<Long, List<FolderItemEntity>>,
    overrides: Map<String, AppOverrideEntity>,
    appsByKey: Map<String, InstalledApp>,
    appsRepository: InstalledAppsRepository,
    movingPlacement: HomePlacementEntity?,
    activeDragPlacementId: Long?,
    openFolderPlacementId: Long?,
    isDraggingApp: Boolean,
    highlightedSlot: Int?,
    onFolderBoundsChanged: (Long, Rect) -> Unit,
    onTapApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp, HomePlacementEntity) -> Unit,
    onTapFolder: (FolderEntity, HomePlacementEntity) -> Unit,
    onLongPressFolder: (FolderEntity, HomePlacementEntity) -> Unit,
    onStartDrag: (HomePlacementEntity, Offset) -> Unit,
    onMoveDrag: (Offset) -> Unit,
    onEndDrag: (Offset) -> Unit,
    onCancelDrag: () -> Unit,
    onDoubleTapEmpty: () -> Unit,
    onLongPressEmpty: () -> Unit,
    onSelectMoveTarget: (Int, HomePlacementEntity?) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = BoringThemeTokens.surfaces
    val brushes = rememberSurfaceBrushes(tokens)
    val haptics = rememberBoringHaptics()
    val isFrosted = tokens.style == SurfaceStyle.FROSTED
    val dockHorizontalPadding = if (formFactor == DeviceFormFactor.TABLET) 16.dp else 12.dp
    val inMoveMode = movingPlacement != null

    val dockShape = when (dockCorners) {
        DockCornerPreset.SHARP -> RoundedCornerShape(8.dp)
        DockCornerPreset.SOFT -> {
            val softCorner = if (isFrosted) 28.dp else adaptiveCardCorner(20.dp)
            when (dockStyle) {
                DockStylePreset.EDGE_SHELF -> RoundedCornerShape(
                    topStart = softCorner,
                    topEnd = softCorner,
                    bottomStart = 6.dp,
                    bottomEnd = 6.dp
                )
                DockStylePreset.TOP_ACCENT_BAR -> RoundedCornerShape(
                    topStart = 4.dp,
                    topEnd = 4.dp,
                    bottomStart = softCorner,
                    bottomEnd = softCorner
                )
                else -> RoundedCornerShape(softCorner)
            }
        }
        DockCornerPreset.PILL -> {
            if (tokens.style == SurfaceStyle.MATERIAL) {
                RoundedCornerShape(18.dp)
            } else {
                when (dockStyle) {
                    DockStylePreset.EDGE_SHELF -> RoundedCornerShape(
                        topStart = CornerSize(50),
                        topEnd = CornerSize(50),
                        bottomStart = CornerSize(6.dp),
                        bottomEnd = CornerSize(6.dp)
                    )
                    DockStylePreset.TOP_ACCENT_BAR -> RoundedCornerShape(
                        topStart = CornerSize(4.dp),
                        topEnd = CornerSize(4.dp),
                        bottomStart = CornerSize(50),
                        bottomEnd = CornerSize(50)
                    )
                    else -> RoundedCornerShape(percent = 50)
                }
            }
        }
    }

    val clampedOpacity = dockOpacity.coerceIn(0f, 1f)
    val fillTop = when (dockStyle) {
        DockStylePreset.MINIMAL_TRANSPARENT -> Color.Transparent
        else -> when (dockBackground) {
            DockBackgroundPreset.THEME_DEFAULT -> when (tokens.style) {
                SurfaceStyle.FROSTED -> Color(0xFFEDF3FC).copy(alpha = (clampedOpacity * 0.24f).coerceIn(0.16f, 0.30f))
                else -> tokens.dockContainer.copy(alpha = clampedOpacity)
            }
            DockBackgroundPreset.CLEAR -> if (isFrosted) {
                Color(0xFFEDF3FC).copy(alpha = (clampedOpacity * 0.18f).coerceIn(0.12f, 0.24f))
            } else {
                Color.White.copy(alpha = clampedOpacity * 0.22f)
            }
            DockBackgroundPreset.DARK_MATTE -> Color(0xFF0E1116).copy(alpha = clampedOpacity)
            DockBackgroundPreset.ACCENT_TINT -> MaterialTheme.colorScheme.primaryContainer.copy(
                alpha = clampedOpacity * 0.88f
            )
        }
    }
    val fillBottom = when {
        fillTop == Color.Transparent -> Color.Transparent
        dockBackground == DockBackgroundPreset.THEME_DEFAULT && isFrosted ->
            Color(0xFF2B3543).copy(alpha = (clampedOpacity * 0.42f).coerceIn(0.30f, 0.50f))
        dockBackground == DockBackgroundPreset.CLEAR && isFrosted ->
            Color(0xFF2C3645).copy(alpha = (clampedOpacity * 0.34f).coerceIn(0.24f, 0.40f))
        else -> fillTop.copy(alpha = (fillTop.alpha * 0.90f).coerceIn(0f, 1f))
    }
    val dockFillBrush = if (tokens.style == SurfaceStyle.MATERIAL && fillTop != Color.Transparent) {
        androidx.compose.ui.graphics.SolidColor(fillTop)
    } else {
        Brush.verticalGradient(colors = listOf(fillTop, fillBottom))
    }

    val showShadow = dockStyle == DockStylePreset.FLOATING_DOCK &&
        clampedOpacity > 0.08f &&
        !isFrosted &&
        dockBackground != DockBackgroundPreset.CLEAR
    val borderStroke = when {
        dockStyle == DockStylePreset.FLOATING_DOCK && clampedOpacity > 0.04f ->
            BorderStroke(
                width = when (tokens.style) {
                    SurfaceStyle.NEON -> 1.25.dp
                    SurfaceStyle.FROSTED -> 0.85.dp
                    else -> 1.dp
                },
                brush = brushes.dockBorder
            )
        tokens.style == SurfaceStyle.NEON && dockStyle != DockStylePreset.MINIMAL_TRANSPARENT ->
            BorderStroke(width = 1.15.dp, brush = brushes.dockBorder)
        else -> null
    }
    val dockHeight = if (dockShowLabels) 82.dp else 66.dp
    val maxDockWidth = when {
        formFactor == DeviceFormFactor.TABLET -> 780.dp
        dockStyle == DockStylePreset.EDGE_SHELF -> 560.dp
        else -> 460.dp
    }
    val iconSize = if (dockShowLabels) 38.dp else 44.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = maxDockWidth)
            .height(dockHeight)
            .neonGlowBorder(dockShape, glowRadius = 14.dp, strokeWidth = 1.5.dp, enabled = borderStroke != null)
            .then(
                if (showShadow) {
                    Modifier.shadow(elevation = 10.dp, shape = dockShape, clip = false)
                } else {
                    Modifier
                }
            )
            .clip(dockShape)
    ) {
        if (dockStyle != DockStylePreset.MINIMAL_TRANSPARENT &&
            (dockBackground == DockBackgroundPreset.THEME_DEFAULT || dockBackground == DockBackgroundPreset.CLEAR)
        ) {
            FrostedGlassBackdropLayer(modifier = Modifier.matchParentSize())
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(dockFillBrush)
        )
        if (dockStyle == DockStylePreset.EDGE_SHELF && clampedOpacity > 0.04f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.28f),
                                Color.Transparent
                            )
                        )
                    )
            )
        } else if (dockStyle == DockStylePreset.TOP_ACCENT_BAR) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.28f)
                    .height(2.5.dp)
                    .padding(top = 1.dp)
                    .align(Alignment.TopCenter)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.85f))
            )
        }

        Surface(
            shape = dockShape,
            color = Color.Transparent,
            border = borderStroke,
            modifier = Modifier.fillMaxSize()
        ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = dockHorizontalPadding,
                    vertical = if (dockShowLabels) 5.dp else 6.dp
                ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(dockCapacity) { slot ->
                val placement = dockPlacements[slot]
                val isHovered = highlightedSlot == slot
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                        .then(
                            if (isHovered) {
                                Modifier
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.24f))
                                    .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                            } else if (inMoveMode) {
                                Modifier
                                    .border(1.dp, tokens.slotOutline, RoundedCornerShape(16.dp))
                                    .clickable { onSelectMoveTarget(slot, placement) }
                            } else if (placement == null) {
                                Modifier.pointerInput(slot) {
                                    detectTapGestures(
                                        onDoubleTap = { onDoubleTapEmpty() },
                                        onLongPress = { onLongPressEmpty() }
                                    )
                                }
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (placement != null) {
                        val isDraggingThis = activeDragPlacementId == placement.id
                        val slotAlpha = if (isDraggingThis) 0.35f else 1f
                        if (placement.itemType == PlacementItemType.FOLDER.name) {
                            val folder = placement.folderId?.let { foldersMap[it] }
                            if (folder != null) {
                                val memberApps = folderItemsMap[folder.id].orEmpty().mapNotNull { item ->
                                    appsByKey[AppKey.build(item.userSerial, item.packageName, item.activityName)]
                                }
                                val isDockFolderTarget = isHovered && isDraggingApp && !isDraggingThis
                                val isDockFolderOpened = openFolderPlacementId == placement.id
                                val dockSwellScale by animateFloatAsState(
                                    targetValue = if (isDockFolderTarget) 1.12f else 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    ),
                                    label = "dockFolderDropSwell"
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = dockSwellScale
                                            scaleY = dockSwellScale
                                        }
                                        .alpha(if (isDockFolderOpened) 0.10f else 1f)
                                        .onGloballyPositioned { onFolderBoundsChanged(placement.id, it.boundsInWindow()) }
                                ) {
                                    DraggablePlacementBox(
                                        enabled = !inMoveMode,
                                        placementKey = placement.id,
                                        onLongPress = { onLongPressFolder(folder, placement) },
                                        onDragStart = { pos -> onStartDrag(placement, pos) },
                                        onDragMove = onMoveDrag,
                                        onDragEnd = onEndDrag,
                                        onDragCancel = onCancelDrag,
                                        modifier = Modifier.fillMaxSize().alpha(slotAlpha)
                                    ) {
                                        FolderTile(
                                            folder = folder,
                                            memberApps = memberApps,
                                            overrides = overrides,
                                            appsRepository = appsRepository,
                                            spanCols = 1,
                                            spanRows = 1,
                                            showLabel = dockShowLabels,
                                            isMoveSource = movingPlacement?.id == placement.id,
                                            enableClickModifier = true,
                                            onClick = {
                                                haptics.tap()
                                                if (inMoveMode) {
                                                    onSelectMoveTarget(slot, placement)
                                                } else {
                                                    onTapFolder(folder, placement)
                                                }
                                            },
                                            onLongPress = {},
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    if (isDockFolderTarget) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .padding(bottom = 2.dp)
                                        ) {
                                            Text(
                                                text = "Add",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            val app = appsByKey[
                                AppKey.build(placement.userSerial, placement.packageName, placement.activityName)
                            ]
                            if (app != null) {
                                DraggablePlacementBox(
                                    enabled = !inMoveMode,
                                    placementKey = placement.id,
                                    onLongPress = { onLongPressApp(app, placement) },
                                    onDragStart = { pos -> onStartDrag(placement, pos) },
                                    onDragMove = onMoveDrag,
                                    onDragEnd = onEndDrag,
                                    onDragCancel = onCancelDrag,
                                    modifier = Modifier.fillMaxSize().alpha(slotAlpha)
                                ) {
                                    AppIconTile(
                                        app = app,
                                        override = overrides[app.appKey],
                                        appsRepository = appsRepository,
                                        showLabel = dockShowLabels,
                                        iconSize = iconSize,
                                        isMoveSource = movingPlacement?.id == placement.id,
                                        enableLongPress = false,
                                        onClick = {
                                            haptics.tap()
                                            if (inMoveMode) {
                                                onSelectMoveTarget(slot, placement)
                                            } else {
                                                onTapApp(app)
                                            }
                                        },
                                        onLongPress = {},
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

private fun resolvePlacementTitle(
    placement: HomePlacementEntity,
    foldersMap: Map<Long, FolderEntity>,
    appsByKey: Map<String, InstalledApp>,
    widgetHost: LauncherWidgetHost
): String = when (placement.itemType) {
    PlacementItemType.FOLDER.name -> foldersMap[placement.folderId]?.title ?: "Folder"
    PlacementItemType.BUILTIN_WIDGET.name -> {
        BuiltinWidgetType.entries
            .firstOrNull { it.name == placement.builtinWidgetType }
            ?.displayName
            ?: "Widget"
    }
    PlacementItemType.APP_WIDGET.name -> {
        widgetHost.getAppWidgetInfo(placement.appWidgetId)?.provider?.shortClassName
            ?.substringAfterLast('.')
            ?: "App Widget"
    }
    else -> appsByKey[
        AppKey.build(placement.userSerial, placement.packageName, placement.activityName)
    ]?.label ?: "App"
}

private fun openSystemClock(context: Context) {
    val alarmsIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val launched = runCatching {
        context.startActivity(alarmsIntent)
        true
    }.getOrDefault(false)
    if (!launched) {
        val fallback = Intent(AlarmClock.ACTION_SHOW_TIMERS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(fallback) }
    }
}

private fun openAndroidSettings(context: Context) {
    val intent = Intent(Settings.ACTION_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}
