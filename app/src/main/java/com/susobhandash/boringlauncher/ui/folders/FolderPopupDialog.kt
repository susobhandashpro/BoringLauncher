package com.susobhandash.boringlauncher.ui.folders

import androidx.activity.compose.PredictiveBackHandler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collect
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.Job
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.susobhandash.boringlauncher.core.model.FolderBackgroundPreset
import com.susobhandash.boringlauncher.core.model.FolderColorSwatches
import com.susobhandash.boringlauncher.core.model.FolderShapePreset
import com.susobhandash.boringlauncher.core.model.GridSpec
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.core.model.SurfaceStyle
import com.susobhandash.boringlauncher.data.apps.InstalledAppsRepository
import com.susobhandash.boringlauncher.data.db.AppOverrideEntity
import com.susobhandash.boringlauncher.data.db.FolderCoverStyle
import com.susobhandash.boringlauncher.data.db.FolderEntity
import com.susobhandash.boringlauncher.data.db.FolderItemEntity
import com.susobhandash.boringlauncher.data.db.HomePlacementEntity
import com.susobhandash.boringlauncher.data.db.PlacementContainer
import com.susobhandash.boringlauncher.ui.components.AppIconTile
import com.susobhandash.boringlauncher.ui.components.PinnedShortcutTile
import com.susobhandash.boringlauncher.core.model.FrostedGlassPolarity
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.ui.theme.FrostedGlassBackdropLayer
import com.susobhandash.boringlauncher.ui.theme.ProvideFrostedSurfaceContrast
import com.susobhandash.boringlauncher.ui.theme.ThemedActionPill
import com.susobhandash.boringlauncher.ui.theme.ThemedLauncherDialog
import com.susobhandash.boringlauncher.ui.theme.overlayFilterChipBorder
import com.susobhandash.boringlauncher.ui.theme.overlayFilterChipColors
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics
import com.susobhandash.boringlauncher.ui.theme.rememberExpressivePressShape
import com.susobhandash.boringlauncher.ui.theme.rememberFrostedLayerState
import com.susobhandash.boringlauncher.ui.theme.rememberResolvedSurfaceTokensAndBrushes
import com.susobhandash.boringlauncher.ui.theme.rememberSurfaceBrushes
import com.susobhandash.boringlauncher.ui.theme.tactilePressScale
import com.susobhandash.boringlauncher.ui.theme.toComposeShape
import kotlinx.coroutines.launch
import kotlin.math.ceil

