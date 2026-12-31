package com.susobhandash.boringwidgets

import android.app.PendingIntent
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.RemoteViews
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit

internal const val PAGES = "pages"
internal const val CURRENT = "current"
internal const val STACK_INLINE_MIGRATED = "inline_v9_migrated"

internal val localPages = linkedMapOf("clock" to "Clock", "counter" to "Counter", "checklist" to "Checklist")

internal fun pages(state: SharedPreferences) =
    state.getString(PAGES, "clock,counter,checklist").orEmpty().split(',').filter { it.isNotEmpty() }

internal fun current(state: SharedPreferences): String {
    val list = pages(state)
    val key = state.getString(CURRENT, null) ?: localPages.keys.elementAtOrNull(state.getInt("stack_selected", 0))
    return list.firstOrNull { it == key } ?: list.firstOrNull().orEmpty()
}

internal fun stackIntent(context: Context, id: Int, edit: Boolean = true) =
    Intent(context, StackActivity::class.java).setAction(if (edit) "edit" else "live")
        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)

internal fun stackLink(context: Context, id: Int, edit: Boolean) = PendingIntent.getActivity(
    context,
    id * 31 + if (edit) 1 else 2,
    stackIntent(context, id, edit),
    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
)

internal fun pageName(context: Context, page: String): String = localPages[page] ?: runCatching {
    val info = AppWidgetManager.getInstance(context).getAppWidgetInfo(page.toInt())
    info.loadLabel(context.packageManager).toString()
}.getOrDefault("Unavailable widget")

private class PageReader(context: Context, id: Int) : AppWidgetHost(context.applicationContext, id) {
    var latest: RemoteViews? = null
    override fun onCreateView(context: Context, id: Int, info: AppWidgetProviderInfo): AppWidgetHostView =
        object : AppWidgetHostView(context) {
            override fun updateAppWidget(views: RemoteViews?) {
                if (views != null) latest = views
            }
        }
}

private fun childViews(context: Context, id: Int, child: Int): RemoteViews? {
    val task = FutureTask<RemoteViews?> {
        val manager = AppWidgetManager.getInstance(context)
        val info = manager.getAppWidgetInfo(child) ?: return@FutureTask null
        if (info.provider == ComponentName(context, StackProvider::class.java)) return@FutureTask null
        val reader = PageReader(context, id)
        if (child !in reader.appWidgetIds) return@FutureTask null
        val childOptions = manager.getAppWidgetOptions(child)
        val hostOptions = manager.getAppWidgetOptions(id)
        if (hostOptions != null && !hostOptions.isEmpty && (childOptions == null || childOptions.isEmpty)) {
            runCatching { manager.updateAppWidgetOptions(child, stackPageOptions(hostOptions)) }
        }
        reader.createView(context, child, info)
        reader.latest?.let { RemoteViews(it) }
    }
    if (Looper.myLooper() == Looper.getMainLooper()) task.run() else Handler(Looper.getMainLooper()).post(task)
    return runCatching { task.get(1500, TimeUnit.MILLISECONDS) }.getOrNull()
}

internal fun stackPageOptions(parent: Bundle): Bundle {
    val width = parent.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 240).coerceAtLeast(48)
    val height = (parent.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 220) - 44).coerceAtLeast(36)
    val sizes = parent.exactSizes().ifEmpty { parent.legacySizes() }
        .map { android.util.SizeF(it.width.coerceAtLeast(48f), (it.height - 44f).coerceAtLeast(36f)) }
        .ifEmpty { listOf(android.util.SizeF(width.toFloat(), height.toFloat())) }
    return android.os.Bundle().apply {
        putInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY, AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, sizes.minOf { it.width }.toInt())
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, sizes.maxOf { it.width }.toInt())
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, sizes.minOf { it.height }.toInt())
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, sizes.maxOf { it.height }.toInt())
        putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, ArrayList(sizes))
    }
}

private fun pageIndicator(context: Context, index: Int, count: Int, style: WidgetStyle): Bitmap {
    val visibleCount = count.coerceAtMost(5)
    val start = (index - visibleCount / 2).coerceIn(0, count - visibleCount)
    val width = 16 + (visibleCount - 1) * 5 + (visibleCount - 1) * 6
    val display = context.resources.displayMetrics
    val density = display.density
    val bitmap = Bitmap.createBitmap(
        display,
        kotlin.math.ceil(width * density).toInt(),
        kotlin.math.ceil(8 * density).toInt(),
        Bitmap.Config.ARGB_8888,
    )
    val canvas = Canvas(bitmap)
    canvas.scale(density, density)
    if (context.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL) {
        canvas.translate(width.toFloat(), 0f)
        canvas.scale(-1f, 1f)
    }
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    var x = 0f
    for (position in start until start + visibleCount) {
        val isCurrent = position == index
        val hasMore = position == start && start > 0 ||
            position == start + visibleCount - 1 && position < count - 1
        val slotWidth = if (isCurrent) 16f else 5f
        paint.color = when {
            isCurrent -> style.accent
            hasMore -> 0xFF626269.toInt()
            else -> style.secondary
        }
        if (isCurrent) {
            canvas.drawRoundRect(x, 1.5f, x + slotWidth, 6.5f, 2.5f, 2.5f, paint)
        } else {
            canvas.drawCircle(x + slotWidth / 2, 4f, if (hasMore) 1.5f else 2.5f, paint)
        }
        x += slotWidth + 6f
    }
    return bitmap
}

