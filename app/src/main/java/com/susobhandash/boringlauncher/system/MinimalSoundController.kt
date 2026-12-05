package com.susobhandash.boringlauncher.system

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.VibratorManager
import android.provider.Settings
import com.susobhandash.boringlauncher.core.model.MinimalRingerMode
import com.susobhandash.boringlauncher.core.model.VolumeStreamTarget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MinimalSoundSnapshot(
    val mediaVolume: Int = 0,
    val mediaMin: Int = 0,
    val mediaMax: Int = 15,
    val mediaMuted: Boolean = false,
    val ringVolume: Int = 0,
    val ringMin: Int = 0,
    val ringMax: Int = 7,
    val ringMuted: Boolean = false,
    val ringerMode: MinimalRingerMode = MinimalRingerMode.RING,
    val hasVibrator: Boolean = true,
    val hasPolicyAccess: Boolean = false,
    val statusMessage: String? = null,
    val requiresPolicyAccessForAction: Boolean = false
) {
    fun currentVolume(stream: VolumeStreamTarget): Int = when (stream) {
        VolumeStreamTarget.MEDIA -> mediaVolume
        VolumeStreamTarget.RING -> ringVolume
    }

    fun minVolume(stream: VolumeStreamTarget): Int = when (stream) {
        VolumeStreamTarget.MEDIA -> mediaMin
        VolumeStreamTarget.RING -> ringMin
    }

    fun maxVolume(stream: VolumeStreamTarget): Int = when (stream) {
        VolumeStreamTarget.MEDIA -> mediaMax.coerceAtLeast(1)
        VolumeStreamTarget.RING -> ringMax.coerceAtLeast(1)
    }

    fun isMuted(stream: VolumeStreamTarget): Boolean = when (stream) {
        VolumeStreamTarget.MEDIA -> mediaMuted || mediaVolume <= mediaMin
        VolumeStreamTarget.RING -> ringMuted || ringerMode != MinimalRingerMode.RING || ringVolume <= 0
    }
}

/**
 * AudioManager-backed controller for Minimal Mode's volume dial and Ring/Vibrate/Silent sync.
 * Mirrors hardware key & external state changes and surfaces policy/permission boundaries honestly.
 */
class MinimalSoundController(private val context: Context) {

    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val notificationManager = context.getSystemService(NotificationManager::class.java)
    private val vibratorManager = context.getSystemService(VibratorManager::class.java)

    private val _snapshot = MutableStateFlow(readSnapshot())
    val snapshot: StateFlow<MinimalSoundSnapshot> = _snapshot.asStateFlow()

