package com.susobhandash.boringlauncher.ui.minimal

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.susobhandash.boringlauncher.R
import com.susobhandash.boringlauncher.core.model.FontFamilyPreset
import com.susobhandash.boringlauncher.core.model.MinimalAppearance
import com.susobhandash.boringlauncher.ui.theme.presetFontFamily
import com.susobhandash.boringlauncher.ui.theme.rememberSystemReducedMotion

@Immutable
data class MinimalPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceSelected: Color,
    val onSurfaceSelected: Color,
    val ink: Color,
    val inkMuted: Color,
    val border: Color,
    val accent: Color,
    val onAccent: Color,
    val danger: Color,
    val onDanger: Color
)

val MinimalLightPalette = MinimalPalette(
    isDark = false,
    background = Color(0xFFF5F2EA),
    surface = Color(0xFFFCFBF7),
    surfaceElevated = Color(0xFFEAE5DC),
    surfaceSelected = Color(0xFF1C1C1E),
    onSurfaceSelected = Color(0xFFFCFBF7),
    ink = Color(0xFF1A1918),
    inkMuted = Color(0xFF6B6760),
    border = Color(0xFFE0DAD0),
    accent = Color(0xFFDC4A1C),
    onAccent = Color(0xFFFFFFFF),
    danger = Color(0xFFB3261E),
    onDanger = Color(0xFFFFFFFF)
)

val MinimalDarkPalette = MinimalPalette(
    isDark = true,
    background = Color(0xFF000000),
    surface = Color(0xFF0E0E10),
    surfaceElevated = Color(0xFF18181B),
    surfaceSelected = Color(0xFFF6F3EC),
    onSurfaceSelected = Color(0xFF0D0E10),
    ink = Color(0xFFF7F5F0),
    inkMuted = Color(0xFF96948F),
    border = Color(0xFF242428),
    accent = Color(0xFFFF6B35),
    onAccent = Color(0xFF000000),
    danger = Color(0xFFFFB4AB),
    onDanger = Color(0xFF690005)
)

private val LocalMinimalPalette = staticCompositionLocalOf { MinimalDarkPalette }
private val LocalMinimalReducedMotion = staticCompositionLocalOf { false }

object MinimalTokens {
    val palette: MinimalPalette
        @Composable get() = LocalMinimalPalette.current
    val reducedMotion: Boolean
        @Composable get() = LocalMinimalReducedMotion.current
    val instrumentFont: FontFamily = FontFamily(
        Font(R.font.poppins_medium, FontWeight.Medium),
        Font(R.font.poppins_semibold, FontWeight.SemiBold),
        Font(R.font.poppins_bold, FontWeight.Bold)
    )
}

private fun MinimalPalette.toMaterialColorScheme(): ColorScheme = if (isDark) {
    darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = surfaceElevated,
        onPrimaryContainer = ink,
        secondary = surfaceSelected,
        onSecondary = onSurfaceSelected,
        background = background,
        onBackground = ink,
        surface = surface,
        onSurface = ink,
        surfaceVariant = surfaceElevated,
        onSurfaceVariant = inkMuted,
        surfaceContainerLowest = background,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surfaceElevated,
        surfaceContainerHighest = surfaceElevated,
        outline = border,
        outlineVariant = border,
        error = danger,
        onError = onDanger
    )
} else {
    lightColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = surfaceElevated,
        onPrimaryContainer = ink,
        secondary = surfaceSelected,
        onSecondary = onSurfaceSelected,
        background = background,
        onBackground = ink,
        surface = surface,
        onSurface = ink,
        surfaceVariant = surfaceElevated,
        onSurfaceVariant = inkMuted,
        surfaceContainerLowest = background,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surfaceElevated,
        surfaceContainerHighest = surfaceElevated,
        outline = border,
        outlineVariant = border,
        error = danger,
        onError = onDanger
    )
}

