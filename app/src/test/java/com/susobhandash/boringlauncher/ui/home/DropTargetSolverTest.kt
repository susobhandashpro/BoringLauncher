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
}
