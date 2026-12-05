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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.susobhandash.boringlauncher.core.model.SurfaceStyle
import kotlin.math.roundToInt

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
    if (BoringThemeTokens.reducedEffects) return BoringSurfaceBrushes(
        SolidColor(MaterialTheme.colorScheme.surfaceContainerHigh), SolidColor(tokens.dockBorder.copy(alpha = 0.20f)),
        SolidColor(MaterialTheme.colorScheme.surfaceContainerHigh), SolidColor(tokens.cardBorder.copy(alpha = 0.16f))
    )
    return when (tokens.style) {
        SurfaceStyle.FROSTED -> {
            // Clear pearl frost: transmit wallpaper colour under a light milky film.
            // No charcoal/slate fill; preserve the established dock treatment below.
            val topMist = Color(0x24FFFFFF)
            val midMist = Color(0x14EAF0FF)
            val bottomMist = Color(0x24EAF0FF)

            val dockTop = Color(0x30F0F5FD)
            val dockBottom = Color(0x4C2B3543)

            BoringSurfaceBrushes(
                dockFill = Brush.verticalGradient(
                    listOf(dockTop, dockBottom)
                ),
                dockBorder = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.56f),
                        Color.White.copy(alpha = 0.18f),
                        Color.White.copy(alpha = 0.34f)
                    )
                ),
                cardFill = Brush.verticalGradient(
                    listOf(topMist, midMist, bottomMist)
                ),
                cardBorder = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.38f),
                        Color.White.copy(alpha = 0.16f),
                        Color.White.copy(alpha = 0.18f)
                    )
                )
            )
        }

        SurfaceStyle.NEON -> {
            val phase = 0.18f
            val scheme = MaterialTheme.colorScheme
            val borderPrimary = lerp(scheme.primary, scheme.secondary, phase * 0.45f).copy(alpha = 0.90f)
            val borderSecondary = lerp(scheme.secondary, scheme.primary, 1f - phase * 0.45f).copy(alpha = 0.45f)
            val obsidianTop = lerp(tokens.cardContainer, scheme.primary, 0.08f)
            val obsidianBottom = tokens.cardContainer
            val dockTop = lerp(tokens.dockContainer, scheme.primary, 0.10f)

            BoringSurfaceBrushes(
                dockFill = Brush.verticalGradient(listOf(dockTop, tokens.dockContainer)),
                dockBorder = Brush.linearGradient(listOf(borderPrimary, borderSecondary)),
                cardFill = Brush.verticalGradient(listOf(obsidianTop, obsidianBottom)),
                cardBorder = Brush.linearGradient(listOf(borderPrimary, borderSecondary))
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
            val phase = 0.24f
            val scheme = MaterialTheme.colorScheme
            val borderStart = lerp(scheme.primary, scheme.tertiary, phase).copy(alpha = 0.82f)
            val borderEnd = lerp(scheme.secondary, scheme.primary, 1f - phase).copy(alpha = 0.48f)
            val tintedTop = lerp(tokens.cardContainer, scheme.secondaryContainer, 0.08f)
            val tintedBottom = lerp(tokens.cardContainer, scheme.tertiaryContainer, 0.06f)
            val dockTintedTop = lerp(tokens.dockContainer, scheme.primaryContainer, 0.48f)
            val dockTintedBottom = lerp(tokens.dockContainer, scheme.tertiaryContainer, 0.36f)

            BoringSurfaceBrushes(
                dockFill = Brush.linearGradient(
                    listOf(dockTintedTop, dockTintedBottom)
                ),
                dockBorder = Brush.linearGradient(
                    listOf(borderStart, borderEnd)
                ),
                cardFill = Brush.linearGradient(
                    listOf(tintedTop, tintedBottom)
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
 * - Material: crisp, restrained flat press with zero overshoot
 * - Fluid Expressive: playful M3 Expressive spring rebound
 * - Minimalist / Frosted / Neon: smooth 120Hz tactile compression
 */
@Composable
fun Modifier.tactilePressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.94f
): Modifier {
    if (BoringThemeTokens.reducedEffects) return this
    val style = BoringThemeTokens.surfaces.style
    val pressed by interactionSource.collectIsPressedAsState()

    val targetScale = when {
        !pressed -> 1f
        style == SurfaceStyle.MATERIAL -> 0.985f
        style == SurfaceStyle.FLUID_EXPRESSIVE -> (pressedScale - 0.05f).coerceAtLeast(0.86f)
        else -> pressedScale
    }

    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = when (style) {
            SurfaceStyle.MATERIAL -> tween(durationMillis = 70)
            SurfaceStyle.FLUID_EXPRESSIVE -> spring(
                dampingRatio = 0.46f,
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
 * Returns corner rounding tuned per active aesthetic:
 * Material stays classic rectangular (16dp), Fluid Expressive adopts rounder sculptural corners (28dp).
 */
@Composable
fun adaptiveCardCorner(restingCorner: Dp = 24.dp): Dp = when (BoringThemeTokens.surfaces.style) {
    SurfaceStyle.MATERIAL -> restingCorner.coerceAtMost(16.dp)
    SurfaceStyle.FLUID_EXPRESSIVE -> maxOf(restingCorner, 28.dp)
    else -> restingCorner
}

@Composable
fun rememberAdaptiveCardShape(restingCorner: Dp = 24.dp): Shape =
    RoundedCornerShape(adaptiveCardCorner(restingCorner))

/**
 * Animates rounded corners on press: bouncy morph in Fluid Expressive, subtle crisp morph in Frosted/Neon,
 * and completely static corners in flat Material.
 */
@Composable
fun rememberExpressivePressShape(
    interactionSource: MutableInteractionSource,
    restingCorner: Dp = 20.dp,
    pressedCorner: Dp = 11.dp,
    flatCorner: Dp = 14.dp
): Shape {
    val style = BoringThemeTokens.surfaces.style
    if (BoringThemeTokens.reducedEffects || style == SurfaceStyle.MATERIAL) {
        return RoundedCornerShape(if (style == SurfaceStyle.MATERIAL) flatCorner.coerceAtMost(restingCorner) else restingCorner)
    }
    val pressed by interactionSource.collectIsPressedAsState()
    val effectiveResting = if (style == SurfaceStyle.FLUID_EXPRESSIVE) maxOf(restingCorner, 22.dp) else restingCorner
    val corner by animateDpAsState(
        targetValue = if (pressed) pressedCorner else effectiveResting,
        animationSpec = if (style == SurfaceStyle.FLUID_EXPRESSIVE) {
            spring(
                dampingRatio = 0.52f,
                stiffness = Spring.StiffnessMediumLow
            )
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            )
        },
        label = "expressivePressCorner"
    )
    return RoundedCornerShape(corner)
}

/**
 * Morphs segment/pill corners dynamically on selection in Fluid Expressive (e.g., 12dp <-> full pill)
 * while staying flat and consistent in classic Material.
 */
@Composable
fun rememberExpressiveShapeMorph(
    selected: Boolean,
    unselectedCorner: Dp = 14.dp,
    selectedCorner: Dp = 28.dp,
    flatCorner: Dp = 12.dp
): Shape {
    val style = BoringThemeTokens.surfaces.style
    if (style == SurfaceStyle.MATERIAL) {
        return RoundedCornerShape(flatCorner)
    }
    val target = when {
        style == SurfaceStyle.FLUID_EXPRESSIVE && selected -> selectedCorner
        style == SurfaceStyle.FLUID_EXPRESSIVE -> unselectedCorner
        selected -> (selectedCorner * 0.85f).coerceAtLeast(unselectedCorner)
        else -> unselectedCorner
    }
    if (BoringThemeTokens.reducedEffects) return RoundedCornerShape(target)
    val corner by animateDpAsState(
        targetValue = target,
        animationSpec = spring(
            dampingRatio = if (style == SurfaceStyle.FLUID_EXPRESSIVE) 0.55f else 0.78f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "expressiveShapeMorph"
    )
    return RoundedCornerShape(corner)
}

/**
 * Renders the window-aligned pre-blurred wallpaper crop inside Frosted widgets, Dock, and Shelf cards
 * so the wallpaper directly behind each glass capsule blurs softly without needing full-screen blur.
 */
@Composable
fun FrostedGlassBackdropLayer(
    modifier: Modifier = Modifier,
    alpha: Float = 0.88f,
    hasLiveWindowBlur: Boolean = false,
    panel: Boolean = false
) {
    if (BoringThemeTokens.reducedEffects || BoringThemeTokens.surfaces.style != SurfaceStyle.FROSTED) return
    val backdrop = BoringThemeTokens.frostedBackdrop
    val ambientColors = BoringThemeTokens.wallpaperAmbientColors
    val rootView = LocalView.current.rootView
    val inkIsLight = BoringThemeTokens.surfaces.contentOnOverlay.luminance() > 0.5f
    fun diffuseTone(color: Color): Color {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(color.toArgb(), hsv)
        hsv[1] = hsv[1].coerceIn(0.18f, 0.42f)
        hsv[2] = if (inkIsLight) 0.40f else 0.94f
        if (!inkIsLight) hsv[1] *= 0.28f
        return Color(android.graphics.Color.HSVToColor(hsv))
    }
    var bounds by remember { mutableStateOf<Rect?>(null) }

    Canvas(
        modifier = modifier.onGloballyPositioned { coords ->
            bounds = coords.boundsInWindow()
        }
    ) {
        if (backdrop != null) {
            val rect = bounds
            if (rect != null) {
                val screenW = rootView.width.toFloat().coerceAtLeast(1f)
                val screenH = rootView.height.toFloat().coerceAtLeast(1f)
                val imgW = backdrop.width.toFloat()
                val imgH = backdrop.height.toFloat()

                // Map screen viewport into center-cropped backdrop coordinates
                val screenAspect = screenW / screenH
                val imgAspect = imgW / imgH
                val cropLeft: Float
                val cropTop: Float
                val cropW: Float
                val cropH: Float
                if (imgAspect > screenAspect) {
                    cropH = imgH
                    cropW = imgH * screenAspect
                    cropLeft = (imgW - cropW) * 0.5f
                    cropTop = 0f
                } else {
                    cropW = imgW
                    cropH = imgW / screenAspect
                    cropLeft = 0f
                    cropTop = (imgH - cropH) * 0.5f
                }

                val srcX = (cropLeft + (rect.left / screenW).coerceIn(0f, 1f) * cropW).roundToInt()
                    .coerceIn(0, (backdrop.width - 1).coerceAtLeast(0))
                val srcY = (cropTop + (rect.top / screenH).coerceIn(0f, 1f) * cropH).roundToInt()
                    .coerceIn(0, (backdrop.height - 1).coerceAtLeast(0))
                val srcW = ((rect.width / screenW).coerceIn(0.01f, 1f) * cropW).roundToInt()
                    .coerceIn(1, (backdrop.width - srcX).coerceAtLeast(1))
                val srcH = ((rect.height / screenH).coerceIn(0.01f, 1f) * cropH).roundToInt()
                    .coerceIn(1, (backdrop.height - srcY).coerceAtLeast(1))

                drawImage(
                    image = backdrop,
                    srcOffset = IntOffset(srcX, srcY),
                    srcSize = IntSize(srcW, srcH),
                    dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1)),
                    alpha = if (panel && !hasLiveWindowBlur) 0.98f else alpha.coerceIn(0f, 1f)
                )
            }
        } else if (!hasLiveWindowBlur) {
            // Subtle ambient tint on Home cards when external wallpaper blocks pixel read
            val primaryTone = ambientColors.getOrElse(0) { Color(0xFF4C5E73) }
            val secondaryTone = ambientColors.getOrElse(1) { Color(0xFF66788D) }
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        if (panel) diffuseTone(primaryTone).copy(alpha = 0.94f) else primaryTone.copy(alpha = 0.14f),
                        if (panel) diffuseTone(secondaryTone).copy(alpha = 0.94f) else secondaryTone.copy(alpha = 0.10f),
                        if (panel) diffuseTone(primaryTone).copy(alpha = 0.94f) else primaryTone.copy(alpha = 0.14f)
                    )
                )
            )
        }
        // Delicate diagonal crystal sheen (kept light so white typography always reads cleanly)
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.11f),
                    Color.White.copy(alpha = 0.02f),
                    Color.White.copy(alpha = 0.05f)
                )
            )
        )
    }
}