internal fun StackProvider.composedStack(context: Context, id: Int, state: SharedPreferences): RemoteViews {
    val list = pages(state)
    // Default existing Build 7/8 external child widgets to inline Home rendering on upgrade.
    if (!state.getBoolean(STACK_INLINE_MIGRATED, false) && context !is PreviewContext) {
        val edit = state.edit().putBoolean(STACK_INLINE_MIGRATED, true)
        list.filter { it.toIntOrNull() != null }.forEach { childKey ->
            edit.putBoolean("inline-$childKey", true)
        }
        edit.apply()
    }

    val key = current(state)
    val index = list.indexOf(key)
    val live = stackLink(context, id, false)
    val edit = stackLink(context, id, true)
    val child = key.toIntOrNull()
    val page = when {
        key in localPages -> localPage(context, id, key)
        child != null && state.getBoolean("inline-$key", true) -> childViews(context, id, child)
        else -> null
    }
    val name = if (key.isEmpty()) "Add a widget" else pageName(context, key)
    val style = widgetStyle(context, id)

    fun fallback() = RemoteViews(context.packageName, R.layout.stack_missing).apply {
        style.setFontText(
            rv = this,
            imgViewId = R.id.stack_message,
            text = name,
            role = FontRole.DISPLAY,
            color = style.ink,
            sizeSp = 15f,
            maxWidthDp = 210,
            maxLines = 2,
            align = android.text.Layout.Alignment.ALIGN_CENTER,
            bold = true,
            contentDescription = null
        )
        style.setFontText(
            rv = this,
            imgViewId = R.id.stack_missing_detail,
            text = "Open live widget",
            role = FontRole.BODY,
            color = style.secondary,
            sizeSp = 12f,
            maxWidthDp = 180,
            align = android.text.Layout.Alignment.ALIGN_CENTER,
            bold = false,
            contentDescription = null
        )
        setViewVisibility(R.id.stack_missing_detail, if (key.isEmpty()) View.GONE else View.VISIBLE)
        setContentDescription(R.id.stack_missing_open, if (key.isEmpty()) name else "Open $name in live stack")
        setOnClickPendingIntent(R.id.stack_missing_open, if (key.isEmpty()) edit else live)
    }

    return RemoteViews(context.packageName, R.layout.stack_home_chrome).apply {
        val manager = AppWidgetManager.getInstance(context)
        val width = manager.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
        style.paint(this)
        style.paint(
            this,
            id = R.id.rail_skin,
            widthDp = minOf(style.targetWidthDp, 272f),
            heightDp = 40f
        )
        listOf(R.id.nav_icon_0, R.id.nav_icon_1, R.id.nav_icon_2, R.id.nav_icon_3)
            .forEach { tint(it, style.ink) }
        if (width > 272) setViewLayoutWidth(R.id.stack_nav, 272f, android.util.TypedValue.COMPLEX_UNIT_DIP)
        else setViewLayoutWidth(R.id.stack_nav, -1f, android.util.TypedValue.COMPLEX_UNIT_PX)
        removeAllViews(R.id.stack_page)
        runCatching { addView(R.id.stack_page, page ?: fallback()) }
            .onFailure { addView(R.id.stack_page, fallback()) }
        val navigationVisibility = if (list.size > 1) View.VISIBLE else View.INVISIBLE
        setViewVisibility(R.id.stack_back, navigationVisibility)
        setViewVisibility(R.id.stack_forward, navigationVisibility)
        val pageVisibility = if (index >= 0) View.VISIBLE else View.INVISIBLE
        setViewVisibility(R.id.stack_expand, pageVisibility)
        setViewVisibility(R.id.stack_position, pageVisibility)
        if (index >= 0) {
            setImageViewBitmap(R.id.stack_position, pageIndicator(context, index, list.size, style))
            setContentDescription(R.id.stack_position, "Open $name in live stack, page ${index + 1} of ${list.size}")
            setContentDescription(R.id.stack_expand, "Open $name in live stack")
            setOnClickPendingIntent(R.id.stack_expand, live)
            setOnClickPendingIntent(R.id.stack_position, live)
        }
        setOnClickPendingIntent(R.id.stack_edit, edit)
        setOnClickPendingIntent(R.id.stack_back, click(context, id, "back"))
        setOnClickPendingIntent(R.id.stack_forward, click(context, id, "forward"))
    }
}
