package com.susobhandash.boringlauncher.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.susobhandash.boringlauncher.core.model.IconShapePreset
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.data.apps.InstalledAppsRepository
import com.susobhandash.boringlauncher.data.db.AppOverrideEntity
import com.susobhandash.boringlauncher.data.icons.BuiltinThemeIconStyle
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.ui.theme.rememberExpressivePressShape
import com.susobhandash.boringlauncher.ui.theme.tactilePressScale
import com.susobhandash.boringlauncher.ui.theme.withContrastWallpaperShadow

/**
 * Reusable app icon + optional label tile for Home grid, Dock, Folders, and App Drawer.
 * Applies active icon pack, themed icon mode, icon shape, icon scale, press spring, and shadow legibility.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconTile(
    app: InstalledApp,
    appsRepository: InstalledAppsRepository,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
    override: AppOverrideEntity? = null,
    labelOverride: String? = null,
    showLabel: Boolean = true,
    iconSize: Dp = 48.dp,
    labelColor: Color? = null,
    isMoveSource: Boolean = false,
    enableLongPress: Boolean = true,
    useDrawerIconPack: Boolean = false
) {
    val tokens = BoringThemeTokens.surfaces
    val visuals = BoringThemeTokens.visuals
    val interactionSource = remember { MutableInteractionSource() }
    val renderConfig = visuals.renderConfigFor(
        customIconPack = override?.customIconPack,
        customIconDrawable = override?.customIconDrawable,
        useDrawerIconPack = useDrawerIconPack
    )

    val iconBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = app.appKey,
        key2 = renderConfig
    ) {
        value = appsRepository.getAppIcon(app.appKey, renderConfig)
    }

    val resolvedLabel = labelOverride ?: override?.customLabel ?: app.label
    val activeScale = if (useDrawerIconPack) visuals.drawerIconScale else visuals.iconScale
    val scaledIconSize = iconSize * activeScale
    val highlightShape = rememberExpressivePressShape(
        interactionSource = interactionSource,
        restingCorner = 18.dp,
        pressedCorner = 10.dp,
        flatCorner = 14.dp
    )
    val resolvedLabelColor = labelColor ?: tokens.contentOnOverlay
    val labelStyle = if (labelColor != null) {
        MaterialTheme.typography.labelSmall.withContrastWallpaperShadow(resolvedLabelColor)
    } else {
        MaterialTheme.typography.labelSmall
    }

    Column(
        modifier = modifier
            .tactilePressScale(interactionSource, pressedScale = 0.92f)
            .clip(highlightShape)
            .then(
                if (isMoveSource) {
                    Modifier
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                        .border(1.5.dp, MaterialTheme.colorScheme.primary, highlightShape)
                } else {
                    Modifier
                }
            )
            .then(
                if (enableLongPress) {
                    Modifier.combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick,
                        onLongClick = onLongPress
                    )
                } else {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                }
            )
            .padding(
                horizontal = if (iconSize < 38.dp) 2.dp else 4.dp,
                vertical = if (iconSize < 38.dp) 2.dp else 6.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        val usesBuiltinStyle = visuals.iconPackPackage.isNullOrBlank() &&
            override?.customIconPack.isNullOrBlank() &&
            visuals.themedIconsEnabled
        val iconFrameShape = if (usesBuiltinStyle && visuals.iconShapePreset == IconShapePreset.DEFAULT) {
            RoundedCornerShape(24)
        } else {
            visuals.iconShape
        }
        val iconRimModifier = if (usesBuiltinStyle) {
            when (visuals.themeIconStyle) {
                BuiltinThemeIconStyle.GLASS -> {
                    val lightGlass = Color(visuals.themedBgColorArgb).luminance() > 0.45f
                    Modifier.border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            if (lightGlass) {
                                listOf(Color(0xCCFFFFFF), Color(0x2E141822), Color(0xB3FFFFFF))
                            } else {
                                listOf(Color(0x99FFFFFF), Color(0x1EFFFFFF), Color(0x66DCEBFF))
                            }
                        ),
                        shape = iconFrameShape
                    )
                }
                BuiltinThemeIconStyle.MONOCHROME -> {
                    val isDarkTile = Color(visuals.themedBgColorArgb).luminance() < 0.45f
                    Modifier.border(
                        width = 0.85.dp,
                        color = if (isDarkTile) Color(0x47FFFFFF) else Color(0x2E000000),
                        shape = iconFrameShape
                    )
                }
                BuiltinThemeIconStyle.DOT_MATRIX -> {
                    val isDarkTile = Color(visuals.themedBgColorArgb).luminance() < 0.45f
                    Modifier.border(
                        width = 0.9.dp,
                        color = if (isDarkTile) Color(0x42FFFFFF) else Color(0x30000000),
                        shape = iconFrameShape
                    )
                }
                BuiltinThemeIconStyle.EXPRESSIVE_DUOTONE -> Modifier.border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.34f),
                            Color(visuals.themedAccentColorArgb).copy(alpha = 0.38f)
                        )
                    ),
                    shape = iconFrameShape
                )
                BuiltinThemeIconStyle.NEON_OUTLINE -> Modifier.border(
                    width = 1.15.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color(visuals.themedFgColorArgb).copy(alpha = 0.88f),
                            Color(visuals.themedAccentColorArgb).copy(alpha = 0.45f)
                        )
                    ),
                    shape = iconFrameShape
                )
                BuiltinThemeIconStyle.MATERIAL_TONAL,
                BuiltinThemeIconStyle.STANDARD -> Modifier
            }
        } else {
            Modifier
        }
        Box(
            modifier = Modifier
                .size(scaledIconSize)
                .clip(iconFrameShape)
                .then(iconRimModifier),
            contentAlignment = Alignment.Center
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap!!,
                    contentDescription = resolvedLabel,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(tokens.cardContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = resolvedLabel.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.contentOnOverlay,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(if (iconSize < 38.dp) 2.dp else 5.dp))
            Text(
                text = resolvedLabel,
                style = labelStyle,
                color = resolvedLabelColor,
                minLines = if (useDrawerIconPack && !BoringThemeTokens.compactDrawerLabels) 2 else 1,
                maxLines = if (useDrawerIconPack && !BoringThemeTokens.compactDrawerLabels) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
