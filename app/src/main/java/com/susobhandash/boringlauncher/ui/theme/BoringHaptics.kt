package com.susobhandash.boringlauncher.ui.theme

import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import java.util.WeakHashMap

/** Native semantic feedback. Never override Android's haptic settings.
 * The window-wide guard coalesces nested handlers even when they own separate helper instances.
 */
class BoringHaptics(private val view: View, private val reducedEffects: Boolean = false) {
    private fun emit(kind: Int, ornamental: Boolean = false) {
        if (ornamental && reducedEffects) return
        val now = SystemClock.uptimeMillis()
        synchronized(lastFeedback) {
            if (now - (lastFeedback[view] ?: -100L) < 40L) return
            lastFeedback[view] = now
        }
        runCatching { view.performHapticFeedback(kind) }
    }
    fun tick() = emit(HapticFeedbackConstants.CLOCK_TICK, ornamental = true)
    fun segmentTick() = emit(HapticFeedbackConstants.SEGMENT_TICK, ornamental = true)
    fun dragTick() = emit(HapticFeedbackConstants.SEGMENT_FREQUENT_TICK, ornamental = true)
    fun tap() = emit(HapticFeedbackConstants.CONTEXT_CLICK)
    fun confirm() = emit(HapticFeedbackConstants.CONFIRM)
    fun reject() = emit(HapticFeedbackConstants.REJECT)
    fun dragStart() = emit(HapticFeedbackConstants.GESTURE_START)
    fun longPress() = emit(HapticFeedbackConstants.LONG_PRESS)
    private companion object { val lastFeedback = WeakHashMap<View, Long>() }
}

@Composable
fun rememberBoringHaptics(): BoringHaptics {
    val view = LocalView.current
    val reducedEffects = BoringThemeTokens.reducedEffects
    return remember(view, reducedEffects) { BoringHaptics(view, reducedEffects) }
}
