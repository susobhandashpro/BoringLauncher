package com.susobhandash.boringlauncher.core.model

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Polarity resolved for a Frosted surface based on dark mode, Adaptive Smoked Frost,
 * wallpaper dim scrim, and underlying wallpaper brightness.
 */
enum class FrostedGlassPolarity {
    /** Bright pearlescent frosted glass paired with dark slate ink (#141822 / #3E4759). */
    LIGHT_GLASS,

    /** Smoked dark translucent glass paired with light ink (#FDFEFF / #D5DFEE). */
    DARK_GLASS
}

/**
 * Luminance percentiles sampled from a wallpaper bitmap crop or wallpaper ambient palette.
 */
data class FrostedBackdropMetrics(
    val meanLuminance: Float,
    val upperLuminance: Float,
    val lowerLuminance: Float
)

/**
 * Fully resolved Frosted surface treatment pairing background veil strength with ink polarity.
 */
data class FrostedSurfacePlan(
    val polarity: FrostedGlassPolarity,
    val smokeOverlayAlpha: Float = 0f,
    val pearlOverlayAlpha: Float = 0f
)

/**
 * Pure-Kotlin WCAG luminance and Option-B Frosted glass contrast solver.
 * Guarantees crisp typography and icons across bright cream, busy patterned, dimmed, and dark wallpapers.
 */
object FrostedContrastSolver {
    const val BRIGHT_GLASS_THRESHOLD = 0.22f
    const val DARK_TARGET_LUMINANCE = 0.15f

    fun relativeLuminance(red: Float, green: Float, blue: Float): Float {
        return 0.2126f * linearizeChannel(red) +
            0.7152f * linearizeChannel(green) +
            0.0722f * linearizeChannel(blue)
    }

    fun relativeLuminanceArgb(argb: Int): Float {
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        return relativeLuminance(r, g, b)
    }

    fun contrastRatio(lumaA: Float, lumaB: Float): Float {
        val hi = max(lumaA, lumaB).coerceIn(0f, 1f)
        val lo = min(lumaA, lumaB).coerceIn(0f, 1f)
        return (hi + 0.05f) / (lo + 0.05f)
    }

    fun computeMetricsFromLuminances(samples: List<Float>): FrostedBackdropMetrics? {
        if (samples.isEmpty()) return null
        val sorted = samples.map { it.coerceIn(0f, 1f) }.sorted()
        val mean = sorted.average().toFloat()
        val upperIdx = ((sorted.size * 0.80f).toInt()).coerceIn(0, sorted.lastIndex)
        val lowerIdx = ((sorted.size * 0.20f).toInt()).coerceIn(0, sorted.lastIndex)
        return FrostedBackdropMetrics(
            meanLuminance = mean,
            upperLuminance = sorted[upperIdx],
            lowerLuminance = sorted[lowerIdx]
        )
    }

    fun blendMetrics(
        local: FrostedBackdropMetrics?,
        global: FrostedBackdropMetrics?,
        localWeight: Float = 0.70f
    ): FrostedBackdropMetrics? = when {
        local != null && global != null -> {
            val lw = localWeight.coerceIn(0f, 1f)
            val gw = 1f - lw
            FrostedBackdropMetrics(
                meanLuminance = (local.meanLuminance * lw + global.meanLuminance * gw).coerceIn(0f, 1f),
                upperLuminance = (local.upperLuminance * lw + global.upperLuminance * gw).coerceIn(0f, 1f),
                lowerLuminance = (local.lowerLuminance * lw + global.lowerLuminance * gw).coerceIn(0f, 1f)
            )
        }
        local != null -> local
        else -> global
    }

