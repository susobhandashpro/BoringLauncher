package com.susobhandash.boringlauncher

import android.content.ComponentName
import android.os.SystemClock
import android.provider.Settings
import com.susobhandash.boringlauncher.core.model.LauncherMode
import com.susobhandash.boringlauncher.data.notifications.ShelfNotificationTracker
import com.susobhandash.utilities.capsule.CapsulePolicy
import com.susobhandash.utilities.capsule.CapsuleRuntime
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.collectLatest

/** Thin host adapter. Utility libraries do not import any launcher classes. */
class UtilityHost(private val app: BoringApplication) {
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Default)
    fun observe() {
        CapsuleRuntime.listenerComponent=ComponentName(app,ShelfNotificationTracker::class.java)
        CapsuleRuntime.stopwatchControl = { lap ->
            scope.launch {
                val watch = app.preferencesRepository.preferences.first().minimal.stopwatch
                val now = SystemClock.elapsedRealtime()
                val boot = Settings.Global.getInt(app.contentResolver,Settings.Global.BOOT_COUNT,0)
                app.preferencesRepository.setMinimalStopwatch(if(lap) watch.recordLap(now,boot) else watch.toggleRun(now,boot))
            }
            Unit
        }
        scope.launch {
            app.preferencesRepository.preferences.collectLatest { p ->
                while(isActive) {
                    val boot=Settings.Global.getInt(app.contentResolver,Settings.Global.BOOT_COUNT,0)
                    val focus=p.minimal.focus.remainingMs(SystemClock.elapsedRealtime(),System.currentTimeMillis(),boot)>0
                    val watch=p.minimal.stopwatch
                    CapsuleRuntime.policy.value=CapsulePolicy(p.launcherMode==LauncherMode.REGULAR && !focus,
                        p.reducedEffects,if(watch.isRunning || watch.accumulatedMs>0) watch.elapsedMs(SystemClock.elapsedRealtime(),boot) else null,watch.isRunning)
                    delay(if(CapsuleRuntime.enabled(app)) 1000 else 10_000)
                }
            }
        }
    }
}