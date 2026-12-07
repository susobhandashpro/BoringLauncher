package com.susobhandash.boringlauncher.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class MinimalModelsTest {

    @Test
    fun stopwatch_monotonicElapsedAndRebootRecovery() {
        val initial = StopwatchState()
        val started = initial.toggleRun(nowElapsedRealtimeMs = 10_000L, currentBootCount = 3)
        assertTrue(started.isRunning)
        assertEquals(5_500L, started.elapsedMs(nowElapsedRealtimeMs = 15_500L, currentBootCount = 3))

        val lapped = started.recordLap(nowElapsedRealtimeMs = 18_000L, currentBootCount = 3)
        assertEquals(listOf(8_000L), lapped.lapsMs)

        val paused = lapped.toggleRun(nowElapsedRealtimeMs = 20_000L, currentBootCount = 3)
        assertFalse(paused.isRunning)
        assertEquals(10_000L, paused.elapsedMs(nowElapsedRealtimeMs = 99_000L, currentBootCount = 3))

        // Resumed then rebooted (bootCount changed and elapsedRealtime reset to 500ms)
        val resumed = paused.toggleRun(nowElapsedRealtimeMs = 25_000L, currentBootCount = 3)
        assertEquals(10_000L, resumed.elapsedMs(nowElapsedRealtimeMs = 500L, currentBootCount = 4))

        val reconciled = resumed.reconcileReboot(currentBootCount = 4)
        assertFalse(reconciled.isRunning)
        assertEquals(10_000L, reconciled.accumulatedMs)
    }

    @Test
    fun focus_monotonicDeadlineAndRebootRebaseAndExpiry() {
        val started = FocusSessionState.start(
            durationMinutes = 25,
            nowElapsedRealtimeMs = 1_000L,
            nowWallClockMs = 1_700_000_000_000L,
            currentBootCount = 7
        )
        assertTrue(started.isActive)
        assertEquals(25 * 60_000L, started.durationMs)

        // Immune to wall-clock jump within same boot
        val remSameBoot = started.remainingMs(
            nowElapsedRealtimeMs = 61_000L,
            nowWallClockMs = 1_700_999_999_999L,
            currentBootCount = 7
        )
        assertEquals(24 * 60_000L, remSameBoot)

        // Reboot occurred with 10 minutes left on wall-clock deadline
        val afterRebootWall = started.endWallClockMs - 10 * 60_000L
        val reconciled = started.reconcile(
            nowElapsedRealtimeMs = 500L,
            nowWallClockMs = afterRebootWall,
            currentBootCount = 8
        )
        assertTrue(reconciled.isActive)
        assertEquals(10 * 60_000L, reconciled.durationMs)
        assertEquals(8, reconciled.bootCount)

        // Expired after deadline
        val expired = reconciled.reconcile(
            nowElapsedRealtimeMs = 10 * 60_000L + 1_000L,
            nowWallClockMs = afterRebootWall + 11 * 60_000L,
            currentBootCount = 8
        )
        assertFalse(expired.isActive)
        assertEquals(0L, expired.remainingMs(20_000_000L, afterRebootWall + 11 * 60_000L, 8))
    }

    @Test
    fun weekStrip_respectsLocaleFirstDayAndMarksToday() {
        // Saturday, 2026-12-05
        val today = LocalDate.of(2026, 12, 5)
        val usStrip = MinimalCalendarHelper.buildWeekStrip(today, Locale.US)
        assertEquals(7, usStrip.size)
        assertEquals(LocalDate.of(2026, 11, 29), usStrip.first().date) // Sunday
        assertEquals(1, usStrip.count { it.isToday })
        assertEquals(today, usStrip.first { it.isToday }.date)

        val ukStrip = MinimalCalendarHelper.buildWeekStrip(today, Locale.UK)
        assertEquals(7, ukStrip.size)
        assertEquals(LocalDate.of(2026, 11, 30), ukStrip.first().date) // Monday
        assertEquals(today, ukStrip.first { it.isToday }.date)
    }

    @Test
    fun formatters_renderConsistentOutput() {
        assertEquals("00:15" to ".42", MinimalCalendarHelper.formatStopwatch(15_420L))
        assertEquals("1:02:03" to ".05", MinimalCalendarHelper.formatStopwatch(3_723_050L))
        assertEquals("25:00", MinimalCalendarHelper.formatCountdown(25 * 60_000L))
        assertEquals("00:01", MinimalCalendarHelper.formatCountdown(1L))
        assertEquals("2h 5m", MinimalCalendarHelper.formatUsageDuration(125 * 60_000L))
        assertEquals("<1m", MinimalCalendarHelper.formatUsageDuration(15_000L))
    }

    @Test
    fun persistenceModels_roundTripCleanly() {
        val sw = StopwatchState(
            isRunning = true,
            accumulatedMs = 12_340L,
            startedElapsedRealtimeMs = 88_000L,
            bootCount = 5,
            lapsMs = listOf(9_000L, 4_500L)
        )
        assertEquals(sw, StopwatchState.parse(sw.toJson()))

        val focus = FocusSessionState(
            isActive = true,
            durationMs = 1_500_000L,
            startedElapsedRealtimeMs = 42_000L,
            endWallClockMs = 1_700_001_500_000L,
            bootCount = 5
        )
        assertEquals(focus, FocusSessionState.parse(focus.toJson()))

        val slots = listOf("0:com.a/A", "", "0:com.b/B", "", "", "", "", "", "10:com.c/C")
        assertEquals(slots, MinimalPreferences.decodeSlots(MinimalPreferences.encodeSlots(slots)))

        val checklist = listOf(
            DailyChecklistItem(id = "t1", text = "Ship v0.5.0 | Build 8", done = true),
            DailyChecklistItem(id = "t2", text = "Review icons\nnotes", done = false),
            DailyChecklistItem(id = "t3", text = "Walk 30m", done = false),
            DailyChecklistItem(id = "t4", text = "Overflow ignored", done = false)
        )
        val decodedChecklist = MinimalChecklistCodec.decode(MinimalChecklistCodec.encode(checklist))
        assertEquals(3, decodedChecklist.size)
        assertEquals(checklist.take(3).map { it.copy(text = it.text.trim()) }, decodedChecklist)
    }
}
