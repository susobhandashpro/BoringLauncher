package com.susobhandash.boringlauncher.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenLockPlannerTest {

    @Test
    fun resolveLockBackend_prefersDeviceAdminOverAccessibility() {
        assertEquals(
            ScreenLockBackend.DEVICE_ADMIN,
            ScreenLockPlanner.resolveLockBackend(
                isDeviceAdminActive = true,
                isAccessibilityActive = true
            )
        )
        assertEquals(
            ScreenLockBackend.DEVICE_ADMIN,
            ScreenLockPlanner.resolveLockBackend(
                isDeviceAdminActive = true,
                isAccessibilityActive = false
            )
        )
    }

    @Test
    fun resolveLockBackend_fallsBackToAccessibilityOnlyWhenAdminDisabled() {
        assertEquals(
            ScreenLockBackend.ACCESSIBILITY,
            ScreenLockPlanner.resolveLockBackend(
                isDeviceAdminActive = false,
                isAccessibilityActive = true
            )
        )
        assertEquals(
            ScreenLockBackend.NONE,
            ScreenLockPlanner.resolveLockBackend(
                isDeviceAdminActive = false,
                isAccessibilityActive = false
            )
        )
    }

    @Test
    fun isAnyLockReady_reflectsEitherBackendActive() {
        assertTrue(ScreenLockPlanner.isAnyLockReady(isDeviceAdminActive = true, isAccessibilityActive = false))
        assertTrue(ScreenLockPlanner.isAnyLockReady(isDeviceAdminActive = false, isAccessibilityActive = true))
        assertFalse(ScreenLockPlanner.isAnyLockReady(isDeviceAdminActive = false, isAccessibilityActive = false))
    }
}
