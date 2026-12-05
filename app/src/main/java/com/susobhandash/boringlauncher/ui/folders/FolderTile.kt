package com.susobhandash.boringlauncher.ui.folders

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.susobhandash.boringlauncher.core.model.FolderBackgroundPreset
import com.susobhandash.boringlauncher.core.model.FolderShapePreset
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.core.model.SurfaceStyle
import com.susobhandash.boringlauncher.data.apps.InstalledAppsRepository
import com.susobhandash.boringlauncher.data.db.AppOverrideEntity
import com.susobhandash.boringlauncher.data.db.FolderCoverStyle
import com.susobhandash.boringlauncher.data.db.FolderEntity
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.ui.theme.FrostedGlassBackdropLayer
import com.susobhandash.boringlauncher.ui.theme.rememberExpressivePressShape
import com.susobhandash.boringlauncher.ui.theme.rememberSurfaceBrushes
import com.susobhandash.boringlauncher.ui.theme.tactilePressScale
import com.susobhandash.boringlauncher.ui.theme.toComposeShape
import com.susobhandash.boringlauncher.ui.theme.withWallpaperShadow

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

        FolderBackgroundPreset.TRANSPARENT -> Triple(
            Color.Transparent,
            Color.Transparent,
            Color.White
        )

        FolderBackgroundPreset.OUTLINE -> Triple(
            Color.Transparent,
            Color.White.copy(alpha = 0.48f),
            Color.White
        )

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
 * Home or Dock folder tile with:
 * - Folder labels rendered cleanly *inside* the folder border so neighboring grid items stay aligned
 * - Custom per-folder shape and background styles
 * - Preview grid, minimalist glyph, or custom app-icon covers
 */
@Composable
fun FolderTile(
    folder: FolderEntity,
    memberApps: List<InstalledApp>,
    overrides: Map<String, AppOverrideEntity>,
    appsRepository: InstalledAppsRepository,
    spanCols: Int,
    spanRows: Int,
    showLabel: Boolean,
    isMoveSource: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
    enableClickModifier: Boolean = true
) {
    val tokens = BoringThemeTokens.surfaces
    val visuals = BoringThemeTokens.visuals
    val brushes = rememberSurfaceBrushes(tokens)
    val interactionSource = remember { MutableInteractionSource() }
    val coverStyle = FolderCoverStyle.entries.firstOrNull { it.name == folder.coverStyle }
        ?: FolderCoverStyle.PREVIEW_GRID
    val shapePreset = FolderShapePreset.entries.firstOrNull { it.name == folder.folderShape }
        ?: FolderShapePreset.ROUNDED
    val bgPreset = FolderBackgroundPreset.entries.firstOrNull { it.name == folder.backgroundStyle }
        ?: FolderBackgroundPreset.THEME_DEFAULT
    val isExpandedFootprint = spanCols > 1 || spanRows > 1
    val shape = if (shapePreset == FolderShapePreset.ROUNDED &&
        !isExpandedFootprint &&
        tokens.style == SurfaceStyle.FLUID_EXPRESSIVE
    ) {
        rememberExpressivePressShape(interactionSource, restingCorner = 20.dp, pressedCorner = 12.dp)
    } else {
        shapePreset.toComposeShape(isExpandedFootprint)
    }

    val (bgColor, defaultBorderColor, inkColor) = resolveFolderColors(folder)
    val useThemeBrush = bgPreset == FolderBackgroundPreset.THEME_DEFAULT
    val shapeSizeModifier = when {
        shapePreset == FolderShapePreset.CIRCLE && spanCols == spanRows -> Modifier.aspectRatio(1f, matchHeightConstraintsFirst = true)
        shapePreset == FolderShapePreset.PILL && !isExpandedFootprint -> Modifier.fillMaxWidth().fillMaxHeight(0.80f)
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
            if (enableClickModifier) {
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
        if (useThemeBrush) FrostedGlassBackdropLayer(Modifier.fillMaxSize(), panel = true)
        if (isExpandedFootprint) {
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
                                MaterialTheme.typography.labelMedium.withWallpaperShadow()
                            } else {
                                MaterialTheme.typography.labelMedium
                            },
                            color = inkColor,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (memberApps.isNotEmpty()) {
                            Text(
                                text = "${memberApps.size}",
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
                        memberApps = memberApps,
                        overrides = overrides,
                        appsRepository = appsRepository,
                        inkColor = inkColor,
                        isExpandedFootprint = true,
                        spanCols = spanCols,
                        spanRows = spanRows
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
                        memberApps = memberApps,
                        overrides = overrides,
                        appsRepository = appsRepository,
                        inkColor = inkColor,
                        isExpandedFootprint = false,
                        spanCols = 1,
                        spanRows = 1
                    )
                }

                if (showLabel) {
                    val isTransparentBg = bgPreset == FolderBackgroundPreset.TRANSPARENT ||
                        bgPreset == FolderBackgroundPreset.OUTLINE
                    Text(
                        text = folder.title,
                        style = if (isTransparentBg) {
                            MaterialTheme.typography.labelSmall.withWallpaperShadow()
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
    }
}

@Composable
private fun FolderCoverBody(
    coverStyle: FolderCoverStyle,
    folder: FolderEntity,
    memberApps: List<InstalledApp>,
    overrides: Map<String, AppOverrideEntity>,
    appsRepository: InstalledAppsRepository,
    inkColor: Color,
    isExpandedFootprint: Boolean,
    spanCols: Int,
    spanRows: Int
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
            val customApp = memberApps.firstOrNull { it.appKey == folder.customCoverAppKey }
                ?: memberApps.firstOrNull()
            if (customApp != null) {
                FolderCustomAppCover(
                    app = customApp,
                    override = overrides[customApp.appKey],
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
            val horizontalShapeInset = when {
                shapePreset == FolderShapePreset.PILL -> if (isExpandedFootprint) 14.dp else 8.dp
                shapePreset == FolderShapePreset.CIRCLE -> 6.dp
                else -> 0.dp
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizontalShapeInset)
            ) {
                FolderMiniPreviewGrid(
                    memberApps = memberApps,
                    overrides = overrides,
                    appsRepository = appsRepository,
                    columns = previewCols,
                    rows = previewRows
                )
            }
        }
    }
}

@Composable
private fun FolderMiniPreviewGrid(
    memberApps: List<InstalledApp>,
    overrides: Map<String, AppOverrideEntity>,
    appsRepository: InstalledAppsRepository,
    columns: Int,
    rows: Int
) {
    val maxIcons = columns * rows
    val visible = memberApps.take(maxIcons)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(if (columns > 2 || rows > 2) 4.dp else 3.dp),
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
                    val app = visible.getOrNull(idx)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (app != null) {
                            MiniAppIcon(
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
