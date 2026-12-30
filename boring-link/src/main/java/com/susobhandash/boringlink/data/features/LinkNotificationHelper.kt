package com.susobhandash.boringlink.data.features

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.Base64
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import com.susobhandash.boringlink.MainActivity
import com.susobhandash.boringlink.R
import com.susobhandash.boringlink.core.model.MirroredNotificationItem
import com.susobhandash.boringlink.service.LinkForegroundService
import com.susobhandash.utilities.link.LinkNotificationPolicy
import java.util.concurrent.atomic.AtomicInteger

object LinkNotificationHelper {

    const val CHANNEL_SERVICE = "boringlink_service"
    const val CHANNEL_TRANSFERS = "boringlink_transfers"
    const val CHANNEL_ALERTS = "boringlink_alerts"
    const val CHANNEL_MIRRORED = "boringlink_mirrored"

    const val SERVICE_NOTIFICATION_ID = 4101
    private const val MIRROR_NOTIF_ID = 6100
    private const val CALL_NOTIF_ID = 6200
    private val alertIdCounter = AtomicInteger(5000)

    const val ACTION_STOP_SERVICE = "com.susobhandash.boringlink.ACTION_STOP_SERVICE"
    const val ACTION_COPY_TEXT = "com.susobhandash.boringlink.ACTION_COPY_TEXT"
    const val ACTION_MIRROR_ACTION = "com.susobhandash.boringlink.ACTION_MIRROR_ACTION"
    const val ACTION_MIRROR_DISMISSED = "com.susobhandash.boringlink.ACTION_MIRROR_DISMISSED"

