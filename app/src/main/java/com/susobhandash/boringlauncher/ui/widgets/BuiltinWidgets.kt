package com.susobhandash.boringlauncher.ui.widgets

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.ui.theme.rememberExpressivePressShape
import com.susobhandash.boringlauncher.ui.theme.rememberSurfaceBrushes
import com.susobhandash.boringlauncher.ui.theme.tactilePressScale
import kotlinx.coroutines.delay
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
    val tokens = BoringThemeTokens.surfaces
    val brushes = rememberSurfaceBrushes(tokens)
    val shape = RoundedCornerShape(24.dp)
    val showLabels = spanCols >= 2
    val useVertical = spanRows > spanCols

    Box(
        modifier = modifier
            .padding(3.dp)
            .clip(shape)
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
                    else -> Modifier.border(1.dp, brushes.cardBorder, shape)
                }
            )
            .padding(7.dp)
    ) {
        if (useVertical) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                QuickActionTile(
                    icon = if (isTorchOn) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff,
                    label = if (isTorchOn) "Torch On" else "Torch",
                    active = isTorchOn,
                    activeColor = Color(0xFFFFB74D),
                    enabled = torchAvailable,
                    showLabel = showLabels,
                    onClick = onToggleTorch,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
                QuickActionTile(
                    icon = Icons.Outlined.Settings,
                    label = "Settings",
                    active = false,
                    activeColor = MaterialTheme.colorScheme.primary,
                    enabled = true,
                    showLabel = showLabels,
                    onClick = onOpenSystemSettings,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
                QuickActionTile(
                    icon = Icons.Outlined.Lock,
                    label = "Lock",
                    active = false,
                    activeColor = MaterialTheme.colorScheme.primary,
                    enabled = true,
                    showLabel = showLabels,
                    onClick = onLockScreen,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickActionTile(
                    icon = if (isTorchOn) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff,
                    label = if (isTorchOn) "On" else "Torch",
                    active = isTorchOn,
                    activeColor = Color(0xFFFFB74D),
                    enabled = torchAvailable,
                    showLabel = showLabels,
                    onClick = onToggleTorch,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                QuickActionTile(
                    icon = Icons.Outlined.Settings,
                    label = "Settings",
                    active = false,
                    activeColor = MaterialTheme.colorScheme.primary,
                    enabled = true,
                    showLabel = showLabels,
                    onClick = onOpenSystemSettings,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                QuickActionTile(
                    icon = Icons.Outlined.Lock,
                    label = "Lock",
                    active = false,
                    activeColor = MaterialTheme.colorScheme.primary,
                    enabled = true,
                    showLabel = showLabels,
                    onClick = onLockScreen,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = BoringThemeTokens.surfaces
    val interactionSource = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = if (active) activeColor.copy(alpha = 0.24f) else tokens.badgeContainer,
        animationSpec = tween(200),
        label = "quickActionBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (active) activeColor.copy(alpha = 0.72f) else tokens.cardBorder,
        animationSpec = tween(200),
        label = "quickActionBorder"
    )
    val fg by animateColorAsState(
        targetValue = if (active) activeColor else tokens.contentOnOverlay,
        animationSpec = tween(200),
        label = "quickActionFg"
    )

    val tileShape = rememberExpressivePressShape(
        interactionSource = interactionSource,
        restingCorner = 16.dp,
        pressedCorner = 9.dp
    )

    Column(
        modifier = modifier
            .tactilePressScale(interactionSource, pressedScale = 0.93f)
            .clip(tileShape)
            .background(bg)
            .border(1.dp, borderColor, tileShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        val iconBounce by animateFloatAsState(
            targetValue = if (active) 1.15f else 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "quickActionIconBounce"
        )
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) fg else fg.copy(alpha = 0.35f),
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer {
                    scaleX = iconBounce
                    scaleY = iconBounce
                }
        )
        if (showLabel) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) fg else fg.copy(alpha = 0.35f),
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
    val tokens = BoringThemeTokens.surfaces
    val brushes = rememberSurfaceBrushes(tokens)
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .padding(3.dp)
            .tactilePressScale(interactionSource, pressedScale = 0.97f)
            .clip(shape)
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
                    else -> Modifier.border(1.dp, brushes.cardBorder, shape)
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
                .padding(12.dp),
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
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.contentOnOverlay,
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
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.mutedOnOverlay
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.EditNote,
                        contentDescription = "Edit scribble",
                        tint = tokens.mutedOnOverlay,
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
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedOnOverlay.copy(alpha = 0.8f),
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.contentOnOverlay,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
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
