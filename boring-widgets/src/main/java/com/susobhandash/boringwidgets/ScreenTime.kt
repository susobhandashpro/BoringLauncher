package com.susobhandash.boringwidgets

import android.app.PendingIntent
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.provider.Settings
import android.text.Layout
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import com.susobhandash.utilities.usage.UsageHistory
import kotlinx.coroutines.runBlocking
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

internal const val PREF_SCREEN_TIME_GOAL = "screen_time_goal_minutes"

internal data class TodayUsageApp(
    val pkg: String,
    val label: String,
    val millis: Long
)

internal object TodayUsageReader {
    fun read(context: Context): Pair<Long, List<TodayUsageApp>>? {
        val history = UsageHistory(context.applicationContext)
        if (!history.hasAccess()) return null

        val zone = ZoneId.systemDefault()
        val startMs = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
        val nowMs = System.currentTimeMillis()
        val byPkg = LinkedHashMap<String, Long>()

        val report = runCatching {
            runBlocking {
                if (history.enabled) {
                    history.collect()
                    history.report(1)
                } else null
            }
        }.getOrNull()

        if (report != null && report.buckets.isNotEmpty()) {
            report.buckets.forEach { b ->
                byPkg[b.pkg] = (byPkg[b.pkg] ?: 0L) + b.millis
            }
        } else {
            val excluded = runCatching {
                context.packageManager.queryIntentActivities(
                    Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
                    0
                ).map { it.activityInfo.packageName }.toSet()
            }.getOrDefault(emptySet()) + setOf(context.packageName, "com.android.systemui")

            val stats = runCatching {
                context.getSystemService(UsageStatsManager::class.java)
                    ?.queryAndAggregateUsageStats(startMs, nowMs)
            }.getOrNull()

            stats?.values?.forEach { stat ->
                if (stat.packageName !in excluded && stat.totalTimeInForeground >= 10_000L) {
                    byPkg[stat.packageName] = stat.totalTimeInForeground
                }
            }
        }

        val pm = context.packageManager
        val list = byPkg.entries
            .filter { it.value >= 10_000L }
            .sortedByDescending { it.value }
            .take(5)
            .map { (pkg, ms) ->
                val label = runCatching {
                    val info = pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
                    pm.getApplicationLabel(info).toString()
                }.getOrDefault(pkg.substringAfterLast('.'))
                TodayUsageApp(pkg, label, ms)
            }
        val total = byPkg.values.sum()
        return total to list
    }

    fun progressBarBitmap(
        widthDp: Float,
        heightDp: Float,
        density: Float,
        ratio: Float,
        fillColor: Int,
        trackColor: Int
    ): Bitmap {
        val w = (widthDp * density).roundToInt().coerceAtLeast(32)
        val h = (heightDp * density).roundToInt().coerceAtLeast(8)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val radius = h / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = trackColor
        canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), radius, radius, paint)
        val fillW = (w * ratio.coerceIn(0f, 1f)).coerceAtLeast(if (ratio > 0f) h.toFloat() else 0f)
        if (fillW > 0f) {
            paint.color = fillColor
            canvas.drawRoundRect(RectF(0f, 0f, fillW.coerceAtMost(w.toFloat()), h.toFloat()), radius, radius, paint)
        }
        return bmp
    }
}

class ScreenTimeProvider : LabProvider() {
    override fun act(context: Context, id: Int, action: String) {
        // Re-render refreshes usage total cleanly.
    }

