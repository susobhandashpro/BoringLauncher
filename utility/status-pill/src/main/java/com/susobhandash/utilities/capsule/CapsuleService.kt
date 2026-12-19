package com.susobhandash.utilities.capsule

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.graphics.*
import android.media.MediaMetadata
import android.media.session.*
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.Toast
import androidx.compose.runtime.mutableStateOf
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.*

class CapsuleService : Service(), androidx.lifecycle.LifecycleOwner, androidx.savedstate.SavedStateRegistryOwner {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var wm: WindowManager
    private var view: CapsuleRoot? = null
    private var params: WindowManager.LayoutParams? = null
    private var renderContext: Context = this

    private var expanded = false
    private var manual = false
    private var index = 0
    private var selectedId: String? = null
    private var switchDirection = 0

    private var immersive = false
    private var barProbe: View? = null
    private var barHidden = false
    private var barObserved = false
    private var probeManager: WindowManager? = null

    private var transient: ActivityCard? = null
    private var lastPreviewAt = 0L
    private var queued: ActivityCard? = null
    private var knownLiveKeys: Set<String>? = null

    private var level = 0
    private var charging = false
    private var initializedBattery = false
    private var batteryDetail = "Battery level"

    private var controller: MediaController? = null
    private var sessionManager: MediaSessionManager? = null
    private var lastMedia: ActivityCard? = null
    private var lastMediaToken: MediaSession.Token? = null
    private var lastMediaSeenAt = 0L
    private var wasPlaying = false
    private var mediaTitle = ""
    private var mediaArt: Bitmap? = null

    private var watchRunning = false
    private var suppressed = true
    private var headPressed = false

    // Tracks currently allocated OS window size so collapse shrinks only AFTER animation settles.
    private var hostWindowMode = PillMode.CIRCLE
    private var geometry = CapsuleGeometry()
    private val sceneState = mutableStateOf(CapsuleScene())
    private val icons = android.util.LruCache<String, Bitmap>(24)

    private var dragStart = 0f
    private var dragX = 0f
    private var dragY = 0f
    private var dragAxis = 0
    private var dragProgress: Float? = null
    private var swipeOffsetX = 0f
    private var releaseVelocity = 0f
    private var currentProgress = 0f

    private val cameraAvailability = object : android.hardware.camera2.CameraManager.AvailabilityCallback() {
        private val available = mutableSetOf<String>()
        override fun onCameraAvailable(cameraId: String) { available.add(cameraId) }
        override fun onCameraUnavailable(cameraId: String) {
            if (available.remove(cameraId)) {
                preview(ActivityCard("camera", "Camera", "Camera busy", "", activity = "camera", shortText = "Camera"))
            }
        }
    }

    private val collapse = Runnable {
        if (!manual) {
            expanded = false
            transient = null
            redraw()
        }
    }

    private val drain = Runnable {
        val card = queued
        queued = null
        if (card != null && !manual) preview(card)
    }

