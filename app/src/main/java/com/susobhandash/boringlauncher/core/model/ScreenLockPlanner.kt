package com.susobhandash.boringlauncher.core.model

/**
 * Priority order for executing screen lock without nudging users toward Accessibility when
 * Device Admin is available.
 */
enum class ScreenLockBackend {
    DEVICE_ADMIN,
    ACCESSIBILITY,
    NONE
}

/**
 * Pure decision helper separating lock execution backend priority from Android framework APIs.
 */
object ScreenLockPlanner {

    fun resolveLockBackend(
        isDeviceAdminActive: Boolean,
        isAccessibilityActive: Boolean
    ): ScreenLockBackend = when {
        isDeviceAdminActive -> ScreenLockBackend.DEVICE_ADMIN
        isAccessibilityActive -> ScreenLockBackend.ACCESSIBILITY
        else -> ScreenLockBackend.NONE
    }

    fun isAnyLockReady(
        isDeviceAdminActive: Boolean,
        isAccessibilityActive: Boolean
    ): Boolean = resolveLockBackend(isDeviceAdminActive, isAccessibilityActive) != ScreenLockBackend.NONE
}
