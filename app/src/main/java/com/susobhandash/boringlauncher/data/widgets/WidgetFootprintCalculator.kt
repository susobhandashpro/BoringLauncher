package com.susobhandash.boringlauncher.data.widgets

import com.susobhandash.boringlauncher.core.model.GridSpec
import kotlin.math.ceil

data class WidgetSpan(
    val cols: Int,
    val rows: Int
)

/**
 * Converts Android AppWidget dp dimensions into launcher grid cell spans.
 */
object WidgetFootprintCalculator {

    private const val APPROX_CELL_DP = 72f

    fun calculateInitialSpan(
        minWidthDp: Int,
        minHeightDp: Int,
        grid: GridSpec
    ): WidgetSpan {
        val rawCols = ceil((minWidthDp.coerceAtLeast(40)) / APPROX_CELL_DP).toInt()
        val rawRows = ceil((minHeightDp.coerceAtLeast(40)) / APPROX_CELL_DP).toInt()
        return WidgetSpan(
            cols = rawCols.coerceIn(1, grid.columns),
            rows = rawRows.coerceIn(1, grid.rows)
        )
    }
}
