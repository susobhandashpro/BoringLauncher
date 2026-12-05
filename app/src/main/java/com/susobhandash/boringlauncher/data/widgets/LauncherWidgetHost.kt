package com.susobhandash.boringlauncher.data.widgets

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.SizeF
import android.view.MotionEvent
import android.view.ViewConfiguration
import com.susobhandash.boringlauncher.core.model.GridSpec
import kotlin.math.abs

data class WidgetProviderEntry(
    val info: AppWidgetProviderInfo,
    val label: String,
    val appLabel: String,
    val packageName: String,
    val appIcon: Drawable?,
    val previewIcon: Drawable?,
    val suggestedCols: Int,
    val suggestedRows: Int
)

/**
 * Custom [AppWidgetHostView] supporting both long-press action menu and long-press-to-drag
 * without breaking normal widget taps or scrolling.
 */
class BoringAppWidgetHostView(context: Context) : AppWidgetHostView(context) {

    var onWidgetLongPress: (() -> Unit)? = null
    var onWidgetDragStart: ((rawX: Float, rawY: Float) -> Unit)? = null
    var onWidgetDragMove: ((rawX: Float, rawY: Float) -> Unit)? = null
    var onWidgetDragEnd: ((rawX: Float, rawY: Float) -> Unit)? = null
    var dragAndMenuEnabled: Boolean = true

    private val handler = Handler(Looper.getMainLooper())
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var longPressTriggered = false
    private var dragging = false

    private val longPressRunnable = Runnable {
        if (dragAndMenuEnabled) {
            longPressTriggered = true
            performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
        }
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (!dragAndMenuEnabled) return false

        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x
                downY = ev.y
                lastRawX = ev.rawX
                lastRawY = ev.rawY
                longPressTriggered = false
                dragging = false
                handler.removeCallbacks(longPressRunnable)
                handler.postDelayed(longPressRunnable, ViewConfiguration.getLongPressTimeout().toLong())
            }

            MotionEvent.ACTION_MOVE -> {
                lastRawX = ev.rawX
                lastRawY = ev.rawY
                if (longPressTriggered) {
                    if (!dragging && (abs(ev.x - downX) > touchSlop || abs(ev.y - downY) > touchSlop)) {
                        dragging = true
                        onWidgetDragStart?.invoke(ev.rawX, ev.rawY)
                    }
                    return true
                } else if (abs(ev.x - downX) > touchSlop || abs(ev.y - downY) > touchSlop) {
                    handler.removeCallbacks(longPressRunnable)
                }
            }

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
                if (longPressTriggered) {
                    if (dragging) {
                        onWidgetDragEnd?.invoke(ev.rawX, ev.rawY)
                    } else if (ev.actionMasked == MotionEvent.ACTION_UP) {
                        onWidgetLongPress?.invoke()
                    }
                    longPressTriggered = false
                    dragging = false
                    return true
                }
            }
        }
        return false
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (longPressTriggered) {
            when (event.actionMasked) {
                MotionEvent.ACTION_MOVE -> {
                    lastRawX = event.rawX
                    lastRawY = event.rawY
                    if (!dragging && (abs(event.x - downX) > touchSlop || abs(event.y - downY) > touchSlop)) {
                        dragging = true
                        onWidgetDragStart?.invoke(event.rawX, event.rawY)
                    }
                    if (dragging) {
                        onWidgetDragMove?.invoke(event.rawX, event.rawY)
                    }
                }
                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL -> {
                    handler.removeCallbacks(longPressRunnable)
                    if (dragging) {
                        onWidgetDragEnd?.invoke(event.rawX, event.rawY)
                    } else if (event.actionMasked == MotionEvent.ACTION_UP) {
                        onWidgetLongPress?.invoke()
                    }
                    longPressTriggered = false
                    dragging = false
                }
            }
            return true
        }
        return super.onTouchEvent(event)
    }
}

/**
 * Manages BoringLauncher's Android [AppWidgetHost] lifecycle, widget binding, sizing, and cleanup.
 */
class LauncherWidgetHost(private val context: Context) {

