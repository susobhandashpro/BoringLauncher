package com.susobhandash.utilities.buddy.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.sqrt

/**
 * Opt-in shake detector registered strictly while [enabled] is true and Lifecycle is RESUMED.
 */
@Composable
fun rememberBuddyShakeEffect(
    enabled: Boolean,
    onShake: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnShake by rememberUpdatedState(onShake)

    DisposableEffect(enabled, context, lifecycleOwner) {
        if (!enabled) {
            return@DisposableEffect onDispose {}
        }
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensorManager == null || accelerometer == null) {
            return@DisposableEffect onDispose {}
        }

        var lastShakeMs = 0L
        var gravity = SensorManager.GRAVITY_EARTH
        var registered = false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val mag = sqrt(x * x + y * y + z * z)
                gravity = 0.85f * gravity + 0.15f * mag
                val linear = mag - gravity
                val now = System.currentTimeMillis()
                if (linear >= 6.8f && now - lastShakeMs >= 1_500L) {
                    lastShakeMs = now
                    currentOnShake()
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        fun updateRegistration(isResumed: Boolean) {
            if (isResumed && !registered) {
                registered = sensorManager.registerListener(
                    listener,
                    accelerometer,
                    SensorManager.SENSOR_DELAY_UI
                )
            } else if (!isResumed && registered) {
                sensorManager.unregisterListener(listener)
                registered = false
            }
        }

        updateRegistration(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))

        val observer = LifecycleEventObserver { _, _ ->
            updateRegistration(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (registered) {
                sensorManager.unregisterListener(listener)
            }
        }
    }
}
