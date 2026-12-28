package com.susobhandash.boringlauncher.ui.widgets

import com.susobhandash.boringlauncher.BoringApplication
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Check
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
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.core.graphics.drawable.toBitmap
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
import androidx.compose.ui.platform.LocalContext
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
import com.susobhandash.boringlauncher.ui.theme.nothingDotMatrix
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
            .tactilePressScale(interactionSource, pressedScale = 0.96f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onOpenSystemClock
            )
    )
}

enum class QuickActionItem(val displayName: String, val shortLabel: String) {
    TORCH("Torch", "Torch"),
    SETTINGS("Android Settings", "Settings"),
    LOCK("Lock Screen", "Lock"),
    ACCESSIBILITY("Accessibility Settings", "Access"),
    MINIMAL_MODE("Minimal Mode", "Minimal")
}

data class QuickActionsWidgetConfig(
    val actions: List<QuickActionItem> = DEFAULT_ACTIONS,
    val transparentBackground: Boolean = false
) {
    fun toJson(): String {
        val actionsJson = actions.distinct().take(4).joinToString(",") { "\"${it.name}\"" }
        return """{"actions":[$actionsJson],"transparentBg":$transparentBackground}"""
    }

    companion object {
        val DEFAULT_ACTIONS = listOf(
            QuickActionItem.TORCH,
            QuickActionItem.SETTINGS,
            QuickActionItem.LOCK
        )

        private val ACTIONS_ARRAY_REGEX = Regex(""""actions"\s*:\s*\[(.*?)]""", RegexOption.DOT_MATCHES_ALL)
        private val QUOTED_TOKEN_REGEX = Regex(""""([A-Z0-9_]+)"""")
        private val TRANSPARENT_REGEX = Regex(""""transparentBg"\s*:\s*(true|false)""")

        fun parse(raw: String?): QuickActionsWidgetConfig {
            if (raw.isNullOrBlank()) return QuickActionsWidgetConfig()
            val trimmed = raw.trim()
            if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) return QuickActionsWidgetConfig()
            val arrayBody = ACTIONS_ARRAY_REGEX.find(trimmed)?.groupValues?.get(1)
            val parsed = buildList {
                if (arrayBody != null) {
                    QUOTED_TOKEN_REGEX.findAll(arrayBody).forEach { match ->
                        val name = match.groupValues[1]
                        QuickActionItem.entries.firstOrNull { it.name == name }?.let { add(it) }
                    }
                }
            }.distinct().take(4)
            val transparent = TRANSPARENT_REGEX.find(trimmed)?.groupValues?.get(1)?.toBooleanStrictOrNull() ?: false
            return QuickActionsWidgetConfig(
                actions = parsed.ifEmpty { DEFAULT_ACTIONS },
                transparentBackground = transparent
            )
        }
    }
}

/**
 * Configurable tactile Quick Actions control deck (1–4 user-selected shortcuts).
 */
