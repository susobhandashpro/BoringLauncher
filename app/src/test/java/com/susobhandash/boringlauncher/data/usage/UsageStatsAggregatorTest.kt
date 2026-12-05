package com.susobhandash.boringlauncher.data.usage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class UsageStatsAggregatorTest {

    @Test
    fun aggregateToday_handlesPairsMidnightCrossAndExclusions() {
        val start = 100_000L
        val now = 200_000L
        val events = listOf(
            // App A was already foreground across midnight and paused at +10_000
            RawUsageEvent("com.app.a", "Main", UsageStatsAggregator.TYPE_PAUSED, start + 10_000L),
            // App B ran from +20_000 to +55_000 (35_000ms) and is still open from +90_000 to now (10_000ms) -> 45_000ms
            RawUsageEvent("com.app.b", "Main", UsageStatsAggregator.TYPE_RESUMED, start + 20_000L),
            RawUsageEvent("com.app.b", "Main", UsageStatsAggregator.TYPE_PAUSED, start + 55_000L),
            RawUsageEvent("com.app.b", "Main", UsageStatsAggregator.TYPE_RESUMED, start + 90_000L),
            // Launcher should be excluded
            RawUsageEvent("com.launcher", "Home", UsageStatsAggregator.TYPE_RESUMED, start + 55_000L),
            RawUsageEvent("com.launcher", "Home", UsageStatsAggregator.TYPE_PAUSED, start + 89_000L)
        )

        val result = UsageStatsAggregator.aggregateToday(
            events = events,
            startOfTodayMs = start,
            nowMs = now,
            excludedPackages = setOf("com.launcher")
        )

        assertEquals(10_000L, result["com.app.a"])
        assertEquals(45_000L, result["com.app.b"])
        assertFalse(result.containsKey("com.launcher"))
    }
}
