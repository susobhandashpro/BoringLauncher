package com.susobhandash.boringlauncher.data.media

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.susobhandash.boringlauncher.data.notifications.ShelfNotificationTracker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MediaSessionInfo(
    val packageName: String,
    val appLabel: String,
    val isPlaying: Boolean,
    val title: String,
    val artist: String,
    val artwork: ImageBitmap? = null
)

data class MediaPlaybackSnapshot(
    val hasAccess: Boolean = false,
    val hasActiveSession: Boolean = false,
    val isPlaying: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val packageName: String? = null,
    val appLabel: String = "",
    val artwork: ImageBitmap? = null,
    val sessions: List<MediaSessionInfo> = emptyList()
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
    private var trackedControllers: List<MediaController> = emptyList()
    private val registeredCallbacks = mutableMapOf<MediaSession.Token, Pair<MediaController, MediaController.Callback>>()
    private var sessionsListenerRegistered = false

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            bindControllers(controllers.orEmpty())
        }

    fun startObserving() {
        refresh()
    }

    fun stopObserving() {
        if (sessionsListenerRegistered) {
            runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener) }
            sessionsListenerRegistered = false
        }
        detachAllControllers()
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
            bindControllers(sessions)
        }.onFailure {
            sessionsListenerRegistered = false
            detachAllControllers()
            _state.value = MediaPlaybackSnapshot(hasAccess = false)
        }
    }

    fun togglePlayPause(preferredPackage: String? = null): Boolean {
        val controller = resolveTargetController(preferredPackage) ?: return false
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

    fun skipPrevious(preferredPackage: String? = null): Boolean {
        val controller = resolveTargetController(preferredPackage) ?: return false
        return runCatching {
            controller.transportControls.skipToPrevious()
            true
        }.getOrDefault(false)
    }

    fun skipNext(preferredPackage: String? = null): Boolean {
        val controller = resolveTargetController(preferredPackage) ?: return false
        return runCatching {
            controller.transportControls.skipToNext()
            true
        }.getOrDefault(false)
    }

    fun openSessionApp(preferredPackage: String? = null): Boolean {
        val controller = resolveTargetController(preferredPackage)
        if (controller != null) {
            val intent: PendingIntent? = controller.sessionActivity
            if (intent != null) {
                val launched = runCatching {
                    intent.send()
                    true
                }.getOrDefault(false)
                if (launched) return true
            }
            val controllerPkg = controller.packageName
            if (!controllerPkg.isNullOrBlank() && launchPackage(controllerPkg)) {
                return true
            }
        }
        val fallbackPkg = preferredPackage?.takeIf { it.isNotBlank() }
            ?: _state.value.packageName?.takeIf { it.isNotBlank() }
            ?: return false
        return launchPackage(fallbackPkg)
    }

    private fun launchPackage(packageName: String): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    private fun resolveTargetController(preferredPackage: String?): MediaController? {
        val controllers = trackedControllers
        if (controllers.isEmpty()) return null
        if (!preferredPackage.isNullOrBlank()) {
            controllers.firstOrNull {
                it.packageName == preferredPackage && it.playbackState?.state == PlaybackState.STATE_PLAYING
            }?.let { return it }
            controllers.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING
            }?.let { return it }
            return controllers.firstOrNull { it.packageName == preferredPackage }
        }
        return controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull()
    }

    private fun bindControllers(sessions: List<MediaController>) {
        val bounded = sessions.take(6)
        trackedControllers = bounded
        val keepTokens = bounded.map { it.sessionToken }.toSet()
        val staleTokens = registeredCallbacks.keys.filter { it !in keepTokens }
        staleTokens.forEach { token ->
            registeredCallbacks.remove(token)?.let { (ctrl, cb) ->
                runCatching { ctrl.unregisterCallback(cb) }
            }
        }
        bounded.forEach { controller ->
            val token = controller.sessionToken
            if (token !in registeredCallbacks) {
                val cb = object : MediaController.Callback() {
                    override fun onPlaybackStateChanged(state: PlaybackState?) {
                        publishSnapshot(hasAccess = true)
                    }

                    override fun onMetadataChanged(metadata: MediaMetadata?) {
                        publishSnapshot(hasAccess = true)
                    }

                    override fun onSessionDestroyed() {
                        refresh()
                    }
                }
                runCatching {
                    controller.registerCallback(cb, mainHandler)
                    registeredCallbacks[token] = controller to cb
                }
            }
        }
        publishSnapshot(hasAccess = true)
    }

    private fun detachAllControllers() {
        trackedControllers = emptyList()
        registeredCallbacks.values.forEach { (ctrl, cb) ->
            runCatching { ctrl.unregisterCallback(cb) }
        }
        registeredCallbacks.clear()
    }

    private fun publishSnapshot(hasAccess: Boolean) {
        if (!hasAccess) {
            _state.value = MediaPlaybackSnapshot(hasAccess = false)
            return
        }
        val controllers = trackedControllers
        if (controllers.isEmpty()) {
            _state.value = MediaPlaybackSnapshot(hasAccess = true, hasActiveSession = false)
            return
        }
        val sessionInfos = controllers.map { toSessionInfo(it) }
        val preferred = sessionInfos.firstOrNull { it.isPlaying } ?: sessionInfos.first()
        _state.value = MediaPlaybackSnapshot(
            hasAccess = true,
            hasActiveSession = true,
            isPlaying = preferred.isPlaying,
            title = preferred.title,
            artist = preferred.artist,
            packageName = preferred.packageName,
            appLabel = preferred.appLabel,
            artwork = preferred.artwork,
            sessions = sessionInfos
        )
    }

    private fun toSessionInfo(controller: MediaController): MediaSessionInfo {
        val meta = controller.metadata
        val pkg = controller.packageName
        val appLabel = runCatching {
            val info = context.packageManager.getApplicationInfo(pkg, 0)
            context.packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(pkg.substringAfterLast('.'))
        val rawTitle = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: ""
        val rawArtist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: ""
        val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
        return MediaSessionInfo(
            packageName = pkg,
            appLabel = appLabel,
            isPlaying = playing,
            title = rawTitle.ifBlank { appLabel },
            artist = rawArtist.ifBlank { if (playing) "Playing · $appLabel" else "Paused · $appLabel" },
            artwork = extractArtwork(meta)
        )
    }

    private fun extractArtwork(meta: MediaMetadata?): ImageBitmap? {
        if (meta == null) return null
        val directBitmap = meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val bitmap = directBitmap ?: run {
            val uriStr = meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
                ?: meta.getString(MediaMetadata.METADATA_KEY_ART_URI)
                ?: meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)
            if (uriStr.isNullOrBlank()) null
            else runCatching {
                context.contentResolver.openInputStream(Uri.parse(uriStr))?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }.getOrNull()
        } ?: return null

        val maxSide = maxOf(bitmap.width, bitmap.height)
        val scaled = if (maxSide > 384) {
            val ratio = 384f / maxSide.toFloat()
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * ratio).toInt().coerceAtLeast(1),
                (bitmap.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        return scaled.asImageBitmap()
    }
}
