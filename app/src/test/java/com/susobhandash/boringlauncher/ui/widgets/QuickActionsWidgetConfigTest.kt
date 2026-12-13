package com.susobhandash.boringlauncher.ui.widgets

import com.susobhandash.utilities.capsule.ActivityCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickActionsWidgetConfigTest {

    @Test
    fun parseAndRoundTrip_preservesSelectedActionsAndTransparency() {
        val original = QuickActionsWidgetConfig(
            actions = listOf(
                QuickActionItem.ACCESSIBILITY,
                QuickActionItem.MINIMAL_MODE,
                QuickActionItem.SETTINGS,
                QuickActionItem.LOCK
            ),
            transparentBackground = true
        )
        val parsed = QuickActionsWidgetConfig.parse(original.toJson())
        assertEquals(original, parsed)
    }

    @Test
    fun parse_deduplicatesClampsToFourAndFallsBackToDefaultsWhenEmpty() {
        val rawOver = """{"actions":["TORCH","TORCH","SETTINGS","LOCK","ACCESSIBILITY","MINIMAL_MODE"],"transparentBg":false}"""
        val clamped = QuickActionsWidgetConfig.parse(rawOver)
        assertEquals(
            listOf(
                QuickActionItem.TORCH,
                QuickActionItem.SETTINGS,
                QuickActionItem.LOCK,
                QuickActionItem.ACCESSIBILITY
            ),
            clamped.actions
        )
        assertFalse(clamped.transparentBackground)

        val empty = QuickActionsWidgetConfig.parse("""{"actions":[]}""")
        assertEquals(QuickActionsWidgetConfig.DEFAULT_ACTIONS, empty.actions)

        val malformed = QuickActionsWidgetConfig.parse("{bad")
        assertEquals(QuickActionsWidgetConfig(), malformed)
    }

    @Test
    fun activityCard_preservesRecordingAndTimerKinds() {
        val recorder = ActivityCard(
            id = "rec_1",
            label = "Recorder",
            title = "Recording",
            detail = "",
            activity = "recording",
            pkg = "com.google.android.apps.recorder"
        )
        assertEquals("recording", recorder.kind)
        assertTrue(recorder.pkg.isNotBlank())

        val timer = ActivityCard(
            id = "stopwatch",
            label = "Stopwatch",
            title = "00:12",
            detail = "Stopwatch"
        )
        assertEquals("timer", timer.kind)
    }
}