    private val appWidgetManager: AppWidgetManager? = AppWidgetManager.getInstance(context)
    private val host = object : AppWidgetHost(context.applicationContext, HOST_ID) {
        override fun onCreateView(
            context: Context,
            appWidgetId: Int,
            appWidget: AppWidgetProviderInfo?
        ): AppWidgetHostView {
            return BoringAppWidgetHostView(context)
        }
    }

    fun startListening() {
        runCatching { host.startListening() }
    }

    fun stopListening() {
        runCatching { host.stopListening() }
    }

    fun allocateAppWidgetId(): Int = host.allocateAppWidgetId()

    fun deleteAppWidgetId(appWidgetId: Int) {
        if (appWidgetId > 0) {
            runCatching { host.deleteAppWidgetId(appWidgetId) }
        }
    }

    fun tryBindWidget(appWidgetId: Int, info: AppWidgetProviderInfo): Boolean {
        val manager = appWidgetManager ?: return false
        return runCatching {
            manager.bindAppWidgetIdIfAllowed(appWidgetId, info.profile, info.provider, null)
        }.getOrDefault(false)
    }

    fun createBindIntent(appWidgetId: Int, info: AppWidgetProviderInfo): Intent {
        return Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
        }
    }

    fun getAppWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? {
        return appWidgetManager?.getAppWidgetInfo(appWidgetId)
    }

    fun startConfigureActivity(activity: Activity, appWidgetId: Int, requestCode: Int): Boolean {
        return runCatching {
            host.startAppWidgetConfigureActivityForResult(activity, appWidgetId, 0, requestCode, null)
            true
        }.getOrDefault(false)
    }

    fun createHostView(
        activityContext: Context,
        appWidgetId: Int,
        info: AppWidgetProviderInfo
    ): BoringAppWidgetHostView {
        val view = host.createView(activityContext, appWidgetId, info) as BoringAppWidgetHostView
        view.setAppWidget(appWidgetId, info)
        return view
    }

    fun updateWidgetSize(view: AppWidgetHostView, widthDp: Float, heightDp: Float) {
        if (widthDp <= 0f || heightDp <= 0f) return
        val sizes = listOf(SizeF(widthDp, heightDp))
        runCatching {
            view.updateAppWidgetSize(Bundle(), sizes)
        }
    }

    fun loadInstalledProviders(grid: GridSpec): List<WidgetProviderEntry> {
        val manager = appWidgetManager ?: return emptyList()
        val pm = context.packageManager
        val providers = runCatching { manager.installedProviders }.getOrDefault(emptyList())

        return providers.mapNotNull { info ->
            val pkg = info.provider?.packageName ?: return@mapNotNull null
            if (pkg == context.packageName) return@mapNotNull null

            val appInfo = runCatching {
                pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
            }.getOrNull()

            val appLabel = appInfo?.let {
                runCatching { pm.getApplicationLabel(it).toString() }.getOrNull()
            } ?: pkg

            val appIcon = appInfo?.let {
                runCatching { pm.getApplicationIcon(it) }.getOrNull()
            }

            val widgetLabel = runCatching {
                info.loadLabel(pm).toString()
            }.getOrDefault(info.provider.shortClassName)

            val preview = runCatching {
                info.loadPreviewImage(context, 0) ?: info.loadIcon(context, 0)
            }.getOrNull()

            val span = WidgetFootprintCalculator.calculateInitialSpan(
                minWidthDp = info.minWidth,
                minHeightDp = info.minHeight,
                grid = grid
            )

            WidgetProviderEntry(
                info = info,
                label = widgetLabel,
                appLabel = appLabel,
                packageName = pkg,
                appIcon = appIcon,
                previewIcon = preview,
                suggestedCols = span.cols,
                suggestedRows = span.rows
            )
        }.sortedWith(
            compareBy<WidgetProviderEntry>(
                { it.appLabel.lowercase() },
                { it.label.lowercase() }
            )
        )
    }

    companion object {
        const val HOST_ID = 0x424F5249 // "BORI"
    }
}