/**
 * Renders an authentic luminous neon bloom along [shape] edges when [SurfaceStyle.NEON] is active,
 * matching the glowing cyberpunk rim aesthetic.
 */
@Composable
fun Modifier.neonGlowBorder(
    shape: Shape,
    glowRadius: Dp = 12.dp,
    strokeWidth: Dp = 1.4.dp,
    enabled: Boolean = true
): Modifier {
    if (!enabled || BoringThemeTokens.reducedEffects || BoringThemeTokens.surfaces.style != SurfaceStyle.NEON) return this
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val glowColor = lerp(primary, secondary, 0.22f)
    val hotCore = lerp(primary, Color.White, 0.36f)
    return drawBehind {
        val outline = shape.createOutline(size, layoutDirection, this)
        val path = Path().apply { addOutline(outline) }
        drawIntoCanvas { canvas ->
            val outerPaint = Paint().apply {
                isAntiAlias = true
                style = PaintingStyle.Stroke
                this.strokeWidth = (strokeWidth.toPx() * 2.6f)
                color = glowColor.copy(alpha = 0.28f)
                asFrameworkPaint().maskFilter = android.graphics.BlurMaskFilter(
                    glowRadius.toPx().coerceAtLeast(1f),
                    android.graphics.BlurMaskFilter.Blur.NORMAL
                )
            }
            val innerBloomPaint = Paint().apply {
                isAntiAlias = true
                style = PaintingStyle.Stroke
                this.strokeWidth = (strokeWidth.toPx() * 1.4f)
                color = primary.copy(alpha = 0.40f)
                asFrameworkPaint().maskFilter = android.graphics.BlurMaskFilter(
                    (glowRadius.toPx() * 0.35f).coerceAtLeast(1f),
                    android.graphics.BlurMaskFilter.Blur.NORMAL
                )
            }
            val corePaint = Paint().apply {
                isAntiAlias = true
                style = PaintingStyle.Stroke
                this.strokeWidth = strokeWidth.toPx()
                color = hotCore.copy(alpha = 0.66f)
            }
            canvas.drawPath(path, outerPaint)
            canvas.drawPath(path, innerBloomPaint)
            canvas.drawPath(path, corePaint)
        }
    }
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
