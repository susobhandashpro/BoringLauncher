package com.susobhandash.boringwidgets

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.susobhandash.utilities.usage.UsageBucket
import com.susobhandash.utilities.usage.UsageHistory
import com.susobhandash.utilities.usage.UsageReport
import kotlinx.coroutines.runBlocking
import java.text.NumberFormat
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

class InsightsProvider : LabProvider() {
    override fun act(context: Context, id: Int, action: String) {
        val preferences = prefs(context, id)
        when {
            action == "period" -> {
                val index = periods.indexOf(preferences.getInt("days", 7))
                preferences.edit().putInt("days", periods[(index + 1) % periods.size]).apply()
            }
            action == "refresh" -> {
                // Coalesce rapid taps across instances while still allowing a manual refresh.
                if (SystemClock.elapsedRealtime() - lastAttempt >= 5_000) lastAttempt = -1
            }
            action.startsWith("metric:") -> {
                Metric.entries.firstOrNull { it.action == action }?.let {
                    preferences.edit().putString("metric", it.name).apply()
                }
            }
        }
    }

    override fun render(context: Context, id: Int): RemoteViews {
        val preferences = prefs(context, id)
        val days = preferences.getInt("days", 7).takeIf { it in periods } ?: 7
        val metric = Metric.entries.firstOrNull {
            it.name == preferences.getString("metric", null)
        } ?: Metric.TIME
        val period = if (days == 1) "Today" else "${days}d"
        val height = android.appwidget.AppWidgetManager.getInstance(context)
            .getAppWidgetOptions(id).getInt(android.appwidget.AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
        val views = RemoteViews(context.packageName, R.layout.insights_widget).apply {
            if (height in 1..205) {
                setViewLayoutHeight(R.id.insights_heading, 26f, android.util.TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutHeight(R.id.insights_tabs, 28f, android.util.TypedValue.COMPLEX_UNIT_DIP)
            } else {
                setViewLayoutHeight(R.id.insights_heading, 36f, android.util.TypedValue.COMPLEX_UNIT_DIP)
                setViewLayoutHeight(R.id.insights_tabs, 34f, android.util.TypedValue.COMPLEX_UNIT_DIP)
            }
            setViewVisibility(R.id.insights_results, View.VISIBLE)
            setViewVisibility(R.id.insights_status, View.GONE)
            setViewVisibility(R.id.insights_tabs, View.VISIBLE)
            setViewVisibility(R.id.insights_period, View.VISIBLE)
            setTextViewText(R.id.insights_period, "$period ↻")
            setContentDescription(R.id.insights_period, "$period. Change reporting period")
            setOnClickPendingIntent(R.id.insights_period, click(context, id, "period"))
            setOnClickPendingIntent(R.id.insights_refresh, click(context, id, "refresh"))
            for (item in Metric.entries) {
                val selected = item == metric
                setTextColor(item.view, if (selected) 0xFFFFFFFF.toInt() else 0xFFB6B6BC.toInt())
                setContentDescription(item.view, if (selected) "${item.label}, selected" else item.label)
                setOnClickPendingIntent(item.view, click(context, id, item.action))
            }
        }

        val history = UsageHistory(context.applicationContext)
        val hasAccess = history.hasAccess()
        if (!hasAccess || !history.enabled) {
            lastAttempt = -1
            collectionError = null
            showStatus(
                views, context, id,
                if (!hasAccess) "Usage Access required" else "Collection paused",
                "Open Widget Lab to manage usage history",
            )
            return views
        }

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val snapshot = runCatching {
            runBlocking {
                val now = SystemClock.elapsedRealtime()
                if (lastAttempt < 0 || now - lastAttempt >= 30_000) {
                    collectionError = history.collect()
                    lastAttempt = SystemClock.elapsedRealtime()
                }
                val report = history.report(days)
                val trend = if (metric == Metric.TRENDS && report.buckets.isNotEmpty()) {
                    weeklyComparison(history.report(7, 1), history.report(7, 8), today, zone)
                } else null
                report to trend
            }
        }.getOrNull()

        if (snapshot == null) {
            showStatus(views, context, id, "History unavailable", "Unlock this device and refresh", hideControls = false)
            return views
        }
        val (report, trend) = snapshot
        val start = today.minusDays(days - 1L).atStartOfDay(zone).toInstant()
        val span = Duration.between(start, Instant.now()).toMillis()
        val coverage = when {
            collectionError != null -> "Saved history · refresh unavailable"
            report.observedMs + 60_000 < span -> "Local history · partial coverage"
            else -> "Local usage history"
        }
        val data = when (metric) {
            Metric.TIME, Metric.OPENS -> ranking(context, report, metric == Metric.OPENS)
            Metric.RHYTHM -> rhythm(report)
            Metric.TRENDS -> daily(report, days, today, trend.orEmpty())
        }
        if (data == null) {
            showStatus(
                views, context, id,
                if (collectionError == null) "No recorded activity" else "Usage unavailable",
                if (collectionError == null) "Try another period or refresh" else "Unlock this device and refresh",
                hideControls = false,
            )
            return views
        }

        views.setTextViewText(R.id.insights_value, data.value)
        views.setTextViewText(R.id.insights_unit, data.unit)
        views.setTextViewText(R.id.insights_details, data.details)
        views.setTextViewText(R.id.insights_coverage, coverage)
        val rows = data.rows
        val chart = if (rows == null) R.id.insights_chart else R.id.insights_ring
        listOf(R.id.insights_chart, R.id.insights_details).forEach {
            views.setViewVisibility(it, if (rows == null) View.VISIBLE else View.GONE)
        }
        listOf(R.id.insights_ring, R.id.insights_ranking).forEach {
            views.setViewVisibility(it, if (rows == null) View.GONE else View.VISIBLE)
        }
        if (rows != null) views.setRemoteAdapter(R.id.insights_ranking, rows)
        views.setImageViewBitmap(chart, data.bitmap)
        views.setContentDescription(chart, data.chartDescription)
        return views
    }

    private fun showStatus(
        views: RemoteViews,
        context: Context,
        id: Int,
        message: String,
        instruction: String,
        hideControls: Boolean = true,
    ) {
        views.setViewVisibility(R.id.insights_results, View.GONE)
        views.setViewVisibility(R.id.insights_status, View.VISIBLE)
        views.setTextViewText(R.id.insights_status_title, message)
        views.setTextViewText(R.id.insights_status_detail, instruction)
        val statusAction = if (hideControls) {
            PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        } else click(context, id, "refresh")
        views.setOnClickPendingIntent(R.id.insights_status, statusAction)
        views.setTextViewText(R.id.insights_coverage, "Usage Insights · local history")
        if (hideControls) {
            views.setViewVisibility(R.id.insights_tabs, View.GONE)
            views.setViewVisibility(R.id.insights_period, View.GONE)
        }
    }

    private fun ranking(context: Context, report: UsageReport, opens: Boolean): Result? {
        val ranked = report.buckets.groupingBy { it.pkg }.fold(0L) { total, bucket ->
            total + if (opens) bucket.visits.toLong() else bucket.millis
        }.entries.filter { it.value > 0 }
            .sortedWith(compareByDescending<Map.Entry<String, Long>> { it.value }.thenBy { it.key })
        if (ranked.isEmpty()) return null
        val total = ranked.sumOf { it.value }
        val count = ranked.size
        val rows = RemoteViews.RemoteCollectionItems.Builder().setViewTypeCount(1)
        ranked.take(10).forEachIndexed { index, (pkg, amount) ->
            val row = RemoteViews(context.packageName, R.layout.insights_row)
            val manager = context.packageManager
            val info = runCatching { manager.getApplicationInfo(pkg, 0) }.getOrNull()
            val name = info?.let { manager.getApplicationLabel(it) } ?: pkg.substringAfterLast('.')
            val icon = runCatching {
                val drawable = manager.getApplicationIcon(info ?: return@runCatching null)
                Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888).also {
                    drawable.setBounds(0, 0, 48, 48)
                    drawable.draw(Canvas(it))
                }
            }.getOrNull()
            row.setViewVisibility(R.id.app_icon, if (icon == null) View.GONE else View.VISIBLE)
            if (icon != null) row.setImageViewBitmap(R.id.app_icon, icon)
            row.setTextViewText(R.id.app_name, name)
            row.setTextViewText(R.id.app_value, if (opens) number(amount) else time(amount))
            row.setTextColor(R.id.app_value, colors[index % colors.size])
            row.setProgressBar(R.id.app_bar, 1000, (amount * 1000 / ranked.first().value).toInt(), false)
            rows.addItem(index.toLong(), row)
        }
        val topFive = ranked.take(colors.size).map { it.value }
        val remainder = total - topFive.sum()
        val values = if (remainder > 0) topFive + remainder else topFive
        return Result(
            if (opens) number(total) else time(total),
            if (opens) "foreground visits" else "foreground time",
            "",
            shareChart(values, total),
            "Share across $count ${if (count == 1) "app" else "apps"}, largest first", rows.build(),
        )
    }

    private fun rhythm(report: UsageReport): Result? {
        val hours = LongArray(24)
        for (bucket in report.buckets) hours[bucket.recordedTime().hour] += bucket.millis
        val peak = hours.indices.maxBy { hours[it] }
        if (hours[peak] == 0L) return null
        val hour = "%02d:00–%02d:00".format(peak, (peak + 1) % 24)
        val bars = hours.map { it.takeIf { value -> value > 0 } }
        return Result(
            time(hours[peak]), "peak hour",
            "$hour · total foreground time\n00:00 to 24:00",
            barChart(bars) { index ->
                colors[when (index) {
                    in 6..11 -> 0
                    in 12..17 -> 1
                    in 18..21 -> 2
                    else -> 3
                }]
            },
            "Foreground time by hour, from midnight to midnight. Peak $hour.",
        )
    }

    private fun daily(report: UsageReport, days: Int, today: LocalDate, trend: String): Result? {
        val byDate = report.buckets.groupingBy { it.recordedTime().toLocalDate() }
            .fold(0L) { sum, bucket -> sum + bucket.millis }
        val start = today.minusDays(days - 1L)
        val values = List(days) { byDate[start.plusDays(it.toLong())]?.takeIf { ms -> ms > 0 } }
        val recorded = values.count { it != null }
        if (recorded == 0) return null
        val dates = if (days == 1) today.format(dateLabel)
            else "${start.format(dateLabel)} – ${today.format(dateLabel)}"
        return Result(
            time(values.filterNotNull().sum()), "foreground time",
            "$dates · $recorded/$days days with activity\n$trend",
            barChart(values) { colors[0] },
            "Daily usage, $dates. Peak ${time(values.filterNotNull().max())}. Faint marks indicate no recorded activity.",
        )
    }

    private fun weeklyComparison(
        recent: UsageReport,
        earlier: UsageReport,
        today: LocalDate,
        zone: ZoneId,
    ): String {
        fun weekMillis(offset: Long): Long = Duration.between(
            today.minusDays(offset + 7).atStartOfDay(zone),
            today.minusDays(offset).atStartOfDay(zone),
        ).toMillis()

        if (recent.observedMs < weekMillis(0) - 3_600_000 ||
            earlier.observedMs < weekMillis(7) - 3_600_000
        ) return "Building weekly comparison"

        val previousTime = earlier.buckets.sumOf { it.millis }
        if (previousTime == 0L) return "No previous-week baseline"
        val change = ((recent.buckets.sumOf { it.millis } - previousTime) * 100.0 / previousTime).roundToInt()
        val sign = if (change >= 0) "+" else ""
        return "$sign$change% vs previous completed week"
    }

    private fun shareChart(values: List<Long>, total: Long): Bitmap {
        val bitmap = Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 20.8f
            strokeCap = Paint.Cap.ROUND
        }
        val bounds = RectF(11f, 11f, 149f, 149f)
        var angle = -90f
        values.forEachIndexed { index, value ->
            val sweep = (value.toDouble() / total * 360).toFloat()
            paint.color = colors.getOrElse(index) { 0xFF808087.toInt() }
            canvas.drawArc(bounds, angle, (sweep - 3f).coerceAtLeast(0f), false, paint)
            angle += sweep
        }
        return bitmap
    }

