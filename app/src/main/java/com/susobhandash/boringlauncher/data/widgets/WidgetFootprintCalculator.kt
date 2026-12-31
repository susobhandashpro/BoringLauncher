package com.susobhandash.boringlauncher.data.widgets

import com.susobhandash.boringlauncher.core.model.GridSpec
import kotlin.math.ceil
import kotlin.math.floor

data class WidgetSpan(
    val cols: Int,
    val rows: Int
)

/**
 * Actual dp dimensions of a single cell and inter-cell gaps on the active Home grid.
 */
data class GridCellMetrics(
    val cellWidthDp: Float,
    val cellHeightDp: Float,
    val colGapDp: Float = 8f,
    val rowGapDp: Float = 8f
) {
    companion object {
        fun fromGridBoundsDp(
            gridWidthDp: Float,
            gridHeightDp: Float,
            grid: GridSpec
        ): GridCellMetrics {
            val colGap = if (grid.columns >= 7) 6f else 8f
            val rowGap = if (grid.rows >= 10) 4f else 8f
            val safeWidth = ((gridWidthDp - colGap * (grid.columns - 1)) / grid.columns).coerceAtLeast(36f)
            val safeHeight = ((gridHeightDp - rowGap * (grid.rows - 1)) / grid.rows).coerceAtLeast(36f)
            return GridCellMetrics(
                cellWidthDp = safeWidth,
                cellHeightDp = safeHeight,
                colGapDp = colGap,
                rowGapDp = rowGap
            )
        }

        fun estimate(
            screenWidthDp: Float,
            screenHeightDp: Float,
            isTablet: Boolean,
            grid: GridSpec
        ): GridCellMetrics {
            val maxContainerWidth = if (isTablet) 1080f else 560f
            val horizontalPad = if (isTablet) 56f else 32f
            val gridWidth = (screenWidthDp.coerceAtMost(maxContainerWidth) - horizontalPad).coerceAtLeast(240f)
            val gridHeight = (screenHeightDp - 176f).coerceAtLeast(280f)
            return fromGridBoundsDp(gridWidth, gridHeight, grid)
        }
    }
}

data class WidgetResizeBounds(
    val minCols: Int,
    val maxCols: Int,
    val minRows: Int,
    val maxRows: Int
) {
    val canResizeHorizontal: Boolean get() = maxCols > minCols
    val canResizeVertical: Boolean get() = maxRows > minRows
}

/**
 * Converts Android AppWidget cell targets and pixel dimensions into launcher grid spans and resize bounds.
 */
object WidgetFootprintCalculator {

    private const val APPROX_CELL_DP = 72f
    const val RESIZE_NONE = 0
    const val RESIZE_HORIZONTAL = 1
    const val RESIZE_VERTICAL = 2
    const val RESIZE_BOTH = RESIZE_HORIZONTAL or RESIZE_VERTICAL

    fun spanForDimensionDp(requiredDp: Float, cellDp: Float, gapDp: Float): Int {
        if (requiredDp <= 0f) return 1
        val step = (cellDp + gapDp).coerceAtLeast(1f)
        return ceil(((requiredDp + gapDp) / step).toDouble()).toInt().coerceAtLeast(1)
    }

    fun maxSpanForDimensionDp(maxDp: Float, cellDp: Float, gapDp: Float): Int {
        if (maxDp <= 0f) return Int.MAX_VALUE
        val step = (cellDp + gapDp).coerceAtLeast(1f)
        return floor(((maxDp + gapDp) / step).toDouble()).toInt().coerceAtLeast(1)
    }

