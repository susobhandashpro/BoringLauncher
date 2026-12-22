package com.susobhandash.boringlauncher.core.model

import com.susobhandash.boringlauncher.data.db.FolderEntity
import com.susobhandash.boringlauncher.data.db.HomePlacementEntity
import com.susobhandash.boringlauncher.data.db.PlacementContainer
import com.susobhandash.boringlauncher.data.db.PlacementItemType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Build50CoreTest {

    @Test
    fun resolveLayoutProfile_separatesTabletPortraitAndLandscape() {
        assertEquals(DeviceFormFactor.PHONE, DeviceProfileDefaults.resolveLayoutProfile(411, false))
        assertEquals(DeviceFormFactor.PHONE, DeviceProfileDefaults.resolveLayoutProfile(411, true))
        assertEquals(DeviceFormFactor.TABLET, DeviceProfileDefaults.resolveLayoutProfile(720, false))
        assertEquals(DeviceFormFactor.TABLET_LANDSCAPE, DeviceProfileDefaults.resolveLayoutProfile(720, true))
        assertTrue(DeviceFormFactor.TABLET_LANDSCAPE.isTablet)
        assertTrue(DeviceFormFactor.TABLET_LANDSCAPE.isLandscape)
        assertFalse(DeviceFormFactor.TABLET.isLandscape)
    }

    @Test
    fun reflowPlacementsToGrid_clampsOutOfBoundsWithoutOverlap() {
        val grid = GridSpec(columns = 6, rows = 5, dockCapacity = 8, pageCount = 2)
        val items = listOf(
            HomePlacementEntity(
                id = 1L, formFactor = DeviceFormFactor.TABLET_LANDSCAPE.name,
                container = PlacementContainer.HOME.name, pageIndex = 0, column = 0, row = 4,
                dockSlot = -1, packageName = "a", activityName = "a", userSerial = 0L
            ),
            HomePlacementEntity(
                id = 2L, formFactor = DeviceFormFactor.TABLET_LANDSCAPE.name,
                container = PlacementContainer.HOME.name, pageIndex = 0, column = 0, row = 9,
                dockSlot = -1, packageName = "b", activityName = "b", userSerial = 0L
            )
        )
        val reflowed = HomePlacementSolver.reflowPlacementsToGrid(items, grid)
        val first = reflowed.first { it.id == 1L }
        val second = reflowed.first { it.id == 2L }
        assertEquals(0 to 4, first.column to first.row)
        assertTrue(second.row in 0 until grid.rows)
        assertTrue(second.column in 0 until grid.columns)
        assertTrue(first.pageIndex != second.pageIndex || first.column != second.column || first.row != second.row)
    }

    @Test
    fun shouldAutoPauseForProtectedApp_triggersForPillOverlayEvenWithoutWriteSecure() {
        assertTrue(
            ScreenLockPlanner.shouldAutoPauseForProtectedApp(
                packageName = "com.google.android.apps.nbu.paisa.user",
                autoPauseEnabled = true,
                autoPausePackages = setOf("com.google.android.apps.nbu.paisa.user"),
                hasWriteSecureSettings = false,
                isAccessibilityActive = false,
                isPillEnabled = true
            )
        )
        assertFalse(
            ScreenLockPlanner.shouldAutoPauseForProtectedApp(
                packageName = "com.google.android.apps.nbu.paisa.user",
                autoPauseEnabled = true,
                autoPausePackages = setOf("com.google.android.apps.nbu.paisa.user"),
                hasWriteSecureSettings = false,
                isAccessibilityActive = false,
                isPillEnabled = false
            )
        )
    }

    @Test
    fun layoutProfileScope_resolvesAndMatchesExpectedFormFactors() {
        assertEquals(LayoutProfileScope.PHONE_PORTRAIT, LayoutProfileScope.resolve(DeviceFormFactor.PHONE, false))
        assertEquals(LayoutProfileScope.PHONE_LANDSCAPE, LayoutProfileScope.resolve(DeviceFormFactor.PHONE, true))
        assertEquals(LayoutProfileScope.TABLET_PORTRAIT, LayoutProfileScope.resolve(DeviceFormFactor.TABLET, false))
        assertEquals(LayoutProfileScope.TABLET_LANDSCAPE, LayoutProfileScope.resolve(DeviceFormFactor.TABLET, true))
        assertEquals(LayoutProfileScope.TABLET_LANDSCAPE, LayoutProfileScope.resolve(DeviceFormFactor.TABLET_LANDSCAPE, true))
        assertTrue(LayoutProfileScope.TABLET_PORTRAIT.matchesFormFactor(DeviceFormFactor.TABLET))
        assertFalse(LayoutProfileScope.TABLET_PORTRAIT.matchesFormFactor(DeviceFormFactor.TABLET_LANDSCAPE))
        assertTrue(LayoutProfileScope.TABLET_LANDSCAPE.matchesFormFactor(DeviceFormFactor.TABLET_LANDSCAPE))
        assertTrue(LayoutProfileScope.PHONE_LANDSCAPE.matchesFormFactor(DeviceFormFactor.PHONE))
    }

    @Test
    fun reflowPlacementsToGrid_preservesValidItemsAndHandlesSpanShrink() {
        val grid = GridSpec(columns = 5, rows = 4, dockCapacity = 8, pageCount = 1)
        val items = listOf(
            HomePlacementEntity(
                id = 1L, formFactor = DeviceFormFactor.TABLET.name,
                container = PlacementContainer.HOME.name, pageIndex = 0, column = 1, row = 1,
                dockSlot = -1, packageName = "keep", activityName = "a", userSerial = 0L,
                spanCols = 2, spanRows = 2
            ),
            HomePlacementEntity(
                id = 2L, formFactor = DeviceFormFactor.TABLET.name,
                container = PlacementContainer.HOME.name, pageIndex = 2, column = 6, row = 7,
                dockSlot = -1, packageName = "big", activityName = "b", userSerial = 0L,
                spanCols = 6, spanRows = 5
            )
        )
        val reflowed = HomePlacementSolver.reflowPlacementsToGrid(items, grid)
        val kept = reflowed.first { it.id == 1L }
        val shrunk = reflowed.first { it.id == 2L }
        assertEquals(1 to 1, kept.column to kept.row)
        assertEquals(2 to 2, kept.spanCols to kept.spanRows)
        assertEquals(0, shrunk.pageIndex)
        assertEquals(grid.columns, shrunk.spanCols)
        assertEquals(grid.rows, shrunk.spanRows)
    }
}