/**
 * Interactive open-folder popup supporting:
 * - Paged custom popup grid (popupColumns × popupRows)
 * - Home-footprint resizing (spanCols × spanRows)
 * - Cover style, glyph/app-icon cover, custom folder shape, and custom folder background
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FolderPopupDialog(
    folder: FolderEntity,
    placement: HomePlacementEntity,
    folderItems: List<FolderItemEntity>,
    allApps: List<InstalledApp>,
    appsByKey: Map<String, InstalledApp>,
    overrides: Map<String, AppOverrideEntity>,
    activeHomeGrid: GridSpec,
    appsRepository: InstalledAppsRepository,
    sourceBoundsInWindow: Rect? = null,
    startInCustomizeMode: Boolean = false,
    onLaunchApp: (InstalledApp) -> Unit,
    onLaunchShortcut: (FolderItemEntity) -> Unit = {},
    onRemoveFolderItem: (FolderItemEntity) -> Unit,
    onAddAppToFolder: (InstalledApp) -> Unit,
    onUpdateFolder: (
        title: String?,
        coverStyle: FolderCoverStyle?,
        glyphKey: String?,
        customCoverAppKey: String?,
        popupColumns: Int?,
        popupRows: Int?,
        folderShape: FolderShapePreset?,
        backgroundStyle: FolderBackgroundPreset?,
        customBgColorArgb: Long?
    ) -> Unit,
    onResizeHomeFootprint: (newSpanCols: Int, newSpanRows: Int) -> Unit,
    onDismiss: () -> Unit,
    onVisibilityProgress: (Float) -> Unit = {}
) {
    val tokens = BoringThemeTokens.surfaces
    val haptics = rememberBoringHaptics()
    val scope = rememberCoroutineScope()
    var showCustomize by remember(folder.id, startInCustomizeMode) {
        mutableStateOf(startInCustomizeMode)
    }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showAddAppsDialog by remember { mutableStateOf(false) }
    var selectedItemForAction by remember { mutableStateOf<FolderMemberEntry?>(null) }

    val openProgress = remember(placement.id) { Animatable(0f) }
    val reducedEffects = BoringThemeTokens.reducedEffects
    val dismissDistancePx = with(LocalDensity.current) { 200.dp.toPx() }
    var dragProgress by remember(placement.id) { mutableStateOf<Float?>(null) }
    var transitionJob by remember(placement.id) { mutableStateOf<Job?>(null) }
    var isClosing by remember(placement.id) { mutableStateOf(false) }
    var rootBounds by remember { mutableStateOf<Rect?>(null) }
    var popupWidthPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(placement.id) {
        if (reducedEffects) openProgress.snapTo(1f) else openProgress.animateTo(
            targetValue = 1f,
            animationSpec = if (tokens.style == SurfaceStyle.MATERIAL) {
                tween(durationMillis = 150)
            } else {
                spring(
                    dampingRatio = if (tokens.style == SurfaceStyle.FLUID_EXPRESSIVE) 0.56f else 0.78f,
                    stiffness = Spring.StiffnessMediumLow
                )
            }
        )
    }

    fun requestClose(afterClose: () -> Unit = onDismiss) {
        if (isClosing) return
        isClosing = true
        transitionJob?.cancel()
        transitionJob = scope.launch {
            dragProgress?.let { openProgress.snapTo(it); dragProgress = null }
            if (reducedEffects) openProgress.snapTo(0f) else openProgress.animateTo(
                targetValue = 0f,
                animationSpec = if (tokens.style == SurfaceStyle.MATERIAL) {
                    tween(durationMillis = 120)
                } else {
                    spring(
                        dampingRatio = 0.88f,
                        stiffness = Spring.StiffnessMedium
                    )
                }
            )
            afterClose()
        }
    }

    PredictiveBackHandler(enabled = !showRenameDialog && !showAddAppsDialog && selectedItemForAction == null && !isClosing) { events ->
        transitionJob?.cancel()
        openProgress.stop()
        val start = openProgress.value
        try {
            events.collect { event -> openProgress.snapTo(start * (1f - event.progress)) }
            requestClose()
        } catch (cancelled: CancellationException) {
            transitionJob = scope.launch {
                if (reducedEffects) openProgress.snapTo(1f)
                else openProgress.animateTo(1f, spring(dampingRatio = 1f, stiffness = Spring.StiffnessMedium))
            }
            throw cancelled
        }
    }
    // Only the title/grip owns this gesture. App/folder contents retain scroll and drag ownership.
    val folderDismissGesture = Modifier.pointerInput(placement.id, reducedEffects, isClosing) {
        detectVerticalDragGestures(
            onDragStart = {
                transitionJob?.cancel()
                dragProgress = openProgress.value.coerceIn(0f, 1f)
                scope.launch { openProgress.stop() }
            },
            onVerticalDrag = { change, amount ->
                change.consume()
                dragProgress = ((dragProgress ?: openProgress.value) - amount / dismissDistancePx).coerceIn(0f, 1f)
            },
            onDragEnd = {
                if ((dragProgress ?: 1f) < 0.62f) requestClose()
                else transitionJob = scope.launch {
                    openProgress.snapTo(dragProgress ?: openProgress.value); dragProgress = null
                    if (reducedEffects) openProgress.snapTo(1f)
                    else openProgress.animateTo(1f, spring(dampingRatio = 1f))
                }
            },
            onDragCancel = {
                transitionJob = scope.launch {
                    openProgress.snapTo(dragProgress ?: openProgress.value); dragProgress = null
                    if (reducedEffects) openProgress.snapTo(1f)
                    else openProgress.animateTo(1f, spring(dampingRatio = 1f))
                }
            }
        )
    }

    val resolvedEntries = remember(folderItems, appsByKey) {
        resolveFolderMemberEntries(folderItems, appsByKey)
    }

    val coverStyle = FolderCoverStyle.entries.firstOrNull { it.name == folder.coverStyle }
        ?: FolderCoverStyle.PREVIEW_GRID
    val shapePreset = FolderShapePreset.entries.firstOrNull { it.name == folder.folderShape }
        ?: FolderShapePreset.ROUNDED
    val bgPreset = FolderBackgroundPreset.entries.firstOrNull { it.name == folder.backgroundStyle }
        ?: FolderBackgroundPreset.THEME_DEFAULT
    val isHomeFolder = placement.container == PlacementContainer.HOME.name

    val (folderBg, folderBorder, folderInk) = resolveFolderColors(folder)
    val useFrostedThemeBrush = bgPreset == FolderBackgroundPreset.THEME_DEFAULT ||
        bgPreset == FolderBackgroundPreset.TRANSPARENT ||
        bgPreset == FolderBackgroundPreset.OUTLINE
    val frostedState = if (useFrostedThemeBrush) rememberFrostedLayerState(hasLiveWindowBlur = true) else null
    val (_, brushes) = rememberResolvedSurfaceTokensAndBrushes(frostedState)
    val basePopupInk = if (bgPreset == FolderBackgroundPreset.TRANSPARENT ||
        bgPreset == FolderBackgroundPreset.OUTLINE ||
        bgPreset == FolderBackgroundPreset.THEME_DEFAULT
    ) {
        frostedState?.tokens?.contentOnOverlay ?: tokens.contentOnOverlay
    } else {
        folderInk
    }
    val popupShape = if (showCustomize || shapePreset in setOf(
            FolderShapePreset.CIRCLE,
            FolderShapePreset.CLOVER,
            FolderShapePreset.FLOWER,
            FolderShapePreset.HEXAGON
        )
    ) {
        RoundedCornerShape(32.dp)
    } else {
        shapePreset.toComposeShape(isExpandedFootprint = true)
    }

    val progress = (dragProgress ?: openProgress.value).coerceIn(0f, 1.15f)
    val clampedProgress = progress.coerceIn(0f, 1f)
    androidx.compose.runtime.SideEffect { onVisibilityProgress(clampedProgress) }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { onVisibilityProgress(1f) } }
    val targetCenter = rootBounds?.center ?: Offset.Zero
    val sourceCenter = sourceBoundsInWindow?.center ?: targetCenter
    val minScale = if (sourceBoundsInWindow != null && popupWidthPx > 1f) {
        (sourceBoundsInWindow.width / popupWidthPx).coerceIn(0.18f, 0.85f)
    } else {
        0.35f
    }
    val heroScale = lerp(minScale, 1f, progress)
    val heroOffsetX = (sourceCenter.x - targetCenter.x) * (1f - progress)
    val heroOffsetY = (sourceCenter.y - targetCenter.y) * (1f - progress)
    val cardAlpha = (clampedProgress / 0.22f).coerceIn(0f, 1f)
    val scrimColor = if (tokens.style == SurfaceStyle.FROSTED) {
        if (frostedState?.plan?.polarity == FrostedGlassPolarity.LIGHT_GLASS) {
            Color.Black.copy(alpha = 0.24f * clampedProgress)
        } else {
            Color(0x18FFFFFF).copy(alpha = 0.14f * clampedProgress)
        }
    } else {
        Color.Black.copy(alpha = 0.45f * clampedProgress)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { rootBounds = it.boundsInWindow() }
            .background(scrimColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { requestClose() }
            )
            .padding(horizontal = 20.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = popupShape,
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .heightIn(max = 620.dp)
                .onSizeChanged { popupWidthPx = it.width.toFloat() }
                .graphicsLayer {
                    translationX = heroOffsetX
                    translationY = heroOffsetY
                    scaleX = heroScale
                    scaleY = heroScale
                    alpha = cardAlpha
                }
                .clip(popupShape)
                .then(
                    if (useFrostedThemeBrush) {
                        Modifier.border(
                            width = if (tokens.style == SurfaceStyle.FROSTED) 0.9.dp else 1.dp,
                            brush = brushes.cardBorder,
                            shape = popupShape
                        )
                    } else {
                        Modifier
                            .background(folderBg)
                            .border(1.dp, folderBorder, popupShape)
                    }
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (useFrostedThemeBrush) Modifier.background(brushes.cardFill)
                        else Modifier
                    )
            ) {
                if (frostedState != null) {
                    FrostedGlassBackdropLayer(
                        modifier = Modifier.matchParentSize(),
                        hasLiveWindowBlur = true,
                        state = frostedState
                    )
                }
                val popupBody: @Composable () -> Unit = {
                    val popupInk = if (useFrostedThemeBrush) BoringThemeTokens.surfaces.contentOnOverlay else basePopupInk
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.then(folderDismissGesture)
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showRenameDialog = true }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = folder.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = popupInk,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Rename folder",
                            tint = popupInk.copy(alpha = 0.65f),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { showAddAppsDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Add app to folder",
                                tint = popupInk
                            )
                        }
                        IconButton(onClick = { showCustomize = !showCustomize }) {
                            Icon(
                                imageVector = if (showCustomize) Icons.Outlined.Check else Icons.Outlined.Tune,
                                contentDescription = "Customize folder",
                                tint = if (showCustomize) MaterialTheme.colorScheme.primary else popupInk
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = showCustomize,
                    transitionSpec = {
                        (fadeIn(tween(180))) togetherWith (fadeOut(tween(140)))
                    },
                    label = "folderContentMode"
                ) { customizing ->
                    if (customizing) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Folder Shape",
                                style = MaterialTheme.typography.labelLarge,
                                color = popupInk,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FolderShapePreset.entries.forEach { shapeOption ->
                                    val selected = shapeOption == shapePreset
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            haptics.segmentTick()
                                            onUpdateFolder(
                                                null, null, null, null, null, null,
                                                shapeOption, null, null
                                            )
                                        },
                                        label = { Text(shapeOption.displayName) },
                                        colors = overlayFilterChipColors(popupInk),
                                        border = overlayFilterChipBorder(selected = selected, ink = popupInk)
                                    )
                                }
                            }

                            Text(
                                text = "Folder Background",
                                style = MaterialTheme.typography.labelLarge,
                                color = popupInk,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FolderBackgroundPreset.entries.forEach { bgOption ->
                                    val selected = bgOption == bgPreset
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            haptics.segmentTick()
                                            val defaultSwatch = if (bgOption == FolderBackgroundPreset.CUSTOM_COLOR && folder.customBgColorArgb == null) {
                                                FolderColorSwatches.all.first().argb
                                            } else {
                                                null
                                            }
                                            onUpdateFolder(
                                                null, null, null, null, null, null,
                                                null, bgOption, defaultSwatch
                                            )
                                        },
                                        label = { Text(bgOption.displayName) },
                                        colors = overlayFilterChipColors(popupInk),
                                        border = overlayFilterChipBorder(selected = selected, ink = popupInk)
                                    )
                                }
                            }

                            if (bgPreset == FolderBackgroundPreset.CUSTOM_COLOR) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FolderColorSwatches.all.forEach { swatch ->
                                        val selected = folder.customBgColorArgb == swatch.argb
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color(swatch.argb.toInt()))
                                                .border(
                                                    width = if (selected) 2.5.dp else 1.dp,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else popupInk.copy(alpha = 0.35f),
                                                    shape = CircleShape
                                                )
                                                .clickable {
                                                    haptics.tap()
                                                    onUpdateFolder(
                                                        null, null, null, null, null, null,
                                                        null, FolderBackgroundPreset.CUSTOM_COLOR, swatch.argb
                                                    )
                                                }
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = popupInk.copy(alpha = 0.16f))
                            Text(
                                text = "Popup Grid Size",
                                style = MaterialTheme.typography.labelLarge,
                                color = popupInk,
                                fontWeight = FontWeight.SemiBold
                            )
                            FolderStepper(
                                label = "Columns",
                                value = folder.popupColumns,
                                min = 2,
                                max = 5,
                                inkColor = popupInk,
                                onChange = {
                                    haptics.tick()
                                    onUpdateFolder(null, null, null, null, it, null, null, null, null)
                                }
                            )
                            FolderStepper(
                                label = "Rows",
                                value = folder.popupRows,
                                min = 2,
                                max = 5,
                                inkColor = popupInk,
                                onChange = {
                                    haptics.tick()
                                    onUpdateFolder(null, null, null, null, null, it, null, null, null)
                                }
                            )

                            if (isHomeFolder) {
                                HorizontalDivider(color = popupInk.copy(alpha = 0.16f))
                                Text(
                                    text = "Home Screen Footprint",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = popupInk,
                                    fontWeight = FontWeight.SemiBold
                                )
                                FolderStepper(
                                    label = "Width (cells)",
                                    value = placement.spanCols,
                                    min = 1,
                                    max = activeHomeGrid.columns.coerceAtMost(4),
                                    inkColor = popupInk,
                                    onChange = {
                                        haptics.tick()
                                        onResizeHomeFootprint(it, placement.spanRows)
                                    }
                                )
                                FolderStepper(
                                    label = "Height (cells)",
                                    value = placement.spanRows,
                                    min = 1,
                                    max = activeHomeGrid.rows.coerceAtMost(4),
                                    inkColor = popupInk,
                                    onChange = {
                                        haptics.tick()
                                        onResizeHomeFootprint(placement.spanCols, it)
                                    }
                                )
                            }

                            HorizontalDivider(color = popupInk.copy(alpha = 0.16f))
                            Text(
                                text = "Cover Style",
                                style = MaterialTheme.typography.labelLarge,
                                color = popupInk,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FolderCoverStyle.entries.forEach { style ->
                                    val selected = style == coverStyle
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            haptics.segmentTick()
                                            onUpdateFolder(null, style, null, null, null, null, null, null, null)
                                        },
                                        label = { Text(style.displayName) },
                                        colors = overlayFilterChipColors(popupInk),
                                        border = overlayFilterChipBorder(selected = selected, ink = popupInk)
                                    )
                                }
                            }

                            if (coverStyle == FolderCoverStyle.GLYPH) {
                                Text(
                                    text = "Choose Glyph",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = popupInk.copy(alpha = 0.7f)
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FolderGlyphs.all.forEach { glyph ->
                                        val selected = (folder.glyphKey ?: "FOLDER") == glyph.key
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                popupInk.copy(alpha = 0.12f)
                                            },
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable {
                                                    haptics.tap()
                                                    onUpdateFolder(
                                                        null,
                                                        FolderCoverStyle.GLYPH,
                                                        glyph.key,
                                                        null, null, null, null, null, null
                                                    )
                                                }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = glyph.icon,
                                                    contentDescription = glyph.label,
                                                    tint = if (selected) {
                                                        MaterialTheme.colorScheme.onPrimary
                                                    } else {
                                                        popupInk
                                                    },
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            } else if (coverStyle == FolderCoverStyle.CUSTOM_ICON &&
                                resolvedEntries.any { it is FolderMemberEntry.App }
                            ) {
                                Text(
                                    text = "Cover App Icon",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = popupInk.copy(alpha = 0.7f)
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    resolvedEntries.filterIsInstance<FolderMemberEntry.App>().forEach { appEntry ->
                                        val app = appEntry.app
                                        val selected = folder.customCoverAppKey == app.appKey
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                haptics.segmentTick()
                                                onUpdateFolder(
                                                    null,
                                                    FolderCoverStyle.CUSTOM_ICON,
                                                    null,
                                                    app.appKey,
                                                    null, null, null, null, null
                                                )
                                            },
                                            label = { Text(app.label, maxLines = 1) },
                                            colors = overlayFilterChipColors(popupInk),
                                            border = overlayFilterChipBorder(selected = selected, ink = popupInk)
                                        )
                                    }
                                }
                            }
                        }
                    } else if (resolvedEntries.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Folder is empty. Tap + to add apps.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = popupInk.copy(alpha = 0.7f)
                            )
                        }
                    } else {
                        val perPage = (folder.popupColumns * folder.popupRows).coerceAtLeast(1)
                        val pageCount = ceil(resolvedEntries.size / perPage.toDouble()).toInt().coerceAtLeast(1)
                        val pagerState = rememberPagerState(pageCount = { pageCount })

                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxWidth()
                        ) { page ->
                            val start = page * perPage
                            val pageEntries = resolvedEntries.subList(
                                start,
                                (start + perPage).coerceAtMost(resolvedEntries.size)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (r in 0 until folder.popupRows) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        for (c in 0 until folder.popupColumns) {
                                            val slotIdx = r * folder.popupColumns + c
                                            val entry = pageEntries.getOrNull(slotIdx)
                                            if (entry != null) {
                                                val itemThreshold = (slotIdx * 0.04f).coerceAtMost(0.45f)
                                                val itemReveal = ((clampedProgress - itemThreshold) / (1f - itemThreshold))
                                                    .coerceIn(0f, 1f)
                                                val revealModifier = Modifier
                                                    .weight(1f)
                                                    .graphicsLayer {
                                                        val s = lerp(0.78f, 1f, itemReveal)
                                                        scaleX = s
                                                        scaleY = s
                                                        alpha = itemReveal
                                                    }
                                                when (entry) {
                                                    is FolderMemberEntry.App -> {
                                                        val app = entry.app
                                                        AppIconTile(
                                                            app = app,
                                                            override = overrides[app.appKey],
                                                            appsRepository = appsRepository,
                                                            labelColor = popupInk,
                                                            onClick = {
                                                                onLaunchApp(app)
                                                                onDismiss()
                                                            },
                                                            onLongPress = { selectedItemForAction = entry },
                                                            modifier = revealModifier
                                                        )
                                                    }
                                                    is FolderMemberEntry.Shortcut -> {
                                                        val item = entry.item
                                                        PinnedShortcutTile(
                                                            packageName = item.packageName,
                                                            shortcutId = item.activityName,
                                                            userSerial = item.userSerial,
                                                            label = entry.label,
                                                            appsRepository = appsRepository,
                                                            labelColor = popupInk,
                                                            enableLongPress = true,
                                                            onClick = {
                                                                onLaunchShortcut(item)
                                                                onDismiss()
                                                            },
                                                            onLongPress = { selectedItemForAction = entry },
                                                            modifier = revealModifier
                                                        )
                                                    }
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (pageCount > 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                repeat(pageCount) { index ->
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 3.dp)
                                            .size(if (index == pagerState.currentPage) 7.dp else 5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (index == pagerState.currentPage) {
                                                    popupInk
                                                } else {
                                                    popupInk.copy(alpha = 0.35f)
                                                }
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
                }
                if (frostedState != null) {
                    ProvideFrostedSurfaceContrast(frostedState.plan, popupBody)
                } else {
                    popupBody()
                }
            }
        }
    }

    if (showRenameDialog) {
        var titleDraft by remember(folder.title) { mutableStateOf(folder.title) }
        ThemedLauncherDialog(
            title = "Rename Folder",
            onDismiss = { showRenameDialog = false }
        ) {
            val dialogTokens = BoringThemeTokens.surfaces
            OutlinedTextField(
                value = titleDraft,
                onValueChange = { titleDraft = it },
                singleLine = true,
                label = { Text("Folder name", color = dialogTokens.mutedOnOverlay) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = dialogTokens.contentOnOverlay,
                    unfocusedTextColor = dialogTokens.contentOnOverlay,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = dialogTokens.cardBorder,
                    focusedContainerColor = dialogTokens.badgeContainer.copy(alpha = 0.45f),
                    unfocusedContainerColor = dialogTokens.badgeContainer.copy(alpha = 0.30f),
                    cursorColor = MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ThemedActionPill(
                    label = "Cancel",
                    onClick = { showRenameDialog = false }
                )
                Spacer(modifier = Modifier.width(8.dp))
                ThemedActionPill(
                    label = "Save",
                    primary = true,
                    enabled = titleDraft.isNotBlank(),
                    onClick = {
                        if (titleDraft.isNotBlank()) {
                            onUpdateFolder(
                                titleDraft.trim(),
                                null, null, null, null, null, null, null, null
                            )
                            showRenameDialog = false
                        }
                    }
                )
            }
        }
    }

    if (showAddAppsDialog) {
        val visuals = BoringThemeTokens.visuals
        val existingKeys = remember(resolvedEntries) {
            resolvedEntries.filterIsInstance<FolderMemberEntry.App>().map { it.app.appKey }.toSet()
        }
        var appFilter by remember { mutableStateOf("") }
        val candidates = remember(allApps, existingKeys, appFilter, overrides) {
            val trimmed = appFilter.trim()
            allApps.filter { app ->
                val resolvedName = overrides[app.appKey]?.customLabel ?: app.label
                app.appKey !in existingKeys &&
                    (trimmed.isEmpty() || resolvedName.contains(trimmed, ignoreCase = true))
            }
        }
        ThemedLauncherDialog(
            title = "Add App to ${folder.title}",
            onDismiss = { showAddAppsDialog = false }
        ) {
            OutlinedTextField(
                value = appFilter,
                onValueChange = { appFilter = it },
                singleLine = true,
                placeholder = { Text("Filter apps", color = tokens.mutedOnOverlay) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = tokens.mutedOnOverlay
                    )
                },
                trailingIcon = if (appFilter.isNotEmpty()) {
                    {
                        IconButton(onClick = { appFilter = "" }) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Clear",
                                tint = tokens.mutedOnOverlay
                            )
                        }
                    }
                } else null,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = tokens.contentOnOverlay,
                    unfocusedTextColor = tokens.contentOnOverlay,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = tokens.cardBorder,
                    focusedContainerColor = tokens.badgeContainer.copy(alpha = 0.45f),
                    unfocusedContainerColor = tokens.badgeContainer.copy(alpha = 0.30f),
                    cursorColor = MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(310.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                items(candidates, key = { it.appKey }) { app ->
                    val override = overrides[app.appKey]
                    val resolvedLabel = override?.customLabel ?: app.label
                    val renderConfig = visuals.renderConfigFor(
                        customIconPack = override?.customIconPack,
                        customIconDrawable = override?.customIconDrawable
                    )
                    val appIcon by produceState<ImageBitmap?>(
                        initialValue = null,
                        key1 = app.appKey,
                        key2 = renderConfig
                    ) {
                        value = appsRepository.getAppIcon(app.appKey, renderConfig)
                    }
                    val rowInteraction = remember { MutableInteractionSource() }
                    val rowShape = rememberExpressivePressShape(
                        interactionSource = rowInteraction,
                        restingCorner = 16.dp,
                        pressedCorner = 10.dp
                    )

                    Surface(
                        shape = rowShape,
                        color = tokens.badgeContainer.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, tokens.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .tactilePressScale(rowInteraction, pressedScale = 0.96f)
                            .clip(rowShape)
                            .clickable(
                                interactionSource = rowInteraction,
                                indication = null
                            ) {
                                onAddAppToFolder(app)
                                showAddAppsDialog = false
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(visuals.iconShape)
                                    .background(tokens.badgeContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                if (appIcon != null) {
                                    Image(
                                        bitmap = appIcon!!,
                                        contentDescription = resolvedLabel,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        text = resolvedLabel.take(1).uppercase(),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = tokens.contentOnOverlay,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Text(
                                text = resolvedLabel,
                                style = MaterialTheme.typography.bodyLarge,
                                color = tokens.contentOnOverlay,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Add",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                ThemedActionPill(
                    label = "Close",
                    onClick = { showAddAppsDialog = false }
                )
            }
        }
    }

    selectedItemForAction?.let { entry ->
        val itemLabel = when (entry) {
            is FolderMemberEntry.App -> overrides[entry.app.appKey]?.customLabel ?: entry.app.label
            is FolderMemberEntry.Shortcut -> entry.label
        }
        ThemedLauncherDialog(
            title = itemLabel,
            subtitle = "Remove $itemLabel from ${folder.title}?",
            onDismiss = { selectedItemForAction = null }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ThemedActionPill(
                    label = "Cancel",
                    onClick = { selectedItemForAction = null }
                )
                Spacer(modifier = Modifier.width(8.dp))
                ThemedActionPill(
                    label = "Remove",
                    destructive = true,
                    onClick = {
                        onRemoveFolderItem(entry.item)
                        selectedItemForAction = null
                    }
                )
            }
        }
    }
}

@Composable
private fun FolderStepper(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    inkColor: Color,
    onChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = inkColor
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { if (value > min) onChange(value - 1) },
                enabled = value > min
            ) {
                Icon(
                    imageVector = Icons.Outlined.Remove,
                    contentDescription = "Decrease $label",
                    tint = inkColor
                )
            }
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleSmall,
                color = inkColor,
                fontWeight = FontWeight.SemiBold
            )
            IconButton(
                onClick = { if (value < max) onChange(value + 1) },
                enabled = value < max
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Increase $label",
                    tint = inkColor
                )
            }
        }
    }
}
