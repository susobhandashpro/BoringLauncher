package com.susobhandash.boringlauncher.core.model

import com.susobhandash.boringlauncher.data.db.HomePlacementEntity
import com.susobhandash.boringlauncher.data.db.PlacementContainer
import com.susobhandash.boringlauncher.data.db.PlacementItemType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomePlacementSolverTest {

    @Test
    fun findNextFreeHomeSlot_skipsOccupiedAndPrefersCurrentPage() {
        val grid = GridSpec(columns = 3, rows = 3, dockCapacity = 5, pageCount = 2)
        val existing = listOf(
            homeEntity(id = 1, page = 1, col = 0, row = 0),
            homeEntity(id = 2, page = 0, col = 0, row = 0)
        )

        val slotOnPage1 = HomePlacementSolver.findNextFreeHomeSlot(existing, grid, preferredPage = 1)
        assertEquals(HomeSlot(pageIndex = 1, column = 1, row = 0), slotOnPage1)

        val slotOnPage0 = HomePlacementSolver.findNextFreeHomeSlot(existing, grid, preferredPage = 0)
        assertEquals(HomeSlot(pageIndex = 0, column = 1, row = 0), slotOnPage0)
    }

    @Test
    fun findNextFreeHomeSlot_respectsMultiCellFolderSpans() {
        val grid = GridSpec(columns = 3, rows = 3, dockCapacity = 5, pageCount = 1)
        val folder2x2 = homeEntity(
            id = 1,
            page = 0,
            col = 0,
            row = 0,
            itemType = PlacementItemType.FOLDER.name,
            spanCols = 2,
            spanRows = 2
        )

        val nextFree = HomePlacementSolver.findNextFreeHomeSlot(listOf(folder2x2), grid)
        assertEquals(HomeSlot(pageIndex = 0, column = 2, row = 0), nextFree)
    }

    @Test
    fun canPlaceWithSpan_detectsCollisionsAndGridBounds() {
        val grid = GridSpec(columns = 4, rows = 4, dockCapacity = 5, pageCount = 1)
        val folder = homeEntity(
            id = 10,
            page = 0,
            col = 0,
            row = 0,
            itemType = PlacementItemType.FOLDER.name
        )
        val neighbor = homeEntity(id = 11, page = 0, col = 1, row = 0)
        val all = listOf(folder, neighbor)

        // Cannot expand horizontally into occupied (1,0), but can expand vertically into (0,1).
        assertFalse(
            HomePlacementSolver.canPlaceWithSpan(
                placements = all,
                grid = grid,
                pageIndex = 0,
                column = 0,
                row = 0,
                spanCols = 2,
                spanRows = 1,
                excludePlacementId = 10
            )
        )
        assertTrue(
            HomePlacementSolver.canPlaceWithSpan(
                placements = all,
                grid = grid,
                pageIndex = 0,
                column = 0,
                row = 0,
                spanCols = 1,
                spanRows = 2,
                excludePlacementId = 10
            )
        )
        // Out of bounds check
        assertFalse(
            HomePlacementSolver.canPlaceWithSpan(
                placements = all,
                grid = grid,
                pageIndex = 0,
                column = 3,
                row = 0,
                spanCols = 2,
                spanRows = 1
            )
        )
    }

    @Test
    fun findNextFreeHomeSlotWithSpan_findsContiguousBlockForWidgets() {
        val grid = GridSpec(columns = 4, rows = 4, dockCapacity = 5, pageCount = 1)
        val existing = listOf(
            homeEntity(id = 1, page = 0, col = 0, row = 0),
            homeEntity(id = 2, page = 0, col = 1, row = 0)
        )

        val span2x2 = HomePlacementSolver.findNextFreeHomeSlotWithSpan(
            placements = existing,
            grid = grid,
            spanCols = 2,
            spanRows = 2
        )
        assertEquals(HomeSlot(pageIndex = 0, column = 2, row = 0), span2x2)
    }

    @Test
    fun findNextFreeDockSlot_respectsPhone5AndTablet8Caps() {
        val fiveOccupied = (0 until 5).map { slot -> dockEntity(slot) }
        assertNull(HomePlacementSolver.findNextFreeDockSlot(fiveOccupied, GridSpec.PHONE_DOCK_CAPACITY))
        assertEquals(5, HomePlacementSolver.findNextFreeDockSlot(fiveOccupied, GridSpec.TABLET_DOCK_CAPACITY))
    }

    private fun homeEntity(
        id: Long = 0,
        page: Int,
        col: Int,
        row: Int,
        itemType: String = PlacementItemType.APP.name,
        spanCols: Int = 1,
        spanRows: Int = 1
    ) = HomePlacementEntity(
        id = id,
        formFactor = DeviceFormFactor.PHONE.name,
        container = PlacementContainer.HOME.name,
        pageIndex = page,
        column = col,
        row = row,
        dockSlot = -1,
        packageName = "com.example",
        activityName = "Main",
        userSerial = 0L,
        itemType = itemType,
        spanCols = spanCols,
        spanRows = spanRows
    )

    private fun dockEntity(slot: Int) = HomePlacementEntity(
        formFactor = DeviceFormFactor.TABLET.name,
        container = PlacementContainer.DOCK.name,
        pageIndex = 0,
        column = -1,
        row = -1,
        dockSlot = slot,
        packageName = "com.example",
        activityName = "Main",
        userSerial = 0L
    )
}
