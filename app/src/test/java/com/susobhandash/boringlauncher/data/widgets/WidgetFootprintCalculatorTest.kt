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
}
