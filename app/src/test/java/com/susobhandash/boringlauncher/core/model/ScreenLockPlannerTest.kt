package com.susobhandash.boringlauncher.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenLockPlannerTest {

    @Test
    fun resolveLockBackend_prefersActiveAccessibilityThenEphemeralThenDeviceAdmin() {
        // Active Accessibility always wins (already connected manually; do not disable on lock)
        assertEquals(
            ScreenLockBackend.ACCESSIBILITY,
            ScreenLockPlanner.resolveLockBackend(
                isDeviceAdminActive = true,
                isAccessibilityActive = true,
                hasWriteSecureSettings = true
            )
        )
        assertEquals(
            ScreenLockBackend.ACCESSIBILITY,
            ScreenLockPlanner.resolveLockBackend(
                isDeviceAdminActive = false,
                isAccessibilityActive = true,
                hasWriteSecureSettings = false
            )
        )

        // Biometric-safe Ephemeral Accessibility wins over Device Admin when WRITE_SECURE_SETTINGS is granted
        assertEquals(
            ScreenLockBackend.EPHEMERAL_ACCESSIBILITY,
            ScreenLockPlanner.resolveLockBackend(
                isDeviceAdminActive = true,
                isAccessibilityActive = false,
                hasWriteSecureSettings = true
            )
        )
        assertEquals(
            ScreenLockBackend.EPHEMERAL_ACCESSIBILITY,
            ScreenLockPlanner.resolveLockBackend(
                isDeviceAdminActive = false,
                isAccessibilityActive = false,
                hasWriteSecureSettings = true
            )
        )
    }

    @Test
    fun resolveLockBackend_fallsBackToDeviceAdminThenNone() {
        assertEquals(
            ScreenLockBackend.DEVICE_ADMIN,
            ScreenLockPlanner.resolveLockBackend(
                isDeviceAdminActive = true,
                isAccessibilityActive = false,
                hasWriteSecureSettings = false
            )
        )
        assertEquals(
            ScreenLockBackend.NONE,
            ScreenLockPlanner.resolveLockBackend(
                isDeviceAdminActive = false,
                isAccessibilityActive = false,
                hasWriteSecureSettings = false
            )
        )
    }

    @Test
    fun isAnyLockReady_reflectsAllValidBackends() {
        assertTrue(ScreenLockPlanner.isAnyLockReady(isDeviceAdminActive = true, isAccessibilityActive = false))
        assertTrue(ScreenLockPlanner.isAnyLockReady(isDeviceAdminActive = false, isAccessibilityActive = true))
        assertTrue(
            ScreenLockPlanner.isAnyLockReady(
                isDeviceAdminActive = false,
                isAccessibilityActive = false,
                hasWriteSecureSettings = true
            )
        )
        assertFalse(ScreenLockPlanner.isAnyLockReady(isDeviceAdminActive = false, isAccessibilityActive = false))
    }

    @Test
    fun addAndRemoveServiceComponent_preservesOtherEnabledServices() {
        val targetFull = "com.susobhandash.boringlauncher/com.susobhandash.boringlauncher.system.BoringAccessibilityService"
        val targetShort = "com.susobhandash.boringlauncher/.system.BoringAccessibilityService"
        val equivalents = setOf(targetFull, targetShort)
        val bitwarden = "com.x8bit.bitwarden/.Accessibility.AccessibilityService"
        val talkback = "com.google.android.marvin.talkback/.TalkBackService"

        val added = ScreenLockPlanner.addServiceComponent(
            rawList = "$bitwarden:$talkback",
            targetComponent = targetFull,
            equivalentNames = equivalents
        )
        assertEquals("$bitwarden:$talkback:$targetFull", added)

        // Adding again when already present (even via short form) does not duplicate
        val deduped = ScreenLockPlanner.addServiceComponent(
            rawList = "$bitwarden:$targetShort",
            targetComponent = targetFull,
            equivalentNames = equivalents
        )
        assertEquals("$bitwarden:$targetShort", deduped)

        // Stripping removes only BoringLauncher while keeping other Accessibility services intact
        val removed = ScreenLockPlanner.removeServiceComponent(added, equivalents)
        assertEquals("$bitwarden:$talkback", removed)

        // Stripping when BoringLauncher is the sole service leaves empty string
        assertEquals("", ScreenLockPlanner.removeServiceComponent(targetShort, equivalents))
    }

    @Test
    fun shouldAutoPauseAccessibilityForLaunch_checksAllPreconditions() {
        val protectedPkgs = setOf("com.google.android.apps.nbu.paisa.user", "com.phonepe.app")
        assertTrue(
            ScreenLockPlanner.shouldAutoPauseAccessibilityForLaunch(
                packageName = "com.google.android.apps.nbu.paisa.user",
                autoPauseEnabled = true,
                autoPausePackages = protectedPkgs,
                hasWriteSecureSettings = true,
                isAccessibilityActive = true
            )
        )
        assertFalse(
            ScreenLockPlanner.shouldAutoPauseAccessibilityForLaunch(
                packageName = "com.spotify.music",
                autoPauseEnabled = true,
                autoPausePackages = protectedPkgs,
                hasWriteSecureSettings = true,
                isAccessibilityActive = true
            )
        )
        assertFalse(
            ScreenLockPlanner.shouldAutoPauseAccessibilityForLaunch(
                packageName = "com.google.android.apps.nbu.paisa.user",
                autoPauseEnabled = false,
                autoPausePackages = protectedPkgs,
                hasWriteSecureSettings = true,
                isAccessibilityActive = true
            )
        )
        assertFalse(
            ScreenLockPlanner.shouldAutoPauseAccessibilityForLaunch(
                packageName = "com.google.android.apps.nbu.paisa.user",
                autoPauseEnabled = true,
                autoPausePackages = protectedPkgs,
                hasWriteSecureSettings = false,
                isAccessibilityActive = true
            )
        )
        assertFalse(
            ScreenLockPlanner.shouldAutoPauseAccessibilityForLaunch(
                packageName = "com.google.android.apps.nbu.paisa.user",
                autoPauseEnabled = true,
                autoPausePackages = protectedPkgs,
                hasWriteSecureSettings = true,
                isAccessibilityActive = false
            )
        )
    }

    @Test
    fun isSuggestedPaymentOrBankingApp_detectsCommonPaymentAndBankingApps() {
        assertTrue(ScreenLockPlanner.isSuggestedPaymentOrBankingApp("com.google.android.apps.nbu.paisa.user", "Google Pay"))
        assertTrue(ScreenLockPlanner.isSuggestedPaymentOrBankingApp("com.example.mybank", "HDFC Bank"))
        assertFalse(ScreenLockPlanner.isSuggestedPaymentOrBankingApp("com.spotify.music", "Spotify"))
    }
}
