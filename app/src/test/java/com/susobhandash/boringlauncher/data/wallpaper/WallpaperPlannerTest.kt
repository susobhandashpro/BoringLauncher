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
}
