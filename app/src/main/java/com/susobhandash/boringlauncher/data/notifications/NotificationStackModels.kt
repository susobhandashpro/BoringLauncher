package com.susobhandash.boringlauncher.data.notifications

/**
 * Full active notification item shared across Minimal Mode's Apps and Focus views.
 */
data class ActiveNotificationItem(
    val key: String,
    val packageName: String,
    val userSerial: Long,
    val appName: String,
    val title: String,
    val text: String,
    val postTimeMs: Long,
    val isOngoing: Boolean,
    val groupKey: String?,
    val isGroupSummary: Boolean,
    val hasContentIntent: Boolean
)

/**
 * Collapsed per-app stack summary with expandable child notifications ordered newest first.
 */
data class AppNotificationGroup(
    val packageName: String,
    val userSerial: Long,
    val appName: String,
    val notifications: List<ActiveNotificationItem>
) {
    val groupId: String get() = "$userSerial:$packageName"
    val count: Int get() = notifications.size
    val latestPostTimeMs: Long get() = notifications.firstOrNull()?.postTimeMs ?: 0L
    val latestHeadline: String
        get() = notifications.firstOrNull()?.let { first ->
            if (first.text.isNotBlank() && first.title != first.appName) {
                "${first.title}: ${first.text}"
            } else {
                first.text.ifBlank { first.title }
            }
        }.orEmpty()
}

/**
 * Pure deduplication and grouping logic for active status-bar notifications.
 */
object NotificationStackHelper {
    fun deduplicateAndSort(items: List<ActiveNotificationItem>): List<ActiveNotificationItem> {
        if (items.isEmpty()) return emptyList()
        val uniqueByKey = LinkedHashMap<String, ActiveNotificationItem>()
        for (item in items.sortedByDescending { it.postTimeMs }) {
            if (!uniqueByKey.containsKey(item.key)) {
                uniqueByKey[item.key] = item
            }
        }
        val childGroupKeys = uniqueByKey.values
            .asSequence()
            .filter { !it.isGroupSummary && !it.groupKey.isNullOrBlank() }
            .mapNotNull { it.groupKey }
            .toSet()

        return uniqueByKey.values
            .asSequence()
            .filter { item ->
                !(item.isGroupSummary && !item.groupKey.isNullOrBlank() && item.groupKey in childGroupKeys)
            }
            .sortedByDescending { it.postTimeMs }
            .toList()
    }

    fun groupByApp(items: List<ActiveNotificationItem>): List<AppNotificationGroup> {
        if (items.isEmpty()) return emptyList()
        val deduped = deduplicateAndSort(items)
        return deduped
            .groupBy { it.userSerial to it.packageName }
            .map { (key, list) ->
                val sorted = list.sortedByDescending { it.postTimeMs }
                AppNotificationGroup(
                    packageName = key.second,
                    userSerial = key.first,
                    appName = sorted.first().appName,
                    notifications = sorted
                )
            }
            .sortedByDescending { it.latestPostTimeMs }
    }
}
