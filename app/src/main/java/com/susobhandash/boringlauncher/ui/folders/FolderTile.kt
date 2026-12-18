package com.susobhandash.boringlauncher.ui.folders

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.susobhandash.boringlauncher.core.model.AppKey
import com.susobhandash.boringlauncher.core.model.FolderBackgroundPreset
import com.susobhandash.boringlauncher.core.model.FolderShapePreset
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.core.model.SurfaceStyle
import com.susobhandash.boringlauncher.data.apps.InstalledAppsRepository
import com.susobhandash.boringlauncher.data.db.AppOverrideEntity
import com.susobhandash.boringlauncher.data.db.FolderCoverStyle
import com.susobhandash.boringlauncher.data.db.FolderEntity
import com.susobhandash.boringlauncher.data.db.FolderItemEntity
import com.susobhandash.boringlauncher.data.db.PlacementItemType
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.ui.theme.FrostedGlassBackdropLayer
import com.susobhandash.boringlauncher.ui.theme.ProvideFrostedSurfaceContrast
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics
import com.susobhandash.boringlauncher.ui.theme.rememberExpressivePressShape
import com.susobhandash.boringlauncher.ui.theme.rememberFrostedLayerState
import com.susobhandash.boringlauncher.ui.theme.rememberResolvedSurfaceTokensAndBrushes
import com.susobhandash.boringlauncher.ui.theme.rememberSurfaceBrushes
import com.susobhandash.boringlauncher.ui.theme.tactilePressScale
import com.susobhandash.boringlauncher.ui.theme.toComposeShape
import com.susobhandash.boringlauncher.ui.theme.withContrastWallpaperShadow
import com.susobhandash.boringlauncher.ui.theme.withWallpaperShadow
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Resolves the background fill, border, and ink color for a folder based on its custom appearance settings.
 */
@Composable
fun resolveFolderColors(folder: FolderEntity): Triple<Color, Color, Color> {
    val tokens = BoringThemeTokens.surfaces
    val bgPreset = FolderBackgroundPreset.entries
        .firstOrNull { it.name == folder.backgroundStyle }
        ?: FolderBackgroundPreset.THEME_DEFAULT

    return when (bgPreset) {
        FolderBackgroundPreset.THEME_DEFAULT -> Triple(
            tokens.cardContainer,
            tokens.cardBorder,
            tokens.contentOnOverlay
        )

        FolderBackgroundPreset.TRANSPARENT -> {
            val ink = if (tokens.style == SurfaceStyle.FROSTED) tokens.contentOnOverlay else Color.White
            Triple(Color.Transparent, Color.Transparent, ink)
        }

        FolderBackgroundPreset.OUTLINE -> {
            val ink = if (tokens.style == SurfaceStyle.FROSTED) tokens.contentOnOverlay else Color.White
            Triple(Color.Transparent, ink.copy(alpha = 0.48f), ink)
        }

        FolderBackgroundPreset.DARK_MATTE -> Triple(
            Color(0xD915161A),
            Color.White.copy(alpha = 0.20f),
            Color(0xFFF4F4F6)
        )

        FolderBackgroundPreset.LIGHT_MATTE -> Triple(
            Color(0xE8F3F4F7),
            Color.Black.copy(alpha = 0.14f),
            Color(0xFF16171B)
        )

        FolderBackgroundPreset.ACCENT_TINT -> Triple(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f),
            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
            MaterialTheme.colorScheme.onPrimaryContainer
        )

        FolderBackgroundPreset.CUSTOM_COLOR -> {
            val fill = folder.customBgColorArgb?.let { Color(it.toInt()) } ?: tokens.cardContainer
            val ink = if (fill.luminance() > 0.55f) Color(0xFF16171B) else Color(0xFFF6F7FA)
            val border = ink.copy(alpha = 0.24f)
            Triple(fill, border, ink)
        }
    }
}

/**
 * Resolved item inside a folder: either an installed app or a pinned browser/app shortcut.
 */
sealed interface FolderMemberEntry {
    val item: FolderItemEntity

    data class App(
        override val item: FolderItemEntity,
        val app: InstalledApp
    ) : FolderMemberEntry

    data class Shortcut(
        override val item: FolderItemEntity,
        val label: String
    ) : FolderMemberEntry
}

