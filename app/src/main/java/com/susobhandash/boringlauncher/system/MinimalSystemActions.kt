package com.susobhandash.boringlauncher.system

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.data.apps.InstalledAppsRepository

/**
 * Reusable system utility launchers and monotonic boot-counter reader for Minimal Mode.
 */
object MinimalSystemActions {

    fun currentBootCount(context: Context): Int = runCatching {
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)
    }.getOrDefault(0)

    fun openSystemClock(context: Context): Boolean {
        val alarmsIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(alarmsIntent); true }.getOrDefault(false)) {
            return true
        }
        val timersIntent = Intent(AlarmClock.ACTION_SHOW_TIMERS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(timersIntent); true }.getOrDefault(false)
    }

    fun openSystemCalendar(context: Context, epochMs: Long? = null): Boolean {
        if (epochMs != null) {
            val timeUri = CalendarContract.CONTENT_URI.buildUpon()
                .appendPath("time")
                .appendPath(epochMs.toString())
                .build()
            val timeIntent = Intent(Intent.ACTION_VIEW).apply {
                data = timeUri
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(timeIntent); true }.getOrDefault(false)) {
                return true
            }
        }
        val selectorIntent = Intent.makeMainSelectorActivity(
            Intent.ACTION_MAIN,
            Intent.CATEGORY_APP_CALENDAR
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(selectorIntent); true }.getOrDefault(false)
    }

    fun openAndroidSettings(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent); true }.getOrDefault(false)
    }

    fun openNotificationAccessSettings(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent); true }.getOrDefault(false)
    }

    fun openCalculator(
        context: Context,
        preferredAppKey: String?,
        apps: List<InstalledApp>,
        appsRepository: InstalledAppsRepository
    ): Boolean {
        if (!preferredAppKey.isNullOrBlank()) {
            val chosen = apps.firstOrNull { it.appKey == preferredAppKey }
            if (chosen != null && appsRepository.launchApp(chosen)) {
                return true
            }
        }
        val selectorIntent = Intent.makeMainSelectorActivity(
            Intent.ACTION_MAIN,
            Intent.CATEGORY_APP_CALCULATOR
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(selectorIntent); true }.getOrDefault(false)) {
            return true
        }
        val guessed = apps.firstOrNull { app ->
            !app.isPrivateProfile && (
                app.packageName.contains("calculator", ignoreCase = true) ||
                    app.label.equals("Calculator", ignoreCase = true)
                )
        }
        return guessed != null && appsRepository.launchApp(guessed)
    }
}
