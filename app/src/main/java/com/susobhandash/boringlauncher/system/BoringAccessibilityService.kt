package com.susobhandash.boringlauncher.system

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.app.AppOpsManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import com.susobhandash.boringlauncher.R
import com.susobhandash.boringlauncher.core.model.ScreenLockBackend
import com.susobhandash.boringlauncher.core.model.ScreenLockPlanner
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Optional AccessibilityService for:
 * 1. Biometric-safe ephemeral on-demand screen lock when `WRITE_SECURE_SETTINGS` is granted
 *    (briefly self-enables, performs `GLOBAL_ACTION_LOCK_SCREEN`, and disables itself ~120ms later).
 * 2. Owner-selected capsule overlay rendering and notification-shade swipe fallback when enabled manually.
 * Never reads screen content or monitors app windows.
 */
class BoringAccessibilityService : AccessibilityService() {

    private var sessionIsEphemeral: Boolean = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        if (pendingEphemeralLock.compareAndSet(true, false)) {
            sessionIsEphemeral = true
            cancelPendingFailsafe()
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            val generation = ephemeralGeneration.get()
            mainHandler.postDelayed({
                if (ephemeralGeneration.get() == generation && !pendingEphemeralLock.get()) {
                    runCatching { disableSelf() }
                    LauncherSystemActions.stripEphemeralAccessibilityService(applicationContext)
                }
            }, EPHEMERAL_DISABLE_DELAY_MS)
            return
        }
        sessionIsEphemeral = false
        activeInstance = this
        com.susobhandash.utilities.capsule.CapsuleRuntime.attachAccessibility(this)
        CameraPillTileService.requestTileSync(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        if (!sessionIsEphemeral) {
            com.susobhandash.utilities.capsule.CapsuleRuntime.detachAccessibility(this)
            if (activeInstance === this) {
                activeInstance = null
            }
            CameraPillTileService.requestTileSync(this)
        }
        sessionIsEphemeral = false
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (!sessionIsEphemeral) {
            com.susobhandash.utilities.capsule.CapsuleRuntime.detachAccessibility(this)
            if (activeInstance === this) {
                activeInstance = null
            }
            CameraPillTileService.requestTileSync(this)
        }
        sessionIsEphemeral = false
        super.onDestroy()
    }

    companion object {
        private const val EPHEMERAL_DISABLE_DELAY_MS = 120L

        @Volatile
        internal var activeInstance: BoringAccessibilityService? = null

        internal val pendingEphemeralLock = AtomicBoolean(false)
        internal val ephemeralGeneration = AtomicLong(0L)
        internal val mainHandler = Handler(Looper.getMainLooper())

        @Volatile
        internal var failsafeRunnable: Runnable? = null

        internal fun cancelPendingFailsafe() {
            failsafeRunnable?.let { mainHandler.removeCallbacks(it) }
            failsafeRunnable = null
        }
    }
}

/**
 * Bridge for ephemeral biometric-safe lock, Device Admin screen lock, notification shade expansion,
 * and system permission panels.
 */
object LauncherSystemActions {

    private const val EPHEMERAL_FAILSAFE_TIMEOUT_MS = 1000L
    private const val PREFS_ACCESSIBILITY_PAUSE = "accessibility_pause_prefs"
    private const val KEY_PAUSED_FOR_PROTECTED_APP = "paused_for_protected_app"
    private const val KEY_PAUSED_PREV_ACCESSIBILITY = "paused_prev_accessibility"
    private const val KEY_PAUSED_PREV_OVERLAY_PREF = "paused_prev_overlay_pref"
    private const val KEY_PAUSED_PREV_PILL_ENABLED = "paused_prev_pill_enabled"

