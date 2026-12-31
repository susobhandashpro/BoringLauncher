package com.susobhandash.boringlauncher.data.widgets

import com.susobhandash.boringlauncher.core.model.GridSpec
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetFootprintCalculatorTest {

    @Test
    fun calculateInitialSpan_mapsDpToClampedGridSpans() {
        val phoneGrid = GridSpec(columns = 4, rows = 5, dockCapacity = 5)
        assertEquals(WidgetSpan(1, 1), WidgetFootprintCalculator.calculateInitialSpan(40, 40, phoneGrid))
        assertEquals(WidgetSpan(2, 1), WidgetFootprintCalculator.calculateInitialSpan(110, 40, phoneGrid))
        assertEquals(WidgetSpan(4, 3), WidgetFootprintCalculator.calculateInitialSpan(360, 180, phoneGrid))
        assertEquals(WidgetSpan(4, 5), WidgetFootprintCalculator.calculateInitialSpan(800, 800, phoneGrid))
    }

    @Test
    fun calculateInitialSpan_prefersTargetCellWidthAndHeightOverPixelDimensions() {
        val phoneGrid = GridSpec(columns = 4, rows = 5, dockCapacity = 5)
        val metrics = GridCellMetrics(cellWidthDp = 88f, cellHeightDp = 128f, colGapDp = 8f, rowGapDp = 8f)
        // Even with large pixel minWidth/minHeight at 3x density, targetCellWidth/Height wins.
        val span = WidgetFootprintCalculator.calculateInitialSpan(
            targetCellWidth = 3,
            targetCellHeight = 2,
            minWidthPx = 900,
            minHeightPx = 900,
            density = 3.0f,
            grid = phoneGrid,
            cellMetrics = metrics
        )
        assertEquals(WidgetSpan(3, 2), span)

        // Clamps cleanly to smaller grids.
        val narrowGrid = GridSpec(columns = 3, rows = 3, dockCapacity = 5)
        val clamped = WidgetFootprintCalculator.calculateInitialSpan(
            targetCellWidth = 4,
            targetCellHeight = 4,
            minWidthPx = 500,
            minHeightPx = 500,
            density = 2.5f,
            grid = narrowGrid,
            cellMetrics = metrics
        )
        assertEquals(WidgetSpan(3, 3), clamped)
    }

    @Test
    fun calculateInitialSpan_convertsPixelsByDensityAgainstActualCellMetrics() {
        val phoneGrid = GridSpec(columns = 4, rows = 5, dockCapacity = 5)
        val phoneMetrics = GridCellMetrics(cellWidthDp = 88f, cellHeightDp = 128f, colGapDp = 8f, rowGapDp = 8f)
        // 172dp x 124dp at 2.625 density (452px x 326px) -> must NOT inflate to 4x5.
        val span = WidgetFootprintCalculator.calculateInitialSpan(
            targetCellWidth = 0,
            targetCellHeight = 0,
            minWidthPx = (172f * 2.625f).toInt(),
            minHeightPx = (124f * 2.625f).toInt(),
            density = 2.625f,
            grid = phoneGrid,
            cellMetrics = phoneMetrics
        )
        assertEquals(WidgetSpan(2, 1), span)

        // On a tablet grid with wider cells, the same dp widget fits comfortably without page spill.
        val tabletGrid = GridSpec(columns = 7, rows = 5, dockCapacity = 8)
        val tabletMetrics = GridCellMetrics(cellWidthDp = 136f, cellHeightDp = 110f, colGapDp = 6f, rowGapDp = 8f)
        val tabletSpan = WidgetFootprintCalculator.calculateInitialSpan(
            targetCellWidth = 0,
            targetCellHeight = 0,
            minWidthPx = (220f * 2.0f).toInt(),
            minHeightPx = (202f * 2.0f).toInt(),
            density = 2.0f,
            grid = tabletGrid,
            cellMetrics = tabletMetrics
        )
        assertEquals(WidgetSpan(2, 2), tabletSpan)
    }

    @Test
    fun calculateResizeBounds_enforcesDensityCorrectMinMaxAndResizeMode() {
        val phoneGrid = GridSpec(columns = 4, rows = 5, dockCapacity = 5)
        val metrics = GridCellMetrics(cellWidthDp = 88f, cellHeightDp = 120f, colGapDp = 8f, rowGapDp = 8f)
        val density = 2.5f

        val bothAxes = WidgetFootprintCalculator.calculateResizeBounds(
            resizeMode = WidgetFootprintCalculator.RESIZE_BOTH,
            minResizeWidthPx = (140f * density).toInt(),
            minResizeHeightPx = (48f * density).toInt(),
            maxResizeWidthPx = (290f * density).toInt(),
            maxResizeHeightPx = (260f * density).toInt(),
            currentCols = 2,
            currentRows = 2,
            density = density,
            grid = phoneGrid,
            cellMetrics = metrics
        )
        assertEquals(WidgetResizeBounds(minCols = 2, maxCols = 3, minRows = 1, maxRows = 2), bothAxes)

        val locked = WidgetFootprintCalculator.calculateResizeBounds(
            resizeMode = WidgetFootprintCalculator.RESIZE_NONE,
            minResizeWidthPx = (48f * density).toInt(),
            minResizeHeightPx = (48f * density).toInt(),
            maxResizeWidthPx = (400f * density).toInt(),
            maxResizeHeightPx = (400f * density).toInt(),
            currentCols = 3,
            currentRows = 2,
            density = density,
            grid = phoneGrid,
            cellMetrics = metrics
        )
        assertEquals(WidgetResizeBounds(minCols = 3, maxCols = 3, minRows = 2, maxRows = 2), locked)
    }
}
