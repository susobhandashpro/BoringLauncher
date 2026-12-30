package com.susobhandash.boringlink.service

import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import com.susobhandash.boringlink.BoringLinkApplication
import com.susobhandash.boringlink.data.features.LinkNotificationHelper
import com.susobhandash.utilities.link.LinkNotificationPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class LinkForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var actionReceiver: BroadcastReceiver? = null

    override fun onCreate() {
        super.onCreate()
        LinkNotificationHelper.ensureChannels(this)
        val app = application as BoringLinkApplication
        val manager = app.manager

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                when (intent?.action) {
                    LinkNotificationHelper.ACTION_STOP_SERVICE -> {
                        serviceScope.launch {
                            manager.preferencesRepository.setServiceEnabled(false)
                            manager.stopRuntime()
                            stopSelf()
                        }
                    }
                    LinkNotificationHelper.ACTION_COPY_TEXT -> {
                        val txt = intent.getStringExtra(LinkNotificationHelper.EXTRA_TEXT_TO_COPY)
                        if (!txt.isNullOrEmpty()) {
                            LinkNotificationHelper.writeClipboard(this@LinkForegroundService, txt)
                        }
                    }
                    LinkNotificationHelper.ACTION_MIRROR_ACTION -> {
                        val peerId = intent.getStringExtra(LinkNotificationHelper.EXTRA_PEER_ID).orEmpty()
                        val sourceKey = intent.getStringExtra(LinkNotificationHelper.EXTRA_SOURCE_KEY).orEmpty()
                        val actionId = intent.getStringExtra(LinkNotificationHelper.EXTRA_ACTION_ID).orEmpty()
                        val replyText = RemoteInput.getResultsFromIntent(intent)
                            ?.getCharSequence(LinkNotificationHelper.EXTRA_REMOTE_REPLY_KEY)
                            ?.toString()
                        if (peerId.isNotEmpty() && sourceKey.isNotEmpty() && actionId.isNotEmpty()) {
                            serviceScope.launch {
                                manager.triggerRemoteNotifAction(peerId, sourceKey, actionId, replyText)
                            }
                        }
                    }
                    LinkNotificationHelper.ACTION_MIRROR_DISMISSED -> {
                        val peerId = intent.getStringExtra(LinkNotificationHelper.EXTRA_PEER_ID).orEmpty()
                        val sourceKey = intent.getStringExtra(LinkNotificationHelper.EXTRA_SOURCE_KEY).orEmpty()
                        if (peerId.isNotEmpty() && sourceKey.isNotEmpty()) {
                            serviceScope.launch {
                                manager.triggerRemoteNotifAction(
                                    peerDeviceId = peerId,
                                    sourceKey = sourceKey,
                                    actionId = LinkNotificationPolicy.ACTION_DISMISS_ID,
                                    replyText = null
                                )
                            }
                        }
                    }
                }
            }
        }
        actionReceiver = receiver
        val filter = IntentFilter().apply {
            addAction(LinkNotificationHelper.ACTION_STOP_SERVICE)
            addAction(LinkNotificationHelper.ACTION_COPY_TEXT)
            addAction(LinkNotificationHelper.ACTION_MIRROR_ACTION)
            addAction(LinkNotificationHelper.ACTION_MIRROR_DISMISSED)
        }
        ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        startForegroundWithNotification(
            onlineCount = 0,
            pairedCount = manager.store.peers.value.size
        )
        manager.startRuntime()

        serviceScope.launch {
            combine(manager.store.peers, manager.peerStatuses) { peers, statuses ->
                val online = peers.count { statuses[it.deviceId]?.isOnline == true }
                online to peers.size
            }.collect { (online, paired) ->
                val nm = getSystemService(NotificationManager::class.java) ?: return@collect
                nm.notify(
                    LinkNotificationHelper.SERVICE_NOTIFICATION_ID,
                    LinkNotificationHelper.buildServiceNotification(
                        context = this@LinkForegroundService,
                        onlinePeerCount = online,
                        pairedPeerCount = paired,
                        pauseIntent = pausePendingIntent()
                    )
                )
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as BoringLinkApplication
        val manager = app.manager
        when (intent?.action) {
            LinkNotificationHelper.ACTION_STOP_SERVICE -> {
                serviceScope.launch {
                    manager.preferencesRepository.setServiceEnabled(false)
                    manager.stopRuntime()
                    stopSelf()
                }
                return START_NOT_STICKY
            }
            LinkNotificationHelper.ACTION_MIRROR_ACTION -> {
                val peerId = intent.getStringExtra(LinkNotificationHelper.EXTRA_PEER_ID).orEmpty()
                val sourceKey = intent.getStringExtra(LinkNotificationHelper.EXTRA_SOURCE_KEY).orEmpty()
                val actionId = intent.getStringExtra(LinkNotificationHelper.EXTRA_ACTION_ID).orEmpty()
                val replyText = RemoteInput.getResultsFromIntent(intent)
                    ?.getCharSequence(LinkNotificationHelper.EXTRA_REMOTE_REPLY_KEY)
                    ?.toString()
                if (peerId.isNotEmpty() && sourceKey.isNotEmpty() && actionId.isNotEmpty()) {
                    serviceScope.launch {
                        manager.triggerRemoteNotifAction(peerId, sourceKey, actionId, replyText)
                    }
                }
            }
            LinkNotificationHelper.ACTION_MIRROR_DISMISSED -> {
                val peerId = intent.getStringExtra(LinkNotificationHelper.EXTRA_PEER_ID).orEmpty()
                val sourceKey = intent.getStringExtra(LinkNotificationHelper.EXTRA_SOURCE_KEY).orEmpty()
                if (peerId.isNotEmpty() && sourceKey.isNotEmpty()) {
                    serviceScope.launch {
                        manager.triggerRemoteNotifAction(
                            peerDeviceId = peerId,
                            sourceKey = sourceKey,
                            actionId = LinkNotificationPolicy.ACTION_DISMISS_ID,
                            replyText = null
                        )
                    }
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        actionReceiver?.let { r -> runCatching { unregisterReceiver(r) } }
        actionReceiver = null
        (application as? BoringLinkApplication)?.manager?.stopRuntime()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundWithNotification(onlineCount: Int, pairedCount: Int) {
        val notification = LinkNotificationHelper.buildServiceNotification(
            context = this,
            onlinePeerCount = onlineCount,
            pairedPeerCount = pairedCount,
            pauseIntent = pausePendingIntent()
        )
        startForeground(
            LinkNotificationHelper.SERVICE_NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        )
    }

    private fun pausePendingIntent(): PendingIntent = PendingIntent.getBroadcast(
        this,
        4102,
        Intent(LinkNotificationHelper.ACTION_STOP_SERVICE).apply { setPackage(packageName) },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    companion object {
        fun start(context: Context) {
            val intent = Intent(context, LinkForegroundService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, LinkForegroundService::class.java))
        }
    }
}
