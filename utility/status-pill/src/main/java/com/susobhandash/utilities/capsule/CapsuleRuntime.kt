package com.susobhandash.utilities.capsule

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.StatusBarNotification
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

data class CapsulePolicy(
    val allowed: Boolean = false,
    val reducedEffects: Boolean = false,
    val stopwatchMs: Long? = null,
    val stopwatchRunning: Boolean = false
)

data class ClockMetric(val countdown: Boolean, val zeroElapsed: Long?, val pausedMs: Long?) {
    fun valueMs(): Long {
        pausedMs?.let { return it }
        val delta = SystemClock.elapsedRealtime() - (zeroElapsed ?: return 0)
        return if (countdown) -delta else delta
    }
}

@android.annotation.TargetApi(37)
private fun readClockMetric(context: Context, n: Notification): ClockMetric? {
    val style = Notification.Builder.recoverBuilder(context, n).style as? Notification.MetricStyle ?: return null
    val metric = (style.criticalMetric?.value as? Notification.Metric.TimeDifference)
        ?: style.metrics.firstNotNullOfOrNull { it.value as? Notification.Metric.TimeDifference } ?: return null
    val paused = metric.pausedDuration?.toMillis()
    val base = metric.zeroElapsedRealtime ?: metric.zeroTime?.let {
        SystemClock.elapsedRealtime() + it.toEpochMilli() - System.currentTimeMillis()
    }
    return if (paused != null || base != null) ClockMetric(metric.isTimer, base, paused) else null
}

@android.annotation.TargetApi(36)
private fun readPromotedFlag(n: Notification): Boolean {
    val promoted = (n.flags and Notification.FLAG_PROMOTED_ONGOING) != 0
    val promotable = runCatching { n.hasPromotableCharacteristics() }.getOrDefault(false)
    return promoted || promotable
}

@android.annotation.TargetApi(36)
private fun readShortCriticalText(n: Notification): String? {
    return runCatching { n.shortCriticalText }.getOrNull()?.takeIf { it.isNotBlank() }
        ?: n.extras?.getCharSequence("android.shortCriticalText")?.toString()?.takeIf { it.isNotBlank() }
}

@android.annotation.TargetApi(36)
private fun readProgressStyle(sourceContext: Context, n: Notification): CapsuleProgress? {
    val style = runCatching {
        Notification.Builder.recoverBuilder(sourceContext, n).style as? Notification.ProgressStyle
    }.getOrNull() ?: return null
    val segments = style.progressSegments.orEmpty().mapNotNull { seg ->
        if (seg.length > 0) ProgressSegment(seg.length, seg.color) else null
    }
    val points = style.progressPoints.orEmpty().map { pt ->
        ProgressPoint(pt.position, pt.color)
    }
    val segmentSum = segments.sumOf { it.length }
    val rawMax = runCatching { style.progressMax }.getOrDefault(0)
    val max = if (segmentSum > 0) segmentSum else rawMax
    val tracker = runCatching { style.progressTrackerIcon?.loadDrawable(sourceContext)?.toBitmap(64, 64) }.getOrNull()
    val startIcon = runCatching { style.progressStartIcon?.loadDrawable(sourceContext)?.toBitmap(48, 48) }.getOrNull()
    val endIcon = runCatching { style.progressEndIcon?.loadDrawable(sourceContext)?.toBitmap(48, 48) }.getOrNull()
    val indeterminate = runCatching { style.isProgressIndeterminate }.getOrDefault(false)
    if (max <= 0 && !indeterminate && segments.isEmpty() && tracker == null) return null
    return CapsuleProgress(
        current = style.progress.coerceAtLeast(0),
        max = max.coerceAtLeast(0),
        indeterminate = indeterminate,
        segments = segments,
        points = points,
        trackerIcon = tracker,
        startIcon = startIcon,
        endIcon = endIcon
    )
}