    fun setPersistentAccessibilityEnabled(context: Context, enabled: Boolean): Boolean {
        if (!hasWriteSecureSettings(context)) return false
        val appContext = context.applicationContext
        val resolver = appContext.contentResolver
        val component = accessibilityComponent(appContext)
        val expected = component.flattenToString()
        val equivalent = accessibilityComponentNames(appContext)

        BoringAccessibilityService.cancelPendingFailsafe()
        BoringAccessibilityService.pendingEphemeralLock.set(false)
        BoringAccessibilityService.ephemeralGeneration.incrementAndGet()

        val ok = runCatching {
            val currentRaw = Settings.Secure.getString(
                resolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )
            val nextRaw = if (enabled) {
                ScreenLockPlanner.addServiceComponent(
                    rawList = currentRaw,
                    targetComponent = expected,
                    equivalentNames = equivalent
                )
            } else {
                ScreenLockPlanner.removeServiceComponent(
                    rawList = currentRaw,
                    targetComponents = equivalent
                )
            }
            if (!enabled) {
                BoringAccessibilityService.activeInstance?.let { instance ->
                    runCatching { instance.disableSelf() }
                }
            }
            if (nextRaw != currentRaw.orEmpty()) {
                Settings.Secure.putString(
                    resolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                    nextRaw
                )
            }
            if (enabled) {
                Settings.Secure.putInt(resolver, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
            } else if (nextRaw.isEmpty()) {
                Settings.Secure.putInt(resolver, Settings.Secure.ACCESSIBILITY_ENABLED, 0)
            }
            true
        }.getOrDefault(false)

        if (ok) {
            CameraPillTileService.requestTileSync(appContext)
        }
        return ok
    }

    fun isAccessibilityPausedForApp(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_ACCESSIBILITY_PAUSE, Context.MODE_PRIVATE)
            .getBoolean(KEY_PAUSED_FOR_PROTECTED_APP, false)

    fun clearPausedAccessibilityFlag(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_ACCESSIBILITY_PAUSE, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PAUSED_FOR_PROTECTED_APP, false)
            .remove(KEY_PAUSED_PREV_ACCESSIBILITY)
            .remove(KEY_PAUSED_PREV_OVERLAY_PREF)
            .remove(KEY_PAUSED_PREV_PILL_ENABLED)
            .apply()
    }

    fun pauseAccessibilityForProtectedApp(context: Context): Boolean {
        val appContext = context.applicationContext
        val wasAccEnabled = isAccessibilityEnabled(appContext)
        val wasOverlayPref = com.susobhandash.utilities.capsule.CapsuleRuntime
            .prefs(appContext)
            .getBoolean("accessibility_overlay", false)
        val wasPillEnabled = com.susobhandash.utilities.capsule.CapsuleRuntime.enabled(appContext)
        val canPauseAcc = hasWriteSecureSettings(appContext) && wasAccEnabled

        if (!canPauseAcc && !wasPillEnabled) return false

        val pausedAcc = if (canPauseAcc) setPersistentAccessibilityEnabled(appContext, false) else false
        if (wasPillEnabled) {
            com.susobhandash.utilities.capsule.CapsuleRuntime.setEnabled(appContext, false)
        }
        if (pausedAcc || wasPillEnabled) {
            appContext.getSharedPreferences(PREFS_ACCESSIBILITY_PAUSE, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_PAUSED_FOR_PROTECTED_APP, true)
                .putBoolean(KEY_PAUSED_PREV_ACCESSIBILITY, pausedAcc)
                .putBoolean(KEY_PAUSED_PREV_OVERLAY_PREF, wasOverlayPref)
                .putBoolean(KEY_PAUSED_PREV_PILL_ENABLED, wasPillEnabled)
                .apply()
            CameraPillTileService.requestTileSync(appContext)
            return true
        }
        return false
    }

