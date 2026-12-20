package com.susobhandash.boringlauncher.ui.widgets

import com.susobhandash.boringlauncher.core.model.MinimalRingerMode
import org.junit.Assert.*
import org.junit.Test

class ControlGridTest {
    @Test fun coordinateKeysStayUniqueWhenGridGrows() {
        val cells = (0..2).flatMap { row -> (0..2).map { col -> Cell(row, col) } }
        assertEquals(9, cells.map { it.key }.distinct().size)
        assertEquals("2,1", cells[7].key)
        assertEquals(3, cells.count { it.col == 0 })
    }

    @Test fun swapPreservesHiddenAssignmentsAndSupportsEmptyTargets() {
        val a = Cell(0, 0)
        val b = Cell(0, 1)
        val hidden = Cell(2, 2)
        val original = mapOf(a to Control.TORCH, b to Control.LOCK, hidden to Control.WIFI)
        val swapped = original.swapCells(a, b)
        assertEquals(Control.TORCH, swapped[b])
        assertEquals(Control.LOCK, swapped[a])
        assertEquals(original, swapped.swapCells(b, a))
        val moved = swapped.swapCells(a, Cell(1, 0))
        assertFalse(a in moved)
        assertEquals(Control.WIFI, moved[hidden])
        assertEquals(moved, moved.swapCells(b, b))
    }

    @Test fun directModesAreDistinctFromSettingsShortcuts() {
        assertEquals(MinimalRingerMode.entries.toSet(), Control.entries.mapNotNull { it.mode }.toSet())
        assertTrue(Control.entries.filter { it.mode != null }.all { it.intent == null })
        assertNotNull(Control.BLUETOOTH.intent)
        assertNotNull(Control.WIFI.intent)
    }
}
