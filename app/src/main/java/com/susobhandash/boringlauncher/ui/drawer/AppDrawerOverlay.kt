package com.susobhandash.boringlauncher.ui.drawer

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.susobhandash.boringlauncher.core.model.AppCategoryMapper
import com.susobhandash.boringlauncher.core.model.DeviceFormFactor
import com.susobhandash.boringlauncher.core.model.DrawerViewMode
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.core.model.LetterSection
import com.susobhandash.boringlauncher.core.model.SurfaceStyle
import com.susobhandash.boringlauncher.data.apps.InstalledAppsRepository
import com.susobhandash.boringlauncher.data.db.AppCategoryEntity
import com.susobhandash.boringlauncher.data.db.AppOverrideEntity
import com.susobhandash.boringlauncher.ui.components.AppIconTile
import com.susobhandash.boringlauncher.ui.home.DraggablePlacementBox
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.ui.theme.rememberExpressivePressShape
import com.susobhandash.boringlauncher.ui.theme.rememberSurfaceBrushes
import com.susobhandash.boringlauncher.ui.theme.tactilePressScale
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class DrawerMode {
    ALPHABETICAL,
    CATEGORIES,
    HIDDEN
}

/**
 * Refined swipe-up app drawer:
 * - Default A–Z/# view with right-edge vertical index scroller (tap or scrub) and editorial section dividers
 * - Categorized view with batch Category Organizer and thumb-reachable bottom category bar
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
    isDraggingOut: Boolean,
    onSelectViewMode: (DrawerViewMode) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    onStartDragApp: (InstalledApp, Offset) -> Unit,
    onMoveDragApp: (Offset) -> Unit,
    onEndDragApp: (Offset) -> Unit,
    onCreateCategory: (String) -> Unit,
    onRenameCategory: (Long, String) -> Unit,
    onDeleteCategory: (Long) -> Unit,
    onAssignCategoriesBatch: (Map<String, Long?>) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(enabled = true) { onDismiss() }

    val tokens = BoringThemeTokens.surfaces
    val brushes = rememberSurfaceBrushes(tokens)
    val columns = if (formFactor == DeviceFormFactor.TABLET) 6 else 4
    var mode by remember {
        mutableStateOf(
            if (preferredViewMode == DrawerViewMode.CATEGORIES) {
                DrawerMode.CATEGORIES
            } else {
                DrawerMode.ALPHABETICAL
            }
        )
    }

    LaunchedEffect(preferredViewMode) {
        if (mode != DrawerMode.HIDDEN) {
            val target = if (preferredViewMode == DrawerViewMode.CATEGORIES) {
                DrawerMode.CATEGORIES
            } else {
                DrawerMode.ALPHABETICAL
            }
            if (mode != target) mode = target
        }
    }

    val visibleApps = remember(apps, overrides) {
        apps.filter { overrides[it.appKey]?.isHidden != true }
    }
    val hiddenApps = remember(apps, overrides) {
        apps.filter { overrides[it.appKey]?.isHidden == true }
    }

    val letterSections = remember(visibleApps) {
        AppCategoryMapper.groupAlphabetically(visibleApps)
    }

    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var showUncategorized by remember { mutableStateOf(false) }

    LaunchedEffect(categories) {
        if (selectedCategoryId != null && categories.none { it.id == selectedCategoryId }) {
            selectedCategoryId = categories.firstOrNull()?.id
        } else if (selectedCategoryId == null && !showUncategorized && categories.isNotEmpty()) {
            selectedCategoryId = categories.first().id
        }
    }

    var showCreateCategoryDialog by remember { mutableStateOf(false) }
    var showOrganizerSheet by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<AppCategoryEntity?>(null) }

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

    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 96.dp.toPx() }
    var pullDownPx by remember { mutableFloatStateOf(0f) }
    val animatedPullPx by animateFloatAsState(
        targetValue = pullDownPx,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "drawerPull"
    )

    val pullToDismissConnection = remember(dismissThresholdPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (pullDownPx > 0f && available.y < 0f) {
                    val consumedY = available.y.coerceAtLeast(-pullDownPx)
                    pullDownPx = (pullDownPx + consumedY).coerceAtLeast(0f)
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    pullDownPx = (pullDownPx + available.y * 0.7f).coerceAtMost(dismissThresholdPx * 2.2f)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pullDownPx >= dismissThresholdPx || (pullDownPx > 24f && available.y > 900f)) {
                    pullDownPx = 0f
                    onDismiss()
                    return available
                }
                pullDownPx = 0f
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (pullDownPx >= dismissThresholdPx) {
                    pullDownPx = 0f
                    onDismiss()
                } else {
                    pullDownPx = 0f
                }
                return Velocity.Zero
            }
        }
    }

    val pullAlpha = (1f - (animatedPullPx / (dismissThresholdPx * 2.5f))).coerceIn(0.6f, 1f)
    val drawerVisualAlpha = if (isDraggingOut) 0f else pullAlpha
    val drawerShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
            .offset { IntOffset(0, animatedPullPx.roundToInt()) }
            .alpha(drawerVisualAlpha)
            .clip(drawerShape)
            .background(brushes.cardFill)
            .nestedScroll(pullToDismissConnection)
    ) {
        Surface(
            color = Color.Transparent,
            shape = drawerShape,
            border = BorderStroke(1.dp, brushes.cardBorder),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (formFactor == DeviceFormFactor.TABLET) 1040.dp else 560.dp)
                    .padding(horizontal = if (formFactor == DeviceFormFactor.TABLET) 28.dp else 16.dp)
            ) {
                DrawerTopHeader(
                    mode = mode,
                    hiddenCount = hiddenApps.size,
                    onSelectMode = { nextMode ->
                        mode = nextMode
                        when (nextMode) {
                            DrawerMode.ALPHABETICAL -> onSelectViewMode(DrawerViewMode.ALPHABETICAL)
                            DrawerMode.CATEGORIES -> onSelectViewMode(DrawerViewMode.CATEGORIES)
                            DrawerMode.HIDDEN -> Unit
                        }
                    },
                    onPullDownDelta = { delta ->
                        pullDownPx = (pullDownPx + delta * 0.7f).coerceIn(0f, dismissThresholdPx * 2.2f)
                    },
                    onPullRelease = {
                        if (pullDownPx >= dismissThresholdPx) {
                            pullDownPx = 0f
                            onDismiss()
                        } else {
                            pullDownPx = 0f
                        }
                    }
                )

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    AnimatedContent(
                        targetState = mode,
                        transitionSpec = {
                            fadeIn(tween(180)) togetherWith fadeOut(tween(130))
                        },
                        label = "drawerModeContent"
                    ) { activeMode ->
                        when (activeMode) {
                        DrawerMode.ALPHABETICAL -> {
                            Row(modifier = Modifier.fillMaxSize()) {
                                LazyColumn(
                                    state = listState,
                                    contentPadding = PaddingValues(top = 6.dp, bottom = 20.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    items(letterSections.size, key = { letterSections[it].letter }) { sectionIndex ->
                                        val section = letterSections[sectionIndex]
                                        val isSectionActive = sectionIndex == activeLetterIndex
                                        val badgeColor by animateColorAsState(
                                            targetValue = if (isSectionActive) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                            } else {
                                                tokens.badgeContainer
                                            },
                                            animationSpec = tween(220),
                                            label = "drawerSectionBadgeColor"
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.padding(horizontal = 4.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(9.dp),
                                                    color = badgeColor,
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (isSectionActive) MaterialTheme.colorScheme.primary else tokens.cardBorder
                                                    )
                                                ) {
                                                    Text(
                                                        text = section.letter.toString(),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (isSectionActive) MaterialTheme.colorScheme.primary else tokens.contentOnOverlay,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                                    )
                                                }
                                                HorizontalDivider(
                                                    color = tokens.cardBorder.copy(alpha = 0.5f),
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            AppRowsGrid(
                                                apps = section.apps,
                                                columns = columns,
                                                overrides = overrides,
                                                appsRepository = appsRepository,
                                                canDragToHome = !isDraggingOut,
                                                onLaunchApp = onLaunchApp,
                                                onLongPressApp = onLongPressApp,
                                                onStartDragApp = onStartDragApp,
                                                onMoveDragApp = onMoveDragApp,
                                                onEndDragApp = onEndDragApp
                                            )
                                        }
                                    }
                                }

                                if (letterSections.isNotEmpty()) {
                                    Spacer(modifier = Modifier.width(4.dp))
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
                                        }
                                    )
                                }
                            }
                        }

                        DrawerMode.CATEGORIES -> {
                            val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }
                            val categoryApps = remember(
                                visibleApps,
                                overrides,
                                selectedCategoryId,
                                showUncategorized
                            ) {
                                if (showUncategorized) {
                                    visibleApps.filter { overrides[it.appKey]?.categoryId == null }
                                } else {
                                    visibleApps.filter {
                                        overrides[it.appKey]?.categoryId == selectedCategoryId
                                    }
                                }
                            }

                            Column(modifier = Modifier.fillMaxSize()) {
                                // Quick header with current category count & 1-tap batch Organize button
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp, bottom = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (showUncategorized) "Other" else selectedCategory?.name.orEmpty(),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = tokens.contentOnOverlay,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${categoryApps.size} app${if (categoryApps.size == 1) "" else "s"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.mutedOnOverlay
                                        )
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (!showUncategorized && selectedCategory != null) {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = tokens.badgeContainer,
                                                border = BorderStroke(1.dp, tokens.cardBorder),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable { editingCategory = selectedCategory }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Edit,
                                                    contentDescription = "Rename or delete category",
                                                    tint = tokens.contentOnOverlay,
                                                    modifier = Modifier
                                                        .padding(8.dp)
                                                        .size(16.dp)
                                                )
                                            }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { showOrganizerSheet = true }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Tune,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = "Organize",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }

                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    if (categoryApps.isEmpty()) {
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
                                                if (pullDownPx >= dismissThresholdPx) {
                                                    pullDownPx = 0f
                                                    onDismiss()
                                                } else {
                                                    pullDownPx = 0f
                                                }
                                            }
                                        )
                                    } else {
                                        LazyColumn(
                                            contentPadding = PaddingValues(vertical = 8.dp),
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            item {
                                                AppRowsGrid(
                                                    apps = categoryApps,
                                                    columns = columns,
                                                    overrides = overrides,
                                                    appsRepository = appsRepository,
                                                    canDragToHome = !isDraggingOut,
                                                    onLaunchApp = onLaunchApp,
                                                    onLongPressApp = onLongPressApp,
                                                    onStartDragApp = onStartDragApp,
                                                    onMoveDragApp = onMoveDragApp,
                                                    onEndDragApp = onEndDragApp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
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
                                        if (pullDownPx >= dismissThresholdPx) {
                                            pullDownPx = 0f
                                            onDismiss()
                                        } else {
                                            pullDownPx = 0f
                                        }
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
                                            onEndDragApp = onEndDragApp
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                }

                // Floating bottom category capsule bar
                if (mode == DrawerMode.CATEGORIES) {
                    val hasUncategorized = remember(visibleApps, overrides) {
                        visibleApps.any { overrides[it.appKey]?.categoryId == null }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp)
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                items(categories, key = { it.id }) { category ->
                                    val selected = !showUncategorized && category.id == selectedCategoryId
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
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = pillBg,
                                        modifier = Modifier
                                            .tactilePressScale(pillInteraction, pressedScale = 0.92f)
                                            .graphicsLayer {
                                                scaleX = pillScale
                                                scaleY = pillScale
                                            }
                                            .clip(RoundedCornerShape(18.dp))
                                            .combinedClickable(
                                                interactionSource = pillInteraction,
                                                indication = null,
                                                onClick = {
                                                    showUncategorized = false
                                                    selectedCategoryId = category.id
                                                },
                                                onLongClick = { editingCategory = category }
                                            )
                                    ) {
                                        Text(
                                            text = category.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                tokens.contentOnOverlay
                                            },
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                                        )
                                    }
                                }

                                if (hasUncategorized) {
                                    item(key = "uncategorized") {
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = if (showUncategorized) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                Color.Transparent
                                            },
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(18.dp))
                                                .clickable {
                                                    showUncategorized = true
                                                    selectedCategoryId = null
                                                }
                                        ) {
                                            Text(
                                                text = "Other",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (showUncategorized) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    tokens.contentOnOverlay
                                                },
                                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                                            )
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
                                            .clickable { showCreateCategoryDialog = true }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Add,
                                                contentDescription = "New category",
                                                tint = tokens.contentOnOverlay,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "New",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = tokens.contentOnOverlay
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

    if (showOrganizerSheet) {
        CategoryOrganizerSheet(
            apps = visibleApps,
            categories = categories,
            overrides = overrides,
            appsRepository = appsRepository,
            initialCategoryId = selectedCategoryId,
            onCreateCategory = onCreateCategory,
            onApplyBatch = onAssignCategoriesBatch,
            onDismiss = { showOrganizerSheet = false }
        )
    }

    if (showCreateCategoryDialog) {
        CategoryNameDialog(
            title = "New Category",
            initialName = "",
            confirmLabel = "Create",
            onConfirm = { name ->
                onCreateCategory(name)
                showCreateCategoryDialog = false
            },
            onDismiss = { showCreateCategoryDialog = false }
        )
    }

    editingCategory?.let { category ->
        CategoryNameDialog(
            title = "Edit Category",
            initialName = category.name,
            confirmLabel = "Save",
            onConfirm = { newName ->
                onRenameCategory(category.id, newName)
                editingCategory = null
            },
            onDelete = {
                onDeleteCategory(category.id)
                editingCategory = null
            },
            onDismiss = { editingCategory = null }
        )
    }
}

@Composable
private fun DrawerIndexScrollerRail(
    sections: List<LetterSection>,
    activeIndex: Int,
    scrubbingIndex: Int?,
    onScrubIndex: (Int?) -> Unit,
    onTapIndex: (Int) -> Unit
) {
    val tokens = BoringThemeTokens.surfaces
    val haptic = LocalHapticFeedback.current
    var railHeightPx by remember { mutableIntStateOf(0) }
    var lastHapticIndex by remember { mutableIntStateOf(-1) }

    Box(
        contentAlignment = Alignment.CenterEnd,
        modifier = Modifier.fillMaxHeight()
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
                            text = sections[scrubbingIndex!!].letter.toString(),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = tokens.badgeContainer.copy(alpha = 0.72f),
                border = BorderStroke(0.8.dp, tokens.cardBorder),
                modifier = Modifier
                    .width(28.dp)
                    .fillMaxHeight()
                    .padding(vertical = 8.dp)
                    .onSizeChanged { railHeightPx = it.height }
                    .pointerInput(sections) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            val count = sections.size.coerceAtLeast(1)
                            fun indexForY(y: Float): Int {
                                val h = railHeightPx.toFloat().coerceAtLeast(1f)
                                return ((y / h) * count).toInt().coerceIn(0, count - 1)
                            }

                            var dragged = false
                            val startIdx = indexForY(down.position.y)
                            lastHapticIndex = startIdx
                            onScrubIndex(startIdx)

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    val finalIdx = indexForY(change.position.y)
                                    if (!dragged) {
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
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onScrubIndex(nextIdx)
                            }
                        }
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    sections.forEachIndexed { index, section ->
                        val isActive = index == activeIndex
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isActive) MaterialTheme.colorScheme.primary else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = section.letter.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActive) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    tokens.mutedOnOverlay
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
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
private fun DrawerTopHeader(
    mode: DrawerMode,
    hiddenCount: Int,
    onSelectMode: (DrawerMode) -> Unit,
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = tokens.badgeContainer,
                border = BorderStroke(1.dp, tokens.cardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ModePill(
                        label = "A–Z",
                        selected = mode == DrawerMode.ALPHABETICAL,
                        onClick = { onSelectMode(DrawerMode.ALPHABETICAL) }
                    )
                    ModePill(
                        label = "Categories",
                        selected = mode == DrawerMode.CATEGORIES,
                        onClick = { onSelectMode(DrawerMode.CATEGORIES) }
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (mode == DrawerMode.HIDDEN) {
                    MaterialTheme.colorScheme.primary
                } else {
                    tokens.badgeContainer
                },
                border = BorderStroke(1.dp, tokens.cardBorder),
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        onSelectMode(
                            if (mode == DrawerMode.HIDDEN) DrawerMode.ALPHABETICAL else DrawerMode.HIDDEN
                        )
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VisibilityOff,
                        contentDescription = "Hidden apps",
                        tint = if (mode == DrawerMode.HIDDEN) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            tokens.contentOnOverlay
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (hiddenCount > 0) "Hidden ($hiddenCount)" else "Hidden",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (mode == DrawerMode.HIDDEN) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            tokens.contentOnOverlay
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = BoringThemeTokens.surfaces
    val isExpressive = tokens.style == SurfaceStyle.FLUID_EXPRESSIVE
    val isFlat = tokens.style == SurfaceStyle.MATERIAL
    val interactionSource = remember { MutableInteractionSource() }
    val pillShape = rememberExpressivePressShape(
        interactionSource = interactionSource,
        restingCorner = 15.dp,
        pressedCorner = 9.dp
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = if (isFlat) tween(90) else spring(stiffness = Spring.StiffnessMediumLow),
        label = "modePillBg"
    )
    val fgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else tokens.contentOnOverlay,
        animationSpec = if (isFlat) tween(90) else tween(200),
        label = "modePillFg"
    )

    Surface(
        shape = pillShape,
        color = bgColor,
        modifier = Modifier
            .then(
                if (isExpressive) Modifier.tactilePressScale(interactionSource, pressedScale = 0.93f)
                else Modifier
            )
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
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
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
    onStartDragApp: (InstalledApp, Offset) -> Unit,
    onMoveDragApp: (Offset) -> Unit,
    onEndDragApp: (Offset) -> Unit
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
                        DraggablePlacementBox(
                            enabled = true,
                            placementKey = app.appKey,
                            onLongPress = { onLongPressApp(app) },
                            onDragStart = { pos -> onStartDragApp(app, pos) },
                            onDragMove = onMoveDragApp,
                            onDragEnd = onEndDragApp,
                            modifier = Modifier.weight(1f)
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
internal fun CategoryNameDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text("Category name") }
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank()) onConfirm(name.trim()) },
                enabled = name.isNotBlank()
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}
