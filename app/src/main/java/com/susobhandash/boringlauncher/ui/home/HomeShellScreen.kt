package com.susobhandash.boringlauncher.ui.home

import android.app.Activity
import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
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
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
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
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VisibilityOff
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.animation.core.animate
import kotlinx.coroutines.Job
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
import com.susobhandash.boringlauncher.core.model.AppShortcutItem
import com.susobhandash.boringlauncher.core.model.AutoMinimalRule
import com.susobhandash.boringlauncher.core.model.DeviceFormFactor
import com.susobhandash.boringlauncher.core.model.DeviceProfileDefaults
import com.susobhandash.boringlauncher.core.model.DockBackgroundPreset
import com.susobhandash.boringlauncher.core.model.DockCornerPreset
import com.susobhandash.boringlauncher.core.model.DockStylePreset
import com.susobhandash.boringlauncher.core.model.FrostedGlassPolarity
import com.susobhandash.boringlauncher.core.model.DrawerFolderPreviewGrid
import com.susobhandash.boringlauncher.core.model.DrawerViewMode
import com.susobhandash.boringlauncher.core.model.FontFamilyPreset
import com.susobhandash.boringlauncher.core.model.GridSpec
import com.susobhandash.boringlauncher.core.model.HomePlacementSolver
import com.susobhandash.boringlauncher.core.model.IconShapePreset
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.core.model.LinkNoteItem
import com.susobhandash.boringlauncher.core.model.LinkNotesCodec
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
import com.susobhandash.boringlauncher.data.db.WidgetStackItemEntity
import com.susobhandash.boringlauncher.data.media.MediaPlaybackController
import com.susobhandash.boringlauncher.data.media.MediaPlaybackSnapshot
import com.susobhandash.boringlauncher.data.preferences.LauncherPreferences
import com.susobhandash.boringlauncher.data.usage.UsageStatsRepository
import com.susobhandash.boringlauncher.data.usage.UsageSummaryState
import com.susobhandash.boringlauncher.data.wallpaper.WallpaperEngine
import com.susobhandash.boringlauncher.data.widgets.GridCellMetrics
import com.susobhandash.boringlauncher.data.widgets.LauncherWidgetHost
import com.susobhandash.boringlauncher.data.widgets.WidgetProviderEntry
import com.susobhandash.boringlauncher.data.workspace.LauncherWorkspaceRepository
import com.susobhandash.boringlauncher.system.LauncherSystemActions
import com.susobhandash.boringlauncher.system.MinimalSystemActions
import com.susobhandash.boringlauncher.system.TorchController
import com.susobhandash.boringlauncher.ui.components.AppActionSheet
import com.susobhandash.boringlauncher.ui.components.AppIconTile
import com.susobhandash.boringlauncher.ui.components.PlacementQuickActionOverlay
import com.susobhandash.boringlauncher.ui.components.QuickOverlayAction
import com.susobhandash.boringlauncher.ui.components.ShortcutActionSheet
import com.susobhandash.boringlauncher.ui.components.ShortcutIconTile
import com.susobhandash.boringlauncher.ui.drawer.AppDrawerOverlay
import com.susobhandash.boringlauncher.ui.folders.FolderActionSheet
import com.susobhandash.boringlauncher.ui.folders.FolderPopupDialog
import com.susobhandash.boringlauncher.ui.folders.FolderTile
import com.susobhandash.boringlauncher.ui.folders.resolveFolderMemberEntries
import com.susobhandash.boringlauncher.ui.settings.LauncherSettingsSheet
import com.susobhandash.boringlauncher.ui.shelf.LeftShelfPage
import com.susobhandash.boringlauncher.ui.shelf.SHELF_NOTE_PLACEMENT_ID
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.ui.theme.FrostedGlassBackdropLayer
import com.susobhandash.boringlauncher.ui.theme.ProvideSurfaceTokens
import com.susobhandash.boringlauncher.ui.theme.adaptiveCardCorner
import com.susobhandash.boringlauncher.ui.theme.neonGlowBorder
import com.susobhandash.boringlauncher.ui.theme.nothingDotMatrix
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics
import com.susobhandash.boringlauncher.ui.theme.rememberExpressivePressShape
import com.susobhandash.boringlauncher.ui.theme.rememberFrostedLayerState
import com.susobhandash.boringlauncher.ui.theme.rememberSurfaceBrushes
import com.susobhandash.boringlauncher.ui.theme.tactilePressScale
import com.susobhandash.boringlauncher.ui.widgets.ClockWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.ClockWidgetConfig
import com.susobhandash.boringlauncher.ui.widgets.HostedAppWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.LinkNotesManagerDialog
import com.susobhandash.boringlauncher.ui.widgets.LinkNotesWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.MediaPlayerWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.MediaPlayerWidgetConfig
import com.susobhandash.boringlauncher.ui.widgets.NextWallpaperWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.PhotoSliderConfig
import com.susobhandash.boringlauncher.ui.widgets.PhotoSliderWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.QuickActionsWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.HomeControls
import com.susobhandash.boringlauncher.ui.widgets.QuickActionsWidgetConfig
import com.susobhandash.boringlauncher.ui.widgets.ScreenTimeWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.ScreenTimeWidgetConfig
import com.susobhandash.boringlauncher.ui.widgets.SearchWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.SearchWidgetConfig
import com.susobhandash.boringlauncher.ui.widgets.ScribbleEditorDialog
import com.susobhandash.boringlauncher.ui.widgets.ScribblePadWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.BuddyPlaygroundConfig
import com.susobhandash.boringlauncher.ui.widgets.BuddyPlaygroundWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.CalendarAgendaConfig
import com.susobhandash.boringlauncher.ui.widgets.rememberBuddyThemeSpec
import com.susobhandash.utilities.buddy.BuddyRuntime
import com.susobhandash.utilities.buddy.model.BuddyCoverRect
import com.susobhandash.utilities.buddy.model.BuddyThemeSpec
import com.susobhandash.utilities.buddy.ui.BuddyHomeRoamState
import com.susobhandash.utilities.buddy.ui.BuddyRoamLayer
import com.susobhandash.utilities.buddy.ui.rememberBuddyHomeRoamState
import com.susobhandash.boringlauncher.ui.widgets.CalendarAgendaWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.CoffeeTrackerConfig
import com.susobhandash.boringlauncher.ui.widgets.CoffeeTrackerWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.DailyQuoteConfig
import com.susobhandash.boringlauncher.ui.widgets.DailyQuoteWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.HabitTrackerConfig
import com.susobhandash.boringlauncher.ui.widgets.HabitTrackerWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.QuickContactsConfig
import com.susobhandash.boringlauncher.ui.widgets.QuickContactsWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.TapCounterConfig
import com.susobhandash.boringlauncher.ui.widgets.TapCounterWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.WidgetActionSheet
import com.susobhandash.boringlauncher.ui.widgets.WidgetAppearanceConfig
import com.susobhandash.boringlauncher.ui.widgets.WidgetPickerSheet
import com.susobhandash.boringlauncher.ui.widgets.WidgetStackCard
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

private sealed interface QuickHoldTarget {
    val placement: HomePlacementEntity?
    val isFingerStillDown: Boolean
    fun withFingerDown(stillDown: Boolean): QuickHoldTarget

    data class AppTarget(
        val app: InstalledApp,
        override val placement: HomePlacementEntity,
        override val isFingerStillDown: Boolean
    ) : QuickHoldTarget {
        override fun withFingerDown(stillDown: Boolean) = copy(isFingerStillDown = stillDown)
    }

    data class DrawerAppTarget(
        val app: InstalledApp,
        val anchorBounds: Rect?,
        override val isFingerStillDown: Boolean
    ) : QuickHoldTarget {
        override val placement: HomePlacementEntity? = null
        override fun withFingerDown(stillDown: Boolean) = copy(isFingerStillDown = stillDown)
    }

    data class FolderTarget(
        val folder: FolderEntity,
        override val placement: HomePlacementEntity,
        override val isFingerStillDown: Boolean
    ) : QuickHoldTarget {
        override fun withFingerDown(stillDown: Boolean) = copy(isFingerStillDown = stillDown)
    }

    data class WidgetTarget(
        override val placement: HomePlacementEntity,
        override val isFingerStillDown: Boolean
    ) : QuickHoldTarget {
        override fun withFingerDown(stillDown: Boolean) = copy(isFingerStillDown = stillDown)
    }

