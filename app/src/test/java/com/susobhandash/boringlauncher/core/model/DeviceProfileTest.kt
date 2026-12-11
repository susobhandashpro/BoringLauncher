package com.susobhandash.boringlauncher.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceProfileTest {

    @Test
    fun resolveFormFactor_distinguishesPhoneAndTabletAt600dp() {
        assertEquals(DeviceFormFactor.PHONE, DeviceProfileDefaults.resolveFormFactor(360))
        assertEquals(DeviceFormFactor.PHONE, DeviceProfileDefaults.resolveFormFactor(411))
        assertEquals(DeviceFormFactor.PHONE, DeviceProfileDefaults.resolveFormFactor(599))
        assertEquals(DeviceFormFactor.TABLET, DeviceProfileDefaults.resolveFormFactor(600))
        assertEquals(DeviceFormFactor.TABLET, DeviceProfileDefaults.resolveFormFactor(800))
    }

    @Test
    fun defaultAndMaxDockCapacities_matchPhoneAndTabletContracts() {
        assertEquals(5, DeviceProfileDefaults.defaultGridFor(DeviceFormFactor.PHONE).dockCapacity)
        assertEquals(8, DeviceProfileDefaults.defaultGridFor(DeviceFormFactor.TABLET).dockCapacity)
        assertEquals(8, DeviceProfileDefaults.maxDockFor(DeviceFormFactor.PHONE))
        assertEquals(11, DeviceProfileDefaults.maxDockFor(DeviceFormFactor.TABLET))
    }

    @Test(expected = IllegalArgumentException::class)
    fun gridSpec_rejectsDockAboveTabletMax() {
        GridSpec(columns = 6, rows = 5, dockCapacity = 12)
    }

    @Test
    fun gridSpec_supports12PhoneRowsAnd14TabletRows() {
        assertEquals(12, DeviceProfileDefaults.maxRowsFor(DeviceFormFactor.PHONE))
        assertEquals(14, DeviceProfileDefaults.maxRowsFor(DeviceFormFactor.TABLET))
        val phone12 = GridSpec(columns = 4, rows = 12, dockCapacity = 5)
        val tablet14 = GridSpec(columns = 6, rows = 14, dockCapacity = 8)
        assertEquals(12, phone12.rows)
        assertEquals(14, tablet14.rows)
    }

    @Test(expected = IllegalArgumentException::class)
    fun gridSpec_rejectsRowsAboveTabletMax() {
        GridSpec(columns = 6, rows = 15, dockCapacity = 8)
    }
}
