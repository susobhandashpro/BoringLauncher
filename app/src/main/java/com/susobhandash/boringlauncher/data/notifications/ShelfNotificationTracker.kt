package com.susobhandash.boringlauncher.data.notifications

import android.app.ActivityOptions
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.UserManager
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

data class ShelfNotificationPreview(
    val key: String,
    val appName: String,
    val title: String,
    val text: String,
    val postTimeMs: Long
)

/**
 * NotificationListenerService powering both the Left Shelf preview card and Minimal Mode's
 * full active notification stacks (with group summary deduplication & content intents).
 */
class ShelfNotificationTracker : NotificationListenerService() {

    private var userManager: UserManager? = null

    override fun onCreate() {
        super.onCreate()
        userManager = getSystemService(UserManager::class.java)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        activeInstance = this
        _listenerConnected.value = true
        publishSnapshot()
        activeNotifications.orEmpty().forEach { com.susobhandash.utilities.capsule.CapsuleRuntime.posted(this, it, false) }
    }

    override fun onListenerDisconnected() {
        if (activeInstance === this) {
            activeInstance = null
        }
        _listenerConnected.value = false
        clearSnapshots()
        com.susobhandash.utilities.capsule.CapsuleRuntime.clearNotices()
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        if (activeInstance === this) {
            activeInstance = null
        }
        _listenerConnected.value = false
        com.susobhandash.utilities.capsule.CapsuleRuntime.clearNotices()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        publishSnapshot()
        sbn?.let {
            val ranking=android.service.notification.NotificationListenerService.Ranking()
            val alert = runCatching {
                currentRanking.getRanking(it.key, ranking) &&
                    ranking.matchesInterruptionFilter() &&
                    ranking.importance >= NotificationManager.IMPORTANCE_LOW
            }.getOrDefault(false)
            com.susobhandash.utilities.capsule.CapsuleRuntime.posted(this, it, alert)
        }
    }

    override fun onNotificationRemoved(
        sbn: StatusBarNotification,
        rankingMap: android.service.notification.NotificationListenerService.RankingMap,
        reason: Int
    ) {
        publishSnapshot()
        com.susobhandash.utilities.capsule.CapsuleRuntime.removed(sbn.key, appEnded = reason == REASON_APP_CANCEL)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        publishSnapshot()
        sbn?.let { com.susobhandash.utilities.capsule.CapsuleRuntime.removed(it.key) }
    }

    internal fun publishSnapshot() {
        val list = runCatching { activeNotifications }.getOrNull().orEmpty()
        val pm = packageManager
        val um = userManager ?: getSystemService(UserManager::class.java)

        val collected = ArrayList<ActiveNotificationItem>(list.size)
        val freshIntents = HashMap<String, PendingIntent>(list.size)

        for (sbn in list) {
            if (sbn.packageName == packageName) continue
            val notif = sbn.notification ?: continue
            val extras = notif.extras
            val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
            val textLines = extras?.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
                ?.mapNotNull { it?.toString()?.trim()?.takeIf { line -> line.isNotEmpty() } }
                ?.joinToString(" · ")
                ?.takeIf { it.isNotEmpty() }
            val bodyText = (
                extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
                    ?: extras?.getCharSequence(Notification.EXTRA_TEXT)
                    ?: extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)
                    ?: textLines
                )?.toString()?.trim().orEmpty()
            val isOngoing = (notif.flags and Notification.FLAG_ONGOING_EVENT) != 0
            val isSummary = (notif.flags and Notification.FLAG_GROUP_SUMMARY) != 0

            if (title.isEmpty() && bodyText.isEmpty() && !isSummary) continue

            val appLabel = runCatching {
                val info = pm.getApplicationInfo(sbn.packageName, 0)
                pm.getApplicationLabel(info).toString()
            }.getOrElse { sbn.packageName }

            val userSerial = runCatching {
                um?.getSerialNumberForUser(sbn.user) ?: 0L
            }.getOrDefault(0L)

            notif.contentIntent?.let { intent ->
                freshIntents[sbn.key] = intent
            }

            collected += ActiveNotificationItem(
                key = sbn.key,
                packageName = sbn.packageName,
                userSerial = userSerial,
                appName = appLabel,
                title = title.ifEmpty { appLabel },
                text = bodyText,
                postTimeMs = sbn.postTime,
                isOngoing = isOngoing,
                groupKey = sbn.groupKey,
                isGroupSummary = isSummary,
                hasContentIntent = notif.contentIntent != null
            )
        }