    fun resumeAccessibilityIfPaused(context: Context): Boolean {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_ACCESSIBILITY_PAUSE, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_PAUSED_FOR_PROTECTED_APP, false)) return false

        val prevAcc = prefs.getBoolean(KEY_PAUSED_PREV_ACCESSIBILITY, true)
        val prevOverlayPref = prefs.getBoolean(KEY_PAUSED_PREV_OVERLAY_PREF, true)
        val prevPill = prefs.getBoolean(KEY_PAUSED_PREV_PILL_ENABLED, false)
        clearPausedAccessibilityFlag(appContext)

        var restored = false
        if (prevAcc && hasWriteSecureSettings(appContext)) {
            com.susobhandash.utilities.capsule.CapsuleRuntime.setAccessibilityOverlay(appContext, prevOverlayPref)
            restored = setPersistentAccessibilityEnabled(appContext, true) || restored
        }
        if (prevPill) {
            com.susobhandash.utilities.capsule.CapsuleRuntime.setEnabled(appContext, true)
            restored = true
        }
        CameraPillTileService.requestTileSync(appContext)
        return restored
    }

    data class OtherAccessibilityServiceInfo(
        val component: String,
        val label: String,
        val packageName: String,
        val fromPlayStore: Boolean
    )

    data class FinanceReadinessSnapshot(
        val boringAccessibilityOn: Boolean,
        val pillEnabled: Boolean,
        val hasWriteSecureSettings: Boolean,
        val developerOptionsOn: Boolean,
        val usbDebuggingOn: Boolean,
        val deviceAdminActive: Boolean,
        val otherEnabledServices: List<OtherAccessibilityServiceInfo>
    )

    fun inspectFinanceReadiness(context: Context): FinanceReadinessSnapshot {
        val appContext = context.applicationContext
        val resolver = appContext.contentResolver
        val pm = appContext.packageManager
        val ownEquivalent = accessibilityComponentNames(appContext)

        val rawEnabled = Settings.Secure.getString(
            resolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        )
        val others = ScreenLockPlanner.parseEnabledServices(rawEnabled)
            .filterNot { entry -> ownEquivalent.any { eq -> entry.equals(eq, ignoreCase = true) } }
            .map { entry ->
                val cn = ComponentName.unflattenFromString(entry)
                val pkg = cn?.packageName ?: entry.substringBefore('/')
                val label = runCatching {
                    val info = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(info).toString()
                }.getOrDefault(pkg)
                val installer = runCatching {
                    pm.getInstallSourceInfo(pkg).installingPackageName
                }.getOrNull()
                OtherAccessibilityServiceInfo(
                    component = entry,
                    label = label,
                    packageName = pkg,
                    fromPlayStore = installer == "com.android.vending"
                )
            }

        val devOptionsOn = runCatching {
            Settings.Global.getInt(resolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1
        }.getOrDefault(false)
        val adbOn = runCatching {
            Settings.Global.getInt(resolver, Settings.Global.ADB_ENABLED, 0) == 1
        }.getOrDefault(false)

        return FinanceReadinessSnapshot(
            boringAccessibilityOn = isAccessibilityEnabled(appContext),
            pillEnabled = com.susobhandash.utilities.capsule.CapsuleRuntime.enabled(appContext),
            hasWriteSecureSettings = hasWriteSecureSettings(appContext),
            developerOptionsOn = devOptionsOn,
            usbDebuggingOn = adbOn,
            deviceAdminActive = isDeviceAdminActive(appContext),
            otherEnabledServices = others
        )
    }

    fun openDeveloperOptionsSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun deviceAdminComponent(context: Context): ComponentName =
        ComponentName(context, BoringDeviceAdminReceiver::class.java)

    fun accessibilityComponent(context: Context): ComponentName =
        ComponentName(context, BoringAccessibilityService::class.java)

    private fun accessibilityComponentNames(context: Context): Set<String> {
        val component = accessibilityComponent(context)
        return setOf(
            component.flattenToString(),
            component.flattenToShortString()
        )
    }

    fun hasWriteSecureSettings(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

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
        val equivalent = accessibilityComponentNames(context)
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return ScreenLockPlanner.parseEnabledServices(enabled).any { entry ->
            equivalent.any { eq -> entry.equals(eq, ignoreCase = true) }
        }
    }

    /**
     * Briefly enables [BoringAccessibilityService] in `ENABLED_ACCESSIBILITY_SERVICES`, locks via
     * `GLOBAL_ACTION_LOCK_SCREEN` inside `onServiceConnected()`, and ensures self-disable + failsafe
     * cleanup so Accessibility stays OFF while preserving any other enabled services.
     */
    fun lockViaEphemeralAccessibility(context: Context): Boolean {
        if (!hasWriteSecureSettings(context)) return false
        val appContext = context.applicationContext
        val resolver = appContext.contentResolver
        val component = accessibilityComponent(appContext)
        val expected = component.flattenToString()
        val equivalent = accessibilityComponentNames(appContext)

        BoringAccessibilityService.cancelPendingFailsafe()
        val generation = BoringAccessibilityService.ephemeralGeneration.incrementAndGet()
        BoringAccessibilityService.pendingEphemeralLock.set(true)

        val updated = runCatching {
            val currentRaw = Settings.Secure.getString(
                resolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )
            val nextRaw = ScreenLockPlanner.addServiceComponent(
                rawList = currentRaw,
                targetComponent = expected,
                equivalentNames = equivalent
            )
            val wroteList = if (nextRaw != currentRaw.orEmpty()) {
                Settings.Secure.putString(
                    resolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                    nextRaw
                )
            } else {
                true
            }
            val wroteEnabled = Settings.Secure.putInt(
                resolver,
                Settings.Secure.ACCESSIBILITY_ENABLED,
                1
            )
            wroteList && wroteEnabled
        }.getOrDefault(false)

        if (!updated) {
            BoringAccessibilityService.pendingEphemeralLock.set(false)
            return false
        }

        val failsafe = Runnable {
            if (BoringAccessibilityService.ephemeralGeneration.get() == generation) {
                BoringAccessibilityService.pendingEphemeralLock.set(false)
                stripEphemeralAccessibilityService(appContext)
            }
        }
        BoringAccessibilityService.failsafeRunnable = failsafe
        BoringAccessibilityService.mainHandler.postDelayed(failsafe, EPHEMERAL_FAILSAFE_TIMEOUT_MS)
        return true
    }

    internal fun stripEphemeralAccessibilityService(context: Context) {
        if (BoringAccessibilityService.activeInstance != null) return
        if (!hasWriteSecureSettings(context)) return
        val resolver = context.contentResolver
        val equivalent = accessibilityComponentNames(context)
        runCatching {
            val currentRaw = Settings.Secure.getString(
                resolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )
            val stripped = ScreenLockPlanner.removeServiceComponent(
                rawList = currentRaw,
                targetComponents = equivalent
            )
            if (stripped != currentRaw.orEmpty()) {
                Settings.Secure.putString(
                    resolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                    stripped
                )
                if (stripped.isEmpty()) {
                    Settings.Secure.putInt(
                        resolver,
                        Settings.Secure.ACCESSIBILITY_ENABLED,
                        0
                    )
                }
            }
        }
    }

    /**
     * Locks the screen using manually-active Accessibility if already on, otherwise ephemeral
     * biometric-safe Accessibility when `WRITE_SECURE_SETTINGS` is granted, otherwise Device Admin.
     */
    fun lockScreen(context: Context): Boolean {
        val dpm = context.getSystemService(DevicePolicyManager::class.java)
        val adminComponent = deviceAdminComponent(context)
        val adminActive = dpm != null && runCatching { dpm.isAdminActive(adminComponent) }.getOrDefault(false)
        val accessibilityService = BoringAccessibilityService.activeInstance
        val writeSecure = hasWriteSecureSettings(context)

        return when (
            ScreenLockPlanner.resolveLockBackend(
                isDeviceAdminActive = adminActive,
                isAccessibilityActive = accessibilityService != null,
                hasWriteSecureSettings = writeSecure
            )
        ) {
            ScreenLockBackend.ACCESSIBILITY ->
                accessibilityService?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN) == true

            ScreenLockBackend.EPHEMERAL_ACCESSIBILITY -> {
                if (lockViaEphemeralAccessibility(context)) {
                    true
                } else if (adminActive) {
                    runCatching {
                        dpm?.lockNow()
                        dpm != null
                    }.getOrDefault(false)
                } else {
                    false
                }
            }

            ScreenLockBackend.DEVICE_ADMIN -> runCatching {
                dpm?.lockNow()
                dpm != null
            }.getOrDefault(false)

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
