package com.susobhandash.boringwidgets

import android.appwidget.AppWidgetManager
import android.content.*
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings

class WidgetUpgrade : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                registerDynamicInsightsPreview(context)
                refreshProviders(context, allProviders())
                DigitalClockScheduler.syncSchedule(context)
            }
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                refreshProviders(
                    context,
                    listOf(
                        HabitProvider::class.java,
                        CalendarProvider::class.java,
                        QuoteProvider::class.java,
                        ClockProvider::class.java,
                        DigitalProvider::class.java
                    )
                )
                DigitalClockScheduler.syncSchedule(context)
            }
        }
    }

    private fun refreshProviders(context: Context, types: List<Class<out LabProvider>>) {
        val manager = AppWidgetManager.getInstance(context)
        types.forEach { type ->
            if (manager.getAppWidgetIds(ComponentName(context, type)).isNotEmpty()) refresh(context, type)
        }
    }

    private fun allProviders(): List<Class<out LabProvider>> = listOf(
        DialProvider::class.java, ControlsProvider::class.java, ClockProvider::class.java,
        MediaProvider::class.java, InsightsProvider::class.java, StackProvider::class.java,
        DigitalProvider::class.java, CalendarProvider::class.java, ChecklistProvider::class.java,
        HabitProvider::class.java, CounterProvider::class.java, QuoteProvider::class.java
    )
}

// Best effort while Android keeps this process alive. No service or polling.
internal object AudioSignals {
    private val handler = Handler(Looper.getMainLooper())
    private var registered = false

    @Synchronized fun observe(context: Context) {
        if (registered) return
        val app = context.applicationContext
        val audio = app.getSystemService(AudioManager::class.java)
        fun snapshot() = listOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC),
            audio.getStreamVolume(AudioManager.STREAM_RING), audio.ringerMode,
            audio.isStreamMute(AudioManager.STREAM_MUSIC), audio.isStreamMute(AudioManager.STREAM_RING),
            Settings.System.getInt(app.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, -1))
        var previous = snapshot()
        val check = Runnable {
            val next = snapshot()
            if (next != previous) {
                previous = next
                audioUpdated(app)
            }
        }
        fun schedule() {
            handler.removeCallbacks(check)
            handler.postDelayed(check, 220)
        }
        app.contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true,
            object : ContentObserver(handler) {
                override fun onChange(selfChange: Boolean) = schedule()
            })
        app.registerReceiver(object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = schedule()
        }, IntentFilter(AudioManager.RINGER_MODE_CHANGED_ACTION), Context.RECEIVER_NOT_EXPORTED)
        registered = true
    }
}
