package com.susobhandash.boringlauncher.data.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class NotificationStackHelperTest {

    private fun item(
        key: String,
        pkg: String = "com.chat.app",
        appName: String = "Chat",
        title: String = "Message",
        text: String = "Hello",
        postTime: Long = 1000L,
        ongoing: Boolean = false,
        groupKey: String? = null,
        summary: Boolean = false
    ) = ActiveNotificationItem(
        key = key,
        packageName = pkg,
        userSerial = 0L,
        appName = appName,
        title = title,
        text = text,
        postTimeMs = postTime,
        isOngoing = ongoing,
        groupKey = groupKey,
        isGroupSummary = summary,
        hasContentIntent = true
    )

    @Test
    fun deduplicate_suppressesGroupSummaryOnlyWhenChildrenExist() {
        val list = listOf(
            item(key = "sum1", postTime = 5000L, groupKey = "g1", summary = true),
            item(key = "c1", postTime = 4000L, groupKey = "g1", summary = false),
            item(key = "c2", postTime = 3000L, groupKey = "g1", summary = false),
            // Summary with no children must be kept
            item(key = "sum2", pkg = "com.mail.app", appName = "Mail", postTime = 6000L, groupKey = "g2", summary = true)
        )

        val result = NotificationStackHelper.deduplicateAndSort(list)
        assertEquals(listOf("sum2", "c1", "c2"), result.map { it.key })
        assertFalse(result.any { it.key == "sum1" })
    }

    @Test
    fun groupByApp_keepsAllItemsWithoutSixItemCapAndOrdersNewestFirst() {
        val items = (1..10).map { i ->
            item(
                key = "k$i",
                pkg = if (i <= 7) "com.one" else "com.two",
                appName = if (i <= 7) "App One" else "App Two",
                postTime = i * 1000L
            )
        }
        val groups = NotificationStackHelper.groupByApp(items)
        assertEquals(2, groups.size)
        assertEquals("com.two", groups[0].packageName)
        assertEquals(3, groups[0].count)
        assertEquals("com.one", groups[1].packageName)
        assertEquals(7, groups[1].count)
        assertEquals(7000L, groups[1].notifications.first().postTimeMs)
    }
}
