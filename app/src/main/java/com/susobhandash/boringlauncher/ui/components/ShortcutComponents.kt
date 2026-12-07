package com.susobhandash.boringlauncher.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.susobhandash.boringlauncher.data.apps.InstalledAppsRepository
import com.susobhandash.boringlauncher.data.db.HomePlacementEntity
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.ui.theme.FrostedGlassBackdropLayer
import com.susobhandash.boringlauncher.ui.theme.ThemedActionPill
import com.susobhandash.boringlauncher.ui.theme.ThemedLauncherDialog
import com.susobhandash.boringlauncher.ui.theme.adaptiveCardCorner
import com.susobhandash.boringlauncher.ui.theme.neonGlowBorder
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics
import com.susobhandash.boringlauncher.ui.theme.rememberExpressivePressShape
import com.susobhandash.boringlauncher.ui.theme.rememberSurfaceBrushes
import com.susobhandash.boringlauncher.ui.theme.tactilePressScale
import com.susobhandash.boringlauncher.ui.theme.withWallpaperShadow
import kotlin.math.roundToInt

/**
 * Tile rendering a pinned web/app shortcut (`PlacementItemType.SHORTCUT`) on Home or Dock.
 */
@Composable
fun ShortcutIconTile(
    placement: HomePlacementEntity,
    appsRepository: InstalledAppsRepository,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
    iconSize: Dp = 48.dp,
    labelColor: Color? = null,
    isMoveSource: Boolean = false
) {
    val tokens = BoringThemeTokens.surfaces
    val visuals = BoringThemeTokens.visuals
    val interactionSource = remember { MutableInteractionSource() }

    val iconBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = placement.packageName,
        key2 = placement.activityName,
        key3 = placement.userSerial
    ) {
        value = appsRepository.getPinnedShortcutIcon(
            packageName = placement.packageName,
            shortcutId = placement.activityName,
            userSerial = placement.userSerial
        )
    }

    val resolvedLabel = placement.customLabel?.takeIf { it.isNotBlank() } ?: placement.packageName
    val scaledIconSize = iconSize * visuals.iconScale
    val highlightShape = rememberExpressivePressShape(
        interactionSource = interactionSource,
        restingCorner = 18.dp,
        pressedCorner = 10.dp,
        flatCorner = 14.dp
    )
    val resolvedLabelColor = labelColor ?: tokens.contentOnOverlay
    val labelStyle = if (labelColor == Color.White) {
        MaterialTheme.typography.labelSmall.withWallpaperShadow()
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
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(scaledIconSize)
                .clip(visuals.iconShape),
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
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = resolvedLabel,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = resolvedLabel,
                style = labelStyle,
                color = resolvedLabelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Long-press context sheet for pinned shortcuts (Move, Rename, App Info, Remove).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShortcutActionSheet(
    placement: HomePlacementEntity,
    appsRepository: InstalledAppsRepository,
    onStartMove: () -> Unit,
    onRename: (String) -> Unit,
    onOpenHostAppInfo: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val visuals = BoringThemeTokens.visuals
    val iconBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = placement.packageName,
        key2 = placement.activityName,
        key3 = placement.userSerial
    ) {
        value = appsRepository.getPinnedShortcutIcon(
            packageName = placement.packageName,
            shortcutId = placement.activityName,
            userSerial = placement.userSerial
        )
    }
    var showRenameDialog by remember { mutableStateOf(false) }
    val title = placement.customLabel?.takeIf { it.isNotBlank() } ?: placement.packageName

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(visuals.iconShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (iconBitmap != null) {
                        Image(
                            bitmap = iconBitmap!!,
                            contentDescription = title,
                            modifier = Modifier.size(44.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Pinned shortcut",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            ActionSheetQuickBar(
                actions = listOf(
                    QuickBarAction(
                        icon = Icons.Outlined.OpenWith,
                        label = "Move",
                        onClick = {
                            onDismiss()
                            onStartMove()
                        }
                    ),
                    QuickBarAction(
                        icon = Icons.Outlined.Edit,
                        label = "Rename",
                        onClick = { showRenameDialog = true }
                    ),
                    QuickBarAction(
                        icon = Icons.Outlined.Info,
                        label = "App Info",
                        onClick = {
                            onDismiss()
                            onOpenHostAppInfo()
                        }
                    ),
                    QuickBarAction(
                        icon = Icons.Outlined.RemoveCircleOutline,
                        label = "Remove",
                        destructive = true,
                        onClick = {
                            onDismiss()
                            onRemove()
                        }
                    )
                )
            )
            HorizontalDivider()
            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    if (showRenameDialog) {
        var draft by remember(title) { mutableStateOf(title) }
        ThemedLauncherDialog(
            title = "Rename Shortcut",
            onDismiss = { showRenameDialog = false }
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                singleLine = true,
                label = { Text("Label") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                ThemedActionPill(label = "Cancel", onClick = { showRenameDialog = false })
                Spacer(modifier = Modifier.width(8.dp))
                ThemedActionPill(
                    label = "Save",
                    primary = true,
                    enabled = draft.isNotBlank(),
                    onClick = {
                        onRename(draft.trim())
                        showRenameDialog = false
                        onDismiss()
                    }
                )
            }
        }
    }
}

data class QuickOverlayAction(
    val icon: ImageVector,
    val label: String,
    val enabled: Boolean = true,
    val destructive: Boolean = false,
    val onClick: () -> Unit
)

/**
 * Anchored floating quick-options menu that opens immediately when holding a Home/Dock item
 * (without waiting for release), while automatically stepping aside if the user drags.
 */
@Composable
fun PlacementQuickActionOverlay(
    title: String,
    subtitle: String? = null,
    anchorBoundsInWindow: Rect?,
    rootBoundsInWindow: Rect?,
    isFingerStillDown: Boolean,
    actions: List<QuickOverlayAction>,
    onDismiss: () -> Unit
) {
    val tokens = BoringThemeTokens.surfaces
    val brushes = rememberSurfaceBrushes(tokens)
    val haptics = rememberBoringHaptics()
    val density = LocalDensity.current
    val quiet = BoringThemeTokens.reducedEffects

    var cardSize by remember { mutableStateOf(IntSize.Zero) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    val scaleAnim = remember { Animatable(if (quiet) 1f else 0.88f) }

    LaunchedEffect(Unit) {
        if (!quiet) {
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    val shape = RoundedCornerShape(adaptiveCardCorner(22.dp))
    val gapPx = with(density) { 10.dp.toPx() }
    val marginPx = with(density) { 12.dp.toPx() }

    val cardOffset by remember(anchorBoundsInWindow, rootBoundsInWindow, cardSize, rootSize) {
        val rootLeft = rootBoundsInWindow?.left ?: 0f
        val rootTop = rootBoundsInWindow?.top ?: 0f
        val rootW = rootSize.width.toFloat().coerceAtLeast(1f)
        val rootH = rootSize.height.toFloat().coerceAtLeast(1f)
        val cardW = cardSize.width.toFloat().coerceAtLeast(1f)
        val cardH = cardSize.height.toFloat().coerceAtLeast(1f)

        val offset = if (anchorBoundsInWindow == null || cardSize == IntSize.Zero || rootSize == IntSize.Zero) {
            IntOffset(((rootW - cardW) / 2f).roundToInt(), ((rootH - cardH) / 2f).roundToInt())
        } else {
            val relLeft = anchorBoundsInWindow.left - rootLeft
            val relTop = anchorBoundsInWindow.top - rootTop
            val relRight = anchorBoundsInWindow.right - rootLeft
            val relBottom = anchorBoundsInWindow.bottom - rootTop
            val centerX = (relLeft + relRight) / 2f

            val x = (centerX - cardW / 2f).coerceIn(marginPx, (rootW - cardW - marginPx).coerceAtLeast(marginPx))
            val aboveY = relTop - cardH - gapPx
            val belowY = relBottom + gapPx
            val y = when {
                aboveY >= marginPx -> aboveY
                belowY + cardH <= rootH - marginPx -> belowY
                else -> (relTop + (relBottom - relTop - cardH) / 2f)
                    .coerceIn(marginPx, (rootH - cardH - marginPx).coerceAtLeast(marginPx))
            }
            IntOffset(x.roundToInt(), y.roundToInt())
        }
        mutableStateOf(offset)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { rootSize = it }
            .then(
                if (!isFingerStillDown) {
                    Modifier
                        .background(Color.Black.copy(alpha = 0.22f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss
                        )
                } else {
                    Modifier
                }
            )
    ) {
        Surface(
            shape = shape,
            color = Color.Transparent,
            shadowElevation = 14.dp,
            modifier = Modifier
                .offset { cardOffset }
                .onSizeChanged { cardSize = it }
                .widthIn(min = 240.dp, max = 340.dp)
                .graphicsLayer {
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                    alpha = scaleAnim.value.coerceIn(0f, 1f)
                }
                .neonGlowBorder(shape, glowRadius = 12.dp, strokeWidth = 1.25.dp)
                .clip(shape)
                .border(1.dp, brushes.cardBorder, shape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Box(modifier = Modifier.background(brushes.cardFill)) {
                FrostedGlassBackdropLayer(modifier = Modifier.matchParentSize(), panel = true)
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall,
                                color = tokens.contentOnOverlay,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (subtitle != null || isFingerStillDown) {
                                Text(
                                    text = if (isFingerStillDown) {
                                        "Slide to move • Release for options"
                                    } else {
                                        subtitle.orEmpty()
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.mutedOnOverlay,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        actions.forEach { action ->
                            val itemBg = when {
                                !action.enabled -> tokens.badgeContainer.copy(alpha = 0.25f)
                                action.destructive -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                                else -> tokens.badgeContainer.copy(alpha = 0.78f)
                            }
                            val itemInk = when {
                                !action.enabled -> tokens.mutedOnOverlay.copy(alpha = 0.45f)
                                action.destructive -> MaterialTheme.colorScheme.onErrorContainer
                                else -> tokens.badgeContent
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = itemBg,
                                border = BorderStroke(0.75.dp, tokens.cardBorder.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(enabled = action.enabled && !isFingerStillDown) {
                                        haptics.tap()
                                        action.onClick()
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 9.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = action.icon,
                                        contentDescription = action.label,
                                        tint = itemInk,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = action.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = itemInk,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