    private var registered = false

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            refresh(clearMessage = false)
        }
    }

    fun startObserving() {
        if (!registered) {
            val filter = IntentFilter().apply {
                addAction("android.media.VOLUME_CHANGED_ACTION")
                addAction("android.media.STREAM_MUTE_CHANGED_ACTION")
                addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
                addAction("android.media.INTERNAL_RINGER_MODE_CHANGED_ACTION")
                addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
                addAction(NotificationManager.ACTION_NOTIFICATION_POLICY_ACCESS_GRANTED_CHANGED)
            }
            runCatching {
                context.registerReceiver(systemReceiver, filter, Context.RECEIVER_EXPORTED)
                registered = true
            }
        }
        refresh(clearMessage = false)
    }

    fun stopObserving() {
        if (registered) {
            runCatching { context.unregisterReceiver(systemReceiver) }
            registered = false
        }
    }

    fun refresh(clearMessage: Boolean = true) {
        val current = _snapshot.value
        _snapshot.value = readSnapshot(
            statusMessage = if (clearMessage) null else current.statusMessage,
            requiresPolicyAccess = if (clearMessage) false else current.requiresPolicyAccessForAction
        )
    }

    fun setStreamVolume(stream: VolumeStreamTarget, targetLevel: Int) {
        val am = audioManager ?: return
        val androidStream = stream.toAndroidStream()
        val min = runCatching { am.getStreamMinVolume(androidStream) }.getOrDefault(0)
        val max = am.getStreamMaxVolume(androidStream).coerceAtLeast(1)
        val clamped = targetLevel.coerceIn(min, max)

        try {
            am.setStreamVolume(androidStream, clamped, 0)
            if (stream == VolumeStreamTarget.RING && clamped > 0 && am.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
                runCatching { am.ringerMode = AudioManager.RINGER_MODE_NORMAL }
            }
            _snapshot.value = readSnapshot()
        } catch (_: SecurityException) {
            val policyGranted = notificationManager?.isNotificationPolicyAccessGranted == true
            _snapshot.value = readSnapshot(
                statusMessage = if (!policyGranted) {
                    "Changing Ring across Silent/DND requires Notification Policy Access."
                } else {
                    "System audio policy prevented this volume change."
                },
                requiresPolicyAccess = !policyGranted
            )
        } catch (_: Exception) {
            _snapshot.value = readSnapshot(
                statusMessage = "Could not update system volume."
            )
        }
    }

    fun adjustStreamBy(stream: VolumeStreamTarget, delta: Int) {
        val current = _snapshot.value.currentVolume(stream)
        setStreamVolume(stream, current + delta)
    }

    fun setRingerMode(mode: MinimalRingerMode) {
        val am = audioManager ?: return
        val hasVibrator = hasHardwareVibrator()
        if (mode == MinimalRingerMode.VIBRATE && !hasVibrator) {
            _snapshot.value = readSnapshot(
                statusMessage = "This device has no vibration hardware."
            )
            return
        }
        val targetAndroidMode = when (mode) {
            MinimalRingerMode.RING -> AudioManager.RINGER_MODE_NORMAL
            MinimalRingerMode.VIBRATE -> AudioManager.RINGER_MODE_VIBRATE
            MinimalRingerMode.SILENT -> AudioManager.RINGER_MODE_SILENT
        }
        val policyGranted = notificationManager?.isNotificationPolicyAccessGranted == true

        try {
            am.ringerMode = targetAndroidMode
            if (mode == MinimalRingerMode.RING) {
                val ringNow = am.getStreamVolume(AudioManager.STREAM_RING)
                val ringMin = runCatching { am.getStreamMinVolume(AudioManager.STREAM_RING) }.getOrDefault(0)
                if (ringNow <= ringMin) {
                    val max = am.getStreamMaxVolume(AudioManager.STREAM_RING).coerceAtLeast(1)
                    runCatching { am.setStreamVolume(AudioManager.STREAM_RING, 1.coerceAtMost(max), 0) }
                }
            }
            val actual = readSnapshot()
            if (actual.ringerMode != mode) {
                _snapshot.value = actual.copy(
                    statusMessage = if (!policyGranted && (mode == MinimalRingerMode.SILENT || actual.ringerMode == MinimalRingerMode.SILENT)) {
                        "Grant Notification Policy Access to switch into or out of Silent."
                    } else {
                        "System restricted changing to ${mode.label}."
                    },
                    requiresPolicyAccessForAction = !policyGranted
                )
            } else {
                _snapshot.value = actual
            }
        } catch (_: SecurityException) {
            _snapshot.value = readSnapshot(
                statusMessage = "Grant Notification Policy Access to toggle ${mode.label} without altering system DND rules.",
                requiresPolicyAccess = !policyGranted
            )
        }
    }

    fun openPolicyAccessSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    private fun hasHardwareVibrator(): Boolean {
        return runCatching {
            vibratorManager?.defaultVibrator?.hasVibrator() == true
        }.getOrDefault(true)
    }

    private fun readSnapshot(
        statusMessage: String? = null,
        requiresPolicyAccess: Boolean = false
    ): MinimalSoundSnapshot {
        val am = audioManager ?: return MinimalSoundSnapshot(statusMessage = "Audio service unavailable")
        val mediaMin = runCatching { am.getStreamMinVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(0)
        val mediaMax = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val mediaVol = am.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(mediaMin, mediaMax)
        val mediaMuted = am.isStreamMute(AudioManager.STREAM_MUSIC)

        val ringMin = runCatching { am.getStreamMinVolume(AudioManager.STREAM_RING) }.getOrDefault(0)
        val ringMax = am.getStreamMaxVolume(AudioManager.STREAM_RING).coerceAtLeast(1)
        val ringVol = am.getStreamVolume(AudioManager.STREAM_RING).coerceIn(ringMin, ringMax)
        val ringMuted = am.isStreamMute(AudioManager.STREAM_RING)

        val ringerMode = when (am.ringerMode) {
            AudioManager.RINGER_MODE_VIBRATE -> MinimalRingerMode.VIBRATE
            AudioManager.RINGER_MODE_SILENT -> MinimalRingerMode.SILENT
            else -> MinimalRingerMode.RING
        }
        val policyAccess = runCatching {
            notificationManager?.isNotificationPolicyAccessGranted == true
        }.getOrDefault(false)

        return MinimalSoundSnapshot(
            mediaVolume = mediaVol,
            mediaMin = mediaMin,
            mediaMax = mediaMax,
            mediaMuted = mediaMuted,
            ringVolume = ringVol,
            ringMin = ringMin,
            ringMax = ringMax,
            ringMuted = ringMuted,
            ringerMode = ringerMode,
            hasVibrator = hasHardwareVibrator(),
            hasPolicyAccess = policyAccess,
            statusMessage = statusMessage,
            requiresPolicyAccessForAction = requiresPolicyAccess
        )
    }

    private fun VolumeStreamTarget.toAndroidStream(): Int = when (this) {
        VolumeStreamTarget.MEDIA -> AudioManager.STREAM_MUSIC
        VolumeStreamTarget.RING -> AudioManager.STREAM_RING
    }
}
