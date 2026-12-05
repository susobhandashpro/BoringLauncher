package com.susobhandash.boringlauncher.ui.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.susobhandash.boringlauncher.core.model.GridSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DropTargetSolverTest {

    @Test
    fun resolveTarget_mapsHomeCellsAndDockSlotsAccurately() {
        val grid = GridSpec(columns = 4, rows = 5, dockCapacity = 5)
        val homeBounds = Rect(left = 0f, top = 100f, right = 400f, bottom = 600f)
        val dockBounds = Rect(left = 0f, top = 650f, right = 500f, bottom = 750f)

        val homeTarget = DropTargetSolver.resolveTarget(
            windowPos = Offset(250f, 350f),
            homeGridBounds = homeBounds,
            dockBounds = dockBounds,
            grid = grid,
            currentPage = 1,
            allowDock = true
        )
        assertEquals(DragDropTarget.HomeCell(pageIndex = 1, column = 2, row = 2), homeTarget)

        val dockTarget = DropTargetSolver.resolveTarget(
            windowPos = Offset(350f, 700f),
            homeGridBounds = homeBounds,
            dockBounds = dockBounds,
            grid = grid,
            currentPage = 1,
            allowDock = true
        )
        assertEquals(DragDropTarget.DockSlot(slot = 3), dockTarget)

        // Widgets disallow dock placement
        val disallowedDock = DropTargetSolver.resolveTarget(
            windowPos = Offset(350f, 700f),
            homeGridBounds = homeBounds,
            dockBounds = dockBounds,
            grid = grid,
            currentPage = 1,
            allowDock = false
        )
        assertNull(disallowedDock)
    }

    @Test
    fun resolveTarget_clampsMultiCellSpanFootprintAndUsesGrabOffset() {
        val grid = GridSpec(columns = 4, rows = 5, dockCapacity = 5)
        val homeBounds = Rect(left = 0f, top = 100f, right = 400f, bottom = 600f)

        // Grabbing bottom cell (rowOffset = 1) of a 3x2 item and moving down to row 2 anchors top-left at row 1 (spanning rows 1..2)
        val movedDownOneRow = DropTargetSolver.resolveTarget(
            windowPos = Offset(150f, 350f), // col 1, row 2
            homeGridBounds = homeBounds,
            dockBounds = null,
            grid = grid,
            currentPage = 0,
            allowDock = false,
            spanCols = 3,
            spanRows = 2,
            grabColOffset = 1,
            grabRowOffset = 1
        )
        assertEquals(
            DragDropTarget.HomeCell(pageIndex = 0, column = 0, row = 1, spanCols = 3, spanRows = 2),
            movedDownOneRow
        )

        // Dropping near bottom-right corner clamps anchor within valid bounds [maxCol=1, maxRow=3]
        val clampedBottomRight = DropTargetSolver.resolveTarget(
            windowPos = Offset(390f, 590f),
            homeGridBounds = homeBounds,
            dockBounds = null,
            grid = grid,
            currentPage = 0,
            allowDock = false,
            spanCols = 3,
            spanRows = 2,
            grabColOffset = 0,
            grabRowOffset = 0
        )
        assertEquals(
            DragDropTarget.HomeCell(pageIndex = 0, column = 1, row = 3, spanCols = 3, spanRows = 2),
            clampedBottomRight
        )
    }
}
