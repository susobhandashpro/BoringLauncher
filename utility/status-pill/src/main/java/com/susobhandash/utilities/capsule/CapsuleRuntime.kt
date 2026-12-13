package com.susobhandash.utilities.capsule

import androidx.core.graphics.drawable.toBitmap
import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.StatusBarNotification
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

data class CapsulePolicy(val allowed: Boolean = false, val reducedEffects: Boolean = false, val stopwatchMs: Long? = null, val stopwatchRunning:Boolean=false)
data class ClockMetric(val countdown:Boolean, val zeroElapsed:Long?, val pausedMs:Long?) {
    fun valueMs():Long {
        pausedMs?.let { return it }
        val delta = android.os.SystemClock.elapsedRealtime() - (zeroElapsed ?: return 0)
        return if(countdown) -delta else delta
    }
}

@android.annotation.TargetApi(37)
private fun readClockMetric(context:Context, n:Notification):ClockMetric? {
    val style = Notification.Builder.recoverBuilder(context,n).style as? Notification.MetricStyle ?: return null
    val metric = (style.criticalMetric?.value as? Notification.Metric.TimeDifference)
        ?: style.metrics.firstNotNullOfOrNull { it.value as? Notification.Metric.TimeDifference } ?: return null
    val paused = metric.pausedDuration?.toMillis()
    val base = metric.zeroElapsedRealtime ?: metric.zeroTime?.let {
        android.os.SystemClock.elapsedRealtime() + it.toEpochMilli() - System.currentTimeMillis()
    }
    return if(paused!=null || base!=null) ClockMetric(metric.isTimer,base,paused) else null
}
data class CapsuleNotice(val key: String, val pkg: String, val app: String, val title: String, val text: String,
    val whenMs: Long, val ongoing: Boolean, val timer: Boolean, val countdown: Boolean,
    val progress: Int?, val progressMax: Int?, val action: PendingIntent?, val updatedAt: Long = System.currentTimeMillis(), val icon:android.graphics.Bitmap?=null, val actions:List<CapsuleAction> = emptyList(), val activity:String?=null, val mediaSession:Boolean=false,val clockMetric:ClockMetric?=null) {
    private val deliverySource get() = pkg in setOf("com.application.zomato", "in.swiggy.android", "in.swiggy.android.instamart", "com.swiggy.android", "com.swiggy.instamart", "com.grofers.customerapp", "com.blinkit.customerapp")
    val delivery get() = deliverySource && (ongoing || (progressMax ?: 0)>0 || Regex("out for delivery|arriving|preparing your|order has|order is|picked up|on the way|delivered|order cancelled",RegexOption.IGNORE_CASE).containsMatchIn("$title $text"))
    val terminalDelivery get() = delivery && Regex("order (has been |is )?delivered|successfully delivered|delivery completed|order cancelled|order canceled",RegexOption.IGNORE_CASE).containsMatchIn("$title $text")
    val signature get() = "$title|$text"
}
data class NoticeEvent(val notice: CapsuleNotice, val alert: Boolean)