private fun extractCompactEta(title: String, text: String): String? {
    val combined = "$title $text"
    Regex("\\b(\\d+\\s*(?:min|mins|hr|hrs|h|m|sec|s))\\b", RegexOption.IGNORE_CASE)
        .find(combined)?.let { return it.groupValues[1].replace(" ", "") }
    return null
}

data class CapsuleNotice(
    val key: String,
    val pkg: String,
    val app: String,
    val title: String,
    val text: String,
    val whenMs: Long,
    val ongoing: Boolean,
    val timer: Boolean,
    val countdown: Boolean,
    val progress: Int?,
    val progressMax: Int?,
    val action: PendingIntent?,
    val updatedAt: Long = System.currentTimeMillis(),
    val icon: Bitmap? = null,
    val largeIcon: Bitmap? = null,
    val actions: List<CapsuleAction> = emptyList(),
    val activity: String? = null,
    val mediaSession: Boolean = false,
    val clockMetric: ClockMetric? = null,
    val shortText: String? = null,
    val progressStyle: CapsuleProgress? = null,
    val promoted: Boolean = false,
    val mayAlert: Boolean = false,
    val navigation: Boolean = false,
    val incoming: Boolean = false
) {
    internal val deliverySource
        get() = pkg in setOf(
            "com.application.zomato",
            "in.swiggy.android",
            "in.swiggy.android.instamart",
            "com.swiggy.android",
            "com.swiggy.instamart",
            "com.grofers.customerapp",
            "com.blinkit.customerapp",
            "com.zeptoconsumerapp",
            "com.ubercab",
            "com.olacabs.customer",
            "com.rapido.passenger"
        )

    val liveInfo by lazy {
        if (mediaSession || activity in setOf("timer", "recording", "call")) null
        else LiveContext.resolve(
            pkg, "$title $text", shortText, navigation, deliverySource && (delivery || activity == "order"),
            progressStyle != null, progressStyle?.fraction, ongoing, promoted
        )
    }

    val isLiveProgress: Boolean
        get() = progressStyle != null || promoted || (ongoing && (progressMax ?: 0) > 0)

    val delivery: Boolean
        get() = isLiveProgress || (deliverySource && (
            ongoing ||
                (progressMax ?: 0) > 0 ||
                Regex(
                    "out for delivery|arriving|preparing your|packing your|order has|order is|picked up|on the way|delivered|order cancelled",
                    RegexOption.IGNORE_CASE
                ).containsMatchIn("$title $text")
            ))

    val transferComplete: Boolean
        get() = !deliverySource && !navigation && !mediaSession && (activity == null || activity == "order") &&
            progressStyle?.fraction == 1f

    val delivered: Boolean
        get() = deliverySource && Regex(
            """\b(order (?:has been |is )?delivered|successfully delivered|delivery completed)\b""",
            RegexOption.IGNORE_CASE
        ).containsMatchIn("$title $text")

    val terminalDelivery: Boolean
        get() = deliverySource && Regex(
            "order (has been |is )?delivered|successfully delivered|delivery completed|order cancelled|order canceled",
            RegexOption.IGNORE_CASE
        ).containsMatchIn("$title $text")

    val signature: String get() = "$title|$text"
}

enum class PillFinish(val caption: String) {
    TRANSFER("Done"), TIMER("Time’s up"), STOPPED("Stopped"), CALL("Ended"),
    FULL("100%"), DELIVERY("Delivered"), AUDIO("Connected")
}

data class NoticeEvent(val notice: CapsuleNotice, val finish: PillFinish? = null)

/** Host-supplied policy and Android adapters; no launcher class references. */
object CapsuleRuntime {
    var stopwatchControl: ((lap: Boolean) -> Unit)? = null
    var onOpenStopwatch: (() -> Unit)? = null
    var dismissNotice: ((key: String) -> Unit)? = null
    val launcherVisible = MutableStateFlow(false)
    val hostRevision = MutableStateFlow(0L)
    private var accessibility = java.lang.ref.WeakReference<android.accessibilityservice.AccessibilityService>(null)

