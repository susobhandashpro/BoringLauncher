package com.susobhandash.boringlauncher.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.susobhandash.boringlauncher.core.model.SurfaceStyle

/**
 * Shared visual polish helpers for theme-aware motion, flat Material vs. Fluid Expressive morphing,
 * true milky Frosted glass refraction, and readable text over wallpapers.
 */
@Immutable
data class BoringSurfaceBrushes(
    val dockFill: Brush,
    val dockBorder: Brush,
    val cardFill: Brush,
    val cardBorder: Brush
)

@Composable
fun rememberSurfaceBrushes(tokens: BoringSurfaceTokens): BoringSurfaceBrushes {
    return when (tokens.style) {
        SurfaceStyle.FROSTED -> {
            // Layer luminous icy frost sheen over cool translucent mist so Frosted never looks muddy black
            val topFrost = Color.White.copy(alpha = 0.24f)
            val midFrost = tokens.cardContainer
            val bottomFrost = lerp(tokens.cardContainer, Color.White, 0.08f)

            val dockTop = lerp(tokens.dockContainer, Color.White, 0.18f)
            val dockBottom = tokens.dockContainer

            BoringSurfaceBrushes(
                dockFill = Brush.verticalGradient(
                    listOf(
                        dockTop,
                        tokens.dockContainer,
                        dockBottom.copy(alpha = (dockBottom.alpha * 0.94f).coerceIn(0f, 1f))
                    )
                ),
                dockBorder = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.76f),
                        tokens.dockBorder.copy(alpha = 0.28f)
                    )
                ),
                cardFill = Brush.verticalGradient(
                    listOf(
                        lerp(midFrost, topFrost, 0.42f),
                        midFrost,
                        bottomFrost
                    )
                ),
                cardBorder = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.68f),
                        tokens.cardBorder.copy(alpha = 0.22f)
                    )
                )
            )
        }

        // Material stays strictly flat and tonal with hairline outline
        SurfaceStyle.MATERIAL -> BoringSurfaceBrushes(
            dockFill = SolidColor(tokens.dockContainer),
            dockBorder = SolidColor(tokens.dockBorder),
            cardFill = SolidColor(tokens.cardContainer),
            cardBorder = SolidColor(tokens.cardBorder)
        )

        SurfaceStyle.FLUID_EXPRESSIVE -> {
            val shimmerTransition = rememberInfiniteTransition(label = "expressiveBorderWave")
            val phase by shimmerTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 7000, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "expressiveWavePhase"
            )
            val scheme = MaterialTheme.colorScheme
            val borderStart = lerp(scheme.primary, scheme.tertiary, phase).copy(alpha = 0.58f)
            val borderEnd = lerp(scheme.secondary, scheme.primary, 1f - phase).copy(alpha = 0.28f)
            val tintedTop = lerp(tokens.cardContainer, scheme.primaryContainer, 0.18f)
            val dockTintedTop = lerp(tokens.dockContainer, scheme.primaryContainer, 0.22f)

            BoringSurfaceBrushes(
                dockFill = Brush.verticalGradient(
                    listOf(dockTintedTop, tokens.dockContainer)
                ),
                dockBorder = Brush.linearGradient(
                    listOf(borderStart, borderEnd)
                ),
                cardFill = Brush.verticalGradient(
                    listOf(tintedTop, tokens.cardContainer)
                ),
                cardBorder = Brush.linearGradient(
                    listOf(borderStart, borderEnd)
                )
            )
        }

        SurfaceStyle.MINIMALIST -> BoringSurfaceBrushes(
            dockFill = Brush.verticalGradient(
                listOf(
                    tokens.dockContainer.copy(alpha = (tokens.dockContainer.alpha + 0.05f).coerceAtMost(0.96f)),
                    tokens.dockContainer
                )
            ),
            dockBorder = Brush.verticalGradient(
                listOf(tokens.dockBorder, tokens.dockBorder.copy(alpha = 0.28f))
            ),
            cardFill = Brush.verticalGradient(
                listOf(tokens.cardContainer, tokens.cardContainer.copy(alpha = 0.95f))
            ),
            cardBorder = Brush.verticalGradient(
                listOf(tokens.cardBorder, tokens.cardBorder.copy(alpha = 0.24f))
            )
        )
    }
}

/**
 * Theme-aware press motion:
 * - Material: crisp, restrained flat press
 * - Fluid Expressive: lively M3 Expressive spring rebound
 * - Minimalist / Frosted: smooth 120Hz tactile compression
 */
@Composable
fun Modifier.tactilePressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.94f
): Modifier {
    val style = BoringThemeTokens.surfaces.style
    val pressed by interactionSource.collectIsPressedAsState()

    val targetScale = when {
        !pressed -> 1f
        style == SurfaceStyle.MATERIAL -> 0.985f
        style == SurfaceStyle.FLUID_EXPRESSIVE -> (pressedScale - 0.04f).coerceAtLeast(0.88f)
        else -> pressedScale
    }

    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = when (style) {
            SurfaceStyle.MATERIAL -> tween(durationMillis = 75)
            SurfaceStyle.FLUID_EXPRESSIVE -> spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
            else -> spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        },
        label = "tactilePressScale"
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Animates rounded corners on press when Fluid Expressive is active; stays static for flat Material.
 */
@Composable
fun rememberExpressivePressShape(
    interactionSource: MutableInteractionSource,
    restingCorner: Dp = 20.dp,
    pressedCorner: Dp = 11.dp
): Shape {
    val style = BoringThemeTokens.surfaces.style
    if (style != SurfaceStyle.FLUID_EXPRESSIVE) {
        return RoundedCornerShape(restingCorner)
    }
    val pressed by interactionSource.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (pressed) pressedCorner else restingCorner,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "expressivePressCorner"
    )
    return RoundedCornerShape(corner)
}

/**
 * Subtle text drop-shadow for crisp legibility over bright or high-contrast wallpapers.
 */
fun TextStyle.withWallpaperShadow(): TextStyle = copy(
    shadow = Shadow(
        color = Color.Black.copy(alpha = 0.55f),
        offset = Offset(0f, 1.5f),
        blurRadius = 4f
    )
)