/** Host-supplied policy and Android adapters; no launcher class references. */
object CapsuleRuntime {
    var stopwatchControl: ((lap:Boolean)->Unit)? = null
    var onOpenStopwatch: (()->Unit)? = null
    var dismissNotice: ((key:String)->Unit)? = null
    val launcherVisible = MutableStateFlow(false)
    val hostRevision=MutableStateFlow(0L)
    private var accessibility=java.lang.ref.WeakReference<android.accessibilityservice.AccessibilityService>(null)
    fun attachAccessibility(service:android.accessibilityservice.AccessibilityService) { accessibility=java.lang.ref.WeakReference(service); hostRevision.value++ }
    fun detachAccessibility(service:android.accessibilityservice.AccessibilityService) { if(accessibility.get()===service) { accessibility.clear();hostRevision.value++ } }
    fun hasAccessibilityHost()=accessibility.get()!=null
    fun accessibilityHost(context:Context):android.accessibilityservice.AccessibilityService? = if(prefs(context).getBoolean("accessibility_overlay",false)) accessibility.get() else null
    fun setAccessibilityOverlay(context:Context,value:Boolean) { prefs(context).edit().putBoolean("accessibility_overlay",value).apply();hostRevision.value++ }
    fun offsetXdp(context:Context):Int = prefs(context).getInt("offset_x_dp",0).coerceIn(-160,160)
    fun offsetYdp(context:Context):Int = prefs(context).getInt("offset_y_dp",0).coerceIn(-80,160)
    fun widthPercent(context:Context):Int = prefs(context).getInt("width_pct",100).coerceIn(70,160)
    fun setManualGeometry(context:Context,offsetXdp:Int=offsetXdp(context),offsetYdp:Int=offsetYdp(context),widthPct:Int=widthPercent(context)) {
        prefs(context).edit()
            .putInt("offset_x_dp",offsetXdp.coerceIn(-160,160))
            .putInt("offset_y_dp",offsetYdp.coerceIn(-80,160))
            .putInt("width_pct",widthPct.coerceIn(70,160))
            .apply()
        hostRevision.value++
    }
    fun canRender(context:Context)=Settings.canDrawOverlays(context) || accessibilityHost(context)!=null
    val appearance = MutableStateFlow(CapsuleAppearance())
    val policy = MutableStateFlow(CapsulePolicy())
    val notices = MutableStateFlow<Map<String,CapsuleNotice>>(emptyMap())
    val events = MutableSharedFlow<NoticeEvent>(extraBufferCapacity = 32)
    var listenerComponent: ComponentName? = null
    private val iconCache=android.util.LruCache<String,android.graphics.Bitmap>(32)
    private fun sourceIcon(context:Context,pkg:String):android.graphics.Bitmap? = iconCache.get(pkg) ?: runCatching { context.packageManager.getApplicationIcon(pkg).toBitmap(64,64).also { iconCache.put(pkg,it) } }.getOrNull()
    fun prefs(context: Context) = context.getSharedPreferences("status_pill",Context.MODE_PRIVATE)
    fun enabled(context: Context) = prefs(context).getBoolean("enabled",false)
    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean("enabled",enabled).apply()
        if(enabled) start(context) else context.stopService(Intent(context,CapsuleService::class.java))
    }
    fun start(context: Context) {
        if(enabled(context) && canRender(context))
            runCatching { ContextCompat.startForegroundService(context,Intent(context,CapsuleService::class.java)) }
    }
    fun posted(context: Context, sbn: StatusBarNotification, alert: Boolean) {
        if(sbn.packageName == context.packageName) return
        val n = sbn.notification
        if(n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val e = n.extras
        val title = e.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = (e.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: e.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
        val chronometer = e.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER,false) && n.`when`>0

        val app = runCatching { context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(sbn.packageName,0)).toString() }.getOrDefault(sbn.packageName)
        val sourceContext=runCatching { context.createPackageContext(sbn.packageName,0) }.getOrDefault(context)
        val metric = if(android.os.Build.VERSION.SDK_INT >= 37 && e.getString(Notification.EXTRA_TEMPLATE) == "android.app.Notification\$MetricStyle")
            runCatching { readClockMetric(sourceContext,n) }.getOrNull() else null
        if(title.isBlank() && text.isBlank() && !chronometer && metric==null) return
        val notice = CapsuleNotice(sbn.key,sbn.packageName,app,title.take(160),text.take(400),n.`when`,
            n.flags and Notification.FLAG_ONGOING_EVENT != 0,chronometer,
            e.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN,false),
            if(e.containsKey(Notification.EXTRA_PROGRESS)) e.getInt(Notification.EXTRA_PROGRESS) else null,
            if(e.containsKey(Notification.EXTRA_PROGRESS_MAX)) e.getInt(Notification.EXTRA_PROGRESS_MAX) else null,n.contentIntent,
            icon=sourceIcon(context,sbn.packageName),clockMetric=metric,
            mediaSession=e.containsKey(Notification.EXTRA_MEDIA_SESSION) || n.category==Notification.CATEGORY_TRANSPORT,
            activity=when {
                n.flags and Notification.FLAG_ONGOING_EVENT != 0 && n.category != Notification.CATEGORY_TRANSPORT &&
                    Regex("\\b(recording|recorder|voice memo)\\b",RegexOption.IGNORE_CASE).containsMatchIn("$app $title $text ${n.channelId.orEmpty()} ${sbn.packageName}") -> "recording"
                metric!=null -> "timer"
                n.category == Notification.CATEGORY_STOPWATCH -> "timer"
                n.flags and Notification.FLAG_ONGOING_EVENT != 0 && (sbn.packageName=="com.google.android.deskclock" || sbn.packageName=="com.android.deskclock") &&
                    Regex("timer|stopwatch",RegexOption.IGNORE_CASE).containsMatchIn(n.channelId.orEmpty()+" "+title) -> "timer"
                n.category == Notification.CATEGORY_CALL -> "call"
                else -> null
            },
            actions=n.actions.orEmpty().filter { it.actionIntent!=null && it.remoteInputs.isNullOrEmpty() }.take(3).map { a -> CapsuleAction(a.title.toString(),a.actionIntent,runCatching { a.getIcon()?.loadDrawable(sourceContext)?.let { it.toBitmap(48,48) } }.getOrNull()) })
        val previous = notices.value[sbn.key]
        notices.value = (notices.value + (sbn.key to notice)).entries.sortedByDescending { it.value.updatedAt }.take(60).associate { it.toPair() }
        val liveUpdate = notice.activity != null || notice.timer
        val changed = if(liveUpdate) previous == null || previous.activity != notice.activity || previous.whenMs != notice.whenMs else previous?.signature != notice.signature
        if(alert && changed) events.tryEmit(NoticeEvent(notice,true))
    }
    fun removed(key: String) { notices.value = notices.value - key }
    fun clearNotices() { notices.value = emptyMap() }
}