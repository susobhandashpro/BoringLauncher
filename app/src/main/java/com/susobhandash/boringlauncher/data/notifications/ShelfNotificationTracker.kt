package com.susobhandash.boringlauncher.data.notifications

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ShelfNotificationPreview(
    val key: String,
    val appName: String,
    val title: String,
    val text: String,
    val postTimeMs: Long
)

/**
 * Optional notification listener powering live active notification previews on the Left Shelf.
 */
class ShelfNotificationTracker : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        publishSnapshot()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        publishSnapshot()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        publishSnapshot()
    }

    private fun publishSnapshot() {
        val list = runCatching { activeNotifications }.getOrNull().orEmpty()
        val pm = packageManager
        val previews = list
            .asSequence()
            .filter { (it.notification.flags and Notification.FLAG_ONGOING_EVENT) == 0 }
            .sortedByDescending { it.postTime }
            .take(6)
            .mapNotNull { sbn ->
                val extras = sbn.notification.extras
                val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
                if (title.isEmpty() && text.isEmpty()) return@mapNotNull null
                val appLabel = runCatching {
                    val info = pm.getApplicationInfo(sbn.packageName, 0)
                    pm.getApplicationLabel(info).toString()
                }.getOrElse { sbn.packageName }
                ShelfNotificationPreview(
                    key = sbn.key,
                    appName = appLabel,
                    title = title.ifEmpty { appLabel },
                    text = text,
                    postTimeMs = sbn.postTime
                )
            }
            .toList()
        _activePreviews.value = previews
    }

    companion object {
        private val _activePreviews = MutableStateFlow<List<ShelfNotificationPreview>>(emptyList())
        val activePreviews: StateFlow<List<ShelfNotificationPreview>> = _activePreviews.asStateFlow()

        fun isPermissionGranted(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ).orEmpty()
            val flat = ComponentName(context, ShelfNotificationTracker::class.java).flattenToString()
            return enabled.contains(flat)
        }
    }
}
