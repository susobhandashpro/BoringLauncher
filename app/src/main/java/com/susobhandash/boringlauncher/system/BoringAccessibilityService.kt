package com.susobhandash.boringlauncher.system

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import com.susobhandash.boringlauncher.AppLockGateActivity
import com.susobhandash.boringlauncher.BoringApplication
import com.susobhandash.boringlauncher.data.preferences.LauncherPreferences
import com.susobhandash.boringlauncher.data.usage.AppLockStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Opt-in AccessibilityService used for global biometric-safe lock/notification gestures
 * and Focus App Time Limit window enforcement (never reads screen content).
 */
class BoringAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var prefsJob: Job? = null
    private var activeMonitorJob: Job? = null

    @Volatile
    private var latestPrefs = LauncherPreferences()

    @Volatile
    private var lastForegroundPkg: String? = null

    @Volatile
    private var lastPromptPkg: String? = null

    @Volatile
    private var lastPromptAtMs: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeInstance = this
        val app = applicationContext as? BoringApplication ?: return
        prefsJob?.cancel()
        prefsJob = scope.launch {
            app.preferencesRepository.preferences.collect { latestPrefs = it }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString()?.trim()?.takeIf { it.isNotEmpty() } ?: return
        val cls = event.className?.toString().orEmpty()
        if (pkg == packageName && cls == AppLockGateActivity::class.java.name) return

        val app = applicationContext as? BoringApplication ?: return
        val lockManager = app.appLockManager

        if (pkg == packageName) {
            activeMonitorJob?.cancel()
            lastForegroundPkg = pkg
            lockManager.onLauncherResumed()
            return
        }

        if (isTransientSystemPackage(pkg)) return

        val prefs = latestPrefs
        if (!prefs.hasAppLockPin || prefs.minimal.appTimeLimits.isEmpty()) {
            activeMonitorJob?.cancel()
            lastForegroundPkg = pkg
            return
        }

        lastForegroundPkg = pkg
        lockManager.onDifferentNonSystemPackageForeground(pkg)

        val hasLimit = prefs.minimal.appTimeLimits.any { it.packageName == pkg }
        if (!hasLimit) {
            activeMonitorJob?.cancel()
            return
        }

        activeMonitorJob?.cancel()
        activeMonitorJob = scope.launch {
            while (lastForegroundPkg == pkg) {
                when (val status = lockManager.checkPackageLockState(pkg)) {
                    is AppLockStatus.Locked -> {
                        launchLockGate(pkg, status.usedMs, status.limitMs)
                        break
                    }
                    is AppLockStatus.AllowedWithRemaining -> {
                        val waitMs = status.remainingMs.coerceIn(1_000L, 60_000L)
                        delay(waitMs)
                    }
                    AppLockStatus.Allowed -> {
                        // Bypass is active or PIN removed; re-check gently if timed bypass later expires.
                        delay(15_000L)
                    }
                }
            }
        }
    }

    private fun launchLockGate(pkg: String, usedMs: Long, limitMs: Long) {
        val now = System.currentTimeMillis()
        if (lastPromptPkg == pkg && now - lastPromptAtMs < 900L) return
        lastPromptPkg = pkg
        lastPromptAtMs = now
        val intent = Intent(this, AppLockGateActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
            putExtra(AppLockGateActivity.EXTRA_PACKAGE_NAME, pkg)
            putExtra(AppLockGateActivity.EXTRA_USED_MS, usedMs)
            putExtra(AppLockGateActivity.EXTRA_LIMIT_MS, limitMs)
        }
        runCatching { startActivity(intent) }
    }

    private fun isTransientSystemPackage(pkg: String): Boolean {
        if (pkg == "android" ||
            pkg == "com.android.systemui" ||
            pkg == "com.google.android.permissioncontroller" ||
            pkg == "com.android.permissioncontroller" ||
            pkg == "com.android.intentresolver"
        ) {
            return true
        }
        val imePkg = runCatching {
            Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
                ?.substringBefore('/')
        }.getOrNull()
        return !imePkg.isNullOrBlank() && pkg == imePkg
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        if (activeInstance === this) {
            activeInstance = null
        }
        prefsJob?.cancel()
        activeMonitorJob?.cancel()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (activeInstance === this) {
            activeInstance = null
        }
        prefsJob?.cancel()
        activeMonitorJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        @Volatile
        internal var activeInstance: BoringAccessibilityService? = null
    }
}

/**
 * Bridge for invoking biometric-safe screen lock and notification shade gestures.
 */
object LauncherSystemActions {

    fun isAccessibilityEnabled(context: Context): Boolean {
        if (BoringAccessibilityService.activeInstance != null) return true
        val expected = ComponentName(context, BoringAccessibilityService::class.java).flattenToString()
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }

    fun lockScreen(): Boolean {
        val service = BoringAccessibilityService.activeInstance ?: return false
        return service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
    }

    fun expandNotifications(): Boolean {
        val service = BoringAccessibilityService.activeInstance ?: return false
        return service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
    }

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
