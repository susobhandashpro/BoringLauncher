package com.susobhandash.boringwidgets

import kotlin.math.roundToInt

internal enum class VolumeStream(val label: String) {
    MEDIA("Media"),
    RING("Ring")
}

internal enum class VolumeState(val label: String) {
    AUDIBLE(""),
    MUTED("Muted"),
    SILENT("Silent"),
    VIBRATE("Vibrate"),
    FIXED("Fixed")
}

internal data class VolumeReading(
    val level: Int,
    val minimum: Int,
    val maximum: Int,
    val state: VolumeState
) {
    val steps: Int get() = maximum - minimum
    val fraction: Float get() = (level - minimum).toFloat() / steps.coerceAtLeast(1)
    val percent: Int get() = (100f * fraction).roundToInt()
    val fixed: Boolean get() = state == VolumeState.FIXED

    fun levelAt(percent: Int): Int = minimum + (steps * percent / 100f).roundToInt()
}

internal data class VolumeWidgetModel(val stream: VolumeStream, val reading: VolumeReading)
