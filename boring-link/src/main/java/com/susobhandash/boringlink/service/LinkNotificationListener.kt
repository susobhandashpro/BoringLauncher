package com.susobhandash.boringlink.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Base64
import com.susobhandash.boringlink.BoringLinkApplication
import com.susobhandash.utilities.link.LinkNotificationPolicy
import com.susobhandash.utilities.link.MirroredNotifAction
import java.io.ByteArrayOutputStream
import java.util.concurrent.ConcurrentHashMap

/**
 * Opt-in NotificationListenerService mirroring notifications to paired devices and executing
 * remote Dismiss / Action / Inline-Reply commands when triggered from a paired device.
 */
class LinkNotificationListener : NotificationListenerService() {

    private data class StoredAction(
        val id: String,
        val pendingIntent: PendingIntent?,
        val remoteInput: RemoteInput?
    )

    private data class StoredSourceNotif(
        val signature: String,
        val postedAt: Long,
        val actions: List<StoredAction>
    )

    private val activeCache = ConcurrentHashMap<String, StoredSourceNotif>()
    private val iconCache = ConcurrentHashMap<String, String>()

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
    }

    override fun onListenerDisconnected() {
        if (instance === this) instance = null
        activeCache.clear()
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?, rankingMap: RankingMap?) {
        sbn ?: return
        val app = application as? BoringLinkApplication ?: return
        val manager = app.manager
        val prefs = manager.preferences.value
        if (!prefs.mirrorNotificationsOutgoing) return

        val notif = sbn.notification ?: return
        val isOngoing = (notif.flags and Notification.FLAG_ONGOING_EVENT) != 0 ||
            (notif.flags and Notification.FLAG_FOREGROUND_SERVICE) != 0
        val isGroupSummary = (notif.flags and Notification.FLAG_GROUP_SUMMARY) != 0
        val ranking = Ranking()
        val isMinImportance = if (rankingMap?.getRanking(sbn.key, ranking) == true) {
            ranking.importance <= NotificationManager.IMPORTANCE_MIN
        } else {
            false
        }

        if (!LinkNotificationPolicy.shouldMirrorNotification(
                packageName = sbn.packageName,
                selfPackage = packageName,
                isOngoing = isOngoing,
                isGroupSummary = isGroupSummary,
                isMinImportance = isMinImportance,
                excludedPackages = prefs.excludedNotificationPackages
            )
        ) {
            return
        }

        val extras = notif.extras ?: Bundle.EMPTY
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
        val text = (bigText?.takeIf { it.isNotEmpty() }
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty())

        if (title.isEmpty() && text.isEmpty()) return

        val signature = "$title\n$text"
        val now = System.currentTimeMillis()
        val previous = activeCache[sbn.key]
        if (previous != null && previous.signature == signature && (now - previous.postedAt) < 1_500L) {
            return
        }

        val storedActions = ArrayList<StoredAction>()
        val wireActions = ArrayList<MirroredNotifAction>()
        notif.actions.orEmpty().take(3).forEachIndexed { idx, action ->
            val label = action.title?.toString()?.trim()?.takeIf { it.isNotEmpty() } ?: return@forEachIndexed
            val remoteInput = action.remoteInputs?.firstOrNull()
            val id = idx.toString()
            storedActions.add(StoredAction(id = id, pendingIntent = action.actionIntent, remoteInput = remoteInput))
            wireActions.add(MirroredNotifAction(id = id, label = label, hasRemoteInput = remoteInput != null))
        }

        if (activeCache.size > 150) {
            activeCache.keys.take(40).forEach { activeCache.remove(it) }
        }
        activeCache[sbn.key] = StoredSourceNotif(signature = signature, postedAt = now, actions = storedActions)

        val appLabel = resolveAppLabel(sbn.packageName)
        val iconB64 = resolveIconBase64(sbn.packageName)

        manager.onLocalNotificationPosted(
            sourceKey = sbn.key,
            packageName = sbn.packageName,
            appName = appLabel,
            title = title,
            text = text,
            actions = wireActions,
            iconBase64 = iconB64,
            postedAtEpochMs = sbn.postTime
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn ?: return
        activeCache.remove(sbn.key)
        val app = application as? BoringLinkApplication ?: return
        if (!app.manager.preferences.value.mirrorNotificationsOutgoing) return
        app.manager.onLocalNotificationRemoved(sourceKey = sbn.key, packageName = sbn.packageName)
    }

    fun executeRemoteAction(sourceKey: String, actionId: String, replyText: String?): Boolean {
        if (actionId == LinkNotificationPolicy.ACTION_DISMISS_ID) {
            return runCatching {
                cancelNotification(sourceKey)
                activeCache.remove(sourceKey)
                true
            }.getOrDefault(false)
        }
        val stored = activeCache[sourceKey] ?: return false
        val target = stored.actions.firstOrNull { it.id == actionId } ?: return false
        val pi = target.pendingIntent ?: return false

        return runCatching {
            val fillIntent = Intent()
            val ri = target.remoteInput
            if (ri != null && !replyText.isNullOrBlank()) {
                val results = Bundle().apply { putCharSequence(ri.resultKey, replyText) }
                RemoteInput.addResultsToIntent(arrayOf(ri), fillIntent, results)
            }
            pi.send(this, 0, fillIntent)
            true
        }.getOrDefault(false)
    }

    private fun resolveAppLabel(pkg: String): String = runCatching {
        val info = packageManager.getApplicationInfo(pkg, 0)
        packageManager.getApplicationLabel(info).toString()
    }.getOrDefault(pkg)

    private fun resolveIconBase64(pkg: String): String? {
        iconCache[pkg]?.let { return it }
        return runCatching {
            val drawable = packageManager.getApplicationIcon(pkg)
            val bmp = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, 48, 48)
            drawable.draw(canvas)
            val baos = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.PNG, 90, baos)
            val bytes = baos.toByteArray()
            if (bytes.size > 8_192) null
            else Base64.encodeToString(bytes, Base64.NO_WRAP).also { encoded ->
                if (iconCache.size < 80) iconCache[pkg] = encoded
            }
        }.getOrNull()
    }

    companion object {
        @Volatile
        private var instance: LinkNotificationListener? = null

        fun isAccessGranted(context: Context): Boolean {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return false
            return nm.isNotificationListenerAccessGranted(
                ComponentName(context, LinkNotificationListener::class.java)
            )
        }

        fun requestRebindIfNeeded(context: Context) {
            if (isAccessGranted(context) && instance == null) {
                runCatching {
                    requestRebind(ComponentName(context, LinkNotificationListener::class.java))
                }
            }
        }

        fun executeRemoteAction(sourceKey: String, actionId: String, replyText: String?): Boolean =
            instance?.executeRemoteAction(sourceKey, actionId, replyText) ?: false

        fun openNotificationAccessSettings(context: Context) {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }
}
