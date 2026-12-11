package com.susobhandash.boringlauncher.system

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.app.AppOpsManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Process
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import com.susobhandash.boringlauncher.R
import com.susobhandash.boringlauncher.core.model.ScreenLockBackend
import com.susobhandash.boringlauncher.core.model.ScreenLockPlanner

/**
 * Optional AccessibilityService for owner-selected capsule overlay rendering and notification-shade swipe fallback on ROMs
 * that block `StatusBarManager.expandNotificationsPanel()`. Screen lock uses Device Admin instead.
 * Never reads screen content or monitors app windows.
 */
class BoringAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeInstance = this
        com.susobhandash.utilities.capsule.CapsuleRuntime.attachAccessibility(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        com.susobhandash.utilities.capsule.CapsuleRuntime.detachAccessibility(this)
        if (activeInstance === this) {
            activeInstance = null
        }
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        com.susobhandash.utilities.capsule.CapsuleRuntime.detachAccessibility(this)
        if (activeInstance === this) {
            activeInstance = null
        }
        super.onDestroy()
    }

    companion object {
        @Volatile
        internal var activeInstance: BoringAccessibilityService? = null
    }
}

/**
 * Bridge for Device Admin screen lock, notification shade expansion, and system permission panels.
 */
object LauncherSystemActions {

    fun deviceAdminComponent(context: Context): ComponentName =
        ComponentName(context, BoringDeviceAdminReceiver::class.java)

    fun isDeviceAdminActive(context: Context): Boolean {
        val dpm = context.getSystemService(DevicePolicyManager::class.java) ?: return false
        return runCatching {
            dpm.isAdminActive(deviceAdminComponent(context))
        }.getOrDefault(false)
    }

    fun createAddDeviceAdminIntent(context: Context): Intent =
        Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, deviceAdminComponent(context))
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                context.getString(R.string.device_admin_explanation)
            )
        }

    fun requestDeviceAdminActivation(context: Context) {
        val intent = createAddDeviceAdminIntent(context).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val started = runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!started) {
            openDeviceAdminSettings(context)
        }
    }

    fun deactivateDeviceAdmin(context: Context): Boolean {
        val dpm = context.getSystemService(DevicePolicyManager::class.java) ?: return false
        val component = deviceAdminComponent(context)
        return runCatching {
            if (dpm.isAdminActive(component)) {
                dpm.removeActiveAdmin(component)
            }
            true
        }.getOrDefault(false)
    }

    fun openDeviceAdminSettings(context: Context) {
        val intent = Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun isAccessibilityEnabled(context: Context): Boolean {
        if (BoringAccessibilityService.activeInstance != null) return true
        val expected = ComponentName(context, BoringAccessibilityService::class.java).flattenToString()
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }

    /**
     * Locks the screen preferring Device Admin (`DevicePolicyManager.lockNow()`) so payments
     * apps (e.g., GPay) stay unaffected by Accessibility permissions, falling back to
     * Accessibility only if the user already enabled it manually.
     */
    fun lockScreen(context: Context): Boolean {
        val dpm = context.getSystemService(DevicePolicyManager::class.java)
        val adminComponent = deviceAdminComponent(context)
        val adminActive = dpm != null && runCatching { dpm.isAdminActive(adminComponent) }.getOrDefault(false)
        val accessibilityService = BoringAccessibilityService.activeInstance
        return when (
            ScreenLockPlanner.resolveLockBackend(
                isDeviceAdminActive = adminActive,
                isAccessibilityActive = accessibilityService != null
            )
        ) {
            ScreenLockBackend.DEVICE_ADMIN -> runCatching {
                dpm?.lockNow()
                dpm != null
            }.getOrDefault(false)

            ScreenLockBackend.ACCESSIBILITY ->
                accessibilityService?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN) == true

            ScreenLockBackend.NONE -> false
        }
    }

    /**
     * Expands the notification shade, trying `StatusBarManager.expandNotificationsPanel()` via
     * `EXPAND_STATUS_BAR` without requiring Accessibility first on OEMs that allow it, and using
     * optional Accessibility if active.
     */
    @SuppressLint("WrongConstant", "PrivateApi")
    fun expandNotifications(context: Context): Boolean {
        val service = BoringAccessibilityService.activeInstance
        if (service != null && service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)) {
            return true
        }
        return runCatching {
            val statusBarService = context.getSystemService("statusbar") ?: return@runCatching false
            val statusBarClass = Class.forName("android.app.StatusBarManager")
            val expandMethod = statusBarClass.getMethod("expandNotificationsPanel")
            expandMethod.invoke(statusBarService)
            true
        }.getOrDefault(false)
    }

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun openOverlayPermissionSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun hasUsageAccess(context: Context): Boolean {
        val manager = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = runCatching {
            manager.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }.getOrDefault(AppOpsManager.MODE_ERRORED)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
