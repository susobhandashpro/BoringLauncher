package com.susobhandash.utilities.capsule

import android.animation.ValueAnimator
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

private data class ActivityCard(val id: String,val label: String,val title: String,val detail: String,
    val action: PendingIntent? = null,val progress: Float? = null,val timerEnd: Long? = null,val timerStart: Long? = null,val media: Boolean = false)

class CapsuleService: Service() {
    private val scope = CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var wm: WindowManager
    private var view: PillView? = null
    private var params: WindowManager.LayoutParams? = null
    private var expanded = false
    private var manual = false
    private var index = 0
    private var transient: ActivityCard? = null
    private var lastPreviewAt = 0L
    private var queued: ActivityCard? = null
    private var level = 0
    private var charging = false
    private var initializedBattery = false
    private var batteryDetail = "Battery level"
    private var controller: MediaController? = null
    private var sessionManager: MediaSessionManager? = null
    private var mediaTitle = ""
    private var suppressed = true
    private val collapse = Runnable { if(!manual) { expanded = false; transient = null; redraw() } }
    private val drain = Runnable { val card=queued; queued=null; if(card!=null && !manual) preview(card) }
    private val mediaCallback = object: MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) { onMediaChanged() }
        override fun onPlaybackStateChanged(state: PlaybackState?) { onMediaChanged() }
        override fun onSessionDestroyed() { bindMedia(emptyList()) }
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
        scope.launch { CapsuleRuntime.policy.collectLatest { p ->
            if(!p.allowed) { handler.removeCallbacks(collapse); handler.removeCallbacks(drain); queued=null; transient=null; expanded=false; manual=false; removePill() }
            suppressed = !p.allowed
            redraw()
        } }
        scope.launch { CapsuleRuntime.events.collect { event ->
            val n=event.notice
            val prefs=CapsuleRuntime.prefs(this@CapsuleService)
            if(!prefs.getBoolean("notifications",true) || n.pkg in prefs.getStringSet("blocked",emptySet()).orEmpty()) return@collect
            if(n.timer || n.delivery || !n.ongoing) preview(card(n))
        } }
        scope.launch { CapsuleRuntime.notices.collect { redraw() } }
        scope.launch {
            while(isActive) {
                if(!Settings.canDrawOverlays(this@CapsuleService)) { stopSelf(); break }
                if(getSystemService(PowerManager::class.java).isInteractive) { syncMedia(); redraw() }
                else removePill()
                delay(if(expanded && allowed()) 1000 else 5000)
            }
        }
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if(intent?.action=="STOP") { CapsuleRuntime.prefs(this).edit().putBoolean("enabled",false).apply(); stopSelf(); return START_NOT_STICKY }
        if(!CapsuleRuntime.enabled(this) || !Settings.canDrawOverlays(this)) stopSelf()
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
        if(title.isNotBlank() && title!=mediaTitle && c?.playbackState?.state==PlaybackState.STATE_PLAYING)
            preview(ActivityCard("media","Music",title,c.metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty(),c.sessionActivity,media=true))
        mediaTitle=title; redraw()
    }
    private fun allowed(): Boolean = !suppressed && CapsuleRuntime.policy.value.allowed &&
        CapsuleRuntime.enabled(this) && Settings.canDrawOverlays(this) &&
        getSystemService(PowerManager::class.java).isInteractive && !getSystemService(KeyguardManager::class.java).isKeyguardLocked
    private fun preview(card: ActivityCard) {
        if(!allowed()) return
        if(getSystemService(NotificationManager::class.java).currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL) return
        if(manual) return
        val now=SystemClock.uptimeMillis()
        // Keep one most-recent pending event; bursts cannot continually extend an open preview.
        if(now-lastPreviewAt < 5000) { queued=card; handler.removeCallbacks(drain); handler.postDelayed(drain,5000-(now-lastPreviewAt)); return }
        lastPreviewAt=now; transient=card; expanded=true
        handler.removeCallbacks(collapse); handler.postDelayed(collapse,2000); redraw()
    }
    private fun card(n: CapsuleNotice): ActivityCard {
        val hide=CapsuleRuntime.prefs(this).getBoolean("private",false)
        val max=n.progressMax ?: 0
        return ActivityCard(n.key,if(n.delivery) "${n.app} · Order" else n.app,if(hide) "New notification" else n.title,
            if(hide) "Tap Open to view in the app" else n.text + (if(n.delivery && System.currentTimeMillis()-n.updatedAt>300_000) " · Updated ${(System.currentTimeMillis()-n.updatedAt)/60_000}m ago" else ""),n.action,
            if(max>0 && n.progress!=null) (n.progress.toFloat()/max).coerceIn(0f,1f) else null,
            if(n.timer && n.countdown) n.whenMs else null,if(n.timer && !n.countdown) n.whenMs else null)
    }
    private fun cards(): List<ActivityCard> = buildList {
        val prefs=CapsuleRuntime.prefs(this@CapsuleService)
        val blocked=prefs.getStringSet("blocked",emptySet()).orEmpty()
        val all=CapsuleRuntime.notices.value.values.filter { it.pkg !in blocked && prefs.getBoolean("notifications",true) }
        all.filter { !it.terminalDelivery && (if(it.timer) !it.countdown || it.whenMs>System.currentTimeMillis() else it.delivery && System.currentTimeMillis()-it.updatedAt < 6*3_600_000L) }.sortedByDescending { it.updatedAt }.forEach { add(card(it)) }
        controller?.let { c ->
            val state=c.playbackState?.state
            if(state==PlaybackState.STATE_PLAYING || state==PlaybackState.STATE_PAUSED) add(ActivityCard("media","Music",c.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "Media playback",
                c.metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty(),c.sessionActivity,media=true))
        }
        if(charging) add(ActivityCard("charge","Charging","$level%",batteryDetail))
        CapsuleRuntime.policy.value.stopwatchMs?.let { add(ActivityCard("stopwatch","Stopwatch",formatTime(it),"Running stopwatch")) }
        all.filter { !it.timer && !it.delivery && !it.ongoing }.sortedByDescending { it.updatedAt }.take(5).forEach { add(card(it)) }
    }
    private fun redraw() {
        if(!allowed()) { removePill(); return }
        val activities=cards()
        index=index.coerceIn(0,maxOf(0,activities.lastIndex))
        val selected=transient ?: activities.getOrNull(index) ?: ActivityCard("idle","Status","No active activities","Charging, music, timers and notifications appear here")
        if(view==null) {
            val v=PillView(); view=v
            val lp=WindowManager.LayoutParams(144.dp(),36.dp(),WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT)
            lp.gravity=Gravity.TOP or Gravity.CENTER_HORIZONTAL
            lp.layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            params=lp
            v.prepare()
            runCatching { wm.addView(v,lp) }.onFailure { view=null; stopSelf() }
        }
        view?.update(selected,activities.size)
    }
    private fun removePill() { view?.let { runCatching { wm.removeView(it) } }; view=null; params=null }
    private fun openSource(action: PendingIntent) {
        runCatching {
            val mode=if(Build.VERSION.SDK_INT>=36) ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS else ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
            action.send(ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(mode).toBundle())
        }.onFailure { Toast.makeText(this,"Open the source app to continue",Toast.LENGTH_SHORT).show() }
    }
    private fun toggle() {
        handler.removeCallbacks(collapse); transient=null
        expanded=!expanded; manual=expanded; redraw()
    }
    private fun formatTime(ms: Long): String { val seconds=(ms/1000).coerceAtLeast(0); return "%02d:%02d".format(seconds/60,seconds%60) }
    private fun Int.dp()=(this*resources.displayMetrics.density).roundToInt()
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null); scope.cancel(); removePill()
        runCatching { unregisterReceiver(receiver) }; controller?.unregisterCallback(mediaCallback)
        sessionManager?.let { runCatching { it.removeOnActiveSessionsChangedListener(sessionListener) } }
        super.onDestroy()
    }
    private inner class PillView: View(this@CapsuleService) {
        private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
        private var card=ActivityCard("idle","Status","","")
        private var count=0
        private var downX=0f; private var downY=0f
        private var animator: ValueAnimator?=null
        private var targetExpanded: Boolean?=null
        private var progress=0f
        private var downProgress=0f
        private var tracking=false
        private var velocity: VelocityTracker?=null
        private fun geometry() {
            val lp=params ?: return
            val metrics=wm.maximumWindowMetrics
            val screen=metrics.bounds.width()
            val safe=metrics.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars() or WindowInsets.Type.displayCutout())
            val camera=metrics.windowInsets.displayCutout?.boundingRects?.firstOrNull { it.top<metrics.bounds.top+100.dp() }
            val compact=minOf(152.dp(),screen-24.dp())
            val wide=minOf(348.dp(),screen-24.dp())
            val anchor=(camera?.centerX()?.minus(metrics.bounds.left) ?: (screen/2)).coerceIn(compact/2+12.dp(),screen-compact/2-12.dp())
            lp.width=(compact+(wide-compact)*progress).roundToInt()
            lp.height=(36.dp()+152.dp()*progress).roundToInt()
            lp.x=((anchor-screen/2)*(1-progress)).roundToInt()
            lp.y=maxOf(safe.top,(camera?.bottom ?: 0)-metrics.bounds.top)+4.dp()
            if(isAttachedToWindow) runCatching { wm.updateViewLayout(this,lp) }
        }
        init { isClickable=true; isFocusable=true; importantForAccessibility=IMPORTANT_FOR_ACCESSIBILITY_YES }
        fun prepare() { geometry() }
        fun update(value: ActivityCard, size: Int) {
            card=value; count=size
            contentDescription=if(expanded) "${card.label}. ${card.title}. ${card.detail}. Tap lower area to open. Swipe up to collapse." else "${card.label}: ${card.title}. Tap to expand."
            if(targetExpanded!=expanded) {
                targetExpanded=expanded
                animator?.cancel()
                val from=progress
                val target=if(expanded) 1f else 0f
                val reduced=CapsuleRuntime.policy.value.reducedEffects || !ValueAnimator.areAnimatorsEnabled()
                animator=ValueAnimator.ofFloat(from,target).apply {
                    duration=if(reduced) 0 else (220+100*kotlin.math.abs(target-from)).toLong()
                    interpolator=android.view.animation.PathInterpolator(0.2f,0f,0f,1f)
                    addUpdateListener { progress=it.animatedValue as Float; geometry(); invalidate() }
                    start()
                }
            }
            if(animator?.isRunning!=true && !tracking) geometry()
            invalidate()
        }
        override fun onDraw(canvas: Canvas) {
            paint.alpha=255
            val d=resources.displayMetrics.density
            paint.shader=LinearGradient(0f,0f,0f,height.toFloat(),Color.rgb(18,21,28),Color.rgb(8,10,15),Shader.TileMode.CLAMP)
            paint.style=Paint.Style.FILL
            canvas.drawRoundRect(0f,0f,width.toFloat(),height.toFloat(),(18+10*progress)*d,(18+10*progress)*d,paint)
            paint.shader=null
            paint.color=Color.argb(95,130,145,170); paint.strokeWidth=0.7f*d; paint.style=Paint.Style.STROKE
            canvas.drawRoundRect(d/2,d/2,width-d/2,height-d/2,(18+10*progress)*d,(18+10*progress)*d,paint); paint.style=Paint.Style.FILL
            var contentAlpha=1f
            fun text(s:String,x:Float,y:Float,sp:Float,color:Int=Color.WHITE,bold:Boolean=false) {
                paint.color=color; paint.alpha=(255*contentAlpha).roundToInt(); paint.textSize=sp*resources.displayMetrics.scaledDensity; paint.typeface=if(bold) Typeface.create("sans-serif",Typeface.BOLD) else Typeface.create("sans-serif",Typeface.NORMAL)
                val available=width-x-16*d
                var out=s.replace('\n',' ')
                while(out.isNotEmpty() && paint.measureText(out)>available) out=out.dropLast(1)
                if(out.length<s.length && out.length>2) out=out.dropLast(1)+"…"
                canvas.drawText(out,x,y,paint)
            }
            contentAlpha=(1-progress*2).coerceIn(0f,1f)
            if(contentAlpha>0f) text(if(card.id=="idle") "●  Status" else "●  ${card.label}",14*d,24*d,12f)
            if(progress<0.32f) return
            contentAlpha=((progress-0.32f)/0.68f).coerceIn(0f,1f)
            val accent=when { card.media -> Color.rgb(185,164,255); card.id=="charge" -> Color.rgb(106,225,180); card.timerEnd!=null -> Color.rgb(255,188,112); else -> Color.rgb(126,184,255) }
            paint.color=accent; paint.alpha=(255*contentAlpha).toInt()
            canvas.drawRoundRect(20*d,14*d,24*d,29*d,2*d,2*d,paint)
            text(card.label,32*d,28*d,12f,accent)
            text(card.title,20*d,57*d,18f,bold=true)
            val timing=card.timerEnd?.let { "Remaining ${formatTime(it-System.currentTimeMillis())}" }
                ?: card.timerStart?.let { "Elapsed ${formatTime(System.currentTimeMillis()-it)}" } ?: card.detail
            text(timing,20*d,85*d,13f,Color.LTGRAY)
            card.progress?.let { p -> paint.color=Color.DKGRAY; canvas.drawRoundRect(20*d,101*d,width-20*d,105*d,2*d,2*d,paint); paint.color=Color.WHITE; canvas.drawRoundRect(20*d,101*d,20*d+(width-40*d)*p,105*d,2*d,2*d,paint) }
            if(card.media) text("Previous     Play / Pause     Next",20*d,132*d,13f)
            else text(if(count>1) "‹  ${index+1} / $count activities  ›" else "Live activity",20*d,132*d,12f,Color.LTGRAY)
            text("Open app",20*d,168*d,13f,bold=true); text("Collapse",(width-95*d),168*d,12f,Color.LTGRAY)
        }
        override fun performClick(): Boolean { super.performClick(); toggle(); return true }
        override fun onInitializeAccessibilityNodeInfo(info: android.view.accessibility.AccessibilityNodeInfo) {
            super.onInitializeAccessibilityNodeInfo(info)
            info.className="android.widget.Button"
            if(expanded) {
                info.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(0x01190001,"Open source app"))
                if(count>1) info.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(0x01190002,"Next activity"))
                if(card.media) {
                    info.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(0x01190003,"Play or pause"))
                    info.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(0x01190004,"Previous track"))
                    info.addAction(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(0x01190005,"Next track"))
                }
            }
        }
        override fun performAccessibilityAction(action: Int, arguments: Bundle?): Boolean {
            val c=controller; val available=c?.playbackState?.actions ?: 0L
            when(action) {
                0x01190001 -> { card.action?.let { openSource(it) }; return true }
                0x01190002 -> { if(count>0) index=(index+1)%count; transient=null; manual=true; redraw(); return true }
                0x01190003 -> { if(c?.playbackState?.state==PlaybackState.STATE_PLAYING) { if(available and PlaybackState.ACTION_PAUSE !=0L) c.transportControls.pause() } else if(available and PlaybackState.ACTION_PLAY !=0L) c?.transportControls?.play(); return true }
                0x01190004 -> { if(available and PlaybackState.ACTION_SKIP_TO_PREVIOUS !=0L) c?.transportControls?.skipToPrevious(); return true }
                0x01190005 -> { if(available and PlaybackState.ACTION_SKIP_TO_NEXT !=0L) c?.transportControls?.skipToNext(); return true }
            }
            return super.performAccessibilityAction(action,arguments)
        }
        override fun onTouchEvent(event: android.view.MotionEvent): Boolean {
            when(event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX=event.rawX; downY=event.rawY; downProgress=progress; tracking=false
                    velocity?.recycle(); velocity=VelocityTracker.obtain().also { it.addMovement(event) }
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    velocity?.addMovement(event)
                    val dy=event.rawY-downY; val dx=event.rawX-downX
                    if(kotlin.math.abs(dy)>10.dp() && kotlin.math.abs(dy)>kotlin.math.abs(dx)) {
                        tracking=true; manual=true; handler.removeCallbacks(collapse); animator?.cancel()
                        progress=(downProgress+dy/152.dp()).coerceIn(0f,1f)
                        geometry(); invalidate()
                    }
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    velocity?.addMovement(event); velocity?.computeCurrentVelocity(1000)
                    val speed=velocity?.yVelocity ?: 0f
                    velocity?.recycle(); velocity=null
                    if(tracking) {
                        tracking=false
                        expanded=if(kotlin.math.abs(speed)>600.dp()) speed>0 else progress>0.45f
                        manual=expanded; transient=null; targetExpanded=null; redraw(); return true
                    }
                    val dx=event.rawX-downX; val dy=event.rawY-downY
                    paint.alpha=255
            val d=resources.displayMetrics.density
                    if(dy < -30*d) { expanded=false; manual=false; transient=null; handler.removeCallbacks(collapse); redraw(); return true }
                    if(abs(dx)>40*d && count>1) { transient=null; index=(index+(if(dx<0) 1 else -1)+count)%count; manual=true; expanded=true; redraw(); return true }
                    if(!expanded) { performClick(); return true }
                    manual=true; handler.removeCallbacks(collapse)
                    if(event.y>145*d) {
                        if(event.x>width/2) { expanded=false; manual=false; transient=null; redraw() }
                        else card.action?.let { openSource(it) }
                    } else if(card.media && event.y>108*d) {
                        val c=controller; val actions=c?.playbackState?.actions ?: 0
                        when {
                            event.x<width/3 && actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS != 0L -> c?.transportControls?.skipToPrevious()
                            event.x>width*2/3 && actions and PlaybackState.ACTION_SKIP_TO_NEXT != 0L -> c?.transportControls?.skipToNext()
                            event.x in width/3f..width*2/3f -> {
                                if(c?.playbackState?.state==PlaybackState.STATE_PLAYING && actions and PlaybackState.ACTION_PAUSE != 0L) c.transportControls.pause()
                                else if(actions and PlaybackState.ACTION_PLAY != 0L) c?.transportControls?.play()
                            }
                        }
                    }
                    return true
                }
                MotionEvent.ACTION_CANCEL -> { velocity?.recycle(); velocity=null; if(tracking) { tracking=false; expanded=downProgress>0.5f; manual=expanded; targetExpanded=null; redraw() }; return true }
            }
            return true
        }
        override fun onDetachedFromWindow() { velocity?.recycle(); velocity=null; animator?.cancel(); super.onDetachedFromWindow() }
    }
}