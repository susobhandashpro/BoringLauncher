package com.susobhandash.boringlink.data.features

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.susobhandash.utilities.link.DndSnapshot

/**
 * Observes and applies Do Not Disturb state with an explicit echo-loop suppression guard.
 */
class DndSyncMonitor(
    context: Context,
    private val onLocalDndChanged: (DndSnapshot) -> Unit
) {
    private val appContext = context.applicationContext
    private val nm = appContext.getSystemService(NotificationManager::class.java)
    private var receiver: BroadcastReceiver? = null

    @Volatile
    private var lastRemoteAppliedFilter: Int? = null

    @Volatile
    private var lastRemoteAppliedAtMs: Long = 0L

    fun isPolicyAccessGranted(): Boolean = nm?.isNotificationPolicyAccessGranted == true

    fun readCurrentSnapshot(): DndSnapshot {
        val filter = nm?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL
        return DndSnapshot(
            isDndOn = filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
                filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN,
            interruptionFilter = filter,
            updatedAtEpochMs = System.currentTimeMillis()
        )
    }

    fun applyRemoteDnd(isDndOn: Boolean, requestedFilter: Int? = null): Boolean {
        val mgr = nm ?: return false
        if (!mgr.isNotificationPolicyAccessGranted) return false
        val targetFilter = if (isDndOn) {
            requestedFilter?.takeIf { it != NotificationManager.INTERRUPTION_FILTER_ALL }
                ?: NotificationManager.INTERRUPTION_FILTER_PRIORITY
        } else {
            NotificationManager.INTERRUPTION_FILTER_ALL
        }
        if (mgr.currentInterruptionFilter == targetFilter) return true
        lastRemoteAppliedFilter = targetFilter
        lastRemoteAppliedAtMs = System.currentTimeMillis()
        return runCatching {
            mgr.setInterruptionFilter(targetFilter)
            true
        }.getOrDefault(false)
    }

    @Synchronized
    fun start() {
        if (receiver != null) return
        val r = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action != NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED) return
                val snap = readCurrentSnapshot()
                if (shouldSuppressEcho(snap.interruptionFilter, lastRemoteAppliedFilter, lastRemoteAppliedAtMs, System.currentTimeMillis())) {
                    return
                }
                onLocalDndChanged(snap)
            }
        }
        receiver = r
        ContextCompat.registerReceiver(
            appContext,
            r,
            IntentFilter(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED),
            ContextCompat.RECEIVER_EXPORTED
        )
    }

    @Synchronized
    fun stop() {
        receiver?.let { r -> runCatching { appContext.unregisterReceiver(r) } }
        receiver = null
    }

    companion object {
        internal fun shouldSuppressEcho(
            currentFilter: Int,
            lastRemoteFilter: Int?,
            lastRemoteAppliedAtMs: Long,
            nowMs: Long
        ): Boolean {
            return lastRemoteFilter != null &&
                lastRemoteFilter == currentFilter &&
                (nowMs - lastRemoteAppliedAtMs) in 0L..2_500L
        }

        fun openPolicyAccessSettings(context: Context) {
            val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }
}
