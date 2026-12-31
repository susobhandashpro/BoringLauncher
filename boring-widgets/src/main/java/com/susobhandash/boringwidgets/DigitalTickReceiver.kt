package com.susobhandash.boringwidgets

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.widget.RemoteViews
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

internal fun Context.canExactDigitalAlarm(): Boolean =
    runCatching { getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true }
        .getOrDefault(false)

internal fun Context.canScheduleDigitalTick(): Boolean =
    mediaAllowed() || canExactDigitalAlarm()

internal object DigitalClockScheduler {
    private const val REQ_TICK = 4410

    private fun pendingTick(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context.applicationContext,
        REQ_TICK,
        Intent(context.applicationContext, DigitalTickReceiver::class.java)
            .setAction(DigitalTickReceiver.ACTION_MINUTE_TICK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    fun syncSchedule(context: Context) {
        val app = context.applicationContext
        val alarmManager = app.getSystemService(AlarmManager::class.java) ?: return
        val pending = pendingTick(app)
        val manager = AppWidgetManager.getInstance(app)
        val hasDigital = runCatching {
            manager.getAppWidgetIds(ComponentName(app, DigitalProvider::class.java)).isNotEmpty()
        }.getOrDefault(false)
        val interactive = runCatching {
            app.getSystemService(PowerManager::class.java)?.isInteractive != false
        }.getOrDefault(true)

        // When SessionListener is active, its runtime ACTION_TIME_TICK drives minute refreshes without extra alarms.
        if (!hasDigital || !interactive || app.mediaAllowed() || !app.canExactDigitalAlarm()) {
            alarmManager.cancel(pending)
            return
        }

        val now = LocalDateTime.now()
        val msIntoMinute = (now.second * 1000L) + (now.nano / 1_000_000L)
        val delayMs = (60_000L - msIntoMinute).coerceIn(250L, 60_000L)
        val triggerAt = System.currentTimeMillis() + delayMs
        runCatching {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC, triggerAt, pending)
        }
    }

    fun cancel(context: Context) {
        val app = context.applicationContext
        runCatching { app.getSystemService(AlarmManager::class.java)?.cancel(pendingTick(app)) }
    }
}

class DigitalTickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_MINUTE_TICK ||
            intent.action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        ) {
            refresh(context, DigitalProvider::class.java)
            DigitalClockScheduler.syncSchedule(context)
        }
    }

    companion object {
        const val ACTION_MINUTE_TICK = "com.susobhandash.boringwidgets.DIGITAL_MINUTE_TICK"
    }
}

internal fun registerDynamicInsightsPreview(context: Context) {
    if (Build.VERSION.SDK_INT < 35) return
    runCatching {
        val manager = AppWidgetManager.getInstance(context)
        manager.setWidgetPreview(
            ComponentName(context, InsightsProvider::class.java),
            AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,
            RemoteViews(context.packageName, R.layout.preview_insights)
        )
    }
}