fun resolveFolderMemberEntries(
    folderItems: List<FolderItemEntity>,
    appsByKey: Map<String, InstalledApp>
): List<FolderMemberEntry> {
    return folderItems.mapNotNull { item ->
        if (item.itemType == PlacementItemType.SHORTCUT.name) {
            val label = item.customLabel?.takeIf { it.isNotBlank() } ?: item.packageName
            FolderMemberEntry.Shortcut(item = item, label = label)
        } else {
            val key = AppKey.build(item.userSerial, item.packageName, item.activityName)
            val app = appsByKey[key] ?: return@mapNotNull null
            FolderMemberEntry.App(item = item, app = app)
        }
    }
}

/**
 * Home or Dock folder tile with:
 * - Folder labels rendered cleanly *inside* the folder border so neighboring grid items stay aligned
 * - Custom per-folder shape and background styles
 * - Preview grid, minimalist glyph, or custom app-icon covers
 */
@Composable
fun FolderTile(
    folder: FolderEntity,
    memberEntries: List<FolderMemberEntry>,
    overrides: Map<String, AppOverrideEntity>,
    appsRepository: InstalledAppsRepository,
    spanCols: Int,
    spanRows: Int,
    showLabel: Boolean,
    isMoveSource: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
    enableClickModifier: Boolean = true,
    enableRotaryDirectLaunch: Boolean = false,
    enablePreviewDirectLaunch: Boolean = false,
    onLaunchMemberApp: ((InstalledApp) -> Unit)? = null,
    onLaunchMemberShortcut: ((FolderItemEntity) -> Unit)? = null
) {
    val visualTokens = BoringThemeTokens.visuals
    val interactionSource = remember { MutableInteractionSource() }
    val coverStyle = FolderCoverStyle.entries.firstOrNull { it.name == folder.coverStyle }
        ?: FolderCoverStyle.PREVIEW_GRID
    val shapePreset = FolderShapePreset.entries.firstOrNull { it.name == folder.folderShape }
        ?: FolderShapePreset.ROUNDED
    val bgPreset = FolderBackgroundPreset.entries.firstOrNull { it.name == folder.backgroundStyle }
        ?: FolderBackgroundPreset.THEME_DEFAULT
    val useThemeBrush = bgPreset == FolderBackgroundPreset.THEME_DEFAULT
    val frostedState = if (useThemeBrush) rememberFrostedLayerState() else null
    val (tokens, brushes) = rememberResolvedSurfaceTokensAndBrushes(frostedState)
    val visuals = visualTokens
    val isExpandedFootprint = spanCols > 1 || spanRows > 1
    val shape = if (shapePreset == FolderShapePreset.ROUNDED &&
        !isExpandedFootprint &&
        tokens.style == SurfaceStyle.FLUID_EXPRESSIVE
    ) {
        rememberExpressivePressShape(interactionSource, restingCorner = 20.dp, pressedCorner = 12.dp)
    } else {
        shapePreset.toComposeShape(isExpandedFootprint)
    }

    val (bgColor, defaultBorderColor, baseInkColor) = resolveFolderColors(folder)
    val isSymmetricShape = shapePreset in setOf(
        FolderShapePreset.CIRCLE,
        FolderShapePreset.TEARDROP,
        FolderShapePreset.PEBBLE,
        FolderShapePreset.CLOVER,
        FolderShapePreset.FLOWER,
        FolderShapePreset.HEXAGON
    )
    val isInteractiveRotary = coverStyle == FolderCoverStyle.ROTARY_DIAL &&
        isExpandedFootprint &&
        enableRotaryDirectLaunch &&
        (onLaunchMemberApp != null || onLaunchMemberShortcut != null)
    val shapeSizeModifier = when {
        !isExpandedFootprint && isSymmetricShape && spanCols == spanRows ->
            Modifier.aspectRatio(1f, matchHeightConstraintsFirst = true)
        shapePreset == FolderShapePreset.PILL && !isExpandedFootprint ->
            Modifier.fillMaxWidth().fillMaxHeight(0.80f)
        else -> Modifier.fillMaxSize()
    }
    val containerModifier = Modifier
        .padding(if (isExpandedFootprint) 2.dp else 4.dp)
        .then(shapeSizeModifier)
        .tactilePressScale(interactionSource, pressedScale = 0.94f)
        .clip(shape)
        .then(
            if (useThemeBrush) {
                Modifier.background(brushes.cardFill)
            } else {
                Modifier.background(bgColor)
            }
        )
        .then(
            when {
                isMoveSource -> Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
                useThemeBrush -> Modifier.border(1.dp, brushes.cardBorder, shape)
                else -> Modifier.border(1.dp, defaultBorderColor, shape)
            }
        )
        .then(
            if (enableClickModifier && !isInteractiveRotary) {
                Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
            } else {
                Modifier
            }
        )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = shape,
            color = Color.Transparent,
            modifier = containerModifier
        ) {
            if (frostedState != null) {
                FrostedGlassBackdropLayer(
                    modifier = Modifier.fillMaxSize(),
                    panel = true,
                    state = frostedState
                )
            }
            val folderBody: @Composable () -> Unit = {
                val inkColor = if (useThemeBrush) BoringThemeTokens.surfaces.contentOnOverlay else baseInkColor
                if (isExpandedFootprint && coverStyle == FolderCoverStyle.ROTARY_DIAL) {
                    RotaryDialFolderBody(
                        folder = folder,
                        memberEntries = memberEntries,
                        overrides = overrides,
                        appsRepository = appsRepository,
                        inkColor = inkColor,
                        showLabel = showLabel,
                        isExpandedFootprint = true,
                        enableDirectLaunch = isInteractiveRotary,
                        onOpenPopup = onClick,
                        onLaunchMemberApp = onLaunchMemberApp,
                        onLaunchMemberShortcut = onLaunchMemberShortcut
                    )
                } else if (isExpandedFootprint) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        if (showLabel) {
                            val isTransparentBg = bgPreset == FolderBackgroundPreset.TRANSPARENT ||
                                bgPreset == FolderBackgroundPreset.OUTLINE
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = folder.title,
                                    style = if (isTransparentBg) {
                                        MaterialTheme.typography.labelMedium.withContrastWallpaperShadow(inkColor)
                                    } else {
                                        MaterialTheme.typography.labelMedium
                                    },
                                    color = inkColor,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (memberEntries.isNotEmpty()) {
                                    Text(
                                        text = "${memberEntries.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = inkColor.copy(alpha = 0.65f)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            FolderCoverBody(
                                coverStyle = coverStyle,
                                folder = folder,
                                memberEntries = memberEntries,
                                overrides = overrides,
                                appsRepository = appsRepository,
                                inkColor = inkColor,
                                isExpandedFootprint = true,
                                spanCols = spanCols,
                                spanRows = spanRows,
                                enablePreviewDirectLaunch = enablePreviewDirectLaunch &&
                                    (onLaunchMemberApp != null || onLaunchMemberShortcut != null),
                                onLaunchMemberApp = onLaunchMemberApp,
                                onLaunchMemberShortcut = onLaunchMemberShortcut,
                                onOpenPopup = onClick
                            )
                        }
                    }
                } else {
                    // 1×1 compact folder: keep label *inside* the folder border cleanly
                    val scaledPadding = ((1.25f - visuals.iconScale).coerceAtLeast(0f) * 8f).dp
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 5.dp + scaledPadding * 0.4f, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            FolderCoverBody(
                                coverStyle = coverStyle,
                                folder = folder,
                                memberEntries = memberEntries,
                                overrides = overrides,
                                appsRepository = appsRepository,
                                inkColor = inkColor,
                                isExpandedFootprint = false,
                                spanCols = 1,
                                spanRows = 1,
                                onOpenPopup = onClick
                            )
                        }

                        if (showLabel) {
                            val isTransparentBg = bgPreset == FolderBackgroundPreset.TRANSPARENT ||
                                bgPreset == FolderBackgroundPreset.OUTLINE
                            Text(
                                text = folder.title,
                                style = if (isTransparentBg) {
                                    MaterialTheme.typography.labelSmall.withContrastWallpaperShadow(inkColor)
                                } else {
                                    MaterialTheme.typography.labelSmall
                                },
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = inkColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
            if (frostedState != null) {
                ProvideFrostedSurfaceContrast(frostedState.plan, folderBody)
            } else {
                folderBody()
            }
        }
    }
}

