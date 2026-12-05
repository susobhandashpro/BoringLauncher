package com.susobhandash.boringlauncher.core.model

import com.susobhandash.boringlauncher.data.db.HomePlacementEntity
import com.susobhandash.boringlauncher.data.db.PlacementContainer

data class HomeSlot(
    val pageIndex: Int,
    val column: Int,
    val row: Int
)

/**
 * Pure placement and span-collision helpers for home grids (including multi-cell folders) and dock.
 */
object HomePlacementSolver {

    fun occupiedCellsOnPage(
        placements: List<HomePlacementEntity>,
        pageIndex: Int,
        excludePlacementId: Long? = null
    ): Set<Pair<Int, Int>> {
        val occupied = mutableSetOf<Pair<Int, Int>>()
        for (item in placements) {
            if (item.container != PlacementContainer.HOME.name) continue
            if (item.pageIndex != pageIndex) continue
            if (excludePlacementId != null && item.id == excludePlacementId) continue

            val spanCols = item.spanCols.coerceAtLeast(1)
            val spanRows = item.spanRows.coerceAtLeast(1)
            for (r in item.row until (item.row + spanRows)) {
                for (c in item.column until (item.column + spanCols)) {
                    occupied += c to r
                }
            }
        }
        return occupied
    }

    fun canPlaceWithSpan(
        placements: List<HomePlacementEntity>,
        grid: GridSpec,
        pageIndex: Int,
        column: Int,
        row: Int,
        spanCols: Int,
        spanRows: Int,
        excludePlacementId: Long? = null
    ): Boolean {
        if (column < 0 || row < 0) return false
        if (column + spanCols > grid.columns || row + spanRows > grid.rows) return false

        val occupied = occupiedCellsOnPage(placements, pageIndex, excludePlacementId)
        for (r in row until (row + spanRows)) {
            for (c in column until (column + spanCols)) {
                if ((c to r) in occupied) return false
            }
        }
        return true
    }

    fun findNextFreeHomeSlot(
        placements: List<HomePlacementEntity>,
        grid: GridSpec,
        preferredPage: Int = 0
    ): HomeSlot? {
        return findNextFreeHomeSlotWithSpan(
            placements = placements,
            grid = grid,
            spanCols = 1,
            spanRows = 1,
            preferredPage = preferredPage
        )
    }

    fun findNextFreeHomeSlotWithSpan(
        placements: List<HomePlacementEntity>,
        grid: GridSpec,
        spanCols: Int,
        spanRows: Int,
        preferredPage: Int = 0
    ): HomeSlot? {
        val clampedCols = spanCols.coerceIn(1, grid.columns)
        val clampedRows = spanRows.coerceIn(1, grid.rows)
        val pageOrder = buildList {
            val clampedPreferred = preferredPage.coerceIn(0, grid.pageCount - 1)
            add(clampedPreferred)
            for (page in 0 until grid.pageCount) {
                if (page != clampedPreferred) add(page)
            }
        }

        for (page in pageOrder) {
            for (row in 0..(grid.rows - clampedRows)) {
                for (col in 0..(grid.columns - clampedCols)) {
                    if (canPlaceWithSpan(
                            placements = placements,
                            grid = grid,
                            pageIndex = page,
                            column = col,
                            row = row,
                            spanCols = clampedCols,
                            spanRows = clampedRows
                        )
                    ) {
                        return HomeSlot(pageIndex = page, column = col, row = row)
                    }
                }
            }
        }
        return null
    }

    fun findNextFreeDockSlot(
        placements: List<HomePlacementEntity>,
        dockCapacity: Int
    ): Int? {
        val occupied = placements
            .filter { it.container == PlacementContainer.DOCK.name }
            .map { it.dockSlot }
            .toSet()

        for (slot in 0 until dockCapacity) {
            if (slot !in occupied) return slot
        }
        return null
    }
}
