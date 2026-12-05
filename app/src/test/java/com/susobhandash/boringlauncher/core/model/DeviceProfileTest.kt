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
    fun defaultDockCapacities_matchPhone5AndTablet8() {
        assertEquals(5, DeviceProfileDefaults.defaultGridFor(DeviceFormFactor.PHONE).dockCapacity)
        assertEquals(8, DeviceProfileDefaults.defaultGridFor(DeviceFormFactor.TABLET).dockCapacity)
    }

    @Test(expected = IllegalArgumentException::class)
    fun gridSpec_rejectsDockAboveTabletMax() {
        GridSpec(columns = 6, rows = 5, dockCapacity = 9)
    }
}
