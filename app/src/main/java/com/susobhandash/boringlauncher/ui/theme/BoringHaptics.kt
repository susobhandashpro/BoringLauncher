package com.susobhandash.boringlauncher.ui.theme

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/**
 * Lightweight, restraint-focused haptic engine wired to native Android tactile constants.
 */
@Immutable
class BoringHaptics(private val view: View) {
    fun tick() {
        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
    }

    fun segmentTick() {
        runCatching { view.performHapticFeedback(HapticFeedbackConstants.SEGMENT_TICK) }
    }

    fun dragTick() {
        runCatching { view.performHapticFeedback(HapticFeedbackConstants.SEGMENT_FREQUENT_TICK) }
    }

    fun tap() {
        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK) }
    }

    fun confirm() {
        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CONFIRM) }
    }

    fun dragStart() {
        runCatching { view.performHapticFeedback(HapticFeedbackConstants.GESTURE_START) }
    }

    fun longPress() {
        runCatching { view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }
    }
}

@Composable
fun rememberBoringHaptics(): BoringHaptics {
    val view = LocalView.current
    return remember(view) { BoringHaptics(view) }
}
