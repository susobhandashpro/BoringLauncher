package com.susobhandash.boringlink.data.features

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.susobhandash.utilities.link.BatterySnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tracks local device battery percentage and charging status cleanly without extra permissions.
 */
class BatteryMonitor(context: Context) {

    private val appContext = context.applicationContext
    private val batteryManager = appContext.getSystemService(BatteryManager::class.java)
    private var receiver: BroadcastReceiver? = null

    private val _snapshot = MutableStateFlow(readCurrentSnapshot())
    val snapshot: StateFlow<BatterySnapshot> = _snapshot.asStateFlow()

    @Synchronized
    fun start() {
        if (receiver != null) return
        _snapshot.value = readCurrentSnapshot()
        val r = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                _snapshot.value = extractSnapshot(intent) ?: readCurrentSnapshot()
            }
        }
        receiver = r
        appContext.registerReceiver(r, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }

    @Synchronized
    fun stop() {
        receiver?.let { r ->
            runCatching { appContext.unregisterReceiver(r) }
        }
        receiver = null
    }

    fun readCurrentSnapshot(): BatterySnapshot {
        val sticky = runCatching {
            appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        extractSnapshot(sticky)?.let { return it }

        val level = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            ?.takeIf { it in 0..100 } ?: 0
        val charging = batteryManager?.isCharging ?: false
        return BatterySnapshot(
            levelPct = level,
            isCharging = charging,
            updatedAtEpochMs = System.currentTimeMillis()
        )
    }

    private fun extractSnapshot(intent: Intent?): BatterySnapshot? {
        intent ?: return null
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else {
            batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.coerceIn(0, 100) ?: return null
        }
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        return BatterySnapshot(
            levelPct = pct,
            isCharging = charging,
            updatedAtEpochMs = System.currentTimeMillis()
        )
    }
}