@Composable
fun QuickActionsWidgetCard(
    spanCols: Int,
    spanRows: Int,
    config: QuickActionsWidgetConfig = QuickActionsWidgetConfig(),
    isTorchOn: Boolean,
    torchAvailable: Boolean,
    isAccessibilityEnabled: Boolean = false,
    isMoveSource: Boolean,
    transparentBackground: Boolean = false,
    onToggleTorch: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onLockScreen: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit = {},
    onEnterMinimalMode: () -> Unit = {},
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val actions = remember(config.actions) {
        config.actions.distinct().take(4).ifEmpty { QuickActionsWidgetConfig.DEFAULT_ACTIONS }
    }
    val actionCount = actions.size.coerceAtLeast(1)
    val effectiveTransparentBg = transparentBackground || config.transparentBackground
    val frostedState = if (!effectiveTransparentBg) rememberFrostedLayerState() else null
    val (tokens, brushes) = rememberResolvedSurfaceTokensAndBrushes(frostedState)
    val haptics = rememberBoringHaptics()
    val fontScale = LocalDensity.current.fontScale * (MaterialTheme.typography.bodyMedium.fontSize.value / 14f).coerceAtLeast(0.8f)
    BoxWithConstraints(modifier = modifier) {
    val useVertical = maxHeight > maxWidth
    val isFrosted = tokens.style == SurfaceStyle.FROSTED
    val shape = when {
        useVertical && tokens.style == SurfaceStyle.MATERIAL -> RoundedCornerShape(16.dp)
        useVertical -> RoundedCornerShape(32.dp)
        tokens.style == SurfaceStyle.MATERIAL -> RoundedCornerShape(18.dp)
        else -> RoundedCornerShape(percent = 50)
    }
    val showLabels = (if (useVertical) maxHeight / actionCount else maxWidth / actionCount) / fontScale >= 56.dp &&
        (if (useVertical) maxWidth else maxHeight) / fontScale >= 54.dp
    val showDividers = !isFrosted && actionCount > 1
    val dividerColor = if (effectiveTransparentBg) {
        if (isFrosted) tokens.contentOnOverlay.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.14f)
    } else {
        tokens.cardBorder.copy(alpha = 0.22f)
    }
    val torchActiveColor = when {
        tokens.style == SurfaceStyle.NOTHING -> Color(0xFFD71921)
        tokens.contentOnOverlay.luminance() < 0.5f -> Color(0xFFD97706)
        else -> Color(0xFFFFB74D)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .neonGlowBorder(shape, glowRadius = 12.dp, strokeWidth = 1.4.dp, enabled = !effectiveTransparentBg)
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
                        if (effectiveTransparentBg) {
                            Modifier.background(Color.Transparent)
                        } else {
                            Modifier
                                .background(brushes.cardFill)
                                .nothingDotMatrix(enabled = true)
                        }
                    )
                    .then(
                        when {
                            isMoveSource -> Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
                            effectiveTransparentBg -> Modifier
                            else -> Modifier.border(if (isFrosted) 0.85.dp else 1.dp, brushes.cardBorder, shape)
                        }
                    )
            ) {
                @Composable
                fun segmentShapeFor(index: Int): Shape {
                    val isFirst = index == 0
                    val isLast = index == actions.lastIndex
                    val outerCorner = if (tokens.style == SurfaceStyle.MATERIAL) {
                        if (useVertical) 16.dp else 18.dp
                    } else {
                        if (useVertical) 32.dp else 999.dp
                    }
                    val innerCorner = 10.dp
                    return if (actionCount == 1) {
                        shape
                    } else if (useVertical) {
                        RoundedCornerShape(
                            topStart = if (isFirst) outerCorner else innerCorner,
                            topEnd = if (isFirst) outerCorner else innerCorner,
                            bottomStart = if (isLast) outerCorner else innerCorner,
                            bottomEnd = if (isLast) outerCorner else innerCorner
                        )
                    } else {
                        RoundedCornerShape(
                            topStart = if (isFirst) outerCorner else innerCorner,
                            bottomStart = if (isFirst) outerCorner else innerCorner,
                            topEnd = if (isLast) outerCorner else innerCorner,
                            bottomEnd = if (isLast) outerCorner else innerCorner
                        )
                    }
                }

                @Composable
                fun renderActionTile(item: QuickActionItem, index: Int, tileModifier: Modifier) {
                    val segShape = segmentShapeFor(index)
                    when (item) {
                        QuickActionItem.TORCH -> QuickActionTile(
                            icon = if (isTorchOn) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff,
                            label = if (isTorchOn) "On" else "Torch",
                            active = isTorchOn,
                            activeColor = torchActiveColor,
                            enabled = torchAvailable,
                            showLabel = showLabels,
                            transparentSurface = effectiveTransparentBg,
                            shapeOverride = segShape,
                            onClick = {
                                haptics.tap()
                                onToggleTorch()
                            },
                            modifier = tileModifier
                        )

                        QuickActionItem.SETTINGS -> QuickActionTile(
                            icon = Icons.Outlined.Settings,
                            label = "Settings",
                            active = false,
                            activeColor = MaterialTheme.colorScheme.primary,
                            enabled = true,
                            showLabel = showLabels,
                            transparentSurface = effectiveTransparentBg,
                            shapeOverride = segShape,
                            onClick = {
                                haptics.tap()
                                onOpenSystemSettings()
                            },
                            modifier = tileModifier
                        )

                        QuickActionItem.LOCK -> QuickActionTile(
                            icon = Icons.Outlined.Lock,
                            label = "Lock",
                            active = false,
                            activeColor = MaterialTheme.colorScheme.primary,
                            enabled = true,
                            showLabel = showLabels,
                            transparentSurface = effectiveTransparentBg,
                            shapeOverride = segShape,
                            onClick = {
                                haptics.tap()
                                onLockScreen()
                            },
                            modifier = tileModifier
                        )

                        QuickActionItem.ACCESSIBILITY -> QuickActionTile(
                            icon = Icons.Outlined.AccessibilityNew,
                            label = if (isAccessibilityEnabled) "Access On" else "Access",
                            active = isAccessibilityEnabled,
                            activeColor = torchActiveColor,
                            enabled = true,
                            showLabel = showLabels,
                            transparentSurface = effectiveTransparentBg,
                            shapeOverride = segShape,
                            onClick = {
                                haptics.tap()
                                onOpenAccessibilitySettings()
                            },
                            modifier = tileModifier
                        )

                        QuickActionItem.MINIMAL_MODE -> QuickActionTile(
                            icon = Icons.Outlined.CenterFocusStrong,
                            label = "Minimal",
                            active = false,
                            activeColor = MaterialTheme.colorScheme.primary,
                            enabled = true,
                            showLabel = showLabels,
                            transparentSurface = effectiveTransparentBg,
                            shapeOverride = segShape,
                            onClick = {
                                haptics.tap()
                                onEnterMinimalMode()
                            },
                            modifier = tileModifier
                        )
                    }
                }

                if (useVertical) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        actions.forEachIndexed { index, item ->
                            renderActionTile(item, index, Modifier.weight(1f).fillMaxWidth())
                            if (showDividers && index < actions.lastIndex) {
                                Box(modifier = Modifier.fillMaxWidth().height(0.75.dp).background(dividerColor))
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        actions.forEachIndexed { index, item ->
                            renderActionTile(item, index, Modifier.weight(1f).fillMaxHeight())
                            if (showDividers && index < actions.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .width(0.75.dp)
                                        .fillMaxHeight(0.55f)
                                        .background(dividerColor)
                                )
                            }
                        }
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
}

@Composable
internal fun QuickActionTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    enabled: Boolean,
    showLabel: Boolean,
    transparentSurface: Boolean = false,
    shapeOverride: Shape? = null,
    solidActiveFill: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = BoringThemeTokens.surfaces
    val interactionSource = remember { MutableInteractionSource() }
    val tileShape = shapeOverride ?: rememberExpressivePressShape(
        interactionSource = interactionSource,
        restingCorner = 18.dp,
        pressedCorner = 11.dp,
        flatCorner = 12.dp
    )
    val bg by animateColorAsState(
        targetValue = when {
            !active -> Color.Transparent
            solidActiveFill -> activeColor
            else -> activeColor.copy(alpha = 0.24f)
        },
        animationSpec = tween(200),
        label = "quickActionBg"
    )
    val baseInk = resolveWidgetOverlayInk(tokens, transparentSurface).first
    val fg by animateColorAsState(
        targetValue = when {
            !active -> baseInk
            solidActiveFill -> MaterialTheme.colorScheme.onPrimary
            else -> activeColor
        },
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
                            Modifier
                                .background(brushes.cardFill)
                                .nothingDotMatrix(enabled = true)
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
        val isNothing = tokens.style == SurfaceStyle.NOTHING
        val surfaceBox: @Composable () -> Unit = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (transparentBackground) {
                            Modifier.background(Color.Transparent)
                        } else {
                            Modifier
                                .background(brushes.cardFill)
                                .nothingDotMatrix(enabled = true)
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
                content()
                if (isNothing && !transparentBackground) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 9.dp, end = 9.dp)
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFD71921))
                    )
                }
            }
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
    val engine = (LocalContext.current.applicationContext as BoringApplication).wallpaperEngine
    val action by engine.widgetAction.collectAsStateWithLifecycle()
    val busy = isBusy || action.busy
    val haptics = rememberBoringHaptics()
    val interaction = remember { MutableInteractionSource() }
    val shape = rememberExpressivePressShape(interactionSource = interaction, restingCorner = 24.dp,
        pressedCorner = 16.dp, flatCorner = 16.dp)
    ThemeWidgetSurface(transparentBackground = transparentBackground, isMoveSource = isMoveSource, shape = shape,
        modifier = modifier.tactilePressScale(interaction, pressedScale = 0.97f)
            .clickable(enabled = !busy, interactionSource = interaction, indication = null) {
                haptics.tap(); onNextWallpaper()
            }.semantics { contentDescription = "Next wallpaper. Source: ${sourceLabel ?: "not configured"}. ${action.message ?: ""}" }
    ) {
        val (ink, mutedInk) = resolveWidgetOverlayInk(BoringThemeTokens.surfaces, transparentBackground)
        val fontScale = LocalDensity.current.fontScale * (MaterialTheme.typography.bodyMedium.fontSize.value / 14f).coerceAtLeast(0.8f)
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val availableHeight = maxHeight
            val availableWidth = maxWidth
            val verticalPad = if (availableHeight < 78.dp) 2.dp else 6.dp
            val horizontalStart = if (availableWidth < 150.dp) 8.dp else 10.dp
            val tiny = availableWidth / fontScale < 88.dp || availableHeight < 34.dp
            val ultraNarrowTitle = availableWidth / fontScale < 125.dp
            val compactRow = availableHeight < 76.dp
            val showPreview = availableWidth / fontScale >= 118.dp
            val showActions = availableWidth / fontScale >= 112.dp
            val showSubtitle = !tiny && availableHeight >= 44.dp
            val previewSize = (availableHeight - verticalPad * 2 - 6.dp).coerceIn(30.dp, 54.dp).let {
                if (availableWidth / fontScale < 170.dp) it.coerceAtMost(38.dp) else it
            }
            val previewRadius = if (previewSize <= 40.dp) 10.dp else 15.dp
            val controlsHeight = (availableHeight - verticalPad * 2).coerceIn(30.dp, 44.dp)
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(start = horizontalStart, end = 4.dp, top = verticalPad, bottom = verticalPad),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compactRow || availableWidth / fontScale < 180.dp) 7.dp else 10.dp)
            ) {
                if (showPreview) Box(
                    Modifier
                        .size(previewSize)
                        .clip(RoundedCornerShape(previewRadius))
                        .background(ink.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (previewBitmap != null) Image(previewBitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else Icon(Icons.Outlined.Wallpaper, null, tint = ink, modifier = Modifier.size((previewSize * 0.55f).coerceAtLeast(18.dp)))
                }
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(if (compactRow) 0.dp else 2.dp)
                ) {
                    if (tiny) {
                        if (busy) CircularProgressIndicator(Modifier.size(22.dp), color = ink, strokeWidth = 2.dp)
                        else Icon(
                            if (action.message != null) Icons.Outlined.Check else Icons.Outlined.Wallpaper,
                            if (action.message != null) "Wallpaper applied" else "Next wallpaper",
                            tint = ink
                        )
                    } else {
                        Text(
                            text = if (busy) "Applying" else if (action.message != null) {
                                if (ultraNarrowTitle) "Done" else "Applied"
                            } else if (ultraNarrowTitle) {
                                "Next"
                            } else {
                                "Next Wallpaper"
                            },
                            style = if (compactRow) {
                                MaterialTheme.typography.labelLarge.copy(lineHeight = 16.sp)
                            } else {
                                MaterialTheme.typography.titleSmall
                            },
                            fontWeight = FontWeight.SemiBold,
                            color = ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (showSubtitle) {
                            Text(
                                text = sourceLabel ?: "Choose source in Settings",
                                style = if (compactRow) {
                                    MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 14.sp)
                                } else {
                                    MaterialTheme.typography.bodySmall
                                },
                                color = mutedInk,
                                maxLines = if (availableHeight / fontScale >= 110.dp) 2 else 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (showActions) Box(Modifier.size(width = 32.dp, height = controlsHeight), contentAlignment = Alignment.Center) {
                    WallpaperLibraryControls(
                        engine = engine,
                        compact = true,
                        isBusy = busy,
                        busyIndicatorInk = ink
                    )
                }
            }
        }
    }
}

data class MediaPlayerWidgetConfig(
    val preferredPlayerPackage: String? = null,
    val transparentBackground: Boolean = false
) {
    fun toJson(): String {
        val pkgPart = preferredPlayerPackage?.trim()?.takeIf { it.isNotEmpty() }?.let { pkg ->
            val escaped = pkg.replace("\\", "\\\\").replace("\"", "\\\"")
            """"preferredPkg":"$escaped","""
        }.orEmpty()
        return """{$pkgPart"transparentBg":$transparentBackground}"""
    }

    companion object {
        private val PREFERRED_PKG_REGEX = Regex(""""preferredPkg"\s*:\s*"((?:\\.|[^"\\])*)"""")
        private val TRANSPARENT_REGEX = Regex(""""transparentBg"\s*:\s*(true|false)""")

        fun parse(raw: String?): MediaPlayerWidgetConfig {
            if (raw.isNullOrBlank()) return MediaPlayerWidgetConfig()
            val trimmed = raw.trim()
            if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) return MediaPlayerWidgetConfig()
            val pkg = PREFERRED_PKG_REGEX.find(trimmed)?.groupValues?.get(1)
                ?.replace("\\\"", "\"")
                ?.replace("\\\\", "\\")
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
            val transparent = TRANSPARENT_REGEX.find(trimmed)?.groupValues?.get(1)?.toBooleanStrictOrNull() ?: false
            return MediaPlayerWidgetConfig(
                preferredPlayerPackage = pkg,
                transparentBackground = transparent
            )
        }
    }
}

internal data class ResolvedMediaDisplay(
    val title: String,
    val subtitle: String,
    val playerLabel: String?,
    val targetPackage: String?,
    val isPlaying: Boolean,
    val hasControllableSession: Boolean,
    val artwork: ImageBitmap?
)

internal fun resolveDisplayedMediaState(
    snapshot: MediaPlaybackSnapshot,
    config: MediaPlayerWidgetConfig,
    preferredAppLabel: String?
): ResolvedMediaDisplay {
    val preferredPkg = config.preferredPlayerPackage?.takeIf { it.isNotBlank() }
    if (!snapshot.hasAccess) {
        return ResolvedMediaDisplay(
            title = preferredAppLabel ?: "Media Player",
            subtitle = "Tap to allow notification access",
            playerLabel = preferredAppLabel,
            targetPackage = preferredPkg,
            isPlaying = false,
            hasControllableSession = false,
            artwork = null
        )
    }

    val sessions = snapshot.sessions
    val playingSession = if (preferredPkg != null) {
        sessions.firstOrNull { it.isPlaying && it.packageName == preferredPkg }
            ?: sessions.firstOrNull { it.isPlaying }
    } else {
        sessions.firstOrNull { it.isPlaying }
    }
    if (playingSession != null) {
        return ResolvedMediaDisplay(
            title = playingSession.title,
            subtitle = playingSession.artist,
            playerLabel = playingSession.appLabel,
            targetPackage = playingSession.packageName,
            isPlaying = true,
            hasControllableSession = true,
            artwork = playingSession.artwork
        )
    }

    if (preferredPkg != null) {
        val preferredSession = sessions.firstOrNull { it.packageName == preferredPkg }
        if (preferredSession != null) {
            return ResolvedMediaDisplay(
                title = preferredSession.title,
                subtitle = preferredSession.artist,
                playerLabel = preferredSession.appLabel,
                targetPackage = preferredSession.packageName,
                isPlaying = false,
                hasControllableSession = true,
                artwork = preferredSession.artwork
            )
        }
        val label = preferredAppLabel ?: preferredPkg.substringAfterLast('.')
        return ResolvedMediaDisplay(
            title = label,
            subtitle = "Tap to open $label",
            playerLabel = label,
            targetPackage = preferredPkg,
            isPlaying = false,
            hasControllableSession = false,
            artwork = null
        )
    }

    val fallbackSession = sessions.firstOrNull { it.title.isNotBlank() } ?: sessions.firstOrNull()
    if (fallbackSession != null) {
        return ResolvedMediaDisplay(
            title = fallbackSession.title,
            subtitle = fallbackSession.artist,
            playerLabel = fallbackSession.appLabel,
            targetPackage = fallbackSession.packageName,
            isPlaying = fallbackSession.isPlaying,
            hasControllableSession = true,
            artwork = fallbackSession.artwork
        )
    }

    if (snapshot.hasActiveSession) {
        return ResolvedMediaDisplay(
            title = snapshot.title.ifBlank { snapshot.appLabel.ifBlank { "Media Player" } },
            subtitle = snapshot.artist.ifBlank { if (snapshot.isPlaying) "Playing" else "Paused" },
            playerLabel = snapshot.appLabel.takeIf { it.isNotBlank() },
            targetPackage = snapshot.packageName,
            isPlaying = snapshot.isPlaying,
            hasControllableSession = true,
            artwork = snapshot.artwork
        )
    }

    return ResolvedMediaDisplay(
        title = "Nothing playing",
        subtitle = "Hold to select a music player",
        playerLabel = null,
        targetPackage = null,
        isPlaying = false,
        hasControllableSession = false,
        artwork = null
    )
}

@Composable
fun MediaPlayerWidgetCard(
    snapshot: MediaPlaybackSnapshot,
    config: MediaPlayerWidgetConfig = MediaPlayerWidgetConfig(),
    isMoveSource: Boolean,
    transparentBackground: Boolean,
    onRequestNotificationAccess: () -> Unit,
    onOpenSessionApp: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = rememberBoringHaptics()
    val preferredPkg = config.preferredPlayerPackage?.takeIf { it.isNotBlank() }
    val preferredAppLabel = remember(preferredPkg) {
        preferredPkg?.let { pkg ->
            runCatching {
                val info = context.packageManager.getApplicationInfo(pkg, 0)
                context.packageManager.getApplicationLabel(info).toString()
            }.getOrNull()
        }
    }
    val display = remember(snapshot, config, preferredAppLabel) {
        resolveDisplayedMediaState(snapshot, config, preferredAppLabel)
    }
    val targetPkgForIcon = display.targetPackage ?: preferredPkg
    val fallbackAppIcon = remember(targetPkgForIcon) {
        targetPkgForIcon?.let { pkg ->
            runCatching {
                context.packageManager.getApplicationIcon(pkg)
                    .toBitmap(width = 144, height = 144)
                    .asImageBitmap()
            }.getOrNull()
        }
    }
    val interactionSource = remember { MutableInteractionSource() }
    val shape = rememberExpressivePressShape(
        interactionSource = interactionSource,
        restingCorner = 24.dp,
        pressedCorner = 16.dp,
        flatCorner = 16.dp
    )

    ThemeWidgetSurface(
        transparentBackground = transparentBackground,
        isMoveSource = isMoveSource,
        shape = shape,
        modifier = modifier
            .tactilePressScale(interactionSource, pressedScale = 0.98f)
            .clickable(interactionSource = interactionSource, indication = null) {
                haptics.tap()
                if (!snapshot.hasAccess) onRequestNotificationAccess() else onOpenSessionApp()
            }
            .semantics {
                contentDescription = "${display.title}. ${display.subtitle}"
            }
    ) {
        val (ink, mutedInk) = resolveWidgetOverlayInk(BoringThemeTokens.surfaces, transparentBackground)
        val tokens = BoringThemeTokens.surfaces
        val fontScale = LocalDensity.current.fontScale * (MaterialTheme.typography.bodyMedium.fontSize.value / 14f).coerceAtLeast(0.8f)
        val playBg = if (transparentBackground) ink.copy(alpha = 0.16f) else tokens.badgeContainer
        val playInk = if (transparentBackground) ink else tokens.badgeContent

        @Composable
        fun ArtworkBox(
            artworkSize: Dp,
            cornerRadius: Dp,
            boxModifier: Modifier = Modifier
        ) {
            Box(
                modifier = boxModifier
                    .size(artworkSize)
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(ink.copy(alpha = 0.08f))
                    .border(0.75.dp, ink.copy(alpha = 0.14f), RoundedCornerShape(cornerRadius)),
                contentAlignment = Alignment.Center
            ) {
                when {
                    display.artwork != null -> Image(
                        bitmap = display.artwork,
                        contentDescription = display.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    fallbackAppIcon != null -> Image(
                        bitmap = fallbackAppIcon,
                        contentDescription = display.playerLabel ?: display.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize(0.68f)
                            .clip(RoundedCornerShape((cornerRadius * 0.65f).coerceAtLeast(6.dp)))
                    )
                    else -> Icon(
                        imageVector = Icons.Outlined.MusicNote,
                        contentDescription = null,
                        tint = ink.copy(alpha = 0.78f),
                        modifier = Modifier.size((artworkSize * 0.48f).coerceIn(18.dp, 46.dp))
                    )
                }
            }
        }

        @Composable
        fun TransportRow(
            compact: Boolean,
            showSkip: Boolean,
            playSize: Dp,
            skipButtonSize: Dp,
            spacing: Dp
        ) {
            val handlePlayTap: () -> Unit = {
                haptics.tap()
                if (!snapshot.hasAccess) {
                    onRequestNotificationAccess()
                } else if (display.hasControllableSession) {
                    onTogglePlayPause()
                } else {
                    onOpenSessionApp()
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing)
            ) {
                if (showSkip && display.hasControllableSession) {
                    IconButton(
                        onClick = { haptics.tap(); onSkipPrevious() },
                        modifier = Modifier.size(skipButtonSize)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SkipPrevious,
                            contentDescription = "Previous track",
                            tint = ink,
                            modifier = Modifier.size(if (compact) 18.dp else 24.dp)
                        )
                    }
                }
                FilledTonalIconButton(
                    onClick = handlePlayTap,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = playBg,
                        contentColor = playInk
                    ),
                    modifier = Modifier.size(playSize)
                ) {
                    Icon(
                        imageVector = if (display.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = if (display.isPlaying) "Pause" else "Play",
                        tint = playInk,
                        modifier = Modifier.size(if (compact) 20.dp else 26.dp)
                    )
                }
                if (showSkip && display.hasControllableSession) {
                    IconButton(
                        onClick = { haptics.tap(); onSkipNext() },
                        modifier = Modifier.size(skipButtonSize)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SkipNext,
                            contentDescription = "Next track",
                            tint = ink,
                            modifier = Modifier.size(if (compact) 18.dp else 24.dp)
                        )
                    }
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val availableWidth = maxWidth
            val availableHeight = maxHeight
            val isTiny = availableWidth / fontScale < 120.dp && availableHeight < 92.dp
            val isSingleRow = availableHeight < 94.dp
            val isLargeHero = availableHeight >= 180.dp && availableWidth >= 170.dp

            when {
                isTiny -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        TransportRow(
                            compact = true,
                            showSkip = false,
                            playSize = 40.dp,
                            skipButtonSize = 30.dp,
                            spacing = 0.dp
                        )
                    }
                }

                isSingleRow -> {
                    val vPad = if (availableHeight < 70.dp) 4.dp else 6.dp
                    val artSize = (availableHeight - vPad * 2 - 2.dp).coerceIn(34.dp, 50.dp)
                    val showSkipButtons = availableWidth >= 215.dp
                    val showSubtitle = availableHeight >= 46.dp
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = vPad),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        ArtworkBox(
                            artworkSize = artSize,
                            cornerRadius = if (artSize <= 40.dp) 10.dp else 12.dp
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = display.title,
                                style = MaterialTheme.typography.labelLarge.copy(lineHeight = 16.sp),
                                color = ink,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (showSubtitle) {
                                Text(
                                    text = display.subtitle,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                                    color = mutedInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        TransportRow(
                            compact = true,
                            showSkip = showSkipButtons,
                            playSize = if (availableHeight < 64.dp) 34.dp else 38.dp,
                            skipButtonSize = 30.dp,
                            spacing = 2.dp
                        )
                    }
                }

                isLargeHero -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!display.playerLabel.isNullOrBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MusicNote,
                                    contentDescription = null,
                                    tint = mutedInk,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = display.playerLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mutedInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            BoxWithConstraints(contentAlignment = Alignment.Center) {
                                val heroArtSize = minOf(maxWidth, maxHeight).coerceIn(56.dp, 180.dp)
                                ArtworkBox(
                                    artworkSize = heroArtSize,
                                    cornerRadius = (heroArtSize * 0.14f).coerceIn(14.dp, 24.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = display.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = ink,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = display.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = mutedInk,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TransportRow(
                            compact = false,
                            showSkip = availableWidth >= 168.dp,
                            playSize = 50.dp,
                            skipButtonSize = 42.dp,
                            spacing = 14.dp
                        )
                    }
                }

                else -> {
                    val artSize = (availableHeight * 0.44f).coerceIn(44.dp, 68.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ArtworkBox(
                                artworkSize = artSize,
                                cornerRadius = 14.dp
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = display.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ink,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = display.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = mutedInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        TransportRow(
                            compact = false,
                            showSkip = availableWidth >= 168.dp,
                            playSize = 44.dp,
                            skipButtonSize = 38.dp,
                            spacing = 10.dp
                        )
                    }
                }
            }
        }
    }
}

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
            val boxMaxHeight = maxHeight / (LocalDensity.current.fontScale * (MaterialTheme.typography.bodyMedium.fontSize.value / 14f).coerceAtLeast(0.8f))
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

                    if (boxMaxHeight < 70.dp) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(usedText, style = MaterialTheme.typography.titleMedium,
                            color = ink, fontWeight = FontWeight.Bold, maxLines = 1,
                            modifier = Modifier.weight(1f).semantics {
                                contentDescription = "$usedText used today, goal $goalText. Tap for app details"
                            })
                        IconButton(onClick = { haptics.tap(); onRefreshUsage() }) {
                            Icon(Icons.Outlined.Refresh, "Refresh usage", tint = mutedInk)
                        }
                    } else Column(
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
            val isNothingSearch = BoringThemeTokens.surfaces.style == SurfaceStyle.NOTHING
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = if (isNothingSearch) Color(0xFFD71921) else MaterialTheme.colorScheme.primary,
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
