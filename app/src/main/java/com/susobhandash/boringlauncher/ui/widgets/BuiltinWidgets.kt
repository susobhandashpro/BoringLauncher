package com.susobhandash.boringlauncher.ui.widgets

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.susobhandash.boringlauncher.core.model.MinimalCalendarHelper
import com.susobhandash.boringlauncher.core.model.SurfaceStyle
import com.susobhandash.boringlauncher.data.media.MediaPlaybackSnapshot
import com.susobhandash.boringlauncher.data.usage.UsageSummaryState
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.ui.theme.BoringSurfaceTokens
import com.susobhandash.boringlauncher.ui.theme.FrostedGlassBackdropLayer
import com.susobhandash.boringlauncher.ui.theme.ProvideFrostedSurfaceContrast
import com.susobhandash.boringlauncher.ui.theme.neonGlowBorder
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics
import com.susobhandash.boringlauncher.ui.theme.rememberExpressivePressShape
import com.susobhandash.boringlauncher.ui.theme.rememberFrostedLayerState
import com.susobhandash.boringlauncher.ui.theme.rememberResolvedSurfaceTokensAndBrushes
import com.susobhandash.boringlauncher.ui.theme.rememberSurfaceBrushes
import com.susobhandash.boringlauncher.ui.theme.tactilePressScale
import com.susobhandash.boringlauncher.ui.theme.withContrastWallpaperShadow
import com.susobhandash.boringlauncher.ui.theme.withWallpaperShadow
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.time.LocalDateTime

/**
 * Multi-style, theme-synced built-in Clock widget supporting Digital and Analog style presets.
 * Tapping opens the system Clock app.
 */
@Composable
fun ClockWidgetCard(
    config: ClockWidgetConfig,
    isMoveSource: Boolean,
    onOpenSystemClock: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    var now by remember { mutableStateOf(LocalDateTime.now()) }

    LaunchedEffect(config.isAnalog) {
        while (true) {
            now = LocalDateTime.now()
            val delayMs = if (config.isAnalog) {
                1000L
            } else {
                ((60 - now.second).coerceAtLeast(1)) * 1000L
            }
            delay(delayMs)
        }
    }

    ClockFaceContent(
        config = config,
        now = now,
        isMoveSource = isMoveSource,
        previewMode = false,
        modifier = modifier
            .padding(3.dp)
            .tactilePressScale(interactionSource, pressedScale = 0.96f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onOpenSystemClock
            )
    )
}

/**
 * Tactile Quick Actions control deck providing hardware-synced Torch, Android Settings, and Lock.
 */
