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
    val suggestedRows: Int,
    val minCols: Int = 1,
    val maxCols: Int = 4,
    val minRows: Int = 1,
    val maxRows: Int = 5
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
    @Volatile
    var suppressChildClicks: Boolean = false

    override fun setAppWidget(appWidgetId: Int, info: AppWidgetProviderInfo?) {
        super.setAppWidget(appWidgetId, info)
        // Strip Android's default AppWidgetHostView padding (8dp+ per side) so 3rd-party widgets
        // align cleanly with BoringLauncher's own 2.dp cell inset without double margins.
        setPadding(0, 0, 0, 0)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) {
            suppressChildClicks = false
        }
        if (suppressChildClicks) {
            if (ev.actionMasked != MotionEvent.ACTION_CANCEL) {
                val cancelEvent = MotionEvent.obtain(ev)
                cancelEvent.action = MotionEvent.ACTION_CANCEL
                super.dispatchTouchEvent(cancelEvent)
                cancelEvent.recycle()
            }
            if (ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL) {
                suppressChildClicks = false
            }
            return true
        }
        return super.dispatchTouchEvent(ev)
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
        view.setPadding(0, 0, 0, 0)
        return view
    }

    fun updateWidgetSize(view: AppWidgetHostView, widthDp: Float, heightDp: Float) {
        if (widthDp <= 0f || heightDp <= 0f) return
        val sizes = listOf(SizeF(widthDp, heightDp))
        runCatching {
            view.updateAppWidgetSize(Bundle(), sizes)
        }
    }

    fun defaultCellMetrics(grid: GridSpec): GridCellMetrics {
        val dm = context.resources.displayMetrics
        val density = dm.density.coerceAtLeast(0.5f)
        val screenWidthDp = dm.widthPixels / density
        val screenHeightDp = dm.heightPixels / density
        val isTablet = minOf(screenWidthDp, screenHeightDp) >= 600f
        return GridCellMetrics.estimate(
            screenWidthDp = screenWidthDp,
            screenHeightDp = screenHeightDp,
            isTablet = isTablet,
            grid = grid
        )
    }

    fun resolveResizeBounds(
        appWidgetId: Int,
        currentCols: Int,
        currentRows: Int,
        grid: GridSpec,
        cellMetrics: GridCellMetrics? = null
    ): WidgetResizeBounds {
        val info = getAppWidgetInfo(appWidgetId)
            ?: return WidgetResizeBounds(1, grid.columns, 1, grid.rows)
        val density = context.resources.displayMetrics.density.coerceAtLeast(0.5f)
        val metrics = cellMetrics ?: defaultCellMetrics(grid)
        return WidgetFootprintCalculator.calculateResizeBounds(
            resizeMode = info.resizeMode,
            minResizeWidthPx = info.minResizeWidth,
            minResizeHeightPx = info.minResizeHeight,
            maxResizeWidthPx = info.maxResizeWidth,
            maxResizeHeightPx = info.maxResizeHeight,
            currentCols = currentCols,
            currentRows = currentRows,
            density = density,
            grid = grid,
            cellMetrics = metrics
        )
    }

    fun loadInstalledProviders(
        grid: GridSpec,
        cellMetrics: GridCellMetrics? = null
    ): List<WidgetProviderEntry> {
        val manager = appWidgetManager ?: return emptyList()
        val pm = context.packageManager
        val providers = runCatching { manager.installedProviders }.getOrDefault(emptyList())
        val density = context.resources.displayMetrics.density.coerceAtLeast(0.5f)
        val metrics = cellMetrics ?: defaultCellMetrics(grid)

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
                targetCellWidth = info.targetCellWidth,
                targetCellHeight = info.targetCellHeight,
                minWidthPx = info.minWidth,
                minHeightPx = info.minHeight,
                density = density,
                grid = grid,
                cellMetrics = metrics
            )
            val resizeBounds = WidgetFootprintCalculator.calculateResizeBounds(
                resizeMode = info.resizeMode,
                minResizeWidthPx = info.minResizeWidth,
                minResizeHeightPx = info.minResizeHeight,
                maxResizeWidthPx = info.maxResizeWidth,
                maxResizeHeightPx = info.maxResizeHeight,
                currentCols = span.cols,
                currentRows = span.rows,
                density = density,
                grid = grid,
                cellMetrics = metrics
            )

            WidgetProviderEntry(
                info = info,
                label = widgetLabel,
                appLabel = appLabel,
                packageName = pkg,
                appIcon = appIcon,
                previewIcon = preview,
                suggestedCols = span.cols,
                suggestedRows = span.rows,
                minCols = resizeBounds.minCols,
                maxCols = resizeBounds.maxCols,
                minRows = resizeBounds.minRows,
                maxRows = resizeBounds.maxRows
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
