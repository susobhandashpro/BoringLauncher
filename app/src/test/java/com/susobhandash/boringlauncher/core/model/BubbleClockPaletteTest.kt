package com.susobhandash.boringlauncher.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BubbleClockPaletteTest {

    @Test
    fun resolve_derivesFourDistinctRichColorsFromWallpaperSeeds() {
        val ambient = listOf(0xFF2874A6.toInt(), 0xFFE67E22.toInt())
        val dynamic = listOf(
            0xFFD6E4FF.toInt(),
            0xFFFFDFC8.toInt(),
            0xFFCDE9DA.toInt(),
            0xFF3E6A96.toInt()
        )
        val palette = BubbleClockPaletteResolver.resolve(
            ambientColorsArgb = ambient,
            dynamicContainersArgb = dynamic,
            isDarkSurface = false
        )

        assertEquals(4, palette.bubbleFillsArgb.size)
        assertEquals(4, palette.bubbleInksArgb.size)
        assertEquals(4, palette.bubbleFillsArgb.distinct().size)

        palette.bubbleFillsArgb.forEach { fill ->
            val hsl = BubbleClockPaletteResolver.rgbToHsl(fill)
            assertTrue("Expected rich saturation for bubble color, got ${hsl[1]}", hsl[1] >= 0.40f)
        }
    }

    @Test
    fun resolve_handlesSingleAmbientSeedAndMaintainsWcagContrast() {
        val palette = BubbleClockPaletteResolver.resolve(
            ambientColorsArgb = listOf(0xFF7B4FE2.toInt()),
            dynamicContainersArgb = emptyList(),
            isDarkSurface = true
        )

        assertEquals(4, palette.bubbleFillsArgb.distinct().size)
        palette.bubbleFillsArgb.zip(palette.bubbleInksArgb).forEach { (fill, ink) ->
            val ratio = FrostedContrastSolver.contrastRatio(
                FrostedContrastSolver.relativeLuminanceArgb(fill),
                FrostedContrastSolver.relativeLuminanceArgb(ink)
            )
            assertTrue("Expected contrast >= 4.5 for bubble digit, got $ratio", ratio >= 4.5f)
        }
        val badgeRatio = FrostedContrastSolver.contrastRatio(
            FrostedContrastSolver.relativeLuminanceArgb(palette.badgeFillArgb),
            FrostedContrastSolver.relativeLuminanceArgb(palette.badgeInkArgb)
        )
        assertTrue("Expected contrast >= 4.5 for date badge, got $badgeRatio", badgeRatio >= 4.5f)
    }

    @Test
    fun resolve_respectsExplicitNeonSchemeWhenRequested() {
        val neon = listOf(
            0xFF0B1826.toInt(),
            0xFF1A2B3C.toInt(),
            0xFF0E1A28.toInt(),
            0xFF00E5FF.toInt()
        )
        val palette = BubbleClockPaletteResolver.resolve(
            ambientColorsArgb = listOf(0xFFFF9800.toInt()),
            dynamicContainersArgb = neon,
            isDarkSurface = true,
            preferExplicitScheme = true
        )
        assertEquals(neon, palette.bubbleFillsArgb)
    }
}