    private val mediaCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) { onMediaChanged() }
        override fun onPlaybackStateChanged(state: PlaybackState?) { onMediaChanged() }
        override fun onSessionDestroyed() { handler.post { syncMedia(); redraw() } }
    }

    private val sessionListener = MediaSessionManager.OnActiveSessionsChangedListener { bindMedia(it.orEmpty()) }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_BATTERY_CHANGED) {
                level = (intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 /
                    intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)).coerceIn(0, 100)
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, 0)
                val connected = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
                if (initializedBattery && connected && !charging) {
                    preview(
                        ActivityCard(
                            id = "charge",
                            label = "Charging",
                            title = "$level%",
                            detail = if (status == BatteryManager.BATTERY_STATUS_FULL) "Battery full" else "Charger connected",
                            shortText = "$level%",
                            batteryFraction = level / 100f
                        )
                    )
                }
                charging = connected
                initializedBattery = true
                val current = getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
                val voltage = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
                batteryDetail = if (status == BatteryManager.BATTERY_STATUS_FULL) {
                    "Battery full"
                } else if (connected && current > 0 && voltage > 0) {
                    "≈%.1f W into battery".format(current.toDouble() * voltage / 1_000_000_000.0)
                } else {
                    "Charger connected"
                }
            }
            redraw()
        }
    }

    override fun onCreate() {
        super.onCreate()
        savedController.performAttach()
        savedController.performRestore(null)
        life.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_CREATE)
        life.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_START)
        life.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_RESUME)
        wm = getSystemService(WindowManager::class.java)
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("status-pill", "Status pill", NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(
            this, 1,
            Intent(this, CapsuleService::class.java).setAction("STOP"),
            PendingIntent.FLAG_IMMUTABLE
        )
        val launch = packageManager.getLaunchIntentForPackage(packageName)?.let {
            PendingIntent.getActivity(this, 2, it, PendingIntent.FLAG_IMMUTABLE)
        }
        val notification = NotificationCompat.Builder(this, "status-pill")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("BoringLauncher status pill")
            .setContentText("Local activity updates · hidden in Minimal / Focus")
            .setOngoing(true)
            .setContentIntent(launch)
            .addAction(0, "Turn off", stop)
            .build()
        startForeground(1901, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        ContextCompat.registerReceiver(
            this,
            receiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(Intent.ACTION_CONFIGURATION_CHANGED)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        runCatching {
            getSystemService(android.hardware.camera2.CameraManager::class.java)
                .registerAvailabilityCallback(cameraAvailability, handler)
        }

        scope.launch {
            CapsuleRuntime.policy.collectLatest { p ->
                if (!p.allowed) {
                    handler.removeCallbacks(collapse)
                    handler.removeCallbacks(drain)
                    queued = null
                    transient = null
                    expanded = false
                    manual = false
                    removePill()
                }
                suppressed = !p.allowed
                val started = p.stopwatchRunning && !watchRunning
                watchRunning = p.stopwatchRunning
                if (started) {
                    cards().firstOrNull { it.id == "stopwatch" }?.let { preview(it) }
                }
                redraw()
            }
        }

        scope.launch {
            CapsuleRuntime.events.collect { event ->
                val n = event.notice
                val prefs = CapsuleRuntime.prefs(this@CapsuleService)
                if (!prefs.getBoolean("notifications", true) || n.pkg in prefs.getStringSet("blocked", emptySet()).orEmpty()) {
                    return@collect
                }
                if (!n.mediaSession && (n.activity != null || n.timer || n.delivery || !n.ongoing)) {
                    preview(card(n))
                }
            }
        }

        scope.launch {
            CapsuleRuntime.notices.collect { notices ->
                val prefs = CapsuleRuntime.prefs(this@CapsuleService)
                val blocked = prefs.getStringSet("blocked", emptySet()).orEmpty()
                val currentLive = notices.values
                    .filter { it.pkg !in blocked && (it.activity in setOf("timer", "recording", "order") || it.timer || it.delivery) }
                    .map { it.key }
                    .toSet()
                val prevLive = knownLiveKeys
                knownLiveKeys = currentLive
                if (prevLive != null) {
                    (currentLive - prevLive).forEach { newKey ->
                        notices[newKey]?.takeIf { !it.terminalDelivery }?.let { preview(card(it)) }
                    }
                }
                val current = transient
                if (current?.kind in setOf("notification", "order", "recording", "call", "timer") &&
                    current != null && current.id !in notices.keys
                ) {
                    transient = null
                }
                val waiting = queued
                if (waiting?.kind in setOf("notification", "order", "recording", "call", "timer") &&
                    waiting != null && waiting.id !in notices.keys
                ) {
                    queued = null
                }
                val activeIds = cards().map { it.id }.toSet()
                if (expanded && selectedId != null && selectedId !in activeIds) {
                    if (activeIds.isEmpty()) {
                        expanded = false
                        manual = false
                        selectedId = null
                    } else {
                        selectedId = cards().getOrNull(index.coerceIn(0, cards().lastIndex))?.id
                    }
                }
                redraw()
            }
        }

        scope.launch { CapsuleRuntime.appearance.collect { redraw() } }
        scope.launch { CapsuleRuntime.launcherVisible.collect { redraw() } }
        scope.launch { CapsuleRuntime.hostRevision.collect { redraw() } }
        scope.launch {
            while (isActive) {
                if (!CapsuleRuntime.canRender(this@CapsuleService)) {
                    stopSelf()
                    break
                }
                if (getSystemService(PowerManager::class.java).isInteractive) {
                    syncMedia()
                    redraw()
                } else {
                    removePill()
                }
                delay(if (allowed() && !immersive) 1000 else 5000)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") {
            CapsuleRuntime.prefs(this).edit().putBoolean("enabled", false).apply()
            stopSelf()
            return START_NOT_STICKY
        }
        if (!CapsuleRuntime.enabled(this) || !CapsuleRuntime.canRender(this)) stopSelf()
        return START_NOT_STICKY
    }

    private fun syncMedia() {
        val component = CapsuleRuntime.listenerComponent ?: return
        val manager = getSystemService(MediaSessionManager::class.java)
        runCatching {
            if (sessionManager == null) {
                manager.addOnActiveSessionsChangedListener(sessionListener, component, handler)
                sessionManager = manager
            }
            val sessions = manager.getActiveSessions(component)
            val preferred = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: sessions.firstOrNull()
            if (preferred?.sessionToken != controller?.sessionToken) bindMedia(sessions)
        }.onFailure {
            bindMedia(emptyList())
            sessionManager?.let { runCatching { it.removeOnActiveSessionsChangedListener(sessionListener) } }
            sessionManager = null
        }
    }

    private fun bindMedia(sessions: List<MediaController>) {
        controller?.unregisterCallback(mediaCallback)
        controller = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: sessions.firstOrNull()
        controller?.registerCallback(mediaCallback, handler)
        onMediaChanged()
    }

    private fun onMediaChanged() {
        val c = controller
        val title = c?.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val playing = c?.playbackState?.state == PlaybackState.STATE_PLAYING
        if (playing && (!wasPlaying || (title.isNotBlank() && title != mediaTitle))) {
            handler.post { cards().firstOrNull { it.media }?.let { preview(it) } }
        }
        val art = c?.metadata?.let {
            it.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: it.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: it.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        }
        mediaArt = art?.let {
            if (maxOf(it.width, it.height) > 384) {
                val ratio = 384f / maxOf(it.width, it.height)
                Bitmap.createScaledBitmap(
                    it,
                    (it.width * ratio).toInt().coerceAtLeast(1),
                    (it.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else it
        }
        wasPlaying = playing
        mediaTitle = title
        redraw()
    }

    private fun allowed(): Boolean = !suppressed &&
        CapsuleRuntime.policy.value.allowed &&
        CapsuleRuntime.enabled(this) &&
        CapsuleRuntime.canRender(this) &&
        getSystemService(PowerManager::class.java).isInteractive &&
        !getSystemService(KeyguardManager::class.java).isKeyguardLocked

    private fun preview(card: ActivityCard) {
        if (!allowed() || immersive) return
        if (getSystemService(NotificationManager::class.java).currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL) return
        if (manual || expanded || headPressed) return
        val now = SystemClock.uptimeMillis()
        if (now - lastPreviewAt < 5000L) {
            queued = card
            handler.removeCallbacks(drain)
            handler.postDelayed(drain, 5000L - (now - lastPreviewAt))
            return
        }
        lastPreviewAt = now
        transient = card
        selectedId = card.id
        releaseVelocity = 0f
        handler.removeCallbacks(collapse)
        handler.postDelayed(collapse, 2000L)
        redraw()
    }

    private fun card(n: CapsuleNotice): ActivityCard {
        val hide = CapsuleRuntime.prefs(this).getBoolean("private", false)
        val max = n.progressMax ?: 0
        val clockLabel = if (n.clockMetric != null && n.activity == "timer") {
            if (n.clockMetric.countdown) "Timer" else "Stopwatch"
        } else null
        val label = when {
            clockLabel != null -> clockLabel
            n.activity == "recording" -> n.app.ifBlank { "Recorder" }
            else -> n.app
        }
        val staleSuffix = if (n.delivery && System.currentTimeMillis() - n.updatedAt > 300_000L) {
            " · Updated ${(System.currentTimeMillis() - n.updatedAt) / 60_000}m ago"
        } else ""
        return ActivityCard(
            id = n.key,
            label = label,
            title = if (hide) "New notification" else n.title.ifBlank { n.shortText ?: n.app },
            detail = if (hide) "Content hidden" else n.text + staleSuffix,
            action = n.action,
            progress = if (max > 0 && n.progress != null) (n.progress.toFloat() / max).coerceIn(0f, 1f) else null,
            timerEnd = if (n.timer && n.countdown) n.whenMs else null,
            timerStart = if (n.timer && !n.countdown) n.whenMs else null,
            icon = n.icon,
            largeIcon = if (hide) null else n.largeIcon,
            actions = n.actions,
            activity = n.activity ?: if (n.delivery) "order" else null,
            clockMetric = n.clockMetric,
            pkg = n.pkg,
            shortText = if (hide) null else n.shortText,
            progressStyle = if (hide) null else n.progressStyle,
            promoted = n.promoted
        )
    }

    private fun cards(): List<ActivityCard> = buildList {
        val prefs = CapsuleRuntime.prefs(this@CapsuleService)
        val blocked = prefs.getStringSet("blocked", emptySet()).orEmpty()
        val all = CapsuleRuntime.notices.value.values
            .filter { !it.mediaSession && it.pkg !in blocked && prefs.getBoolean("notifications", true) }

        // Priority 1: Live progress / delivery updates (Blinkit, Swiggy, Zomato, rides, ProgressStyle)
        all.filter { (it.delivery || it.activity == "order") && !it.terminalDelivery && System.currentTimeMillis() - it.updatedAt < 6 * 3_600_000L }
            .sortedByDescending { it.updatedAt }
            .forEach { add(card(it)) }

        // Priority 2: Active timers, recordings, calls
        all.filter { it.activity in setOf("timer", "recording", "call") }
            .sortedByDescending { it.updatedAt }
            .forEach { add(card(it)) }

        // Priority 3: Standard chronometer timers
        all.filter { it.activity == null && !it.delivery && it.timer && (!it.countdown || it.whenMs > System.currentTimeMillis()) }
            .sortedByDescending { it.updatedAt }
            .forEach { add(card(it)) }

        // Priority 4: Media playback
        mediaCard()?.let { add(it) }

        // Priority 5: Built-in stopwatch
        CapsuleRuntime.policy.value.stopwatchMs?.let {
            add(
                ActivityCard(
                    id = "stopwatch",
                    label = "Stopwatch",
                    title = formatTime(it),
                    detail = "BoringLauncher stopwatch",
                    playing = CapsuleRuntime.policy.value.stopwatchRunning,
                    shortText = formatTime(it)
                )
            )
        }

        // Priority 6: Standard non-ongoing notifications
        all.filter { it.activity == null && !it.timer && !it.delivery && !it.ongoing }
            .sortedByDescending { it.updatedAt }
            .forEach { add(card(it)) }
    }

    /** Highest-priority live activity that keeps the sleek horizontal pill persistently visible around the camera. */
    private fun pickOngoingCard(activities: List<ActivityCard>): ActivityCard? {
        activities.firstOrNull { it.kind == "order" }?.let { return it }
        activities.firstOrNull { it.kind == "recording" || it.kind == "call" }?.let { return it }
        activities.firstOrNull { it.kind == "timer" }?.let { return it }
        activities.firstOrNull { it.media }?.let { return it }
        activities.firstOrNull { it.id == "stopwatch" && it.playing }?.let { return it }
        if (charging) {
            return ActivityCard(
                id = "charge",
                label = "Charging",
                title = "$level%",
                detail = batteryDetail,
                shortText = "$level%",
                batteryFraction = level / 100f
            )
        }
        return null
    }

    private fun mediaCard(): ActivityCard? {
        val c = controller
        val now = SystemClock.uptimeMillis()
        val state = c?.playbackState
        if (c != null && state != null && state.state !in setOf(PlaybackState.STATE_NONE, PlaybackState.STATE_STOPPED, PlaybackState.STATE_ERROR)) {
            val previous = lastMedia.takeIf { lastMediaToken == c.sessionToken }
            val metadata = c.metadata
            val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
            val sameTrack = title == null || title == previous?.title
            val appName = runCatching {
                packageManager.getApplicationLabel(packageManager.getApplicationInfo(c.packageName, 0)).toString()
            }.getOrDefault("Music")
            val card = ActivityCard(
                id = "media",
                label = appName,
                title = title ?: previous?.title ?: "Media playback",
                detail = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: previous?.detail.takeIf { sameTrack }.orEmpty(),
                action = c.sessionActivity,
                media = true,
                icon = appIcon(c.packageName),
                artwork = mediaArt ?: previous?.artwork.takeIf { sameTrack },
                playing = state.state == PlaybackState.STATE_PLAYING || (state.state != PlaybackState.STATE_PAUSED && previous?.playing == true),
                mediaPosition = mediaPosition(c),
                mediaDuration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L,
                mediaActions = state.actions,
                pkg = c.packageName
            )
            lastMedia = card
            lastMediaToken = c.sessionToken
            lastMediaSeenAt = now
            return card
        }
        if (expanded && selectedId == "media" && now - lastMediaSeenAt < 2500L) {
            return lastMedia?.copy(mediaActions = 0)
        }
        lastMedia = null
        lastMediaToken = null
        return null
    }

    private fun appIcon(pkg: String): Bitmap? = icons.get(pkg) ?: runCatching {
        packageManager.getApplicationIcon(pkg).toBitmap(64, 64).also { icons.put(pkg, it) }
    }.getOrNull()

    private fun mediaPosition(c: MediaController): Long {
        val state = c.playbackState ?: return 0
        val extra = if (state.state == PlaybackState.STATE_PLAYING && state.lastPositionUpdateTime > 0) {
            ((SystemClock.elapsedRealtime() - state.lastPositionUpdateTime) * state.playbackSpeed).toLong().coerceAtLeast(0)
        } else 0
        val raw = (state.position + extra).coerceAtLeast(0)
        val duration = c.metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0
        return if (duration > 0) raw.coerceAtMost(duration) else raw
    }

    private fun desiredMode(ongoingCard: ActivityCard?): PillMode = when {
        expanded || dragProgress != null -> PillMode.EXPANDED
        transient != null -> PillMode.PEEK
        ongoingCard != null -> PillMode.COMPACT_PILL
        else -> PillMode.CIRCLE
    }

    private fun modeRank(mode: PillMode): Int = when (mode) {
        PillMode.CIRCLE -> 0
        PillMode.COMPACT_PILL -> 1
        PillMode.PEEK -> 2
        PillMode.EXPANDED -> 3
    }

    private fun measure(card: ActivityCard, ongoingCard: ActivityCard?, windowMode: PillMode): CapsuleGeometry {
        val metrics = wm.maximumWindowMetrics
        val screen = metrics.bounds
        val insets = metrics.windowInsets
        val cutout = insets.displayCutout
        val exclusion = cutout?.boundingRects?.firstOrNull { it.top < screen.top + 100.dp() }
        val path = cutout?.cutoutPath?.let { Path(it) }
        val camera = RectF()
        var actual = false
        if (path != null && exclusion != null) {
            val region = Path().apply { addRect(RectF(exclusion), Path.Direction.CW) }
            if (path.op(region, Path.Op.INTERSECT)) {
                path.computeBounds(camera, true)
                actual = !camera.isEmpty
            }
        }
        if (!actual) {
            val size = if (exclusion != null) minOf(exclusion.width(), exclusion.height()).coerceIn(24.dp(), 40.dp()) else 28.dp()
            val cx = exclusion?.exactCenterX() ?: screen.exactCenterX()
            val cy = exclusion?.exactCenterY() ?: (insets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top / 2f)
            camera.set(cx - size / 2, cy - size / 2, cx + size / 2, cy + size / 2)
        }
        camera.offset(-screen.left.toFloat(), -screen.top.toFloat())
        if (CapsuleRuntime.accessibilityHost(this) == null) {
            val bar = insets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top
            camera.offset(0f, maxOf(0f, bar + 4.dp() - camera.top))
        }
        val manualX = CapsuleRuntime.offsetXdp(this).dp().toFloat()
        val manualY = CapsuleRuntime.offsetYdp(this).dp().toFloat()
        camera.offset(manualX, manualY)
        if (camera.top < 0f) camera.offset(0f, -camera.top)

        val widthScale = CapsuleRuntime.widthPercent(this) / 100f
        val circleSize = maxOf(camera.width(), camera.height()) + 6.dp()
        val circleCenterX = camera.centerX()
        val circleCenterY = camera.centerY()

        // 1) Pure idle circle hit window
        val circleHitSize = maxOf(44.dp(), (circleSize + 10.dp()).roundToInt())
        val circleHitLeft = (circleCenterX - circleHitSize / 2f).roundToInt()
            .coerceIn(0, maxOf(0, screen.width() - circleHitSize))
        val circleHitTop = (circleCenterY - circleHitSize / 2f).roundToInt().coerceAtLeast(0)

        // 2) Persistent compact horizontal pill for ongoing activities (music, timer, stopwatch, recorder, delivery, call, charging)
        val minMargin = 8.dp()
        val ongoingRightHint = when (ongoingCard?.kind) {
            "music" -> 26 // waveform bars
            "timer", "recording", "call" -> 44
            "order" -> ((ongoingCard.shortText ?: ongoingCard.label).length.coerceIn(2, 8) * 6 + 6)
            "battery" -> 32
            else -> 24
        }
        val baseCompactWidth = (camera.width() + 72.dp() + ongoingRightHint.dp()).coerceIn(136.dp().toFloat(), 216.dp().toFloat())
        val compactWidth = (baseCompactWidth * widthScale).roundToInt()
            .coerceIn((circleSize + 40.dp()).roundToInt(), maxOf((circleSize + 40.dp()).roundToInt(), screen.width() - 2 * minMargin))
        val compactHeight = maxOf(44.dp(), (circleSize + 8.dp()).roundToInt())
        val compactLeft = (circleCenterX - compactWidth / 2f).roundToInt()
            .coerceIn(minMargin, maxOf(minMargin, screen.width() - compactWidth - minMargin))
        val compactTop = (circleCenterY - compactHeight / 2f).roundToInt().coerceAtLeast(0)

        // 3) Brief 2s notification peek pill (slightly wider to show app icon + concise text/ETA)
        val peekTextLen = (card.shortText ?: card.label).length.coerceIn(3, 14)
        val basePeekWidth = (camera.width() + 92.dp() + peekTextLen * 6.dp()).coerceIn(164.dp().toFloat(), 256.dp().toFloat())
        val peekWidth = (basePeekWidth * widthScale).roundToInt()
            .coerceIn(compactWidth, maxOf(compactWidth, screen.width() - 2 * minMargin))
        val peekHeight = compactHeight
        val peekLeft = (circleCenterX - peekWidth / 2f).roundToInt()
            .coerceIn(minMargin, maxOf(minMargin, screen.width() - peekWidth - minMargin))
        val peekTop = (circleCenterY - peekHeight / 2f).roundToInt().coerceAtLeast(0)

        // 4) Flagship Honor/Dynamic-Island expanded card: ALMOST FULL WIDTH, sleek compact height, ZERO wasted top void!
        val sideMargin = 10.dp()
        val maxCardWidth = minOf(screen.width() - sideMargin * 2, 540.dp())
        val panelWidth = maxCardWidth.coerceAtLeast(280.dp())
        val panelLeft = (screen.width() - panelWidth) / 2
        val panelTop = (camera.top - 9.dp()).roundToInt().coerceAtLeast(4.dp())
        val cameraClearTop = (camera.bottom - panelTop + 5.dp()).coerceAtLeast(34.dp().toFloat())

        // Concentric outer corner curve matched smoothly to device rounded corners
        val hwRadius = insets.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius?.toFloat() ?: 0f
        val panelCornerPx = if (hwRadius > 0f) {
            maxOf(hwRadius - sideMargin * 0.4f, 28.dp().toFloat()).coerceAtMost(38.dp().toFloat())
        } else {
            34.dp().toFloat()
        }

        val fontScale = maxOf(resources.configuration.fontScale * CapsuleRuntime.appearance.value.fontScale, 1f)
        val extraFont = ((fontScale - 1f).coerceAtLeast(0f)) * 40.dp()

        // Uniform flagship expanded height matching Music across all card types — zero height jump or flick on swipe!
        val panelHeight = (140.dp() + extraFont).roundToInt()
            .coerceIn(112.dp(), screen.height() - panelTop - 16.dp())

        val (hostLeft, hostTop, hostWidth, hostHeight) = when (windowMode) {
            PillMode.CIRCLE -> Quad(circleHitLeft, circleHitTop, circleHitSize, circleHitSize)
            PillMode.COMPACT_PILL -> Quad(compactLeft, compactTop, compactWidth, compactHeight)
            PillMode.PEEK -> Quad(peekLeft, peekTop, peekWidth, peekHeight)
            PillMode.EXPANDED -> Quad(panelLeft, panelTop, panelWidth, panelHeight)
        }

        return CapsuleGeometry(
            screenWidth = screen.width(),
            screenHeight = screen.height(),
            cameraLeft = camera.left,
            cameraTop = camera.top,
            cameraWidth = camera.width(),
            cameraHeight = camera.height(),
            circleSize = circleSize,
            circleCenterX = circleCenterX,
            circleCenterY = circleCenterY,
            circleHitLeft = circleHitLeft,
            circleHitTop = circleHitTop,
            circleHitSize = circleHitSize,
            compactLeft = compactLeft,
            compactTop = compactTop,
            compactWidth = compactWidth,
            compactHeight = compactHeight,
            peekLeft = peekLeft,
            peekTop = peekTop,
            peekWidth = peekWidth,
            peekHeight = peekHeight,
            panelLeft = panelLeft,
            panelTop = panelTop,
            panelWidth = panelWidth,
            panelHeight = panelHeight,
            panelCornerPx = panelCornerPx,
            cameraClearTop = cameraClearTop,
            hostLeft = hostLeft,
            hostTop = hostTop,
            hostWidth = hostWidth,
            hostHeight = hostHeight,
            pathAvailable = actual
        )
    }

    private data class Quad(val l: Int, val t: Int, val w: Int, val h: Int)

    private fun windowParams() = WindowManager.LayoutParams(
        1, 1,
        if (renderContext is android.accessibilityservice.AccessibilityService) {
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        },
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.LEFT
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        setFitInsetsTypes(0)
        setCanPlayMoveAnimation(false)
        title = "BoringLauncher activity capsule"
    }

    private fun applyHostBounds(watchOutside: Boolean) {
        val lp = params ?: return
        val baseFlags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        val desiredFlags = if (watchOutside) baseFlags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH else baseFlags
        val changed = lp.x != geometry.hostLeft ||
            lp.y != geometry.hostTop ||
            lp.width != geometry.hostWidth ||
            lp.height != geometry.hostHeight ||
            lp.flags != desiredFlags
        lp.x = geometry.hostLeft
        lp.y = geometry.hostTop
        lp.width = geometry.hostWidth
        lp.height = geometry.hostHeight
        lp.flags = desiredFlags
        if (changed && view?.isAttachedToWindow == true) {
            runCatching { wm.updateViewLayout(view, lp) }
        }
    }

    private fun onVisualSettled(settledMode: PillMode) {
        val wanted = desiredMode(sceneState.value.ongoingCard)
        if (wanted != settledMode) return
        if (hostWindowMode != wanted) {
            hostWindowMode = wanted
            redraw()
        }
    }

    private class CapsuleRoot(context: Context) : android.widget.FrameLayout(context) {
        private val composition = androidx.compose.ui.platform.ComposeView(context)
        var outsideHandler: (() -> Unit)? = null
        init {
            addView(composition, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        }
        override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
            super.onLayout(changed, left, top, right, bottom)
            systemGestureExclusionRects = listOf(android.graphics.Rect(0, 0, width, height))
        }
        override fun dispatchTouchEvent(event: MotionEvent): Boolean {
            if (event.actionMasked == MotionEvent.ACTION_OUTSIDE) {
                outsideHandler?.invoke()
                return true
            }
            return super.dispatchTouchEvent(event)
        }
        fun setContent(content: @androidx.compose.runtime.Composable () -> Unit) {
            composition.setContent(content)
        }
        fun disposeComposition() {
            composition.disposeComposition()
        }
    }

    private fun redraw() {
        if (!allowed()) {
            transient = null
            queued = null
            manual = false
            expanded = false
            dragProgress = null
            swipeOffsetX = 0f
            hostWindowMode = PillMode.CIRCLE
            handler.removeCallbacks(collapse)
            handler.removeCallbacks(drain)
            removePill()
            return
        }

        val targetContext = CapsuleRuntime.accessibilityHost(this) ?: this
        if (renderContext !== targetContext) {
            removePill()
            renderContext = targetContext
            wm = targetContext.getSystemService(WindowManager::class.java)
        }

        observeStatusBar()
        immersive = !CapsuleRuntime.launcherVisible.value && barObserved && barHidden
        if (immersive) {
            queued = null
            transient = null
            manual = false
            expanded = false
            dragProgress = null
            swipeOffsetX = 0f
            hostWindowMode = PillMode.CIRCLE
        }

        val activities = cards()
        val idle = ActivityCard("idle", "Activities", "No active activities", "")
        val previous = activities.indexOfFirst { it.id == selectedId }
        index = if (previous >= 0) previous else index.coerceIn(0, maxOf(0, activities.lastIndex))

        val ongoingCard = pickOngoingCard(activities)
        val selected = when {
            transient != null && !expanded -> activities.firstOrNull { it.id == transient?.id } ?: transient!!
            expanded || dragProgress != null -> activities.getOrNull(index) ?: idle
            ongoingCard != null -> ongoingCard
            else -> activities.firstOrNull() ?: idle
        }
        if (selected.id != "idle" && (expanded || transient != null)) {
            selectedId = selected.id
        }

        val targetMode = desiredMode(ongoingCard)
        if (modeRank(targetMode) > modeRank(hostWindowMode)) {
            hostWindowMode = targetMode
        }

        geometry = measure(selected, ongoingCard, hostWindowMode)

        if (view == null) {
            val root = CapsuleRoot(renderContext).apply {
                id = View.generateViewId()
                setViewTreeLifecycleOwner(this@CapsuleService)
                setViewTreeSavedStateRegistryOwner(this@CapsuleService)
            }
            root.outsideHandler = {
                if (expanded || currentProgress > 0.01f) {
                    collapseManual()
                }
            }
            view = root
            params = windowParams()
            applyHostBounds(watchOutside = expanded)
            root.setContent {
                CapsuleContent(
                    scene = sceneState.value,
                    onTapCompact = { tapCompact() },
                    onCollapse = { collapseManual() },
                    onPrevious = { switch(-1) },
                    onNext = { switch(1) },
                    onOpen = { selectedAction() },
                    onMedia = { mediaControl(it) },
                    onAction = { openSource(it.intent) },
                    onDismissNotice = { dismissNotification(it) },
                    onEngage = {
                        if (expanded) {
                            manual = true
                            handler.removeCallbacks(collapse)
                            transient = null
                        }
                    },
                    onProgress = { currentProgress = it },
                    onSettled = { settledMode -> onVisualSettled(settledMode) },
                    onDragStart = { startDrag() },
                    onDrag = { dx, dy -> drag(dx, dy) },
                    onDragEnd = { vx, vy, cancelled -> endDrag(vx, vy, cancelled) }
                )
            }
            runCatching { wm.addView(root, params) }.onFailure { view = null; stopSelf() }
        }

        sceneState.value = CapsuleScene(
            card = selected,
            ongoingCard = ongoingCard,
            count = activities.size,
            index = index,
            mode = targetMode,
            expanded = expanded,
            previewing = transient != null && !expanded,
            drag = dragProgress,
            swipeOffsetX = swipeOffsetX,
            switchDirection = switchDirection,
            releaseVelocity = releaseVelocity,
            geometry = geometry,
            appearance = CapsuleRuntime.appearance.value,
            expandedStyle = CapsuleRuntime.expandedStyle(this),
            showActivityRing = CapsuleRuntime.showActivityRing(this),
            reduced = CapsuleRuntime.policy.value.reducedEffects
        )

        view?.visibility = if (immersive) View.INVISIBLE else View.VISIBLE
        applyHostBounds(watchOutside = expanded || hostWindowMode == PillMode.EXPANDED)
    }

    private fun tapCompact() {
        handler.removeCallbacks(collapse)
        handler.removeCallbacks(drain)
        queued = null
        val target = transient ?: sceneState.value.ongoingCard
        if (target != null) {
            selectedId = target.id
            cards().indexOfFirst { it.id == target.id }.takeIf { it >= 0 }?.let { index = it }
        }
        transient = null
        releaseVelocity = 0f
        dragProgress = null
        swipeOffsetX = 0f
        switchDirection = 0
        expanded = true
        manual = true
        view?.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        redraw()
    }

    private fun collapseManual() {
        handler.removeCallbacks(collapse)
        handler.removeCallbacks(drain)
        queued = null
        transient = null
        releaseVelocity = 0f
        dragProgress = null
        swipeOffsetX = 0f
        expanded = false
        manual = false
        redraw()
    }

    private fun dismissNotification(id: String) {
        if (transient?.id == id) transient = null
        if (queued?.id == id) queued = null
        CapsuleRuntime.dismissNotice?.invoke(id)
        CapsuleRuntime.removed(id)
        val remaining = cards()
        if (remaining.isEmpty()) {
            expanded = false
            manual = false
            selectedId = null
        } else {
            val next = remaining.getOrNull(index.coerceIn(0, remaining.lastIndex))
            selectedId = next?.id
        }
        view?.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        redraw()
    }

    private fun switch(delta: Int) {
        if (!expanded) return
        val entries = cards()
        if (entries.size <= 1) return
        val current = entries.indexOfFirst { it.id == selectedId }
        index = if (current < 0) {
            if (delta > 0) 0 else entries.lastIndex
        } else {
            (current + delta + entries.size) % entries.size
        }
        selectedId = entries[index].id
        switchDirection = if (delta >= 0) 1 else -1
        transient = null
        manual = true
        handler.removeCallbacks(collapse)
        view?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        redraw()
    }

    private fun startDrag() {
        dragStart = currentProgress
        dragX = 0f
        dragY = 0f
        dragAxis = 0
        releaseVelocity = 0f
        swipeOffsetX = 0f
    }

    private fun drag(dx: Float, dy: Float) {
        dragX += dx
        dragY += dy
        if (dragAxis == 0 && maxOf(abs(dragX), abs(dragY)) > 4.dp()) {
            dragAxis = if (abs(dragX) >= abs(dragY)) 2 else 1
        }
        if (dragAxis == 2 && expanded) {
            swipeOffsetX = (dragX * 0.45f).coerceIn(-108.dp().toFloat(), 108.dp().toFloat())
            redraw()
        } else if (dragAxis == 1 && expanded) {
            handler.removeCallbacks(collapse)
            val pullUp = dragY.coerceAtMost(0f)
            dragProgress = (dragStart + pullUp / 140.dp()).coerceIn(0f, 1f)
            redraw()
        }
    }

    private fun endDrag(vx: Float, vy: Float, cancel: Boolean) {
        if (dragAxis == 2 && expanded) {
            val threshold = 42.dp()
            val minFling = ViewConfiguration.get(this).scaledMinimumFlingVelocity * 2.5f
            swipeOffsetX = 0f
            dragAxis = 0
            if (!cancel && (abs(dragX) > threshold || abs(vx) > minFling)) {
                val goNext = if (abs(dragX) > threshold) dragX < 0 else vx < 0
                switch(if (goNext) 1 else -1)
            } else {
                redraw()
            }
            return
        }
        if (dragProgress != null) {
            val minFling = ViewConfiguration.get(this).scaledMinimumFlingVelocity * 2f
            expanded = if (cancel) {
                dragStart > 0.5f
            } else if (dragY < -36.dp() || vy < -minFling) {
                false
            } else {
                dragStart > 0.5f
            }
            manual = expanded
            dragProgress = null
            dragAxis = 0
            transient = null
            releaseVelocity = (vy / 140.dp()).coerceIn(-4f, 4f)
            redraw()
        } else {
            swipeOffsetX = 0f
            dragAxis = 0
        }
    }

    private fun selectedAction() {
        if (!expanded) return
        val visible = sceneState.value.card
        val card = cards().firstOrNull { it.id == visible.id } ?: return
        if (card.id == "stopwatch") {
            collapseManual()
            CapsuleRuntime.onOpenStopwatch?.invoke()
        } else if (card.action != null) {
            collapseManual()
            openSource(card.action)
        } else if (card.pkg.isNotBlank()) {
            val launch = packageManager.getLaunchIntentForPackage(card.pkg) ?: return
            collapseManual()
            openSource(PendingIntent.getActivity(this, 0, launch, PendingIntent.FLAG_IMMUTABLE))
        } else if (card.media) {
            val pkg = controller?.packageName ?: return
            val launch = packageManager.getLaunchIntentForPackage(pkg) ?: return
            collapseManual()
            openSource(PendingIntent.getActivity(this, 0, launch, PendingIntent.FLAG_IMMUTABLE))
        }
    }

    private fun mediaControl(command: Int) {
        val c = controller ?: return
        val available = c.playbackState?.actions ?: 0
        runCatching {
            when (command) {
                -1 -> if (available and PlaybackState.ACTION_SKIP_TO_PREVIOUS != 0L) c.transportControls.skipToPrevious()
                1 -> if (available and PlaybackState.ACTION_SKIP_TO_NEXT != 0L) c.transportControls.skipToNext()
                0 -> if (c.playbackState?.state == PlaybackState.STATE_PLAYING) {
                    if (available and (PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE) != 0L) c.transportControls.pause()
                } else if (available and (PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PLAY_PAUSE) != 0L) {
                    c.transportControls.play()
                }
            }
        }
    }

    private fun openSource(action: PendingIntent) {
        runCatching {
            val mode = if (Build.VERSION.SDK_INT >= 36) {
                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS
            } else {
                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
            }
            action.send(ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(mode).toBundle())
        }.onFailure {
            Toast.makeText(this, "This action is no longer available", Toast.LENGTH_SHORT).show()
        }
    }

    private fun observeStatusBar() {
        if (barProbe != null) return
        if (!Settings.canDrawOverlays(this)) return
        val display = getSystemService(android.hardware.display.DisplayManager::class.java)
            .getDisplay(Display.DEFAULT_DISPLAY) ?: return
        val probeContext = createDisplayContext(display)
            .createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, null)
        val manager = probeContext.getSystemService(WindowManager::class.java)
        val probe = View(probeContext)
        val lp = windowParams().apply {
            type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            title = "BoringLauncher status bar observer"
            x = 0
            y = 0
            width = 1
            height = 1
            alpha = 0f
            flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            setFitInsetsTypes(WindowInsets.Type.statusBars())
            setFitInsetsSides(WindowInsets.Side.TOP)
            setFitInsetsIgnoringVisibility(false)
        }
        val location = IntArray(2)
        probe.viewTreeObserver.addOnGlobalLayoutListener {
            if (probe.isAttachedToWindow && probe === barProbe) {
                probe.getLocationOnScreen(location)
                val hidden = location[1] <= manager.currentWindowMetrics.bounds.top
                if (!hidden) barObserved = true
                if (hidden != barHidden) {
                    barHidden = hidden
                    handler.post { redraw() }
                }
            }
        }
        barProbe = probe
        probeManager = manager
        runCatching { manager.addView(probe, lp) }.onFailure { barProbe = null; probeManager = null }
    }

    private fun removePill() {
        headPressed = false
        barProbe?.let { runCatching { probeManager?.removeView(it) } }
        probeManager = null
        barObserved = false
        barProbe = null
        barHidden = false
        immersive = false
        view?.let { root ->
            root.disposeComposition()
            runCatching { wm.removeView(root) }
        }
        view = null
        params = null
        currentProgress = 0f
        hostWindowMode = PillMode.CIRCLE
    }

    private fun formatTime(ms: Long): String {
        val s = (ms / 1000).coerceAtLeast(0)
        return "%02d:%02d".format(s / 60, s % 60)
    }

    private fun Int.dp() = (this * resources.displayMetrics.density).roundToInt()

    private val life = androidx.lifecycle.LifecycleRegistry(this)
    override val lifecycle: androidx.lifecycle.Lifecycle get() = life
    private val savedController = androidx.savedstate.SavedStateRegistryController.create(this)
    override val savedStateRegistry: androidx.savedstate.SavedStateRegistry get() = savedController.savedStateRegistry

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        runCatching {
            getSystemService(android.hardware.camera2.CameraManager::class.java)
                .unregisterAvailabilityCallback(cameraAvailability)
        }
        handler.removeCallbacksAndMessages(null)
        scope.cancel()
        removePill()
        runCatching { unregisterReceiver(receiver) }
        controller?.unregisterCallback(mediaCallback)
        sessionManager?.let { runCatching { it.removeOnActiveSessionsChangedListener(sessionListener) } }
        life.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_DESTROY)
        super.onDestroy()
    }
}