@Composable
private fun FolderCoverBody(
    coverStyle: FolderCoverStyle,
    folder: FolderEntity,
    memberEntries: List<FolderMemberEntry>,
    overrides: Map<String, AppOverrideEntity>,
    appsRepository: InstalledAppsRepository,
    inkColor: Color,
    isExpandedFootprint: Boolean,
    spanCols: Int,
    spanRows: Int,
    enablePreviewDirectLaunch: Boolean = false,
    onLaunchMemberApp: ((InstalledApp) -> Unit)? = null,
    onLaunchMemberShortcut: ((FolderItemEntity) -> Unit)? = null,
    onOpenPopup: () -> Unit
) {
    when (coverStyle) {
        FolderCoverStyle.GLYPH -> {
            val glyph = FolderGlyphs.resolve(folder.glyphKey)
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = glyph.icon,
                    contentDescription = folder.title,
                    tint = inkColor,
                    modifier = Modifier.size(if (isExpandedFootprint) 40.dp else 22.dp)
                )
            }
        }

        FolderCoverStyle.CUSTOM_ICON -> {
            val appEntries = memberEntries.filterIsInstance<FolderMemberEntry.App>()
            val customApp = appEntries.firstOrNull { it.app.appKey == folder.customCoverAppKey }?.app
                ?: appEntries.firstOrNull()?.app
            val fallbackShortcut = if (customApp == null) {
                memberEntries.filterIsInstance<FolderMemberEntry.Shortcut>().firstOrNull()
            } else null

            if (customApp != null) {
                FolderCustomAppCover(
                    app = customApp,
                    override = overrides[customApp.appKey],
                    appsRepository = appsRepository
                )
            } else if (fallbackShortcut != null) {
                FolderCustomShortcutCover(
                    shortcut = fallbackShortcut,
                    appsRepository = appsRepository
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Folder,
                        contentDescription = folder.title,
                        tint = inkColor
                    )
                }
            }
        }

        FolderCoverStyle.ROTARY_DIAL -> {
            RotaryDialFolderBody(
                folder = folder,
                memberEntries = memberEntries,
                overrides = overrides,
                appsRepository = appsRepository,
                inkColor = inkColor,
                showLabel = false,
                isExpandedFootprint = isExpandedFootprint,
                enableDirectLaunch = false,
                onOpenPopup = onOpenPopup,
                onLaunchMemberApp = null,
                onLaunchMemberShortcut = null
            )
        }

        FolderCoverStyle.PREVIEW_GRID -> {
            val shapePreset = FolderShapePreset.entries.firstOrNull { it.name == folder.folderShape }
                ?: FolderShapePreset.ROUNDED
            val previewCols = when {
                shapePreset == FolderShapePreset.PILL && !isExpandedFootprint -> 3
                isExpandedFootprint -> (spanCols * 2).coerceIn(2, 4)
                else -> 2
            }
            val previewRows = when {
                shapePreset == FolderShapePreset.PILL && !isExpandedFootprint -> 1
                isExpandedFootprint -> (spanRows * 2).coerceIn(2, 4)
                else -> 2
            }
            val horizontalShapeInset = when (shapePreset) {
                FolderShapePreset.PILL -> if (isExpandedFootprint) 14.dp else 8.dp
                FolderShapePreset.CIRCLE,
                FolderShapePreset.CLOVER,
                FolderShapePreset.FLOWER,
                FolderShapePreset.HEXAGON -> if (isExpandedFootprint) 8.dp else 5.dp
                FolderShapePreset.TEARDROP,
                FolderShapePreset.PEBBLE -> if (isExpandedFootprint) 6.dp else 4.dp
                else -> 0.dp
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizontalShapeInset)
            ) {
                FolderMiniPreviewGrid(
                    memberEntries = memberEntries,
                    overrides = overrides,
                    appsRepository = appsRepository,
                    columns = previewCols,
                    rows = previewRows,
                    inkColor = inkColor,
                    isExpandedFootprint = isExpandedFootprint,
                    enableDirectLaunch = enablePreviewDirectLaunch,
                    onLaunchMemberApp = onLaunchMemberApp,
                    onLaunchMemberShortcut = onLaunchMemberShortcut
                )
            }
        }
    }
}