    fun calculateInitialSpan(
        targetCellWidth: Int,
        targetCellHeight: Int,
        minWidthPx: Int,
        minHeightPx: Int,
        density: Float,
        grid: GridSpec,
        cellMetrics: GridCellMetrics = GridCellMetrics(APPROX_CELL_DP, APPROX_CELL_DP, colGapDp = 0f, rowGapDp = 0f)
    ): WidgetSpan {
        val safeDensity = density.coerceAtLeast(0.5f)
        val rawCols = when {
            targetCellWidth > 0 -> targetCellWidth
            minWidthPx > 0 -> spanForDimensionDp(
                requiredDp = (minWidthPx / safeDensity).coerceAtLeast(40f),
                cellDp = cellMetrics.cellWidthDp,
                gapDp = cellMetrics.colGapDp
            )
            else -> 1
        }
        val rawRows = when {
            targetCellHeight > 0 -> targetCellHeight
            minHeightPx > 0 -> spanForDimensionDp(
                requiredDp = (minHeightPx / safeDensity).coerceAtLeast(40f),
                cellDp = cellMetrics.cellHeightDp,
                gapDp = cellMetrics.rowGapDp
            )
            else -> 1
        }
        return WidgetSpan(
            cols = rawCols.coerceIn(1, grid.columns),
            rows = rawRows.coerceIn(1, grid.rows)
        )
    }

    fun calculateInitialSpan(
        minWidthDp: Int,
        minHeightDp: Int,
        grid: GridSpec
    ): WidgetSpan {
        return calculateInitialSpan(
            targetCellWidth = 0,
            targetCellHeight = 0,
            minWidthPx = minWidthDp.coerceAtLeast(40),
            minHeightPx = minHeightDp.coerceAtLeast(40),
            density = 1f,
            grid = grid,
            cellMetrics = GridCellMetrics(APPROX_CELL_DP, APPROX_CELL_DP, colGapDp = 0f, rowGapDp = 0f)
        )
    }

    fun calculateResizeBounds(
        resizeMode: Int,
        minResizeWidthPx: Int,
        minResizeHeightPx: Int,
        maxResizeWidthPx: Int,
        maxResizeHeightPx: Int,
        currentCols: Int,
        currentRows: Int,
        density: Float,
        grid: GridSpec,
        cellMetrics: GridCellMetrics
    ): WidgetResizeBounds {
        val safeDensity = density.coerceAtLeast(0.5f)
        val allowHorizontal = (resizeMode and RESIZE_HORIZONTAL) != 0
        val allowVertical = (resizeMode and RESIZE_VERTICAL) != 0

        val minCols = if (!allowHorizontal) {
            currentCols.coerceIn(1, grid.columns)
        } else if (minResizeWidthPx > 0) {
            spanForDimensionDp(
                requiredDp = minResizeWidthPx / safeDensity,
                cellDp = cellMetrics.cellWidthDp,
                gapDp = cellMetrics.colGapDp
            ).coerceIn(1, grid.columns)
        } else {
            1
        }

        val maxCols = if (!allowHorizontal) {
            minCols
        } else if (maxResizeWidthPx > 0) {
            maxSpanForDimensionDp(
                maxDp = maxResizeWidthPx / safeDensity,
                cellDp = cellMetrics.cellWidthDp,
                gapDp = cellMetrics.colGapDp
            ).coerceIn(minCols, grid.columns)
        } else {
            grid.columns
        }

        val minRows = if (!allowVertical) {
            currentRows.coerceIn(1, grid.rows)
        } else if (minResizeHeightPx > 0) {
            spanForDimensionDp(
                requiredDp = minResizeHeightPx / safeDensity,
                cellDp = cellMetrics.cellHeightDp,
                gapDp = cellMetrics.rowGapDp
            ).coerceIn(1, grid.rows)
        } else {
            1
        }

        val maxRows = if (!allowVertical) {
            minRows
        } else if (maxResizeHeightPx > 0) {
            maxSpanForDimensionDp(
                maxDp = maxResizeHeightPx / safeDensity,
                cellDp = cellMetrics.cellHeightDp,
                gapDp = cellMetrics.rowGapDp
            ).coerceIn(minRows, grid.rows)
        } else {
            grid.rows
        }

        return WidgetResizeBounds(
            minCols = minCols,
            maxCols = maxCols,
            minRows = minRows,
            maxRows = maxRows
        )
    }
}