@Composable
fun QuickActionsWidgetCard(
    spanCols: Int,
    spanRows: Int,
    isTorchOn: Boolean,
    torchAvailable: Boolean,
    isMoveSource: Boolean,
    transparentBackground: Boolean = false,
    onToggleTorch: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onLockScreen: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val frostedState = if (!transparentBackground) rememberFrostedLayerState() else null
    val (tokens, brushes) = rememberResolvedSurfaceTokensAndBrushes(frostedState)
    val haptics = rememberBoringHaptics()
    val useVertical = spanRows > spanCols
    val isFrosted = tokens.style == SurfaceStyle.FROSTED
    val shape = when {
        useVertical && tokens.style == SurfaceStyle.MATERIAL -> RoundedCornerShape(16.dp)
        useVertical -> RoundedCornerShape(32.dp)
        tokens.style == SurfaceStyle.MATERIAL -> RoundedCornerShape(18.dp)
        else -> RoundedCornerShape(percent = 50)
    }
    val showLabels = spanCols >= 2
    val showDividers = !isFrosted
    val dividerColor = if (transparentBackground) {
        if (isFrosted) tokens.contentOnOverlay.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.14f)
    } else {
        tokens.cardBorder.copy(alpha = 0.22f)
    }
    val outerVerticalPad = if (!useVertical && spanRows == 1) 7.dp else 3.dp
    val torchActiveColor = if (tokens.contentOnOverlay.luminance() < 0.5f) {
        Color(0xFFD97706)
    } else {
        Color(0xFFFFB74D)
    }

    Box(
        modifier = modifier
            .padding(horizontal = 3.dp, vertical = outerVerticalPad)
            .neonGlowBorder(shape, glowRadius = 12.dp, strokeWidth = 1.4.dp, enabled = !transparentBackground)
            .clip(shape)
    ) {
        if (frostedState != null) {
            FrostedGlassBackdropLayer(
                modifier = Modifier.matchParentSize(),
                panel = true,
                state = frostedState
            )
        }
        val bodyContent: @Composable () -> Unit = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (transparentBackground) {
                            Modifier.background(Color.Transparent)
                        } else {
                            Modifier.background(brushes.cardFill)
                        }
                    )
                    .then(
                        when {
                            isMoveSource -> Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
                            transparentBackground -> Modifier
                            else -> Modifier.border(if (isFrosted) 0.85.dp else 1.dp, brushes.cardBorder, shape)
                        }
                    )
            ) {
                if (useVertical) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        QuickActionTile(
                            icon = if (isTorchOn) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff,
                            label = if (isTorchOn) "On" else "Torch",
                            active = isTorchOn,
                            activeColor = torchActiveColor,
                            enabled = torchAvailable,
                            showLabel = showLabels,
                            transparentSurface = transparentBackground,
                            onClick = {
                                haptics.confirm()
                                onToggleTorch()
                            },
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        )
                        if (showDividers) {
                            Box(modifier = Modifier.fillMaxWidth().height(0.75.dp).background(dividerColor))
                        }
                        QuickActionTile(
                            icon = Icons.Outlined.Settings,
                            label = "Settings",
                            active = false,
                            activeColor = MaterialTheme.colorScheme.primary,
                            enabled = true,
                            showLabel = showLabels,
                            transparentSurface = transparentBackground,
                            onClick = {
                                haptics.tap()
                                onOpenSystemSettings()
                            },
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        )
                        if (showDividers) {
                            Box(modifier = Modifier.fillMaxWidth().height(0.75.dp).background(dividerColor))
                        }
                        QuickActionTile(
                            icon = Icons.Outlined.Lock,
                            label = "Lock",
                            active = false,
                            activeColor = MaterialTheme.colorScheme.primary,
                            enabled = true,
                            showLabel = showLabels,
                            transparentSurface = transparentBackground,
                            onClick = {
                                haptics.confirm()
                                onLockScreen()
                            },
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        QuickActionTile(
                            icon = if (isTorchOn) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff,
                            label = if (isTorchOn) "On" else "Torch",
                            active = isTorchOn,
                            activeColor = torchActiveColor,
                            enabled = torchAvailable,
                            showLabel = showLabels,
                            transparentSurface = transparentBackground,
                            onClick = {
                                haptics.confirm()
                                onToggleTorch()
                            },
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        if (showDividers) {
                            Box(
                                modifier = Modifier
                                    .width(0.75.dp)
                                    .fillMaxHeight(0.55f)
                                    .background(dividerColor)
                            )
                        }
                        QuickActionTile(
                            icon = Icons.Outlined.Settings,
                            label = "Settings",
                            active = false,
                            activeColor = MaterialTheme.colorScheme.primary,
                            enabled = true,
                            showLabel = showLabels,
                            transparentSurface = transparentBackground,
                            onClick = {
                                haptics.tap()
                                onOpenSystemSettings()
                            },
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        if (showDividers) {
                            Box(
                                modifier = Modifier
                                    .width(0.75.dp)
                                    .fillMaxHeight(0.55f)
                                    .background(dividerColor)
                            )
                        }
                        QuickActionTile(
                            icon = Icons.Outlined.Lock,
                            label = "Lock",
                            active = false,
                            activeColor = MaterialTheme.colorScheme.primary,
                            enabled = true,
                            showLabel = showLabels,
                            transparentSurface = transparentBackground,
                            onClick = {
                                haptics.confirm()
                                onLockScreen()
                            },
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                }
            }
        }
        if (frostedState != null) {
            ProvideFrostedSurfaceContrast(frostedState.plan, bodyContent)
        } else {
            bodyContent()
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    enabled: Boolean,
    showLabel: Boolean,
    transparentSurface: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = BoringThemeTokens.surfaces
    val interactionSource = remember { MutableInteractionSource() }
    val tileShape = rememberExpressivePressShape(
        interactionSource = interactionSource,
        restingCorner = 18.dp,
        pressedCorner = 11.dp,
        flatCorner = 12.dp
    )
    val bg by animateColorAsState(
        targetValue = if (active) activeColor.copy(alpha = 0.24f) else Color.Transparent,
        animationSpec = tween(200),
        label = "quickActionBg"
    )
    val baseInk = resolveWidgetOverlayInk(tokens, transparentSurface).first
    val fg by animateColorAsState(
        targetValue = if (active) activeColor else baseInk,
        animationSpec = tween(200),
        label = "quickActionFg"
    )

    BoxWithConstraints(
        modifier = modifier
            .tactilePressScale(interactionSource, pressedScale = 0.92f)
            .clip(tileShape)
            .background(bg)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 4.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        val minSide = minOf(maxWidth, maxHeight)
        val scaledIconSize: Dp = (minSide * 0.34f).coerceIn(18.dp, 36.dp)
        val scaledLabelSp = (minSide.value * 0.16f).coerceIn(10f, 15f)
        val iconBounce by animateFloatAsState(
            targetValue = if (active) 1.15f else 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "quickActionIconBounce"
        )
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) fg else fg.copy(alpha = 0.35f),
                modifier = Modifier
                    .size(scaledIconSize)
                    .graphicsLayer {
                        scaleX = iconBounce
                        scaleY = iconBounce
                    }
            )
            if (showLabel) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = scaledLabelSp.sp)
                        .withOptionalWallpaperShadow(transparentSurface, baseInk),
                    color = if (enabled) fg else fg.copy(alpha = 0.35f),
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Refined typed Scribble Pad widget persisting notes across reboots and lock/unlock.
 */
@Composable
fun ScribblePadWidgetCard(
    content: String,
    updatedAtEpochMs: Long,
    isMoveSource: Boolean,
    transparentBackground: Boolean = false,
    onOpenEditor: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val frostedState = if (!transparentBackground) rememberFrostedLayerState() else null
    val (tokens, brushes) = rememberResolvedSurfaceTokensAndBrushes(frostedState)
    val interactionSource = remember { MutableInteractionSource() }
    val isFrosted = tokens.style == SurfaceStyle.FROSTED
    val shape = RoundedCornerShape(24.dp)

    BoxWithConstraints(
        modifier = modifier
            .padding(3.dp)
            .tactilePressScale(interactionSource, pressedScale = 0.97f)
            .neonGlowBorder(shape, glowRadius = 12.dp, strokeWidth = 1.4.dp, enabled = !transparentBackground)
            .clip(shape)
    ) {
        val minDim = minOf(maxWidth.value, maxHeight.value)
        val scaledBodySp = (minDim * 0.088f).coerceIn(13f, 19f)
        val scaledPadding = (minDim * 0.075f).coerceIn(10f, 18f).dp
        if (frostedState != null) {
            FrostedGlassBackdropLayer(
                modifier = Modifier.matchParentSize(),
                panel = true,
                state = frostedState
            )
        }
        val scribbleBody: @Composable () -> Unit = {
            val innerTokens = BoringThemeTokens.surfaces
            val (ink, mutedInk) = resolveWidgetOverlayInk(innerTokens, transparentBackground)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (transparentBackground) {
                            Modifier.background(Color.Transparent)
                        } else {
                            Modifier.background(brushes.cardFill)
                        }
                    )
                    .then(
                        when {
                            isMoveSource -> Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
                            transparentBackground -> Modifier
                            else -> Modifier.border(if (isFrosted) 0.85.dp else 1.dp, brushes.cardBorder, shape)
                        }
                    )
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onOpenEditor
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(scaledPadding),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Text(
                                text = "Scribble",
                                style = MaterialTheme.typography.labelMedium
                                    .withOptionalWallpaperShadow(transparentBackground, ink),
                                color = ink,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (content.isNotBlank() && updatedAtEpochMs > 0L) {
                                Text(
                                    text = formatRelativeNoteTime(updatedAtEpochMs),
                                    style = MaterialTheme.typography.labelSmall
                                        .withOptionalWallpaperShadow(transparentBackground, ink),
                                    color = mutedInk
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.EditNote,
                                contentDescription = "Edit scribble",
                                tint = mutedInk,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        if (content.isBlank()) {
                            Text(
                                text = "Tap to jot down a quick thought...",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = (scaledBodySp - 1f).sp)
                                    .withOptionalWallpaperShadow(transparentBackground, ink),
                                color = mutedInk.copy(alpha = 0.85f),
                                maxLines = 6,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Text(
                                text = content,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = scaledBodySp.sp,
                                    lineHeight = (scaledBodySp * 1.35f).sp
                                ).withOptionalWallpaperShadow(transparentBackground, ink),
                                color = ink,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }
        if (frostedState != null) {
            ProvideFrostedSurfaceContrast(frostedState.plan, scribbleBody)
        } else {
            scribbleBody()
        }
    }
}

/**
 * Focused, theme-styled typed note card dialog with instant Room auto-save,
 * safe Cancel (reverts to pre-edit snapshot), and Undo-protected Clear.
 */
@Composable
fun ScribbleEditorDialog(
    initialContent: String,
    onContentChanged: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val snapshotOnOpen = remember { initialContent }
    var text by remember { mutableStateOf(initialContent) }
    var clearedUndoBuffer by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .imePadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EditNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Scribble Pad",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (clearedUndoBuffer != null) {
                            TextButton(
                                onClick = {
                                    val restored = clearedUndoBuffer.orEmpty()
                                    clearedUndoBuffer = null
                                    text = restored
                                    onContentChanged(restored)
                                }
                            ) {
                                Text("Undo")
                            }
                        } else if (text.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    clearedUndoBuffer = text
                                    text = ""
                                    onContentChanged("")
                                }
                            ) {
                                Text(
                                    text = "Clear",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = text,
                        onValueChange = { updated ->
                            clearedUndoBuffer = null
                            text = updated
                            onContentChanged(updated)
                        },
                        placeholder = { Text("Write quick thoughts...") },
                        shape = RoundedCornerShape(18.dp),
                        minLines = 6,
                        maxLines = 12,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                onContentChanged(snapshotOnOpen)
                                onDismiss()
                            }
                        ) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onContentChanged(text)
                                onDismiss()
                            }
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }
}

