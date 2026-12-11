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
    val lowerLuminance: Float,
    val darkVeilAlpha: Float? = null,
    val strongDarkVeilAlpha: Float? = null,
    val lightVeilAlpha: Float? = null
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
 * Pure-Kotlin luminance and stable-polarity Frosted contrast solver.
 * Sampled contrast protection is not a substitute for rendered/device acceptance.
 */
object FrostedContrastSolver {
    // Paired with light secondary ink #20252B (luminance ~.018). At this material floor,
    // normal secondary text has ~4.85:1 contrast before the small positive glass sheen.
    // Share the floor with preparation so the residual veil cannot undo translucency.
    const val LIGHT_MIN_LUMINANCE = 0.28f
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

    /** Solve against actual sampled RGB after compositing, not average wallpaper luminance.
     * Secondary ink is the limiting foreground: target <= .10 for dark glass; the lighter floor is paired with stronger dark ink.
     * Sheen is kept at <= .025 alpha on dark glass so it cannot undo the contrast protection.
     */
    fun computeMetricsFromArgb(samples: List<Int>): FrostedBackdropMetrics? {
        val metrics = computeMetricsFromLuminances(samples.map(::relativeLuminanceArgb)) ?: return null
        fun requiredVeil(dark: Boolean, target: Float): Float = samples.maxOf { pixel ->
            val r = ((pixel ushr 16) and 255) / 255f
            val g = ((pixel ushr 8) and 255) / 255f
            val b = (pixel and 255) / 255f
            solveVeil(r, g, b, dark, target)
        }
        return metrics.copy(
            darkVeilAlpha = requiredVeil(true, 0.10f),
            strongDarkVeilAlpha = requiredVeil(true, 0.075f),
            lightVeilAlpha = requiredVeil(false, LIGHT_MIN_LUMINANCE)
        )
    }

    private fun solveVeil(r: Float, g: Float, b: Float, dark: Boolean, target: Float): Float {
        val vr = if (dark) 12 / 255f else 244 / 255f
        val vg = if (dark) 17 / 255f else 247 / 255f
        val vb = if (dark) 25 / 255f else 254 / 255f
        fun enough(alpha: Float): Boolean {
            val luminance = relativeLuminance(
                r + (vr - r) * alpha, g + (vg - g) * alpha, b + (vb - b) * alpha
            )
            return if (dark) luminance <= target else luminance >= target
        }
        if (enough(0f)) return 0f
        var lo = 0f
        var hi = 1f
        repeat(16) {
            val mid = (lo + hi) * 0.5f
            if (enough(mid)) hi = mid else lo = mid
        }
        return hi
    }

    /** Wallpaper-wide choice; local crops must never choose their own foreground polarity. */
    fun resolveWallpaperPolarity(
        metrics: FrostedBackdropMetrics?,
        previous: FrostedGlassPolarity,
        wallpaperScrimAlpha: Float
    ): FrostedGlassPolarity {
        val effective = metrics?.let { effectivePostScrimMetrics(it, wallpaperScrimAlpha) } ?: return previous
        return when {
            effective.meanLuminance >= 0.18f -> FrostedGlassPolarity.LIGHT_GLASS
            effective.meanLuminance <= 0.10f -> FrostedGlassPolarity.DARK_GLASS
            else -> previous
        }
    }

    fun resolveSurfacePlan(
        darkTheme: Boolean,
        adaptiveSmokedFrost: Boolean,
        wallpaperScrimAlpha: Float,
        reducedEffects: Boolean,
        localMetrics: FrostedBackdropMetrics?,
        globalMetrics: FrostedBackdropMetrics?,
        wallpaperPolarity: FrostedGlassPolarity? = null
    ): FrostedSurfacePlan {
        val polarity = wallpaperPolarity ?: if (darkTheme) FrostedGlassPolarity.DARK_GLASS else FrostedGlassPolarity.LIGHT_GLASS
        val darkMaterial = polarity == FrostedGlassPolarity.DARK_GLASS
        if (reducedEffects) return FrostedSurfacePlan(polarity)
        // Actual crop samples take precedence. Mixing a bright patch with a global average hides it.
        // Without pixels, the conservative white/black fallback remains readable over unknown content.
        val metrics = localMetrics ?: globalMetrics
        val protection = if (darkMaterial) {
            (if (adaptiveSmokedFrost) metrics?.strongDarkVeilAlpha else metrics?.darkVeilAlpha)
                ?: solveVeil(1f, 1f, 1f, true, if (adaptiveSmokedFrost) 0.075f else 0.10f)
        } else {
            metrics?.lightVeilAlpha ?: solveVeil(0f, 0f, 0f, false, LIGHT_MIN_LUMINANCE)
        }
        // Do not subtract Home Readability Dim here: keeping an independently safe veil avoids
        // transient under-protection as dimming or wallpaper changes. The renderer still applies dim.
        return FrostedSurfacePlan(
            polarity = polarity,
            smokeOverlayAlpha = if (darkMaterial) protection else 0f,
            pearlOverlayAlpha = if (darkMaterial) 0f else protection
        )
    }

    private fun linearizeChannel(component: Float): Float {
        val c = component.coerceIn(0f, 1f)
        return if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)
    }
}