    data class ShortcutTarget(
        override val placement: HomePlacementEntity,
        override val isFingerStillDown: Boolean
    ) : QuickHoldTarget {
        override fun withFingerDown(stillDown: Boolean) = copy(isFingerStillDown = stillDown)
    }
}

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
    val isShortcut: Boolean
        get() = source is DragSource.Placed && source.placement.itemType == PlacementItemType.SHORTCUT.name
    val isGroupableLeaf: Boolean
        get() = isApp || isShortcut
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
    usageStatsRepository: UsageStatsRepository,
    mediaPlaybackController: MediaPlaybackController,
    resumeTick: Int,
    isDefaultHome: Boolean,
    isDeviceAdminActive: Boolean,
    isAccessibilityEnabled: Boolean,
    hasWriteSecureSettings: Boolean = false,
    onSelectSurfaceStyle: (SurfaceStyle) -> Unit,
    onSetReducedEffects: (Boolean) -> Unit,
    onSetCompactDrawerLabels: (Boolean) -> Unit,
    onSelectNeonPrimary: (Long) -> Unit,
    onSelectIconPack: (String?) -> Unit,
    onSetUseSeparateDrawerIconPack: (Boolean) -> Unit,
    onSelectDrawerIconPack: (String?) -> Unit,
    onSetThemedIcons: (Boolean) -> Unit,
    onSetMatchIconsToTheme: (Boolean) -> Unit = {},
    onSelectIconShape: (IconShapePreset) -> Unit,
    onSetIconScale: (Float) -> Unit,
    onSetDrawerIconScale: (Float) -> Unit,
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
    onSelectDrawerFolderPreviewGrid: (DrawerFolderPreviewGrid) -> Unit,
    onSetFolderPreviewDirectLaunch: (Boolean) -> Unit,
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
    onSetAdaptiveSmokedFrost: (Boolean) -> Unit,
    onApplyWallpaperNow: () -> Unit,
    onSetShelfEnabled: (Boolean) -> Unit,
    onToggleShelfCardHidden: (String, Boolean) -> Unit,
    onUpdateShelfChecklist: (List<com.susobhandash.boringlauncher.core.model.DailyChecklistItem>) -> Unit = {},
    onUpdateGrid: (DeviceFormFactor, GridSpec) -> Unit,
    onSetDoubleTapToLock: (Boolean) -> Unit,
    onSetSwipeDownNotifications: (Boolean) -> Unit,
    onRequestAddAppWidget: (WidgetProviderEntry, DeviceFormFactor, GridSpec, Int, Boolean, Long?) -> Unit,
    onRequestDeviceAdmin: () -> Unit,
    onDeactivateDeviceAdmin: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onRequestDefaultHome: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onEnterMinimalMode: () -> Unit,
    onSetAutoMinimalEnabled: (Boolean) -> Unit,
    onUpdateAutoMinimalRules: (List<AutoMinimalRule>) -> Unit,
    onSetAccessibilityAutoPauseEnabled: (Boolean) -> Unit = {},
    onSetAccessibilityAutoPausePackages: (Set<String>) -> Unit = {},
    savedProfiles: List<com.susobhandash.boringlauncher.core.model.LayoutProfile> = emptyList(),
    onSaveLayoutProfile: (String, com.susobhandash.boringlauncher.core.model.LayoutProfileScope, DeviceFormFactor, GridSpec, String?) -> Unit = { _, _, _, _, _ -> },
    onApplyLayoutProfile: (com.susobhandash.boringlauncher.core.model.LayoutProfile, DeviceFormFactor) -> Unit = { _, _ -> },
    onRenameLayoutProfile: (String, String) -> Unit = { _, _ -> },
    onDeleteLayoutProfile: (String) -> Unit = {},
    onTabletLandscapeSeeded: () -> Unit = {},
    onLaunchApp: (InstalledApp) -> Unit,
    onLaunchPinnedShortcut: (String, String, Long) -> Unit,
    onLaunchAppShortcut: (AppShortcutItem) -> Unit,
    onVerifyAppLockPin: suspend (String) -> Boolean,
    onSetAppLockPin: suspend (String) -> Boolean,
    onClearAppLockPin: suspend () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onSetBoringLinkSyncEnabled: (Boolean) -> Unit = {},
    openSettingsFromEntry: Boolean = false,
    onSettingsEntryClosed: () -> Unit = {}
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val formFactor = remember(configuration.smallestScreenWidthDp, isLandscape) {
        DeviceProfileDefaults.resolveLayoutProfile(configuration.smallestScreenWidthDp, isLandscape)
    }
    val activeProfileScope = remember(formFactor, isLandscape) {
        com.susobhandash.boringlauncher.core.model.LayoutProfileScope.resolve(formFactor, isLandscape)
    }
    val storedGrid = preferences.gridFor(formFactor)
    val activeGrid = storedGrid
    LaunchedEffect(formFactor, preferences.tabletLandscapeSeeded) {
        if (formFactor == DeviceFormFactor.TABLET_LANDSCAPE && !preferences.tabletLandscapeSeeded) {
            workspaceRepository.seedTabletLandscapeFromPortraitIfNeeded(activeGrid)
            onTabletLandscapeSeeded()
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
    val linkNotesItems = remember(scribbleNotes[LinkNotesCodec.LINK_NOTES_PLACEMENT_ID]?.content) {
        LinkNotesCodec.parse(scribbleNotes[LinkNotesCodec.LINK_NOTES_PLACEMENT_ID]?.content)
    }
    var showLinkNotesManager by remember { mutableStateOf(false) }
    val widgetStackItemsMap by workspaceRepository.observeWidgetStackItemsMap()
        .collectAsStateWithLifecycle(initialValue = emptyMap())
    val isTorchOn by torchController.isTorchOn.collectAsStateWithLifecycle()
    val mediaSnapshot by mediaPlaybackController.state.collectAsStateWithLifecycle()

    var showSettings by remember { mutableStateOf(openSettingsFromEntry) }
    var openSettingsToBuddy by remember { mutableStateOf(false) }
    var entryWasOpen by remember { mutableStateOf(openSettingsFromEntry) }
    LaunchedEffect(openSettingsFromEntry) {
        if (openSettingsFromEntry) showSettings = true
        else if (entryWasOpen) showSettings = false
        entryWasOpen = openSettingsFromEntry
    }
    fun closeSettings() {
        showSettings = false
        openSettingsToBuddy = false
    }
    var showWidgetPicker by remember { mutableStateOf(false) }
    LaunchedEffect(openSettingsFromEntry, showSettings, showWidgetPicker) {
        if (openSettingsFromEntry && !showSettings && !showWidgetPicker) onSettingsEntryClosed()
    }
    var widgetPickerForShelf by remember { mutableStateOf(false) }
    var pendingWidgetStackTargetId by remember { mutableStateOf<Long?>(null) }
    var showDrawer by remember { mutableStateOf(false) }
    var drawerOpeningProgress by remember { mutableStateOf<Float?>(null) }
    var drawerOpeningJob by remember { mutableStateOf<Job?>(null) }
    var folderPresence by remember { mutableFloatStateOf(0f) }
    var pendingPhotoSliderPlacementId by remember { mutableStateOf<Long?>(null) }
    var pendingStackPhotoItemId by remember { mutableStateOf<Long?>(null) }
    var isWallpaperSwitchBusy by remember { mutableStateOf(false) }
    val nextWallpaperPreview by wallpaperEngine.nextWallpaperPreview.collectAsStateWithLifecycle()
    LaunchedEffect(
        preferences.wallpaperSourceMode,
        preferences.wallpaperFolderUri,
        preferences.wallpaperMuzeiAuthority,
        preferences.wallpaperScheduleMode,
        preferences.wallpaperLastIndex,
        preferences.wallpaperLastSlot,
        resumeTick
    ) {
        wallpaperEngine.refreshNextWallpaperPreview(preferences)
    }
    var homeUsageState by remember { mutableStateOf<UsageSummaryState>(UsageSummaryState.PermissionRequired) }
    var showAccessibilityPrompt by remember { mutableStateOf(false) }
    var showDeviceAdminPrompt by remember { mutableStateOf(false) }
    var selectedTarget by remember { mutableStateOf<SelectedAppTarget?>(null) }
    var openFolderState by remember { mutableStateOf<OpenFolderState?>(null) }
    var folderActionTarget by remember { mutableStateOf<FolderActionTarget?>(null) }
    var widgetActionTarget by remember { mutableStateOf<HomePlacementEntity?>(null) }
    var shortcutActionTarget by remember { mutableStateOf<HomePlacementEntity?>(null) }
    var quickHoldOverlay by remember { mutableStateOf<QuickHoldTarget?>(null) }
    var rootOverlayBounds by remember { mutableStateOf<Rect?>(null) }
    var activeSearchBounds by remember { mutableStateOf<Rect?>(null) }
    val placementBoundsMap = remember { mutableStateMapOf<Long, Rect>() }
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
    var showBottomPageControls by remember { mutableStateOf(true) }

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
    val homeCellMetrics = remember(homeGridBounds, activeGrid, density) {
        homeGridBounds?.let { bounds ->
            with(density) {
                GridCellMetrics.fromGridBoundsDp(
                    gridWidthDp = bounds.width.toDp().value,
                    gridHeightDp = bounds.height.toDp().value,
                    grid = activeGrid
                )
            }
        }
    }
    val motionReduced = BoringThemeTokens.reducedEffects
    val drawerTravelPx = with(density) { configuration.screenHeightDp.dp.toPx() }
    fun interruptDrawerOpening() {
        drawerOpeningJob?.cancel()
        drawerOpeningProgress = null
    }
    fun settleDrawerOpening(open: Boolean) {
        drawerOpeningJob?.cancel()
        drawerOpeningJob = scope.launch {
            val target = if (open) 1f else 0f
            if (motionReduced) drawerOpeningProgress = target
            else animate(drawerOpeningProgress ?: 1f, target,
                animationSpec = spring(dampingRatio = 1f, stiffness = Spring.StiffnessMedium)) { value, _ ->
                drawerOpeningProgress = value
            }
            if (!open) showDrawer = false
            drawerOpeningProgress = null
        }
    }
    fun openDrawer() {
        drawerOpeningJob?.cancel()
        drawerOpeningProgress = 0f
        showDrawer = true
        settleDrawerOpening(open = true)
    }


    LaunchedEffect(pagerState) {
        var lastSettledPage = pagerState.settledPage
        snapshotFlow { pagerState.settledPage }.collect { page ->
            if (page != lastSettledPage) {
                lastSettledPage = page
                if (dragSession == null) {
                    haptics.tick()
                }
            }
        }
    }

    LaunchedEffect(
        pagerState.currentPage,
        pagerState.isScrollInProgress,
        activeGrid.pageCount,
        showHomePageMenu,
        dragSession != null
    ) {
        showBottomPageControls = true
        if (!pagerState.isScrollInProgress && !showHomePageMenu && dragSession == null) {
            delay(2_000L)
            showBottomPageControls = false
        }
    }

    val photoSliderFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        val targetPlacementId = pendingPhotoSliderPlacementId
        val targetStackItemId = pendingStackPhotoItemId
        pendingPhotoSliderPlacementId = null
        pendingStackPhotoItemId = null
        if (treeUri != null && (targetPlacementId != null || targetStackItemId != null)) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            scope.launch {
                val folderName = wallpaperEngine.resolveFolderDisplayName(treeUri)
                if (targetPlacementId != null) {
                    val existingJson = placements.firstOrNull { it.id == targetPlacementId }?.widgetConfigJson
                    val updated = PhotoSliderConfig.parse(existingJson).copy(
                        folderUri = treeUri.toString(),
                        folderName = folderName,
                        lastIndex = 0,
                        lastUri = null
                    )
                    workspaceRepository.updateWidgetConfig(targetPlacementId, updated.toJson())
                } else if (targetStackItemId != null) {
                    val existingJson = widgetStackItemsMap.values.flatten()
                        .firstOrNull { it.id == targetStackItemId }
                        ?.widgetConfigJson
                    val updated = PhotoSliderConfig.parse(existingJson).copy(
                        folderUri = treeUri.toString(),
                        folderName = folderName,
                        lastIndex = 0,
                        lastUri = null
                    )
                    workspaceRepository.updateWidgetStackItemConfig(targetStackItemId, updated.toJson())
                }
            }
        }
    }

    val hasScreenTimeWidget = remember(placements, widgetStackItemsMap) {
        placements.any {
            it.itemType == PlacementItemType.BUILTIN_WIDGET.name &&
                it.builtinWidgetType == BuiltinWidgetType.SCREEN_TIME.name
        } || widgetStackItemsMap.values.flatten().any {
            it.itemType == PlacementItemType.BUILTIN_WIDGET.name &&
                it.builtinWidgetType == BuiltinWidgetType.SCREEN_TIME.name
        }
    }
    LaunchedEffect(hasScreenTimeWidget, apps.size, resumeTick) {
        if (hasScreenTimeWidget) {
            homeUsageState = usageStatsRepository.loadTodayUsage(apps.any { it.userSerial != 0L })
        }
    }

    SeedBuddyCoffeeTotalEffect(
        context = context,
        placements = placements,
        widgetStackItemsMap = widgetStackItemsMap
    )

    val triggerNextWallpaperAction: () -> Unit = {
        if (!isWallpaperSwitchBusy) {
            scope.launch {
                isWallpaperSwitchBusy = true
                val result = wallpaperEngine.performWidgetAction { wallpaperEngine.applyNextWallpaper(forceAdvance = true) }
                isWallpaperSwitchBusy = false
                result.onSuccess { message ->
                    if (message.contains("History unavailable:")) {
                        haptics.reject()
                        snackbarHostState.showSnackbar(message)
                    } else haptics.confirm()
                }.onFailure { err ->
                    haptics.reject()
                    snackbarHostState.showSnackbar(
                        err.message ?: "Configure a wallpaper folder or provider in Settings"
                    )
                }
            }
        }
    }
    val wallpaperSourceLabel = remember(
        preferences.wallpaperSourceMode,
        preferences.wallpaperFolderName,
        preferences.wallpaperMuzeiLabel
    ) {
        when (preferences.wallpaperSourceMode) {
            com.susobhandash.boringlauncher.core.model.WallpaperSourceMode.MANUAL ->
                "Manual (System)"
            com.susobhandash.boringlauncher.core.model.WallpaperSourceMode.LOCAL_FOLDER ->
                preferences.wallpaperFolderName
            com.susobhandash.boringlauncher.core.model.WallpaperSourceMode.MUZEI_PROVIDER ->
                preferences.wallpaperMuzeiLabel
        }
    }

    val homePlacements = remember(placements) {
        placements.filter { it.container == PlacementContainer.HOME.name }
    }
    val shelfPlacements = remember(placements) {
        placements.filter { it.container == PlacementContainer.SHELF.name }
            .sortedWith(compareBy<HomePlacementEntity> { it.row }.thenBy { it.id })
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
        val allowDock = preferences.dockEnabled && (active.isApp || active.isFolder || active.isShortcut) &&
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
    val dragPointerTarget = remember(
        dragSession,
        homeGridBounds,
        activeGrid,
        currentHomePage,
        isOnShelf,
        pagerState.isScrollInProgress,
        dragPagingTarget
    ) {
        val active = dragSession ?: return@remember null
        if (pagerState.isScrollInProgress || dragPagingTarget != null || isOnShelf) return@remember null
        DropTargetSolver.resolveTarget(
            windowPos = active.pointerWindowPos,
            homeGridBounds = homeGridBounds,
            dockBounds = null,
            grid = activeGrid,
            currentPage = currentHomePage,
            allowDock = false,
            spanCols = 1,
            spanRows = 1,
            grabColOffset = 0,
            grabRowOffset = 0
        ) as? DragDropTarget.HomeCell
    }
    val isDraggingWidget = (dragSession?.source as? DragSource.Placed)?.placement?.let {
        (it.itemType == PlacementItemType.BUILTIN_WIDGET.name && it.builtinWidgetType != BuiltinWidgetType.WIDGET_STACK.name) ||
            it.itemType == PlacementItemType.APP_WIDGET.name
    } == true
    val isDraggingShortcut = (dragSession?.source as? DragSource.Placed)?.placement?.itemType == PlacementItemType.SHORTCUT.name

    fun saveShortcutToLinkNotes(shortcutPlacement: HomePlacementEntity) {
        scope.launch {
            val title = shortcutPlacement.customLabel?.takeIf { it.isNotBlank() }
                ?: appsRepository.resolveAppLabel(shortcutPlacement.packageName)
            val sourceLabel = appsRepository.resolveAppLabel(shortcutPlacement.packageName)
            val url = appsRepository.lookupPinnedShortcutUrl(
                packageName = shortcutPlacement.packageName,
                shortcutId = shortcutPlacement.activityName,
                userSerial = shortcutPlacement.userSerial
            )
            workspaceRepository.saveLinkNote(
                title = title,
                url = url,
                packageName = shortcutPlacement.packageName,
                shortcutId = shortcutPlacement.activityName,
                userSerial = shortcutPlacement.userSerial,
                sourceLabel = sourceLabel
            )
            snackbarHostState.showSnackbar(
                if (url != null) "Saved \"$title\" ($url) to Link Notes"
                else "Saved \"$title\" to Link Notes (tap Edit or Share from browser to attach URL)"
            )
        }
    }

    fun openLinkNoteItem(item: LinkNoteItem) {
        when {
            !item.url.isNullOrBlank() -> {
                if (!appsRepository.openWebUrl(item.url)) {
                    scope.launch { snackbarHostState.showSnackbar("Could not open ${item.url}") }
                }
            }
            item.hasShortcutReference -> {
                onLaunchPinnedShortcut(item.packageName!!, item.shortcutId!!, item.userSerial)
            }
            else -> showLinkNotesManager = true
        }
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
        quickHoldOverlay = null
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
        val allowDock = preferences.dockEnabled && (session.isApp || session.isFolder || session.isShortcut) &&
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
                        } else if (occupant.itemType == PlacementItemType.APP.name ||
                            occupant.itemType == PlacementItemType.SHORTCUT.name
                        ) {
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
                        } else if (occupant.itemType == PlacementItemType.APP.name ||
                            occupant.itemType == PlacementItemType.SHORTCUT.name
                        ) {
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
                        val isMovingWidget = (moving.itemType == PlacementItemType.BUILTIN_WIDGET.name &&
                            moving.builtinWidgetType != BuiltinWidgetType.WIDGET_STACK.name) ||
                            moving.itemType == PlacementItemType.APP_WIDGET.name
                        if (isMovingWidget) {
                            val pointerCell = DropTargetSolver.resolveTarget(
                                windowPos = finalWindowPos,
                                homeGridBounds = if (isOnShelf) null else homeGridBounds,
                                dockBounds = null,
                                grid = activeGrid,
                                currentPage = target.pageIndex,
                                allowDock = false,
                                spanCols = 1,
                                spanRows = 1,
                                grabColOffset = 0,
                                grabRowOffset = 0
                            ) as? DragDropTarget.HomeCell
                            if (pointerCell != null) {
                                val pageItems = homePlacements.filter { it.pageIndex == target.pageIndex }
                                val stackOccupant = pageItems.firstOrNull { item ->
                                    item.id != moving.id &&
                                        item.itemType == PlacementItemType.BUILTIN_WIDGET.name &&
                                        item.builtinWidgetType == BuiltinWidgetType.WIDGET_STACK.name &&
                                        pointerCell.column in item.column until (item.column + item.spanCols) &&
                                        pointerCell.row in item.row until (item.row + item.spanRows)
                                }
                                if (stackOccupant != null) {
                                    scope.launch {
                                        val added = workspaceRepository.moveWidgetIntoStack(moving, stackOccupant.id)
                                        if (added) {
                                            snackbarHostState.showSnackbar("Added ${session.label} to Widget Stack")
                                        }
                                    }
                                    return
                                }
                            }
                        }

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

                        if (moving.itemType == PlacementItemType.SHORTCUT.name && occupant != null) {
                            val isDirectLinkNotes = occupant.itemType == PlacementItemType.BUILTIN_WIDGET.name &&
                                occupant.builtinWidgetType == BuiltinWidgetType.LINK_NOTES.name
                            val isStackWithLinkNotes = occupant.itemType == PlacementItemType.BUILTIN_WIDGET.name &&
                                occupant.builtinWidgetType == BuiltinWidgetType.WIDGET_STACK.name &&
                                widgetStackItemsMap[occupant.id].orEmpty().any {
                                    it.itemType == PlacementItemType.BUILTIN_WIDGET.name &&
                                        it.builtinWidgetType == BuiltinWidgetType.LINK_NOTES.name
                                }
                            if (isDirectLinkNotes || isStackWithLinkNotes) {
                                saveShortcutToLinkNotes(moving)
                                return
                            }
                        }

                        if (occupant != null &&
                            moving.isGroupableItem() &&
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
                            moving.isGroupableItem() &&
                            occupant.isGroupableItem()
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
                            moving.isGroupableItem() &&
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
                            moving.isGroupableItem() &&
                            occupant.isGroupableItem()
                        ) {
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
        if (!LauncherSystemActions.lockScreen(context)) {
            showDeviceAdminPrompt = true
        }
    }

    fun triggerLockFromWidget() {
        if (!LauncherSystemActions.lockScreen(context)) {
            showDeviceAdminPrompt = true
        }
    }

    fun triggerSwipeDownNotifications() {
        if (!preferences.swipeDownNotificationsEnabled) return
        if (!LauncherSystemActions.expandNotifications(context)) {
            showAccessibilityPrompt = true
        }
    }

    val activeHomeBlurDp = rememberActiveHomeBlurDp(
        surfaceStyle = preferences.surfaceStyle,
        reducedEffects = BoringThemeTokens.reducedEffects,
        showSettings = showSettings,
        showWidgetPicker = showWidgetPicker,
        isFolderOpen = openFolderState != null,
        folderPresence = folderPresence
    )
    HomeWindowBlurAndWallpaperEffects(
        context = context,
        wallpaperBlurDp = preferences.wallpaperBlurDp,
        reducedEffects = BoringThemeTokens.reducedEffects,
        currentPage = pagerState.currentPage,
        currentPageOffsetFraction = pagerState.currentPageOffsetFraction,
        totalPagerPages = totalPagerPages
    )
    val buddyThemeSpec = rememberBuddyThemeSpec()
    BuddyRuntime.ensureLoaded(context)
    val buddyPreferences by BuddyRuntime.preferences.collectAsStateWithLifecycle()
    val buddyRoamState = rememberBuddyHomeRoamState(
        overlayAllowed = !isOnShelf &&
            !showDrawer &&
            !showSettings &&
            movingPlacement == null &&
            resizingPlacementId == null &&
            dragSession == null &&
            openFolderState == null,
        reducedEffects = quietEffects,
        onFeedbackHaptic = { strong -> if (strong) haptics.confirm() else haptics.tap() }
    )

    BackHandler(enabled = true) {
        when {
            quickHoldOverlay != null -> quickHoldOverlay = null
            dragSession != null -> dragSession = null
            pendingCollision != null -> pendingCollision = null
            resizingPlacementId != null -> resizingPlacementId = null
            editingScribblePlacementId != null -> editingScribblePlacementId = null
            shortcutActionTarget != null -> shortcutActionTarget = null
            widgetActionTarget != null -> widgetActionTarget = null
            openFolderState != null -> openFolderState = null
            folderActionTarget != null -> folderActionTarget = null
            selectedTarget != null -> selectedTarget = null
            movingPlacement != null -> movingPlacement = null
            showAccessibilityPrompt -> showAccessibilityPrompt = false
            showWidgetPicker -> showWidgetPicker = false
            showSettings -> closeSettings()
            showDrawer -> showDrawer = false
            isOnShelf || currentHomePage != 0 -> scope.launch { pagerState.animateScrollToPage(shelfOffset) }
        }
    }

    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val searchImeShiftPx = remember(activeSearchBounds, rootOverlayBounds, imeBottomPx) {
        val sb = activeSearchBounds
        val rb = rootOverlayBounds
        if (sb == null || rb == null || imeBottomPx <= 0) {
            0f
        } else {
            val safeMarginPx = with(density) { 12.dp.toPx() }
            val keyboardTopY = rb.bottom - imeBottomPx - safeMarginPx
            (sb.bottom - keyboardTopY).coerceAtLeast(0f)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { rootOverlayBounds = it.boundsInWindow() }
            .then(
                if (preferences.wallpaperScrimAlpha > 0f) {
                    Modifier.background(Color.Black.copy(alpha = preferences.wallpaperScrimAlpha))
                } else {
                    Modifier
                }
            )
            .pointerInput(
                showSettings,
                openFolderState,
                showWidgetPicker,
                dragSession != null,
                resizingPlacementId,
                preferences.swipeDownNotificationsEnabled,
                motionReduced,
                drawerTravelPx
            ) {
                var verticalDrag = 0f
                var handled = false
                var openingDrawer = false
                detectVerticalDragGestures(
                    onDragStart = {
                        verticalDrag = 0f
                        handled = false
                        openingDrawer = false
                    },
                    onDragEnd = {
                        if (openingDrawer) settleDrawerOpening(open = verticalDrag < -90f)
                    },
                    onDragCancel = {
                        if (openingDrawer) settleDrawerOpening(open = false)
                    },
                    onVerticalDrag = { change, dragAmount ->
                        if (openingDrawer) {
                            change.consume()
                            verticalDrag += dragAmount
                            drawerOpeningProgress = (-verticalDrag / (drawerTravelPx * 0.65f)).coerceIn(0f, 1f)
                            return@detectVerticalDragGestures
                        }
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
                        if (verticalDrag < -12f) {
                            change.consume()
                            drawerOpeningJob?.cancel()
                            openingDrawer = true
                            drawerOpeningProgress = (-verticalDrag / (drawerTravelPx * 0.65f)).coerceIn(0f, 1f)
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
                .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
                .widthIn(max = if (formFactor.isTablet) 1080.dp else 560.dp)
                .align(Alignment.Center)
                .graphicsLayer { translationY = -searchImeShiftPx }
                .then(
                    if (activeHomeBlurDp > 0.5.dp) Modifier.blur(activeHomeBlurDp) else Modifier
                )
                .padding(
                    horizontal = if (formFactor.isTablet) 28.dp else 16.dp,
                    vertical = 6.dp
                ),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 2.dp)
                    .onGloballyPositioned { homeGridBounds = it.boundsInWindow() }
            ) {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = if (dragSession != null || holdArmedForDrag) totalPagerPages - 1 else 1,
                    pageSpacing = 16.dp,
                    userScrollEnabled = dragSession == null &&
                        resizingPlacementId == null &&
                        !holdArmedForDrag &&
                        quickHoldOverlay == null,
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
                            shelfChecklist = preferences.shelfChecklist,
                            onUpdateShelfChecklist = onUpdateShelfChecklist,
                            onUpdateShelfWidgetConfig = { placement, json ->
                                scope.launch { workspaceRepository.updateWidgetConfig(placement.id, json) }
                            },
                            onConfigureShelfWidget = { placement -> widgetActionTarget = placement },
                            onNextWallpaper = triggerNextWallpaperAction,
                            onLockFromWidget = { triggerLockFromWidget() },
                            onEnterMinimalMode = onEnterMinimalMode,
                            isTorchOn = isTorchOn,
                            torchAvailable = torchController.isAvailable,
                            onToggleCardHidden = onToggleShelfCardHidden,
                            onToggleTorch = { torchController.toggle() },
                            onOpenSystemSettings = { openAndroidSettings(context) },
                            onExpandNotifications = { LauncherSystemActions.expandNotifications(context) },
                            onOpenSystemClock = { openSystemClock(context) },
                            onEditShelfScribble = { editingScribblePlacementId = SHELF_NOTE_PLACEMENT_ID },
                            onLaunchApp = onLaunchApp,
                            onAddShelfWidget = {
                                widgetPickerForShelf = true
                                showWidgetPicker = true
                            },
                            onResizeShelfWidgetRows = { placement, newRows ->
                                scope.launch {
                                    workspaceRepository.resizeShelfWidgetRows(placement.id, newRows)
                                }
                            },
                            onMoveShelfWidget = { placement, direction ->
                                scope.launch {
                                    workspaceRepository.moveShelfWidget(
                                        formFactor = formFactor,
                                        placementId = placement.id,
                                        direction = direction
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
                        widgetStackItemsMap = widgetStackItemsMap,
                        showHomeLabels = preferences.showHomeLabels,
                        folderPreviewDirectLaunch = preferences.folderPreviewDirectLaunch,
                        appsByKey = appsByKey,
                        appsRepository = appsRepository,
                        widgetHost = widgetHost,
                        isTorchOn = isTorchOn,
                        torchAvailable = torchController.isAvailable,
                        wallpaperSourceLabel = wallpaperSourceLabel,
                        nextWallpaperPreview = nextWallpaperPreview,
                        isWallpaperBusy = isWallpaperSwitchBusy,
                        mediaSnapshot = mediaSnapshot,
                        usageState = homeUsageState,
                        buddyRoamState = if (pageIndex == currentHomePage) buddyRoamState else null,
                        buddyThemeSpec = buddyThemeSpec,
                        buddySizeScale = buddyPreferences.sizeScale,
                        movingPlacement = movingPlacement,
                        resizingPlacementId = resizingPlacementId,
                        activeDragPlacementId = dragSession?.placementIdOrNull,
                        openFolderPlacementId = openFolderState?.placement?.id,
                        isDraggingApp = dragSession?.isGroupableLeaf == true,
                        isDraggingWidget = isDraggingWidget,
                        isDraggingShortcut = isDraggingShortcut,
                        pointerCell = dragPointerTarget
                            ?.takeIf { it.pageIndex == pageIndex }
                            ?.let { it.column to it.row },
                        holdArmed = holdArmedForDrag,
                        appliedSearchImeShiftPx = searchImeShiftPx,
                        highlightedTarget = (dragTarget as? DragDropTarget.HomeCell)
                            ?.takeIf { it.pageIndex == pageIndex },
                        onFolderBoundsChanged = { placementId, bounds ->
                            folderBoundsMap[placementId] = bounds
                            placementBoundsMap[placementId] = bounds
                        },
                        onPlacementBoundsChanged = { placementId, bounds ->
                            placementBoundsMap[placementId] = bounds
                        },
                        onTapApp = { app -> onLaunchApp(app) },
                        onLongPressApp = { app, placement ->
                            selectedTarget = SelectedAppTarget(app, placement)
                        },
                        onTapFolder = { folder, placement ->
                            openFolderState = OpenFolderState(folder.id, placement)
                        },
                        onLaunchFolderShortcut = { item ->
                            onLaunchPinnedShortcut(item.packageName, item.activityName, item.userSerial)
                        },
                        onLongPressFolder = { folder, placement ->
                            folderActionTarget = FolderActionTarget(folder, placement)
                        },
                        onTapShortcut = { placement ->
                            onLaunchPinnedShortcut(
                                placement.packageName,
                                placement.activityName,
                                placement.userSerial
                            )
                        },
                        onHoldStartApp = { app, placement ->
                            quickHoldOverlay = QuickHoldTarget.AppTarget(app, placement, isFingerStillDown = true)
                        },
                        onHoldStartFolder = { folder, placement ->
                            quickHoldOverlay = QuickHoldTarget.FolderTarget(folder, placement, isFingerStillDown = true)
                        },
                        onHoldStartWidget = { placement ->
                            quickHoldOverlay = QuickHoldTarget.WidgetTarget(placement, isFingerStillDown = true)
                        },
                        onHoldStartShortcut = { placement ->
                            quickHoldOverlay = QuickHoldTarget.ShortcutTarget(placement, isFingerStillDown = true)
                        },
                        onHoldEndWithoutDrag = {
                            quickHoldOverlay = quickHoldOverlay?.withFingerDown(false)
                        },
                        onOpenSystemClock = { openSystemClock(context) },
                        onOpenLinkNoteItem = ::openLinkNoteItem,
                        onOpenLinkNotesManager = { showLinkNotesManager = true },
                        onToggleTorch = { torchController.toggle() },
                        onOpenSystemSettings = { openAndroidSettings(context) },
                        onLockFromWidget = { triggerLockFromWidget() },
                        onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                        onEnterMinimalMode = onEnterMinimalMode,
                        isAccessibilityEnabled = isAccessibilityEnabled,
                        onEditScribble = { placementId -> editingScribblePlacementId = placementId },
                        onPickPhotoSliderFolder = { placementId ->
                            pendingPhotoSliderPlacementId = placementId
                            photoSliderFolderLauncher.launch(null)
                        },
                        onPickStackPhotoFolder = { stackItemId ->
                            pendingStackPhotoItemId = stackItemId
                            photoSliderFolderLauncher.launch(null)
                        },
                        onPersistPhotoSliderPosition = { placement, idx, uri ->
                            scope.launch {
                                val latestPlacement = placements.firstOrNull { it.id == placement.id } ?: placement
                                val current = PhotoSliderConfig.parse(latestPlacement.widgetConfigJson)
                                if (current.lastIndex != idx || current.lastUri != uri) {
                                    workspaceRepository.updateWidgetConfig(
                                        latestPlacement.id,
                                        current.copy(lastIndex = idx, lastUri = uri).toJson()
                                    )
                                }
                            }
                        },
                        onPersistStackPhotoPosition = { stackItemId, idx, uri ->
                            scope.launch {
                                val latestItem = widgetStackItemsMap.values.flatten()
                                    .firstOrNull { it.id == stackItemId }
                                val current = PhotoSliderConfig.parse(latestItem?.widgetConfigJson)
                                if (current.lastIndex != idx || current.lastUri != uri) {
                                    workspaceRepository.updateWidgetStackItemConfig(
                                        stackItemId,
                                        current.copy(lastIndex = idx, lastUri = uri).toJson()
                                    )
                                }
                            }
                        },
                        onOpenAddWidgetToStack = { stackPlacementId ->
                            pendingWidgetStackTargetId = stackPlacementId
                            widgetPickerForShelf = false
                            showWidgetPicker = true
                        },
                        onUpdateBuiltinWidgetConfig = { placementId, json ->
                            scope.launch { workspaceRepository.updateWidgetConfig(placementId, json) }
                        },
                        onUpdateStackItemConfig = { stackItemId, json ->
                            scope.launch { workspaceRepository.updateWidgetStackItemConfig(stackItemId, json) }
                        },
                        onNextWallpaper = triggerNextWallpaperAction,
                        onRequestNotificationAccess = {
                            MinimalSystemActions.openNotificationAccessSettings(context)
                        },
                        onOpenMediaSessionApp = { preferredPkg ->
                            if (!mediaPlaybackController.openSessionApp(preferredPkg)) {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Hold widget to select a music player")
                                }
                            }
                        },
                        onTogglePlayPause = { preferredPkg ->
                            mediaPlaybackController.togglePlayPause(preferredPkg)
                        },
                        onSkipPrevious = { preferredPkg ->
                            mediaPlaybackController.skipPrevious(preferredPkg)
                        },
                        onSkipNext = { preferredPkg ->
                            mediaPlaybackController.skipNext(preferredPkg)
                        },
                        onRequestUsageAccess = { usageStatsRepository.openUsageAccessSettings() },
                        onRefreshUsage = {
                            scope.launch {
                                homeUsageState = usageStatsRepository.loadTodayUsage(
                                    apps.any { it.userSerial != 0L }
                                )
                            }
                        },
                        onSearchSubmit = { query, engine ->
                            if (!MinimalSystemActions.openDefaultBrowserSearch(
                                    context = context,
                                    query = query,
                                    searchUrlPrefix = engine.searchUrlPrefix
                                )
                            ) {
                                scope.launch { snackbarHostState.showSnackbar("No browser app available") }
                            }
                        },
                        onSearchEditingChanged = { editing, bounds ->
                            activeSearchBounds = if (editing) bounds else null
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
                                moving.isGroupableItem() &&
                                (occupant.isGroupableItem() ||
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

                val pageControlsAlpha by animateFloatAsState(
                    targetValue = if (showBottomPageControls) 1f else 0f,
                    animationSpec = if (quietEffects) {
                        tween(durationMillis = 0)
                    } else {
                        tween(durationMillis = if (showBottomPageControls) 160 else 280)
                    },
                    label = "bottomPageControlsAlpha"
                )
                val controlsInteractive = showBottomPageControls || pageControlsAlpha > 0.05f

                // Float page indicators & drawer trigger compactly above the dock without reserving grid height
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 2.dp)
                        .height(34.dp)
                        .graphicsLayer { alpha = pageControlsAlpha },
                    contentAlignment = Alignment.Center
                ) {
                    if (controlsInteractive) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier.height(34.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .height(34.dp)
                                        .combinedClickable(
                                            enabled = showBottomPageControls,
                                            onClick = { showHomePageMenu = true },
                                            onLongClick = { showHomePageMenu = true }
                                        )
                                        .semantics { contentDescription = "Home pages and page options" },
                                    contentAlignment = Alignment.Center
                                ) {
                                    PageIndicatorRow(
                                        pageCount = activeGrid.pageCount,
                                        currentPage = if (isOnShelf) -1 else currentHomePage,
                                        showShelfIndicator = hasShelf,
                                        shelfActive = isOnShelf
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
                                    val matchingQuickProfiles = savedProfiles.filter { it.scope.matchesFormFactor(formFactor) }
                                    if (matchingQuickProfiles.isNotEmpty()) {
                                        androidx.compose.material3.HorizontalDivider()
                                        matchingQuickProfiles.take(6).forEach { profile ->
                                            DropdownMenuItem(
                                                text = { Text("Profile: ${profile.name}") },
                                                onClick = {
                                                    showHomePageMenu = false
                                                    onApplyLayoutProfile(profile, formFactor)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            val drawerPillInteraction = remember { MutableInteractionSource() }
                            val drawerPillShape = rememberExpressivePressShape(
                                interactionSource = drawerPillInteraction,
                                restingCorner = 14.dp,
                                pressedCorner = 9.dp,
                                flatCorner = 10.dp
                            )
                            Box(
                                Modifier
                                    .widthIn(min = 44.dp)
                                    .height(34.dp)
                                    .clickable(
                                        enabled = showBottomPageControls,
                                        interactionSource = drawerPillInteraction,
                                        indication = null,
                                        onClick = { haptics.tap(); openDrawer() }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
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
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                            .size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (preferences.dockEnabled) 6.dp else 2.dp))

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
                isDraggingApp = dragSession?.isGroupableLeaf == true,
                highlightedSlot = (dragTarget as? DragDropTarget.DockSlot)?.slot,
                onFolderBoundsChanged = { placementId, bounds ->
                    folderBoundsMap[placementId] = bounds
                    placementBoundsMap[placementId] = bounds
                },
                onPlacementBoundsChanged = { placementId, bounds ->
                    placementBoundsMap[placementId] = bounds
                },
                onTapApp = { app -> onLaunchApp(app) },
                onLongPressApp = { app, placement ->
                    selectedTarget = SelectedAppTarget(app, placement)
                },
                onTapFolder = { folder, placement ->
                    openFolderState = OpenFolderState(folder.id, placement)
                },
                onLongPressFolder = { folder, placement ->
                    folderActionTarget = FolderActionTarget(folder, placement)
                },
                onTapShortcut = { placement ->
                    onLaunchPinnedShortcut(
                        placement.packageName,
                        placement.activityName,
                        placement.userSerial
                    )
                },
                onHoldArmed = { armed -> holdArmedForDrag = armed },
                onHoldStartApp = { app, placement ->
                    quickHoldOverlay = QuickHoldTarget.AppTarget(app, placement, isFingerStillDown = true)
                },
                onHoldStartFolder = { folder, placement ->
                    quickHoldOverlay = QuickHoldTarget.FolderTarget(folder, placement, isFingerStillDown = true)
                },
                onHoldStartShortcut = { placement ->
                    quickHoldOverlay = QuickHoldTarget.ShortcutTarget(placement, isFingerStillDown = true)
                },
                onHoldEndWithoutDrag = {
                    quickHoldOverlay = quickHoldOverlay?.withFingerDown(false)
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
                        moving.isGroupableItem() &&
                        (occupant.isGroupableItem() ||
                            occupant.itemType == PlacementItemType.FOLDER.name)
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

        AnimatedVisibility(
            visible = showDrawer,
            enter = androidx.compose.animation.EnterTransition.None,
            exit = androidx.compose.animation.ExitTransition.None
        ) {
            AppDrawerOverlay(
                openingProgress = drawerOpeningProgress,
                onOpeningInterrupted = { interruptDrawerOpening() },
                formFactor = formFactor,
                apps = apps,
                categories = categories,
                overrides = overrides,
                appsRepository = appsRepository,
                preferredViewMode = preferences.drawerViewMode,
                folderPreviewGrid = preferences.drawerFolderPreviewGrid,
                folderPreviewDirectLaunch = preferences.folderPreviewDirectLaunch,
                lastSelectedCategoryId = preferences.lastDrawerCategoryId,
                showCategoryLabels = preferences.showDrawerCategoryLabels,
                isDraggingOut = dragSession?.source is DragSource.DrawerApp,
                onSelectViewMode = onSelectDrawerViewMode,
                onSelectFolderPreviewGrid = onSelectDrawerFolderPreviewGrid,
                onSetFolderPreviewDirectLaunch = onSetFolderPreviewDirectLaunch,
                onSelectCategory = onSelectLastDrawerCategory,
                onToggleCategoryLabels = onSetShowDrawerCategoryLabels,
                onRequestDefaultHome = onRequestDefaultHome,
                onLaunchApp = { app ->
                    haptics.tap()
                    onLaunchApp(app)
                    showDrawer = false
                },
                onLongPressApp = { app ->
                    haptics.longPress()
                    selectedTarget = SelectedAppTarget(app, placement = null)
                },
                onHoldStartApp = { app, bounds ->
                    quickHoldOverlay = QuickHoldTarget.DrawerAppTarget(app, bounds, isFingerStillDown = true)
                },
                onHoldEndWithoutDrag = {
                    quickHoldOverlay = quickHoldOverlay?.withFingerDown(false)
                },
                onStartDragApp = { app, winPos ->
                    haptics.dragStart()
                    quickHoldOverlay = null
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
        HomeModeStatusBanners(
            movingPlacement = movingPlacement,
            resizingPlacementId = resizingPlacementId,
            foldersMap = foldersMap,
            appsByKey = appsByKey,
            widgetHost = widgetHost,
            cardContainer = tokens.cardContainer,
            contentOnOverlay = tokens.contentOnOverlay,
            onCancelMove = { movingPlacement = null },
            onDoneResize = { resizingPlacementId = null },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(top = 12.dp, start = 16.dp, end = 16.dp)
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime).only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                .padding(bottom = 96.dp)
        )

        if (showSettings) {
            LauncherSettingsSheet(
                formFactor = formFactor,
                storedGrid = storedGrid,
                preferences = preferences,
                installedApps = apps,
                iconPackManager = appsRepository.iconPackManager,
                wallpaperEngine = wallpaperEngine,
                isDefaultHome = isDefaultHome,
                isDeviceAdminActive = isDeviceAdminActive,
                isAccessibilityEnabled = isAccessibilityEnabled,
                hasWriteSecureSettings = hasWriteSecureSettings,
                onSelectSurfaceStyle = onSelectSurfaceStyle,
                onSetReducedEffects = onSetReducedEffects,
                onSetCompactDrawerLabels = onSetCompactDrawerLabels,
                onSelectNeonPrimary = onSelectNeonPrimary,
                onSelectIconPack = onSelectIconPack,
                onSetUseSeparateDrawerIconPack = onSetUseSeparateDrawerIconPack,
                onSelectDrawerIconPack = onSelectDrawerIconPack,
                onSetThemedIcons = onSetThemedIcons,
                onSetMatchIconsToTheme = onSetMatchIconsToTheme,
                onSelectIconShape = onSelectIconShape,
                onSetIconScale = onSetIconScale,
                onSetDrawerIconScale = onSetDrawerIconScale,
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
                onSetAdaptiveSmokedFrost = onSetAdaptiveSmokedFrost,
                onApplyWallpaperNow = onApplyWallpaperNow,
                onSetShelfEnabled = onSetShelfEnabled,
                onSetFolderPreviewDirectLaunch = onSetFolderPreviewDirectLaunch,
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
                    pendingWidgetStackTargetId = null
                    widgetPickerForShelf = false
                    showWidgetPicker = true
                },
                onRequestDeviceAdmin = onRequestDeviceAdmin,
                onDeactivateDeviceAdmin = onDeactivateDeviceAdmin,
                onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                onRequestDefaultHome = onRequestDefaultHome,
                onOpenHomeSettings = onOpenHomeSettings,
                onEnterMinimalMode = onEnterMinimalMode,
                onSetAutoMinimalEnabled = onSetAutoMinimalEnabled,
                onUpdateAutoMinimalRules = onUpdateAutoMinimalRules,
                onSetAccessibilityAutoPauseEnabled = onSetAccessibilityAutoPauseEnabled,
                onSetAccessibilityAutoPausePackages = onSetAccessibilityAutoPausePackages,
                activeProfileScope = activeProfileScope,
                savedProfiles = savedProfiles,
                onSaveLayoutProfile = { name, scopeKey, overwriteId ->
                    onSaveLayoutProfile(name, scopeKey, formFactor, activeGrid, overwriteId)
                },
                onApplyLayoutProfile = { profile ->
                    onApplyLayoutProfile(profile, formFactor)
                },
                onRenameLayoutProfile = onRenameLayoutProfile,
                onDeleteLayoutProfile = onDeleteLayoutProfile,
                onVerifyAppLockPin = onVerifyAppLockPin,
                onSetAppLockPin = onSetAppLockPin,
                onClearAppLockPin = onClearAppLockPin,
                onExportBackup = onExportBackup,
                onImportBackup = onImportBackup,
                onSetBoringLinkSyncEnabled = onSetBoringLinkSyncEnabled,
                openToBuddy = openSettingsToBuddy,
                onDismiss = { closeSettings() }
            )
        }

        if (showWidgetPicker) {
            val targetStackId = pendingWidgetStackTargetId
            WidgetPickerSheet(
                activeGrid = activeGrid,
                widgetHost = widgetHost,
                cellMetrics = homeCellMetrics,
                includeBuiltins = true,
                excludeStackContainer = targetStackId != null || widgetPickerForShelf,
                excludedBuiltinTypes = if (widgetPickerForShelf) {
                    setOf(
                        BuiltinWidgetType.SEARCH,
                        BuiltinWidgetType.SCRIBBLE_PAD,
                        BuiltinWidgetType.LINK_NOTES,
                        BuiltinWidgetType.PHOTO_SLIDER,
                        BuiltinWidgetType.NEXT_WALLPAPER,
                        BuiltinWidgetType.MEDIA_PLAYER,
                        BuiltinWidgetType.SCREEN_TIME
                    )
                } else emptySet(),
                onSelectBuiltinWidget = { type ->
                    val forShelf = widgetPickerForShelf
                    scope.launch {
                        when {
                            targetStackId != null -> {
                                workspaceRepository.addBuiltinToWidgetStack(targetStackId, type)
                            }
                            forShelf -> {
                                workspaceRepository.addShelfBuiltinWidget(type, formFactor)
                            }
                            else -> {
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
                        }
                    }
                },
                onSelectAppWidget = { entry ->
                    onRequestAddAppWidget(
                        entry,
                        formFactor,
                        activeGrid,
                        currentHomePage,
                        widgetPickerForShelf,
                        targetStackId
                    )
                },
                onDismiss = {
                    widgetPickerForShelf = false
                    pendingWidgetStackTargetId = null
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
                    onLaunchAppShortcut(shortcut)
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
                    onVisibilityProgress = { folderPresence = it },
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
                    onLaunchApp = { app -> onLaunchApp(app) },
                    onLaunchShortcut = { item ->
                        onLaunchPinnedShortcut(item.packageName, item.activityName, item.userSerial)
                    },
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
            val stackChildren = widgetStackItemsMap[livePlacement.id].orEmpty()
            val title = resolvePlacementTitle(livePlacement, foldersMap, appsByKey, widgetHost)
            WidgetActionSheet(
                placement = livePlacement,
                activeGrid = activeGrid,
                title = title,
                stackItems = stackChildren,
                widgetHost = widgetHost,
                cellMetrics = homeCellMetrics,
                installedApps = apps,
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
                onToggleThemedBackground = { themed ->
                    scope.launch {
                        val updatedJson = WidgetAppearanceConfig.withThemedBackground(
                            raw = livePlacement.widgetConfigJson,
                            themed = themed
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
                onUpdateScreenTimeConfig = { newConfig ->
                    scope.launch {
                        workspaceRepository.updateWidgetConfig(livePlacement.id, newConfig.toJson())
                    }
                },
                onUpdateSearchConfig = { newConfig ->
                    scope.launch {
                        workspaceRepository.updateWidgetConfig(livePlacement.id, newConfig.toJson())
                    }
                },
                onUpdateCalendarConfig = { newConfig ->
                    scope.launch {
                        workspaceRepository.updateWidgetConfig(livePlacement.id, newConfig.toJson())
                    }
                },
                onSaveGrid = { child, json ->
                    scope.launch {
                        if (child == null) workspaceRepository.updateWidgetConfig(livePlacement.id, json)
                        else workspaceRepository.updateWidgetStackItemConfig(child.id, json)
                    }
                },
                onUpdateQuickActionsConfig = { newConfig ->
                    scope.launch {
                        workspaceRepository.updateWidgetConfig(livePlacement.id, newConfig.toJson())
                        val count = newConfig.actions.size.coerceIn(1, 4)
                        val isVertical = livePlacement.spanRows > livePlacement.spanCols
                        val targetCols = if (isVertical) livePlacement.spanCols else count.coerceAtMost(activeGrid.columns)
                        val targetRows = if (isVertical) count.coerceAtMost(activeGrid.rows) else livePlacement.spanRows
                        if (targetCols != livePlacement.spanCols || targetRows != livePlacement.spanRows) {
                            var resized = workspaceRepository.resizeHomePlacement(
                                placement = livePlacement,
                                formFactor = formFactor,
                                grid = activeGrid,
                                newSpanCols = targetCols,
                                newSpanRows = targetRows
                            )
                            if (!resized && !isVertical) {
                                val maxCol = (activeGrid.columns - targetCols).coerceAtLeast(0)
                                for (candidateCol in maxCol downTo 0) {
                                    if (candidateCol == livePlacement.column) continue
                                    if (workspaceRepository.resizeHomePlacementBounds(
                                            placement = livePlacement,
                                            formFactor = formFactor,
                                            grid = activeGrid,
                                            newColumn = candidateCol,
                                            newRow = livePlacement.row,
                                            newSpanCols = targetCols,
                                            newSpanRows = targetRows
                                        )
                                    ) {
                                        resized = true
                                        break
                                    }
                                }
                            }
                        }
                    }
                },
                onUpdateMediaPlayerConfig = { newConfig ->
                    scope.launch {
                        workspaceRepository.updateWidgetConfig(livePlacement.id, newConfig.toJson())
                    }
                },
                onUpdateStackMediaPlayerConfig = { child, newConfig ->
                    scope.launch {
                        workspaceRepository.updateWidgetStackItemConfig(child.id, newConfig.toJson())
                    }
                },
                onPickPhotoSliderFolder = {
                    pendingPhotoSliderPlacementId = livePlacement.id
                    photoSliderFolderLauncher.launch(null)
                },
                onEditScribble = { editingScribblePlacementId = livePlacement.id },
                onManageLinkNotes = { showLinkNotesManager = true },
                onAddWidgetToStack = {
                    pendingWidgetStackTargetId = livePlacement.id
                    widgetPickerForShelf = false
                    showWidgetPicker = true
                },
                onMoveStackItem = { child, dir ->
                    scope.launch {
                        workspaceRepository.moveWidgetStackItem(livePlacement.id, child.id, dir)
                    }
                },
                onRemoveStackItem = { child ->
                    scope.launch {
                        val widgetIdToDelete = workspaceRepository.removeWidgetStackItem(child)
                        if (widgetIdToDelete != null && widgetIdToDelete > 0) {
                            widgetHost.deleteAppWidgetId(widgetIdToDelete)
                        }
                    }
                },
                onPickStackPhotoFolder = { child ->
                    pendingStackPhotoItemId = child.id
                    photoSliderFolderLauncher.launch(null)
                },
                onEditStackScribble = { scribbleId ->
                    editingScribblePlacementId = scribbleId
                },
                onOpenBuddySettings = {
                    openSettingsToBuddy = true
                    showSettings = true
                },
                onStartMove = { movingPlacement = livePlacement },
                onRemove = {
                    scope.launch {
                        if (livePlacement.itemType == PlacementItemType.APP_WIDGET.name &&
                            livePlacement.appWidgetId > 0
                        ) {
                            widgetHost.deleteAppWidgetId(livePlacement.appWidgetId)
                        }
                        stackChildren.forEach { child ->
                            if (child.itemType == PlacementItemType.APP_WIDGET.name && child.appWidgetId > 0) {
                                widgetHost.deleteAppWidgetId(child.appWidgetId)
                            }
                        }
                        workspaceRepository.removePlacement(livePlacement.id)
                    }
                },
                onDismiss = { widgetActionTarget = null }
            )
        }

        shortcutActionTarget?.let { target ->
            val livePlacement = placements.firstOrNull { it.id == target.id } ?: target
            val shortcutTitle = resolvePlacementTitle(livePlacement, foldersMap, appsByKey, widgetHost)
            ShortcutActionSheet(
                placement = livePlacement,
                folders = foldersMap.values.sortedBy { it.title.lowercase() },
                appsRepository = appsRepository,
                onStartMove = { movingPlacement = livePlacement },
                onAddToFolder = { folder ->
                    scope.launch {
                        workspaceRepository.moveHomeAppIntoFolder(livePlacement, folder.id)
                        snackbarHostState.showSnackbar("Added $shortcutTitle to ${folder.title}")
                    }
                },
                onCreateFolderFromShortcut = {
                    scope.launch {
                        workspaceRepository.createFolderFromApp(
                            title = "Folder",
                            sourcePlacement = livePlacement
                        )
                    }
                },
                onRename = { newLabel ->
                    scope.launch {
                        workspaceRepository.updatePlacementLabel(livePlacement.id, newLabel)
                    }
                },
                onSaveToLinkNotes = { saveShortcutToLinkNotes(livePlacement) },
                onOpenHostAppInfo = {
                    appsRepository.openPackageAppInfo(livePlacement.packageName)
                },
                onRemove = {
                    scope.launch { workspaceRepository.removePlacement(livePlacement.id) }
                },
                onDismiss = { shortcutActionTarget = null }
            )
        }

        quickHoldOverlay?.let { hold ->
            if (hold is QuickHoldTarget.DrawerAppTarget) {
                val app = hold.app
                val title = overrides[app.appKey]?.customLabel ?: app.label
                PlacementQuickActionOverlay(
                    title = title,
                    subtitle = if (hold.isFingerStillDown) null else "App options",
                    anchorBoundsInWindow = hold.anchorBounds,
                    rootBoundsInWindow = rootOverlayBounds,
                    isFingerStillDown = hold.isFingerStillDown,
                    actions = buildList {
                        add(
                            QuickOverlayAction(
                                icon = Icons.Outlined.Add,
                                label = "Home",
                                onClick = {
                                    quickHoldOverlay = null
                                    scope.launch {
                                        val added = workspaceRepository.addAppToHome(
                                            app = app,
                                            formFactor = formFactor,
                                            grid = activeGrid,
                                            preferredPage = currentHomePage
                                        )
                                        snackbarHostState.showSnackbar(
                                            if (added) "Added $title to Home"
                                            else "No free home slot available"
                                        )
                                    }
                                }
                            )
                        )
                        add(
                            QuickOverlayAction(
                                icon = Icons.Outlined.Tune,
                                label = "Options",
                                onClick = {
                                    quickHoldOverlay = null
                                    selectedTarget = SelectedAppTarget(app, placement = null)
                                }
                            )
                        )
                        add(
                            QuickOverlayAction(
                                icon = Icons.Outlined.Info,
                                label = "App Info",
                                onClick = {
                                    quickHoldOverlay = null
                                    appsRepository.openAppInfo(app)
                                }
                            )
                        )
                        if (!app.isSystemApp) {
                            add(
                                QuickOverlayAction(
                                    icon = Icons.Outlined.DeleteOutline,
                                    label = "Uninstall",
                                    destructive = true,
                                    onClick = {
                                        quickHoldOverlay = null
                                        appsRepository.requestUninstall(app)
                                    }
                                )
                            )
                        } else {
                            add(
                                QuickOverlayAction(
                                    icon = Icons.Outlined.VisibilityOff,
                                    label = "Hide",
                                    destructive = true,
                                    onClick = {
                                        quickHoldOverlay = null
                                        scope.launch {
                                            workspaceRepository.setAppHidden(app.appKey, true)
                                            snackbarHostState.showSnackbar("Hidden $title from drawer")
                                        }
                                    }
                                )
                            )
                        }
                    },
                    onDismiss = { quickHoldOverlay = null }
                )
            } else {
            val holdPlacement = hold.placement ?: return@let
            val livePlacement = placements.firstOrNull { it.id == holdPlacement.id } ?: holdPlacement
            val bounds = placementBoundsMap[livePlacement.id]
            when (hold) {
                is QuickHoldTarget.DrawerAppTarget -> Unit
                is QuickHoldTarget.AppTarget -> {
                    val title = resolvePlacementTitle(livePlacement, foldersMap, appsByKey, widgetHost)
                    PlacementQuickActionOverlay(
                        title = title,
                        subtitle = if (hold.isFingerStillDown) null else "App options",
                        anchorBoundsInWindow = bounds,
                        rootBoundsInWindow = rootOverlayBounds,
                        isFingerStillDown = hold.isFingerStillDown,
                        actions = listOf(
                            QuickOverlayAction(
                                icon = Icons.Outlined.OpenWith,
                                label = "Move",
                                onClick = {
                                    quickHoldOverlay = null
                                    movingPlacement = livePlacement
                                }
                            ),
                            QuickOverlayAction(
                                icon = Icons.Outlined.Tune,
                                label = "Options",
                                onClick = {
                                    quickHoldOverlay = null
                                    selectedTarget = SelectedAppTarget(hold.app, livePlacement)
                                }
                            ),
                            QuickOverlayAction(
                                icon = Icons.Outlined.Info,
                                label = "App Info",
                                onClick = {
                                    quickHoldOverlay = null
                                    appsRepository.openAppInfo(hold.app)
                                }
                            ),
                            QuickOverlayAction(
                                icon = Icons.Outlined.RemoveCircleOutline,
                                label = "Remove",
                                destructive = true,
                                onClick = {
                                    quickHoldOverlay = null
                                    scope.launch { workspaceRepository.removePlacement(livePlacement.id) }
                                }
                            )
                        ),
                        onDismiss = { quickHoldOverlay = null }
                    )
                }

                is QuickHoldTarget.FolderTarget -> {
                    val liveFolder = foldersMap[hold.folder.id] ?: hold.folder
                    val canResize = livePlacement.container == PlacementContainer.HOME.name
                    PlacementQuickActionOverlay(
                        title = liveFolder.title.ifBlank { "Folder" },
                        subtitle = if (hold.isFingerStillDown) null else "Folder options",
                        anchorBoundsInWindow = bounds,
                        rootBoundsInWindow = rootOverlayBounds,
                        isFingerStillDown = hold.isFingerStillDown,
                        actions = listOf(
                            QuickOverlayAction(
                                icon = Icons.Outlined.OpenWith,
                                label = "Move",
                                onClick = {
                                    quickHoldOverlay = null
                                    movingPlacement = livePlacement
                                }
                            ),
                            QuickOverlayAction(
                                icon = Icons.Outlined.Edit,
                                label = "Customize",
                                onClick = {
                                    quickHoldOverlay = null
                                    openFolderState = OpenFolderState(
                                        folderId = liveFolder.id,
                                        placement = livePlacement,
                                        startInCustomizeMode = true
                                    )
                                }
                            ),
                            QuickOverlayAction(
                                icon = Icons.Outlined.AspectRatio,
                                label = "Resize",
                                enabled = canResize,
                                onClick = {
                                    quickHoldOverlay = null
                                    resizingPlacementId = livePlacement.id
                                }
                            ),
                            QuickOverlayAction(
                                icon = Icons.Outlined.Tune,
                                label = "Options",
                                onClick = {
                                    quickHoldOverlay = null
                                    folderActionTarget = FolderActionTarget(liveFolder, livePlacement)
                                }
                            )
                        ),
                        onDismiss = { quickHoldOverlay = null }
                    )
                }

                is QuickHoldTarget.WidgetTarget -> {
                    val liveChildren = widgetStackItemsMap[livePlacement.id].orEmpty()
                    val title = resolvePlacementTitle(livePlacement, foldersMap, appsByKey, widgetHost)
                    PlacementQuickActionOverlay(
                        title = title,
                        subtitle = if (hold.isFingerStillDown) null else "Widget options",
                        anchorBoundsInWindow = bounds,
                        rootBoundsInWindow = rootOverlayBounds,
                        isFingerStillDown = hold.isFingerStillDown,
                        actions = listOf(
                            QuickOverlayAction(
                                icon = Icons.Outlined.Tune,
                                label = "Configure",
                                onClick = {
                                    quickHoldOverlay = null
                                    widgetActionTarget = livePlacement
                                }
                            ),
                            QuickOverlayAction(
                                icon = Icons.Outlined.AspectRatio,
                                label = "Resize",
                                onClick = {
                                    quickHoldOverlay = null
                                    resizingPlacementId = livePlacement.id
                                }
                            ),
                            QuickOverlayAction(
                                icon = Icons.Outlined.OpenWith,
                                label = "Move",
                                onClick = {
                                    quickHoldOverlay = null
                                    movingPlacement = livePlacement
                                }
                            ),
                            QuickOverlayAction(
                                icon = Icons.Outlined.RemoveCircleOutline,
                                label = "Remove",
                                destructive = true,
                                onClick = {
                                    quickHoldOverlay = null
                                    scope.launch {
                                        if (livePlacement.itemType == PlacementItemType.APP_WIDGET.name &&
                                            livePlacement.appWidgetId > 0
                                        ) {
                                            widgetHost.deleteAppWidgetId(livePlacement.appWidgetId)
                                        }
                                        liveChildren.forEach { child ->
                                            if (child.itemType == PlacementItemType.APP_WIDGET.name &&
                                                child.appWidgetId > 0
                                            ) {
                                                widgetHost.deleteAppWidgetId(child.appWidgetId)
                                            }
                                        }
                                        workspaceRepository.removePlacement(livePlacement.id)
                                    }
                                }
                            )
                        ),
                        onDismiss = { quickHoldOverlay = null }
                    )
                }

                is QuickHoldTarget.ShortcutTarget -> {
                    val title = resolvePlacementTitle(livePlacement, foldersMap, appsByKey, widgetHost)
                    PlacementQuickActionOverlay(
                        title = title,
                        subtitle = if (hold.isFingerStillDown) null else "Shortcut options",
                        anchorBoundsInWindow = bounds,
                        rootBoundsInWindow = rootOverlayBounds,
                        isFingerStillDown = hold.isFingerStillDown,
                        actions = listOf(
                            QuickOverlayAction(
                                icon = Icons.Outlined.OpenWith,
                                label = "Move",
                                onClick = {
                                    quickHoldOverlay = null
                                    movingPlacement = livePlacement
                                }
                            ),
                            QuickOverlayAction(
                                icon = Icons.Outlined.CreateNewFolder,
                                label = "Folder",
                                onClick = {
                                    quickHoldOverlay = null
                                    scope.launch {
                                        workspaceRepository.createFolderFromApp(
                                            title = "Folder",
                                            sourcePlacement = livePlacement
                                        )
                                    }
                                }
                            ),
                            QuickOverlayAction(
                                icon = Icons.Outlined.Tune,
                                label = "Options",
                                onClick = {
                                    quickHoldOverlay = null
                                    shortcutActionTarget = livePlacement
                                }
                            ),
                            QuickOverlayAction(
                                icon = Icons.Outlined.RemoveCircleOutline,
                                label = "Remove",
                                destructive = true,
                                onClick = {
                                    quickHoldOverlay = null
                                    scope.launch { workspaceRepository.removePlacement(livePlacement.id) }
                                }
                            )
                        ),
                        onDismiss = { quickHoldOverlay = null }
                    )
                }
            }
            }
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

        if (showLinkNotesManager) {
            LinkNotesManagerDialog(
                items = linkNotesItems,
                onOpenItem = ::openLinkNoteItem,
                onAddOrUpdateLink = { existingId, title, url, note ->
                    scope.launch {
                        if (existingId == null) {
                            workspaceRepository.saveLinkNote(
                                title = title,
                                url = url,
                                sourceLabel = "Manual",
                                note = note
                            )
                        } else {
                            workspaceRepository.updateLinkNote(
                                id = existingId,
                                title = title,
                                url = url,
                                note = note
                            )
                        }
                    }
                },
                onDeleteLink = { id ->
                    scope.launch { workspaceRepository.deleteLinkNote(id) }
                },
                onClearAll = {
                    scope.launch { workspaceRepository.clearAllLinkNotes() }
                },
                onDismiss = { showLinkNotesManager = false }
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
                                "Create a folder containing ${drawerApp.label} and the existing item?"
                            targetIsFolder ->
                                "Choose whether to move this item inside $targetFolderTitle or swap slots."
                            else ->
                                "Choose whether to group these two items into a folder or swap their slots."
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

        if (showDeviceAdminPrompt) {
            AlertDialog(
                onDismissRequest = { showDeviceAdminPrompt = false },
                title = { Text("Enable Screen Lock") },
                text = {
                    Text(
                        "Double-tap and Lock buttons support two GPay-safe options:\n\n" +
                            "1. Biometric-Safe On-Demand Lock (recommended): grant WRITE_SECURE_SETTINGS once via ADB in Gestures & Permissions so fingerprint/face unlock keeps working.\n\n" +
                            "2. Zero-ADB Device Admin Lock: works immediately without ADB, though Android may require your PIN/pattern on unlock."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showDeviceAdminPrompt = false
                            onRequestDeviceAdmin()
                        }
                    ) {
                        Text("Enable Device Admin")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeviceAdminPrompt = false }) {
                        Text("Later")
                    }
                }
            )
        }

        if (showAccessibilityPrompt) {
            AlertDialog(
                onDismissRequest = { showAccessibilityPrompt = false },
                title = { Text("Notification Shade Gesture") },
                text = {
                    Text(
                        "Swipe-down notification shade expansion on this Android version requires BoringLauncher's optional Accessibility Gesture Service (screen lock uses Device Admin instead). Note: payment apps such as GPay may restrict payments while any Accessibility service is enabled."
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
    widgetStackItemsMap: Map<Long, List<WidgetStackItemEntity>>,
    showHomeLabels: Boolean,
    folderPreviewDirectLaunch: Boolean = false,
    appsByKey: Map<String, InstalledApp>,
    appsRepository: InstalledAppsRepository,
    widgetHost: LauncherWidgetHost,
    isTorchOn: Boolean,
    torchAvailable: Boolean,
    wallpaperSourceLabel: String?,
    nextWallpaperPreview: androidx.compose.ui.graphics.ImageBitmap?,
    isWallpaperBusy: Boolean,
    mediaSnapshot: MediaPlaybackSnapshot,
    usageState: UsageSummaryState,
    buddyRoamState: BuddyHomeRoamState? = null,
    buddyThemeSpec: BuddyThemeSpec? = null,
    buddySizeScale: Float = 1.0f,
    movingPlacement: HomePlacementEntity?,
    resizingPlacementId: Long?,
    activeDragPlacementId: Long?,
    openFolderPlacementId: Long?,
    isDraggingApp: Boolean,
    isDraggingWidget: Boolean = false,
    isDraggingShortcut: Boolean = false,
    pointerCell: Pair<Int, Int>? = null,
    holdArmed: Boolean = false,
    appliedSearchImeShiftPx: Float = 0f,
    highlightedTarget: DragDropTarget.HomeCell?,
    onFolderBoundsChanged: (Long, Rect) -> Unit,
    onPlacementBoundsChanged: (Long, Rect) -> Unit,
    onTapApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp, HomePlacementEntity) -> Unit,
    onTapFolder: (FolderEntity, HomePlacementEntity) -> Unit,
    onLongPressFolder: (FolderEntity, HomePlacementEntity) -> Unit,
    onTapShortcut: (HomePlacementEntity) -> Unit,
    onLaunchFolderShortcut: (com.susobhandash.boringlauncher.data.db.FolderItemEntity) -> Unit = {},
    onHoldStartApp: (InstalledApp, HomePlacementEntity) -> Unit,
    onHoldStartFolder: (FolderEntity, HomePlacementEntity) -> Unit,
    onHoldStartWidget: (HomePlacementEntity) -> Unit,
    onHoldStartShortcut: (HomePlacementEntity) -> Unit,
    onHoldEndWithoutDrag: () -> Unit,
    onOpenSystemClock: () -> Unit,
    onOpenLinkNoteItem: (LinkNoteItem) -> Unit = {},
    onOpenLinkNotesManager: () -> Unit = {},
    onToggleTorch: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onLockFromWidget: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onEnterMinimalMode: () -> Unit,
    isAccessibilityEnabled: Boolean,
    onEditScribble: (Long) -> Unit,
    onPickPhotoSliderFolder: (Long) -> Unit,
    onPickStackPhotoFolder: (Long) -> Unit,
    onPersistPhotoSliderPosition: (HomePlacementEntity, Int, String?) -> Unit = { _, _, _ -> },
    onPersistStackPhotoPosition: (Long, Int, String?) -> Unit = { _, _, _ -> },
    onOpenAddWidgetToStack: (Long) -> Unit,
    onUpdateBuiltinWidgetConfig: (Long, String) -> Unit = { _, _ -> },
    onUpdateStackItemConfig: (Long, String) -> Unit = { _, _ -> },
    onNextWallpaper: () -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onOpenMediaSessionApp: (String?) -> Unit,
    onTogglePlayPause: (String?) -> Unit,
    onSkipPrevious: (String?) -> Unit,
    onSkipNext: (String?) -> Unit,
    onRequestUsageAccess: () -> Unit,
    onRefreshUsage: () -> Unit,
    onSearchSubmit: (String, com.susobhandash.boringlauncher.ui.widgets.SearchEnginePreset) -> Unit,
    onSearchEditingChanged: (Boolean, Rect?) -> Unit,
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
    val gridHaptics = rememberBoringHaptics()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val colGap = if (grid.columns >= 7) 6.dp else 8.dp
        val rowGap = if (grid.rows >= 10) 4.dp else 8.dp
        val cellWidth = (maxWidth - colGap * (grid.columns - 1)) / grid.columns
        val cellHeight = (maxHeight - rowGap * (grid.rows - 1)) / grid.rows
        val cellIconSize = minOf(
            48.dp,
            (minOf(cellWidth, cellHeight) - if (showHomeLabels) 24.dp else 8.dp).coerceIn(22.dp, 48.dp)
        )
        val cellStepWidthPx = with(density) { (cellWidth + colGap).toPx() }
        val cellStepHeightPx = with(density) { (cellHeight + rowGap).toPx() }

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
                        .offset(x = (cellWidth + colGap) * col, y = (cellHeight + rowGap) * row)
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

        if (buddyRoamState != null) {
            val pageW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val pageH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
            val minDimDp = minOf(maxWidth.value, maxHeight.value)
            val coverRects = remember(pagePlacements, grid, pageW, pageH, cellWidth, cellHeight, colGap, rowGap) {
                with(density) {
                    pagePlacements
                        .filter {
                            it.itemType == PlacementItemType.BUILTIN_WIDGET.name ||
                                it.itemType == PlacementItemType.APP_WIDGET.name ||
                                it.itemType == PlacementItemType.FOLDER.name
                        }
                        .map { pl ->
                            val sCols = pl.spanCols.coerceIn(1, grid.columns)
                            val sRows = pl.spanRows.coerceIn(1, grid.rows)
                            val cCol = pl.column.coerceIn(0, (grid.columns - sCols).coerceAtLeast(0))
                            val cRow = pl.row.coerceIn(0, (grid.rows - sRows).coerceAtLeast(0))
                            val left = ((cellWidth + colGap) * cCol).toPx() / pageW
                            val top = ((cellHeight + rowGap) * cRow).toPx() / pageH
                            val w = (cellWidth * sCols + colGap * (sCols - 1)).toPx() / pageW
                            val h = (cellHeight * sRows + rowGap * (sRows - 1)).toPx() / pageH
                            BuddyCoverRect(
                                left = left.coerceIn(0f, 1f),
                                top = top.coerceIn(0f, 1f),
                                right = (left + w).coerceIn(0f, 1f),
                                bottom = (top + h).coerceIn(0f, 1f)
                            )
                        }
                }
            }
            buddyRoamState.updatePageGeometry(
                widthPx = pageW,
                heightPx = pageH,
                minDimDp = minDimDp,
                sizeScale = buddySizeScale,
                coverRects = coverRects,
                densityPxPerDp = density.density
            )
            if (buddyThemeSpec != null) {
                BuddyRoamLayer(
                    roamState = buddyRoamState,
                    themeSpec = buddyThemeSpec,
                    isBehindWidgetsLayer = true,
                    onFeedbackHaptic = { strong -> if (strong) gridHaptics.confirm() else gridHaptics.tap() },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        val hoveringStackDropTarget = isDraggingWidget && pointerCell != null && pagePlacements.any { item ->
            item.id != activeDragPlacementId &&
                item.itemType == PlacementItemType.BUILTIN_WIDGET.name &&
                item.builtinWidgetType == BuiltinWidgetType.WIDGET_STACK.name &&
                pointerCell.first in item.column until (item.column + item.spanCols) &&
                pointerCell.second in item.row until (item.row + item.spanRows)
        }

        // Full-span preview highlight when dragging a multi-cell folder or widget
        if (highlightedTarget != null && !hoveringStackDropTarget && (highlightedTarget.spanCols > 1 || highlightedTarget.spanRows > 1)) {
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
            val spanW = cellWidth * highlightedTarget.spanCols + colGap * (highlightedTarget.spanCols - 1)
            val spanH = cellHeight * highlightedTarget.spanRows + rowGap * (highlightedTarget.spanRows - 1)
            val highlightColor = if (validDrop) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            Box(
                modifier = Modifier
                    .offset(
                        x = (cellWidth + colGap) * highlightedTarget.column,
                        y = (cellHeight + rowGap) * highlightedTarget.row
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
            val clampedCol = placement.column.coerceIn(0, (grid.columns - spanCols).coerceAtLeast(0))
            val clampedRow = placement.row.coerceIn(0, (grid.rows - spanRows).coerceAtLeast(0))
            val itemWidth = cellWidth * spanCols + colGap * (spanCols - 1)
            val itemHeight = cellHeight * spanRows + rowGap * (spanRows - 1)
            val itemModifier = Modifier
                .offset(x = (cellWidth + colGap) * clampedCol, y = (cellHeight + rowGap) * clampedRow)
                .size(width = itemWidth, height = itemHeight)
            val isMoveSource = movingPlacement?.id == placement.id
            val isDraggingThis = activeDragPlacementId == placement.id
            val isResizingThis = resizingPlacementId == placement.id
            val gestureModifier = itemModifier
                .onGloballyPositioned { onPlacementBoundsChanged(placement.id, it.boundsInWindow()) }
                .alpha(if (isDraggingThis) 0.35f else 1f)

            when (placement.itemType) {
                PlacementItemType.FOLDER.name -> {
                    val folder = placement.folderId?.let { foldersMap[it] } ?: continue
                    val memberEntries = resolveFolderMemberEntries(
                        folderItems = folderItemsMap[folder.id].orEmpty(),
                        appsByKey = appsByKey
                    )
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
                            onHoldStart = { onHoldStartFolder(folder, placement) },
                            onHoldEndWithoutDrag = onHoldEndWithoutDrag,
                            onLongPress = {},
                            onDragStart = { pos -> onStartDrag(placement, pos) },
                            onDragMove = onMoveDrag,
                            onDragEnd = onEndDrag,
                            onDragCancel = onCancelDrag,
                            modifier = Modifier.fillMaxSize().padding(2.dp)
                        ) {
                            FolderTile(
                                folder = folder,
                                memberEntries = memberEntries,
                                overrides = overrides,
                                appsRepository = appsRepository,
                                spanCols = spanCols,
                                spanRows = spanRows,
                                showLabel = showHomeLabels,
                                isMoveSource = isMoveSource,
                                enableClickModifier = !isResizingThis,
                                enableRotaryDirectLaunch = !inMoveMode && !isResizingThis,
                                enablePreviewDirectLaunch = !inMoveMode && !isResizingThis && folderPreviewDirectLaunch,
                                onLaunchMemberApp = onTapApp,
                                onLaunchMemberShortcut = onLaunchFolderShortcut,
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
                            useThemedBackground = widgetAppearance.useThemedBackground,
                            onHoldArmed = onHoldArmed,
                            onHoldStart = { onHoldStartWidget(placement) },
                            onHoldEndWithoutDrag = onHoldEndWithoutDrag,
                            onMoveSelect = {
                                onSelectMoveTarget(placement.column, placement.row, placement)
                            },
                            onLongPress = {},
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
                            modifier = Modifier.fillMaxSize().padding(2.dp)
                        )
                        if (isResizingThis) {
                            val cellMetrics = remember(cellWidth, cellHeight, colGap, rowGap) {
                                GridCellMetrics(
                                    cellWidthDp = cellWidth.value,
                                    cellHeightDp = cellHeight.value,
                                    colGapDp = colGap.value,
                                    rowGapDp = rowGap.value
                                )
                            }
                            val resizeBounds = remember(
                                placement.id,
                                placement.appWidgetId,
                                spanCols,
                                spanRows,
                                grid,
                                cellMetrics
                            ) {
                                widgetHost.resolveResizeBounds(
                                    appWidgetId = placement.appWidgetId,
                                    currentCols = spanCols,
                                    currentRows = spanRows,
                                    grid = grid,
                                    cellMetrics = cellMetrics
                                )
                            }
                            EdgeResizeOverlay(
                                placement = placement,
                                grid = grid,
                                cellStepWidthPx = cellStepWidthPx,
                                cellStepHeightPx = cellStepHeightPx,
                                minCols = resizeBounds.minCols,
                                maxCols = resizeBounds.maxCols,
                                minRows = resizeBounds.minRows,
                                maxRows = resizeBounds.maxRows,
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
                            onHoldStart = { onHoldStartWidget(placement) },
                            onHoldEndWithoutDrag = onHoldEndWithoutDrag,
                            onLongPress = {},
                            onDragStart = { pos -> onStartDrag(placement, pos) },
                            onDragMove = onMoveDrag,
                            onDragEnd = onEndDrag,
                            onDragCancel = onCancelDrag,
                            modifier = Modifier.fillMaxSize().padding(2.dp)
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

                                BuiltinWidgetType.CONTROL_GRID,
                                BuiltinWidgetType.VOLUME_DIAL,
                                BuiltinWidgetType.RINGER -> HomeControls(
                                    type = widgetType, raw = placement.widgetConfigJson,
                                    columns = spanCols, rows = spanRows,
                                    moving = inMoveMode, moveSource = isMoveSource,
                                    transparent = widgetAppearance.transparentBackground,
                                    torchOn = isTorchOn, torchAvailable = torchAvailable,
                                    onTorch = onToggleTorch, onLock = onLockFromWidget,
                                    onFocus = onEnterMinimalMode, onWallpaper = onNextWallpaper
                                )

                                BuiltinWidgetType.QUICK_ACTIONS -> QuickActionsWidgetCard(
                                    spanCols = spanCols,
                                    spanRows = spanRows,
                                    config = QuickActionsWidgetConfig.parse(placement.widgetConfigJson),
                                    isTorchOn = isTorchOn,
                                    torchAvailable = torchAvailable,
                                    isAccessibilityEnabled = isAccessibilityEnabled,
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
                                    onOpenAccessibilitySettings = {
                                        if (inMoveMode) {
                                            onSelectMoveTarget(placement.column, placement.row, placement)
                                        } else {
                                            onOpenAccessibilitySettings()
                                        }
                                    },
                                    onEnterMinimalMode = {
                                        if (inMoveMode) {
                                            onSelectMoveTarget(placement.column, placement.row, placement)
                                        } else {
                                            onEnterMinimalMode()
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

                                BuiltinWidgetType.LINK_NOTES -> {
                                    val isLinkDropTarget = isDraggingShortcut &&
                                        !isDraggingThis &&
                                        pointerCell != null &&
                                        pointerCell.first in placement.column until (placement.column + spanCols) &&
                                        pointerCell.second in placement.row until (placement.row + spanRows)
                                    val linkItems = remember(scribbleNotes[LinkNotesCodec.LINK_NOTES_PLACEMENT_ID]?.content) {
                                        LinkNotesCodec.parse(scribbleNotes[LinkNotesCodec.LINK_NOTES_PLACEMENT_ID]?.content)
                                    }
                                    LinkNotesWidgetCard(
                                        items = linkItems,
                                        isMoveSource = isMoveSource,
                                        isDropTarget = isLinkDropTarget,
                                        transparentBackground = widgetAppearance.transparentBackground,
                                        onOpenItem = { item ->
                                            if (inMoveMode) {
                                                onSelectMoveTarget(placement.column, placement.row, placement)
                                            } else {
                                                onOpenLinkNoteItem(item)
                                            }
                                        },
                                        onOpenManager = {
                                            if (inMoveMode) {
                                                onSelectMoveTarget(placement.column, placement.row, placement)
                                            } else {
                                                onOpenLinkNotesManager()
                                            }
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                BuiltinWidgetType.PHOTO_SLIDER -> PhotoSliderWidgetCard(
                                    config = PhotoSliderConfig.parse(placement.widgetConfigJson),
                                    isMoveSource = isMoveSource,
                                    sliderKey = "placement_${placement.id}",
                                    onChooseFolder = {
                                        if (inMoveMode) {
                                            onSelectMoveTarget(placement.column, placement.row, placement)
                                        } else {
                                            onPickPhotoSliderFolder(placement.id)
                                        }
                                    },
                                    onPersistPosition = { idx, uri ->
                                        onPersistPhotoSliderPosition(placement, idx, uri)
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )

                                BuiltinWidgetType.NEXT_WALLPAPER -> NextWallpaperWidgetCard(
                                    sourceLabel = wallpaperSourceLabel,
                                    previewBitmap = nextWallpaperPreview,
                                    isBusy = isWallpaperBusy,
                                    isMoveSource = isMoveSource,
                                    transparentBackground = widgetAppearance.transparentBackground,
                                    onNextWallpaper = {
                                        if (inMoveMode) {
                                            onSelectMoveTarget(placement.column, placement.row, placement)
                                        } else {
                                            onNextWallpaper()
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )

                                BuiltinWidgetType.MEDIA_PLAYER -> {
                                    val mediaConfig = MediaPlayerWidgetConfig.parse(placement.widgetConfigJson)
                                    val targetPkg = mediaConfig.preferredPlayerPackage
                                    MediaPlayerWidgetCard(
                                        snapshot = mediaSnapshot,
                                        config = mediaConfig,
                                        isMoveSource = isMoveSource,
                                        transparentBackground = widgetAppearance.transparentBackground,
                                        onRequestNotificationAccess = {
                                            if (inMoveMode) {
                                                onSelectMoveTarget(placement.column, placement.row, placement)
                                            } else {
                                                onRequestNotificationAccess()
                                            }
                                        },
                                        onOpenSessionApp = {
                                            if (inMoveMode) {
                                                onSelectMoveTarget(placement.column, placement.row, placement)
                                            } else {
                                                onOpenMediaSessionApp(targetPkg)
                                            }
                                        },
                                        onTogglePlayPause = {
                                            if (inMoveMode) {
                                                onSelectMoveTarget(placement.column, placement.row, placement)
                                            } else {
                                                onTogglePlayPause(targetPkg)
                                            }
                                        },
                                        onSkipPrevious = {
                                            if (inMoveMode) {
                                                onSelectMoveTarget(placement.column, placement.row, placement)
                                            } else {
                                                onSkipPrevious(targetPkg)
                                            }
                                        },
                                        onSkipNext = {
                                            if (inMoveMode) {
                                                onSelectMoveTarget(placement.column, placement.row, placement)
                                            } else {
                                                onSkipNext(targetPkg)
                                            }
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                BuiltinWidgetType.USAGE_INSIGHTS -> com.susobhandash.boringlauncher.ui.widgets.UsageInsightsWidgetCard(isMoveSource=isMoveSource, enabled=!inMoveMode, modifier=Modifier.fillMaxSize())
                                BuiltinWidgetType.SCREEN_TIME -> ScreenTimeWidgetCard(
                                    config = ScreenTimeWidgetConfig.parse(placement.widgetConfigJson),
                                    usageState = usageState,
                                    isMoveSource = isMoveSource,
                                    onRequestUsageAccess = {
                                        if (inMoveMode) {
                                            onSelectMoveTarget(placement.column, placement.row, placement)
                                        } else {
                                            onRequestUsageAccess()
                                        }
                                    },
                                    onRefreshUsage = {
                                        if (inMoveMode) {
                                            onSelectMoveTarget(placement.column, placement.row, placement)
                                        } else {
                                            onRefreshUsage()
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )

                                BuiltinWidgetType.SEARCH -> SearchWidgetCard(
                                    config = SearchWidgetConfig.parse(placement.widgetConfigJson),
                                    isMoveSource = isMoveSource,
                                    inMoveMode = inMoveMode,
                                    holdArmed = holdArmed,
                                    onSelectMoveTarget = {
                                        onSelectMoveTarget(placement.column, placement.row, placement)
                                    },
                                    onSearchSubmit = onSearchSubmit,
                                    onEditingChanged = onSearchEditingChanged,
                                    appliedImeShiftPx = appliedSearchImeShiftPx,
                                    modifier = Modifier.fillMaxSize()
                                )

                                BuiltinWidgetType.TAP_COUNTER -> TapCounterWidgetCard(
                                    config = TapCounterConfig.parse(placement.widgetConfigJson),
                                    isMoveSource = isMoveSource,
                                    inMoveMode = inMoveMode,
                                    onMoveSelect = {
                                        onSelectMoveTarget(placement.column, placement.row, placement)
                                    },
                                    onUpdateConfig = { onUpdateBuiltinWidgetConfig(placement.id, it.toJson()) },
                                    modifier = Modifier.fillMaxSize()
                                )

                                BuiltinWidgetType.HABIT_TRACKER -> HabitTrackerWidgetCard(
                                    config = HabitTrackerConfig.parse(placement.widgetConfigJson),
                                    isMoveSource = isMoveSource,
                                    inMoveMode = inMoveMode,
                                    onMoveSelect = {
                                        onSelectMoveTarget(placement.column, placement.row, placement)
                                    },
                                    onUpdateConfig = { onUpdateBuiltinWidgetConfig(placement.id, it.toJson()) },
                                    modifier = Modifier.fillMaxSize()
                                )

                                BuiltinWidgetType.CALENDAR_AGENDA -> CalendarAgendaWidgetCard(
                                    config = CalendarAgendaConfig.parse(placement.widgetConfigJson),
                                    isMoveSource = isMoveSource,
                                    inMoveMode = inMoveMode,
                                    onMoveSelect = {
                                        onSelectMoveTarget(placement.column, placement.row, placement)
                                    },
                                    onUpdateConfig = { onUpdateBuiltinWidgetConfig(placement.id, it.toJson()) },
                                    modifier = Modifier.fillMaxSize()
                                )

                                BuiltinWidgetType.QUICK_CONTACTS -> QuickContactsWidgetCard(
                                    config = QuickContactsConfig.parse(placement.widgetConfigJson),
                                    isMoveSource = isMoveSource,
                                    inMoveMode = inMoveMode,
                                    onMoveSelect = {
                                        onSelectMoveTarget(placement.column, placement.row, placement)
                                    },
                                    onUpdateConfig = { onUpdateBuiltinWidgetConfig(placement.id, it.toJson()) },
                                    modifier = Modifier.fillMaxSize()
                                )

                                BuiltinWidgetType.DAILY_QUOTE -> DailyQuoteWidgetCard(
                                    config = DailyQuoteConfig.parse(placement.widgetConfigJson),
                                    isMoveSource = isMoveSource,
                                    inMoveMode = inMoveMode,
                                    onMoveSelect = {
                                        onSelectMoveTarget(placement.column, placement.row, placement)
                                    },
                                    onUpdateConfig = { onUpdateBuiltinWidgetConfig(placement.id, it.toJson()) },
                                    modifier = Modifier.fillMaxSize()
                                )

                                BuiltinWidgetType.COFFEE_TRACKER -> CoffeeTrackerWidgetCard(
                                    config = CoffeeTrackerConfig.parse(placement.widgetConfigJson),
                                    isMoveSource = isMoveSource,
                                    inMoveMode = inMoveMode,
                                    onMoveSelect = {
                                        onSelectMoveTarget(placement.column, placement.row, placement)
                                    },
                                    onUpdateConfig = { onUpdateBuiltinWidgetConfig(placement.id, it.toJson()) },
                                    modifier = Modifier.fillMaxSize()
                                )

                                BuiltinWidgetType.BUDDY_PLAYGROUND -> BuddyPlaygroundWidgetCard(
                                    config = BuddyPlaygroundConfig.parse(placement.widgetConfigJson),
                                    isMoveSource = isMoveSource,
                                    inMoveMode = inMoveMode,
                                    onMoveSelect = {
                                        onSelectMoveTarget(placement.column, placement.row, placement)
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )

                                BuiltinWidgetType.WIDGET_STACK -> {
                                    val isStackDropTarget = isDraggingWidget &&
                                        !isDraggingThis &&
                                        pointerCell != null &&
                                        pointerCell.first in placement.column until (placement.column + spanCols) &&
                                        pointerCell.second in placement.row until (placement.row + spanRows)
                                    val stackSwellScale by animateFloatAsState(
                                        targetValue = if (isStackDropTarget) 1.04f else 1f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioLowBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        ),
                                        label = "stackDropSwell"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                scaleX = stackSwellScale
                                                scaleY = stackSwellScale
                                            }
                                    ) {
                                        WidgetStackCard(
                                            stackPlacementId = placement.id,
                                            spanCols = spanCols,
                                            spanRows = spanRows,
                                            stackItems = widgetStackItemsMap[placement.id].orEmpty(),
                                            widgetHost = widgetHost,
                                            scribbleNotes = scribbleNotes,
                                            isTorchOn = isTorchOn,
                                            torchAvailable = torchAvailable,
                                            isAccessibilityEnabled = isAccessibilityEnabled,
                                            wallpaperSourceLabel = wallpaperSourceLabel,
                                            nextWallpaperPreview = nextWallpaperPreview,
                                            isWallpaperBusy = isWallpaperBusy,
                                            mediaSnapshot = mediaSnapshot,
                                            usageState = usageState,
                                            inMoveMode = inMoveMode,
                                            isMoveSource = isMoveSource,
                                            transparentBackground = widgetAppearance.transparentBackground,
                                            onSelectMoveTarget = {
                                                onSelectMoveTarget(placement.column, placement.row, placement)
                                            },
                                            onOpenAddWidgetToStack = { onOpenAddWidgetToStack(placement.id) },
                                            onOpenSystemClock = onOpenSystemClock,
                                            onToggleTorch = onToggleTorch,
                                            onOpenSystemSettings = onOpenSystemSettings,
                                            onLockFromWidget = onLockFromWidget,
                                            onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                                            onEnterMinimalMode = onEnterMinimalMode,
                                            onEditScribble = onEditScribble,
                                            onOpenLinkNoteItem = onOpenLinkNoteItem,
                                            onOpenLinkNotesManager = onOpenLinkNotesManager,
                                            onPickPhotoSliderFolderForStackItem = onPickStackPhotoFolder,
                                            onPersistPhotoSliderStackPosition = onPersistStackPhotoPosition,
                                            onNextWallpaper = onNextWallpaper,
                                            onRequestNotificationAccess = onRequestNotificationAccess,
                                            onOpenMediaSessionApp = onOpenMediaSessionApp,
                                            onTogglePlayPause = onTogglePlayPause,
                                            onSkipPrevious = onSkipPrevious,
                                            onSkipNext = onSkipNext,
                                            onRequestUsageAccess = onRequestUsageAccess,
                                            onRefreshUsage = onRefreshUsage,
                                            onSearchSubmit = onSearchSubmit,
                                            onSearchEditingChanged = onSearchEditingChanged,
                                            onUpdateStackItemConfig = onUpdateStackItemConfig,
                                            appliedImeShiftPx = appliedSearchImeShiftPx,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (isStackDropTarget) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(2.dp)
                                                    .clip(RoundedCornerShape(24.dp))
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                                                    .border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(24.dp)),
                                                contentAlignment = Alignment.BottomCenter
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(bottom = 8.dp)
                                                ) {
                                                    Text(
                                                        text = "Add to stack",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimary,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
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

                PlacementItemType.SHORTCUT.name -> {
                    DraggablePlacementBox(
                        enabled = !inMoveMode && resizingPlacementId == null,
                        placementKey = placement.id,
                        onHoldArmed = onHoldArmed,
                        onHoldStart = { onHoldStartShortcut(placement) },
                        onHoldEndWithoutDrag = onHoldEndWithoutDrag,
                        onLongPress = {},
                        onDragStart = { pos -> onStartDrag(placement, pos) },
                        onDragMove = onMoveDrag,
                        onDragEnd = onEndDrag,
                        onDragCancel = onCancelDrag,
                        modifier = gestureModifier
                    ) {
                        val homeLabelInk = if (tokens.style == SurfaceStyle.FROSTED) {
                            tokens.contentOnOverlay
                        } else {
                            Color.White
                        }
                        ShortcutIconTile(
                            placement = placement,
                            appsRepository = appsRepository,
                            showLabel = showHomeLabels,
                            iconSize = cellIconSize,
                            labelColor = homeLabelInk,
                            isMoveSource = isMoveSource,
                            onClick = {
                                if (inMoveMode) {
                                    onSelectMoveTarget(placement.column, placement.row, placement)
                                } else {
                                    onTapShortcut(placement)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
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
                        onHoldStart = { onHoldStartApp(app, placement) },
                        onHoldEndWithoutDrag = onHoldEndWithoutDrag,
                        onLongPress = {},
                        onDragStart = { pos -> onStartDrag(placement, pos) },
                        onDragMove = onMoveDrag,
                        onDragEnd = onEndDrag,
                        onDragCancel = onCancelDrag,
                        modifier = gestureModifier
                    ) {
                        val homeLabelInk = if (tokens.style == SurfaceStyle.FROSTED) {
                            tokens.contentOnOverlay
                        } else {
                            Color.White
                        }
                        AppIconTile(
                            app = app,
                            override = overrides[app.appKey],
                            appsRepository = appsRepository,
                            labelOverride = placement.customLabel,
                            showLabel = showHomeLabels,
                            iconSize = cellIconSize,
                            labelColor = homeLabelInk,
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

        if (buddyRoamState != null && buddyThemeSpec != null) {
            BuddyRoamLayer(
                roamState = buddyRoamState,
                themeSpec = buddyThemeSpec,
                isBehindWidgetsLayer = false,
                onFeedbackHaptic = { strong -> if (strong) gridHaptics.confirm() else gridHaptics.tap() },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun SeedBuddyCoffeeTotalEffect(
    context: Context,
    placements: List<HomePlacementEntity>,
    widgetStackItemsMap: Map<Long, List<WidgetStackItemEntity>>
) {
    LaunchedEffect(placements, widgetStackItemsMap) {
        val homeCoffeeTotal = placements
            .filter {
                it.itemType == PlacementItemType.BUILTIN_WIDGET.name &&
                    it.builtinWidgetType == BuiltinWidgetType.COFFEE_TRACKER.name
            }
            .sumOf { CoffeeTrackerConfig.parse(it.widgetConfigJson).entries.sumOf { e -> e.count } }
        val stackCoffeeTotal = widgetStackItemsMap.values.flatten()
            .filter {
                it.itemType == PlacementItemType.BUILTIN_WIDGET.name &&
                    it.builtinWidgetType == BuiltinWidgetType.COFFEE_TRACKER.name
            }
            .sumOf { CoffeeTrackerConfig.parse(it.widgetConfigJson).entries.sumOf { e -> e.count } }
        BuddyRuntime.seedCoffeeTotal(
            context = context,
            totalCount = homeCoffeeTotal + stackCoffeeTotal
        )
    }
}

@Composable
private fun rememberActiveHomeBlurDp(
    surfaceStyle: SurfaceStyle,
    reducedEffects: Boolean,
    showSettings: Boolean,
    showWidgetPicker: Boolean,
    isFolderOpen: Boolean,
    folderPresence: Float
): androidx.compose.ui.unit.Dp {
    val blurStyleActive = !reducedEffects &&
        (surfaceStyle == SurfaceStyle.FROSTED || surfaceStyle == SurfaceStyle.NEON)
    val maxHomeBlurDp = if (surfaceStyle == SurfaceStyle.FROSTED) 34.dp else 26.dp
    val settingsOrPickerBlurDp by animateDpAsState(
        targetValue = if (blurStyleActive && (showSettings || showWidgetPicker)) maxHomeBlurDp else 0.dp,
        animationSpec = tween(durationMillis = 220),
        label = "frostedHomeBlur"
    )
    return when {
        !blurStyleActive -> 0.dp
        showSettings || showWidgetPicker -> settingsOrPickerBlurDp
        isFolderOpen -> maxHomeBlurDp * folderPresence.coerceIn(0f, 1f)
        else -> settingsOrPickerBlurDp
    }
}

@Composable
private fun HomeWindowBlurAndWallpaperEffects(
    context: Context,
    wallpaperBlurDp: Float,
    reducedEffects: Boolean,
    currentPage: Int,
    currentPageOffsetFraction: Float,
    totalPagerPages: Int
) {
    val density = LocalDensity.current
    val effectiveWindowBlurDp = if (reducedEffects) 0.dp else wallpaperBlurDp.dp
    val windowBlurPx = with(density) { effectiveWindowBlurDp.toPx().roundToInt() }
    val hostActivity = context as? Activity
    val hostView = LocalView.current

    LaunchedEffect(hostView, currentPage, currentPageOffsetFraction, totalPagerPages) {
        val token = hostView.windowToken ?: return@LaunchedEffect
        val wm = runCatching { WallpaperManager.getInstance(context) }.getOrNull() ?: return@LaunchedEffect
        if (totalPagerPages <= 1) {
            runCatching {
                wm.setWallpaperOffsetSteps(1f, 1f)
                wm.setWallpaperOffsets(token, 0.5f, 0.5f)
            }
        } else {
            val step = 1f / (totalPagerPages - 1).toFloat()
            val fraction = ((currentPage + currentPageOffsetFraction) /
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
            attrs.dimAmount = if (windowBlurPx > 0) 0.01f else 0f
            window.attributes = attrs
            window.setBackgroundDrawable(
                ColorDrawable(
                    if (windowBlurPx > 0) 0x01000000 else android.graphics.Color.TRANSPARENT
                )
            )
            window.setBackgroundBlurRadius(windowBlurPx)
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
}

@Composable
private fun HomeModeStatusBanners(
    movingPlacement: HomePlacementEntity?,
    resizingPlacementId: Long?,
    foldersMap: Map<Long, FolderEntity>,
    appsByKey: Map<String, InstalledApp>,
    widgetHost: LauncherWidgetHost,
    cardContainer: Color,
    contentOnOverlay: Color,
    onCancelMove: () -> Unit,
    onDoneResize: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = movingPlacement != null || resizingPlacementId != null,
        enter = fadeIn(tween(150)) + slideInVertically(initialOffsetY = { -it / 2 }),
        exit = fadeOut(tween(130)) + slideOutVertically(targetOffsetY = { -it / 2 }),
        modifier = modifier
    ) {
        if (movingPlacement != null) {
            val movingLabel = resolvePlacementTitle(
                placement = movingPlacement,
                foldersMap = foldersMap,
                appsByKey = appsByKey,
                widgetHost = widgetHost
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = cardContainer,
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
                        color = contentOnOverlay
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = onCancelMove) {
                        Text("Cancel")
                    }
                }
            }
        } else if (resizingPlacementId != null) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = cardContainer,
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
                        color = contentOnOverlay
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = onDoneResize) {
                        Text("Done")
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
    val isNothing = style == SurfaceStyle.NOTHING
    val isFlat = style == SurfaceStyle.MATERIAL

    val pillShape = RoundedCornerShape(999.dp)
    Surface(
        shape = pillShape,
        color = Color.Transparent,
        border = null
    ) {
        val inactiveDotColor = if (style == SurfaceStyle.FROSTED) {
            tokens.badgeContent.copy(alpha = 0.40f)
        } else {
            tokens.contentOnOverlay.copy(alpha = 0.46f)
        }
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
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
                            else inactiveDotColor
                        )
                )
            }
            repeat(pageCount) { index ->
                val active = index == currentPage
                val targetWidth = when {
                    !active -> 6.dp
                    isExpressive || isNeon -> 24.dp
                    isNothing -> 20.dp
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
                                active && (isExpressive || isNeon || isNothing) -> MaterialTheme.colorScheme.primary
                                active -> tokens.contentOnOverlay
                                else -> inactiveDotColor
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
    onPlacementBoundsChanged: (Long, Rect) -> Unit,
    onTapApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp, HomePlacementEntity) -> Unit,
    onTapFolder: (FolderEntity, HomePlacementEntity) -> Unit,
    onLongPressFolder: (FolderEntity, HomePlacementEntity) -> Unit,
    onTapShortcut: (HomePlacementEntity) -> Unit,
    onLaunchFolderShortcut: (com.susobhandash.boringlauncher.data.db.FolderItemEntity) -> Unit = {},
    onHoldArmed: (Boolean) -> Unit,
    onHoldStartApp: (InstalledApp, HomePlacementEntity) -> Unit,
    onHoldStartFolder: (FolderEntity, HomePlacementEntity) -> Unit,
    onHoldStartShortcut: (HomePlacementEntity) -> Unit,
    onHoldEndWithoutDrag: () -> Unit,
    onStartDrag: (HomePlacementEntity, Offset) -> Unit,
    onMoveDrag: (Offset) -> Unit,
    onEndDrag: (Offset) -> Unit,
    onCancelDrag: () -> Unit,
    onDoubleTapEmpty: () -> Unit,
    onLongPressEmpty: () -> Unit,
    onSelectMoveTarget: (Int, HomePlacementEntity?) -> Unit,
    modifier: Modifier = Modifier
) {
    val baseTokens = BoringThemeTokens.surfaces
    val haptics = rememberBoringHaptics()
    val isFrosted = baseTokens.style == SurfaceStyle.FROSTED
    val dockUseFrosted = isFrosted &&
        dockStyle != DockStylePreset.MINIMAL_TRANSPARENT &&
        (dockBackground == DockBackgroundPreset.THEME_DEFAULT || dockBackground == DockBackgroundPreset.CLEAR)
    val dockFrostedState = if (dockUseFrosted) rememberFrostedLayerState(hasLiveWindowBlur = false) else null
    val dockTokens = when {
        dockStyle == DockStylePreset.MINIMAL_TRANSPARENT -> baseTokens
        dockBackground == DockBackgroundPreset.DARK_MATTE -> baseTokens.copy(
            contentOnOverlay = Color(0xFFF4F4F6),
            mutedOnOverlay = Color(0xFFB5B6BE),
            cardContainer = Color(0xE018181B),
            cardBorder = Color(0x24FFFFFF),
            badgeContent = Color(0xFFF4F4F6)
        )
        dockBackground == DockBackgroundPreset.ACCENT_TINT -> baseTokens.copy(
            contentOnOverlay = MaterialTheme.colorScheme.onPrimaryContainer,
            mutedOnOverlay = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
            badgeContent = MaterialTheme.colorScheme.onPrimaryContainer
        )
        dockFrostedState != null -> dockFrostedState.tokens
        else -> baseTokens.copy(
            contentOnOverlay = baseTokens.dockContent,
            mutedOnOverlay = baseTokens.dockContent.copy(alpha = 0.78f)
        )
    }
    val tokens = dockTokens
    val brushes = rememberSurfaceBrushes(dockTokens)
    val dockIsLightGlass = dockFrostedState?.plan?.polarity == FrostedGlassPolarity.LIGHT_GLASS
    val dockUseLightAccents = dockFrostedState != null && dockIsLightGlass && BoringThemeTokens.isDarkTheme
    val dockHorizontalPadding = when {
        formFactor.isTablet && dockCapacity >= 10 -> 10.dp
        formFactor.isTablet -> 16.dp
        dockCapacity >= 7 -> 8.dp
        else -> 12.dp
    }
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
                SurfaceStyle.FROSTED -> if (dockIsLightGlass) {
                    Color(0xFFFAFCFF).copy(alpha = (clampedOpacity * 0.44f).coerceIn(0.30f, 0.56f))
                } else {
                    Color(0xFF283242).copy(alpha = (clampedOpacity * 0.36f).coerceIn(0.24f, 0.46f))
                }
                else -> tokens.dockContainer.copy(alpha = clampedOpacity)
            }
            DockBackgroundPreset.CLEAR -> if (isFrosted) {
                if (dockIsLightGlass) {
                    Color(0xFFF6F9FF).copy(alpha = (clampedOpacity * 0.30f).coerceIn(0.20f, 0.40f))
                } else {
                    Color(0xFF232C3B).copy(alpha = (clampedOpacity * 0.24f).coerceIn(0.16f, 0.34f))
                }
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
        dockBackground == DockBackgroundPreset.THEME_DEFAULT && isFrosted -> if (dockIsLightGlass) {
            Color(0xFFE7EEF9).copy(alpha = (clampedOpacity * 0.54f).coerceIn(0.38f, 0.64f))
        } else {
            Color(0xFF141A24).copy(alpha = (clampedOpacity * 0.48f).coerceIn(0.34f, 0.58f))
        }
        dockBackground == DockBackgroundPreset.CLEAR && isFrosted -> if (dockIsLightGlass) {
            Color(0xFFEDF2FC).copy(alpha = (clampedOpacity * 0.38f).coerceIn(0.24f, 0.48f))
        } else {
            Color(0xFF18202C).copy(alpha = (clampedOpacity * 0.36f).coerceIn(0.24f, 0.44f))
        }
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
    val dockSlotSpacing = when {
        dockCapacity >= 10 -> 2.dp
        dockCapacity >= 7 -> 4.dp
        else -> 8.dp
    }
    val maxDockWidth = when {
        formFactor.isTablet -> if (dockCapacity >= 9) 960.dp else 780.dp
        dockStyle == DockStylePreset.EDGE_SHELF -> 560.dp
        dockCapacity >= 7 -> 520.dp
        else -> 460.dp
    }
    val iconSize = when {
        formFactor == DeviceFormFactor.PHONE && dockCapacity >= 7 -> if (dockShowLabels) 32.dp else 36.dp
        formFactor.isTablet && dockCapacity >= 10 -> if (dockShowLabels) 34.dp else 40.dp
        else -> if (dockShowLabels) 38.dp else 44.dp
    }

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
        if (dockFrostedState != null) {
            FrostedGlassBackdropLayer(
                modifier = Modifier.matchParentSize(),
                state = dockFrostedState
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(dockFillBrush)
                .nothingDotMatrix(enabled = clampedOpacity > 0.04f)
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
                                if (dockIsLightGlass) Color.White.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.28f),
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
        ProvideSurfaceTokens(tokens = dockTokens, useLightColorScheme = dockUseLightAccents) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = dockHorizontalPadding,
                    vertical = if (dockShowLabels) 5.dp else 6.dp
                ),
            horizontalArrangement = Arrangement.spacedBy(dockSlotSpacing),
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
                                val memberEntries = resolveFolderMemberEntries(
                                    folderItems = folderItemsMap[folder.id].orEmpty(),
                                    appsByKey = appsByKey
                                )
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
                                        .onGloballyPositioned {
                                            val b = it.boundsInWindow()
                                            onFolderBoundsChanged(placement.id, b)
                                            onPlacementBoundsChanged(placement.id, b)
                                        }
                                ) {
                                    DraggablePlacementBox(
                                        enabled = !inMoveMode,
                                        placementKey = placement.id,
                                        onHoldArmed = onHoldArmed,
                                        onHoldStart = { onHoldStartFolder(folder, placement) },
                                        onHoldEndWithoutDrag = onHoldEndWithoutDrag,
                                        onLongPress = {},
                                        onDragStart = { pos -> onStartDrag(placement, pos) },
                                        onDragMove = onMoveDrag,
                                        onDragEnd = onEndDrag,
                                        onDragCancel = onCancelDrag,
                                        modifier = Modifier.fillMaxSize().alpha(slotAlpha).padding(4.dp)
                                    ) {
                                        FolderTile(
                                            folder = folder,
                                            memberEntries = memberEntries,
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
                        } else if (placement.itemType == PlacementItemType.SHORTCUT.name) {
                            DraggablePlacementBox(
                                enabled = !inMoveMode,
                                placementKey = placement.id,
                                onHoldArmed = onHoldArmed,
                                onHoldStart = { onHoldStartShortcut(placement) },
                                onHoldEndWithoutDrag = onHoldEndWithoutDrag,
                                onLongPress = {},
                                onDragStart = { pos -> onStartDrag(placement, pos) },
                                onDragMove = onMoveDrag,
                                onDragEnd = onEndDrag,
                                onDragCancel = onCancelDrag,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .onGloballyPositioned { onPlacementBoundsChanged(placement.id, it.boundsInWindow()) }
                                    .alpha(slotAlpha)
                            ) {
                                ShortcutIconTile(
                                    placement = placement,
                                    appsRepository = appsRepository,
                                    showLabel = dockShowLabels,
                                    iconSize = iconSize,
                                    isMoveSource = movingPlacement?.id == placement.id,
                                    onClick = {
                                        haptics.tap()
                                        if (inMoveMode) {
                                            onSelectMoveTarget(slot, placement)
                                        } else {
                                            onTapShortcut(placement)
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        } else {
                            val app = appsByKey[
                                AppKey.build(placement.userSerial, placement.packageName, placement.activityName)
                            ]
                            if (app != null) {
                                DraggablePlacementBox(
                                    enabled = !inMoveMode,
                                    placementKey = placement.id,
                                    onHoldArmed = onHoldArmed,
                                    onHoldStart = { onHoldStartApp(app, placement) },
                                    onHoldEndWithoutDrag = onHoldEndWithoutDrag,
                                    onLongPress = {},
                                    onDragStart = { pos -> onStartDrag(placement, pos) },
                                    onDragMove = onMoveDrag,
                                    onDragEnd = onEndDrag,
                                    onDragCancel = onCancelDrag,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .onGloballyPositioned { onPlacementBoundsChanged(placement.id, it.boundsInWindow()) }
                                        .alpha(slotAlpha)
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
    PlacementItemType.SHORTCUT.name -> {
        placement.customLabel?.takeIf { it.isNotBlank() } ?: placement.packageName
    }
    else -> appsByKey[
        AppKey.build(placement.userSerial, placement.packageName, placement.activityName)
    ]?.label ?: "App"
}

private fun HomePlacementEntity.isGroupableItem(): Boolean =
    itemType == PlacementItemType.APP.name || itemType == PlacementItemType.SHORTCUT.name

private fun openSystemClock(context: Context) {
    MinimalSystemActions.openSystemClock(context)
}

private fun openAndroidSettings(context: Context) {
    MinimalSystemActions.openAndroidSettings(context)
}
