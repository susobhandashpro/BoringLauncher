package com.susobhandash.boringwidgets

import android.content.Context
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.widget.RemoteViews
import android.widget.Toast

private const val SELECTED_STREAM = "volume_stream"

private val VolumeStream.audioStream: Int
    get() = when (this) {
        VolumeStream.MEDIA -> AudioManager.STREAM_MUSIC
        VolumeStream.RING -> AudioManager.STREAM_RING
    }

private fun AudioManager.read(stream: VolumeStream): VolumeReading {
    val minimum = getStreamMinVolume(stream.audioStream)
    val maximum = getStreamMaxVolume(stream.audioStream).coerceAtLeast(minimum)
    val level = getStreamVolume(stream.audioStream).coerceIn(minimum, maximum)
    val mode = if (stream == VolumeStream.RING) ringerMode else AudioManager.RINGER_MODE_NORMAL
    val state = when {
        isVolumeFixed || minimum == maximum -> VolumeState.FIXED
        mode == AudioManager.RINGER_MODE_VIBRATE -> VolumeState.VIBRATE
        mode == AudioManager.RINGER_MODE_SILENT -> VolumeState.SILENT
        isStreamMute(stream.audioStream) || (minimum == 0 && level == minimum) -> VolumeState.MUTED
        else -> VolumeState.AUDIBLE
    }
    return VolumeReading(level, minimum, maximum, state)
}

class DialProvider : LabProvider() {
    private fun readStream(context: Context, id: Int): VolumeStream {
        val saved = prefs(context, id).getString(SELECTED_STREAM, null)
        return VolumeStream.entries.firstOrNull { it.name == saved } ?: VolumeStream.MEDIA
    }

    override fun render(context: Context, id: Int): RemoteViews {
        val stream = readStream(context, id)
        val reading = requireNotNull(context.getSystemService(AudioManager::class.java)).read(stream)
        return widgetStyle(context, id).volume.render(context, VolumeWidgetModel(stream, reading)) { action ->
            click(context, id, action)
        }
    }

    override fun act(context: Context, id: Int, action: String) {
        val selected = VolumeStream.entries.firstOrNull { it.name == action }
        if (selected != null) {
            prefs(context, id).edit().putString(SELECTED_STREAM, selected.name).apply()
            return
        }

        val stream = readStream(context, id)
        val command = action.substringAfter(':', "")
        // A tap on the prior stream's controls can arrive after a stream change.
        if (action.substringBefore(':') != stream.name || command.isEmpty()) return
        val audio = requireNotNull(context.getSystemService(AudioManager::class.java))
        val before = audio.read(stream)
        if (before.fixed) return

        val target = when (command) {
            "lower" -> (before.level - 1).coerceAtLeast(before.minimum)
            "raise" -> (before.level + 1).coerceAtMost(before.maximum)
            else -> before.levelAt(command.toIntOrNull()?.takeIf { it in 0..100 } ?: return)
        }
        if (target == before.level && (before.state == VolumeState.AUDIBLE || target == before.minimum)) return

        try {
            audio.setStreamVolume(stream.audioStream, target, 0)
            val actual = audio.read(stream)
            if (actual.level != target || (target > before.minimum && actual.state != VolumeState.AUDIBLE)) {
                showAudioStatus(context, "Android audio policy limited the volume change.")
            }
        } catch (_: SecurityException) {
            showAudioStatus(context, "Android audio policy blocked the volume change.")
        } finally {
            audioUpdated(context)
        }
    }

    private fun showAudioStatus(context: Context, message: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context.applicationContext, message, Toast.LENGTH_SHORT).show()
        }
    }
}
