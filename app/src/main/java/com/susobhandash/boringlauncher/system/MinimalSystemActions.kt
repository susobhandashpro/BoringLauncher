package com.susobhandash.boringlauncher.system

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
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
        appsRepository: InstalledAppsRepository,
        onLaunchApp: ((InstalledApp) -> Unit)? = null
    ): Boolean {
        if (!preferredAppKey.isNullOrBlank()) {
            val chosen = apps.firstOrNull { it.appKey == preferredAppKey }
            if (chosen != null) {
                if (onLaunchApp != null) {
                    onLaunchApp(chosen)
                    return true
                }
                if (appsRepository.launchApp(chosen)) {
                    return true
                }
            }
        }
        val selectorIntent = Intent.makeMainSelectorActivity(
            Intent.ACTION_MAIN,
            Intent.CATEGORY_APP_CALCULATOR
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (onLaunchApp != null) {
            val resolvedPkg = runCatching {
                context.packageManager.resolveActivity(selectorIntent, PackageManager.MATCH_DEFAULT_ONLY)
                    ?.activityInfo
                    ?.packageName
            }.getOrNull()
            val matchingApp = resolvedPkg?.let { pkg ->
                apps.firstOrNull { !it.isPrivateProfile && it.packageName == pkg }
            }
            if (matchingApp != null) {
                onLaunchApp(matchingApp)
                return true
            }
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
        if (guessed != null) {
            if (onLaunchApp != null) {
                onLaunchApp(guessed)
                return true
            }
            return appsRepository.launchApp(guessed)
        }
        return false
    }

    fun openDefaultBrowserSearch(
        context: Context,
        query: String,
        searchUrlPrefix: String = "https://www.google.com/search?q="
    ): Boolean {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return false
        val encoded = Uri.encode(trimmed)
        val searchUri = Uri.parse("$searchUrlPrefix$encoded")

        val probeIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }
        val resolved = runCatching {
            context.packageManager.resolveActivity(probeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrNull()
        val browserPkg = resolved?.activityInfo?.packageName
            ?.takeIf { it.isNotBlank() && it != "android" && it != context.packageName }

        val targetedIntent = Intent(Intent.ACTION_VIEW, searchUri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (browserPkg != null) {
                setPackage(browserPkg)
            }
        }
        if (runCatching { context.startActivity(targetedIntent); true }.getOrDefault(false)) {
            return true
        }
        val fallbackIntent = Intent(Intent.ACTION_VIEW, searchUri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(fallbackIntent); true }.getOrDefault(false)
    }
}