    override fun render(context: Context, id: Int): RemoteViews {
        val style = widgetStyle(context, id)
        val state = prefs(context, id)
        val goalMinutes = ScreenTimeBudgetCalculator.clampGoalMinutes(
            state.getInt(PREF_SCREEN_TIME_GOAL, ScreenTimeBudgetCalculator.DEFAULT_GOAL_MINUTES)
        )
        val isPreview = context is PreviewContext
        val configureTap = editor(context, id)
        val refreshTap = click(context, id, "refresh")
        val usageGrantTap = PendingIntent.getActivity(
            context,
            id * 31 + 61,
            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val todayData = if (isPreview) {
            val sampleTotal = 108L * 60_000L
            sampleTotal to listOf(
                TodayUsageApp("com.example.browser", "Browser", 44L * 60_000L),
                TodayUsageApp("com.example.docs", "Notes", 36L * 60_000L),
                TodayUsageApp("com.example.music", "Music", 28L * 60_000L)
            )
        } else {
            TodayUsageReader.read(context)
        }

        fun buildVariant(fallbackW: Float, fallbackH: Float): RemoteViews {
            val wDp = if (isPreview) fallbackW else style.targetWidthDp.coerceAtLeast(fallbackW * 0.8f)
            val hDp = if (isPreview) fallbackH else style.targetHeightDp.coerceAtLeast(fallbackH * 0.8f)
            val mini = wDp < 120f || hDp < 84f
            val compactRows = hDp < 135f
            val rv = dayCard(
                context = context,
                id = id,
                style = style,
                layout = R.layout.widget_screen_time,
                title = if (mini) "Budget" else "Screen Budget",
                titleSizeSp = if (mini) 13f else 15f,
                widthDp = wDp,
                heightDp = hDp
            )
            rv.setViewVisibility(R.id.st_header, if (mini && hDp < 72f) View.GONE else View.VISIBLE)
            rv.setOnClickPendingIntent(R.id.day_title, configureTap)

            if (todayData == null) {
                rv.setViewVisibility(R.id.st_content, View.GONE)
                rv.setViewVisibility(R.id.st_permission_box, View.VISIBLE)
                style.setFontText(
                    rv = rv,
                    imgViewId = R.id.st_perm_text,
                    text = if (mini) "Allow Usage" else "Tap to allow Usage Access",
                    role = FontRole.BODY,
                    color = style.accent,
                    sizeSp = if (mini) 11.5f else 13f,
                    maxWidthDp = (wDp.toInt() - 28).coerceIn(60, 220),
                    align = Layout.Alignment.ALIGN_CENTER,
                    bold = true
                )
                rv.setOnClickPendingIntent(R.id.st_permission_box, usageGrantTap)
                return rv
            }

            val (usedMs, apps) = todayData
            val summary = ScreenTimeBudgetCalculator.compute(usedMs, goalMinutes)
            val barColor = if (summary.isOverBudget) 0xFFFF6870.toInt() else style.accent
            val trackColor = if (style.isLight) 0x26000000 else 0x33FFFFFF
            val density = context.resources.displayMetrics.density

            rv.setViewVisibility(R.id.st_permission_box, View.GONE)
            rv.setViewVisibility(R.id.st_content, View.VISIBLE)
            rv.setOnClickPendingIntent(R.id.st_content, configureTap)
            rv.tint(R.id.st_refresh, style.secondary)
            rv.setOnClickPendingIntent(R.id.st_refresh, refreshTap)
            rv.setViewVisibility(R.id.st_refresh, if (mini) View.GONE else View.VISIBLE)

            style.setFontText(
                rv = rv,
                imgViewId = R.id.st_used,
                text = summary.usedLabel,
                role = FontRole.DISPLAY,
                color = style.ink,
                sizeSp = if (mini) 18f else 23f,
                maxWidthDp = (wDp.toInt() - 32).coerceIn(60, 150),
                bold = true
            )
            style.setFontText(
                rv = rv,
                imgViewId = R.id.st_goal,
                text = "/ ${summary.goalLabel} (${summary.percent}%)",
                role = FontRole.MONO,
                color = if (summary.isOverBudget) 0xFFFF6870.toInt() else style.secondary,
                sizeSp = 11f,
                maxWidthDp = (wDp.toInt() - 36).coerceIn(50, 160),
                bold = false
            )
            rv.setViewVisibility(R.id.st_goal, if (mini) View.GONE else View.VISIBLE)

            val barW = (wDp - 26f).coerceIn(48f, 280f)
            rv.setImageViewBitmap(
                R.id.st_bar,
                TodayUsageReader.progressBarBitmap(barW, if (mini) 6f else 8f, density, summary.ratio, barColor, trackColor)
            )
            rv.setViewVisibility(R.id.st_status, if (mini) View.GONE else View.VISIBLE)
            if (!mini) {
                style.setFontText(
                    rv = rv,
                    imgViewId = R.id.st_status,
                    text = summary.statusLabel,
                    role = FontRole.BODY,
                    color = if (summary.isOverBudget) 0xFFFF6870.toInt() else style.secondary,
                    sizeSp = 11.5f,
                    maxWidthDp = (wDp.toInt() - 28).coerceIn(60, 220),
                    bold = false
                )
            }

            rv.removeAllViews(R.id.st_apps_box)
            if (!mini && !compactRows && apps.isNotEmpty()) {
                rv.setViewVisibility(R.id.st_apps_box, View.VISIBLE)
                val maxRows = if (hDp >= 180f) 3 else 2
                apps.take(maxRows).forEach { app ->
                    val row = RemoteViews(context.packageName, R.layout.widget_screen_time_row)
                    row.bgTint(R.id.st_row_card, style.rowContainer)
                    style.setFontText(
                        rv = row,
                        imgViewId = R.id.st_app_name,
                        text = app.label,
                        role = FontRole.BODY,
                        color = style.ink,
                        sizeSp = 12f,
                        maxWidthDp = (wDp.toInt() - 96).coerceIn(60, 180),
                        bold = false
                    )
                    style.setFontText(
                        rv = row,
                        imgViewId = R.id.st_app_time,
                        text = ScreenTimeBudgetCalculator.formatDuration(app.millis),
                        role = FontRole.MONO,
                        color = style.secondary,
                        sizeSp = 11f,
                        maxWidthDp = 60,
                        bold = true
                    )
                    rv.addView(R.id.st_apps_box, row)
                }
            } else {
                rv.setViewVisibility(R.id.st_apps_box, View.GONE)
            }
            return rv
        }

        return style.variants(
            mapOf(
                SizeF(56f, 56f) to buildVariant(68f, 68f),
                SizeF(126f, 90f) to buildVariant(170f, 118f),
                SizeF(210f, 150f) to buildVariant(240f, 180f)
            )
        )
    }
}
