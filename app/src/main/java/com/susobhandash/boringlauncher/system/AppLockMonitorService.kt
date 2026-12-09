package com.susobhandash.boringlauncher.system

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.susobhandash.boringlauncher.AppLockGateActivity
import com.susobhandash.boringlauncher.BoringApplication
import com.susobhandash.boringlauncher.MainActivity
import com.susobhandash.boringlauncher.R
import com.susobhandash.boringlauncher.data.preferences.LauncherPreferences
import com.susobhandash.boringlauncher.data.usage.AppLockStatus
import com.susobhandash.boringlauncher.data.usage.ForegroundPackageTracker
import com.susobhandash.boringlauncher.data.usage.ForegroundTrackState
import com.susobhandash.boringlauncher.data.usage.ForegroundTransition
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Lightweight foreground monitor enforcing outside-launcher App Time Limits via `PACKAGE_USAGE_STATS`
 * without requiring an Accessibility Service. Runs only while a Launcher PIN and at least one app limit
 * are configured with Usage Access granted, and pauses polling automatically while the screen is off/locked.
 */
class AppLockMonitorService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var prefsJob: Job? = null
    private var pollJob: Job? = null

    private val isAwakeUnlocked = MutableStateFlow(true)

    @Volatile
    private var limitedPackages: Set<String> = emptySet()

    @Volatile
    private var hasAppLockPin: Boolean = false

    @Volatile
    private var trackState = ForegroundTrackState()

    @Volatile
    private var lastPromptPkg: String? = null

    @Volatile
    private var lastPromptAtMs: Long = 0L

    private var powerManager: PowerManager? = null
    private var keyguardManager: KeyguardManager? = null
    private var notificationManager: NotificationManager? = null

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            updateAwakeUnlockedState()
        }
    }

    override fun onCreate() {
        super.onCreate()
        powerManager = getSystemService(PowerManager::class.java)
        keyguardManager = getSystemService(KeyguardManager::class.java)
        notificationManager = getSystemService(NotificationManager::class.java)

        ensureNotificationChannels()
        startForegroundSafely(limitCount = 0)
        updateAwakeUnlockedState()

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(
            this,
            screenStateReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        val app = applicationContext as? BoringApplication ?: run {
            stopSelf()
            return
        }

        prefsJob = scope.launch {
            app.preferencesRepository.preferences.collect { prefs ->
                hasAppLockPin = prefs.hasAppLockPin
                limitedPackages = prefs.minimal.appTimeLimits.map { it.packageName }.toSet()
                if (!prefs.hasAppLockPin || limitedPackages.isEmpty() || !app.usageStatsRepository.hasUsageAccess()) {
                    stopSelf()
                } else {
                    notificationManager?.notify(MONITOR_NOTIFICATION_ID, buildMonitorNotification(limitedPackages.size))
                }
            }
        }

        pollJob = scope.launch {
            isAwakeUnlocked.collectLatest { awakeUnlocked ->
                if (!awakeUnlocked) return@collectLatest
                // Reset cursor on fresh wake so the first poll captures current foreground app accurately.
                while (isActive) {
                    runMonitorCycle(app)
                    delay(POLL_INTERVAL_MS)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundSafely(limitedPackages.size)
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenStateReceiver) }
        prefsJob?.cancel()
        pollJob?.cancel()
        scope.cancel()
        cancelFallbackLockNotification(this)
        super.onDestroy()
    }

    private fun updateAwakeUnlockedState() {
        val interactive = powerManager?.isInteractive != false
        val locked = keyguardManager?.isKeyguardLocked == true
        isAwakeUnlocked.value = interactive && !locked
    }

    private suspend fun runMonitorCycle(app: BoringApplication) {
        val limits = limitedPackages
        if (!hasAppLockPin || limits.isEmpty()) return
        if (!app.usageStatsRepository.hasUsageAccess()) {
            stopSelf()
            return
        }
        if (powerManager?.isInteractive == false || keyguardManager?.isKeyguardLocked == true) {
            isAwakeUnlocked.value = false
            return
        }

        val nowMs = System.currentTimeMillis()
        val startMs = if (trackState.lastEventTimestampMs <= 0L) {
            (nowMs - INITIAL_LOOKBACK_MS).coerceAtLeast(0L)
        } else {
            (trackState.lastEventTimestampMs - EVENT_OVERLAP_MS).coerceAtLeast(nowMs - MAX_INCREMENTAL_LOOKBACK_MS)
        }
        val events = app.usageStatsRepository.readUsageEvents(startMs, nowMs) ?: return
        val step = ForegroundPackageTracker.step(
            events = events,
            ownPackageName = packageName,
            gateActivityClassName = AppLockGateActivity::class.java.name,
            transientSystemPackages = buildTransientPackages(),
            previousState = trackState
        )
        trackState = step.state

        val lockManager = app.appLockManager
        for (transition in step.transitions) {
            when (transition) {
                ForegroundTransition.LauncherResumed -> {
                    lockManager.onLauncherResumed()
                    cancelFallbackLockNotification(this)
                }
                is ForegroundTransition.AppForegrounded -> {
                    lockManager.onDifferentNonSystemPackageForeground(transition.packageName)
                }
            }
        }

        val activePkg = trackState.currentPackage ?: return
        if (activePkg !in limits) return
        if (!trackState.isInteractive || trackState.isKeyguardShowing) return

        when (val status = lockManager.checkPackageLockState(activePkg)) {
            is AppLockStatus.Locked -> {
                triggerGateForLockedApp(activePkg, status.usedMs, status.limitMs)
            }
            else -> Unit
        }
    }

    private fun triggerGateForLockedApp(pkg: String, usedMs: Long, limitMs: Long) {
        val now = System.currentTimeMillis()
        if (lastPromptPkg == pkg && now - lastPromptAtMs < PROMPT_DEBOUNCE_MS) return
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
        val launched = runCatching {
            startActivity(intent)
            true
        }.getOrDefault(false)

        if (!Settings.canDrawOverlays(this) || !launched) {
            postFallbackLockNotification(pkg, intent)
        }
    }

    private fun postFallbackLockNotification(pkg: String, gateIntent: Intent) {
        val manager = notificationManager ?: return
        val appLabel = runCatching {
            val info = packageManager.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
            packageManager.getApplicationLabel(info).toString().trim()
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: pkg

        val pendingIntent = PendingIntent.getActivity(
            this,
            FALLBACK_NOTIFICATION_ID,
            gateIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, FALLBACK_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("$appLabel daily limit reached")
            .setContentText("Tap to enter Launcher App Lock PIN or allow 'Display over other apps'")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        runCatching { manager.notify(FALLBACK_NOTIFICATION_ID, notification) }
    }

    private fun buildTransientPackages(): Set<String> {
        val imePkg = runCatching {
            Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
                ?.substringBefore('/')
                ?.trim()
        }.getOrNull()
        return if (!imePkg.isNullOrEmpty()) {
            BASE_TRANSIENT_PACKAGES + imePkg
        } else {
            BASE_TRANSIENT_PACKAGES
        }
    }

    private fun ensureNotificationChannels() {
        val manager = notificationManager ?: return
        val monitorChannel = NotificationChannel(
            MONITOR_CHANNEL_ID,
            "App Time Limit Monitor",
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = "Active while Focus daily app time limits are enabled"
            setShowBadge(false)
        }
        val fallbackChannel = NotificationChannel(
            FALLBACK_CHANNEL_ID,
            "App Lock Prompts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Shown when a Focus-limited app reaches its daily allowance"
        }
        manager.createNotificationChannel(monitorChannel)
        manager.createNotificationChannel(fallbackChannel)
    }

    private fun startForegroundSafely(limitCount: Int) {
        val notification = buildMonitorNotification(limitCount)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                MONITOR_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(MONITOR_NOTIFICATION_ID, notification)
        }
    }

    private fun buildMonitorNotification(limitCount: Int): Notification {
        val openHomeIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pending = PendingIntent.getActivity(
            this,
            0,
            openHomeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val contentText = if (limitCount > 0) {
            "Monitoring $limitCount limited ${if (limitCount == 1) "app" else "apps"} via Usage Access"
        } else {
            "Monitoring app time limits via Usage Access"
        }
        return NotificationCompat.Builder(this, MONITOR_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("BoringLauncher App Lock")
            .setContentText(contentText)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setContentIntent(pending)
            .build()
    }

    companion object {
        private const val MONITOR_CHANNEL_ID = "app_lock_monitor"
        private const val FALLBACK_CHANNEL_ID = "app_lock_gate_fallback"
        private const val MONITOR_NOTIFICATION_ID = 7001
        private const val FALLBACK_NOTIFICATION_ID = 7002
        private const val POLL_INTERVAL_MS = 1_200L
        private const val INITIAL_LOOKBACK_MS = 6L * 60L * 60L * 1000L
        private const val EVENT_OVERLAP_MS = 500L
        private const val MAX_INCREMENTAL_LOOKBACK_MS = 30_000L
        private const val PROMPT_DEBOUNCE_MS = 900L

        private val BASE_TRANSIENT_PACKAGES = setOf(
            "android",
            "com.android.systemui",
            "com.google.android.permissioncontroller",
            "com.android.permissioncontroller",
            "com.android.intentresolver"
        )

        fun syncMonitoringState(
            context: Context,
            preferences: LauncherPreferences,
            hasUsageAccess: Boolean,
            canStartForegroundService: Boolean
        ) {
            val shouldRun = preferences.hasAppLockPin &&
                preferences.minimal.appTimeLimits.isNotEmpty() &&
                hasUsageAccess
            val intent = Intent(context, AppLockMonitorService::class.java)
            if (shouldRun) {
                if (canStartForegroundService) {
                    runCatching { ContextCompat.startForegroundService(context, intent) }
                }
            } else {
                runCatching { context.stopService(intent) }
            }
        }

        fun cancelFallbackLockNotification(context: Context) {
            runCatching {
                context.getSystemService(NotificationManager::class.java)?.cancel(FALLBACK_NOTIFICATION_ID)
            }
        }
    }
}