    const val EXTRA_TEXT_TO_COPY = "extra_text_to_copy"
    const val EXTRA_PEER_ID = "extra_peer_id"
    const val EXTRA_SOURCE_KEY = "extra_source_key"
    const val EXTRA_ACTION_ID = "extra_action_id"
    const val EXTRA_REMOTE_REPLY_KEY = "remote_reply_text"

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val serviceCh = NotificationChannel(
            CHANNEL_SERVICE,
            "Background Listener",
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = "Keeps local peer discovery and encrypted receiver active"
            setShowBadge(false)
        }
        val transferCh = NotificationChannel(
            CHANNEL_TRANSFERS,
            "File Transfers",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Progress for incoming and outgoing file drops"
            setShowBadge(false)
        }
        val alertsCh = NotificationChannel(
            CHANNEL_ALERTS,
            "Received Links, Clips, Calls & SMS",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Incoming links, clipboard handoffs, files, calls, SMS, and launcher sync prompts"
        }
        val mirroredCh = NotificationChannel(
            CHANNEL_MIRRORED,
            "Mirrored Device Notifications",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Notifications mirrored from your paired phones and tablets"
        }
        nm.createNotificationChannels(listOf(serviceCh, transferCh, alertsCh, mirroredCh))
    }

    fun buildServiceNotification(
        context: Context,
        onlinePeerCount: Int,
        pairedPeerCount: Int,
        pauseIntent: PendingIntent
    ): Notification {
        ensureChannels(context)
        val openAppIntent = PendingIntent.getActivity(
            context,
            1,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val subtitle = when {
            pairedPeerCount == 0 -> "Ready to pair"
            onlinePeerCount == 0 -> "$pairedPeerCount paired • waiting on network"
            else -> "$onlinePeerCount of $pairedPeerCount connected"
        }
        return NotificationCompat.Builder(context, CHANNEL_SERVICE)
            .setSmallIcon(R.drawable.ic_qs_clipboard_link)
            .setContentTitle("BoringLink active")
            .setContentText(subtitle)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "Pause", pauseIntent)
            .build()
    }

    fun showIncomingTextOrLink(
        context: Context,
        fromName: String,
        text: String,
        isClipboard: Boolean
    ) {
        ensureChannels(context)
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val id = alertIdCounter.incrementAndGet()
        val copyIntent = PendingIntent.getBroadcast(
            context,
            id,
            Intent(ACTION_COPY_TEXT).apply {
                setPackage(context.packageName)
                putExtra(EXTRA_TEXT_TO_COPY, text)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val openAppIntent = PendingIntent.getActivity(
            context,
            id + 10000,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isClipboard) "Clipboard from $fromName" else "Shared from $fromName"
        val builder = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_qs_clipboard_link)
            .setContentTitle(title)
            .setContentText(text.take(180))
            .setStyle(NotificationCompat.BigTextStyle().bigText(text.take(2000)))
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "Copy", copyIntent)

        extractHttpUrlOrNull(text)?.let { url ->
            val browseIntent = PendingIntent.getActivity(
                context,
                id + 20000,
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "Open", browseIntent)
        }
        runCatching { nm.notify(id, builder.build()) }
    }

    fun showFileCompleted(
        context: Context,
        fromName: String,
        fileName: String,
        uri: Uri,
        mimeType: String
    ) {
        ensureChannels(context)
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val id = alertIdCounter.incrementAndGet()
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val openFilePending = PendingIntent.getActivity(
            context,
            id,
            viewIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_qs_clipboard_link)
            .setContentTitle("Saved from $fromName")
            .setContentText("$fileName → Downloads/BoringLink")
            .setAutoCancel(true)
            .setContentIntent(openFilePending)
            .build()
        runCatching { nm.notify(id, notif) }
    }

    fun showLauncherSyncPrompt(context: Context, fromName: String) {
        ensureChannels(context)
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val id = alertIdCounter.incrementAndGet()
        val openIntent = PendingIntent.getActivity(
            context,
            id,
            Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_qs_clipboard_link)
            .setContentTitle("BoringLauncher layout from $fromName")
            .setContentText("Tap to review and apply this layout backup")
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        runCatching { nm.notify(id, notif) }
    }

    fun showMirroredNotification(context: Context, item: MirroredNotificationItem) {
        ensureChannels(context)
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val tag = mirrorTag(item.peerDeviceId, item.sourceKey)
        val baseReqCode = (tag.hashCode() and 0x0FFF_FFFF)

        val openIntent = PendingIntent.getActivity(
            context,
            baseReqCode,
            Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = PendingIntent.getService(
            context,
            baseReqCode + 1,
            Intent(context, LinkForegroundService::class.java).apply {
                action = ACTION_MIRROR_DISMISSED
                putExtra(EXTRA_PEER_ID, item.peerDeviceId)
                putExtra(EXTRA_SOURCE_KEY, item.sourceKey)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val headerTitle = if (item.title.isNotBlank()) {
            "${item.appName} • ${item.title}"
        } else {
            item.appName
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_MIRRORED)
            .setSmallIcon(R.drawable.ic_qs_clipboard_link)
            .setSubText(item.peerName)
            .setContentTitle(headerTitle)
            .setContentText(item.text.ifBlank { item.appName }.take(240))
            .setStyle(NotificationCompat.BigTextStyle().bigText(item.text.ifBlank { item.title }.take(2000)))
            .setGroup("mirrored_${item.peerDeviceId}")
            .setWhen(item.postedAtEpochMs)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .setDeleteIntent(dismissIntent)

        item.iconBase64?.let { b64 ->
            runCatching {
                val bytes = Base64.decode(b64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()?.let { bmp ->
                builder.setLargeIcon(bmp)
            }
        }

        val actionsToAttach = item.actions.take(2)
        actionsToAttach.forEachIndexed { idx, action ->
            val actionIntent = Intent(context, LinkForegroundService::class.java).apply {
                this.action = ACTION_MIRROR_ACTION
                putExtra(EXTRA_PEER_ID, item.peerDeviceId)
                putExtra(EXTRA_SOURCE_KEY, item.sourceKey)
                putExtra(EXTRA_ACTION_ID, action.id)
            }
            val flags = if (action.hasRemoteInput) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            }
            val pi = PendingIntent.getService(
                context,
                baseReqCode + 10 + idx,
                actionIntent,
                flags
            )
            val compatAction = NotificationCompat.Action.Builder(0, action.label, pi).apply {
                if (action.hasRemoteInput) {
                    addRemoteInput(
                        RemoteInput.Builder(EXTRA_REMOTE_REPLY_KEY)
                            .setLabel(action.label)
                            .build()
                    )
                }
            }.build()
            builder.addAction(compatAction)
        }

        val dismissBtnIntent = PendingIntent.getService(
            context,
            baseReqCode + 20,
            Intent(context, LinkForegroundService::class.java).apply {
                action = ACTION_MIRROR_ACTION
                putExtra(EXTRA_PEER_ID, item.peerDeviceId)
                putExtra(EXTRA_SOURCE_KEY, item.sourceKey)
                putExtra(EXTRA_ACTION_ID, LinkNotificationPolicy.ACTION_DISMISS_ID)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        builder.addAction(0, "Dismiss", dismissBtnIntent)

        runCatching { nm.notify(tag, MIRROR_NOTIF_ID, builder.build()) }
    }

    fun cancelMirroredNotification(context: Context, peerDeviceId: String, sourceKey: String) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        runCatching { nm.cancel(mirrorTag(peerDeviceId, sourceKey), MIRROR_NOTIF_ID) }
    }

    fun showIncomingCallAlert(
        context: Context,
        peerDeviceId: String,
        peerName: String,
        state: String,
        number: String?,
        contactName: String?
    ) {
        ensureChannels(context)
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val tag = "call::$peerDeviceId"
        if (state == "ENDED") {
            runCatching { nm.cancel(tag, CALL_NOTIF_ID) }
            return
        }
        val caller = listOfNotNull(contactName?.takeIf { it.isNotBlank() }, number?.takeIf { it.isNotBlank() })
            .joinToString(" • ")
            .ifBlank { "Incoming call" }
        val openIntent = PendingIntent.getActivity(
            context,
            6201,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_qs_clipboard_link)
            .setContentTitle("Call on $peerName")
            .setContentText(caller)
            .setOngoing(true)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        runCatching { nm.notify(tag, CALL_NOTIF_ID, notif) }
    }

    fun showIncomingSmsAlert(
        context: Context,
        peerName: String,
        senderDisplay: String,
        body: String,
        otpCode: String?
    ) {
        ensureChannels(context)
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val id = alertIdCounter.incrementAndGet()
        val openIntent = PendingIntent.getActivity(
            context,
            id,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val copyBodyIntent = PendingIntent.getBroadcast(
            context,
            id + 1000,
            Intent(ACTION_COPY_TEXT).apply {
                setPackage(context.packageName)
                putExtra(EXTRA_TEXT_TO_COPY, body)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_qs_clipboard_link)
            .setSubText(peerName)
            .setContentTitle("SMS from $senderDisplay")
            .setContentText(body.take(180))
            .setStyle(NotificationCompat.BigTextStyle().bigText(body.take(2000)))
            .setAutoCancel(true)
            .setContentIntent(openIntent)

        if (!otpCode.isNullOrBlank()) {
            val copyOtpIntent = PendingIntent.getBroadcast(
                context,
                id + 2000,
                Intent(ACTION_COPY_TEXT).apply {
                    setPackage(context.packageName)
                    putExtra(EXTRA_TEXT_TO_COPY, otpCode)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "Copy OTP $otpCode", copyOtpIntent)
        }
        builder.addAction(0, "Copy SMS", copyBodyIntent)
        runCatching { nm.notify(id, builder.build()) }
    }

    private fun mirrorTag(peerDeviceId: String, sourceKey: String): String =
        "mirror::$peerDeviceId::$sourceKey"

    fun writeClipboard(context: Context, text: String) {
        val cm = context.getSystemService(ClipboardManager::class.java) ?: return
        cm.setPrimaryClip(ClipData.newPlainText("BoringLink", text))
    }

    fun extractHttpUrlOrNull(raw: String): String? {
        val trimmed = raw.trim()
        val match = Regex("https?://[^\\s]+", RegexOption.IGNORE_CASE).find(trimmed) ?: return null
        return match.value.trimEnd('.', ',', ')', ']', ';')
    }

    fun openAppBatterySettings(context: Context) {
        val pkgUri = Uri.parse("package:${context.packageName}")
        val pm = context.getSystemService(PowerManager::class.java)
        if (pm != null && !pm.isIgnoringBatteryOptimizations(context.packageName)) {
            val directReq = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkgUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(directReq) }.isSuccess) return
        }
        val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(details) }
    }

    fun openOemAutostartOrBatteryHelper(context: Context) {
        val m = Build.MANUFACTURER.lowercase()
        val candidates = when {
            m.contains("xiaomi") || m.contains("redmi") || m.contains("poco") -> listOf(
                Intent().setComponent(
                    ComponentName(
                        "com.miui.securitycenter",
                        "com.miui.permcenter.autostart.AutoStartManagementActivity"
                    )
                ),
                Intent("miui.intent.action.OP_AUTO_START").addCategory(Intent.CATEGORY_DEFAULT)
            )
            m.contains("oneplus") || m.contains("oppo") || m.contains("realme") -> listOf(
                Intent().setComponent(
                    ComponentName(
                        "com.oplus.battery",
                        "com.oplus.powermanager.fuelgaue.PowerUsageModelActivity"
                    )
                ),
                Intent().setComponent(
                    ComponentName(
                        "com.coloros.safecenter",
                        "com.coloros.safecenter.startupapp.StartupAppListActivity"
                    )
                )
            )
            else -> emptyList()
        }
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(intent) }.isSuccess) return
        }
        openAppBatterySettings(context)
    }

    fun oemKeepAliveGuidance(manufacturer: String = Build.MANUFACTURER): Pair<String, List<String>> {
        val m = manufacturer.lowercase()
        return when {
            m.contains("oneplus") || m.contains("oppo") || m.contains("realme") -> {
                "OnePlus / ColorOS Keep-Alive" to listOf(
                    "Open App info → Battery usage → enable Allow background activity and Allow auto-launch.",
                    "Open Recents, tap the menu on BoringLink, and Lock it in memory."
                )
            }
            m.contains("xiaomi") || m.contains("redmi") || m.contains("poco") -> {
                "Xiaomi / HyperOS Keep-Alive" to listOf(
                    "Open App info → enable Autostart (Background autostart).",
                    "Open App info → Battery saver → select No restrictions, and padlock BoringLink in Recents."
                )
            }
            m.contains("samsung") -> {
                "Samsung One UI Keep-Alive" to listOf(
                    "Open App info → Battery → select Unrestricted.",
                    "Add BoringLink to Never auto sleeping apps under Device Care."
                )
            }
            else -> {
                "Pixel / Stock Android Keep-Alive" to listOf(
                    "Open App info → App battery usage → toggle Allow background usage ON and pick Unrestricted."
                )
            }
        }
    }
}