@Composable
private fun FolderMiniPreviewGrid(
    memberEntries: List<FolderMemberEntry>,
    overrides: Map<String, AppOverrideEntity>,
    appsRepository: InstalledAppsRepository,
    columns: Int,
    rows: Int,
    inkColor: Color,
    isExpandedFootprint: Boolean,
    enableDirectLaunch: Boolean,
    onLaunchMemberApp: ((InstalledApp) -> Unit)?,
    onLaunchMemberShortcut: ((FolderItemEntity) -> Unit)?
) {
    val haptics = rememberBoringHaptics()
    val perPage = (columns * rows).coerceAtLeast(1)
    val pages = remember(memberEntries, perPage, isExpandedFootprint) {
        if (!isExpandedFootprint || memberEntries.size <= perPage) {
            listOf(memberEntries.take(perPage))
        } else {
            memberEntries.chunked(perPage)
        }
    }
    val pageCount = pages.size

    Column(modifier = Modifier.fillMaxSize()) {
        if (pageCount > 1 && isExpandedFootprint) {
            val pagerState = rememberPagerState(pageCount = { pageCount })
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                FolderMiniPreviewPage(
                    entries = pages[page],
                    columns = columns,
                    rows = rows,
                    overrides = overrides,
                    appsRepository = appsRepository,
                    enableDirectLaunch = enableDirectLaunch,
                    onLaunchMemberApp = { app ->
                        haptics.tap()
                        onLaunchMemberApp?.invoke(app)
                    },
                    onLaunchMemberShortcut = { item ->
                        haptics.tap()
                        onLaunchMemberShortcut?.invoke(item)
                    },
                    bottomDotInset = true
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 1.dp),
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
                            .padding(horizontal = 2.dp)
                            .size(if (isSelected) 5.dp else 4.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) inkColor else inkColor.copy(alpha = 0.34f))
                    )
                }
            }
        } else {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                FolderMiniPreviewPage(
                    entries = pages.first(),
                    columns = columns,
                    rows = rows,
                    overrides = overrides,
                    appsRepository = appsRepository,
                    enableDirectLaunch = isExpandedFootprint && enableDirectLaunch,
                    onLaunchMemberApp = { app ->
                        haptics.tap()
                        onLaunchMemberApp?.invoke(app)
                    },
                    onLaunchMemberShortcut = { item ->
                        haptics.tap()
                        onLaunchMemberShortcut?.invoke(item)
                    },
                    bottomDotInset = false
                )
            }
        }
    }
}

