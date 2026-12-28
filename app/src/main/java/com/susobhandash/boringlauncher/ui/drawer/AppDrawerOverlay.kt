package com.susobhandash.boringlauncher.ui.drawer

import androidx.compose.ui.platform.LocalConfiguration
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.animate
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.outlined.LabelOff
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.foundation.border
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import com.susobhandash.boringlauncher.core.model.AppCategoryMapper
import com.susobhandash.boringlauncher.core.model.DeviceFormFactor
import com.susobhandash.boringlauncher.core.model.DrawerFolderPreviewGrid
import com.susobhandash.boringlauncher.core.model.DrawerViewMode
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.core.model.LetterSection
import com.susobhandash.boringlauncher.core.model.SurfaceStyle
import com.susobhandash.boringlauncher.data.apps.InstalledAppsRepository
import com.susobhandash.boringlauncher.data.db.AppCategoryEntity
import com.susobhandash.boringlauncher.data.db.AppOverrideEntity
import com.susobhandash.boringlauncher.ui.components.AppIconTile
import com.susobhandash.boringlauncher.ui.home.DraggablePlacementBox
import com.susobhandash.boringlauncher.ui.theme.launcherControlColors
import com.susobhandash.boringlauncher.ui.theme.launcherTextFieldColors
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.ui.theme.FrostedGlassBackdropLayer
import com.susobhandash.boringlauncher.ui.theme.ProvideFrostedSurfaceContrast
import com.susobhandash.boringlauncher.ui.theme.ThemedActionPill
import com.susobhandash.boringlauncher.ui.theme.neonGlowBorder
import com.susobhandash.boringlauncher.ui.theme.nothingDotMatrix
import com.susobhandash.boringlauncher.ui.theme.ThemedLauncherDialog
import com.susobhandash.boringlauncher.ui.theme.adaptiveCardCorner
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics
import kotlin.math.atan2
import kotlin.math.sqrt
import com.susobhandash.boringlauncher.ui.theme.rememberExpressivePressShape
import com.susobhandash.boringlauncher.ui.theme.rememberExpressiveShapeMorph
import com.susobhandash.boringlauncher.ui.theme.rememberFrostedLayerState
import com.susobhandash.boringlauncher.ui.theme.rememberResolvedSurfaceTokensAndBrushes
import com.susobhandash.boringlauncher.ui.theme.rememberSurfaceBrushes
import com.susobhandash.boringlauncher.ui.theme.tactilePressScale
import kotlin.math.roundToInt

enum class DrawerMode {
    ALPHABETICAL,
    CATEGORIES,
    FOLDERS,
    HIDDEN
}

private fun DrawerViewMode.toDrawerMode(): DrawerMode = when (this) {
    DrawerViewMode.ALPHABETICAL -> DrawerMode.ALPHABETICAL
    DrawerViewMode.CATEGORIES -> DrawerMode.CATEGORIES
    DrawerViewMode.FOLDERS -> DrawerMode.FOLDERS
}

private const val OTHER_CATEGORY_KEY = -1L
private const val PRIVATE_SPACE_CATEGORY_KEY = -2L

private data class DrawerCategoryFolder(
    val key: Long,
    val title: String,
    val iconKey: String?,
    val systemKey: String?,
    val category: AppCategoryEntity?,
    val apps: List<InstalledApp>,
    val isPrivateSpace: Boolean = false
)

internal fun resolveDrawerAppColumns(formFactor: DeviceFormFactor): Int = when (formFactor) {
    DeviceFormFactor.TABLET_LANDSCAPE -> 8
    DeviceFormFactor.TABLET -> 6
    DeviceFormFactor.PHONE -> 4
}

internal fun resolveDrawerFolderColumns(
    formFactor: DeviceFormFactor,
    availableWidthDp: Float,
    availableHeightDp: Float
): Int {
    val isLandscape = formFactor.isLandscape || availableWidthDp > availableHeightDp
    if (!formFactor.isTablet) {
        return if (isLandscape && availableWidthDp >= 460f) 3 else 2
    }
    if (!isLandscape) {
        return 3
    }
    return when {
        availableWidthDp >= 900f -> 5
        availableWidthDp >= 660f -> 4
        availableWidthDp >= 460f -> 3
        else -> 2
    }
}

