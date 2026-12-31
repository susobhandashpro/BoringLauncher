package com.susobhandash.boringwidgets

import android.app.NotificationManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.widget.RemoteViews

fun Context.mediaAllowed() = getSystemService(NotificationManager::class.java)
    .isNotificationListenerAccessGranted(ComponentName(this, SessionListener::class.java))

private fun MediaController.isActivelyPlaying(): Boolean {
    val state = playbackState?.state
    return state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
}

private fun MediaController.isLiveMediaCandidate(): Boolean {
    if (packageName == "com.android.server.telecom") return false
    val state = playbackState?.state ?: return false
    if (state == PlaybackState.STATE_NONE) return false
    if (state == PlaybackState.STATE_STOPPED && metadata == null) return false
    return true
}

internal fun selectedMediaController(
    provider: LabProvider,
    context: Context,
    id: Int,
    list: List<MediaController>
): MediaController? {
    val settings = provider.prefs(context, id)
    val preferred = settings.getString(MEDIA_SESSION_PACKAGE, null)?.takeIf { it.isNotBlank() }
    val defaultApp = settings.getString(MEDIA_DEFAULT_PACKAGE, null)?.takeIf { it.isNotBlank() }

    if (preferred != null) {
        return list.firstOrNull { it.packageName == preferred && (it.isActivelyPlaying() || it.isLiveMediaCandidate()) }
            ?: list.firstOrNull { it.isActivelyPlaying() }
    }

    // Match BoringLauncher resolveDisplayedMediaState:
    // 1. Any genuinely playing session (preferring user's linked app if playing)
    val playing = if (defaultApp != null) {
        list.firstOrNull { it.packageName == defaultApp && it.isActivelyPlaying() }
            ?: list.firstOrNull { it.isActivelyPlaying() }
    } else {
        list.firstOrNull { it.isActivelyPlaying() }
    }
    if (playing != null) return playing

    // 2. If user linked a specific player (e.g. Spotify), show ONLY that app when paused or idle —
    // never let an unrelated idle ghost session (e.g. equalizer with state=null) hijack it.
    if (defaultApp != null) {
        return list.firstOrNull { it.packageName == defaultApp && it.isLiveMediaCandidate() }
    }

    // 3. Otherwise (Auto mode with no linked app), fall back only to real non-ghost paused sessions
    return list.firstOrNull { it.isLiveMediaCandidate() }
}