@Composable
fun MinimalTheme(
    appearance: MinimalAppearance,
    reducedEffects: Boolean,
    fontPreset: FontFamilyPreset,
    customFontFamily: FontFamily?,
    fontScale: Float,
    content: @Composable () -> Unit
) {
    val palette = if (appearance == MinimalAppearance.LIGHT) MinimalLightPalette else MinimalDarkPalette
    val systemReduced = rememberSystemReducedMotion()
    val quiet = reducedEffects || systemReduced
    val baseFont = remember(fontPreset, customFontFamily) {
        if (fontPreset == FontFamilyPreset.SYSTEM) {
            MinimalTokens.instrumentFont
        } else {
            presetFontFamily(fontPreset, customFontFamily)
        }
    }
    val typography = remember(baseFont, fontScale) {
        val base = Typography()
        fun TextStyle.scale(): TextStyle = copy(
            fontFamily = baseFont,
            fontSize = fontSize * fontScale,
            lineHeight = lineHeight * fontScale,
            shadow = null
        )
        Typography(
            displayLarge = base.displayLarge.scale(),
            displayMedium = base.displayMedium.scale(),
            displaySmall = base.displaySmall.scale(),
            headlineLarge = base.headlineLarge.scale(),
            headlineMedium = base.headlineMedium.scale(),
            headlineSmall = base.headlineSmall.scale(),
            titleLarge = base.titleLarge.scale(),
            titleMedium = base.titleMedium.scale(),
            titleSmall = base.titleSmall.scale(),
            bodyLarge = base.bodyLarge.scale(),
            bodyMedium = base.bodyMedium.scale(),
            bodySmall = base.bodySmall.scale(),
            labelLarge = base.labelLarge.scale(),
            labelMedium = base.labelMedium.scale(),
            labelSmall = base.labelSmall.scale()
        )
    }

    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevStatus = controller?.isAppearanceLightStatusBars
        val prevNav = controller?.isAppearanceLightNavigationBars
        onDispose {
            if (controller != null && prevStatus != null && prevNav != null) {
                controller.isAppearanceLightStatusBars = prevStatus
                controller.isAppearanceLightNavigationBars = prevNav
            }
        }
    }
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !palette.isDark
        controller.isAppearanceLightNavigationBars = !palette.isDark
    }

    CompositionLocalProvider(
        LocalMinimalPalette provides palette,
        LocalMinimalReducedMotion provides quiet
    ) {
        MaterialTheme(
            colorScheme = palette.toMaterialColorScheme(),
            typography = typography,
            content = content
        )
    }
}

@Composable
fun Modifier.minimalPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f
): Modifier {
    if (MinimalTokens.reducedMotion) return this
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 500f),
        label = "minimalPressScale"
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun MinimalPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    elevated: Boolean = false,
    contentPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = MinimalTokens.palette
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        shape = shape,
        color = if (elevated) p.surfaceElevated else p.surface,
        border = BorderStroke(1.dp, p.border),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
