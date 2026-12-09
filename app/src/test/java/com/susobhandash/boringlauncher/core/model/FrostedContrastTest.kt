package com.susobhandash.boringlauncher.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FrostedContrastTest {

    @Test
    fun brightCreamWallpaper_withoutSmoke_resolvesLightGlassDarkInk() {
        // Warm cream ~#AFA896 has relative luminance ~0.39
        val creamLuma = FrostedContrastSolver.relativeLuminanceArgb(0xFFAFA896.toInt())
        val metrics = FrostedBackdropMetrics(
            meanLuminance = creamLuma,
            upperLuminance = creamLuma + 0.04f,
            lowerLuminance = creamLuma - 0.03f
        )

        val plan = FrostedContrastSolver.resolveSurfacePlan(
            darkTheme = true,
            adaptiveSmokedFrost = false,
            wallpaperScrimAlpha = 0f,
            reducedEffects = false,
            localMetrics = metrics,
            globalMetrics = metrics
        )

        assertEquals(FrostedGlassPolarity.LIGHT_GLASS, plan.polarity)
        assertEquals(0f, plan.smokeOverlayAlpha, 0.0001f)
        assertTrue(plan.pearlOverlayAlpha >= 0.14f)
    }

    @Test
    fun patternedBrightWallpaper_raisesPearlLiftToProtectDarkInk() {
        // Mirrors middle "WORLD NEEDS" card: bright cream surrounds dark blurred letters
        val cardMetrics = FrostedBackdropMetrics(
            meanLuminance = 0.25f,
            upperLuminance = 0.42f,
            lowerLuminance = 0.08f
        )
        val globalMetrics = FrostedBackdropMetrics(
            meanLuminance = 0.36f,
            upperLuminance = 0.44f,
            lowerLuminance = 0.28f
        )

        val plan = FrostedContrastSolver.resolveSurfacePlan(
            darkTheme = true,
            adaptiveSmokedFrost = false,
            wallpaperScrimAlpha = 0f,
            reducedEffects = false,
            localMetrics = cardMetrics,
            globalMetrics = globalMetrics
        )

        assertEquals(FrostedGlassPolarity.LIGHT_GLASS, plan.polarity)
        assertTrue(
            "Busy dark-spotted card over bright base should get elevated pearl veil",
            plan.pearlOverlayAlpha >= 0.35f
        )
    }

    @Test
    fun darkWallpaper_withoutSmoke_keepsDarkGlassWhiteInk() {
        val nightMetrics = FrostedBackdropMetrics(
            meanLuminance = 0.07f,
            upperLuminance = 0.11f,
            lowerLuminance = 0.02f
        )

        val plan = FrostedContrastSolver.resolveSurfacePlan(
            darkTheme = true,
            adaptiveSmokedFrost = false,
            wallpaperScrimAlpha = 0f,
            reducedEffects = false,
            localMetrics = nightMetrics,
            globalMetrics = nightMetrics
        )

        assertEquals(FrostedGlassPolarity.DARK_GLASS, plan.polarity)
        assertEquals(0f, plan.smokeOverlayAlpha, 0.0001f)
        assertEquals(0f, plan.pearlOverlayAlpha, 0.0001f)
    }

    @Test
    fun adaptiveSmokedFrost_onBrightCreamAndDiagonal_enforcesStrongDarkSmoke() {
        val creamMetrics = FrostedBackdropMetrics(
            meanLuminance = 0.39f,
            upperLuminance = 0.45f,
            lowerLuminance = 0.06f
        )

        val plan = FrostedContrastSolver.resolveSurfacePlan(
            darkTheme = true,
            adaptiveSmokedFrost = true,
            wallpaperScrimAlpha = 0f,
            reducedEffects = false,
            localMetrics = creamMetrics,
            globalMetrics = creamMetrics
        )

        assertEquals(FrostedGlassPolarity.DARK_GLASS, plan.polarity)
        assertEquals(0f, plan.pearlOverlayAlpha, 0.0001f)
        assertTrue("Smoke must meaningfully darken beige/cream (> 0.24)", plan.smokeOverlayAlpha >= 0.24f)
        assertTrue(plan.smokeOverlayAlpha <= 0.78f)
    }

    @Test
    fun homeReadabilityDim_shiftsBrightCreamIntoDarkGlassCleanly() {
        val creamMetrics = FrostedBackdropMetrics(
            meanLuminance = 0.40f,
            upperLuminance = 0.44f,
            lowerLuminance = 0.36f
        )

        val mildDimPlan = FrostedContrastSolver.resolveSurfacePlan(
            darkTheme = true,
            adaptiveSmokedFrost = false,
            wallpaperScrimAlpha = 0.15f,
            reducedEffects = false,
            localMetrics = creamMetrics,
            globalMetrics = creamMetrics
        )
        assertEquals(FrostedGlassPolarity.LIGHT_GLASS, mildDimPlan.polarity)

        val heavyDimPlan = FrostedContrastSolver.resolveSurfacePlan(
            darkTheme = true,
            adaptiveSmokedFrost = false,
            wallpaperScrimAlpha = 0.35f,
            reducedEffects = false,
            localMetrics = creamMetrics,
            globalMetrics = creamMetrics
        )
        assertEquals(FrostedGlassPolarity.DARK_GLASS, heavyDimPlan.polarity)
    }

    @Test
    fun lightMode_alwaysPreservesLightGlassAcrossDarkWallpapers() {
        val darkMetrics = FrostedBackdropMetrics(
            meanLuminance = 0.05f,
            upperLuminance = 0.08f,
            lowerLuminance = 0.02f
        )

        val plan = FrostedContrastSolver.resolveSurfacePlan(
            darkTheme = false,
            adaptiveSmokedFrost = false,
            wallpaperScrimAlpha = 0f,
            reducedEffects = false,
            localMetrics = darkMetrics,
            globalMetrics = darkMetrics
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
