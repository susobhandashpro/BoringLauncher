package com.susobhandash.boringwidgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import android.widget.Toast

fun audioUpdated(context: Context) {
    refresh(context, DialProvider::class.java)
    refresh(context, ControlsProvider::class.java)
}

fun torchClick(context: Context, id: Int): PendingIntent = PendingIntent.getBroadcast(
    context, id, Intent(context, TorchReceiver::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id),
    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
)

private val main = Handler(Looper.getMainLooper())
private object Flash {
    @Volatile var enabled: Boolean? = null
    private var watching = false
    fun watch(context: Context) {
        if (watching) return
        val app = context.applicationContext
        val manager = app.getSystemService(CameraManager::class.java)
        runCatching {
            val id = rearFlash(manager) ?: return
            manager.registerTorchCallback(object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(cameraId: String, on: Boolean) {
                    if (cameraId == id && enabled != on) {
                        enabled = on
                        refresh(app, ControlsProvider::class.java)
                    }
                }
                override fun onTorchModeUnavailable(cameraId: String) {
                    if (cameraId == id && enabled != null) {
                        enabled = null
                        refresh(app, ControlsProvider::class.java)
                    }
                }
            }, main)
            watching = true
        }
    }
}

private fun rearFlash(manager: CameraManager) = manager.cameraIdList.firstOrNull { id ->
    val info = manager.getCameraCharacteristics(id)
    info[CameraCharacteristics.FLASH_INFO_AVAILABLE] == true &&
        info[CameraCharacteristics.LENS_FACING] == CameraCharacteristics.LENS_FACING_BACK
}

fun torchState(context: Context): Boolean? {
    main.post { Flash.watch(context) }
    return Flash.enabled
}

class TorchReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1)
        if (AppWidgetManager.getInstance(context).getAppWidgetInfo(id)?.provider !=
            ComponentName(context, ControlsProvider::class.java)) return
        if (Control.TORCH !in ControlsProvider().slots(context, id)) return
        val app = context.applicationContext
        val manager = app.getSystemService(CameraManager::class.java)
        val camera = runCatching { rearFlash(manager) }.getOrNull()
        if (camera == null) {
            Toast.makeText(app, "No rear flash available", Toast.LENGTH_SHORT).show()
            return
        }
        Flash.watch(app)
        // Request a fresh state even after process recreation. Never invert a cached guess.
        val result = goAsync()
        val callback = object : CameraManager.TorchCallback(), Runnable {
            var finished = false
            override fun run() = finish(false)
            override fun onTorchModeUnavailable(cameraId: String) {
                if (cameraId == camera) finish(false)
            }
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                if (!finished && cameraId == camera) {
                    finish(runCatching { manager.setTorchMode(camera, !enabled) }.isSuccess)
                }
            }
            fun finish(ok: Boolean) {
                if (finished) return
                finished = true
                main.removeCallbacks(this)
                runCatching { manager.unregisterTorchCallback(this) }
                if (!ok) Toast.makeText(app, "Flashlight unavailable. Check camera use.", Toast.LENGTH_SHORT).show()
                result.finish()
            }
        }
        main.postDelayed(callback, 2000)
        runCatching { manager.registerTorchCallback(callback, main) }.onFailure { callback.run() }
    }
}
