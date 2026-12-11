package com.susobhandash.boringlauncher.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FrostedContrastTest {

    @Test
    fun resolveWallpaperPolarity_switchesAtThresholdsWithHysteresis() {
        val creamLuma = FrostedContrastSolver.relativeLuminanceArgb(0xFFAFA896.toInt())
        val brightMetrics = FrostedBackdropMetrics(
            meanLuminance = creamLuma,
            upperLuminance = creamLuma + 0.04f,
            lowerLuminance = creamLuma - 0.03f
        )
        assertEquals(
            FrostedGlassPolarity.LIGHT_GLASS,
            FrostedContrastSolver.resolveWallpaperPolarity(
                metrics = brightMetrics,
                previous = FrostedGlassPolarity.DARK_GLASS,
                wallpaperScrimAlpha = 0f
            )
        )

        // Dead band (0.10..0.18) preserves previous polarity
        val midMetrics = FrostedBackdropMetrics(0.14f, 0.18f, 0.10f)
        assertEquals(
            FrostedGlassPolarity.DARK_GLASS,
            FrostedContrastSolver.resolveWallpaperPolarity(midMetrics, FrostedGlassPolarity.DARK_GLASS, 0f)
        )
        assertEquals(
            FrostedGlassPolarity.LIGHT_GLASS,
            FrostedContrastSolver.resolveWallpaperPolarity(midMetrics, FrostedGlassPolarity.LIGHT_GLASS, 0f)
        )

        // Heavy dimming pushes effective luminance <= 0.10 -> DARK_GLASS
        assertEquals(
            FrostedGlassPolarity.DARK_GLASS,
            FrostedContrastSolver.resolveWallpaperPolarity(
                metrics = brightMetrics,
                previous = FrostedGlassPolarity.LIGHT_GLASS,
                wallpaperScrimAlpha = 0.50f
            )
        )
    }

    @Test
    fun patternedBrightWallpaper_lightGlass_raisesPearlVeilFromPixelMetrics() {
        val darkSpot = 0xFF141822.toInt()
        val creamPatch = 0xFFEAE2D6.toInt()
        val cardMetrics = FrostedContrastSolver.computeMetricsFromArgb(
            listOf(creamPatch, creamPatch, darkSpot, creamPatch)
        )!!

        val plan = FrostedContrastSolver.resolveSurfacePlan(
            darkTheme = true,
            adaptiveSmokedFrost = false,
            wallpaperScrimAlpha = 0f,
            reducedEffects = false,
            localMetrics = cardMetrics,
            globalMetrics = cardMetrics,
            wallpaperPolarity = FrostedGlassPolarity.LIGHT_GLASS
        )

        assertEquals(FrostedGlassPolarity.LIGHT_GLASS, plan.polarity)
        assertEquals(0f, plan.smokeOverlayAlpha, 0.0001f)
        assertTrue(
            "Busy dark-spotted patch under light glass must raise pearl veil to protect dark ink",
            plan.pearlOverlayAlpha >= 0.45f
        )
    }

    @Test
    fun darkWallpaper_darkGlass_keepsMinimalVeilWhenAlreadyDark() {
        val deepNight = 0xFF0E121A.toInt()
        val nightMetrics = FrostedContrastSolver.computeMetricsFromArgb(listOf(deepNight, deepNight))!!

        val plan = FrostedContrastSolver.resolveSurfacePlan(
            darkTheme = true,
            adaptiveSmokedFrost = false,
            wallpaperScrimAlpha = 0f,
            reducedEffects = false,
            localMetrics = nightMetrics,
            globalMetrics = nightMetrics,
            wallpaperPolarity = FrostedGlassPolarity.DARK_GLASS
        )

        assertEquals(FrostedGlassPolarity.DARK_GLASS, plan.polarity)
        assertEquals(0f, plan.smokeOverlayAlpha, 0.0001f)
        assertEquals(0f, plan.pearlOverlayAlpha, 0.0001f)
    }

    @Test
    fun adaptiveSmokedFrost_onBrightCream_enforcesStrongDarkSmoke() {
        val creamPatch = 0xFFEAE2D6.toInt()
        val creamMetrics = FrostedContrastSolver.computeMetricsFromArgb(listOf(creamPatch, creamPatch))!!

        val plan = FrostedContrastSolver.resolveSurfacePlan(
            darkTheme = true,
            adaptiveSmokedFrost = true,
            wallpaperScrimAlpha = 0f,
            reducedEffects = false,
            localMetrics = creamMetrics,
            globalMetrics = creamMetrics,
            wallpaperPolarity = FrostedGlassPolarity.DARK_GLASS
        )

        assertEquals(FrostedGlassPolarity.DARK_GLASS, plan.polarity)
        assertEquals(0f, plan.pearlOverlayAlpha, 0.0001f)
        assertTrue("Smoke must meaningfully darken bright cream", plan.smokeOverlayAlpha >= 0.70f)
    }

    @Test
    fun appearanceFixedFallback_withoutWallpaperPolarity_followsTheme() {
        val creamMetrics = FrostedBackdropMetrics(0.40f, 0.44f, 0.36f)
        val darkPlan = FrostedContrastSolver.resolveSurfacePlan(
            darkTheme = true,
            adaptiveSmokedFrost = false,
            wallpaperScrimAlpha = 0f,
            reducedEffects = false,
            localMetrics = creamMetrics,
            globalMetrics = creamMetrics
        )
        assertEquals(FrostedGlassPolarity.DARK_GLASS, darkPlan.polarity)

        val lightPlan = FrostedContrastSolver.resolveSurfacePlan(
            darkTheme = false,
            adaptiveSmokedFrost = false,
            wallpaperScrimAlpha = 0f,
            reducedEffects = false,
            localMetrics = creamMetrics,
            globalMetrics = creamMetrics
        )
        assertEquals(FrostedGlassPolarity.LIGHT_GLASS, lightPlan.polarity)
    }

    @Test
    fun lightMode_withDarkPixels_raisesPearlToProtectDarkInk() {
        val darkMetrics = FrostedBackdropMetrics(0.05f, 0.08f, 0.02f)

        val plan = FrostedContrastSolver.resolveSurfacePlan(
            darkTheme = false,
            adaptiveSmokedFrost = false,
            wallpaperScrimAlpha = 0f,
            reducedEffects = false,
            localMetrics = darkMetrics,
            globalMetrics = darkMetrics,
            wallpaperPolarity = FrostedGlassPolarity.LIGHT_GLASS
        )

        assertEquals(FrostedGlassPolarity.LIGHT_GLASS, plan.polarity)
        assertTrue(plan.pearlOverlayAlpha >= 0.50f)
    }

    @Test
    fun reducedEffects_matchesStaticContainerThemePolarity() {
        val brightMetrics = FrostedBackdropMetrics(0.85f, 0.90f, 0.80f)

        val darkReduced = FrostedContrastSolver.resolveSurfacePlan(
            darkTheme = true,
            adaptiveSmokedFrost = false,
            wallpaperScrimAlpha = 0f,
            reducedEffects = true,
            localMetrics = brightMetrics,
            globalMetrics = brightMetrics
        )
        val lightReduced = FrostedContrastSolver.resolveSurfacePlan(
            darkTheme = false,
            adaptiveSmokedFrost = false,
            wallpaperScrimAlpha = 0f,
            reducedEffects = true,
            localMetrics = brightMetrics,
            globalMetrics = brightMetrics
        )

        assertEquals(FrostedGlassPolarity.DARK_GLASS, darkReduced.polarity)
        assertEquals(FrostedGlassPolarity.LIGHT_GLASS, lightReduced.polarity)
    }

    @Test
    fun computeMetricsFromLuminances_andContrastMath_areBounded() {
        assertNull(FrostedContrastSolver.computeMetricsFromLuminances(emptyList()))

        val computed = FrostedContrastSolver.computeMetricsFromLuminances(
            listOf(0.0f, 0.2f, 0.4f, 0.6f, 0.8f, 1.0f)
        )
        assertNotNull(computed)
        assertEquals(0.5f, computed!!.meanLuminance, 0.01f)
        assertTrue(computed.upperLuminance >= computed.meanLuminance)
        assertTrue(computed.lowerLuminance <= computed.meanLuminance)

        val darkInk = FrostedContrastSolver.relativeLuminanceArgb(0xFF141822.toInt())
        val lightInk = FrostedContrastSolver.relativeLuminanceArgb(0xFFFDFEFF.toInt())
        assertTrue(FrostedContrastSolver.contrastRatio(0.45f, darkInk) >= 7.0f)
        assertTrue(FrostedContrastSolver.contrastRatio(lightInk, 0.14f) >= 5.0f)
    }
}