    private fun barChart(values: List<Long?>, color: (Int) -> Int): Bitmap {
        val bitmap = Bitmap.createBitmap(CHART_WIDTH, CHART_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val max = values.maxOf { it ?: 0L }.coerceAtLeast(1L)
        val bottom = CHART_HEIGHT - 5f
        val slot = CHART_WIDTH.toFloat() / values.size
        val width = (slot * .62f).coerceAtMost(36f)
        values.forEachIndexed { index, value ->
            val left = slot * (index + .5f) - width / 2
            val height = if (value == null) 4f else (value.toDouble() / max * (bottom - 4f)).toFloat().coerceAtLeast(4f)
            paint.color = if (value == null) 0x4DFFFFFF else color(index)
            canvas.drawRoundRect(left, bottom - height, left + width, bottom, 4f, 4f, paint)
        }
        return bitmap
    }

    private fun UsageBucket.recordedTime() =
        Instant.ofEpochMilli(hour).atOffset(ZoneOffset.ofTotalSeconds(offsetSeconds))

    private fun time(millis: Long): String {
        val minutes = millis / 60_000
        return when {
            millis in 1..59_999 -> "<1m"
            minutes >= 60 -> "${number(minutes / 60)}h ${number(minutes % 60)}m"
            else -> "${number(minutes)}m"
        }
    }

    private fun number(value: Long): String = NumberFormat.getIntegerInstance().format(value)

    private data class Result(
        val value: String,
        val unit: String,
        val details: String,
        val bitmap: Bitmap,
        val chartDescription: String,
        val rows: RemoteViews.RemoteCollectionItems? = null,
    )

    private enum class Metric(val label: String, val view: Int) {
        TIME("Time", R.id.insights_time),
        OPENS("Opens", R.id.insights_opens),
        RHYTHM("Rhythm", R.id.insights_rhythm),
        TRENDS("Trends", R.id.insights_trends);

        val action get() = "metric:$name"
    }

    private companion object {
        const val CHART_WIDTH = 384
        const val CHART_HEIGHT = 104
        val periods = listOf(1, 7, 30)
        val dateLabel: DateTimeFormatter get() = DateTimeFormatter.ofPattern("LLL d")
        val colors = intArrayOf(
            0xFF73B4FF.toInt(), 0xFFC2A6FF.toInt(), 0xFF70DBB9.toInt(), 0xFFFFAC82.toInt(), 0xFFFF8DB0.toInt(),
        )
        var lastAttempt = -1L
        var collectionError: String? = null
    }
}
