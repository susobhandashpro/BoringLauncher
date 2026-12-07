package com.susobhandash.boringlauncher.data.media

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import com.susobhandash.boringlauncher.data.notifications.ShelfNotificationTracker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MediaPlaybackSnapshot(
    val hasAccess: Boolean = false,
    val hasActiveSession: Boolean = false,
    val isPlaying: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val packageName: String? = null,
    val appLabel: String = ""
)

/**
 * Local offline MediaSession bridge using the existing NotificationListenerService access
 * to observe active playback state/metadata and trigger transport controls without extra permissions.
 */
class MediaPlaybackController(private val context: Context) {

    private val sessionManager: MediaSessionManager? =
        context.getSystemService(MediaSessionManager::class.java)
    private val listenerComponent =
        ComponentName(context, ShelfNotificationTracker::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow(MediaPlaybackSnapshot())
    val state: StateFlow<MediaPlaybackSnapshot> = _state.asStateFlow()

    @Volatile
    private var activeController: MediaController? = null
    private var sessionsListenerRegistered = false

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            publishControllerState(activeController, hasAccess = true)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            publishControllerState(activeController, hasAccess = true)
        }

        override fun onSessionDestroyed() {
            refresh()
        }
    }

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            bindController(controllers.orEmpty())
        }

    fun startObserving() {
        refresh()
    }

    fun stopObserving() {
        if (sessionsListenerRegistered) {
            runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener) }
            sessionsListenerRegistered = false
        }
        detachController()
    }

    fun refresh() {
        val granted = ShelfNotificationTracker.isPermissionGranted(context)
        val mgr = sessionManager
        if (!granted || mgr == null) {
            stopObserving()
            _state.value = MediaPlaybackSnapshot(hasAccess = false)
            return
        }
        runCatching {
            if (!sessionsListenerRegistered) {
                mgr.addOnActiveSessionsChangedListener(
                    sessionsChangedListener,
                    listenerComponent,
                    mainHandler
                )
                sessionsListenerRegistered = true
            }
            val sessions = mgr.getActiveSessions(listenerComponent).orEmpty()
            bindController(sessions)
        }.onFailure {
            sessionsListenerRegistered = false
            detachController()
            _state.value = MediaPlaybackSnapshot(hasAccess = false)
        }
    }

    fun togglePlayPause(): Boolean {
        val controller = activeController ?: return false
        val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
        runCatching {
            if (isPlaying) {
                controller.transportControls.pause()
            } else {
                controller.transportControls.play()
            }
        }.onFailure { return false }
        return true
    }

    fun skipPrevious(): Boolean {
        val controller = activeController ?: return false
        return runCatching {
            controller.transportControls.skipToPrevious()
            true
        }.getOrDefault(false)
    }

    fun skipNext(): Boolean {
        val controller = activeController ?: return false
        return runCatching {
            controller.transportControls.skipToNext()
            true
        }.getOrDefault(false)
    }

    fun openSessionApp(): Boolean {
        val controller = activeController ?: return false
        val intent: PendingIntent? = controller.sessionActivity
        if (intent != null) {
            val launched = runCatching {
                intent.send()
                true
            }.getOrDefault(false)
            if (launched) return true
        }
        val pkg = controller.packageName ?: return false
        val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        launchIntent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    private fun bindController(sessions: List<MediaController>) {
        val preferred = sessions.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: sessions.firstOrNull()

        if (activeController?.sessionToken != preferred?.sessionToken) {
            detachController()
            activeController = preferred
            preferred?.registerCallback(controllerCallback, mainHandler)
        }
        publishControllerState(preferred, hasAccess = true)
    }

    private fun detachController() {
        runCatching { activeController?.unregisterCallback(controllerCallback) }
        activeController = null
    }

    private fun publishControllerState(controller: MediaController?, hasAccess: Boolean) {
        if (!hasAccess) {
            _state.value = MediaPlaybackSnapshot(hasAccess = false)
            return
        }
        if (controller == null) {
            _state.value = MediaPlaybackSnapshot(hasAccess = true, hasActiveSession = false)
            return
        }
        val meta = controller.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: ""
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: ""
        val pkg = controller.packageName
        val appLabel = runCatching {
            val info = context.packageManager.getApplicationInfo(pkg, 0)
            context.packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(pkg.substringAfterLast('.'))
        val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING

        _state.value = MediaPlaybackSnapshot(
            hasAccess = true,
            hasActiveSession = true,
            isPlaying = playing,
            title = title.ifBlank { appLabel },
            artist = artist.ifBlank { if (playing) "Playing · $appLabel" else "Paused · $appLabel" },
            packageName = pkg,
            appLabel = appLabel
        )
    }
}
