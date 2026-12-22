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

    /**
     * Ensures every HOME placement fits within [grid] bounds without overlapping another item.
     * Items already in bounds keep their exact coordinates; out-of-bounds items are clamped first
     * and, if that collides, moved to the next free slot (same page preferred).
     */
    fun reflowPlacementsToGrid(
        placements: List<HomePlacementEntity>,
        grid: GridSpec
    ): List<HomePlacementEntity> {
        val homeItems = placements
            .filter { it.container == PlacementContainer.HOME.name }
            .sortedWith(
                compareBy<HomePlacementEntity> { it.pageIndex }
                    .thenBy { it.row }
                    .thenBy { it.column }
                    .thenBy { it.id }
            )
        val nonHome = placements.filter { it.container != PlacementContainer.HOME.name }

        val placed = mutableListOf<HomePlacementEntity>()
        val deferred = mutableListOf<HomePlacementEntity>()
        for (item in homeItems) {
            val fits = item.pageIndex in 0 until grid.pageCount &&
                item.spanCols in 1..grid.columns &&
                item.spanRows in 1..grid.rows &&
                item.column >= 0 &&
                item.row >= 0 &&
                item.column + item.spanCols <= grid.columns &&
                item.row + item.spanRows <= grid.rows
            if (fits && canPlaceWithSpan(
                    placements = placed,
                    grid = grid,
                    pageIndex = item.pageIndex,
                    column = item.column,
                    row = item.row,
                    spanCols = item.spanCols,
                    spanRows = item.spanRows
                )
            ) {
                placed += item
            } else {
                deferred += item
            }
        }

        for (item in deferred) {
            val spanCols = item.spanCols.coerceIn(1, grid.columns)
            val spanRows = item.spanRows.coerceIn(1, grid.rows)
            val page = item.pageIndex.coerceIn(0, grid.pageCount - 1)
            val col = item.column.coerceIn(0, (grid.columns - spanCols).coerceAtLeast(0))
            val row = item.row.coerceIn(0, (grid.rows - spanRows).coerceAtLeast(0))

            if (canPlaceWithSpan(placed, grid, page, col, row, spanCols, spanRows)) {
                placed += item.copy(pageIndex = page, column = col, row = row, spanCols = spanCols, spanRows = spanRows)
            } else {
                val fallback = findNextFreeHomeSlotWithSpan(placed, grid, spanCols, spanRows, preferredPage = page)
                if (fallback != null) {
                    placed += item.copy(
                        pageIndex = fallback.pageIndex,
                        column = fallback.column,
                        row = fallback.row,
                        spanCols = spanCols,
                        spanRows = spanRows
                    )
                } else {
                    placed += item.copy(pageIndex = page, column = col, row = row, spanCols = spanCols, spanRows = spanRows)
                }
            }
        }

        return nonHome + placed
    }
}
