package com.susobhandash.boringwidgets

import android.app.NotificationManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.media.AudioManager
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import android.os.Handler
import android.os.Looper
import android.os.VibratorManager
import android.provider.Settings
import android.widget.RemoteViews
import android.widget.Toast

internal enum class Control(val label: String) {
    TORCH("Flashlight"),
    MEDIA_MUTE("Media mute"),
    MEDIA_DOWN("Media volume down"),
    MEDIA_UP("Media volume up"),
    RINGER("Ringer cycle"),
    RING("Ring mode"),
    VIBRATE("Vibrate mode"),
    SILENT("Silent mode"),
    DND("Do Not Disturb"),
    BRIGHTNESS_DOWN("Brightness down"),
    BRIGHTNESS_UP("Brightness up"),
    AUTO_BRIGHTNESS("Adaptive brightness"),
    EMPTY("Empty");

    val isBrightness: Boolean
        get() = this == BRIGHTNESS_DOWN || this == BRIGHTNESS_UP || this == AUTO_BRIGHTNESS

    val needsPolicyAccess: Boolean
        get() = this == SILENT || this == DND

    fun supported(context: Context): Boolean = when (this) {
        TORCH -> context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)
        VIBRATE -> context.getSystemService(VibratorManager::class.java)
            ?.defaultVibrator?.hasVibrator() != false
        AUTO_BRIGHTNESS -> context.getSystemService(SensorManager::class.java)
            ?.getDefaultSensor(Sensor.TYPE_LIGHT) != null && brightnessMode(context) != null
        else -> true
    }

    companion object {
        fun parse(value: String?): Control? = entries.firstOrNull { it.name == value }
    }
}

private val defaultControls = listOf(
    Control.TORCH, Control.MEDIA_MUTE, Control.RINGER,
    Control.EMPTY, Control.EMPTY, Control.EMPTY,
)
private const val BRIGHTNESS_STEP = 26
private const val MIN_SAFE_BRIGHTNESS = 12

class ControlsProvider : LabProvider() {
    internal fun slots(context: Context, id: Int): List<Control> {
        val state = prefs(context, id)
        return defaultControls.mapIndexed { index, default ->
            Control.parse(state.getString("slot-$index", null)) ?: default
        }
    }

    internal fun save(context: Context, id: Int, controls: List<Control>) {
        val state = prefs(context, id).edit()
        controls.forEachIndexed { index, control -> state.putString("slot-$index", control.name) }
        state.apply()
    }

