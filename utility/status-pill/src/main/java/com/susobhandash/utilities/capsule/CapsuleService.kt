package com.susobhandash.utilities.capsule

import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.graphics.*
import android.media.MediaMetadata
import android.media.session.*
import android.os.*
import android.provider.Settings
import android.view.*
import android.view.accessibility.AccessibilityManager
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.*

class CapsuleService: Service(), androidx.lifecycle.LifecycleOwner, androidx.savedstate.SavedStateRegistryOwner {
    private val scope = CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var wm: WindowManager
    private var view: CapsuleRoot? = null
    private var params: WindowManager.LayoutParams? = null
    private var expanded = false
    private var manual = false
    private var index = 0
    private var immersive = false
    private var barProbe: View? = null
    private var barHidden = false
    private var barObserved = false
    private var probeManager: WindowManager? = null
    private var rotatedAt = 0L
    private var selectedId: String? = null
    private val cameraAvailability = object : android.hardware.camera2.CameraManager.AvailabilityCallback() {
        private val available = mutableSetOf<String>()
        override fun onCameraAvailable(cameraId:String) { available.add(cameraId) }
        override fun onCameraUnavailable(cameraId:String) {
            if(available.remove(cameraId)) preview(ActivityCard("camera","Camera","Camera busy","",activity="camera"))
        }
    }
    private var transient: ActivityCard? = null
    private var lastPreviewAt = 0L
    private var queued: ActivityCard? = null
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
    private var watchRunning = false
    private val stickyCollapsedIds = mutableSetOf<String>()
    private var knownStickyKeys: Set<String>? = null
    private var headPressed = false
    private var mediaTitle = ""
    private var suppressed = true
    private val collapse = Runnable { if(!manual) { expanded = false; transient = null; redraw(); handler.postDelayed({ redraw() },410) } }
    private val drain = Runnable { val card=queued; queued=null; if(card!=null && !manual) preview(card) }
    private val mediaCallback = object: MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) { onMediaChanged() }
        override fun onPlaybackStateChanged(state: PlaybackState?) { onMediaChanged() }
        override fun onSessionDestroyed() { handler.post { syncMedia(); redraw() } }
    }
    private val sessionListener = MediaSessionManager.OnActiveSessionsChangedListener { bindMedia(it.orEmpty()) }
    private val receiver = object: BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if(intent.action == Intent.ACTION_BATTERY_CHANGED) {
                level = (intent.getIntExtra(BatteryManager.EXTRA_LEVEL,0)*100 / intent.getIntExtra(BatteryManager.EXTRA_SCALE,100).coerceAtLeast(1)).coerceIn(0,100)
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS,0)
                val connected = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED,0) != 0
                if(initializedBattery && connected && !charging) preview(ActivityCard("charge","Charging","$level%",if(status==BatteryManager.BATTERY_STATUS_FULL) "Battery full" else "Charger connected"))
                charging = connected; initializedBattery = true
                val current=getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
                val voltage=intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE,0)
                batteryDetail=if(status==BatteryManager.BATTERY_STATUS_FULL) "Battery full" else if(connected && current>0 && voltage>0) "≈%.1f W into battery".format(current.toDouble()*voltage/1_000_000_000.0) else "Charger connected"
            }
            redraw()
        }
    }
    override fun onCreate() {
        super.onCreate()
        savedController.performAttach(); savedController.performRestore(null)
        life.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_CREATE)
        life.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_START)
        life.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_RESUME)
        wm = getSystemService(WindowManager::class.java)
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("status-pill","Status pill",NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(this,1,Intent(this,CapsuleService::class.java).setAction("STOP"),PendingIntent.FLAG_IMMUTABLE)
        val launch = packageManager.getLaunchIntentForPackage(packageName)?.let { PendingIntent.getActivity(this,2,it,PendingIntent.FLAG_IMMUTABLE) }
        val notification = NotificationCompat.Builder(this,"status-pill").setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("BoringLauncher status pill").setContentText("Local activity updates · hidden in Minimal / Focus")
            .setOngoing(true).setContentIntent(launch).addAction(0,"Turn off",stop).build()
        startForeground(1901,notification,ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        ContextCompat.registerReceiver(this,receiver,IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED); addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_USER_PRESENT); addAction(Intent.ACTION_CONFIGURATION_CHANGED)
        },ContextCompat.RECEIVER_NOT_EXPORTED)
        runCatching { getSystemService(android.hardware.camera2.CameraManager::class.java).registerAvailabilityCallback(cameraAvailability,handler) }
        scope.launch { CapsuleRuntime.policy.collectLatest { p ->
            if(!p.allowed) { handler.removeCallbacks(collapse); handler.removeCallbacks(drain); queued=null; transient=null; expanded=false; manual=false; removePill() }
            suppressed = !p.allowed
            val started = p.stopwatchRunning && !watchRunning
            watchRunning = p.stopwatchRunning
            if(p.stopwatchMs == null) stickyCollapsedIds.remove("stopwatch")
            if(started) {
                stickyCollapsedIds.remove("stopwatch")
                cards().firstOrNull { it.id=="stopwatch" }?.let { preview(it) }
            }
            redraw()
        } }
        scope.launch { CapsuleRuntime.events.collect { event ->
            val n=event.notice
            val prefs=CapsuleRuntime.prefs(this@CapsuleService)
            if(!prefs.getBoolean("notifications",true) || n.pkg in prefs.getStringSet("blocked",emptySet()).orEmpty()) return@collect
            if(!n.mediaSession && (n.activity!=null || n.timer || n.delivery || !n.ongoing)) preview(card(n))
        } }
        scope.launch { CapsuleRuntime.notices.collect { notices ->
            stickyCollapsedIds.retainAll(notices.keys + "stopwatch")
            val prefs = CapsuleRuntime.prefs(this@CapsuleService)
            val blocked = prefs.getStringSet("blocked", emptySet()).orEmpty()
            val currentSticky = notices.values.filter { it.pkg !in blocked && (it.activity in setOf("timer", "recording") || it.timer) }.map { it.key }.toSet()
            val prevSticky = knownStickyKeys
            knownStickyKeys = currentSticky
            if(prevSticky != null) {
                (currentSticky - prevSticky).forEach { newKey ->
                    notices[newKey]?.let { preview(card(it)) }
                }
            }
            val current = transient
            if(current?.kind in setOf("notification","order","recording","call","timer") && current != null && current.id !in notices.keys) transient=null
            val waiting=queued
            if(waiting?.kind in setOf("notification","order","recording","call","timer") && waiting != null && waiting.id !in notices.keys) queued=null
            val activeIds = cards().map { it.id }.toSet()
            if(expanded && selectedId != null && selectedId !in activeIds) {
                expanded = false; manual = false; selectedId = null
            }
            redraw()
        } }
        scope.launch { CapsuleRuntime.appearance.collect { redraw() } }
        scope.launch { CapsuleRuntime.launcherVisible.collect { redraw() } }
        scope.launch { CapsuleRuntime.hostRevision.collect { redraw() } }
        scope.launch {
            while(isActive) {
                if(!CapsuleRuntime.canRender(this@CapsuleService)) { stopSelf(); break }
                if(getSystemService(PowerManager::class.java).isInteractive) { syncMedia(); redraw() }
                else removePill()
                delay(if(allowed() && !immersive) 1000 else 5000)
            }
        }
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if(intent?.action=="STOP") { CapsuleRuntime.prefs(this).edit().putBoolean("enabled",false).apply(); stopSelf(); return START_NOT_STICKY }
        if(!CapsuleRuntime.enabled(this) || !CapsuleRuntime.canRender(this)) stopSelf()
        return START_NOT_STICKY
    }
    private fun syncMedia() {
        val component = CapsuleRuntime.listenerComponent ?: return
        val manager = getSystemService(MediaSessionManager::class.java)
        runCatching {
            if(sessionManager==null) { manager.addOnActiveSessionsChangedListener(sessionListener,component,handler); sessionManager=manager }
            val sessions=manager.getActiveSessions(component)
            val preferred=sessions.firstOrNull { it.playbackState?.state==PlaybackState.STATE_PLAYING } ?: sessions.firstOrNull()
            if(preferred?.sessionToken != controller?.sessionToken) bindMedia(sessions)
        }.onFailure { bindMedia(emptyList()); sessionManager?.let { runCatching { it.removeOnActiveSessionsChangedListener(sessionListener) } }; sessionManager=null }
    }
    private fun bindMedia(sessions: List<MediaController>) {
        controller?.unregisterCallback(mediaCallback)
        controller=sessions.firstOrNull { it.playbackState?.state==PlaybackState.STATE_PLAYING } ?: sessions.firstOrNull()
        controller?.registerCallback(mediaCallback,handler); onMediaChanged()
    }
    private fun onMediaChanged() {
        val c=controller
        val title=c?.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val playing = c?.playbackState?.state==PlaybackState.STATE_PLAYING
        if(playing && (!wasPlaying || title.isNotBlank() && title!=mediaTitle))
            handler.post { cards().firstOrNull { it.media }?.let { preview(it) } }
        val art=c?.metadata?.let { it.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: it.getBitmap(MediaMetadata.METADATA_KEY_ART) ?: it.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON) }
        mediaArt=art?.let { if(maxOf(it.width,it.height)>384) { val ratio=384f/maxOf(it.width,it.height); Bitmap.createScaledBitmap(it,(it.width*ratio).toInt().coerceAtLeast(1),(it.height*ratio).toInt().coerceAtLeast(1),true) } else it }
        wasPlaying=playing
        mediaTitle=title; redraw()
    }
    private fun allowed(): Boolean = !suppressed && CapsuleRuntime.policy.value.allowed &&
        CapsuleRuntime.enabled(this) && CapsuleRuntime.canRender(this) &&
        getSystemService(PowerManager::class.java).isInteractive && !getSystemService(KeyguardManager::class.java).isKeyguardLocked
    private fun isStickyActivity(card: ActivityCard): Boolean = card.kind == "timer" || card.kind == "recording"
    private fun preview(card: ActivityCard) {
        if(!allowed() || immersive) return
        if(getSystemService(NotificationManager::class.java).currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL) return
        if(isStickyActivity(card)) {
            if(card.id in stickyCollapsedIds || headPressed) return
            handler.removeCallbacks(collapse)
            handler.removeCallbacks(drain)
            queued = null
            transient = null
            selectedId = card.id
            releaseVelocity = 0f
            expanded = true
            manual = true
            redraw()
            return
        }
        if(manual || headPressed) return
        val now=SystemClock.uptimeMillis()
        // Keep one most-recent pending event; bursts cannot continually extend an open preview.
        if(now-lastPreviewAt < 5000) { queued=card; handler.removeCallbacks(drain); handler.postDelayed(drain,5000-(now-lastPreviewAt)); return }
        lastPreviewAt=now; transient=card; releaseVelocity=0f; expanded=card.media
        handler.removeCallbacks(collapse); handler.postDelayed(collapse,2000); redraw()
    }
    private fun card(n: CapsuleNotice): ActivityCard {
        val hide=CapsuleRuntime.prefs(this).getBoolean("private",false)
        val max=n.progressMax ?: 0
        val clockLabel = if(n.clockMetric != null && n.activity == "timer") { if(n.clockMetric.countdown) "Timer" else "Stopwatch" } else null
        val label = when {
            clockLabel != null -> clockLabel
            n.activity == "recording" -> n.app.ifBlank { "Recorder" }
            n.delivery -> "${n.app} · Order"
            else -> n.app
        }
        return ActivityCard(n.key,label,if(hide) "New notification" else n.title,
            if(hide) "Content hidden" else n.text + (if(n.delivery && System.currentTimeMillis()-n.updatedAt>300_000) " · Updated ${(System.currentTimeMillis()-n.updatedAt)/60_000}m ago" else ""),n.action,
            if(max>0 && n.progress!=null) (n.progress.toFloat()/max).coerceIn(0f,1f) else null,
            if(n.timer && n.countdown) n.whenMs else null,if(n.timer && !n.countdown) n.whenMs else null,icon=n.icon,actions=n.actions,activity=n.activity,clockMetric=n.clockMetric,pkg=n.pkg)
    }
    private fun cards(): List<ActivityCard> = buildList {
        val prefs=CapsuleRuntime.prefs(this@CapsuleService)
        val blocked=prefs.getStringSet("blocked",emptySet()).orEmpty()
        val all=CapsuleRuntime.notices.value.values.filter { !it.mediaSession && it.pkg !in blocked && prefs.getBoolean("notifications",true) }
        all.filter { it.activity != null }.forEach { add(card(it)) }
        all.filter { it.activity == null && !it.terminalDelivery && (if(it.timer) !it.countdown || it.whenMs>System.currentTimeMillis() else it.delivery && System.currentTimeMillis()-it.updatedAt < 6*3_600_000L) }.sortedByDescending { it.updatedAt }.forEach { add(card(it)) }
        mediaCard()?.let { add(it) }
        CapsuleRuntime.policy.value.stopwatchMs?.let { add(ActivityCard("stopwatch","Stopwatch",formatTime(it),"Stopwatch",playing=CapsuleRuntime.policy.value.stopwatchRunning)) }
        all.filter { it.activity == null && !it.timer && !it.delivery && !it.ongoing }.sortedByDescending { it.updatedAt }.forEach { add(card(it)) }
    }
    private fun mediaCard(): ActivityCard? {
        val c = controller
        val now = SystemClock.uptimeMillis()
        val state = c?.playbackState
        if(c != null && state != null && state.state !in setOf(PlaybackState.STATE_NONE, PlaybackState.STATE_STOPPED, PlaybackState.STATE_ERROR)) {
            val previous = lastMedia.takeIf { lastMediaToken == c.sessionToken }
            val metadata = c.metadata
            val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
            val sameTrack = title == null || title == previous?.title
            val card = ActivityCard("media","Music",title ?: previous?.title ?: "Media playback",
                metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: previous?.detail.takeIf { sameTrack }.orEmpty(),
                c.sessionActivity,media=true,icon=appIcon(c.packageName),artwork=mediaArt ?: previous?.artwork.takeIf { sameTrack },
                playing=state.state==PlaybackState.STATE_PLAYING || (state.state!=PlaybackState.STATE_PAUSED && previous?.playing==true),
                mediaPosition=mediaPosition(c),mediaDuration=metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L,mediaActions=state.actions,pkg=c.packageName)
            lastMedia=card
            lastMediaToken=c.sessionToken
            lastMediaSeenAt=now
            return card
        }
        // Players can briefly unregister their session between tracks.
        if(expanded && selectedId=="media" && now-lastMediaSeenAt < 2500L) return lastMedia?.copy(mediaActions=0)
        lastMedia=null
        lastMediaToken=null
        return null
    }
    private val life=androidx.lifecycle.LifecycleRegistry(this)
    override val lifecycle:androidx.lifecycle.Lifecycle get()=life
    private val savedController=androidx.savedstate.SavedStateRegistryController.create(this)
    override val savedStateRegistry:androidx.savedstate.SavedStateRegistry get()=savedController.savedStateRegistry
    private val sceneState=androidx.compose.runtime.mutableStateOf(CapsuleScene())
    private var mediaArt:Bitmap?=null
    private val icons=android.util.LruCache<String,Bitmap>(24)
    private var geometry=CapsuleGeometry()
    private var largeHost=false
    private var renderContext:Context=this
    private var currentProgress=0f
    private var dragStart=0f
    private var dragX=0f
    private var dragY=0f
    private var dragAxis=0
    private var dragFromPanel=false
    private var dragProgress:Float?=null
    private var releaseVelocity=0f

    private fun appIcon(pkg:String):Bitmap? = icons.get(pkg) ?: runCatching {
        packageManager.getApplicationIcon(pkg).toBitmap(64,64).also { icons.put(pkg,it) }
    }.getOrNull()
    private fun mediaPosition(c:MediaController):Long {
        val state=c.playbackState ?: return 0
        val extra=if(state.state==PlaybackState.STATE_PLAYING && state.lastPositionUpdateTime>0) ((SystemClock.elapsedRealtime()-state.lastPositionUpdateTime)*state.playbackSpeed).toLong().coerceAtLeast(0) else 0
        val raw=(state.position+extra).coerceAtLeast(0)
        val duration=c.metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0
        return if(duration>0) raw.coerceAtMost(duration) else raw
    }
    private fun nowRetracting() = SystemClock.uptimeMillis() - lastPreviewAt in 2000L..2400L
    private fun measure(card:ActivityCard):CapsuleGeometry {
        val metrics=wm.maximumWindowMetrics
        val screen=metrics.bounds
        val cutout=metrics.windowInsets.displayCutout
        val exclusion=cutout?.boundingRects?.firstOrNull { it.top<screen.top+100.dp() }
        val path=cutout?.cutoutPath?.let { Path(it) }
        val camera=RectF()
        var actual=false
        if(path!=null && exclusion!=null) {
            val region=Path().apply { addRect(RectF(exclusion),Path.Direction.CW) }
            if(path.op(region,Path.Op.INTERSECT)) { path.computeBounds(camera,true); actual=!camera.isEmpty }
        }
        if(!actual) {
            // Bounded fallback. Never confuse the padded top exclusion with the physical lens height.
            val size=if(exclusion!=null) minOf(exclusion.width(),exclusion.height()).coerceIn(24.dp(),40.dp()) else 28.dp()
            val cx=exclusion?.exactCenterX() ?: screen.exactCenterX()
            val cy=exclusion?.exactCenterY() ?: (metrics.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top/2f)
            camera.set(cx-size/2,cy-size/2,cx+size/2,cy+size/2)
        }
        camera.offset(-screen.left.toFloat(),-screen.top.toFloat())
        if(CapsuleRuntime.accessibilityHost(this)==null) {
            val bar=metrics.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top
            camera.offset(0f,maxOf(0f,bar+4.dp()-camera.top))
        }
        val manualX=CapsuleRuntime.offsetXdp(this).dp().toFloat()
        val manualY=CapsuleRuntime.offsetYdp(this).dp().toFloat()
        camera.offset(manualX,manualY)
        if(camera.top < 0f) camera.offset(0f,-camera.top)
        val minMargin=8.dp()
        val widthScale=CapsuleRuntime.widthPercent(this)/100f
        val baseCompact: Float = if(card.kind=="idle" && !nowRetracting()) (camera.width()+8.dp()) else maxOf(if(transient!=null || nowRetracting()) 212.dp() else 158.dp(),(camera.width()+112.dp()).toInt()).toFloat()
        val minCompact=(camera.width()+8.dp()).roundToInt()
        val compactWidth=(baseCompact*widthScale).roundToInt().coerceIn(minCompact,maxOf(minCompact,screen.width()-2*minMargin))
        val hitHeight=maxOf(48.dp(),camera.height().roundToInt()+8.dp())
        val left=(camera.centerX()-compactWidth/2).roundToInt().coerceIn(minMargin,maxOf(minMargin,screen.width()-compactWidth-minMargin))
        val top=(camera.centerY()-hitHeight/2).roundToInt().coerceAtLeast(0)
        val panelWidth=minOf(360.dp(),screen.width()-24.dp())
        val panelLeft=(camera.centerX()-panelWidth/2).roundToInt().coerceIn(12.dp(),maxOf(12.dp(),screen.width()-panelWidth-12.dp()))
        val extra=(maxOf(resources.configuration.fontScale*CapsuleRuntime.appearance.value.fontScale,1f)-1f)*80.dp()
        val body = if(card.media) 192.dp() else 76.dp()
        val safe=metrics.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars())
        val bodyTop=maxOf(camera.height()+8.dp(),safe.top-camera.top+8.dp())
        val panelHeight=(camera.top-top+bodyTop+body+extra).roundToInt().coerceAtMost(screen.height()-top-24.dp())
        return CapsuleGeometry(screen.width(),screen.height(),camera.left,camera.top,camera.width(),camera.height(),left,top,compactWidth,hitHeight,panelLeft,panelWidth,panelHeight,actual,bodyTop)
    }
    private var panelView:CapsuleRoot?=null
    private var panelParams:WindowManager.LayoutParams?=null
    private val panelState=androidx.compose.runtime.mutableStateOf(CapsuleScene())
    private var ignoreHeadTapUntil=0L
    private fun windowParams(detail:Boolean)=WindowManager.LayoutParams(1,1,
        if(renderContext is android.accessibilityservice.AccessibilityService) WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY else WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or (if(detail) WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH else 0),PixelFormat.TRANSLUCENT).apply {
        gravity=Gravity.TOP or Gravity.LEFT
        layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        setFitInsetsTypes(0);setCanPlayMoveAnimation(false)
        title=if(detail) "BoringLauncher capsule panel" else "BoringLauncher activity capsule"
    }
    /** Head and panel each keep a stable input window during gestures and visual transitions. */
    private fun positionHost(large:Boolean) {
        params?.let { lp ->
            val changed=lp.x!=geometry.compactLeft || lp.y!=geometry.compactTop || lp.width!=geometry.compactWidth || lp.height!=geometry.compactHeight
            lp.x=geometry.compactLeft;lp.y=geometry.compactTop;lp.width=geometry.compactWidth;lp.height=geometry.compactHeight
            if(changed && view?.isAttachedToWindow==true) runCatching { wm.updateViewLayout(view,lp) }
        }
        panelParams?.let { lp ->
            val top=(geometry.cameraTop+geometry.bodyTop).roundToInt()
            val h=geometry.panelHeight-(top-geometry.compactTop)
            val flags=lp.flags
            val noTouch=(!expanded && dragProgress==null && currentProgress<=.001f) || (dragProgress!=null && !dragFromPanel)
            lp.flags=if(noTouch) flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE else flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            val changed=lp.x!=geometry.panelLeft || lp.y!=top || lp.width!=geometry.panelWidth || lp.height!=h || lp.flags!=flags
            lp.x=geometry.panelLeft;lp.y=top;lp.width=geometry.panelWidth;lp.height=h
            if(changed && panelView?.isAttachedToWindow==true) runCatching { wm.updateViewLayout(panelView,lp) }
        }
    }
    @androidx.compose.runtime.Composable
    private fun Present(scene:CapsuleScene) {
        CapsuleContent(scene,onToggle={tapHead()},onCollapse={collapseManual()},onPrevious={switch(-1)},onNext={switch(1)},onOpen={selectedAction()},
            onMedia={mediaControl(it)},onAction={openSource(it.intent)},onDismissNotice={dismissNotification(it)},onEngage={if(expanded){manual=true;handler.removeCallbacks(collapse); if(transient?.id==selectedId && cards().any { it.id==selectedId }) transient=null}},
            onProgress={currentProgress=it},onSettled={value -> if(!value && !expanded && dragProgress==null) positionHost(true)},
            onDragStart={startDrag(scene.largeHost)},onDrag={x,y -> drag(x,y)},onDragEnd={v,c -> endDrag(v,c)})
    }
    private class CapsuleRoot(context:android.content.Context):android.widget.FrameLayout(context) {
        private val composition=androidx.compose.ui.platform.ComposeView(context)
        var inputHandler:View.OnTouchListener?=null
        init { addView(composition,LayoutParams(LayoutParams.MATCH_PARENT,LayoutParams.MATCH_PARENT)) }
        // Reserve only this tiny capsule region where Android permits gesture exclusion.
        override fun onLayout(changed:Boolean,left:Int,top:Int,right:Int,bottom:Int) {
            super.onLayout(changed,left,top,right,bottom)
            systemGestureExclusionRects=listOf(android.graphics.Rect(0,0,width,height))
        }
        override fun dispatchTouchEvent(event:MotionEvent):Boolean = inputHandler?.onTouch(this,event) ?: super.dispatchTouchEvent(event)
        fun setContent(content:@androidx.compose.runtime.Composable ()->Unit) { composition.setContent(content) }
        fun disposeComposition() { composition.disposeComposition() }
    }
    private fun newRoot()=CapsuleRoot(renderContext).apply {
        id=View.generateViewId()
        setViewTreeLifecycleOwner(this@CapsuleService);setViewTreeSavedStateRegistryOwner(this@CapsuleService)
    }
    private fun redraw() {
        if(!allowed()) {
            transient=null;queued=null;manual=false;expanded=false;dragProgress=null
            handler.removeCallbacks(collapse);handler.removeCallbacks(drain);removePill();return
        }
        val targetContext=CapsuleRuntime.accessibilityHost(this) ?: this
        if(renderContext!==targetContext){removePill();renderContext=targetContext;wm=targetContext.getSystemService(WindowManager::class.java)}
        observeStatusBar()
        immersive = !CapsuleRuntime.launcherVisible.value && barObserved && barHidden
        if(immersive) { queued=null; transient=null; manual=false; expanded=false; dragProgress=null }
        val activities = cards()
        val idle = ActivityCard("idle","Activities","No active activities","")
        val previous = activities.indexOfFirst { it.id == selectedId }
        index = if(previous >= 0) previous else index.coerceIn(0,maxOf(0,activities.lastIndex))
        val now = SystemClock.uptimeMillis()
        val pending = activities.filter { it.kind == "notification" }.distinctBy { it.icon ?: it.label }
        val live = activities.filter { it.kind != "notification" }
        val rotation = live + pending.takeIf { it.size > 1 }.orEmpty()
        if(!immersive && !headPressed && !expanded && dragProgress == null && transient == null && rotation.isNotEmpty()) {
            val current = rotation.indexOfFirst { it.id == selectedId }
            val next = when {
                current < 0 -> 0
                now - rotatedAt >= 2600 -> (current + 1) % rotation.size
                else -> current
            }
            if(current != next) rotatedAt = now
            index = activities.indexOfFirst { it.id == rotation[next].id }
        }
        if(transient != null) activities.indexOfFirst { it.id == transient?.id }.takeIf { it>=0 }?.let { index=it }
        val selected = activities.firstOrNull { it.id == transient?.id } ?: transient ?: if(expanded || dragProgress != null || rotation.isNotEmpty()) activities.getOrNull(index) ?: idle else idle
        if(selected.id != "idle") selectedId = selected.id
        geometry=measure(selected)
        if(view==null) {
            val root=newRoot();view=root;params=windowParams(false);positionHost(false)
            root.inputHandler=object:View.OnTouchListener {
                var downX=0f;var downY=0f;var lastX=0f;var lastY=0f;var moving=false
                var tracker:android.view.VelocityTracker?=null
                override fun onTouch(v:View,e:MotionEvent):Boolean {
                    when(e.actionMasked) {
                        MotionEvent.ACTION_DOWN -> { headPressed=true; v.requestUnbufferedDispatch(e);v.parent?.requestDisallowInterceptTouchEvent(true);downX=e.rawX;downY=e.rawY;lastX=downX;lastY=downY;moving=false;tracker?.recycle();tracker=android.view.VelocityTracker.obtain();tracker?.addMovement(e);handler.removeCallbacks(collapse);startDrag(false) }
                        MotionEvent.ACTION_MOVE -> {
                            tracker?.addMovement(e)
                            if(!moving && kotlin.math.hypot(e.rawX-downX,e.rawY-downY)>android.view.ViewConfiguration.get(v.context).scaledTouchSlop) moving=true
                            if(moving) drag(e.rawX-lastX,e.rawY-lastY)
                            lastX=e.rawX;lastY=e.rawY
                        }
                        MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL -> {
                            headPressed=false
                            tracker?.addMovement(e);tracker?.computeCurrentVelocity(1000)
                            if(moving) {
                                // System gesture monitors may cancel a camera-edge stream. Keep its actual travel.
                                drag(e.rawX-downX-dragX,e.rawY-downY-dragY)
                                endDrag(if(e.actionMasked==MotionEvent.ACTION_CANCEL) 0f else tracker?.yVelocity ?: 0f,e.actionMasked==MotionEvent.ACTION_CANCEL)
                            }
                            else if(e.actionMasked==MotionEvent.ACTION_UP) tapHead() else if(transient!=null) handler.postDelayed(collapse,2000)
                            tracker?.recycle();tracker=null
                        }
                    }
                    return true
                }
            }
            root.setContent { Present(sceneState.value) }
            runCatching { wm.addView(root,params) }.onFailure { view=null;stopSelf() }
        }
        val base=CapsuleScene(selected,activities.size,index,expanded,dragProgress,releaseVelocity,false,geometry,CapsuleRuntime.appearance.value,CapsuleRuntime.policy.value.reducedEffects,transient!=null)
        sceneState.value=base
        if(panelView==null) {
            panelState.value=base.copy(largeHost=true)
            val root=newRoot();panelView=root;panelParams=windowParams(true);positionHost(true)
            root.setOnTouchListener { _,event ->
                if(event.actionMasked==MotionEvent.ACTION_OUTSIDE) {
                    val inHead=event.rawX in geometry.compactLeft.toFloat()..(geometry.compactLeft+geometry.compactWidth).toFloat() && event.rawY in geometry.compactTop.toFloat()..(geometry.compactTop+geometry.compactHeight).toFloat()
                    if(!inHead && (expanded || currentProgress>.001f)) { ignoreHeadTapUntil=SystemClock.uptimeMillis()+280;collapseManual() }
                    true
                } else false
            }
            root.setContent { Present(panelState.value) }
            runCatching { wm.addView(root,panelParams) }.onFailure { panelView=null;panelParams=null }
        }
        panelState.value=base.copy(largeHost=true)
        view?.visibility=if(immersive) View.INVISIBLE else View.VISIBLE
        panelView?.visibility=if(immersive) View.INVISIBLE else View.VISIBLE
        positionHost(panelView!=null)
    }
    private fun removePanel() {
        panelView?.let { it.disposeComposition();runCatching { wm.removeView(it) } }
        panelView=null;panelParams=null;currentProgress=0f
    }
    private fun tapHead() {
        if(SystemClock.uptimeMillis()<ignoreHeadTapUntil) return
        if(expanded) {
            selectedAction()
            return
        }
        handler.removeCallbacks(collapse)
        handler.removeCallbacks(drain)
        queued=null
        releaseVelocity=0f
        expanded=true
        manual=true
        view?.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        redraw()
    }
    private fun collapseManual() {
        if(isStickyActivity(sceneState.value.card)) stickyCollapsedIds.add(sceneState.value.card.id)
        handler.removeCallbacks(collapse); transient=null; releaseVelocity=0f; expanded=false; manual=false; redraw()
    }
    private fun dismissNotification(id:String) {
        if(transient?.id == id) transient = null
        if(queued?.id == id) queued = null
        CapsuleRuntime.dismissNotice?.invoke(id)
        CapsuleRuntime.removed(id)
        val remaining = cards()
        if(remaining.isEmpty()) {
            expanded = false; manual = false; selectedId = null
        } else {
            val next = remaining.getOrNull(index.coerceIn(0, remaining.lastIndex))
            selectedId = next?.id
        }
        view?.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        redraw()
    }
    private fun switch(delta:Int) {
        if(!expanded) return
        val entries=cards()
        if(entries.isEmpty()) return
        val current=entries.indexOfFirst { it.id==selectedId }
        index=if(current < 0) { if(delta>0) 0 else entries.lastIndex }
            else (current+delta+entries.size)%entries.size
        selectedId=entries[index].id
        transient=null
        manual=true
        handler.removeCallbacks(collapse)
        view?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); redraw()
    }
    private fun startDrag(fromPanel:Boolean) { dragFromPanel=fromPanel;dragStart=currentProgress; dragX=0f; dragY=0f; dragAxis=0; releaseVelocity=0f }
    private fun drag(x:Float,y:Float) {
        dragX+=x; dragY+=y
        if(dragAxis==0 && maxOf(abs(dragX),abs(dragY))>3.dp()) dragAxis=if(abs(dragY)>abs(dragX)) 1 else 2
        if(dragAxis==1 && sceneState.value.card.kind !in setOf("battery","camera")) {
            handler.removeCallbacks(collapse); manual=true
            dragProgress=(dragStart+dragY/180.dp()).coerceIn(0f,1f)
            positionHost(true); redraw()
        }
    }
    private fun endDrag(speed:Float,cancel:Boolean) {
        if(dragProgress==null) {
            if(!cancel && abs(dragX)>32.dp()) switch(if(dragX<0) 1 else -1)
            if(transient!=null && !manual) handler.postDelayed(collapse,2000)
            return
        }
        expanded=if(cancel) dragStart>.5f else if(abs(dragY)>48.dp()) dragY>0 else if(abs(speed)>android.view.ViewConfiguration.get(this).scaledMinimumFlingVelocity*2) speed>0 else dragStart>.5f
        if(!expanded && isStickyActivity(sceneState.value.card)) stickyCollapsedIds.add(sceneState.value.card.id)
        manual=expanded; dragProgress=null; transient=null; releaseVelocity=(speed/180.dp()).coerceIn(-4f,4f); redraw()
    }
    private fun selectedAction() {
        if(!expanded) return
        val visible=sceneState.value.card
        val card=cards().firstOrNull { it.id==visible.id } ?: return
        if(card.id=="stopwatch") {
            collapseManual()
            CapsuleRuntime.onOpenStopwatch?.invoke()
        } else if(card.action!=null) {
            collapseManual()
            openSource(card.action)
        } else if(card.pkg.isNotBlank()) {
            val launch=packageManager.getLaunchIntentForPackage(card.pkg) ?: return
            collapseManual()
            openSource(PendingIntent.getActivity(this,0,launch,PendingIntent.FLAG_IMMUTABLE))
        } else if(card.media) {
            val pkg=controller?.packageName ?: return
            val launch=packageManager.getLaunchIntentForPackage(pkg) ?: return
            collapseManual()
            openSource(PendingIntent.getActivity(this,0,launch,PendingIntent.FLAG_IMMUTABLE))
        }
    }
    private fun mediaControl(command:Int) {
        val c=controller ?: return
        val available=c.playbackState?.actions ?: 0
        runCatching { when(command) {
            -1 -> if(available and PlaybackState.ACTION_SKIP_TO_PREVIOUS!=0L) c.transportControls.skipToPrevious()
            1 -> if(available and PlaybackState.ACTION_SKIP_TO_NEXT!=0L) c.transportControls.skipToNext()
            0 -> if(c.playbackState?.state==PlaybackState.STATE_PLAYING) {
                if(available and (PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE)!=0L) c.transportControls.pause()
            } else if(available and (PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PLAY_PAUSE)!=0L) c.transportControls.play()
        } }
    }
    private fun openSource(action:PendingIntent) {
        runCatching {
            val mode=if(Build.VERSION.SDK_INT>=36) ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS else ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
            action.send(ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(mode).toBundle())
        }.onFailure { Toast.makeText(this,"This action is no longer available",Toast.LENGTH_SHORT).show() }
    }
    // Fit an independent transparent pixel below the status bar. Camera-sized accessibility
    // windows receive clipped insets and can report hidden bars even on Home.
    private fun observeStatusBar() {
        if(barProbe != null) return
        if(!Settings.canDrawOverlays(this)) return
        val display = getSystemService(android.hardware.display.DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY) ?: return
        val probeContext = createDisplayContext(display).createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,null)
        val manager = probeContext.getSystemService(WindowManager::class.java)
        val probe = View(probeContext)
        val lp = windowParams(false).apply {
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
            if(probe.isAttachedToWindow && probe === barProbe) {
                probe.getLocationOnScreen(location)
                val hidden = location[1] <= manager.currentWindowMetrics.bounds.top
                if(!hidden) barObserved=true
                if(hidden != barHidden) { barHidden=hidden; handler.post { redraw() } }
            }
        }
        barProbe = probe
        probeManager=manager
        runCatching { manager.addView(probe,lp) }.onFailure { barProbe=null; probeManager=null }
    }
    private fun removePill() {
        headPressed=false
        barProbe?.let { runCatching { probeManager?.removeView(it) } }
        probeManager=null
        barObserved=false
        barProbe=null
        barHidden=false
        immersive=false
        removePanel()
        view?.let { root -> root.disposeComposition(); runCatching { wm.removeView(root) } }
        view=null; params=null; largeHost=false; currentProgress=0f
    }
    private fun formatTime(ms:Long):String { val s=(ms/1000).coerceAtLeast(0); return "%02d:%02d".format(s/60,s%60) }
    private fun Int.dp()=(this*resources.displayMetrics.density).roundToInt()
    override fun onBind(intent:Intent?):IBinder?=null
    override fun onDestroy() {
        runCatching { getSystemService(android.hardware.camera2.CameraManager::class.java).unregisterAvailabilityCallback(cameraAvailability) }
        handler.removeCallbacksAndMessages(null); scope.cancel(); removePill()
        runCatching { unregisterReceiver(receiver) }; controller?.unregisterCallback(mediaCallback)
        sessionManager?.let { runCatching { it.removeOnActiveSessionsChangedListener(sessionListener) } }
        life.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_DESTROY)
        super.onDestroy()
    }
}