private fun formatRelativeNoteTime(epochMs: Long): String {
    val diffSec = ((System.currentTimeMillis() - epochMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Just now"
        diffSec < 3600L -> "${diffSec / 60L}m"
        diffSec < 86400L -> "${diffSec / 3600L}h"
        else -> "${diffSec / 86400L}d"
    }
}

internal fun TextStyle.withOptionalWallpaperShadow(enabled: Boolean, ink: Color = Color.White): TextStyle =
    if (enabled) withContrastWallpaperShadow(ink) else this

internal fun resolveWidgetOverlayInk(tokens: BoringSurfaceTokens, transparentBackground: Boolean): Pair<Color, Color> =
    if (!transparentBackground || tokens.style == SurfaceStyle.FROSTED) {
        tokens.contentOnOverlay to tokens.mutedOnOverlay
    } else {
        Color.White to Color.White.copy(alpha = 0.78f)
    }

/**
 * Shared theme-synced card container used across built-in home widgets and Widget Stack container.
 */
@Composable
fun ThemeWidgetSurface(
    transparentBackground: Boolean,
    isMoveSource: Boolean,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit
) {
    val frostedState = if (!transparentBackground) rememberFrostedLayerState() else null
    val (tokens, brushes) = rememberResolvedSurfaceTokensAndBrushes(frostedState)
    val isFrosted = tokens.style == SurfaceStyle.FROSTED

    Box(
        modifier = modifier
            .clip(shape)
            .neonGlowBorder(
                shape = shape,
                enabled = !transparentBackground || isMoveSource
            )
    ) {
        if (frostedState != null) {
            FrostedGlassBackdropLayer(
                modifier = Modifier.matchParentSize(),
                panel = true,
                state = frostedState
            )
        }
        val surfaceBox: @Composable () -> Unit = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (transparentBackground) {
                            Modifier.background(Color.Transparent)
                        } else {
                            Modifier.background(brushes.cardFill)
                        }
                    )
                    .then(
                        when {
                            isMoveSource -> Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
                            transparentBackground -> Modifier
                            else -> Modifier.border(if (isFrosted) 0.85.dp else 1.dp, brushes.cardBorder, shape)
                        }
                    ),
                content = content
            )
        }
        if (frostedState != null) {
            ProvideFrostedSurfaceContrast(frostedState.plan, surfaceBox)
        } else {
            surfaceBox()
        }
    }
}