    fun attachAccessibility(service: android.accessibilityservice.AccessibilityService) {
        accessibility = java.lang.ref.WeakReference(service)
        hostRevision.value++
    }

    fun detachAccessibility(service: android.accessibilityservice.AccessibilityService) {
        if (accessibility.get() === service) {
            accessibility.clear()
            hostRevision.value++
        }
    }

    fun hasAccessibilityHost() = accessibility.get() != null
    fun accessibilityHost(context: Context): android.accessibilityservice.AccessibilityService? =
        if (prefs(context).getBoolean("accessibility_overlay", false)) accessibility.get() else null

    fun setAccessibilityOverlay(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean("accessibility_overlay", value).apply()
        hostRevision.value++
    }

    fun offsetXdp(context: Context): Int = prefs(context).getInt("offset_x_dp", 0).coerceIn(-160, 160)
    fun offsetYdp(context: Context): Int = prefs(context).getInt("offset_y_dp", 0).coerceIn(-80, 160)
    fun widthPercent(context: Context): Int = prefs(context).getInt("width_pct", 100).coerceIn(70, 160)

    fun setManualGeometry(
        context: Context,
        offsetXdp: Int = offsetXdp(context),
        offsetYdp: Int = offsetYdp(context),
        widthPct: Int = widthPercent(context)
    ) {
        prefs(context).edit()
            .putInt("offset_x_dp", offsetXdp.coerceIn(-160, 160))
            .putInt("offset_y_dp", offsetYdp.coerceIn(-80, 160))
            .putInt("width_pct", widthPct.coerceIn(70, 160))
            .apply()
        hostRevision.value++
    }

    fun expandedStyle(context: Context): PillExpandedStyle =
        PillExpandedStyle.fromId(prefs(context).getString("expanded_style", PillExpandedStyle.BLACK.id))

    fun setExpandedStyle(context: Context, style: PillExpandedStyle) {
        prefs(context).edit().putString("expanded_style", style.id).apply()
        hostRevision.value++
    }

    fun showActivityRing(context: Context): Boolean =
        prefs(context).getBoolean("show_activity_ring", true)

    fun setShowActivityRing(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean("show_activity_ring", value).apply()
        hostRevision.value++
    }

    fun canRender(context: Context) = Settings.canDrawOverlays(context) || accessibilityHost(context) != null
    val appearance = MutableStateFlow(CapsuleAppearance())
    val policy = MutableStateFlow(CapsulePolicy())
    val notices = MutableStateFlow<Map<String, CapsuleNotice>>(emptyMap())
    val events = MutableSharedFlow<NoticeEvent>(extraBufferCapacity = 32)
    var listenerComponent: ComponentName? = null
    private val iconCache = android.util.LruCache<String, Bitmap>(32)

    // Trim transparent padding once per package. Keep aspect ratio and a small optical margin.
    internal fun sourceIcon(context: Context, pkg: String): Bitmap? =
        iconCache.get(pkg) ?: runCatching {
            context.packageManager.getApplicationIcon(pkg).toBitmap(64, 64).let { image ->
                if (image.config == Bitmap.Config.HARDWARE) return@let image
                val pixels = IntArray(64 * 64)
                image.getPixels(pixels, 0, 64, 0, 0, 64, 64)
                val bounds = android.graphics.Rect()
                pixels.forEachIndexed { i, argb ->
                    if ((argb ushr 24) >= 32) {
                        val x = i % 64
                        val y = i / 64
                        bounds.union(x, y, x + 1, y + 1)
                    }
                }
                val side = (maxOf(bounds.width(), bounds.height()) + 4).coerceIn(32, 64)
                if (side == 64 || bounds.isEmpty) image else Bitmap.createBitmap(
                    image, (bounds.centerX() - side / 2).coerceIn(0, 64 - side),
                    (bounds.centerY() - side / 2).coerceIn(0, 64 - side), side, side
                )
            }.also { iconCache.put(pkg, it) }
        }.getOrNull()