/**
 * Refined swipe-up app drawer:
 * - Default A–Z/# view with right-edge vertical index scroller (tap or scrub) and editorial section dividers
 * - Categorized view with batch Category Organizer and thumb-reachable bottom category bar
 * - Folder view grouping categories into 2-column folders (2×2 or 3×3 preview) that expand full screen
 * - Long-press and drag any app onto Home slots or directly into Home folders
 * - Pull-down at the top of the list smoothly closes the drawer
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerOverlay(
    formFactor: DeviceFormFactor,
    apps: List<InstalledApp>,
    categories: List<AppCategoryEntity>,
    overrides: Map<String, AppOverrideEntity>,
    appsRepository: InstalledAppsRepository,
    preferredViewMode: DrawerViewMode,
    folderPreviewGrid: DrawerFolderPreviewGrid,
    folderPreviewDirectLaunch: Boolean = false,
    lastSelectedCategoryId: Long?,
    showCategoryLabels: Boolean,
    isDraggingOut: Boolean,
    onSelectViewMode: (DrawerViewMode) -> Unit,
    onSelectFolderPreviewGrid: (DrawerFolderPreviewGrid) -> Unit,
    onSetFolderPreviewDirectLaunch: (Boolean) -> Unit = {},
    onSelectCategory: (Long?) -> Unit,
    onToggleCategoryLabels: (Boolean) -> Unit,
    onRequestDefaultHome: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    onHoldStartApp: (InstalledApp, Rect?) -> Unit = { _, _ -> },
    onHoldEndWithoutDrag: () -> Unit = {},
    onStartDragApp: (InstalledApp, Offset) -> Unit,
    onMoveDragApp: (Offset) -> Unit,
    onEndDragApp: (Offset) -> Unit,
    onCancelDragApp: () -> Unit,
    onCreateCategory: (String, String?) -> Unit,
    onUpdateCategory: (Long, String, String?) -> Unit,
    onDeleteCategory: (Long) -> Unit,
    onAssignCategoriesBatch: (Map<String, Long?>) -> Unit,
    onDismiss: () -> Unit,
    openingProgress: Float? = null,
    onOpeningInterrupted: () -> Unit = {}
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val keyboard = LocalSoftwareKeyboardController.current
    BackHandler(enabled = searchQuery.isNotEmpty()) {
        searchQuery = ""; keyboard?.hide()
    }

    val tokens = BoringThemeTokens.surfaces
    val brushes = rememberSurfaceBrushes(tokens)
    val haptics = rememberBoringHaptics()
    val columns = resolveDrawerAppColumns(formFactor)
    var mode by remember { mutableStateOf(preferredViewMode.toDrawerMode()) }

    LaunchedEffect(preferredViewMode) {
        if (mode != DrawerMode.HIDDEN) {
            val target = preferredViewMode.toDrawerMode()
            if (mode != target) mode = target
        }
    }

    val hasPrivateSpace by appsRepository.hasPrivateSpace.collectAsStateWithLifecycle()
    val isPrivateSpaceLocked by appsRepository.isPrivateSpaceLocked.collectAsStateWithLifecycle()
    val requiresDefaultHomeForPrivateSpace by appsRepository.requiresDefaultHomeForPrivateSpace.collectAsStateWithLifecycle()

    val visibleApps = remember(apps, overrides) {
        apps.filter { overrides[it.appKey]?.isHidden != true }
    }
    val regularVisibleApps = remember(visibleApps) {
        visibleApps.filter { !it.isPrivateProfile }
    }
    val privateVisibleApps = remember(visibleApps) {
        visibleApps.filter { it.isPrivateProfile }
    }
    val hiddenApps = remember(apps, overrides) {
        apps.filter { overrides[it.appKey]?.isHidden == true }
    }

    val searchResults = remember(regularVisibleApps, overrides, searchQuery) {
        val query = searchQuery.trim()
        if (query.isEmpty()) emptyList() else regularVisibleApps.filter {
            it.label.contains(query, ignoreCase = true) ||
                overrides[it.appKey]?.customLabel?.contains(query, ignoreCase = true) == true
        }.sortedBy { (overrides[it.appKey]?.customLabel ?: it.label).lowercase() }
    }
    val categoryScrollStates = rememberSaveableStateHolder()
    var showCategoryMenu by remember { mutableStateOf(false) }
    val letterSections = remember(regularVisibleApps) {
        AppCategoryMapper.groupAlphabetically(regularVisibleApps)
    }

    var selectedCategoryId by remember { mutableStateOf(lastSelectedCategoryId) }
    var showUncategorized by remember { mutableStateOf(lastSelectedCategoryId == null) }
    var showPrivateSpaceTab by remember { mutableStateOf(false) }
    val hasPrivateSpaceEntry = hasPrivateSpace || privateVisibleApps.isNotEmpty() || requiresDefaultHomeForPrivateSpace

    LaunchedEffect(hasPrivateSpaceEntry) {
        if (!hasPrivateSpaceEntry && showPrivateSpaceTab) {
            showPrivateSpaceTab = false
        }
    }

    LaunchedEffect(categories, lastSelectedCategoryId) {
        if (selectedCategoryId != null && categories.none { it.id == selectedCategoryId }) {
            selectedCategoryId = lastSelectedCategoryId?.takeIf { id -> categories.any { it.id == id } }
                ?: categories.firstOrNull()?.id
        } else if (selectedCategoryId == null && !showUncategorized && !showPrivateSpaceTab && categories.isNotEmpty()) {
            selectedCategoryId = lastSelectedCategoryId?.takeIf { id -> categories.any { it.id == id } }
                ?: categories.first().id
        }
    }

    var showCreateCategoryDialog by remember { mutableStateOf(false) }
    var showOrganizerSheet by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<AppCategoryEntity?>(null) }
    var deletingCategoryConfirm by remember { mutableStateOf<AppCategoryEntity?>(null) }
    var showFoldersMenu by remember { mutableStateOf(false) }
    var showOpenFolderMenu by remember { mutableStateOf(false) }

    val folderGroups = remember(
        categories,
        regularVisibleApps,
        privateVisibleApps,
        overrides,
        hasPrivateSpaceEntry,
        isPrivateSpaceLocked,
        requiresDefaultHomeForPrivateSpace
    ) {
        val grouped = categories.mapNotNull { category ->
            val catApps = regularVisibleApps
                .filter { overrides[it.appKey]?.categoryId == category.id }
                .sortedBy { (overrides[it.appKey]?.customLabel ?: it.label).lowercase() }
            if (catApps.isEmpty()) null
            else DrawerCategoryFolder(
                key = category.id,
                title = category.name,
                iconKey = category.iconKey,
                systemKey = category.systemKey,
                category = category,
                apps = catApps
            )
        }
        val otherApps = regularVisibleApps
            .filter { overrides[it.appKey]?.categoryId == null }
            .sortedBy { (overrides[it.appKey]?.customLabel ?: it.label).lowercase() }
        val baseGroups = if (otherApps.isNotEmpty()) {
            grouped + DrawerCategoryFolder(
                key = OTHER_CATEGORY_KEY,
                title = "Other",
                iconKey = null,
                systemKey = "other",
                category = null,
                apps = otherApps
            )
        } else {
            grouped
        }
        if (hasPrivateSpaceEntry) {
            val privateSorted = if (isPrivateSpaceLocked || requiresDefaultHomeForPrivateSpace) {
                emptyList()
            } else {
                privateVisibleApps.sortedBy { (overrides[it.appKey]?.customLabel ?: it.label).lowercase() }
            }
            baseGroups + DrawerCategoryFolder(
                key = PRIVATE_SPACE_CATEGORY_KEY,
                title = "Private Space",
                iconKey = "security",
                systemKey = "private_space",
                category = null,
                apps = privateSorted,
                isPrivateSpace = true
            )
        } else {
            baseGroups
        }
    }

    var openedFolderKey by rememberSaveable { mutableStateOf<Long?>(null) }
    var closingFolderKey by remember { mutableStateOf<Long?>(null) }
    val folderCardBounds = remember { mutableStateMapOf<Long, Rect>() }
    val folderOpenProgress = remember { androidx.compose.animation.core.Animatable(0f) }
    var folderDragProgress by remember { mutableStateOf<Float?>(null) }
    var folderTransitionJob by remember { mutableStateOf<Job?>(null) }
    var drawerContentBounds by remember { mutableStateOf<Rect?>(null) }

    LaunchedEffect(mode, searchQuery) {
        if (mode != DrawerMode.FOLDERS || searchQuery.isNotEmpty()) {
            openedFolderKey = null
            closingFolderKey = null
            folderDragProgress = null
        }
    }

    LaunchedEffect(folderGroups, openedFolderKey) {
        val activeKey = openedFolderKey
        if (activeKey != null && folderGroups.none { it.key == activeKey }) {
            openedFolderKey = null
            closingFolderKey = null
            folderDragProgress = null
        }
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var scrubbingIndex by remember { mutableStateOf<Int?>(null) }

    val activeLetterIndex by remember(letterSections) {
        derivedStateOf {
            scrubbingIndex ?: listState.firstVisibleItemIndex.coerceIn(
                0,
                (letterSections.size - 1).coerceAtLeast(0)
            )
        }
    }

    LaunchedEffect(listState, letterSections) {
        var lastScrolledSection = -1
        snapshotFlow {
            val scrolling = scrubbingIndex == null && listState.isScrollInProgress
            listState.firstVisibleItemIndex to scrolling
        }.collect { (sectionIdx, scrolling) ->
            if (!scrolling) {
                lastScrolledSection = sectionIdx
            } else if (sectionIdx != lastScrolledSection && letterSections.size > 1) {
                if (lastScrolledSection >= 0) {
                    haptics.dragTick()
                }
                lastScrolledSection = sectionIdx
            }
        }
    }

    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 96.dp.toPx() }
    var pullDownPx by remember { mutableFloatStateOf(0f) }

    val motionScope = rememberCoroutineScope()
    val reducedEffects = BoringThemeTokens.reducedEffects
    val currentDismiss by rememberUpdatedState(onDismiss)
    val heightPx = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    val externalProgress by rememberUpdatedState(openingProgress)
    val interruptOpening by rememberUpdatedState(onOpeningInterrupted)
    val animatedPullPx = openingProgress?.let { (1f - it) * heightPx } ?: pullDownPx
    fun takeControl() {
        externalProgress?.let {
            pullDownPx = (1f - it) * heightPx
            interruptOpening()
        }
    }

    fun settleDrawer(close: Boolean) {
        takeControl()
        settleJob?.cancel()
        settleJob = motionScope.launch {
            val target = if (close) heightPx else 0f
            if (reducedEffects) pullDownPx = target
            else animate(pullDownPx, target, animationSpec = spring(dampingRatio = 1f, stiffness = Spring.StiffnessMedium)) { value, _ ->
                pullDownPx = value
            }
            if (close) currentDismiss()
        }
    }
    fun openFolder(key: Long) {
        folderTransitionJob?.cancel()
        folderDragProgress = null
        closingFolderKey = null
        openedFolderKey = key
    }

    fun closeFolder() {
        val key = openedFolderKey ?: return
        closingFolderKey = key
        openedFolderKey = null
        folderTransitionJob?.cancel()
        folderTransitionJob = motionScope.launch {
            folderDragProgress?.let { folderOpenProgress.snapTo(it); folderDragProgress = null }
            if (reducedEffects) folderOpenProgress.snapTo(0f)
            else folderOpenProgress.animateTo(
                targetValue = 0f,
                animationSpec = if (tokens.style == SurfaceStyle.MATERIAL) {
                    tween(durationMillis = 120)
                } else {
                    spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMedium)
                }
            )
            closingFolderKey = null
        }
    }

    LaunchedEffect(openedFolderKey) {
        val key = openedFolderKey ?: return@LaunchedEffect
        folderTransitionJob?.cancel()
        folderTransitionJob = motionScope.launch {
            folderOpenProgress.snapTo(0f)
            if (reducedEffects) folderOpenProgress.snapTo(1f)
            else folderOpenProgress.animateTo(
                targetValue = 1f,
                animationSpec = if (tokens.style == SurfaceStyle.MATERIAL) {
                    tween(durationMillis = 160)
                } else {
                    spring(
                        dampingRatio = if (tokens.style == SurfaceStyle.FLUID_EXPRESSIVE) 0.62f else 0.80f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                }
            )
        }
    }

    val activeDisplayFolderKey = openedFolderKey ?: closingFolderKey
    val displayedOpenFolder = remember(folderGroups, activeDisplayFolderKey) {
        activeDisplayFolderKey?.let { key -> folderGroups.firstOrNull { it.key == key } }
    }

    PredictiveBackHandler(
        enabled = openedFolderKey != null && searchQuery.isEmpty() && !showOrganizerSheet &&
            !showCreateCategoryDialog && editingCategory == null && deletingCategoryConfirm == null &&
            !showCategoryMenu && !showFoldersMenu && !showOpenFolderMenu
    ) { events ->
        folderTransitionJob?.cancel()
        folderOpenProgress.stop()
        val start = folderOpenProgress.value
        try {
            events.collect { event -> folderOpenProgress.snapTo(start * (1f - event.progress)) }
            closeFolder()
        } catch (cancelled: CancellationException) {
            folderTransitionJob = motionScope.launch {
                if (reducedEffects) folderOpenProgress.snapTo(1f)
                else folderOpenProgress.animateTo(1f, spring(dampingRatio = 1f, stiffness = Spring.StiffnessMedium))
            }
            throw cancelled
        }
    }

    PredictiveBackHandler(enabled = openedFolderKey == null && searchQuery.isEmpty() && !showOrganizerSheet &&
        !showCreateCategoryDialog && editingCategory == null && deletingCategoryConfirm == null &&
        !showCategoryMenu && !showFoldersMenu && !showOpenFolderMenu) { events ->
        takeControl()
        settleJob?.cancel()
        keyboard?.hide()
        val start = pullDownPx
        try {
            events.collect { event -> pullDownPx = start + (heightPx - start) * event.progress }
            settleDrawer(close = true)
        } catch (cancelled: CancellationException) {
            settleDrawer(close = false)
            throw cancelled
        }
    }
    val pullToDismissConnection = remember(dismissThresholdPx, heightPx, reducedEffects) { object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.UserInput) return Offset.Zero
            takeControl()
            settleJob?.cancel()
            if (pullDownPx > 0f && available.y < 0f) {
                val consumed = available.y.coerceAtLeast(-pullDownPx)
                pullDownPx = (pullDownPx + consumed).coerceAtLeast(0f)
                return Offset(0f, consumed)
            }
            return Offset.Zero
        }
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (source == NestedScrollSource.UserInput && available.y > 0f) {
                takeControl()
                settleJob?.cancel()
                pullDownPx = (pullDownPx + available.y * 0.7f).coerceAtMost(dismissThresholdPx * 2.2f)
                return Offset(0f, available.y)
            }
            return Offset.Zero
        }
        override suspend fun onPreFling(available: Velocity): Velocity {
            if (pullDownPx <= 0f) return Velocity.Zero
            settleDrawer(pullDownPx >= dismissThresholdPx || (pullDownPx > 24f && available.y > 900f))
            return available
        }
    }

    }
    val pullAlpha = (1f - (animatedPullPx / (dismissThresholdPx * 2.5f))).coerceIn(0.6f, 1f)
    val drawerVisualAlpha = if (isDraggingOut) 0f else pullAlpha
    val drawerTopCorner = when (tokens.style) {
        SurfaceStyle.MATERIAL -> 18.dp
        SurfaceStyle.FLUID_EXPRESSIVE -> 34.dp
        else -> 30.dp
    }
    val drawerShape = RoundedCornerShape(topStart = drawerTopCorner, topEnd = drawerTopCorner)

    val activeCategoryAppCount = remember(
        regularVisibleApps,
        privateVisibleApps,
        overrides,
        selectedCategoryId,
        showUncategorized,
        showPrivateSpaceTab,
        isPrivateSpaceLocked,
        requiresDefaultHomeForPrivateSpace
    ) {
        when {
            showPrivateSpaceTab -> if (isPrivateSpaceLocked || requiresDefaultHomeForPrivateSpace) 0 else privateVisibleApps.size
            showUncategorized -> regularVisibleApps.count { overrides[it.appKey]?.categoryId == null }
            else -> regularVisibleApps.count { overrides[it.appKey]?.categoryId == selectedCategoryId }
        }
    }
    val activeCategoryRows = if (activeCategoryAppCount == 0) 1 else (activeCategoryAppCount + columns - 1) / columns

    val outerInsets = WindowInsets.statusBars
        .union(WindowInsets.displayCutout)
        .union(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
    val bottomClearanceInsets = WindowInsets.navigationBars
        .union(WindowInsets.ime)
        .only(WindowInsetsSides.Bottom)
    val bottomNavInsetDp = with(density) {
        WindowInsets.navigationBars.getBottom(this).toDp()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(outerInsets),
        contentAlignment = Alignment.BottomCenter
    ) {
        val maxViewportHeight = maxHeight
        val isCategoriesMode = mode == DrawerMode.CATEGORIES && searchQuery.isEmpty()
        val targetSheetHeight = if (isCategoriesMode) {
            val chromeHeight = 254.dp + bottomNavInsetDp // DrawerTopHeader + category title row + bottom category bar + nav clearance
            val drawerRowHeightDp = (112f + (BoringThemeTokens.visuals.drawerIconScale - 1f).coerceAtLeast(0f) * 28f).roundToInt()
            val gridHeight = if (activeCategoryAppCount == 0) {
                if (showPrivateSpaceTab) 186.dp else 136.dp
            } else {
                (activeCategoryRows * drawerRowHeightDp).dp + if (showPrivateSpaceTab) 84.dp else 20.dp
            }
            (chromeHeight + gridHeight).coerceIn(minOf(280.dp + bottomNavInsetDp, maxViewportHeight * 0.94f), maxViewportHeight * 0.94f)
        } else {
            maxViewportHeight
        }
        val animatedSheetHeight by animateDpAsState(
            targetValue = targetSheetHeight,
            animationSpec = if (reducedEffects) tween(durationMillis = 0) else when (tokens.style) {
                SurfaceStyle.MATERIAL -> tween(durationMillis = 160)
                SurfaceStyle.FLUID_EXPRESSIVE -> spring(
                    dampingRatio = 0.56f,
                    stiffness = Spring.StiffnessMediumLow
                )
                else -> spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            },
            label = "drawerSheetHeight"
        )

        // Tap open blurred area above adaptive Categories sheet to dismiss drawer
        if (isCategoriesMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { settleDrawer(close = true) }
                    )
            )
        }

        val isFrosted = tokens.style == SurfaceStyle.FROSTED
        val drawerFrostedState = if (isFrosted) rememberFrostedLayerState(hasLiveWindowBlur = true) else null
        val (_, drawerBrushes) = rememberResolvedSurfaceTokensAndBrushes(drawerFrostedState)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isCategoriesMode) animatedSheetHeight else maxViewportHeight)
                .offset { IntOffset(0, animatedPullPx.roundToInt()) }
                .alpha(drawerVisualAlpha)
                .neonGlowBorder(drawerShape, glowRadius = 14.dp, strokeWidth = 1.5.dp)
                .clip(drawerShape)
                .nestedScroll(pullToDismissConnection)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            if (drawerFrostedState != null) {
                FrostedGlassBackdropLayer(
                    modifier = Modifier.matchParentSize(),
                    hasLiveWindowBlur = true,
                    state = drawerFrostedState
                )
            }
            Surface(
                color = Color.Transparent,
                shape = drawerShape,
                border = BorderStroke(if (isFrosted) 0.85.dp else 1.dp, drawerBrushes.cardBorder),
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isFrosted || tokens.style == SurfaceStyle.NEON || tokens.style == SurfaceStyle.NOTHING) drawerBrushes.cardFill
                        else androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.surfaceContainerLow)
                    )
                    .nothingDotMatrix(enabled = true)
            ) {
            ProvideFrostedSurfaceContrast(drawerFrostedState?.plan ?: BoringThemeTokens.frostedGlobalPlan) {
            val tokens = BoringThemeTokens.surfaces
            val brushes = rememberSurfaceBrushes(tokens)
            val openFolderProgress = if (displayedOpenFolder != null) {
                (folderDragProgress ?: folderOpenProgress.value).coerceIn(0f, 1f)
            } else {
                0f
            }
            val baseDrawerAlpha = if (displayedOpenFolder != null) {
                (1f - (openFolderProgress / 0.55f).coerceIn(0f, 1f))
            } else {
                1f
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { drawerContentBounds = it.boundsInWindow() },
                contentAlignment = Alignment.TopCenter
            ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .windowInsetsPadding(bottomClearanceInsets)
                    .widthIn(max = if (formFactor.isTablet) 1040.dp else 560.dp)
                    .fillMaxWidth()
                    .padding(horizontal = if (formFactor.isTablet) 28.dp else 16.dp)
                    .graphicsLayer { alpha = baseDrawerAlpha }
            ) {
                DrawerTopHeader(
                    mode = mode,
                    hiddenCount = hiddenApps.size,
                    onSelectMode = { nextMode ->
                        if (nextMode != mode) haptics.segmentTick()
                        mode = nextMode
                        when (nextMode) {
                            DrawerMode.ALPHABETICAL -> onSelectViewMode(DrawerViewMode.ALPHABETICAL)
                            DrawerMode.CATEGORIES -> onSelectViewMode(DrawerViewMode.CATEGORIES)
                            DrawerMode.FOLDERS -> onSelectViewMode(DrawerViewMode.FOLDERS)
                            DrawerMode.HIDDEN -> Unit
                        }
                    },
                    onReturnFromHidden = { preferredViewMode.toDrawerMode() },
                    onPullDownDelta = { delta ->
                        pullDownPx = (pullDownPx + delta * 0.7f).coerceIn(0f, dismissThresholdPx * 2.2f)
                    },
                    onPullRelease = {
                        settleDrawer(close = pullDownPx >= dismissThresholdPx)
                    }
                )

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (searchQuery.isNotEmpty()) {
                        if (searchResults.isEmpty()) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No apps found", color = tokens.mutedOnOverlay)
                            }
                        } else {
                            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 12.dp)) {
                                items(searchResults, key = { it.appKey }) { app ->
                                    var rowBounds by remember { mutableStateOf<Rect?>(null) }
                                    DraggablePlacementBox(
                                        enabled = true,
                                        placementKey = "search_${app.appKey}",
                                        onHoldStart = {
                                            keyboard?.hide()
                                            onHoldStartApp(app, rowBounds)
                                        },
                                        onHoldEndWithoutDrag = onHoldEndWithoutDrag,
                                        onLongPress = {},
                                        onDragStart = { pos ->
                                            keyboard?.hide()
                                            onStartDragApp(app, pos)
                                        },
                                        onDragMove = onMoveDragApp,
                                        onDragEnd = onEndDragApp,
                                        onDragCancel = onCancelDragApp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onGloballyPositioned { rowBounds = it.boundsInWindow() }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { keyboard?.hide(); onLaunchApp(app) }
                                                .padding(vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AppIconTile(
                                                app = app,
                                                appsRepository = appsRepository,
                                                override = overrides[app.appKey],
                                                showLabel = false,
                                                enableLongPress = false,
                                                useDrawerIconPack = true,
                                                onClick = { keyboard?.hide(); onLaunchApp(app) },
                                                onLongPress = {},
                                                modifier = Modifier.width(64.dp)
                                            )
                                            Text(
                                                overrides[app.appKey]?.customLabel ?: app.label,
                                                color = tokens.contentOnOverlay,
                                                style = MaterialTheme.typography.bodyLarge,
                                                modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else AnimatedContent(
                        targetState = mode,
                        transitionSpec = {
                            fadeIn(tween(180)) togetherWith fadeOut(tween(130))
                        },
                        label = "drawerModeContent"
                    ) { activeMode ->
                        when (activeMode) {
                        DrawerMode.ALPHABETICAL -> {
                            Box(modifier = Modifier.fillMaxSize()) {
                                LazyColumn(
                                    state = listState,
                                    contentPadding = PaddingValues(
                                        top = 6.dp,
                                        bottom = 20.dp,
                                        end = if (letterSections.isNotEmpty()) 36.dp else 0.dp
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(letterSections.size, key = { letterSections[it].letter }) { sectionIndex ->
                                        val section = letterSections[sectionIndex]
                                        val isSectionActive = sectionIndex == activeLetterIndex
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = section.letter.toString(),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (isSectionActive) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    tokens.contentOnOverlay.copy(alpha = 0.88f)
                                                },
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                            AppRowsGrid(
                                                apps = section.apps,
                                                columns = columns,
                                                overrides = overrides,
                                                appsRepository = appsRepository,
                                                canDragToHome = true,
                                                onLaunchApp = onLaunchApp,
                                                onLongPressApp = onLongPressApp,
                                                onHoldStartApp = onHoldStartApp,
                                                onHoldEndWithoutDrag = onHoldEndWithoutDrag,
                                                onStartDragApp = onStartDragApp,
                                                onMoveDragApp = onMoveDragApp,
                                                onEndDragApp = onEndDragApp,
                                                onCancelDragApp = onCancelDragApp
                                            )
                                        }
                                    }

                                    if (hasPrivateSpace || privateVisibleApps.isNotEmpty() || requiresDefaultHomeForPrivateSpace) {
                                        item(key = "private_space_footer") {
                                            PrivateSpaceDrawerSection(
                                                apps = privateVisibleApps,
                                                columns = columns,
                                                isLocked = isPrivateSpaceLocked,
                                                requiresDefaultHome = requiresDefaultHomeForPrivateSpace,
                                                overrides = overrides,
                                                appsRepository = appsRepository,
                                                onToggleLock = {
                                                    haptics.confirm()
                                                    appsRepository.togglePrivateSpaceLock()
                                                },
                                                onRequestDefaultHome = onRequestDefaultHome,
                                                onLaunchApp = onLaunchApp,
                                                onLongPressApp = onLongPressApp
                                            )
                                        }
                                    }
                                }

                                if (letterSections.isNotEmpty()) {
                                    DrawerIndexScrollerRail(
                                        sections = letterSections,
                                        activeIndex = activeLetterIndex,
                                        scrubbingIndex = scrubbingIndex,
                                        onScrubIndex = { idx ->
                                            scrubbingIndex = idx
                                            if (idx != null) {
                                                scope.launch { listState.scrollToItem(idx) }
                                            }
                                        },
                                        onTapIndex = { idx ->
                                            scrubbingIndex = null
                                            scope.launch { listState.animateScrollToItem(idx) }
                                        },
                                        modifier = Modifier.align(Alignment.CenterEnd)
                                    )
                                }
                            }
                        }

                        DrawerMode.CATEGORIES -> {
                            val hasUncategorized = remember(regularVisibleApps, overrides) {
                                regularVisibleApps.any { overrides[it.appKey]?.categoryId == null }
                            }
                            val tabKeys = remember(categories, hasUncategorized, hasPrivateSpaceEntry) {
                                categories.map { it.id } +
                                    (if (hasUncategorized) listOf(OTHER_CATEGORY_KEY) else emptyList()) +
                                    (if (hasPrivateSpaceEntry) listOf(PRIVATE_SPACE_CATEGORY_KEY) else emptyList())
                            }
                            val activeTabKey = when {
                                showPrivateSpaceTab && hasPrivateSpaceEntry -> PRIVATE_SPACE_CATEGORY_KEY
                                showUncategorized -> OTHER_CATEGORY_KEY
                                else -> selectedCategoryId ?: categories.firstOrNull()?.id ?: OTHER_CATEGORY_KEY
                            }
                            val activeTabIndex = tabKeys.indexOf(activeTabKey).coerceAtLeast(0)
                            val catPagerState = rememberPagerState(
                                initialPage = activeTabIndex,
                                pageCount = { tabKeys.size.coerceAtLeast(1) }
                            )

                            LaunchedEffect(activeTabIndex, tabKeys) {
                                if (tabKeys.isNotEmpty() && catPagerState.currentPage != activeTabIndex) {
                                    catPagerState.animateScrollToPage(activeTabIndex)
                                }
                            }
                            LaunchedEffect(catPagerState.settledPage, tabKeys) {
                                val settledKey = tabKeys.getOrNull(catPagerState.settledPage) ?: return@LaunchedEffect
                                when (settledKey) {
                                    PRIVATE_SPACE_CATEGORY_KEY -> {
                                        if (!showPrivateSpaceTab) {
                                            haptics.tick()
                                            showPrivateSpaceTab = true
                                            showUncategorized = false
                                        }
                                    }
                                    OTHER_CATEGORY_KEY -> {
                                        if (!showUncategorized || showPrivateSpaceTab) {
                                            haptics.tick()
                                            showPrivateSpaceTab = false
                                            showUncategorized = true
                                            selectedCategoryId = null
                                            onSelectCategory(null)
                                        }
                                    }
                                    else -> {
                                        if (showPrivateSpaceTab || showUncategorized || selectedCategoryId != settledKey) {
                                            haptics.tick()
                                            showPrivateSpaceTab = false
                                            showUncategorized = false
                                            selectedCategoryId = settledKey
                                            onSelectCategory(settledKey)
                                        }
                                    }
                                }
                            }

                            val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }
                            val currentPageCount = remember(
                                regularVisibleApps,
                                privateVisibleApps,
                                overrides,
                                selectedCategoryId,
                                showUncategorized,
                                showPrivateSpaceTab,
                                isPrivateSpaceLocked,
                                requiresDefaultHomeForPrivateSpace
                            ) {
                                when {
                                    showPrivateSpaceTab -> if (isPrivateSpaceLocked || requiresDefaultHomeForPrivateSpace) 0 else privateVisibleApps.size
                                    showUncategorized -> regularVisibleApps.count { overrides[it.appKey]?.categoryId == null }
                                    else -> regularVisibleApps.count { overrides[it.appKey]?.categoryId == selectedCategoryId }
                                }
                            }

                            Column(modifier = Modifier.fillMaxSize()) {
                                // Quick header with category glyph, count & Edit/Delete/Organize actions
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp, bottom = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        ) {
                                            Icon(
                                                imageVector = when {
                                                    showPrivateSpaceTab -> if (isPrivateSpaceLocked) Icons.Outlined.Lock else Icons.Outlined.Shield
                                                    showUncategorized -> CategoryGlyphs.resolve(null, null, "other")
                                                    else -> CategoryGlyphs.resolve(
                                                        selectedCategory?.iconKey,
                                                        selectedCategory?.systemKey,
                                                        selectedCategory?.name.orEmpty()
                                                    )
                                                },
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .padding(7.dp)
                                                    .size(18.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = when {
                                                    showPrivateSpaceTab -> "Private Space"
                                                    showUncategorized -> "Other"
                                                    else -> selectedCategory?.name.orEmpty()
                                                },
                                                style = MaterialTheme.typography.titleMedium,
                                                color = tokens.contentOnOverlay,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = when {
                                                    showPrivateSpaceTab && requiresDefaultHomeForPrivateSpace -> "Default Home required"
                                                    showPrivateSpaceTab && isPrivateSpaceLocked -> "Locked"
                                                    else -> "$currentPageCount app${if (currentPageCount == 1) "" else "s"}"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = tokens.mutedOnOverlay
                                            )
                                        }
                                    }

                                    val controls = launcherControlColors()
                                    val menuInteraction = remember { MutableInteractionSource() }
                                    val menuTriggerShape = rememberExpressivePressShape(
                                        interactionSource = menuInteraction,
                                        restingCorner = if (tokens.style == SurfaceStyle.MATERIAL) 12.dp else 16.dp,
                                        pressedCorner = 10.dp,
                                        flatCorner = 12.dp
                                    )
                                    val menuCorner = adaptiveCardCorner(22.dp)
                                    val menuContainer = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.985f)

                                    Box {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .semantics(mergeDescendants = true) {
                                                    contentDescription = "Category options"
                                                }
                                                .clickable(
                                                    interactionSource = menuInteraction,
                                                    indication = null,
                                                    onClick = {
                                                        haptics.tap()
                                                        showCategoryMenu = true
                                                    }
                                                )
                                        ) {
                                            Surface(
                                                shape = menuTriggerShape,
                                                color = if (showCategoryMenu) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    controls.inactive
                                                },
                                                border = BorderStroke(
                                                    width = 1.dp,
                                                    color = if (showCategoryMenu) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        controls.border
                                                    }
                                                ),
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .tactilePressScale(menuInteraction, pressedScale = 0.92f)
                                                    .clip(menuTriggerShape)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.MoreHoriz,
                                                        contentDescription = null,
                                                        tint = if (showCategoryMenu) {
                                                            MaterialTheme.colorScheme.onPrimary
                                                        } else {
                                                            controls.onInactive
                                                        },
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = showCategoryMenu,
                                            onDismissRequest = { showCategoryMenu = false },
                                            shape = RoundedCornerShape(menuCorner),
                                            containerColor = menuContainer,
                                            border = BorderStroke(1.dp, controls.border),
                                            shadowElevation = 6.dp
                                        ) {
                                            val itemShape = RoundedCornerShape(if (tokens.style == SurfaceStyle.MATERIAL) 10.dp else 14.dp)
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = "Organize apps",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = controls.onInactive,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Tune,
                                                        contentDescription = null,
                                                        tint = controls.secondary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                },
                                                onClick = {
                                                    showCategoryMenu = false
                                                    showOrganizerSheet = true
                                                },
                                                modifier = Modifier
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                                    .clip(itemShape)
                                            )
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = if (showCategoryLabels) "Hide category names" else "Show category names",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = controls.onInactive,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = if (showCategoryLabels) {
                                                            Icons.AutoMirrored.Outlined.LabelOff
                                                        } else {
                                                            Icons.AutoMirrored.Outlined.Label
                                                        },
                                                        contentDescription = null,
                                                        tint = controls.secondary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                },
                                                onClick = {
                                                    showCategoryMenu = false
                                                    onToggleCategoryLabels(!showCategoryLabels)
                                                },
                                                modifier = Modifier
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                                    .clip(itemShape)
                                            )
                                            if (!showUncategorized && !showPrivateSpaceTab && selectedCategory != null) {
                                                HorizontalDivider(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                                    color = controls.border.copy(alpha = 0.55f)
                                                )
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = "Edit category",
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = controls.onInactive,
                                                            fontWeight = FontWeight.Medium
                                                        )
                                                    },
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Edit,
                                                            contentDescription = null,
                                                            tint = controls.secondary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    },
                                                    onClick = {
                                                        showCategoryMenu = false
                                                        editingCategory = selectedCategory
                                                    },
                                                    modifier = Modifier
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                        .clip(itemShape)
                                                )
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = "Delete category",
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = MaterialTheme.colorScheme.error,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    },
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Delete,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.error,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    },
                                                    onClick = {
                                                        showCategoryMenu = false
                                                        deletingCategoryConfirm = selectedCategory
                                                    },
                                                    modifier = Modifier
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                        .clip(itemShape)
                                                )
                                            }
                                        }
                                    }
                                }

                                HorizontalPager(
                                    state = catPagerState,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                ) { pageIdx ->
                                    val pageKey = tabKeys.getOrNull(pageIdx) ?: OTHER_CATEGORY_KEY
                                    categoryScrollStates.SaveableStateProvider(key = pageKey) {
                                    if (pageKey == PRIVATE_SPACE_CATEGORY_KEY) {
                                        LazyColumn(
                                            contentPadding = PaddingValues(vertical = 8.dp),
                                            verticalArrangement = Arrangement.Bottom,
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            item {
                                                PrivateSpaceDrawerSection(
                                                    apps = privateVisibleApps,
                                                    columns = columns,
                                                    isLocked = isPrivateSpaceLocked,
                                                    requiresDefaultHome = requiresDefaultHomeForPrivateSpace,
                                                    overrides = overrides,
                                                    appsRepository = appsRepository,
                                                    onToggleLock = {
                                                        haptics.confirm()
                                                        appsRepository.togglePrivateSpaceLock()
                                                    },
                                                    onRequestDefaultHome = onRequestDefaultHome,
                                                    onLaunchApp = onLaunchApp,
                                                    onLongPressApp = onLongPressApp
                                                )
                                            }
                                        }
                                    } else {
                                    val pageApps = remember(regularVisibleApps, overrides, pageKey) {
                                        if (pageKey == OTHER_CATEGORY_KEY) {
                                            regularVisibleApps.filter { overrides[it.appKey]?.categoryId == null }
                                        } else {
                                            regularVisibleApps.filter { overrides[it.appKey]?.categoryId == pageKey }
                                        }
                                    }
                                    if (pageApps.isEmpty()) {
                                        EmptyPullableMessage(
                                            text = "No apps in this category yet.",
                                            actionLabel = if (categories.isNotEmpty()) "Assign Apps" else null,
                                            onAction = if (categories.isNotEmpty()) {
                                                { showOrganizerSheet = true }
                                            } else null,
                                            onPullDownDelta = { delta ->
                                                pullDownPx = (pullDownPx + delta * 0.7f)
                                                    .coerceIn(0f, dismissThresholdPx * 2.2f)
                                            },
                                            onPullRelease = {
                                                settleDrawer(close = pullDownPx >= dismissThresholdPx)
                                            }
                                        )
                                    } else {
                                        LazyColumn(
                                            contentPadding = PaddingValues(vertical = 8.dp),
                                            verticalArrangement = Arrangement.Bottom,
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            item {
                                                AppRowsGrid(
                                                    apps = pageApps,
                                                    columns = columns,
                                                    overrides = overrides,
                                                    appsRepository = appsRepository,
                                                    canDragToHome = true,
                                                    onLaunchApp = onLaunchApp,
                                                    onLongPressApp = onLongPressApp,
                                                    onHoldStartApp = onHoldStartApp,
                                                    onHoldEndWithoutDrag = onHoldEndWithoutDrag,
                                                    onStartDragApp = onStartDragApp,
                                                    onMoveDragApp = onMoveDragApp,
                                                    onEndDragApp = onEndDragApp,
                                                    onCancelDragApp = onCancelDragApp
                                                )
                                            }
                                        }
                                    }
                                    }
                                    }
                                }
                            }
                        }

                        DrawerMode.FOLDERS -> {
                            DrawerFoldersView(
                                formFactor = formFactor,
                                folderGroups = folderGroups,
                                folderPreviewGrid = folderPreviewGrid,
                                folderPreviewDirectLaunch = folderPreviewDirectLaunch,
                                isPrivateSpaceLocked = isPrivateSpaceLocked,
                                requiresDefaultHomeForPrivateSpace = requiresDefaultHomeForPrivateSpace,
                                overrides = overrides,
                                appsRepository = appsRepository,
                                showMenu = showFoldersMenu,
                                onToggleMenu = { showFoldersMenu = it },
                                onSelectPreviewGrid = { grid ->
                                    haptics.segmentTick()
                                    onSelectFolderPreviewGrid(grid)
                                },
                                onTogglePreviewDirectLaunch = { enabled ->
                                    haptics.segmentTick()
                                    onSetFolderPreviewDirectLaunch(enabled)
                                },
                                onTogglePrivateSpaceLock = {
                                    haptics.confirm()
                                    appsRepository.togglePrivateSpaceLock()
                                },
                                onRequestDefaultHome = onRequestDefaultHome,
                                onLaunchApp = onLaunchApp,
                                onOpenFolder = { folder ->
                                    haptics.tap()
                                    openFolder(folder.key)
                                },
                                onBoundsChanged = { key, bounds -> folderCardBounds[key] = bounds },
                                onOpenOrganizer = { catId ->
                                    if (catId != null && catId >= 0L) selectedCategoryId = catId
                                    showOrganizerSheet = true
                                },
                                onNewCategory = { showCreateCategoryDialog = true },
                                onEditCategory = { editingCategory = it },
                                onDeleteCategory = { deletingCategoryConfirm = it },
                                onPullDownDelta = { delta ->
                                    pullDownPx = (pullDownPx + delta * 0.7f).coerceIn(0f, dismissThresholdPx * 2.2f)
                                },
                                onPullRelease = {
                                    settleDrawer(close = pullDownPx >= dismissThresholdPx)
                                }
                            )
                        }

                        DrawerMode.HIDDEN -> {
                            if (hiddenApps.isEmpty()) {
                                EmptyPullableMessage(
                                    text = "No hidden apps.\nLong-press any app to hide it from the drawer.",
                                    onPullDownDelta = { delta ->
                                        pullDownPx = (pullDownPx + delta * 0.7f)
                                            .coerceIn(0f, dismissThresholdPx * 2.2f)
                                    },
                                    onPullRelease = {
                                        settleDrawer(close = pullDownPx >= dismissThresholdPx)
                                    }
                                )
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(vertical = 12.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    item {
                                        AppRowsGrid(
                                            apps = hiddenApps,
                                            columns = columns,
                                            overrides = overrides,
                                            appsRepository = appsRepository,
                                            canDragToHome = false,
                                            onLaunchApp = onLaunchApp,
                                            onLongPressApp = onLongPressApp,
                                            onStartDragApp = onStartDragApp,
                                            onMoveDragApp = onMoveDragApp,
                                            onEndDragApp = onEndDragApp,
                                            onCancelDragApp = onCancelDragApp
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                }

                OutlinedTextField(
                    value = searchQuery, onValueChange = { searchQuery = it },
                    placeholder = { Text("Search apps", color = launcherControlColors().secondary) }, singleLine = true,
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    trailingIcon = { if (searchQuery.isNotEmpty()) IconButton(onClick = { searchQuery = ""; keyboard?.hide() }) {
                        Icon(Icons.Outlined.Close, "Clear app search")
                    } },
                    shape = RoundedCornerShape(24.dp),
                    colors = launcherTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp)
                )

                // Floating bottom category capsule bar (synchronized auto-scroll + optional icon-only mode)
                if (mode == DrawerMode.CATEGORIES && searchQuery.isEmpty()) {
                    val hasUncategorized = remember(regularVisibleApps, overrides) {
                        regularVisibleApps.any { overrides[it.appKey]?.categoryId == null }
                    }
                    val activeBarIdx = when {
                        showPrivateSpaceTab && hasPrivateSpaceEntry ->
                            categories.size + (if (hasUncategorized) 1 else 0)
                        showUncategorized -> categories.size
                        else -> categories.indexOfFirst { it.id == selectedCategoryId }.coerceAtLeast(0)
                    }
                    val categoryBarListState = rememberLazyListState()
                    LaunchedEffect(activeBarIdx, showUncategorized, showPrivateSpaceTab, categories.size) {
                        if (categories.isNotEmpty() || hasPrivateSpaceEntry) {
                            categoryBarListState.animateScrollToItem(activeBarIdx)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp)
                            .neonGlowBorder(RoundedCornerShape(24.dp), glowRadius = 11.dp, strokeWidth = 0.8.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(brushes.dockFill)
                            .clickable(enabled = false, onClick = {})
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, brushes.dockBorder)
                        ) {
                            LazyRow(
                                state = categoryBarListState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                items(categories, key = { it.id }) { category ->
                                    val selected = !showUncategorized && !showPrivateSpaceTab && category.id == selectedCategoryId
                                    val pillInteraction = remember { MutableInteractionSource() }
                                    val pillBg by animateColorAsState(
                                        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                        label = "catPillBg"
                                    )
                                    val pillScale by animateFloatAsState(
                                        targetValue = if (selected) 1.03f else 1f,
                                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                        label = "catPillScale"
                                    )
                                    val pillShape = rememberExpressiveShapeMorph(
                                        selected = selected,
                                        unselectedCorner = 12.dp,
                                        selectedCorner = 24.dp,
                                        flatCorner = 10.dp
                                    )
                                    Surface(
                                        shape = pillShape,
                                        color = pillBg,
                                        modifier = Modifier
                                            .tactilePressScale(pillInteraction, pressedScale = 0.92f)
                                            .graphicsLayer {
                                                scaleX = pillScale
                                                scaleY = pillScale
                                            }
                                            .clip(pillShape)
                                            .combinedClickable(
                                                interactionSource = pillInteraction,
                                                indication = null,
                                                onClick = {
                                                    haptics.tap()
                                                    showPrivateSpaceTab = false
                                                    showUncategorized = false
                                                    selectedCategoryId = category.id
                                                    onSelectCategory(category.id)
                                                },
                                                onLongClick = { editingCategory = category }
                                            )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(
                                                horizontal = if (showCategoryLabels) 12.dp else 14.dp,
                                                vertical = 8.dp
                                            ),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = CategoryGlyphs.resolve(
                                                    category.iconKey,
                                                    category.systemKey,
                                                    category.name
                                                ),
                                                contentDescription = category.name,
                                                tint = if (selected) MaterialTheme.colorScheme.onPrimary else tokens.dockContent,
                                                modifier = Modifier.size(if (showCategoryLabels) 15.dp else 18.dp)
                                            )
                                            if (showCategoryLabels || selected) {
                                                Text(
                                                    text = category.name,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (selected) {
                                                        MaterialTheme.colorScheme.onPrimary
                                                    } else {
                                                        tokens.dockContent
                                                    },
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }

                                if (hasUncategorized) {
                                    item(key = "uncategorized") {
                                        val otherSelected = showUncategorized && !showPrivateSpaceTab
                                        val otherInteraction = remember { MutableInteractionSource() }
                                        val otherShape = rememberExpressiveShapeMorph(
                                            selected = otherSelected,
                                            unselectedCorner = 12.dp,
                                            selectedCorner = 24.dp,
                                            flatCorner = 10.dp
                                        )
                                        Surface(
                                            shape = otherShape,
                                            color = if (otherSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                Color.Transparent
                                            },
                                            modifier = Modifier
                                                .tactilePressScale(otherInteraction, pressedScale = 0.92f)
                                                .clip(otherShape)
                                                .clickable(
                                                    interactionSource = otherInteraction,
                                                    indication = null
                                                ) {
                                                    haptics.tap()
                                                    showPrivateSpaceTab = false
                                                    showUncategorized = true
                                                    selectedCategoryId = null
                                                    onSelectCategory(null)
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(
                                                    horizontal = if (showCategoryLabels) 12.dp else 14.dp,
                                                    vertical = 8.dp
                                                ),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = CategoryGlyphs.resolve(null, null, "other"),
                                                    contentDescription = "Other",
                                                    tint = if (otherSelected) MaterialTheme.colorScheme.onPrimary else tokens.dockContent,
                                                    modifier = Modifier.size(if (showCategoryLabels) 15.dp else 18.dp)
                                                )
                                                if (showCategoryLabels || otherSelected) {
                                                    Text(
                                                        text = "Other",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = if (otherSelected) {
                                                            MaterialTheme.colorScheme.onPrimary
                                                        } else {
                                                            tokens.dockContent
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (hasPrivateSpaceEntry) {
                                    item(key = "private_space") {
                                        val privateSelected = showPrivateSpaceTab
                                        val privateInteraction = remember { MutableInteractionSource() }
                                        val privateShape = rememberExpressiveShapeMorph(
                                            selected = privateSelected,
                                            unselectedCorner = 12.dp,
                                            selectedCorner = 24.dp,
                                            flatCorner = 10.dp
                                        )
                                        Surface(
                                            shape = privateShape,
                                            color = if (privateSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                Color.Transparent
                                            },
                                            modifier = Modifier
                                                .tactilePressScale(privateInteraction, pressedScale = 0.92f)
                                                .clip(privateShape)
                                                .clickable(
                                                    interactionSource = privateInteraction,
                                                    indication = null
                                                ) {
                                                    haptics.tap()
                                                    showPrivateSpaceTab = true
                                                    showUncategorized = false
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(
                                                    horizontal = if (showCategoryLabels) 12.dp else 14.dp,
                                                    vertical = 8.dp
                                                ),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isPrivateSpaceLocked) Icons.Outlined.Lock else Icons.Outlined.Shield,
                                                    contentDescription = "Private Space",
                                                    tint = if (privateSelected) MaterialTheme.colorScheme.onPrimary else tokens.dockContent,
                                                    modifier = Modifier.size(if (showCategoryLabels) 15.dp else 18.dp)
                                                )
                                                if (showCategoryLabels || privateSelected) {
                                                    Text(
                                                        text = "Private",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = if (privateSelected) {
                                                            MaterialTheme.colorScheme.onPrimary
                                                        } else {
                                                            tokens.dockContent
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                item(key = "add_category") {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = tokens.badgeContainer,
                                        border = BorderStroke(1.dp, tokens.cardBorder),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable {
                                                haptics.tap()
                                                showCreateCategoryDialog = true
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Add,
                                                contentDescription = "New category",
                                                tint = tokens.badgeContent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            if (showCategoryLabels) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "New",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = tokens.badgeContent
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

            if (displayedOpenFolder != null) {
                OpenedCategoryFolderOverlay(
                    folder = displayedOpenFolder,
                    columns = columns,
                    overrides = overrides,
                    appsRepository = appsRepository,
                    canDragToHome = !displayedOpenFolder.isPrivateSpace,
                    isPrivateSpaceLocked = isPrivateSpaceLocked,
                    requiresDefaultHomeForPrivateSpace = requiresDefaultHomeForPrivateSpace,
                    onTogglePrivateSpaceLock = {
                        haptics.confirm()
                        appsRepository.togglePrivateSpaceLock()
                    },
                    onRequestDefaultHome = onRequestDefaultHome,
                    progress = openFolderProgress,
                    sourceBounds = folderCardBounds[displayedOpenFolder.key],
                    targetBounds = drawerContentBounds,
                    bottomInsets = bottomClearanceInsets,
                    maxContentWidth = if (formFactor.isTablet) 1040.dp else 560.dp,
                    horizontalPadding = if (formFactor.isTablet) 28.dp else 16.dp,
                    showMenu = showOpenFolderMenu,
                    onToggleMenu = { showOpenFolderMenu = it },
                    onBack = {
                        haptics.tap()
                        closeFolder()
                    },
                    onPullProgress = { progress ->
                        folderTransitionJob?.cancel()
                        folderDragProgress = progress
                    },
                    onPullRelease = { shouldClose ->
                        if (shouldClose) closeFolder()
                        else {
                            folderTransitionJob?.cancel()
                            folderTransitionJob = motionScope.launch {
                                folderDragProgress?.let { folderOpenProgress.snapTo(it); folderDragProgress = null }
                                if (reducedEffects) folderOpenProgress.snapTo(1f)
                                else folderOpenProgress.animateTo(1f, spring(dampingRatio = 1f, stiffness = Spring.StiffnessMedium))
                            }
                        }
                    },
                    onLaunchApp = onLaunchApp,
                    onLongPressApp = onLongPressApp,
                    onHoldStartApp = onHoldStartApp,
                    onHoldEndWithoutDrag = onHoldEndWithoutDrag,
                    onStartDragApp = onStartDragApp,
                    onMoveDragApp = onMoveDragApp,
                    onEndDragApp = onEndDragApp,
                    onCancelDragApp = onCancelDragApp,
                    onOrganizeApps = {
                        if (displayedOpenFolder.key >= 0L) selectedCategoryId = displayedOpenFolder.key
                        showOrganizerSheet = true
                    },
                    onEditCategory = displayedOpenFolder.category?.let { cat -> { editingCategory = cat } },
                    onDeleteCategory = displayedOpenFolder.category?.let { cat -> { deletingCategoryConfirm = cat } }
                )
            }
            }
            }
        }
        }
    }

    if (showOrganizerSheet) {
        CategoryOrganizerSheet(
            apps = regularVisibleApps,
            categories = categories,
            overrides = overrides,
            appsRepository = appsRepository,
            initialCategoryId = selectedCategoryId,
            onCreateCategory = onCreateCategory,
            onUpdateCategory = onUpdateCategory,
            onDeleteCategory = onDeleteCategory,
            onApplyBatch = onAssignCategoriesBatch,
            onDismiss = { showOrganizerSheet = false }
        )
    }

    if (showCreateCategoryDialog) {
        CategoryNameDialog(
            title = "New Category",
            initialName = "",
            initialIconKey = null,
            confirmLabel = "Create",
            onConfirm = { name, iconKey ->
                onCreateCategory(name, iconKey)
                showCreateCategoryDialog = false
            },
            onDismiss = { showCreateCategoryDialog = false }
        )
    }

    editingCategory?.let { category ->
        CategoryNameDialog(
            title = "Edit Category",
            initialName = category.name,
            initialIconKey = category.iconKey,
            confirmLabel = "Save",
            onConfirm = { newName, iconKey ->
                onUpdateCategory(category.id, newName, iconKey)
                editingCategory = null
            },
            onDelete = {
                onDeleteCategory(category.id)
                editingCategory = null
            },
            onDismiss = { editingCategory = null }
        )
    }

    deletingCategoryConfirm?.let { category ->
        ThemedLauncherDialog(
            title = "Delete Category",
            onDismiss = { deletingCategoryConfirm = null }
        ) {
            Text(
                text = "Delete \"${category.name}\"? Apps inside will move to Other.",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.contentOnOverlay
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                ThemedActionPill(
                    label = "Cancel",
                    onClick = { deletingCategoryConfirm = null }
                )
                ThemedActionPill(
                    label = "Delete",
                    destructive = true,
                    onClick = {
                        onDeleteCategory(category.id)
                        deletingCategoryConfirm = null
                    }
                )
            }
        }
    }
}

@Composable
private fun DrawerIndexScrollerRail(
    sections: List<LetterSection>,
    activeIndex: Int,
    scrubbingIndex: Int?,
    onScrubIndex: (Int?) -> Unit,
    onTapIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = BoringThemeTokens.surfaces
    val haptics = rememberBoringHaptics()
    val density = LocalDensity.current
    var railHeightPx by remember { mutableIntStateOf(0) }
    var lastHapticIndex by remember { mutableIntStateOf(-1) }

    Box(
        contentAlignment = Alignment.CenterEnd,
        modifier = modifier.fillMaxHeight()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxHeight()
        ) {
            // Large floating indicator while finger scrubs along the right rail
            val bubbleVisible = scrubbingIndex != null && scrubbingIndex in sections.indices
            val bubbleScale by animateFloatAsState(
                targetValue = if (bubbleVisible) 1f else 0.55f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "scrubBubbleScale"
            )
            if (bubbleVisible) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .size(54.dp)
                        .graphicsLayer {
                            scaleX = bubbleScale
                            scaleY = bubbleScale
                        }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = sections.getOrNull(scrubbingIndex ?: -1)?.letter?.toString().orEmpty(),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            val railTargetCy = remember(activeIndex, sections.size, railHeightPx) {
                if (railHeightPx <= 0 || sections.isEmpty()) 0f
                else {
                    val padPx = with(density) { 24.dp.toPx() }
                    val avail = (railHeightPx - 2f * padPx).coerceAtLeast(1f)
                    padPx + ((activeIndex + 0.5f) / sections.size.toFloat()) * avail
                }
            }
            val animatedRailCy by animateFloatAsState(
                targetValue = railTargetCy,
                animationSpec = if (tokens.style == SurfaceStyle.MATERIAL) {
                    tween(durationMillis = 120)
                } else {
                    spring(
                        dampingRatio = if (tokens.style == SurfaceStyle.FLUID_EXPRESSIVE) 0.58f else 0.78f,
                        stiffness = Spring.StiffnessMedium
                    )
                },
                label = "railBulgeCy"
            )
            val railBrushes = rememberSurfaceBrushes(tokens)

            Box(
                modifier = Modifier
                    .width(48.dp)
                    .semantics {
                        contentDescription = "Alphabet navigation"
                        customActions = sections.mapIndexed { index, section ->
                            CustomAccessibilityAction("Go to ${section.letter}") { onTapIndex(index); true }
                        }
                    }
                    .fillMaxHeight()
                    .padding(vertical = 8.dp)
                    .onSizeChanged { railHeightPx = it.height }
                    .pointerInput(sections) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            val count = sections.size.coerceAtLeast(1)
                            val padPx = 24.dp.toPx()
                            fun indexForY(y: Float): Int {
                                val avail = (railHeightPx.toFloat() - 2f * padPx).coerceAtLeast(1f)
                                val rel = ((y - padPx) / avail).coerceIn(0f, 0.9999f)
                                return (rel * count).toInt().coerceIn(0, count - 1)
                            }

                            var dragged = false
                            val startIdx = indexForY(down.position.y)
                            lastHapticIndex = startIdx
                            haptics.tick()
                            onScrubIndex(startIdx)

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    val finalIdx = indexForY(change.position.y)
                                    if (!dragged) {
                                        haptics.tap()
                                        onTapIndex(finalIdx)
                                    } else {
                                        onScrubIndex(null)
                                    }
                                    break
                                }
                                change.consume()
                                dragged = true
                                val nextIdx = indexForY(change.position.y)
                                if (nextIdx != lastHapticIndex) {
                                    lastHapticIndex = nextIdx
                                    haptics.tick()
                                }
                                onScrubIndex(nextIdx)
                            }
                        }
                    },
                contentAlignment = Alignment.CenterEnd
            ) {
                // Continuous pill rail with exact concentric tangent-fillet circular ear around active knob
                val isLightFrostedRail = tokens.style == SurfaceStyle.FROSTED &&
                    tokens.contentOnOverlay.luminance() < 0.5f
                val railFillColor = when {
                    isLightFrostedRail -> Color(0xA6F5F8FE)
                    tokens.style == SurfaceStyle.FROSTED -> Color(0x6E2E3949)
                    else -> tokens.badgeContainer.copy(alpha = 0.30f)
                }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stripW = 24.dp.toPx()
                    val rightX = size.width
                    val baseLeftX = rightX - stripW
                    val cornerR = (stripW * 0.5f).coerceAtMost(size.height * 0.25f)
                    // Knob (24dp, shifted -10dp from rightX) has center at rightX - 22dp == baseLeftX + 2dp
                    val earCx = baseLeftX + 2.dp.toPx()
                    val earR = 16.dp.toPx()
                    val filletR = 6.dp.toPx()
                    val dx = earCx - (baseLeftX - filletR)
                    val hyp = earR + filletR
                    val dy = sqrt((hyp * hyp - dx * dx).coerceAtLeast(1f))
                    val phiDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()

                    val safeMinCy = cornerR + dy
                    val safeMaxCy = (size.height - cornerR - dy).coerceAtLeast(safeMinCy + 1f)
                    val cy = if (animatedRailCy > 0f) {
                        animatedRailCy.coerceIn(safeMinCy, safeMaxCy)
                    } else {
                        safeMinCy
                    }

                    val path = Path().apply {
                        moveTo(baseLeftX, cornerR)
                        quadraticTo(baseLeftX, 0f, baseLeftX + cornerR, 0f)
                        lineTo(rightX - cornerR, 0f)
                        quadraticTo(rightX, 0f, rightX, cornerR)
                        lineTo(rightX, size.height - cornerR)
                        quadraticTo(rightX, size.height, rightX - cornerR, size.height)
                        lineTo(baseLeftX + cornerR, size.height)
                        quadraticTo(baseLeftX, size.height, baseLeftX, size.height - cornerR)
                        lineTo(baseLeftX, cy + dy)
                        arcTo(
                            rect = Rect(
                                left = baseLeftX - 2f * filletR,
                                top = cy + dy - filletR,
                                right = baseLeftX,
                                bottom = cy + dy + filletR
                            ),
                            startAngleDegrees = 0f,
                            sweepAngleDegrees = -phiDeg,
                            forceMoveTo = false
                        )
                        arcTo(
                            rect = Rect(
                                left = earCx - earR,
                                top = cy - earR,
                                right = earCx + earR,
                                bottom = cy + earR
                            ),
                            startAngleDegrees = 180f - phiDeg,
                            sweepAngleDegrees = 2f * phiDeg,
                            forceMoveTo = false
                        )
                        arcTo(
                            rect = Rect(
                                left = baseLeftX - 2f * filletR,
                                top = cy - dy - filletR,
                                right = baseLeftX,
                                bottom = cy - dy + filletR
                            ),
                            startAngleDegrees = phiDeg,
                            sweepAngleDegrees = -phiDeg,
                            forceMoveTo = false
                        )
                        lineTo(baseLeftX, cornerR)
                        close()
                    }
                    drawPath(path = path, color = railFillColor)
                    drawPath(
                        path = path,
                        brush = railBrushes.cardBorder,
                        style = Stroke(width = 0.85.dp.toPx())
                    )
                }

                // Letters column aligned identically to padPx = 24.dp so every letter sits concentric inside ear
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    sections.forEachIndexed { index, section ->
                        val isActive = index == activeIndex
                        val knobSize = if (isActive) 24.dp else 21.dp
                        val knobShiftX = if (isActive) (-10).dp else (-1.5).dp
                        val activeBg = when {
                            isLightFrostedRail -> Color(0xFF1F2024)
                            tokens.style == SurfaceStyle.FROSTED -> Color.White
                            else -> MaterialTheme.colorScheme.primary
                        }
                        val activeFg = when {
                            isLightFrostedRail -> Color.White
                            tokens.style == SurfaceStyle.FROSTED -> Color(0xFF141822)
                            else -> MaterialTheme.colorScheme.onPrimary
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isActive) activeBg else Color.Transparent,
                                shadowElevation = if (isActive) 4.dp else 0.dp,
                                modifier = Modifier
                                    .offset(x = knobShiftX)
                                    .size(knobSize)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = section.letter.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isActive) {
                                            activeFg
                                        } else {
                                            tokens.badgeContent.copy(alpha = 0.80f)
                                        },
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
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

@Composable
private fun EmptyPullableMessage(
    text: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    onPullDownDelta: (Float) -> Unit,
    onPullRelease: () -> Unit
) {
    val tokens = BoringThemeTokens.surfaces
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onVerticalDrag = { _, dragAmount ->
                        if (dragAmount != 0f) onPullDownDelta(dragAmount)
                    },
                    onDragEnd = onPullRelease,
                    onDragCancel = onPullRelease
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.mutedOnOverlay
            )
            if (actionLabel != null && onAction != null) {
                ThemedActionPill(
                    label = actionLabel,
                    primary = true,
                    onClick = onAction
                )
            }
        }
    }
}

@Composable
private fun DrawerTopHeader(
    mode: DrawerMode,
    hiddenCount: Int,
    onSelectMode: (DrawerMode) -> Unit,
    onReturnFromHidden: () -> DrawerMode,
    onPullDownDelta: (Float) -> Unit,
    onPullRelease: () -> Unit
) {
    val tokens = BoringThemeTokens.surfaces

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onVerticalDrag = { _, dragAmount ->
                        if (dragAmount != 0f) onPullDownDelta(dragAmount)
                    },
                    onDragEnd = onPullRelease,
                    onDragCancel = onPullRelease
                )
            }
            .padding(top = 10.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .width(42.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(tokens.mutedOnOverlay.copy(alpha = 0.45f))
        )

        Spacer(modifier = Modifier.height(12.dp))

        val controls = launcherControlColors()
        val isFlat = tokens.style == SurfaceStyle.MATERIAL
        val segmentOuterCorner = if (isFlat) 14.dp else 24.dp
        val segmentInset = 4.dp
        val segmentInnerCorner = (segmentOuterCorner - segmentInset).coerceAtLeast(8.dp)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(segmentOuterCorner),
                color = tokens.badgeContainer,
                border = BorderStroke(1.dp, controls.border),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(segmentInset),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    ModePill(
                        label = "A–Z",
                        selected = mode == DrawerMode.ALPHABETICAL,
                        outerTabCorner = segmentInnerCorner,
                        onClick = { onSelectMode(DrawerMode.ALPHABETICAL) }
                    )
                    ModePill(
                        label = "Categories",
                        selected = mode == DrawerMode.CATEGORIES,
                        outerTabCorner = segmentInnerCorner,
                        onClick = { onSelectMode(DrawerMode.CATEGORIES) }
                    )
                    ModePill(
                        label = "Folders",
                        selected = mode == DrawerMode.FOLDERS,
                        outerTabCorner = segmentInnerCorner,
                        onClick = { onSelectMode(DrawerMode.FOLDERS) }
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            val hiddenInteraction = remember { MutableInteractionSource() }
            val hiddenShape = rememberExpressivePressShape(
                interactionSource = hiddenInteraction,
                restingCorner = segmentOuterCorner,
                pressedCorner = 12.dp,
                flatCorner = segmentOuterCorner
            )
            Surface(
                shape = hiddenShape,
                color = if (mode == DrawerMode.HIDDEN) {
                    MaterialTheme.colorScheme.primary
                } else {
                    tokens.badgeContainer
                },
                border = BorderStroke(
                    1.dp,
                    if (mode == DrawerMode.HIDDEN) MaterialTheme.colorScheme.primary else controls.border
                ),
                modifier = Modifier
                    .tactilePressScale(hiddenInteraction, pressedScale = 0.94f)
                    .clip(hiddenShape)
                    .clickable(
                        interactionSource = hiddenInteraction,
                        indication = null
                    ) {
                        onSelectMode(
                            if (mode == DrawerMode.HIDDEN) onReturnFromHidden() else DrawerMode.HIDDEN
                        )
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VisibilityOff,
                        contentDescription = if (hiddenCount > 0) "Hidden apps ($hiddenCount)" else "Hidden apps",
                        tint = if (mode == DrawerMode.HIDDEN) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            tokens.badgeContent
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    if (hiddenCount > 0) {
                        Text(
                            text = "$hiddenCount",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = if (mode == DrawerMode.HIDDEN) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                tokens.badgeContent
                            },
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModePill(
    label: String,
    selected: Boolean,
    outerTabCorner: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    val tokens = BoringThemeTokens.surfaces
    val controls = launcherControlColors()
    val isExpressive = tokens.style == SurfaceStyle.FLUID_EXPRESSIVE
    val isFlat = tokens.style == SurfaceStyle.MATERIAL
    val interactionSource = remember { MutableInteractionSource() }
    val pillShape = rememberExpressiveShapeMorph(
        selected = selected,
        unselectedCorner = if (isFlat) outerTabCorner else (outerTabCorner - 4.dp).coerceAtLeast(10.dp),
        selectedCorner = outerTabCorner,
        flatCorner = outerTabCorner
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = if (isFlat) tween(90) else spring(
            dampingRatio = if (isExpressive) 0.56f else 0.78f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "modePillBg"
    )
    val fgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else tokens.badgeContent,
        animationSpec = if (isFlat) tween(90) else tween(200),
        label = "modePillFg"
    )

    Surface(
        shape = pillShape,
        color = bgColor,
        modifier = Modifier
            .tactilePressScale(interactionSource, pressedScale = 0.93f)
            .clip(pillShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = fgColor,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun AppRowsGrid(
    apps: List<InstalledApp>,
    columns: Int,
    overrides: Map<String, AppOverrideEntity>,
    appsRepository: InstalledAppsRepository,
    canDragToHome: Boolean,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    onHoldStartApp: (InstalledApp, Rect?) -> Unit = { _, _ -> },
    onHoldEndWithoutDrag: () -> Unit = {},
    onStartDragApp: (InstalledApp, Offset) -> Unit,
    onMoveDragApp: (Offset) -> Unit,
    onEndDragApp: (Offset) -> Unit,
    onCancelDragApp: () -> Unit = {}
) {
    val rows = remember(apps, columns) { apps.chunked(columns) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { rowApps ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowApps.forEach { app ->
                    if (canDragToHome) {
                        var itemBounds by remember { mutableStateOf<Rect?>(null) }
                        DraggablePlacementBox(
                            enabled = true,
                            placementKey = app.appKey,
                            onHoldStart = { onHoldStartApp(app, itemBounds) },
                            onHoldEndWithoutDrag = onHoldEndWithoutDrag,
                            onLongPress = {},
                            onDragStart = { pos -> onStartDragApp(app, pos) },
                            onDragMove = onMoveDragApp,
                            onDragEnd = onEndDragApp,
                            onDragCancel = onCancelDragApp,
                            modifier = Modifier
                                .weight(1f)
                                .onGloballyPositioned { itemBounds = it.boundsInWindow() }
                        ) {
                            AppIconTile(
                                app = app,
                                override = overrides[app.appKey],
                                appsRepository = appsRepository,
                                enableLongPress = false,
                                useDrawerIconPack = true,
                                onClick = { onLaunchApp(app) },
                                onLongPress = {},
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        AppIconTile(
                            app = app,
                            override = overrides[app.appKey],
                            appsRepository = appsRepository,
                            useDrawerIconPack = true,
                            onClick = { onLaunchApp(app) },
                            onLongPress = { onLongPressApp(app) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                repeat(columns - rowApps.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PrivateSpaceDrawerSection(
    apps: List<InstalledApp>,
    columns: Int,
    isLocked: Boolean,
    requiresDefaultHome: Boolean,
    overrides: Map<String, AppOverrideEntity>,
    appsRepository: InstalledAppsRepository,
    onToggleLock: () -> Unit,
    onRequestDefaultHome: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit
) {
    val tokens = BoringThemeTokens.surfaces
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = tokens.badgeContainer.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, tokens.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = tokens.badgeContent,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Private Space",
                            style = MaterialTheme.typography.titleSmall,
                            color = tokens.badgeContent,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = when {
                                requiresDefaultHome -> "Set BoringLauncher as Default Home to access Android Private Space"
                                isLocked -> "Locked • Tap Unlock"
                                else -> "${apps.size} app${if (apps.size == 1) "" else "s"}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.badgeContent.copy(alpha = 0.82f)
                        )
                    }
                }
                if (requiresDefaultHome) {
                    ThemedActionPill(
                        label = "Set Default",
                        primary = true,
                        onClick = onRequestDefaultHome
                    )
                } else {
                    ThemedActionPill(
                        label = if (isLocked) "Unlock" else "Lock",
                        primary = isLocked,
                        onClick = onToggleLock
                    )
                }
            }

            if (!requiresDefaultHome && !isLocked && apps.isNotEmpty()) {
                AppRowsGrid(
                    apps = apps,
                    columns = columns,
                    overrides = overrides,
                    appsRepository = appsRepository,
                    canDragToHome = false,
                    onLaunchApp = onLaunchApp,
                    onLongPressApp = onLongPressApp,
                    onStartDragApp = { _, _ -> },
                    onMoveDragApp = {},
                    onEndDragApp = {}
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CategoryNameDialog(
    title: String,
    initialName: String,
    initialIconKey: String? = null,
    confirmLabel: String,
    onConfirm: (String, String?) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val tokens = BoringThemeTokens.surfaces
    val controls = launcherControlColors()
    var iconQuery by remember { mutableStateOf("") }
    var name by remember(initialName) { mutableStateOf(initialName) }
    var selectedIconKey by remember(initialIconKey) { mutableStateOf(initialIconKey) }

    ThemedLauncherDialog(
        title = title,
        onDismiss = onDismiss
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            singleLine = true,
            label = { Text("Category name", color = tokens.mutedOnOverlay) },
            colors = launcherTextFieldColors(),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = "Minimalist Icon",
            style = MaterialTheme.typography.labelLarge,
            color = tokens.mutedOnOverlay
        )

        OutlinedTextField(
            value = iconQuery, onValueChange = { iconQuery = it }, singleLine = true,
            placeholder = { Text("Search category icons", color = controls.secondary) },
            colors = launcherTextFieldColors(), shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp).verticalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CategoryGlyphs.options.filter { iconQuery.isBlank() || it.label.contains(iconQuery.trim(), true) || it.key.contains(iconQuery.trim(), true) }.forEach { option ->
                val isSelected = selectedIconKey == option.key
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        controls.inactive
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else tokens.cardBorder
                    ),
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            selectedIconKey = if (isSelected) null else option.key
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = option.icon,
                            contentDescription = option.label,
                            tint = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                tokens.contentOnOverlay
                            },
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (onDelete != null) Arrangement.SpaceBetween else Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onDelete != null) {
                ThemedActionPill(
                    label = "Delete",
                    destructive = true,
                    onClick = onDelete
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemedActionPill(
                    label = "Cancel",
                    onClick = onDismiss
                )
                ThemedActionPill(
                    label = confirmLabel,
                    outlinedConfirm = true,
                    enabled = name.isNotBlank(),
                    onClick = { onConfirm(name.trim(), selectedIconKey) }
                )
            }
        }
    }
}

@Composable
private fun DrawerFoldersView(
    formFactor: DeviceFormFactor,
    folderGroups: List<DrawerCategoryFolder>,
    folderPreviewGrid: DrawerFolderPreviewGrid,
    folderPreviewDirectLaunch: Boolean,
    isPrivateSpaceLocked: Boolean,
    requiresDefaultHomeForPrivateSpace: Boolean,
    overrides: Map<String, AppOverrideEntity>,
    appsRepository: InstalledAppsRepository,
    showMenu: Boolean,
    onToggleMenu: (Boolean) -> Unit,
    onSelectPreviewGrid: (DrawerFolderPreviewGrid) -> Unit,
    onTogglePreviewDirectLaunch: (Boolean) -> Unit,
    onTogglePrivateSpaceLock: () -> Unit,
    onRequestDefaultHome: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onOpenFolder: (DrawerCategoryFolder) -> Unit,
    onBoundsChanged: (Long, Rect) -> Unit,
    onOpenOrganizer: (Long?) -> Unit,
    onNewCategory: () -> Unit,
    onEditCategory: (AppCategoryEntity) -> Unit,
    onDeleteCategory: (AppCategoryEntity) -> Unit,
    onPullDownDelta: (Float) -> Unit,
    onPullRelease: () -> Unit
) {
    val tokens = BoringThemeTokens.surfaces
    val controls = launcherControlColors()
    val haptics = rememberBoringHaptics()
    val isFlat = tokens.style == SurfaceStyle.MATERIAL

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${folderGroups.size} folder${if (folderGroups.size == 1) "" else "s"}",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = tokens.mutedOnOverlay,
                modifier = Modifier.padding(start = 4.dp)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(if (isFlat) 12.dp else 18.dp),
                    color = tokens.badgeContainer,
                    border = BorderStroke(1.dp, controls.border)
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DrawerFolderPreviewGrid.entries.forEach { option ->
                            val selected = option == folderPreviewGrid
                            Surface(
                                shape = RoundedCornerShape(if (isFlat) 9.dp else 15.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(if (isFlat) 9.dp else 15.dp))
                                    .clickable { onSelectPreviewGrid(option) }
                            ) {
                                Text(
                                    text = option.displayName,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else tokens.badgeContent,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                val menuInteraction = remember { MutableInteractionSource() }
                val menuTriggerShape = rememberExpressivePressShape(
                    interactionSource = menuInteraction,
                    restingCorner = if (isFlat) 12.dp else 16.dp,
                    pressedCorner = 10.dp,
                    flatCorner = 12.dp
                )
                val menuCorner = adaptiveCardCorner(22.dp)
                val menuContainer = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.985f)
                val itemShape = RoundedCornerShape(if (isFlat) 10.dp else 14.dp)

                Box {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .semantics(mergeDescendants = true) {
                                contentDescription = "Folder view options"
                            }
                            .clickable(
                                interactionSource = menuInteraction,
                                indication = null,
                                onClick = {
                                    haptics.tap()
                                    onToggleMenu(true)
                                }
                            )
                    ) {
                        Surface(
                            shape = menuTriggerShape,
                            color = if (showMenu) MaterialTheme.colorScheme.primary else controls.inactive,
                            border = BorderStroke(
                                1.dp,
                                if (showMenu) MaterialTheme.colorScheme.primary else controls.border
                            ),
                            modifier = Modifier
                                .size(38.dp)
                                .tactilePressScale(menuInteraction, pressedScale = 0.92f)
                                .clip(menuTriggerShape)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreHoriz,
                                    contentDescription = null,
                                    tint = if (showMenu) MaterialTheme.colorScheme.onPrimary else controls.onInactive,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { onToggleMenu(false) },
                        shape = RoundedCornerShape(menuCorner),
                        containerColor = menuContainer,
                        border = BorderStroke(1.dp, controls.border),
                        shadowElevation = 6.dp
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Organize apps",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = controls.onInactive,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = null,
                                    tint = controls.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                onToggleMenu(false)
                                onOpenOrganizer(null)
                            },
                            modifier = Modifier
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .clip(itemShape)
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "New category",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = controls.onInactive,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    tint = controls.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                onToggleMenu(false)
                                onNewCategory()
                            },
                            modifier = Modifier
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .clip(itemShape)
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            color = controls.border.copy(alpha = 0.55f)
                        )
                        DrawerFolderPreviewGrid.entries.forEach { gridOption ->
                            val selected = gridOption == folderPreviewGrid
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "${gridOption.displayName} folder preview",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.primary else controls.onInactive,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.GridView,
                                        contentDescription = null,
                                        tint = if (selected) MaterialTheme.colorScheme.primary else controls.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    onToggleMenu(false)
                                    onSelectPreviewGrid(gridOption)
                                },
                                modifier = Modifier
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                    .clip(itemShape)
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            color = controls.border.copy(alpha = 0.55f)
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Direct launch from folder",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (folderPreviewDirectLaunch) MaterialTheme.colorScheme.primary else controls.onInactive,
                                    fontWeight = if (folderPreviewDirectLaunch) FontWeight.SemiBold else FontWeight.Medium
                                )
                            },
                            trailingIcon = {
                                if (folderPreviewDirectLaunch) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = "Enabled",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            onClick = {
                                onToggleMenu(false)
                                onTogglePreviewDirectLaunch(!folderPreviewDirectLaunch)
                            },
                            modifier = Modifier
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .clip(itemShape)
                        )
                    }
                }
            }
        }

        if (folderGroups.isEmpty()) {
            EmptyPullableMessage(
                text = "No categorized apps visible yet.",
                actionLabel = "Organize Apps",
                onAction = { onOpenOrganizer(null) },
                onPullDownDelta = onPullDownDelta,
                onPullRelease = onPullRelease
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val folderColumns = resolveDrawerFolderColumns(
                    formFactor = formFactor,
                    availableWidthDp = maxWidth.value,
                    availableHeightDp = maxHeight.value
                )
                val folderRows = remember(folderGroups, folderColumns) { folderGroups.chunked(folderColumns) }
                LazyColumn(
                    contentPadding = PaddingValues(top = 4.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(folderRows.size, key = { idx ->
                        folderRows[idx].joinToString("-") { it.key.toString() }
                    }) { rowIdx ->
                        val rowFolders = folderRows[rowIdx]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            rowFolders.forEach { folder ->
                                DrawerCategoryFolderCard(
                                    folder = folder,
                                    previewGrid = folderPreviewGrid,
                                    directLaunchEnabled = folderPreviewDirectLaunch,
                                    isPrivateSpaceLocked = isPrivateSpaceLocked,
                                    requiresDefaultHomeForPrivateSpace = requiresDefaultHomeForPrivateSpace,
                                    overrides = overrides,
                                    appsRepository = appsRepository,
                                    onClick = { onOpenFolder(folder) },
                                    onLaunchApp = onLaunchApp,
                                    onTogglePrivateSpaceLock = onTogglePrivateSpaceLock,
                                    onRequestDefaultHome = onRequestDefaultHome,
                                    onBoundsChanged = { bounds -> onBoundsChanged(folder.key, bounds) },
                                    onOrganizeApps = { onOpenOrganizer(folder.category?.id) },
                                    onEditCategory = folder.category?.let { cat -> { onEditCategory(cat) } },
                                    onDeleteCategory = folder.category?.let { cat -> { onDeleteCategory(cat) } },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(folderColumns - rowFolders.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerCategoryFolderCard(
    folder: DrawerCategoryFolder,
    previewGrid: DrawerFolderPreviewGrid,
    directLaunchEnabled: Boolean,
    isPrivateSpaceLocked: Boolean,
    requiresDefaultHomeForPrivateSpace: Boolean,
    overrides: Map<String, AppOverrideEntity>,
    appsRepository: InstalledAppsRepository,
    onClick: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onTogglePrivateSpaceLock: () -> Unit,
    onRequestDefaultHome: () -> Unit,
    onBoundsChanged: (Rect) -> Unit,
    onOrganizeApps: () -> Unit,
    onEditCategory: (() -> Unit)?,
    onDeleteCategory: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val tokens = BoringThemeTokens.surfaces
    val visuals = BoringThemeTokens.visuals
    val controls = launcherControlColors()
    val haptics = rememberBoringHaptics()
    val isFlat = tokens.style == SurfaceStyle.MATERIAL
    val isFrostedOrNeon = tokens.style == SurfaceStyle.FROSTED || tokens.style == SurfaceStyle.NEON
    val interactionSource = remember { MutableInteractionSource() }
    val cardShape = rememberExpressivePressShape(
        interactionSource = interactionSource,
        restingCorner = adaptiveCardCorner(if (isFlat) 18.dp else 26.dp),
        pressedCorner = 16.dp,
        flatCorner = 18.dp
    )
    val containerColor = when {
        isFrostedOrNeon -> tokens.badgeContainer.copy(alpha = if (tokens.style == SurfaceStyle.FROSTED) 0.68f else 0.78f)
        tokens.style == SurfaceStyle.FLUID_EXPRESSIVE -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.80f)
        else -> controls.inactive
    }
    val borderColor = if (isFrostedOrNeon) tokens.cardBorder else controls.border
    val gridSize = previewGrid.gridSize
    val perPage = gridSize * gridSize
    val pages = remember(folder.apps, perPage) {
        if (folder.apps.isEmpty()) listOf(emptyList()) else folder.apps.chunked(perPage)
    }
    val pageCount = pages.size
    val isPrivateBlocked = folder.isPrivateSpace && (isPrivateSpaceLocked || requiresDefaultHomeForPrivateSpace)
    var showContextMenu by remember { mutableStateOf(false) }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = cardShape,
                color = containerColor,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .onGloballyPositioned { onBoundsChanged(it.boundsInWindow()) }
                    .tactilePressScale(interactionSource, pressedScale = 0.95f)
                    .neonGlowBorder(cardShape, glowRadius = 9.dp, strokeWidth = 1.dp)
                    .clip(cardShape)
                    .combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick,
                        onLongClick = {
                            haptics.longPress()
                            showContextMenu = true
                        }
                    )
            ) {
                if (isPrivateBlocked) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Icon(
                                imageVector = if (requiresDefaultHomeForPrivateSpace) Icons.Outlined.Shield else Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(12.dp)
                                    .size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (requiresDefaultHomeForPrivateSpace) "Default Home" else "Locked",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.contentOnOverlay,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                } else {
                    val cellPadding = if (gridSize == 2) 14.dp else 10.dp
                    val cellGap = if (gridSize == 2) 10.dp else 6.dp
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (pageCount > 1) {
                            val pagerState = rememberPagerState(pageCount = { pageCount })
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) { page ->
                                DrawerCategoryFolderGridPage(
                                    pageApps = pages[page],
                                    gridSize = gridSize,
                                    cellPadding = cellPadding,
                                    bottomPadding = 4.dp,
                                    cellGap = cellGap,
                                    directLaunchEnabled = directLaunchEnabled,
                                    overrides = overrides,
                                    appsRepository = appsRepository,
                                    iconShape = visuals.iconShape,
                                    onLaunchApp = { app ->
                                        haptics.tap()
                                        onLaunchApp(app)
                                    },
                                    onLongPressIcon = {
                                        haptics.longPress()
                                        showContextMenu = true
                                    }
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp, bottom = 6.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val maxDots = pageCount.coerceAtMost(8)
                                val activeDot = if (pageCount <= 8) {
                                    pagerState.currentPage
                                } else {
                                    (pagerState.currentPage * maxDots / pageCount).coerceIn(0, maxDots - 1)
                                }
                                repeat(maxDots) { idx ->
                                    val isSelected = idx == activeDot
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 2.5.dp)
                                            .size(if (isSelected) 5.5.dp else 4.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primary
                                                else tokens.mutedOnOverlay.copy(alpha = 0.38f)
                                            )
                                    )
                                }
                            }
                        } else {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                DrawerCategoryFolderGridPage(
                                    pageApps = pages.first(),
                                    gridSize = gridSize,
                                    cellPadding = cellPadding,
                                    bottomPadding = cellPadding,
                                    cellGap = cellGap,
                                    directLaunchEnabled = directLaunchEnabled,
                                    overrides = overrides,
                                    appsRepository = appsRepository,
                                    iconShape = visuals.iconShape,
                                    onLaunchApp = { app ->
                                        haptics.tap()
                                        onLaunchApp(app)
                                    },
                                    onLongPressIcon = {
                                        haptics.longPress()
                                        showContextMenu = true
                                    }
                                )
                            }
                        }
                    }
                }
            }

            val menuCorner = adaptiveCardCorner(22.dp)
            val itemShape = RoundedCornerShape(if (isFlat) 10.dp else 14.dp)
            DropdownMenu(
                expanded = showContextMenu,
                onDismissRequest = { showContextMenu = false },
                shape = RoundedCornerShape(menuCorner),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.985f),
                border = BorderStroke(1.dp, controls.border),
                shadowElevation = 6.dp
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Open folder",
                            style = MaterialTheme.typography.labelLarge,
                            color = controls.onInactive,
                            fontWeight = FontWeight.Medium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.FolderOpen,
                            contentDescription = null,
                            tint = controls.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        showContextMenu = false
                        onClick()
                    },
                    modifier = Modifier
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .clip(itemShape)
                )
                if (folder.isPrivateSpace) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = when {
                                    requiresDefaultHomeForPrivateSpace -> "Set BoringLauncher as Default"
                                    isPrivateSpaceLocked -> "Unlock Private Space"
                                    else -> "Lock Private Space"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = controls.onInactive,
                                fontWeight = FontWeight.Medium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isPrivateSpaceLocked) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = controls.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            showContextMenu = false
                            if (requiresDefaultHomeForPrivateSpace) onRequestDefaultHome() else onTogglePrivateSpaceLock()
                        },
                        modifier = Modifier
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .clip(itemShape)
                    )
                } else {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Organize apps",
                                style = MaterialTheme.typography.labelLarge,
                                color = controls.onInactive,
                                fontWeight = FontWeight.Medium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = null,
                                tint = controls.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            showContextMenu = false
                            onOrganizeApps()
                        },
                        modifier = Modifier
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .clip(itemShape)
                    )
                }
                if (onEditCategory != null && onDeleteCategory != null) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        color = controls.border.copy(alpha = 0.55f)
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Edit category",
                                style = MaterialTheme.typography.labelLarge,
                                color = controls.onInactive,
                                fontWeight = FontWeight.Medium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = null,
                                tint = controls.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            showContextMenu = false
                            onEditCategory()
                        },
                        modifier = Modifier
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .clip(itemShape)
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Delete category",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            showContextMenu = false
                            onDeleteCategory()
                        },
                        modifier = Modifier
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .clip(itemShape)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(7.dp))

        val labelPillColor = when (tokens.style) {
            SurfaceStyle.FROSTED -> tokens.badgeContainer.copy(alpha = 0.80f)
            SurfaceStyle.NEON -> tokens.badgeContainer.copy(alpha = 0.86f)
            SurfaceStyle.FLUID_EXPRESSIVE -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.86f)
            SurfaceStyle.MATERIAL -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f)
            SurfaceStyle.MINIMALIST, SurfaceStyle.NOTHING -> tokens.badgeContainer.copy(alpha = 0.88f)
        }
        val labelPillInk = when (tokens.style) {
            SurfaceStyle.FROSTED, SurfaceStyle.NEON, SurfaceStyle.MINIMALIST, SurfaceStyle.NOTHING -> tokens.badgeContent
            SurfaceStyle.FLUID_EXPRESSIVE, SurfaceStyle.MATERIAL -> MaterialTheme.colorScheme.onSurface
        }
        val labelPillBorder = if (isFrostedOrNeon) tokens.cardBorder else controls.border.copy(alpha = 0.75f)
        val labelPillShape = RoundedCornerShape(if (isFlat) 10.dp else 14.dp)

        Surface(
            shape = labelPillShape,
            color = labelPillColor,
            border = BorderStroke(0.85.dp, labelPillBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clip(labelPillShape)
                .clickable(onClick = onClick)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (folder.isPrivateSpace) {
                        if (isPrivateSpaceLocked) Icons.Outlined.Lock else Icons.Outlined.Shield
                    } else {
                        CategoryGlyphs.resolve(folder.iconKey, folder.systemKey, folder.title)
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = folder.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = labelPillInk,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = when {
                        folder.isPrivateSpace && requiresDefaultHomeForPrivateSpace -> "Setup"
                        folder.isPrivateSpace && isPrivateSpaceLocked -> "Locked"
                        else -> "${folder.apps.size}"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = labelPillInk.copy(alpha = 0.72f),
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerCategoryFolderGridPage(
    pageApps: List<InstalledApp>,
    gridSize: Int,
    cellPadding: androidx.compose.ui.unit.Dp,
    bottomPadding: androidx.compose.ui.unit.Dp,
    cellGap: androidx.compose.ui.unit.Dp,
    directLaunchEnabled: Boolean,
    overrides: Map<String, AppOverrideEntity>,
    appsRepository: InstalledAppsRepository,
    iconShape: androidx.compose.ui.graphics.Shape,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressIcon: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = cellPadding, end = cellPadding, top = cellPadding, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(cellGap)
    ) {
        for (r in 0 until gridSize) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(cellGap)
            ) {
                for (c in 0 until gridSize) {
                    val app = pageApps.getOrNull(r * gridSize + c)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .then(
                                if (directLaunchEnabled && app != null) {
                                    Modifier
                                        .clip(iconShape)
                                        .combinedClickable(
                                            onClick = { onLaunchApp(app) },
                                            onLongClick = onLongPressIcon
                                        )
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (app != null) {
                            DrawerFolderMiniIcon(
                                app = app,
                                override = overrides[app.appKey],
                                appsRepository = appsRepository
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerFolderMiniIcon(
    app: InstalledApp,
    override: AppOverrideEntity?,
    appsRepository: InstalledAppsRepository
) {
    val visuals = BoringThemeTokens.visuals
    val renderConfig = visuals.renderConfigFor(
        customIconPack = override?.customIconPack,
        customIconDrawable = override?.customIconDrawable,
        useDrawerIconPack = true
    )
    val iconBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = app.appKey,
        key2 = renderConfig
    ) {
        value = appsRepository.getAppIcon(app.appKey, renderConfig)
    }
    if (iconBitmap != null) {
        Image(
            bitmap = iconBitmap!!,
            contentDescription = override?.customLabel ?: app.label,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .aspectRatio(1f)
                .clip(visuals.iconShape)
        )
    }
}

@Composable
private fun OpenedCategoryFolderOverlay(
    folder: DrawerCategoryFolder,
    columns: Int,
    overrides: Map<String, AppOverrideEntity>,
    appsRepository: InstalledAppsRepository,
    canDragToHome: Boolean,
    isPrivateSpaceLocked: Boolean,
    requiresDefaultHomeForPrivateSpace: Boolean,
    onTogglePrivateSpaceLock: () -> Unit,
    onRequestDefaultHome: () -> Unit,
    progress: Float,
    sourceBounds: Rect?,
    targetBounds: Rect?,
    bottomInsets: WindowInsets,
    maxContentWidth: androidx.compose.ui.unit.Dp,
    horizontalPadding: androidx.compose.ui.unit.Dp,
    showMenu: Boolean,
    onToggleMenu: (Boolean) -> Unit,
    onBack: () -> Unit,
    onPullProgress: (Float) -> Unit,
    onPullRelease: (Boolean) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    onHoldStartApp: (InstalledApp, Rect?) -> Unit = { _, _ -> },
    onHoldEndWithoutDrag: () -> Unit = {},
    onStartDragApp: (InstalledApp, Offset) -> Unit,
    onMoveDragApp: (Offset) -> Unit,
    onEndDragApp: (Offset) -> Unit,
    onCancelDragApp: () -> Unit,
    onOrganizeApps: () -> Unit,
    onEditCategory: (() -> Unit)?,
    onDeleteCategory: (() -> Unit)?
) {
    val tokens = BoringThemeTokens.surfaces
    val controls = launcherControlColors()
    val haptics = rememberBoringHaptics()
    val isFlat = tokens.style == SurfaceStyle.MATERIAL
    val density = LocalDensity.current
    val collapseDistancePx = with(density) { 180.dp.toPx() }
    var pullCollapseAccPx by remember(folder.key) { mutableFloatStateOf(0f) }

    val folderNestedScroll = remember(folder.key, collapseDistancePx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                if (pullCollapseAccPx > 0f && available.y < 0f) {
                    val consumed = available.y.coerceAtLeast(-pullCollapseAccPx)
                    pullCollapseAccPx = (pullCollapseAccPx + consumed).coerceAtLeast(0f)
                    onPullProgress((1f - pullCollapseAccPx / collapseDistancePx).coerceIn(0f, 1f))
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    pullCollapseAccPx = (pullCollapseAccPx + available.y * 0.85f).coerceAtMost(collapseDistancePx)
                    onPullProgress((1f - pullCollapseAccPx / collapseDistancePx).coerceIn(0f, 1f))
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pullCollapseAccPx <= 0f) return Velocity.Zero
                val currentProgress = (1f - pullCollapseAccPx / collapseDistancePx).coerceIn(0f, 1f)
                val shouldClose = currentProgress < 0.65f || available.y > 950f
                pullCollapseAccPx = 0f
                onPullRelease(shouldClose)
                return available
            }
        }
    }

    val targetCenter = targetBounds?.center ?: Offset.Zero
    val sourceCenter = sourceBounds?.center ?: targetCenter
    val minScale = if (sourceBounds != null && targetBounds != null && targetBounds.width > 1f) {
        (sourceBounds.width / targetBounds.width).coerceIn(0.25f, 0.85f)
    } else {
        0.42f
    }
    val heroScale = lerp(minScale, 1f, progress)
    val heroOffsetX = (sourceCenter.x - targetCenter.x) * (1f - progress)
    val heroOffsetY = (sourceCenter.y - targetCenter.y) * (1f - progress)
    val overlayAlpha = (progress / 0.22f).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationX = heroOffsetX
                translationY = heroOffsetY
                scaleX = heroScale
                scaleY = heroScale
                alpha = overlayAlpha
            }
            .nestedScroll(folderNestedScroll)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .windowInsetsPadding(bottomInsets)
                .widthIn(max = maxContentWidth)
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding)
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(folder.key, collapseDistancePx) {
                        detectVerticalDragGestures(
                            onVerticalDrag = { change, amount ->
                                if (amount > 0f || pullCollapseAccPx > 0f) {
                                    change.consume()
                                    pullCollapseAccPx = (pullCollapseAccPx + amount * 0.85f)
                                        .coerceIn(0f, collapseDistancePx)
                                    onPullProgress((1f - pullCollapseAccPx / collapseDistancePx).coerceIn(0f, 1f))
                                }
                            },
                            onDragEnd = {
                                if (pullCollapseAccPx > 0f) {
                                    val shouldClose = (1f - pullCollapseAccPx / collapseDistancePx) < 0.65f
                                    pullCollapseAccPx = 0f
                                    onPullRelease(shouldClose)
                                }
                            },
                            onDragCancel = {
                                if (pullCollapseAccPx > 0f) {
                                    pullCollapseAccPx = 0f
                                    onPullRelease(false)
                                }
                            }
                        )
                    }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back to folders",
                        tint = tokens.contentOnOverlay
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                ) {
                    Icon(
                        imageVector = if (folder.isPrivateSpace) {
                            if (isPrivateSpaceLocked) Icons.Outlined.Lock else Icons.Outlined.Shield
                        } else {
                            CategoryGlyphs.resolve(folder.iconKey, folder.systemKey, folder.title)
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(19.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = folder.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.contentOnOverlay,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            folder.isPrivateSpace && requiresDefaultHomeForPrivateSpace -> "Default Home required"
                            folder.isPrivateSpace && isPrivateSpaceLocked -> "Locked"
                            else -> "${folder.apps.size} app${if (folder.apps.size == 1) "" else "s"}"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = tokens.mutedOnOverlay
                    )
                }

                if (folder.isPrivateSpace) {
                    ThemedActionPill(
                        label = when {
                            requiresDefaultHomeForPrivateSpace -> "Set Default"
                            isPrivateSpaceLocked -> "Unlock"
                            else -> "Lock"
                        },
                        primary = isPrivateSpaceLocked || requiresDefaultHomeForPrivateSpace,
                        onClick = {
                            if (requiresDefaultHomeForPrivateSpace) onRequestDefaultHome() else onTogglePrivateSpaceLock()
                        }
                    )
                } else {
                val menuInteraction = remember { MutableInteractionSource() }
                val menuTriggerShape = rememberExpressivePressShape(
                    interactionSource = menuInteraction,
                    restingCorner = if (isFlat) 12.dp else 16.dp,
                    pressedCorner = 10.dp,
                    flatCorner = 12.dp
                )
                val menuCorner = adaptiveCardCorner(22.dp)
                val itemShape = RoundedCornerShape(if (isFlat) 10.dp else 14.dp)

                Box {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .semantics(mergeDescendants = true) {
                                contentDescription = "Category folder options"
                            }
                            .clickable(
                                interactionSource = menuInteraction,
                                indication = null,
                                onClick = {
                                    haptics.tap()
                                    onToggleMenu(true)
                                }
                            )
                    ) {
                        Surface(
                            shape = menuTriggerShape,
                            color = if (showMenu) MaterialTheme.colorScheme.primary else controls.inactive,
                            border = BorderStroke(
                                1.dp,
                                if (showMenu) MaterialTheme.colorScheme.primary else controls.border
                            ),
                            modifier = Modifier
                                .size(38.dp)
                                .tactilePressScale(menuInteraction, pressedScale = 0.92f)
                                .clip(menuTriggerShape)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreHoriz,
                                    contentDescription = null,
                                    tint = if (showMenu) MaterialTheme.colorScheme.onPrimary else controls.onInactive,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { onToggleMenu(false) },
                        shape = RoundedCornerShape(menuCorner),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.985f),
                        border = BorderStroke(1.dp, controls.border),
                        shadowElevation = 6.dp
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Organize apps",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = controls.onInactive,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = null,
                                    tint = controls.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                onToggleMenu(false)
                                onOrganizeApps()
                            },
                            modifier = Modifier
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .clip(itemShape)
                        )
                        if (onEditCategory != null && onDeleteCategory != null) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                color = controls.border.copy(alpha = 0.55f)
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Edit category",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = controls.onInactive,
                                        fontWeight = FontWeight.Medium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = null,
                                        tint = controls.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    onToggleMenu(false)
                                    onEditCategory()
                                },
                                modifier = Modifier
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                    .clip(itemShape)
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Delete category",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    onToggleMenu(false)
                                    onDeleteCategory()
                                },
                                modifier = Modifier
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                    .clip(itemShape)
                            )
                        }
                    }
                }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (folder.isPrivateSpace && (requiresDefaultHomeForPrivateSpace || isPrivateSpaceLocked || folder.apps.isEmpty())) {
                    item {
                        PrivateSpaceDrawerSection(
                            apps = folder.apps,
                            columns = columns,
                            isLocked = isPrivateSpaceLocked,
                            requiresDefaultHome = requiresDefaultHomeForPrivateSpace,
                            overrides = overrides,
                            appsRepository = appsRepository,
                            onToggleLock = onTogglePrivateSpaceLock,
                            onRequestDefaultHome = onRequestDefaultHome,
                            onLaunchApp = onLaunchApp,
                            onLongPressApp = onLongPressApp
                        )
                    }
                } else {
                    item {
                        AppRowsGrid(
                            apps = folder.apps,
                            columns = columns,
                            overrides = overrides,
                            appsRepository = appsRepository,
                            canDragToHome = canDragToHome,
                            onLaunchApp = onLaunchApp,
                            onLongPressApp = onLongPressApp,
                            onHoldStartApp = onHoldStartApp,
                            onHoldEndWithoutDrag = onHoldEndWithoutDrag,
                            onStartDragApp = onStartDragApp,
                            onMoveDragApp = onMoveDragApp,
                            onEndDragApp = onEndDragApp,
                            onCancelDragApp = onCancelDragApp
                        )
                    }
                }
            }
        }
    }
}
