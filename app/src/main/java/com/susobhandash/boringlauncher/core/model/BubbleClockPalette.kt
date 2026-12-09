package com.susobhandash.boringlauncher.core.model

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Contrast-safe color palette for the 4 puffy digits and date pill of BubbleTimeClockFace.
 */
data class BubbleClockPalette(
    val bubbleFillsArgb: List<Int>,
    val bubbleInksArgb: List<Int>,
    val outlineInkArgb: Int,
    val badgeFillArgb: Int,
    val badgeInkArgb: Int
)

/**
 * Pure-Kotlin resolver deriving 4 lively, distinct, wallpaper-inspired colors from
 * [ambientColorsArgb] and Material You dynamic wallpaper containers while guaranteeing
 * legible contrast inside Frosted Light-Glass and Minimalist themes.
 */
object BubbleClockPaletteResolver {

    private const val DARK_INK = 0xFF141822.toInt()
    private const val LIGHT_INK = 0xFFFDFEFF.toInt()
    private val DEFAULT_DYNAMIC_FALLBACK = listOf(
        0xFFE6D4FF.toInt(),
        0xFFFFD8C4.toInt(),
        0xFFCBEEDE.toInt(),
        0xFFD2E4FF.toInt()
    )

    fun resolve(
        ambientColorsArgb: List<Int>,
        dynamicContainersArgb: List<Int>,
        isDarkSurface: Boolean,
        preferExplicitScheme: Boolean = false
    ): BubbleClockPalette {
        if (preferExplicitScheme && dynamicContainersArgb.size >= 4) {
            val fills = dynamicContainersArgb.take(4)
            val inks = fills.map { pickContrastInk(it) }
            val badgeFill = fills[2]
            val badgeInk = pickContrastInk(badgeFill)
            return BubbleClockPalette(
                bubbleFillsArgb = fills,
                bubbleInksArgb = inks,
                outlineInkArgb = DARK_INK,
                badgeFillArgb = badgeFill,
                badgeInkArgb = badgeInk
            )
        }

        val combined = buildList {
            ambientColorsArgb.forEach { if (it != 0) add(it) }
            dynamicContainersArgb.forEach { if (it != 0) add(it) }
            if (isEmpty()) addAll(DEFAULT_DYNAMIC_FALLBACK)
        }

        val chromatic = combined.filter { rgbToHsl(it)[1] >= 0.10f }
        val baseSeeds = (chromatic + combined).distinct()

        val resolvedFills = ArrayList<Int>(4)
        val hueShiftOffsets = floatArrayOf(0f, 34f, -38f, 128f)

        for (slot in 0 until 4) {
            val rawSeed = baseSeeds.getOrElse(slot) {
                val anchor = baseSeeds.first()
                shiftHue(anchor, hueShiftOffsets[slot])
            }
            var candidate = normalizeBubbleFill(rawSeed, slot = slot, isDarkSurface = isDarkSurface)
            // Keep adjacent/all bubbles visually distinct even on two-tone wallpapers.
            var attempts = 0
            while (attempts < 4 && resolvedFills.any { colorDistance(it, candidate) < 0.14f }) {
                attempts++
                candidate = normalizeBubbleFill(
                    shiftHue(candidate, 36f * attempts + slot * 15f),
                    slot = slot,
                    isDarkSurface = isDarkSurface
                )
            }
            resolvedFills += candidate
        }

        val bubbleInks = resolvedFills.map { pickContrastInk(it) }
        val badgeSource = resolvedFills[2]
        val badgeHsl = rgbToHsl(badgeSource)
        val badgeFill = if (isDarkSurface) {
            hslToRgb(
                badgeHsl[0],
                badgeHsl[1].coerceIn(0.18f, 0.56f),
                0.28f
            )
        } else {
            hslToRgb(
                badgeHsl[0],
                badgeHsl[1].coerceIn(0.22f, 0.65f),
                0.88f
            )
        }
        val badgeInk = pickContrastInk(badgeFill)

        return BubbleClockPalette(
            bubbleFillsArgb = resolvedFills,
            bubbleInksArgb = bubbleInks,
            outlineInkArgb = DARK_INK,
            badgeFillArgb = badgeFill,
            badgeInkArgb = badgeInk
        )
    }