    override fun render(context: Context, id: Int): RemoteViews {
        val controls = slots(context, id)
        val audio = context.getSystemService(AudioManager::class.java)
        val views = controls.map { presentation(context, audio, it) }
        val configure = PendingIntent.getActivity(
            context,
            id,
            Intent(context, ControlsActivity::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val needsBrightnessAccess = !Settings.System.canWrite(context)
        val needsDndAccess = !hasPolicyAccess(context)
        val clicks = controls.map {
            when (it) {
                Control.TORCH -> if (it.supported(context)) torchClick(context, id) else click(context, id, it.name)
                Control.EMPTY -> null
                else -> when {
                    it.isBrightness && needsBrightnessAccess -> PendingIntent.getActivity(
                        context,
                        id * 31 + 1,
                        Intent(context, ControlsActivity::class.java)
                            .setAction("brightness-access")
                            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                    )
                    it.needsPolicyAccess && needsDndAccess -> PendingIntent.getActivity(
                        context,
                        id * 31 + 2,
                        Intent(context, ControlsActivity::class.java)
                            .setAction("policy-access")
                            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                    )
                    else -> click(context, id, it.name)
                }
            }
        }

        return widgetStyle(context, id).controls.render(context, views, clicks, configure)
    }

    override fun act(context: Context, id: Int, action: String) {
        val selected = Control.parse(action) ?: return
        if (selected == Control.EMPTY || selected !in slots(context, id)) return
        if (!selected.supported(context)) {
            showFeedback(context, "${selected.label} is unavailable on this device.")
            return
        }

        val error = when {
            selected == Control.TORCH -> "Flashlight is unavailable right now."
            selected.isBrightness -> changeBrightness(context, selected)
            selected == Control.DND -> toggleDnd(context)
            else -> changeAudio(context, selected)
        }
        if (error != null) showFeedback(context, error)
    }
}

internal enum class ControlMode { READY, ACTIVE, ACCESS, UNAVAILABLE }
internal enum class AudioGlyph { MUTED, VIBRATE, SILENT }

internal data class ControlPresentation(
    val control: Control,
    val description: String,
    val mode: ControlMode,
    val audioGlyph: AudioGlyph? = null
)

private fun presentation(context: Context, audio: AudioManager?, control: Control): ControlPresentation {
    fun inactive(reason: String) = ControlPresentation(
        control, "${control.label}, $reason", ControlMode.UNAVAILABLE
    )
    fun state(description: String, active: Boolean = false, glyph: AudioGlyph? = null) =
        ControlPresentation(control, description, if (active) ControlMode.ACTIVE else ControlMode.READY, glyph)

    if (!control.supported(context)) return inactive("unavailable on this device")
    return when (control) {
        Control.TORCH -> when (torchState(context)) {
            true -> state("Flashlight on, turn off", active = true)
            false -> state("Flashlight off, turn on")
            null -> state("Toggle flashlight, current state unknown")
        }
        Control.MEDIA_MUTE -> when {
            audio == null || audio.isVolumeFixed -> inactive("fixed volume")
            audio.mediaMuted() -> state("Media muted, unmute", true, AudioGlyph.MUTED)
            else -> state("Media audible, mute")
        }
        Control.MEDIA_DOWN, Control.MEDIA_UP -> {
            if (audio == null || audio.isVolumeFixed) return inactive("fixed volume")
            val current = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
            val maximum = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            state("${control.label}, $current of $maximum")
        }
        Control.RINGER -> when (audio?.ringerMode) {
            AudioManager.RINGER_MODE_NORMAL -> state("Ringer on, change ringer mode", active = true)
            AudioManager.RINGER_MODE_VIBRATE -> state("Ringer vibrates, change ringer mode", glyph = AudioGlyph.VIBRATE)
            AudioManager.RINGER_MODE_SILENT -> state("Ringer silent, change ringer mode", glyph = AudioGlyph.SILENT)
            else -> inactive("current mode unavailable")
        }
        Control.RING -> state("Set ringer to Ring", active = audio?.ringerMode == AudioManager.RINGER_MODE_NORMAL)
        Control.VIBRATE -> state("Set ringer to Vibrate", active = audio?.ringerMode == AudioManager.RINGER_MODE_VIBRATE)
        Control.SILENT -> {
            if (!hasPolicyAccess(context)) {
                ControlPresentation(control, "${control.label}, tap to enable DND access", ControlMode.ACCESS)
            } else {
                state("Set ringer to Silent", active = audio?.ringerMode == AudioManager.RINGER_MODE_SILENT)
            }
        }
        Control.DND -> {
            if (!hasPolicyAccess(context)) {
                ControlPresentation(control, "${control.label}, tap to enable DND access", ControlMode.ACCESS)
            } else {
                val nm = context.getSystemService(NotificationManager::class.java)
                val filter = nm?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL
                val on = filter != NotificationManager.INTERRUPTION_FILTER_ALL
                state(if (on) "Do Not Disturb on, turn off" else "Do Not Disturb off, turn on", active = on)
            }
        }
        Control.AUTO_BRIGHTNESS -> {
            if (!Settings.System.canWrite(context)) return ControlPresentation(control, "${control.label}, tap to enable brightness access", ControlMode.ACCESS)
            val automatic = brightnessMode(context) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
            state(if (automatic) "Adaptive brightness on, turn off" else "Adaptive brightness off, turn on", automatic)
        }
        Control.BRIGHTNESS_DOWN, Control.BRIGHTNESS_UP -> {
            if (!Settings.System.canWrite(context)) return ControlPresentation(control, "${control.label}, tap to enable brightness access", ControlMode.ACCESS)
            if (!supportsBrightnessSteps() && brightnessMode(context) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC) {
                return inactive("switch adaptive brightness off for manual steps")
            }
            state(control.label)
        }
        Control.EMPTY -> state(control.label)
    }
}

private fun AudioManager.mediaMuted(): Boolean =
    isStreamMute(AudioManager.STREAM_MUSIC) || getStreamVolume(AudioManager.STREAM_MUSIC) == 0

private fun changeAudio(context: Context, control: Control): String? {
    val audio = context.getSystemService(AudioManager::class.java) ?: return "Audio controls are unavailable."
    val stream = AudioManager.STREAM_MUSIC
    if (control !in setOf(Control.RINGER, Control.RING, Control.VIBRATE, Control.SILENT) && audio.isVolumeFixed) {
        return "This device uses fixed volume."
    }

    return try {
        when (control) {
            Control.RINGER -> cycleRinger(context, audio)
            Control.RING -> setDirectRinger(audio, AudioManager.RINGER_MODE_NORMAL, context)
            Control.VIBRATE -> setDirectRinger(audio, AudioManager.RINGER_MODE_VIBRATE, context)
            Control.SILENT -> setDirectRinger(audio, AudioManager.RINGER_MODE_SILENT, context)
            Control.MEDIA_MUTE -> {
                val muted = audio.mediaMuted()
                audio.adjustStreamVolume(stream, if (muted) AudioManager.ADJUST_UNMUTE else AudioManager.ADJUST_MUTE, 0)
                if (muted && audio.getStreamVolume(stream) == 0) {
                    audio.adjustStreamVolume(stream, AudioManager.ADJUST_RAISE, 0)
                }
                if (audio.mediaMuted() == muted) "Android kept the current media mute state." else null
            }
            Control.MEDIA_DOWN, Control.MEDIA_UP -> {
                val direction = if (control == Control.MEDIA_UP) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
                audio.adjustStreamVolume(stream, direction, 0)
                null
            }
            else -> null
        }
    } catch (_: SecurityException) {
        if (!hasPolicyAccess(context)) "Allow Do Not Disturb access in grid settings first."
        else "Android audio policy blocked this change."
    } finally {
        audioUpdated(context)
    }
}

internal fun hasPolicyAccess(context: Context): Boolean =
    runCatching { context.getSystemService(NotificationManager::class.java)?.isNotificationPolicyAccessGranted == true }
        .getOrDefault(false)

private fun setDirectRinger(context: Context, target: Int): String? {
    val audio = context.getSystemService(AudioManager::class.java) ?: return "Audio unavailable."
    return setDirectRinger(audio, target, context)
}

private fun setDirectRinger(audio: AudioManager, target: Int, context: Context): String? {
    if (target == AudioManager.RINGER_MODE_SILENT && !hasPolicyAccess(context)) {
        return "Allow Do Not Disturb access in grid settings first."
    }
    audio.ringerMode = target
    if (target == AudioManager.RINGER_MODE_NORMAL) {
        val now = audio.getStreamVolume(AudioManager.STREAM_RING)
        val min = runCatching { audio.getStreamMinVolume(AudioManager.STREAM_RING) }.getOrDefault(0)
        if (now <= min) {
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_RING).coerceAtLeast(1)
            runCatching { audio.setStreamVolume(AudioManager.STREAM_RING, 1.coerceAtMost(max), 0) }
        }
    }
    return if (audio.ringerMode == target) null else "Android kept the current ringer mode."
}

private fun toggleDnd(context: Context): String? {
    if (!hasPolicyAccess(context)) return "Allow Do Not Disturb access in grid settings first."
    val nm = context.getSystemService(NotificationManager::class.java) ?: return "Notification manager unavailable."
    val active = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
    val next = if (active) NotificationManager.INTERRUPTION_FILTER_ALL else NotificationManager.INTERRUPTION_FILTER_PRIORITY
    return try {
        nm.setInterruptionFilter(next)
        null
    } catch (_: SecurityException) {
        "Allow Do Not Disturb access in grid settings first."
    } finally {
        refresh(context, ControlsProvider::class.java)
    }
}

private fun cycleRinger(context: Context, audio: AudioManager): String? {
    val before = audio.ringerMode
    val vibrates = context.getSystemService(VibratorManager::class.java)
        ?.defaultVibrator?.hasVibrator() == true
    val next = when (before) {
        AudioManager.RINGER_MODE_NORMAL ->
            if (vibrates) AudioManager.RINGER_MODE_VIBRATE else AudioManager.RINGER_MODE_SILENT
        AudioManager.RINGER_MODE_VIBRATE -> AudioManager.RINGER_MODE_SILENT
        else -> AudioManager.RINGER_MODE_NORMAL
    }

    try {
        audio.ringerMode = next
        if (audio.ringerMode == next) return null
    } catch (error: SecurityException) {
        if (before != AudioManager.RINGER_MODE_VIBRATE) throw error
    }

    if (before == AudioManager.RINGER_MODE_VIBRATE && audio.ringerMode == before) {
        audio.ringerMode = AudioManager.RINGER_MODE_NORMAL
        if (audio.ringerMode == AudioManager.RINGER_MODE_NORMAL) return "Android skipped silent mode."
    }
    return "Android kept the current ringer mode."
}

private fun brightnessMode(context: Context): Int? {
    val value = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, -1)
    return value.takeIf {
        it == Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL || it == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
    }
}