// The system binds only after explicit authorization. No notification content is read or saved.
class SessionListener : NotificationListenerService() {
    private val manager by lazy { getSystemService(MediaSessionManager::class.java) }
    private val widgetManager by lazy { AppWidgetManager.getInstance(this) }
    private val powerManager by lazy { getSystemService(PowerManager::class.java) }
    private val main = Handler(Looper.getMainLooper())
    private val publish = Runnable {
        refresh(this, MediaProvider::class.java)
        syncProgressTicker()
    }
    private val progressTick = object : Runnable {
        override fun run() {
            val shouldContinue = updateLiveProgress()
            if (shouldContinue) {
                main.postDelayed(this, 1000L)
            }
        }
    }
    private var screenReceiverRegistered = false
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    main.removeCallbacks(progressTick)
                    DigitalClockScheduler.cancel(this@SessionListener)
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    refresh(this@SessionListener, MediaProvider::class.java)
                    syncProgressTicker()
                    refresh(this@SessionListener, DigitalProvider::class.java)
                    DigitalClockScheduler.syncSchedule(this@SessionListener)
                }
                Intent.ACTION_TIME_TICK,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED -> {
                    if (powerManager?.isInteractive != false) {
                        refresh(this@SessionListener, DigitalProvider::class.java)
                    }
                }
            }
        }
    }

    private var controllers = emptyList<MediaController>()
    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = schedule()
        override fun onPlaybackStateChanged(state: PlaybackState?) = schedule()
        override fun onSessionDestroyed() = schedule()
    }

    private fun schedule() {
        if (!main.hasCallbacks(publish)) main.postDelayed(publish, 250)
    }

    private val changed = MediaSessionManager.OnActiveSessionsChangedListener { bind(it.orEmpty()) }

    private fun bind(sessions: List<MediaController>) {
        controllers.forEach { it.unregisterCallback(callback) }
        controllers = sessions
        controllers.forEach { it.registerCallback(callback, main) }
        schedule()
    }

    private fun syncProgressTicker() {
        main.removeCallbacks(progressTick)
        if (powerManager?.isInteractive != true) return
        val ids = widgetManager.getAppWidgetIds(ComponentName(this, MediaProvider::class.java))
        if (ids.isEmpty()) return
        val hasPlayingWithDuration = controllers.any { c ->
            val state = c.playbackState
            val duration = c.metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
            state?.state == PlaybackState.STATE_PLAYING && duration in 1L..43_200_000L
        }
        if (hasPlayingWithDuration) {
            main.postDelayed(progressTick, 1000L)
        }
    }

    private fun updateLiveProgress(): Boolean {
        if (powerManager?.isInteractive != true) return false
        val ids = widgetManager.getAppWidgetIds(ComponentName(this, MediaProvider::class.java))
        if (ids.isEmpty()) return false
        val provider = MediaProvider()
        val now = SystemClock.elapsedRealtime()
        var anyActive = false
        ids.forEach { id ->
            val player = selectedMediaController(provider, this, id, controllers) ?: return@forEach
            val state = player.playbackState ?: return@forEach
            val duration = player.metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
            val timing = MediaProgressCalculator.compute(
                stateCode = state.state,
                reportedPositionMs = state.position,
                lastPositionUpdateTimeMs = state.lastPositionUpdateTime,
                playbackSpeed = state.playbackSpeed,
                durationMs = duration,
                nowElapsedRealtimeMs = now
            ) ?: return@forEach

            if (!timing.isPlaying) return@forEach
            val partial = provider.widgetStyle(this, id).player.renderTimingOnly(this, timing)
            runCatching { widgetManager.partiallyUpdateAppWidget(id, partial) }
            if (timing.positionMs < timing.durationMs) {
                anyActive = true
            }
        }
        return anyActive
    }

    override fun onListenerConnected() {
        val component = ComponentName(this, SessionListener::class.java)
        if (!screenReceiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(Intent.ACTION_TIME_TICK)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            }
            runCatching {
                registerReceiver(screenReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
                screenReceiverRegistered = true
            }
        }
        try {
            manager.removeOnActiveSessionsChangedListener(changed)
            manager.addOnActiveSessionsChangedListener(changed, component, main)
            bind(manager.getActiveSessions(component))
        } catch (_: SecurityException) {
            bind(emptyList())
        }
    }

    override fun onListenerDisconnected() {
        main.removeCallbacks(progressTick)
        if (screenReceiverRegistered) {
            runCatching { unregisterReceiver(screenReceiver) }
            screenReceiverRegistered = false
        }
        manager.removeOnActiveSessionsChangedListener(changed)
        bind(emptyList())
        main.removeCallbacks(publish)
        publish.run()
    }
}

class MediaProvider : LabProvider() {
    override fun act(context: Context, id: Int, action: String) {
        val player = selectedMediaController(this, context, id, activeMediaSessions(context)) ?: return
        if (action.substringAfter(':') != player.packageName) return
        val controls = player.transportControls
        when (action.substringBefore(':')) {
            "previous" -> controls.skipToPrevious()
            "next" -> controls.skipToNext()
            "play" -> controls.play()
            "pause" -> controls.pause()
        }
    }