@Composable
private fun FolderMiniPreviewPage(
    entries: List<FolderMemberEntry>,
    columns: Int,
    rows: Int,
    overrides: Map<String, AppOverrideEntity>,
    appsRepository: InstalledAppsRepository,
    enableDirectLaunch: Boolean,
    onLaunchMemberApp: (InstalledApp) -> Unit,
    onLaunchMemberShortcut: (FolderItemEntity) -> Unit,
    bottomDotInset: Boolean
) {
    val visuals = BoringThemeTokens.visuals
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = if (columns > 2 || rows > 2) 4.dp else 3.dp,
                end = if (columns > 2 || rows > 2) 4.dp else 3.dp,
                top = if (columns > 2 || rows > 2) 4.dp else 3.dp,
                bottom = if (bottomDotInset) 1.dp else if (columns > 2 || rows > 2) 4.dp else 3.dp
            ),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        for (r in 0 until rows) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                for (c in 0 until columns) {
                    val idx = r * columns + c
                    val entry = entries.getOrNull(idx)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .then(
                                if (enableDirectLaunch && entry != null) {
                                    Modifier
                                        .clip(visuals.iconShape)
                                        .clickable {
                                            when (entry) {
                                                is FolderMemberEntry.App -> onLaunchMemberApp(entry.app)
                                                is FolderMemberEntry.Shortcut -> onLaunchMemberShortcut(entry.item)
                                            }
                                        }
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        when (entry) {
                            is FolderMemberEntry.App -> MiniAppIcon(
                                app = entry.app,
                                override = overrides[entry.app.appKey],
                                appsRepository = appsRepository
                            )
                            is FolderMemberEntry.Shortcut -> MiniShortcutIcon(
                                item = entry.item,
                                label = entry.label,
                                appsRepository = appsRepository
                            )
                            null -> Unit
                        }
                    }
                }
            }
        }
    }
}

private object RotaryDialStateStore {
    private val rotations = ConcurrentHashMap<Long, Float>()
    fun getRotation(folderId: Long): Float = rotations[folderId] ?: 0f
    fun setRotation(folderId: Long, deg: Float) {
        rotations[folderId] = deg
    }
}

private data class RotarySpinSample(
    val startMs: Long,
    val endMs: Long,
    val deltaDeg: Float
)