private fun changeBrightness(context: Context, control: Control): String? {
    val resolver = context.contentResolver
    if (!Settings.System.canWrite(context)) return "Allow brightness access in grid settings first."
    val mode = brightnessMode(context)
    return try {
        val written = if (control == Control.AUTO_BRIGHTNESS) {
            val target = if (mode == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC) {
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            } else {
                Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
            }
            Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, target)
                && brightnessMode(context) == target
        } else if (supportsBrightnessSteps()) {
            val manager = context.getSystemService(DisplayManager::class.java) ?: return "Display unavailable."
            val unit = DisplayManager.BRIGHTNESS_UNIT_PERCENTAGE
            val before = manager.getBrightness(Display.DEFAULT_DISPLAY, unit)
            if (before !in 0f..100f) return "Brightness unavailable."
            val target = if (control == Control.BRIGHTNESS_UP) minOf(before + 10f, 100f)
                else maxOf(before - 10f, minOf(before, 4f))
            if (target == before) return "Brightness limit reached."
            manager.setBrightness(Display.DEFAULT_DISPLAY, target, unit)
            true
        } else {
            if (mode == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC) {
                return "Turn off adaptive brightness to use manual steps."
            }
            val key = Settings.System.SCREEN_BRIGHTNESS
            val before = Settings.System.getInt(resolver, key, -1)
            if (before !in 0..255) return "The current brightness is unavailable."
            val target = if (control == Control.BRIGHTNESS_UP) {
                (before + BRIGHTNESS_STEP).coerceAtMost(255)
            } else {
                (before - BRIGHTNESS_STEP).coerceIn(minOf(before, MIN_SAFE_BRIGHTNESS), 255)
            }
            if (target == before) return "Brightness limit reached."
            Settings.System.putInt(resolver, key, target)
        }
        if (!written) "Android kept the current brightness settings." else null
    } catch (_: SecurityException) {
        "Android blocked access to brightness settings."
    } catch (_: IllegalArgumentException) {
        "Brightness unavailable."
    } finally {
        refresh(context, ControlsProvider::class.java)
    }
}

private fun showFeedback(context: Context, feedback: String) {
    Handler(Looper.getMainLooper()).post { Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show() }
}


private fun supportsBrightnessSteps() = Build.VERSION.SDK_INT >= 36 &&
    Build.VERSION.SDK_INT_FULL >= Build.VERSION_CODES_FULL.BAKLAVA_1