    /**
     * Approximates sRGB alpha compositing of [scrimAlpha] black over linear relative luminance metrics.
     */
    fun effectivePostScrimMetrics(
        metrics: FrostedBackdropMetrics,
        scrimAlpha: Float
    ): FrostedBackdropMetrics {
        val s = scrimAlpha.coerceIn(0f, 1f)
        if (s <= 0.001f) return metrics
        val scale = (1f - s).pow(2.2f)
        return FrostedBackdropMetrics(
            meanLuminance = (metrics.meanLuminance * scale).coerceIn(0f, 1f),
            upperLuminance = (metrics.upperLuminance * scale).coerceIn(0f, 1f),
            lowerLuminance = (metrics.lowerLuminance * scale).coerceIn(0f, 1f)
        )
    }

    fun resolveSurfacePlan(
        darkTheme: Boolean,
        adaptiveSmokedFrost: Boolean,
        wallpaperScrimAlpha: Float,
        reducedEffects: Boolean,
        localMetrics: FrostedBackdropMetrics?,
        globalMetrics: FrostedBackdropMetrics?
    ): FrostedSurfacePlan {
        if (reducedEffects) {
            return FrostedSurfacePlan(
                polarity = if (darkTheme) FrostedGlassPolarity.DARK_GLASS else FrostedGlassPolarity.LIGHT_GLASS
            )
        }

        val combined = blendMetrics(localMetrics, globalMetrics)
            ?: return if (!darkTheme) {
                FrostedSurfacePlan(
                    polarity = FrostedGlassPolarity.LIGHT_GLASS,
                    pearlOverlayAlpha = 0.24f
                )
            } else {
                FrostedSurfacePlan(
                    polarity = FrostedGlassPolarity.DARK_GLASS,
                    smokeOverlayAlpha = if (adaptiveSmokedFrost) 0.28f else 0f
                )
            }

        val postScrim = effectivePostScrimMetrics(combined, wallpaperScrimAlpha)

        if (!darkTheme) {
            val lift = ((0.40f - postScrim.lowerLuminance) / 0.56f).coerceIn(0.10f, 0.54f)
            return FrostedSurfacePlan(
                polarity = FrostedGlassPolarity.LIGHT_GLASS,
                pearlOverlayAlpha = lift
            )
        }

        if (adaptiveSmokedFrost) {
            val effectiveBright = max(postScrim.meanLuminance, postScrim.upperLuminance * 0.90f)
            val smoke = if (effectiveBright <= DARK_TARGET_LUMINANCE) {
                0f
            } else {
                val neededFactor = (DARK_TARGET_LUMINANCE / effectiveBright).coerceIn(0.06f, 1f)
                (1f - neededFactor.pow(1f / 2.2f)).coerceIn(0.24f, 0.78f)
            }
            return FrostedSurfacePlan(
                polarity = FrostedGlassPolarity.DARK_GLASS,
                smokeOverlayAlpha = smoke
            )
        }

        // Option B (Adaptive Light/Dark Glass): preserve luminous pearlescent glass over medium/bright
        // wallpapers with crisp dark ink (#141822), and use dark glass over genuinely dark or dimmed areas.
        val effectiveBright = max(postScrim.meanLuminance, postScrim.upperLuminance * 0.88f)
        return if (effectiveBright >= BRIGHT_GLASS_THRESHOLD) {
            val pearlLift = ((0.38f - postScrim.lowerLuminance) / 0.56f).coerceIn(0.14f, 0.52f)
            FrostedSurfacePlan(
                polarity = FrostedGlassPolarity.LIGHT_GLASS,
                pearlOverlayAlpha = pearlLift
            )
        } else {
            val guardSmoke = if (effectiveBright > DARK_TARGET_LUMINANCE) {
                (((effectiveBright - DARK_TARGET_LUMINANCE) / (BRIGHT_GLASS_THRESHOLD - DARK_TARGET_LUMINANCE)) * 0.22f)
                    .coerceIn(0f, 0.22f)
            } else {
                0f
            }
            FrostedSurfacePlan(
                polarity = FrostedGlassPolarity.DARK_GLASS,
                smokeOverlayAlpha = guardSmoke
            )
        }
    }

    private fun linearizeChannel(component: Float): Float {
        val c = component.coerceIn(0f, 1f)
        return if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)
    }
}