fun <T> MinimalSegmentedToggle(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    useAccentSelection: Boolean = false
) {
    val p = MinimalTokens.palette
    val quiet = MinimalTokens.reducedMotion
    val outerCorner = 20.dp
    val inset = 4.dp
    val innerCorner = outerCorner - inset
    val slotGap = 4.dp
    val count = options.size.coerceAtLeast(1)
    val selectedIndex = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)

    Surface(
        shape = RoundedCornerShape(outerCorner),
        color = p.surfaceElevated,
        border = BorderStroke(1.dp, p.border),
        modifier = modifier
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(inset)
        ) {
            val itemWidth = ((maxWidth - slotGap * (count - 1)) / count).coerceAtLeast(1.dp)
            val thumbOffsetX by animateDpAsState(
                targetValue = (itemWidth + slotGap) * selectedIndex,
                animationSpec = if (quiet) {
                    tween(0)
                } else {
                    spring(dampingRatio = 0.82f, stiffness = 420f)
                },
                label = "minSegSlideX"
            )
            val activeFill = if (useAccentSelection) p.accent else p.surfaceSelected

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                Surface(
                    shape = RoundedCornerShape(innerCorner),
                    color = activeFill,
                    modifier = Modifier
                        .offset { IntOffset(thumbOffsetX.roundToPx(), 0) }
                        .width(itemWidth)
                        .fillMaxHeight()
                ) {}

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(slotGap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    options.forEach { (value, label) ->
                        val isSelected = value == selected
                        val interaction = remember { MutableInteractionSource() }
                        val fg by animateColorAsState(
                            targetValue = when {
                                isSelected && useAccentSelection -> p.onAccent
                                isSelected -> p.onSurfaceSelected
                                else -> p.ink
                            },
                            animationSpec = tween(if (quiet) 0 else 140),
                            label = "minSegFg"
                        )
                        val itemShape: Shape = RoundedCornerShape(innerCorner)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .minimalPressScale(interaction)
                                .clip(itemShape)
                                .semantics {
                                    role = Role.RadioButton
                                    this.selected = isSelected
                                }
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    onClick = { onSelect(value) }
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = fg,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

data class MinimalSegmentOption<T>(
    val value: T,
    val label: String,
    val subLabel: String? = null
)

@Composable
fun <T> MinimalVerticalSegmentedToggle(
    options: List<MinimalSegmentOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = MinimalTokens.palette
    val quiet = MinimalTokens.reducedMotion
    val outerCorner = 20.dp
    val inset = 4.dp
    val innerCorner = outerCorner - inset
    val slotGap = 4.dp
    val count = options.size.coerceAtLeast(1)
    val selectedIndex = options.indexOfFirst { it.value == selected }.coerceAtLeast(0)

    Surface(
        shape = RoundedCornerShape(outerCorner),
        color = p.surfaceElevated,
        border = BorderStroke(1.dp, p.border),
        modifier = modifier
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(inset)
        ) {
            val itemHeight = ((maxHeight - slotGap * (count - 1)) / count).coerceAtLeast(1.dp)
            val thumbOffsetY by animateDpAsState(
                targetValue = (itemHeight + slotGap) * selectedIndex,
                animationSpec = if (quiet) {
                    tween(0)
                } else {
                    spring(dampingRatio = 0.82f, stiffness = 420f)
                },
                label = "minSegSlideY"
            )

            Box(modifier = Modifier.fillMaxSize()) {
                Surface(
                    shape = RoundedCornerShape(innerCorner),
                    color = p.surfaceSelected,
                    modifier = Modifier
                        .offset { IntOffset(0, thumbOffsetY.roundToPx()) }
                        .fillMaxWidth()
                        .height(itemHeight)
                ) {}

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(slotGap)
                ) {
                    options.forEach { opt ->
                        val isSelected = opt.value == selected
                        val mutedDisabled = opt.subLabel != null
                        val interaction = remember { MutableInteractionSource() }
                        val fg by animateColorAsState(
                            targetValue = when {
                                mutedDisabled && !isSelected -> p.inkMuted.copy(alpha = 0.48f)
                                isSelected -> p.onSurfaceSelected
                                else -> p.ink
                            },
                            animationSpec = tween(if (quiet) 0 else 140),
                            label = "minVSegFg"
                        )
                        val itemShape: Shape = RoundedCornerShape(innerCorner)

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .minimalPressScale(interaction, pressedScale = 0.95f)
                                .clip(itemShape)
                                .semantics {
                                    role = Role.RadioButton
                                    this.selected = isSelected
                                }
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    onClick = { onSelect(opt.value) }
                                )
                                .padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = opt.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = fg,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                            if (opt.subLabel != null) {
                                Text(
                                    text = opt.subLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = fg,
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

@Composable
fun MinimalPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: Boolean = false,
    strong: Boolean = false,
    destructive: Boolean = false
) {
    val p = MinimalTokens.palette
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(16.dp)
    val bg = when {
        !enabled -> p.surfaceElevated.copy(alpha = 0.6f)
        destructive -> p.danger
        accent -> p.accent
        strong -> p.surfaceSelected
        else -> p.surfaceElevated
    }
    val fg = when {
        !enabled -> p.inkMuted.copy(alpha = 0.5f)
        destructive -> p.onDanger
        accent -> p.onAccent
        strong -> p.onSurfaceSelected
        else -> p.ink
    }
    val border = if (!accent && !strong && !destructive) {
        BorderStroke(1.dp, p.border)
    } else null

    Surface(
        shape = shape,
        color = bg,
        border = border,
        modifier = modifier
            .heightIn(min = 48.dp)
            .minimalPressScale(interaction)
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

/**
 * Crisp 7-segment instrument readout inspired by reference image 04 for Stopwatch time.
 * Supports digits 0-9, ':', and '.' cleanly at arbitrary canvas sizes.
 */
@Composable
fun MinimalSegmentedReadout(
    text: String,
    color: Color,
    ghostColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (text.isEmpty() || size.width <= 0f || size.height <= 0f) return@Canvas
        val charWeights = text.map { ch ->
            when (ch) {
                ':', '.' -> 0.34f
                else -> 1.0f
            }
        }
        val gapWeight = 0.24f
        val totalWeight = charWeights.sum() + (text.length - 1).coerceAtLeast(0) * gapWeight
        val unitW = (size.width / totalWeight).coerceAtMost(size.height * 0.58f)
        val unitH = (unitW / 0.56f).coerceAtMost(size.height)
        val stroke = (unitW * 0.17f).coerceIn(2.5f, 14f)
        val contentW = totalWeight * unitW
        var cursorX = ((size.width - contentW) * 0.5f).coerceAtLeast(0f)
        val topY = (size.height - unitH) * 0.5f

        text.forEachIndexed { idx, ch ->
            val w = unitW * charWeights[idx]
            when (ch) {
                ':' -> {
                    val dotR = stroke * 0.6f
                    val cx = cursorX + w * 0.5f - dotR
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(cx, topY + unitH * 0.30f),
                        size = Size(dotR * 2f, dotR * 2f),
                        cornerRadius = CornerRadius(dotR, dotR)
                    )
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(cx, topY + unitH * 0.64f),
                        size = Size(dotR * 2f, dotR * 2f),
                        cornerRadius = CornerRadius(dotR, dotR)
                    )
                }
                '.' -> {
                    val dotR = stroke * 0.62f
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(cursorX + w * 0.5f - dotR, topY + unitH - dotR * 2.2f),
                        size = Size(dotR * 2f, dotR * 2f),
                        cornerRadius = CornerRadius(dotR, dotR)
                    )
                }
                in '0'..'9' -> {
                    val mask = SEVEN_SEG_MASKS[ch - '0']
                    val halfH = unitH * 0.5f
                    val pad = stroke * 0.55f
                    val segLenH = (w - pad * 2f).coerceAtLeast(2f)
                    val segLenV = (halfH - pad * 1.6f).coerceAtLeast(2f)
                    val segR = CornerRadius(stroke * 0.35f, stroke * 0.35f)

                    fun segColor(bit: Int) = if ((mask and (1 shl bit)) != 0) color else ghostColor

                    // A (top), G (middle), D (bottom)
                    drawRoundRect(segColor(0), Offset(cursorX + pad, topY), Size(segLenH, stroke), segR)
                    drawRoundRect(segColor(6), Offset(cursorX + pad, topY + halfH - stroke * 0.5f), Size(segLenH, stroke), segR)
                    drawRoundRect(segColor(3), Offset(cursorX + pad, topY + unitH - stroke), Size(segLenH, stroke), segR)

                    // F (top-left), B (top-right), E (bot-left), C (bot-right)
                    drawRoundRect(segColor(5), Offset(cursorX, topY + pad * 0.8f), Size(stroke, segLenV), segR)
                    drawRoundRect(segColor(1), Offset(cursorX + w - stroke, topY + pad * 0.8f), Size(stroke, segLenV), segR)
                    drawRoundRect(segColor(4), Offset(cursorX, topY + halfH + pad * 0.5f), Size(stroke, segLenV), segR)
                    drawRoundRect(segColor(2), Offset(cursorX + w - stroke, topY + halfH + pad * 0.5f), Size(stroke, segLenV), segR)
                }
            }
            cursorX += w + unitW * gapWeight
        }
    }
}

// Bits: 0=A, 1=B, 2=C, 3=D, 4=E, 5=F, 6=G
private val SEVEN_SEG_MASKS = intArrayOf(
    0b0111111, // 0
    0b0000110, // 1
    0b1011011, // 2
    0b1001111, // 3
    0b1100110, // 4
    0b1101101, // 5
    0b1111101, // 6
    0b0000111, // 7
    0b1111111, // 8
    0b1101111  // 9
)
