package com.susobhandash.boringlauncher.data.usage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

    @Test
    fun aggregateToday_doesNotBackBillStalePauseAfterSleepOrOtherApps() {
        val start = 1_000_000L
        val eightHoursLater = start + 8L * 60L * 60L * 1000L
        val now = eightHoursLater + 120_000L
        val events = listOf(
            // Phone went to sleep before today's stale pause
            RawUsageEvent("android", null, UsageStatsAggregator.TYPE_SCREEN_NON_INTERACTIVE, start - 60_000L),
            RawUsageEvent("android", null, UsageStatsAggregator.TYPE_KEYGUARD_SHOWN, start - 60_000L),
            RawUsageEvent("android", null, UsageStatsAggregator.TYPE_SCREEN_INTERACTIVE, eightHoursLater - 30_000L),
            RawUsageEvent("android", null, UsageStatsAggregator.TYPE_KEYGUARD_HIDDEN, eightHoursLater - 29_000L),
            // User opened another app briefly, then a background activity from yesterday paused
            RawUsageEvent("com.app.fresh", "Main", UsageStatsAggregator.TYPE_RESUMED, eightHoursLater - 10_000L),
            RawUsageEvent("com.app.fresh", "Main", UsageStatsAggregator.TYPE_PAUSED, eightHoursLater - 2_000L),
            RawUsageEvent("com.stale.news", "HomeActivity", UsageStatsAggregator.TYPE_PAUSED, eightHoursLater)
        )

        val result = UsageStatsAggregator.aggregateToday(
            events = events,
            startOfTodayMs = start,
            nowMs = now
        )

        assertEquals(8_000L, result["com.app.fresh"])
        assertFalse("Stale unseen pause must not credit 8h from midnight", result.containsKey("com.stale.news"))
    }

    @Test
    fun foregroundPackageTracker_ignoresGateAndTransientPackagesAndOrdersTransitions() {
        val ownPkg = "com.susobhandash.boringlauncher"
        val gateCls = "com.susobhandash.boringlauncher.AppLockGateActivity"
        val transients = setOf("com.android.systemui", "com.google.android.inputmethod.latin")

        val batch1 = listOf(
            RawUsageEvent("com.limited.app", "Main", UsageStatsAggregator.TYPE_RESUMED, 1_000L),
            // Gate overlay should NOT emit LauncherResumed or overwrite currentPackage
            RawUsageEvent(ownPkg, gateCls, UsageStatsAggregator.TYPE_RESUMED, 1_500L),
            // Transient SystemUI / IME should NOT clear bypass or change currentPackage
            RawUsageEvent("com.android.systemui", "Shade", UsageStatsAggregator.TYPE_RESUMED, 2_000L),
            RawUsageEvent("com.google.android.inputmethod.latin", "Ime", UsageStatsAggregator.TYPE_RESUMED, 2_200L)
        )
        val res1 = ForegroundPackageTracker.step(
            events = batch1,
            ownPackageName = ownPkg,
            gateActivityClassName = gateCls,
            transientSystemPackages = transients
        )
        assertEquals("com.limited.app", res1.state.currentPackage)
        assertEquals(listOf(ForegroundTransition.AppForegrounded("com.limited.app")), res1.transitions)
        assertEquals(2_200L, res1.state.lastEventTimestampMs)

        val batch2 = listOf(
            // Old event at 2_000L should be ignored by incremental cursor
            RawUsageEvent("com.stale.app", "Main", UsageStatsAggregator.TYPE_RESUMED, 2_000L),
            RawUsageEvent(ownPkg, "com.susobhandash.boringlauncher.MainActivity", UsageStatsAggregator.TYPE_RESUMED, 3_000L),
            RawUsageEvent("com.limited.app", "Main", UsageStatsAggregator.TYPE_RESUMED, 3_500L),
            RawUsageEvent("android", null, UsageStatsAggregator.TYPE_KEYGUARD_SHOWN, 4_000L)
        )
        val res2 = ForegroundPackageTracker.step(
            events = batch2,
            ownPackageName = ownPkg,
            gateActivityClassName = gateCls,
            transientSystemPackages = transients,
            previousState = res1.state
        )
        assertEquals("com.limited.app", res2.state.currentPackage)
        assertTrue(res2.state.isKeyguardShowing)
        assertEquals(
            listOf(
                ForegroundTransition.LauncherResumed,
                ForegroundTransition.AppForegrounded("com.limited.app")
            ),
            res2.transitions
        )
    }
}