data class ScreenTimeWidgetConfig(
    val dailyGoalMinutes: Int = 180,
    val transparentBackground: Boolean = false
) {
    fun toJson(): String = JSONObject().apply {
        put("goalMinutes", dailyGoalMinutes.coerceIn(30, 720))
        put("transparentBg", transparentBackground)
    }.toString()

    companion object {
        fun parse(raw: String?): ScreenTimeWidgetConfig {
            if (raw.isNullOrBlank()) return ScreenTimeWidgetConfig()
            return runCatching {
                val obj = JSONObject(raw)
                ScreenTimeWidgetConfig(
                    dailyGoalMinutes = obj.optInt("goalMinutes", 180).coerceIn(30, 720),
                    transparentBackground = obj.optBoolean("transparentBg", false)
                )
            }.getOrDefault(ScreenTimeWidgetConfig())
        }
    }
}

/**
 * Built-in tile widget that switches immediately to the next configured wallpaper on click.
 */
@Composable
fun NextWallpaperWidgetCard(
    sourceLabel: String?,
    previewBitmap: ImageBitmap? = null,
    isBusy: Boolean,
    isMoveSource: Boolean,
    transparentBackground: Boolean,
    onNextWallpaper: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberBoringHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val cardShape = rememberExpressivePressShape(
        interactionSource = interactionSource,
        restingCorner = 24.dp,
        pressedCorner = 16.dp,
        flatCorner = 16.dp
    )

    ThemeWidgetSurface(
        transparentBackground = transparentBackground,
        isMoveSource = isMoveSource,
        shape = cardShape,
        modifier = modifier
            .tactilePressScale(interactionSource, pressedScale = 0.96f)
            .clickable(
                enabled = !isBusy,
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics.confirm()
                    onNextWallpaper()
                }
            )
    ) {
        val (ink, mutedInk) = resolveWidgetOverlayInk(BoringThemeTokens.surfaces, transparentBackground)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            val compactSquare = maxWidth < 130.dp
            val tallPreview = maxHeight >= 110.dp && maxWidth >= 140.dp
            if (compactSquare) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.Start
                ) {
                    Box(
                        modifier = Modifier
                            .then(
                                if (previewBitmap != null) {
                                    Modifier.size(width = 56.dp, height = 38.dp)
                                } else {
                                    Modifier.size(38.dp)
                                }
                            )
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                            .then(
                                if (previewBitmap != null) {
                                    Modifier.border(
                                        0.75.dp,
                                        ink.copy(alpha = 0.22f),
                                        RoundedCornerShape(12.dp)
                                    )
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (previewBitmap != null) {
                            Image(
                                bitmap = previewBitmap,
                                contentDescription = "Next wallpaper preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (isBusy) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.35f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = if (previewBitmap != null) Color.White else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else if (previewBitmap == null) {
                            Icon(
                                imageVector = Icons.Outlined.Wallpaper,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = if (isBusy) "Applying…" else "Next Wall",
                        style = MaterialTheme.typography.labelLarge.withOptionalWallpaperShadow(transparentBackground, ink),
                        color = ink,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .then(
                                if (tallPreview) {
                                    Modifier
                                        .width(86.dp)
                                        .fillMaxHeight()
                                } else if (previewBitmap != null) {
                                    Modifier.size(width = 72.dp, height = 46.dp)
                                } else {
                                    Modifier.size(44.dp)
                                }
                            )
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
                            .then(
                                if (previewBitmap != null) {
                                    Modifier.border(
                                        0.75.dp,
                                        ink.copy(alpha = 0.22f),
                                        RoundedCornerShape(14.dp)
                                    )
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (previewBitmap != null) {
                            Image(
                                bitmap = previewBitmap,
                                contentDescription = "Next wallpaper preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (isBusy) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.35f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = if (previewBitmap != null) Color.White else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else if (previewBitmap == null) {
                            Icon(
                                imageVector = Icons.Outlined.Wallpaper,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBusy) "Switching…" else "Next Wallpaper",
                            style = MaterialTheme.typography.titleSmall.withOptionalWallpaperShadow(transparentBackground, ink),
                            color = ink,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = sourceLabel?.takeIf { it.isNotBlank() } ?: "Configure source in Settings",
                            style = MaterialTheme.typography.bodySmall.withOptionalWallpaperShadow(transparentBackground, ink),
                            color = mutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Local offline MediaSession widget showing active playback info & transport controls.
 */
@Composable
fun MediaPlayerWidgetCard(
    snapshot: MediaPlaybackSnapshot,
    isMoveSource: Boolean,
    transparentBackground: Boolean,
    onRequestNotificationAccess: () -> Unit,
    onOpenSessionApp: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberBoringHaptics()

    ThemeWidgetSurface(
        transparentBackground = transparentBackground,
        isMoveSource = isMoveSource,
        modifier = modifier
    ) {
        val (ink, mutedInk) = resolveWidgetOverlayInk(BoringThemeTokens.surfaces, transparentBackground)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (!snapshot.hasAccess) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { onRequestNotificationAccess() },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Media Player",
                            style = MaterialTheme.typography.titleSmall.withOptionalWallpaperShadow(transparentBackground, ink),
                            color = ink,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Tap to allow Notification Access",
                            style = MaterialTheme.typography.bodySmall.withOptionalWallpaperShadow(transparentBackground, ink),
                            color = mutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else if (!snapshot.hasActiveSession) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MusicNote,
                            contentDescription = null,
                            tint = mutedInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Nothing Playing",
                            style = MaterialTheme.typography.titleSmall.withOptionalWallpaperShadow(transparentBackground, ink),
                            color = ink,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Start audio in any media app",
                            style = MaterialTheme.typography.bodySmall.withOptionalWallpaperShadow(transparentBackground, ink),
                            color = mutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                val stackedVertical = maxHeight >= 112.dp && maxWidth < 250.dp
                if (stackedVertical) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenSessionApp() }
                        ) {
                            Text(
                                text = snapshot.title,
                                style = MaterialTheme.typography.titleSmall.withOptionalWallpaperShadow(transparentBackground, ink),
                                color = ink,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = snapshot.artist,
                                style = MaterialTheme.typography.bodySmall.withOptionalWallpaperShadow(transparentBackground, ink),
                                color = mutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    haptics.tap()
                                    onSkipPrevious()
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Outlined.SkipPrevious, "Previous track", tint = ink)
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        haptics.confirm()
                                        onTogglePlayPause()
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (snapshot.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                        contentDescription = if (snapshot.isPlaying) "Pause" else "Play",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    haptics.tap()
                                    onSkipNext()
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Outlined.SkipNext, "Next track", tint = ink)
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onOpenSessionApp() }
                        ) {
                            Text(
                                text = snapshot.title,
                                style = MaterialTheme.typography.titleSmall.withOptionalWallpaperShadow(transparentBackground, ink),
                                color = ink,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = snapshot.artist,
                                style = MaterialTheme.typography.bodySmall.withOptionalWallpaperShadow(transparentBackground, ink),
                                color = mutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    haptics.tap()
                                    onSkipPrevious()
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SkipPrevious,
                                    contentDescription = "Previous track",
                                    tint = ink,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        haptics.confirm()
                                        onTogglePlayPause()
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (snapshot.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                        contentDescription = if (snapshot.isPlaying) "Pause" else "Play",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    haptics.tap()
                                    onSkipNext()
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SkipNext,
                                    contentDescription = "Next track",
                                    tint = ink,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Today's local foreground screen time vs daily target budget widget powered by UsageStatsRepository,
 * displaying all tracked apps in a scrollable breakdown matching Focus Mode.
 */
@Composable
fun ScreenTimeWidgetCard(
    config: ScreenTimeWidgetConfig,
    usageState: UsageSummaryState,
    isMoveSource: Boolean,
    onRequestUsageAccess: () -> Unit,
    onRefreshUsage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberBoringHaptics()
    val transparentBg = config.transparentBackground
    var showAllDialog by remember { mutableStateOf(false) }

    ThemeWidgetSurface(
        transparentBackground = transparentBg,
        isMoveSource = isMoveSource,
        modifier = modifier.clickable {
            haptics.tap()
            when (usageState) {
                is UsageSummaryState.PermissionRequired -> onRequestUsageAccess()
                is UsageSummaryState.Ready -> {
                    onRefreshUsage()
                    if (usageState.entries.isNotEmpty()) {
                        showAllDialog = true
                    }
                }
                is UsageSummaryState.Unavailable -> onRefreshUsage()
            }
        }
    ) {
        val (ink, mutedInk) = resolveWidgetOverlayInk(BoringThemeTokens.surfaces, transparentBg)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            val boxMaxHeight = maxHeight
            when (usageState) {
                is UsageSummaryState.PermissionRequired -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.HourglassBottom,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Screen Time",
                                style = MaterialTheme.typography.titleSmall.withOptionalWallpaperShadow(transparentBg, ink),
                                color = ink,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Tap to allow Usage Access",
                                style = MaterialTheme.typography.bodySmall.withOptionalWallpaperShadow(transparentBg, ink),
                                color = mutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                is UsageSummaryState.Unavailable -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.HourglassBottom,
                            contentDescription = null,
                            tint = mutedInk,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Screen Time",
                                style = MaterialTheme.typography.titleSmall.withOptionalWallpaperShadow(transparentBg, ink),
                                color = ink,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = usageState.reason,
                                style = MaterialTheme.typography.bodySmall.withOptionalWallpaperShadow(transparentBg, ink),
                                color = mutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                is UsageSummaryState.Ready -> {
                    val goalMs = config.dailyGoalMinutes.coerceAtLeast(30) * 60_000L
                    val usedMs = usageState.totalForegroundMs
                    val ratio = (usedMs.toFloat() / goalMs.toFloat()).coerceIn(0f, 1f)
                    val overBudget = usedMs > goalMs
                    val goalText = if (config.dailyGoalMinutes % 60 == 0) {
                        "${config.dailyGoalMinutes / 60}h"
                    } else {
                        "${config.dailyGoalMinutes / 60}h ${config.dailyGoalMinutes % 60}m"
                    }
                    val usedText = MinimalCalendarHelper.formatUsageDuration(usedMs)
                    val barColor = if (overBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    val compactSingleRow = boxMaxHeight < 108.dp

                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(if (compactSingleRow) 4.dp else 7.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = usedText,
                                    style = (if (compactSingleRow) {
                                        MaterialTheme.typography.titleMedium
                                    } else {
                                        MaterialTheme.typography.titleLarge
                                    }).copy(fontFeatureSettings = "tnum").withOptionalWallpaperShadow(transparentBg, ink),
                                    color = ink,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Text(
                                    text = "/ $goalText · ${usageState.entries.size} app${if (usageState.entries.size == 1) "" else "s"}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
                                        .withOptionalWallpaperShadow(transparentBg, ink),
                                    color = if (overBudget) MaterialTheme.colorScheme.error else mutedInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    haptics.tap()
                                    onRefreshUsage()
                                },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Refresh usage",
                                    tint = mutedInk,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(ink.copy(alpha = 0.16f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(ratio.coerceAtLeast(if (usedMs > 0L) 0.04f else 0f))
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(barColor)
                            )
                        }

                        if (usageState.entries.isEmpty()) {
                            Text(
                                text = "No app usage recorded yet today",
                                style = MaterialTheme.typography.labelSmall.withOptionalWallpaperShadow(transparentBg, ink),
                                color = mutedInk,
                                maxLines = 1
                            )
                        } else if (compactSingleRow) {
                            val top = usageState.entries.first()
                            Text(
                                text = "${top.appLabel} (${MinimalCalendarHelper.formatUsageDuration(top.foregroundMs)}) · Tap for all ${usageState.entries.size}",
                                style = MaterialTheme.typography.labelSmall.withOptionalWallpaperShadow(transparentBg, ink),
                                color = mutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            val maxEntryMs = usageState.entries.first().foregroundMs.coerceAtLeast(1L)
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentPadding = PaddingValues(top = 2.dp, bottom = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                itemsIndexed(
                                    items = usageState.entries,
                                    key = { _, item -> item.packageName }
                                ) { idx, entry ->
                                    val entryRatio = (entry.foregroundMs.toFloat() / maxEntryMs.toFloat())
                                        .coerceIn(0.05f, 1f)
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = entry.appLabel,
                                                style = MaterialTheme.typography.labelMedium
                                                    .withOptionalWallpaperShadow(transparentBg, ink),
                                                color = ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = MinimalCalendarHelper.formatUsageDuration(entry.foregroundMs),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFeatureSettings = "tnum"
                                                ).withOptionalWallpaperShadow(transparentBg, ink),
                                                color = mutedInk,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(CircleShape)
                                                .background(ink.copy(alpha = 0.14f))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(entryRatio)
                                                    .height(4.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (idx == 0) MaterialTheme.colorScheme.primary
                                                        else ink.copy(alpha = 0.48f)
                                                    )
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

    if (showAllDialog && usageState is UsageSummaryState.Ready) {
        ScreenTimeAllAppsDialog(
            usageState = usageState,
            dailyGoalMinutes = config.dailyGoalMinutes,
            onRefresh = onRefreshUsage,
            onDismiss = { showAllDialog = false }
        )
    }
}

@Composable
private fun ScreenTimeAllAppsDialog(
    usageState: UsageSummaryState.Ready,
    dailyGoalMinutes: Int,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    val maxEntryMs = usageState.entries.firstOrNull()?.foregroundMs?.coerceAtLeast(1L) ?: 1L
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 20.dp, vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
                    .heightIn(max = 600.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Today's Usage (${MinimalCalendarHelper.formatUsageDuration(usageState.totalForegroundMs)})",
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${usageState.entries.size} apps · Goal ${dailyGoalMinutes / 60}h ${dailyGoalMinutes % 60}m".replace(" 0m", ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onRefresh) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Refresh")
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(usageState.entries, key = { _, e -> e.packageName }) { idx, entry ->
                            val ratio = (entry.foregroundMs.toFloat() / maxEntryMs.toFloat()).coerceIn(0.05f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = entry.appLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = MinimalCalendarHelper.formatUsageDuration(entry.foregroundMs),
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(ratio)
                                            .height(6.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (idx == 0) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.secondary
                                            )
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(onClick = onDismiss) {
                            Text("Close")
                        }
                    }
                }
            }
        }
    }
}

enum class SearchEnginePreset(val displayName: String, val searchUrlPrefix: String) {
    GOOGLE("Google", "https://www.google.com/search?q="),
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q="),
    STARTPAGE("Startpage", "https://www.startpage.com/sp/search?query="),
    BING("Bing", "https://www.bing.com/search?q=")
}

data class SearchWidgetConfig(
    val engine: SearchEnginePreset = SearchEnginePreset.GOOGLE,
    val transparentBackground: Boolean = false
) {
    fun toJson(): String = JSONObject().apply {
        put("engine", engine.name)
        put("transparentBg", transparentBackground)
    }.toString()

    companion object {
        fun parse(raw: String?): SearchWidgetConfig {
            if (raw.isNullOrBlank()) return SearchWidgetConfig()
            return runCatching {
                val obj = JSONObject(raw)
                val engine = SearchEnginePreset.entries.firstOrNull {
                    it.name == obj.optString("engine")
                } ?: SearchEnginePreset.GOOGLE
                SearchWidgetConfig(
                    engine = engine,
                    transparentBackground = obj.optBoolean("transparentBg", false)
                )
            }.getOrDefault(SearchWidgetConfig())
        }
    }
}

/**
 * Built-in theme-synced web search bar widget that launches the default browser with the typed query.
 */
@Composable
fun SearchWidgetCard(
    config: SearchWidgetConfig,
    isMoveSource: Boolean,
    inMoveMode: Boolean,
    holdArmed: Boolean,
    onSelectMoveTarget: () -> Unit,
    onSearchSubmit: (query: String, engine: SearchEnginePreset) -> Unit,
    onEditingChanged: (isEditing: Boolean, boundsInWindow: Rect?) -> Unit = { _, _ -> },
    appliedImeShiftPx: Float = 0f,
    modifier: Modifier = Modifier
) {
    val outerTokens = BoringThemeTokens.surfaces
    val haptics = rememberBoringHaptics()
    val transparentBg = config.transparentBackground
    val isMaterial = outerTokens.style == SurfaceStyle.MATERIAL
    val shape = if (isMaterial) RoundedCornerShape(18.dp) else RoundedCornerShape(percent = 50)

    var query by remember { mutableStateOf("") }
    var isEditing by remember { mutableStateOf(false) }
    var restingBounds by remember { mutableStateOf<Rect?>(null) }
    var sawImeOpenDuringEdit by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0

    fun stopEditing() {
        isEditing = false
        sawImeOpenDuringEdit = false
        focusManager.clearFocus()
        keyboard?.hide()
        onEditingChanged(false, null)
    }

    fun submitSearch() {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        haptics.confirm()
        onSearchSubmit(trimmed, config.engine)
        query = ""
        stopEditing()
    }

    LaunchedEffect(isEditing) {
        onEditingChanged(isEditing, if (isEditing) restingBounds else null)
        if (isEditing) {
            runCatching { focusRequester.requestFocus() }
            keyboard?.show()
        }
    }

    LaunchedEffect(isEditing, imeVisible) {
        if (!isEditing) {
            sawImeOpenDuringEdit = false
        } else if (imeVisible) {
            sawImeOpenDuringEdit = true
        } else if (sawImeOpenDuringEdit) {
            stopEditing()
        }
    }

    LaunchedEffect(configuration.screenWidthDp, configuration.screenHeightDp) {
        if (isEditing) {
            stopEditing()
        }
    }

    LaunchedEffect(holdArmed, inMoveMode) {
        if ((holdArmed || inMoveMode) && isEditing) {
            stopEditing()
        }
    }

    ThemeWidgetSurface(
        transparentBackground = transparentBg,
        isMoveSource = isMoveSource,
        shape = shape,
        modifier = modifier
            .padding(horizontal = 3.dp, vertical = 5.dp)
            .onGloballyPositioned { coords ->
                val bounds = coords.boundsInWindow()
                val unshifted = if (appliedImeShiftPx != 0f) {
                    bounds.translate(0f, appliedImeShiftPx)
                } else {
                    bounds
                }
                if (!isEditing) {
                    restingBounds = unshifted
                } else if (restingBounds == null) {
                    restingBounds = unshifted
                    onEditingChanged(true, unshifted)
                }
            }
            .then(
                if (!isEditing) {
                    Modifier.clickable {
                        haptics.tap()
                        if (inMoveMode) {
                            onSelectMoveTarget()
                        } else {
                            isEditing = true
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        val (ink, mutedInk) = resolveWidgetOverlayInk(BoringThemeTokens.surfaces, transparentBg)
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (isEditing) {
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = ink)
                            .withOptionalWallpaperShadow(transparentBg, ink),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { submitSearch() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .onPreviewKeyEvent { ev ->
                                if (ev.type == KeyEventType.KeyUp &&
                                    (ev.key == Key.Enter || ev.key == Key.NumPadEnter)
                                ) {
                                    submitSearch()
                                    true
                                } else {
                                    false
                                }
                            },
                        decorationBox = { inner ->
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search ${config.engine.displayName}…",
                                    style = MaterialTheme.typography.bodyMedium
                                        .withOptionalWallpaperShadow(transparentBg, ink),
                                    color = mutedInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            inner()
                        }
                    )
                } else {
                    Text(
                        text = if (query.isNotEmpty()) query else "Search ${config.engine.displayName}…",
                        style = MaterialTheme.typography.bodyMedium
                            .withOptionalWallpaperShadow(transparentBg, ink),
                        color = if (query.isNotEmpty()) ink else mutedInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isEditing) {
                IconButton(
                    onClick = {
                        haptics.tap()
                        if (query.isNotEmpty()) {
                            query = ""
                        } else {
                            stopEditing()
                        }
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = if (query.isNotEmpty()) "Clear query" else "Close search",
                        tint = mutedInk,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(
                    alpha = if (query.isNotBlank()) 0.92f else 0.20f
                ),
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable {
                        if (inMoveMode) {
                            onSelectMoveTarget()
                        } else if (query.isNotBlank()) {
                            submitSearch()
                        } else {
                            haptics.tap()
                            isEditing = true
                        }
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Search in browser",
                        tint = if (query.isNotBlank()) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