        val normalized = NotificationStackHelper.deduplicateAndSort(collected)
        val activeKeys = normalized.asSequence().map { it.key }.toHashSet()
        pendingIntents.keys.retainAll(activeKeys)
        freshIntents.forEach { (k, v) ->
            if (k in activeKeys) pendingIntents[k] = v
        }

        _activeNotifications.value = normalized

        // Preserve existing Left Shelf behavior (up to 6 non-ongoing text previews)
        _activePreviews.value = normalized
            .asSequence()
            .filter { !it.isOngoing && (it.title.isNotEmpty() || it.text.isNotEmpty()) }
            .take(6)
            .map {
                ShelfNotificationPreview(
                    key = it.key,
                    appName = it.appName,
                    title = it.title,
                    text = it.text,
                    postTimeMs = it.postTimeMs
                )
            }
            .toList()
    }

    companion object {
        @Volatile
        private var activeInstance: ShelfNotificationTracker? = null

        private val pendingIntents = ConcurrentHashMap<String, PendingIntent>()

        private val _listenerConnected = MutableStateFlow(false)
        val listenerConnected: StateFlow<Boolean> = _listenerConnected.asStateFlow()

        private val _activePreviews = MutableStateFlow<List<ShelfNotificationPreview>>(emptyList())
        val activePreviews: StateFlow<List<ShelfNotificationPreview>> = _activePreviews.asStateFlow()

        private val _activeNotifications = MutableStateFlow<List<ActiveNotificationItem>>(emptyList())
        val activeNotifications: StateFlow<List<ActiveNotificationItem>> = _activeNotifications.asStateFlow()

        fun refreshSnapshotIfConnected(context: Context) {
            if (!isPermissionGranted(context)) {
                _listenerConnected.value = false
                clearSnapshots()
                return
            }
            val instance = activeInstance
            if (instance != null) {
                _listenerConnected.value = true
                instance.publishSnapshot()
            } else {
                // Access was granted in Settings but OS has not finished binding the service yet.
                runCatching {
                    requestRebind(ComponentName(context, ShelfNotificationTracker::class.java))
                }
            }
        }

        fun launchNotification(item: ActiveNotificationItem): Boolean {
            val intent = pendingIntents[item.key] ?: return false
            return runCatching {
                @Suppress("DEPRECATION")
                val mode = if (Build.VERSION.SDK_INT >= 36) {
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS
                } else {
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                }
                val options = ActivityOptions.makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(mode)
                intent.send(options.toBundle())
                true
            }.getOrElse {
                runCatching {
                    intent.send()
                    true
                }.getOrDefault(false)
            }
        }

        fun dismissNotification(key: String): Boolean {
            val instance = activeInstance ?: return false
            val cancelled = runCatching {
                instance.cancelNotification(key)
                true
            }.getOrDefault(false)
            if (cancelled) {
                com.susobhandash.utilities.capsule.CapsuleRuntime.removed(key)
            }
            return cancelled
        }

        private fun clearSnapshots() {
            com.susobhandash.utilities.capsule.CapsuleRuntime.clearNotices()
            pendingIntents.clear()
            _activePreviews.value = emptyList()
            _activeNotifications.value = emptyList()
        }

        fun isPermissionGranted(context: Context): Boolean {
            val componentName = ComponentName(context, ShelfNotificationTracker::class.java)
            val grantedByManager = runCatching {
                context.getSystemService(NotificationManager::class.java)
                    ?.isNotificationListenerAccessGranted(componentName) == true
            }.getOrDefault(false)
            if (grantedByManager) return true

            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ).orEmpty()
            return enabled.split(':').any { token ->
                val trimmed = token.trim()
                trimmed.isNotEmpty() && (
                    ComponentName.unflattenFromString(trimmed) == componentName ||
                        trimmed.equals(componentName.flattenToString(), ignoreCase = true) ||
                        trimmed.equals(componentName.flattenToShortString(), ignoreCase = true)
                    )
            }
        }
    }
}
