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
import com.susobhandash.boringlauncher.core.model.FrostedContrastSolver
import com.susobhandash.boringlauncher.core.model.FrostedGlassPolarity
import com.susobhandash.boringlauncher.core.model.FrostedSurfacePlan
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
fun rememberResolvedSurfaceTokensAndBrushes(
    frostedState: FrostedLayerState?
): Pair<BoringSurfaceTokens, BoringSurfaceBrushes> {
    val baseTokens = BoringThemeTokens.surfaces
    val effectiveTokens = if (baseTokens.style == SurfaceStyle.FROSTED && frostedState != null) {
        frostedState.tokens
    } else {
        baseTokens
    }
    return effectiveTokens to rememberSurfaceBrushes(effectiveTokens)
}

@Composable
fun rememberSurfaceBrushes(tokens: BoringSurfaceTokens): BoringSurfaceBrushes {
    if (BoringThemeTokens.reducedEffects) return BoringSurfaceBrushes(
        SolidColor(MaterialTheme.colorScheme.surfaceContainerHigh), SolidColor(tokens.dockBorder.copy(alpha = 0.20f)),
        SolidColor(MaterialTheme.colorScheme.surfaceContainerHigh), SolidColor(tokens.cardBorder.copy(alpha = 0.16f))
    )
    return when (tokens.style) {
        SurfaceStyle.NOTHING -> BoringSurfaceBrushes(
            dockFill = SolidColor(tokens.dockContainer),
            dockBorder = SolidColor(tokens.dockBorder),
            cardFill = SolidColor(tokens.cardContainer),
            cardBorder = SolidColor(tokens.cardBorder)
        )

        SurfaceStyle.FROSTED -> {
            // Glass identity follows appearance. The backdrop owns contrast protection;
            // the decorative film must not add a second heavy smoke layer.
            val isLightGlass = tokens.contentOnOverlay.luminance() < 0.5f
            if (isLightGlass) {
                BoringSurfaceBrushes(
                    dockFill = Brush.verticalGradient(
                        listOf(Color(0x0CFAFCFF), Color(0x04E6EDF8))
                    ),
                    dockBorder = Brush.linearGradient(
                        listOf(
                            Color(0x80FFFFFF),
                            Color(0x36141822),
                            Color(0x90FFFFFF)
                        )
                    ),
                    cardFill = Brush.verticalGradient(
                        listOf(Color(0x0CFAFCFF), Color(0x04F2F6FE), Color(0x08E8EFFA))
                    ),
                    cardBorder = Brush.linearGradient(
                        listOf(
                            Color(0x70FFFFFF),
                            Color(0x33141822),
                            Color(0x6EFFFFFF)
                        )
                    )
                )
            } else {
                BoringSurfaceBrushes(
                    dockFill = Brush.verticalGradient(
                        listOf(Color(0x08FFFFFF), Color(0x030C1119))
                    ),
                    dockBorder = Brush.linearGradient(
                        listOf(
                            Color(0x5CEFFFFF),
                            Color(0x1EFFFFFF),
                            Color(0x38FFFFFF)
                        )
                    ),
                    cardFill = Brush.verticalGradient(
                        listOf(Color(0x08FFFFFF), Color(0x03FFFFFF), Color(0x050C1119))
                    ),
                    cardBorder = Brush.linearGradient(
                        listOf(
                            Color(0x52FFFFFF),
                            Color(0x1EFFFFFF),
                            Color(0x2EFFFFFF)
                        )
                    )
                )
            }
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
        style == SurfaceStyle.FLUID_EXPRESSIVE -> (pressedScale - 0.015f).coerceAtLeast(0.94f)
        else -> pressedScale
    }

    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = when (style) {
            SurfaceStyle.MATERIAL -> tween(durationMillis = 70)
            SurfaceStyle.FLUID_EXPRESSIVE -> spring(
                dampingRatio = 0.78f,
                stiffness = Spring.StiffnessMedium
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
 * Holds resolved crop geometry and contrast plan for a Frosted glass container so the rendered
 * glass backdrop and overlaid text/icon ink always stay locked to the exact same polarity.
 */
@Immutable
data class FrostedLayerState(
    val plan: FrostedSurfacePlan,
    val tokens: BoringSurfaceTokens,
    val cropMetrics: IntArray?,
    val onBoundsChanged: (Rect) -> Unit
)

@Composable
fun rememberFrostedLayerState(
    hasLiveWindowBlur: Boolean = false
): FrostedLayerState {
    val currentTokens = BoringThemeTokens.surfaces
    val backdrop = BoringThemeTokens.frostedBackdrop
    val ambientColors = BoringThemeTokens.wallpaperAmbientColors
    val adaptiveSmoked = BoringThemeTokens.adaptiveSmokedFrost
    val scrimAlpha = BoringThemeTokens.wallpaperScrimAlpha
    val darkTheme = BoringThemeTokens.isDarkTheme
    val reducedEffects = BoringThemeTokens.reducedEffects
    val globalMetrics = BoringThemeTokens.globalBackdropMetrics
    val globalPlan = BoringThemeTokens.frostedGlobalPlan

    if (reducedEffects || currentTokens.style != SurfaceStyle.FROSTED) {
        return remember(currentTokens, globalPlan) {
            FrostedLayerState(
                plan = globalPlan,
                tokens = currentTokens,
                cropMetrics = null,
                onBoundsChanged = {}
            )
        }
    }

    val rootView = LocalView.current.rootView
    val screenW = rootView.width.toFloat().coerceAtLeast(1f)
    val screenH = rootView.height.toFloat().coerceAtLeast(1f)
    var bounds by remember { mutableStateOf<Rect?>(null) }

    val cropMetrics = remember(backdrop, bounds, screenW, screenH) {
        val rect = bounds
        if (backdrop == null || rect == null || rect.width <= 1f || rect.height <= 1f) {
            null
        } else {
            val imgW = backdrop.width.toFloat()
            val imgH = backdrop.height.toFloat()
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
            intArrayOf(srcX, srcY, srcW, srcH)
        }
    }

    val localMetrics = remember(backdrop, cropMetrics, ambientColors) {
        if (backdrop != null && cropMetrics != null) {
            sampleFrostedBackdropMetrics(
                backdrop = backdrop,
                ambientColors = ambientColors,
                cropMetrics = cropMetrics,
                gridSteps = 12
            )
        } else {
            null
        }
    }

    val plan = remember(
        darkTheme,
        adaptiveSmoked,
        scrimAlpha,
        reducedEffects,
        localMetrics,
        globalMetrics,
        globalPlan.polarity
    ) {
        FrostedContrastSolver.resolveSurfacePlan(
            darkTheme = darkTheme,
            adaptiveSmokedFrost = adaptiveSmoked,
            wallpaperScrimAlpha = scrimAlpha,
            reducedEffects = reducedEffects,
            localMetrics = localMetrics,
            globalMetrics = globalMetrics,
            wallpaperPolarity = globalPlan.polarity
        )
    }
    val animatedSmoke by animateFloatAsState(
        targetValue = plan.smokeOverlayAlpha,
        animationSpec = tween(if (reducedEffects) 0 else 280), label = "frostSmoke"
    )
    val animatedPearl by animateFloatAsState(
        targetValue = plan.pearlOverlayAlpha,
        animationSpec = tween(if (reducedEffects) 0 else 280), label = "frostPearl"
    )
    val safePlan = plan.copy(
        smokeOverlayAlpha = if (plan.polarity == FrostedGlassPolarity.DARK_GLASS) maxOf(plan.smokeOverlayAlpha, animatedSmoke) else 0f,
        pearlOverlayAlpha = if (plan.polarity == FrostedGlassPolarity.LIGHT_GLASS) maxOf(plan.pearlOverlayAlpha, animatedPearl) else 0f
    )
    val resolvedTokens = remember(plan.polarity) { frostedSurfaceTokens(plan.polarity) }

    return FrostedLayerState(
        plan = safePlan,
        tokens = resolvedTokens,
        cropMetrics = cropMetrics,
        onBoundsChanged = { newBounds ->
            val old = bounds
            if (old == null ||
                kotlin.math.abs(old.left - newBounds.left) > 2f ||
                kotlin.math.abs(old.top - newBounds.top) > 2f ||
                kotlin.math.abs(old.width - newBounds.width) > 2f ||
                kotlin.math.abs(old.height - newBounds.height) > 2f
            ) {
                bounds = newBounds
            }
        }
    )
}

/**
 * Renders the window-aligned pre-blurred wallpaper crop inside Frosted widgets, Dock, and Shelf cards
 * while respecting Home Readability Dim and Option-B adaptive light/dark pearl vs. smoke veils.
 */
@Composable
fun FrostedGlassBackdropLayer(
    modifier: Modifier = Modifier,
    alpha: Float = 0.88f,
    hasLiveWindowBlur: Boolean = false,
    panel: Boolean = false,
    state: FrostedLayerState? = null
) {
    if (BoringThemeTokens.reducedEffects || BoringThemeTokens.surfaces.style != SurfaceStyle.FROSTED) return
    val resolvedState = state ?: rememberFrostedLayerState(hasLiveWindowBlur = hasLiveWindowBlur)
    val backdrop = BoringThemeTokens.frostedBackdrop
    val ambientColors = BoringThemeTokens.wallpaperAmbientColors
    val scrimAlpha = BoringThemeTokens.wallpaperScrimAlpha
    val plan = resolvedState.plan
    val cropMetrics = resolvedState.cropMetrics
    val isDarkGlass = plan.polarity == FrostedGlassPolarity.DARK_GLASS

    fun diffuseTone(color: Color): Color {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(color.toArgb(), hsv)
        hsv[1] = (hsv[1] * 0.70f).coerceIn(0f, 0.65f)
        // Keep wallpaper value and hue in light glass too; do not force pastel-white fallback.
        return Color(android.graphics.Color.HSVToColor(hsv))
    }

    Canvas(
        modifier = modifier.onGloballyPositioned { coords ->
            resolvedState.onBoundsChanged(coords.boundsInWindow())
        }
    ) {
        if (backdrop != null && cropMetrics != null) {
            drawImage(
                image = backdrop,
                srcOffset = IntOffset(cropMetrics[0], cropMetrics[1]),
                srcSize = IntSize(cropMetrics[2], cropMetrics[3]),
                dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1)),
                alpha = if (panel && !hasLiveWindowBlur) 0.98f else alpha.coerceIn(0f, 1f)
            )
            if (scrimAlpha > 0.005f) {
                drawRect(color = Color.Black.copy(alpha = scrimAlpha))
            }
        } else if (!hasLiveWindowBlur) {
            // Translucent ambient glass fallback when external/live wallpaper blocks pixel read:
            // avoid opaque 0.94f blocks so cards & folders stay genuinely frosted over the live wallpaper.
            val primaryTone = ambientColors.getOrElse(0) { Color(0xFF4C5E73) }
            val secondaryTone = ambientColors.getOrElse(1) { Color(0xFF66788D) }
            val panelAlpha = 0.12f
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        if (panel) diffuseTone(primaryTone).copy(alpha = panelAlpha) else primaryTone.copy(alpha = 0.08f),
                        if (panel) diffuseTone(secondaryTone).copy(alpha = panelAlpha * 0.78f) else secondaryTone.copy(alpha = 0.06f),
                        if (panel) diffuseTone(primaryTone).copy(alpha = panelAlpha) else primaryTone.copy(alpha = 0.08f)
                    )
                )
            )
            // Live wallpaper is already dimmed by Home Readability Dim. Applying it
            // again to a translucent fallback double-darkens the same underlying wallpaper.
        }

        if (plan.smokeOverlayAlpha > 0.005f) {
            drawRect(color = Color(0xFF0C1119).copy(alpha = plan.smokeOverlayAlpha))
        }
        if (plan.pearlOverlayAlpha > 0.005f) {
            drawRect(color = Color(0xFFF4F7FE).copy(alpha = plan.pearlOverlayAlpha))
        }

        // Delicate diagonal crystal sheen tuned per polarity
        val topSheen = if (isDarkGlass) {
            0.025f
        } else {
            0.025f
        }
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = topSheen),
                    Color.White.copy(alpha = 0.02f),
                    Color.White.copy(alpha = if (isDarkGlass) 0.02f else 0.025f)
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
 * Renders a crisp monochrome dot-matrix texture on cards when [SurfaceStyle.NOTHING] is active.
 */
@Composable
fun Modifier.nothingDotMatrix(
    enabled: Boolean = true,
    dotSpacing: Dp = 10.5.dp,
    dotRadius: Dp = 1.0.dp
): Modifier {
    val tokens = BoringThemeTokens.surfaces
    if (!enabled || tokens.style != SurfaceStyle.NOTHING) return this
    val isDark = tokens.contentOnOverlay.luminance() > 0.5f
    val dotColor = tokens.contentOnOverlay.copy(alpha = if (isDark) 0.145f else 0.115f)
    return drawBehind {
        val step = dotSpacing.toPx().coerceAtLeast(6f)
        val radius = dotRadius.toPx().coerceAtLeast(1f)
        var y = step / 2f
        while (y < size.height) {
            var x = step / 2f
            while (x < size.width) {
                drawCircle(color = dotColor, radius = radius, center = Offset(x, y))
                x += step
            }
            y += step
        }
    }
}

/** Text always stays crisp; readability is supplied by the surface material. */
fun TextStyle.withWallpaperShadow(): TextStyle = copy(shadow = null)

@Suppress("UNUSED_PARAMETER")
fun TextStyle.withContrastWallpaperShadow(ink: Color): TextStyle = copy(shadow = null)
