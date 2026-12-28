package com.susobhandash.boringlauncher.data.wallpaper

import com.susobhandash.boringlauncher.core.model.WallpaperScheduleMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperPlannerTest {

    @Test
    fun isSupportedImage_filtersByMimeOrExtension() {
        assertTrue(WallpaperPlanner.isSupportedImage("bg.jpg", null))
        assertTrue(WallpaperPlanner.isSupportedImage("photo", "image/webp"))
        assertFalse(WallpaperPlanner.isSupportedImage("notes.txt", "text/plain"))
    }

    @Test
    fun resolveDayNightSlot_splitsDayAndNightCleanly() {
        assertEquals(DayNightSlot.DAY, WallpaperPlanner.resolveDayNightSlot(6))
        assertEquals(DayNightSlot.DAY, WallpaperPlanner.resolveDayNightSlot(17))
        assertEquals(DayNightSlot.NIGHT, WallpaperPlanner.resolveDayNightSlot(18))
        assertEquals(DayNightSlot.NIGHT, WallpaperPlanner.resolveDayNightSlot(5))
    }

    @Test
    fun pickNextWallpaper_dayNightPrefersSubfolderOrFilenameAndFallsBackToSplit() {
        val named = listOf(
            WallpaperCandidate("u1", "alpha_night.jpg"),
            WallpaperCandidate("u2", "beta_day.jpg")
        )
        val dayPick = WallpaperPlanner.pickNextWallpaper(
            candidates = named,
            mode = WallpaperScheduleMode.DAY_NIGHT,
            hourOfDay = 10,
            lastIndex = -1
        )
        assertEquals("beta_day.jpg", dayPick?.candidate?.displayName)

        val nightPick = WallpaperPlanner.pickNextWallpaper(
            candidates = named,
            mode = WallpaperScheduleMode.DAY_NIGHT,
            hourOfDay = 22,
            lastIndex = -1
        )
        assertEquals("alpha_night.jpg", nightPick?.candidate?.displayName)

        val plain = listOf(
            WallpaperCandidate("a", "01.png"),
            WallpaperCandidate("b", "02.png"),
            WallpaperCandidate("c", "03.png"),
            WallpaperCandidate("d", "04.png")
        )
        val splitNight = WallpaperPlanner.pickNextWallpaper(
            candidates = plain,
            mode = WallpaperScheduleMode.DAY_NIGHT,
            hourOfDay = 21,
            lastIndex = -1
        )
        assertEquals("03.png", splitNight?.candidate?.displayName)
    }

    @Test
    fun pickNextWallpaper_intervalWrapsAroundSortedImages() {
        val candidates = listOf(
            WallpaperCandidate("2", "b.jpg"),
            WallpaperCandidate("1", "a.jpg")
        )
        val first = WallpaperPlanner.pickNextWallpaper(
            candidates = candidates,
            mode = WallpaperScheduleMode.INTERVAL,
            hourOfDay = 12,
            lastIndex = -1
        )
        assertEquals("a.jpg", first?.candidate?.displayName)
        assertEquals(0, first?.indexInPool)

        val second = WallpaperPlanner.pickNextWallpaper(
            candidates = candidates,
            mode = WallpaperScheduleMode.INTERVAL,
            hourOfDay = 12,
            lastIndex = 0
        )
        assertEquals("b.jpg", second?.candidate?.displayName)

        val wrapped = WallpaperPlanner.pickNextWallpaper(
            candidates = candidates,
            mode = WallpaperScheduleMode.INTERVAL,
            hourOfDay = 12,
            lastIndex = 1
        )
        assertEquals("a.jpg", wrapped?.candidate?.displayName)
    }

    @Test
    fun pickWallpaperAttemptOrder_wrapsThroughAllCandidatesSoBrokenItemNeverTrapsIndex() {
        val candidates = listOf(
            WallpaperCandidate("u1", "SameTitle"),
            WallpaperCandidate("u2", "SameTitle"),
            WallpaperCandidate("u3", "SameTitle")
        )
        val order = WallpaperPlanner.pickWallpaperAttemptOrder(
            candidates = candidates,
            mode = WallpaperScheduleMode.INTERVAL,
            hourOfDay = 12,
            lastIndex = 0
        )
        assertEquals(listOf("u2", "u3", "u1"), order.map { it.candidate.uriString })
        assertEquals(listOf(1, 2, 0), order.map { it.indexInPool })
    }

    @Test
    fun syncDecider_ignoresColorsCallbackOnRestartWhenSystemIdUnchanged() {
        val decision = WallpaperSyncDecider.evaluate(
            sourceMode = com.susobhandash.boringlauncher.core.model.WallpaperSourceMode.MUZEI_PROVIDER,
            inMemorySystemId = -1,
            persistedSystemId = 42,
            currentSystemId = 42,
            fromColorsCallback = true,
            elapsedSinceInternalApplyMs = Long.MAX_VALUE,
            isMuzeiLiveWallpaper = false
        )
        assertEquals(WallpaperSyncDecision.NO_OP, decision)
    }

    @Test
    fun syncDecider_preservesMuzeiLiveWallpaperUpdatesAndInternalGraceWindow() {
        val liveMuzei = WallpaperSyncDecider.evaluate(
            sourceMode = com.susobhandash.boringlauncher.core.model.WallpaperSourceMode.MUZEI_PROVIDER,
            inMemorySystemId = -1,
            persistedSystemId = 10,
            currentSystemId = -1,
            fromColorsCallback = true,
            elapsedSinceInternalApplyMs = Long.MAX_VALUE,
            isMuzeiLiveWallpaper = true
        )
        assertEquals(WallpaperSyncDecision.INTERNAL_OR_MUZEI_UPDATE, liveMuzei)

        val internalGrace = WallpaperSyncDecider.evaluate(
            sourceMode = com.susobhandash.boringlauncher.core.model.WallpaperSourceMode.LOCAL_FOLDER,
            inMemorySystemId = 10,
            persistedSystemId = 10,
            currentSystemId = 11,
            fromColorsCallback = true,
            elapsedSinceInternalApplyMs = 1_500L,
            isMuzeiLiveWallpaper = false
        )
        assertEquals(WallpaperSyncDecision.INTERNAL_OR_MUZEI_UPDATE, internalGrace)
    }

    @Test
    fun syncDecider_resetsOnlyOnGenuineExternalSystemIdChange() {
        val external = WallpaperSyncDecider.evaluate(
            sourceMode = com.susobhandash.boringlauncher.core.model.WallpaperSourceMode.LOCAL_FOLDER,
            inMemorySystemId = 10,
            persistedSystemId = 10,
            currentSystemId = 11,
            fromColorsCallback = true,
            elapsedSinceInternalApplyMs = 30_000L,
            isMuzeiLiveWallpaper = false
        )
        assertEquals(WallpaperSyncDecision.EXTERNAL_RESET_TO_MANUAL, external)
    }

    @Test
    fun prioritizeUri_promotesPreviewedCandidateEvenWhenPoolShifts() {
        val candidates = listOf(
            WallpaperCandidate("u0", "00_new.jpg"),
            WallpaperCandidate("u1", "01_first.jpg"),
            WallpaperCandidate("u2", "02_previewed.jpg")
        )
        val base = WallpaperPlanner.pickWallpaperAttemptOrder(
            candidates = candidates,
            mode = WallpaperScheduleMode.INTERVAL,
            hourOfDay = 12,
            lastIndex = 0
        )
        val prioritized = WallpaperPlanner.prioritizeUri(base, "u2")
        assertEquals(listOf("u2", "u1", "u0"), prioritized.map { it.candidate.uriString })
    }

    @Test
    fun resolveIndexForUri_findsUpdatedPoolIndexAfterAdditions() {
        val candidates = listOf(
            WallpaperCandidate("u3", "Alpha.jpg"),
            WallpaperCandidate("u1", "Beta.jpg"),
            WallpaperCandidate("u2", "Gamma.jpg")
        )
        assertEquals(
            1,
            WallpaperPlanner.resolveIndexForUri(
                candidates = candidates,
                mode = WallpaperScheduleMode.INTERVAL,
                hourOfDay = 12,
                uriString = "u1"
            )
        )
    }
}