    private fun normalizeBubbleFill(argb: Int, slot: Int, isDarkSurface: Boolean): Int {
        val hsl = rgbToHsl(argb)
        val hue = hsl[0]
        val sat = hsl[1]
        val targetSat = if (sat < 0.08f) {
            0.08f + slot * 0.02f
        } else {
            sat.coerceIn(0.44f, 0.80f)
        }
        val slotLightnessSteps = if (isDarkSurface) {
            floatArrayOf(0.76f, 0.70f, 0.80f, 0.66f)
        } else {
            floatArrayOf(0.80f, 0.74f, 0.84f, 0.70f)
        }
        return hslToRgb(hue, targetSat, slotLightnessSteps[slot % slotLightnessSteps.size])
    }

    private fun pickContrastInk(bgArgb: Int): Int {
        val bgLuma = FrostedContrastSolver.relativeLuminanceArgb(bgArgb)
        val darkRatio = FrostedContrastSolver.contrastRatio(
            FrostedContrastSolver.relativeLuminanceArgb(DARK_INK),
            bgLuma
        )
        val lightRatio = FrostedContrastSolver.contrastRatio(
            FrostedContrastSolver.relativeLuminanceArgb(LIGHT_INK),
            bgLuma
        )
        return if (darkRatio >= lightRatio) DARK_INK else LIGHT_INK
    }

    private fun shiftHue(argb: Int, deltaDeg: Float): Int {
        val hsl = rgbToHsl(argb)
        val shifted = ((hsl[0] + deltaDeg) % 360f + 360f) % 360f
        return hslToRgb(shifted, max(hsl[1], 0.45f), hsl[2].coerceIn(0.45f, 0.82f))
    }

    private fun colorDistance(a: Int, b: Int): Float {
        val ha = rgbToHsl(a)
        val hb = rgbToHsl(b)
        val rawHueDiff = abs(ha[0] - hb[0])
        val hueDiff = min(rawHueDiff, 360f - rawHueDiff) / 180f
        val lightDiff = abs(ha[2] - hb[2])
        val satDiff = abs(ha[1] - hb[1])
        return hueDiff * 0.65f + lightDiff * 0.25f + satDiff * 0.10f
    }

    internal fun rgbToHsl(argb: Int): FloatArray {
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        val cMax = max(r, max(g, b))
        val cMin = min(r, min(g, b))
        val delta = cMax - cMin
        val l = (cMax + cMin) * 0.5f

        val h: Float
        val s: Float
        if (delta <= 0.0001f) {
            h = 0f
            s = 0f
        } else {
            s = delta / (1f - abs(2f * l - 1f)).coerceAtLeast(0.0001f)
            h = when (cMax) {
                r -> 60f * (((g - b) / delta) % 6f)
                g -> 60f * (((b - r) / delta) + 2f)
                else -> 60f * (((r - g) / delta) + 4f)
            }.let { if (it < 0f) it + 360f else it }
        }
        return floatArrayOf(h, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))
    }

    internal fun hslToRgb(hueDeg: Float, sat: Float, light: Float): Int {
        val h = ((hueDeg % 360f) + 360f) % 360f
        val s = sat.coerceIn(0f, 1f)
        val l = light.coerceIn(0f, 1f)
        val c = (1f - abs(2f * l - 1f)) * s
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = l - c * 0.5f
        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val r = ((r1 + m) * 255f).toInt().coerceIn(0, 255)
        val g = ((g1 + m) * 255f).toInt().coerceIn(0, 255)
        val b = ((b1 + m) * 255f).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}