    private fun extractArtwork(context: Context, meta: MediaMetadata?): Bitmap? {
        if (meta == null) return null
        val direct = meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            ?: meta.description.iconBitmap
        if (direct != null && !direct.isRecycled) return direct
        val uriStr = meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
            ?: meta.getString(MediaMetadata.METADATA_KEY_ART_URI)
            ?: meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)
            ?: return null
        return runCatching {
            context.contentResolver.openInputStream(Uri.parse(uriStr))?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }.getOrNull()
    }

    override fun render(context: Context, id: Int): RemoteViews {
        val allowed = context.mediaAllowed()
        val list = if (allowed) activeMediaSessions(context) else emptyList()
        val player = selectedMediaController(this, context, id, list)
        val defaultPkg = prefs(context, id).getString(MEDIA_DEFAULT_PACKAGE, null)?.takeIf { it.isNotBlank() }
        val defaultLabel = mediaDefaultLabel(context, id)
        val openLabel = defaultLabel?.let { "Open $it" } ?: "Choose a media app"
        val targetPkg = player?.packageName ?: defaultPkg
        val directLaunchIntent = targetPkg?.let { pkg ->
            context.packageManager.getLaunchIntentForPackage(pkg)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
        }
        val open = when {
            directLaunchIntent != null -> PendingIntent.getActivity(
                context,
                id * 13 + 7,
                directLaunchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            player?.sessionActivity != null -> player.sessionActivity!!
            else -> PendingIntent.getActivity(
                context,
                id,
                mediaPicker(context, id).setAction(MEDIA_OPEN).apply {
                    if (targetPkg != null) putExtra(EXTRA_MEDIA_TARGET_PACKAGE, targetPkg)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
        val renderer = widgetStyle(context, id).player
        if (player == null) {
            val idleArt = defaultPkg?.let { pkg ->
                runCatching { drawableToWidgetBitmap(context.packageManager.getApplicationIcon(pkg), 128) }.getOrNull()
            }
            val model = PlayerModel(openLabel, if (allowed) PlayerStatus.Idle else PlayerStatus.AccessRequired)
            val rv = renderer.render(context, model, PlayerActions(open))
            if (idleArt != null && !idleArt.isRecycled) {
                rv.setImageViewBitmap(R.id.art, idleArt)
            }
            return rv
        }

        val meta = player.metadata
        val state = player.playbackState
        val playing = state?.state == PlaybackState.STATE_PLAYING
        val actions = state?.actions ?: 0L
        val source = player.packageName
        val sourceLabel = mediaAppLabel(context, source) ?: source.substringAfterLast('.')
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: meta?.description?.title?.toString()
        val cleanTitle = title?.take(160)?.takeIf { it.isNotBlank() } ?: sourceLabel
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta?.description?.subtitle?.toString()
        val cleanArtist = artist?.take(100)?.takeIf { it.isNotBlank() }
        val art = extractArtwork(context, meta)?.takeUnless { it.isRecycled }
        val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val timing = if (state != null) {
            MediaProgressCalculator.compute(
                stateCode = state.state,
                reportedPositionMs = state.position,
                lastPositionUpdateTimeMs = state.lastPositionUpdateTime,
                playbackSpeed = state.playbackSpeed,
                durationMs = duration,
                nowElapsedRealtimeMs = SystemClock.elapsedRealtime()
            )
        } else null
        val status = PlayerStatus.Session(cleanTitle, cleanArtist, sourceLabel, source, art, playing, timing)

        fun control(verb: String, flag: Long): PendingIntent? =
            if (actions and flag != 0L) click(context, id, "$verb:$source") else null

        val toggleFlag = if (playing) PlaybackState.ACTION_PAUSE else PlaybackState.ACTION_PLAY
        val buttons = PlayerActions(
            open = open,
            previous = control("previous", PlaybackState.ACTION_SKIP_TO_PREVIOUS),
            toggle = control(if (playing) "pause" else "play", toggleFlag or PlaybackState.ACTION_PLAY_PAUSE),
            next = control("next", PlaybackState.ACTION_SKIP_TO_NEXT)
        )
        return renderer.render(context, PlayerModel(openLabel, status), buttons)
    }
}