@Composable
private fun RotaryDialFolderBody(
    folder: FolderEntity,
    memberEntries: List<FolderMemberEntry>,
    overrides: Map<String, AppOverrideEntity>,
    appsRepository: InstalledAppsRepository,
    inkColor: Color,
    showLabel: Boolean,
    isExpandedFootprint: Boolean,
    enableDirectLaunch: Boolean,
    onOpenPopup: () -> Unit,
    onLaunchMemberApp: ((InstalledApp) -> Unit)?,
    onLaunchMemberShortcut: ((FolderItemEntity) -> Unit)?
) {
    val haptics = rememberBoringHaptics()
    val tokens = BoringThemeTokens.surfaces
    val reducedEffects = BoringThemeTokens.reducedEffects
    val accent = MaterialTheme.colorScheme.primary
    val density = LocalDensity.current
    val spinScope = rememberCoroutineScope()
    var rotationDeg by remember(folder.id) { mutableFloatStateOf(RotaryDialStateStore.getRotation(folder.id)) }
    var flingJob by remember(folder.id) { mutableStateOf<Job?>(null) }
    var isCoastingFast by remember(folder.id) { mutableStateOf(false) }
    val slotCount = if (isExpandedFootprint) memberEntries.size.coerceIn(1, 8) else memberEntries.size.coerceIn(1, 6)
    val slotStepDeg = 360f / slotCount.toFloat()
    var lastHapticStep by remember(folder.id, slotCount) {
        mutableIntStateOf(floor(rotationDeg / slotStepDeg).toInt())
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (isExpandedFootprint && enableDirectLaunch && memberEntries.isNotEmpty()) {
                    Modifier.pointerInput(folder.id, memberEntries.size, enableDirectLaunch, reducedEffects) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val touchSlop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            flingJob?.cancel()
                            flingJob = null
                            isCoastingFast = false
                            var isSpinning = false
                            var lastAngle = atan2(down.position.y - cy, down.position.x - cx)
                            var lastMoveMs = down.uptimeMillis
                            val samples = ArrayDeque<RotarySpinSample>()
                            var releasedAtMs = down.uptimeMillis
                            var releasedCleanly = false

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    releasedAtMs = change.uptimeMillis
                                    releasedCleanly = !change.isConsumed || isSpinning
                                    break
                                }
                                if (change.isConsumed) break
                                val dist = (change.position - down.position).getDistance()
                                if (!isSpinning && dist > touchSlop) {
                                    isSpinning = true
                                    lastAngle = atan2(change.position.y - cy, change.position.x - cx)
                                    lastMoveMs = change.uptimeMillis
                                }
                                if (isSpinning) {
                                    val newAngle = atan2(change.position.y - cy, change.position.x - cx)
                                    var deltaDeg = ((newAngle - lastAngle) * (180.0 / PI)).toFloat()
                                    if (deltaDeg > 180f) deltaDeg -= 360f
                                    if (deltaDeg < -180f) deltaDeg += 360f
                                    lastAngle = newAngle
                                    val nowMs = change.uptimeMillis
                                    samples.addLast(RotarySpinSample(startMs = lastMoveMs, endMs = nowMs, deltaDeg = deltaDeg))
                                    while (samples.isNotEmpty() && nowMs - samples.first().endMs > 120L) {
                                        samples.removeFirst()
                                    }
                                    lastMoveMs = nowMs
                                    rotationDeg += deltaDeg
                                    RotaryDialStateStore.setRotation(folder.id, rotationDeg)
                                    val step = floor(rotationDeg / slotStepDeg).toInt()
                                    if (step != lastHapticStep) {
                                        lastHapticStep = step
                                        haptics.dragTick()
                                    }
                                    change.consume()
                                }
                            }

                            if (isSpinning && releasedCleanly && !reducedEffects) {
                                while (samples.isNotEmpty() && releasedAtMs - samples.first().endMs > 120L) {
                                    samples.removeFirst()
                                }
                                val latestSampleEnd = samples.lastOrNull()?.endMs ?: 0L
                                if (samples.isNotEmpty() && (releasedAtMs - latestSampleEnd) <= 85L) {
                                    val totalDelta = samples.sumOf { it.deltaDeg.toDouble() }.toFloat()
                                    val spanMs = (samples.last().endMs - samples.first().startMs).coerceAtLeast(16L)
                                    val velocityDegPerSec = (totalDelta / (spanMs / 1000f)).coerceIn(-3800f, 3800f)
                                    if (abs(velocityDegPerSec) > 55f) {
                                        val startDeg = rotationDeg
                                        isCoastingFast = abs(velocityDegPerSec) > 120f
                                        flingJob = spinScope.launch {
                                            try {
                                                val anim = Animatable(startDeg)
                                                anim.animateDecay(
                                                    initialVelocity = velocityDegPerSec,
                                                    animationSpec = exponentialDecay(
                                                        frictionMultiplier = 0.22f,
                                                        absVelocityThreshold = 10f
                                                    )
                                                ) {
                                                    rotationDeg = value
                                                    RotaryDialStateStore.setRotation(folder.id, value)
                                                    isCoastingFast = abs(velocity) > 120f
                                                    val step = floor(value / slotStepDeg).toInt()
                                                    if (step != lastHapticStep) {
                                                        lastHapticStep = step
                                                        haptics.dragTick()
                                                    }
                                                }
                                            } finally {
                                                isCoastingFast = false
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        val minDimPx = with(density) { min(maxWidth.toPx(), maxHeight.toPx()) }
        val iconSizeDp = if (isExpandedFootprint) {
            with(density) { (minDimPx * 0.19f).toDp() }.coerceIn(26.dp, 44.dp)
        } else {
            with(density) { (minDimPx * 0.24f).toDp() }.coerceIn(9.dp, 14.dp)
        }
        val iconSizePx = with(density) { iconSizeDp.toPx() }
        val orbitRadiusPx = if (isExpandedFootprint) {
            (minDimPx * 0.43f - iconSizePx * 0.56f).coerceAtLeast(16f)
        } else {
            (minDimPx * 0.32f).coerceAtLeast(8f)
        }

        // Precision orbital track & ticks behind icons
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = orbitRadiusPx
            drawCircle(
                color = inkColor.copy(alpha = if (isExpandedFootprint) 0.14f else 0.18f),
                radius = r,
                center = center,
                style = Stroke(width = if (isExpandedFootprint) 1.4.dp.toPx() else 0.9.dp.toPx())
            )
            if (isExpandedFootprint) {
                val ticks = 24
                for (t in 0 until ticks) {
                    val deg = t * (360f / ticks) + rotationDeg
                    val rad = (deg - 90f) * (PI / 180.0)
                    val inner = r - 3.dp.toPx()
                    val outer = r + 3.dp.toPx()
                    drawLine(
                        color = if (t % 3 == 0) accent.copy(alpha = 0.55f) else inkColor.copy(alpha = 0.16f),
                        start = center + androidx.compose.ui.geometry.Offset(
                            (inner * cos(rad)).toFloat(),
                            (inner * sin(rad)).toFloat()
                        ),
                        end = center + androidx.compose.ui.geometry.Offset(
                            (outer * cos(rad)).toFloat(),
                            (outer * sin(rad)).toFloat()
                        ),
                        strokeWidth = if (t % 3 == 0) 1.5.dp.toPx() else 0.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        if (memberEntries.isEmpty()) {
            Icon(
                imageVector = Icons.Outlined.Folder,
                contentDescription = folder.title,
                tint = inkColor,
                modifier = Modifier.size(if (isExpandedFootprint) 28.dp else 18.dp)
            )
        } else {
            val total = memberEntries.size
            val visibleCount = slotCount
            val virtualStep = if (total > visibleCount) {
                floor(-rotationDeg / slotStepDeg).toInt()
            } else {
                0
            }
            val effectiveBaseDeg = if (total > visibleCount) {
                rotationDeg + virtualStep * slotStepDeg
            } else {
                rotationDeg
            }

            for (slot in 0 until visibleCount) {
                val entryIdx = ((slot + virtualStep) % total + total) % total
                val entry = memberEntries[entryIdx]
                val angleDeg = slot * slotStepDeg + effectiveBaseDeg - 90f
                val angleRad = angleDeg * (PI / 180.0)
                val ox = (orbitRadiusPx * cos(angleRad)).roundToInt()
                val oy = (orbitRadiusPx * sin(angleRad)).roundToInt()

                Box(
                    modifier = Modifier
                        .offset { IntOffset(ox, oy) }
                        .size(iconSizeDp)
                        .clip(BoringThemeTokens.visuals.iconShape)
                        .then(
                            if (isExpandedFootprint && enableDirectLaunch && !isCoastingFast) {
                                Modifier.clickable {
                                    haptics.tap()
                                    when (entry) {
                                        is FolderMemberEntry.App -> onLaunchMemberApp?.invoke(entry.app) ?: onOpenPopup()
                                        is FolderMemberEntry.Shortcut -> onLaunchMemberShortcut?.invoke(entry.item) ?: onOpenPopup()
                                    }
                                }
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    when (entry) {
                        is FolderMemberEntry.App -> MiniAppIcon(
                            app = entry.app,
                            override = overrides[entry.app.appKey],
                            appsRepository = appsRepository
                        )
                        is FolderMemberEntry.Shortcut -> MiniShortcutIcon(
                            item = entry.item,
                            label = entry.label,
                            appsRepository = appsRepository
                        )
                    }
                }
            }

            if (isExpandedFootprint) {
                val hubSizeDp = with(density) { (minDimPx * 0.31f).toDp() }.coerceIn(44.dp, 76.dp)
                Surface(
                    shape = CircleShape,
                    color = tokens.badgeContainer,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
                    modifier = Modifier
                        .size(hubSizeDp)
                        .clip(CircleShape)
                        .then(
                            if (enableDirectLaunch && !isCoastingFast) {
                                Modifier.clickable {
                                    haptics.tap()
                                    onOpenPopup()
                                }
                            } else {
                                Modifier
                            }
                        )
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (showLabel) {
                            Text(
                                text = folder.title,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.badgeContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                        Text(
                            text = "$total",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = tokens.badgeContent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.85f))
                )
            }
        }
    }
}

@Composable
private fun FolderCustomShortcutCover(
    shortcut: FolderMemberEntry.Shortcut,
    appsRepository: InstalledAppsRepository
) {
    val tokens = BoringThemeTokens.surfaces
    val visuals = BoringThemeTokens.visuals
    val iconBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = shortcut.item.packageName,
        key2 = shortcut.item.activityName,
        key3 = shortcut.item.userSerial to visuals.iconShapePreset
    ) {
        value = appsRepository.getPinnedShortcutIcon(
            packageName = shortcut.item.packageName,
            shortcutId = shortcut.item.activityName,
            userSerial = shortcut.item.userSerial,
            iconShapePreset = visuals.iconShapePreset
        )
    }
    Box(modifier = Modifier.fillMaxSize().padding(3.dp), contentAlignment = Alignment.Center) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap!!,
                contentDescription = shortcut.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(visuals.iconShape)
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(14.dp)
                .clip(CircleShape)
                .background(tokens.dockContainer)
                .border(1.dp, tokens.cardBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Folder,
                contentDescription = null,
                tint = tokens.contentOnOverlay,
                modifier = Modifier.size(9.dp)
            )
        }
    }
}

@Composable
private fun FolderCustomAppCover(
    app: InstalledApp,
    override: AppOverrideEntity?,
    appsRepository: InstalledAppsRepository
) {
    val tokens = BoringThemeTokens.surfaces
    val visuals = BoringThemeTokens.visuals
    val renderConfig = visuals.renderConfigFor(override?.customIconPack, override?.customIconDrawable)
    val iconBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = app.appKey,
        key2 = renderConfig
    ) {
        value = appsRepository.getAppIcon(app.appKey, renderConfig)
    }

    Box(modifier = Modifier.fillMaxSize().padding(3.dp), contentAlignment = Alignment.Center) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap!!,
                contentDescription = override?.customLabel ?: app.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(visuals.iconShape)
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(14.dp)
                .clip(CircleShape)
                .background(tokens.dockContainer)
                .border(1.dp, tokens.cardBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Folder,
                contentDescription = null,
                tint = tokens.contentOnOverlay,
                modifier = Modifier.size(9.dp)
            )
        }
    }
}

@Composable
private fun MiniAppIcon(
    app: InstalledApp,
    override: AppOverrideEntity?,
    appsRepository: InstalledAppsRepository
) {
    val visuals = BoringThemeTokens.visuals
    val renderConfig = visuals.renderConfigFor(override?.customIconPack, override?.customIconDrawable)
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
                .clip(visuals.iconShape)
        )
    }
}

@Composable
private fun MiniShortcutIcon(
    item: FolderItemEntity,
    label: String,
    appsRepository: InstalledAppsRepository
) {
    val visuals = BoringThemeTokens.visuals
    val iconBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = item.packageName,
        key2 = item.activityName,
        key3 = item.userSerial to visuals.iconShapePreset
    ) {
        value = appsRepository.getPinnedShortcutIcon(
            packageName = item.packageName,
            shortcutId = item.activityName,
            userSerial = item.userSerial,
            iconShapePreset = visuals.iconShapePreset
        )
    }
    if (iconBitmap != null) {
        Image(
            bitmap = iconBitmap!!,
            contentDescription = label,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(visuals.iconShape)
        )
    } else {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(14.dp)
        )
    }
}