    fun prefs(context: Context) = context.getSharedPreferences("status_pill", Context.MODE_PRIVATE)
    fun enabled(context: Context) = prefs(context).getBoolean("enabled", false)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean("enabled", enabled).apply()
        if (enabled) start(context) else context.stopService(Intent(context, CapsuleService::class.java))
    }

    fun start(context: Context) {
        if (enabled(context) && canRender(context)) {
            runCatching { ContextCompat.startForegroundService(context, Intent(context, CapsuleService::class.java)) }
        }
    }

    fun posted(context: Context, sbn: StatusBarNotification, alert: Boolean) {
        if (sbn.packageName == context.packageName) return
        val n = sbn.notification
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val e = n.extras ?: return
        val title = e.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val body = (e.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: e.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
        val text = if (n.category == Notification.CATEGORY_NAVIGATION) {
            listOf(body, e.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty())
                .filter { it.isNotBlank() }.distinct().joinToString(" · ")
        } else body
        val chronometer = e.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false) && n.`when` > 0

        val app = runCatching {
            context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(sbn.packageName, 0)).toString()
        }.getOrDefault(sbn.packageName)
        val sourceContext = runCatching { context.createPackageContext(sbn.packageName, 0) }.getOrDefault(context)

        val metric = if (Build.VERSION.SDK_INT >= 37 && e.getString(Notification.EXTRA_TEMPLATE) == "android.app.Notification\$MetricStyle") {
            runCatching { readClockMetric(sourceContext, n) }.getOrNull()
        } else null

        val promoted = if (Build.VERSION.SDK_INT >= 36) readPromotedFlag(n) else false
        val shortCriticalText = if (Build.VERSION.SDK_INT >= 36) readShortCriticalText(n) else null
        val progressStyle = if (Build.VERSION.SDK_INT >= 36) {
            val isProgressTemplate = e.getString(Notification.EXTRA_TEMPLATE) == "android.app.Notification\$ProgressStyle"
            if (isProgressTemplate || promoted) readProgressStyle(sourceContext, n) else null
        } else null

        val rawProgress = if (e.containsKey(Notification.EXTRA_PROGRESS)) e.getInt(Notification.EXTRA_PROGRESS) else null
        val rawProgressMax = if (e.containsKey(Notification.EXTRA_PROGRESS_MAX)) e.getInt(Notification.EXTRA_PROGRESS_MAX) else null
        val rawIndeterminate = e.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)

        val effectiveProgress = progressStyle ?: if (rawProgressMax != null && rawProgressMax > 0 && rawProgress != null) {
            CapsuleProgress(current = rawProgress.coerceAtLeast(0), max = rawProgressMax, indeterminate = rawIndeterminate)
        } else null

        if (title.isBlank() && text.isBlank() && shortCriticalText.isNullOrBlank() && !chronometer && metric == null && effectiveProgress == null) return

        val largeIcon = runCatching {
            n.getLargeIcon()?.loadDrawable(sourceContext)?.toBitmap(96, 96)
        }.getOrNull()

        val mediaSession = e.containsKey(Notification.EXTRA_MEDIA_SESSION) || n.category == Notification.CATEGORY_TRANSPORT
        val isOngoing = (n.flags and Notification.FLAG_ONGOING_EVENT) != 0

        val activity = when {
            n.category == Notification.CATEGORY_CALL -> "call"
            isOngoing && n.category != Notification.CATEGORY_TRANSPORT &&
                Regex("\\b(recording|recorder|voice memo)\\b", RegexOption.IGNORE_CASE)
                    .containsMatchIn("$app $title $text ${n.channelId.orEmpty()} ${sbn.packageName}") -> "recording"
            metric != null -> "timer"
            n.category == Notification.CATEGORY_STOPWATCH -> "timer"
            isOngoing && (sbn.packageName == "com.google.android.deskclock" || sbn.packageName == "com.android.deskclock") &&
                Regex("timer|stopwatch", RegexOption.IGNORE_CASE).containsMatchIn(n.channelId.orEmpty() + " " + title) -> "timer"
            (progressStyle != null || promoted || (isOngoing && n.category == Notification.CATEGORY_NAVIGATION)) && !mediaSession -> "order"
            else -> null
        }

        val resolvedShort = shortCriticalText ?: if (n.category != Notification.CATEGORY_NAVIGATION && effectiveProgress == null && (activity == "order" || isOngoing)) {
            extractCompactEta(title, text)
        } else null

        val notice = CapsuleNotice(
            key = sbn.key,
            pkg = sbn.packageName,
            app = app,
            title = title.ifBlank { shortCriticalText.orEmpty() }.take(160),
            text = text.take(400),
            whenMs = n.`when`,
            ongoing = isOngoing,
            timer = chronometer,
            countdown = e.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false),
            progress = progressStyle?.current ?: rawProgress,
            progressMax = progressStyle?.max ?: rawProgressMax,
            action = n.contentIntent,
            icon = sourceIcon(context, sbn.packageName),
            largeIcon = largeIcon,
            clockMetric = metric,
            mediaSession = mediaSession,
            activity = activity,
            shortText = resolvedShort?.take(16),
            progressStyle = effectiveProgress,
            promoted = promoted,
            mayAlert = alert,
            navigation = n.category == Notification.CATEGORY_NAVIGATION,
            incoming = e.getInt(Notification.EXTRA_CALL_TYPE, 0) == Notification.CallStyle.CALL_TYPE_INCOMING,
            actions = n.actions.orEmpty()
                .filter { it.actionIntent != null && it.remoteInputs.isNullOrEmpty() }
                .take(3)
                .map { a ->
                    CapsuleAction(
                        a.title.toString(),
                        a.actionIntent,
                        runCatching { a.getIcon()?.loadDrawable(sourceContext)?.toBitmap(48, 48) }.getOrNull()
                    )
                }
        )

        val previous = notices.value[sbn.key]
        notices.value = (notices.value + (sbn.key to notice)).entries
            .sortedByDescending { it.value.updatedAt }
            .take(60)
            .associate { it.toPair() }

        // Snapshot imports and muted providers must never replay past alerts.
        if (!alert) return
        val finish = when {
            previous == null -> null
            notice.delivered && !previous.delivered && previous.delivery -> PillFinish.DELIVERY
            notice.transferComplete && !previous.transferComplete && previous.isLiveProgress &&
                !Regex("""\b(failed|cancelled|canceled|error)\b""", RegexOption.IGNORE_CASE)
                    .containsMatchIn("$title $text") -> PillFinish.TRANSFER
            else -> null
        }
        if (finish != null) {
            events.tryEmit(NoticeEvent(notice, finish))
            return
        }
        if (notice.transferComplete || notice.terminalDelivery) return
        val changed = when {
            notice.activity in setOf("call", "timer", "recording") || notice.timer ->
                previous == null || previous.activity != notice.activity
            notice.delivery || notice.activity == "order" ->
                previous == null || (notice.deliverySource && previous.text != notice.text)
            else -> previous?.signature != notice.signature
        }
        if (changed) events.tryEmit(NoticeEvent(notice))
    }

    fun removed(key: String, appEnded: Boolean = false) {
        val old = notices.value[key] ?: return
        notices.value = notices.value - key
        if (!appEnded || !old.mayAlert) return
        when {
            old.activity == "call" && !old.incoming && old.ongoing ->
                events.tryEmit(NoticeEvent(old, PillFinish.CALL))
            old.clockMetric?.countdown == true || (old.timer && old.countdown) -> {
                val remaining = old.clockMetric?.valueMs() ?: (old.whenMs - System.currentTimeMillis())
                if (remaining >= -2500L) events.tryEmit(NoticeEvent(old, if (remaining > 0L) PillFinish.STOPPED else PillFinish.TIMER))
            }
        }
    }

    fun clearNotices() {
        notices.value = emptyMap()
    }
}
