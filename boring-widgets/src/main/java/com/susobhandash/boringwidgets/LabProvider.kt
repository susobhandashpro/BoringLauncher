package com.susobhandash.boringwidgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.RemoteViews
import java.util.concurrent.Executors

private const val TAP = "com.susobhandash.boringwidgets.TAP"
private const val UPDATE = "com.susobhandash.boringwidgets.UPDATE"
private val queue = Executors.newSingleThreadExecutor()

fun refresh(context: Context, type: Class<out LabProvider>) {
    context.sendBroadcast(Intent(context, type).setAction(UPDATE))
}

abstract class LabProvider : AppWidgetProvider() {
    abstract fun render(context: Context, id: Int): RemoteViews
    open fun act(context: Context, id: Int, action: String) = Unit
    protected open fun deferBroadcastFinish(
        context: Context,
        manager: AppWidgetManager,
        id: Int,
        action: String,
        result: PendingResult
    ): Boolean = false

    private fun file(id: Int) = "${javaClass.simpleName}-$id"
    fun prefs(context: Context, id: Int) = context.getSharedPreferences(file(id), Context.MODE_PRIVATE)

    // Only the collection needs fill-in extras. Identity and routing stay in the base intent.
    fun click(context: Context, id: Int, action: String) = pending(context, id, action, false)
    fun template(context: Context, id: Int) = pending(context, id, "collection", true)

    private fun pending(context: Context, id: Int, action: String, collection: Boolean): PendingIntent {
        val data = Uri.Builder().scheme("boringwidgets").authority(javaClass.simpleName)
            .appendPath(id.toString()).appendPath(action).build()
        val intent = Intent(context, javaClass).setAction(TAP).setData(data)
        val flags = if (collection) PendingIntent.FLAG_MUTABLE else PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, id, intent, flags or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    internal fun publish(context: Context, manager: AppWidgetManager, id: Int) {
        try {
            if (this is DialProvider || this is ControlsProvider) runCatching { AudioSignals.observe(context) }
            manager.updateAppWidget(id, render(context, id))
        } catch (error: RuntimeException) {
            Log.w("WidgetLab", "Could not publish ${javaClass.simpleName}", error)
            if (this is StackProvider) {
                // A child may exceed the host bitmap limit or use incompatible instructions.
                val state = prefs(context, id)
                val key = current(state)
                if (key.toIntOrNull() != null && state.getBoolean("inline-$key", false)) {
                    state.edit().putBoolean("inline-$key", false).apply()
                    manager.updateAppWidget(id, composedStack(context, id, state))
                }
            }
            return
        }
        if (this is StackProvider) return
        val stack: LabProvider = StackProvider()
        manager.getAppWidgetIds(ComponentName(context, StackProvider::class.java)).forEach { parent ->
            val state = stack.prefs(context, parent)
            if (current(state) == id.toString() && state.getBoolean("inline-$id", false)) {
                stack.publish(context, manager, parent)
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val result = goAsync()
        queue.execute {
            var deferred = false
            try {
                val manager = AppWidgetManager.getInstance(app)
                val component = ComponentName(app, javaClass)
                fun active() = manager.getAppWidgetIds(component)
                fun update(id: Int) {
                    if (manager.getAppWidgetInfo(id)?.provider == component) {
                        publish(app, manager, id)
                    }
                }
                when (intent.action) {
                    UPDATE -> active().forEach(::update)
                    TAP -> {
                        val path = intent.data?.pathSegments ?: return@execute
                        val id = path.firstOrNull()?.toIntOrNull() ?: return@execute
                        if (id !in active()) return@execute
                        val action = path.getOrNull(1) ?: return@execute
                        val command = if (action == "collection") {
                            "card-" + (intent.getStringExtra("card") ?: return@execute)
                        } else action
                        act(app, id, command)
                        update(id)
                        deferred = deferBroadcastFinish(app, manager, id, command, result)
                    }
                    else -> super.onReceive(app, intent)
                }
            } catch (error: RuntimeException) {
                Log.e("WidgetLab", javaClass.simpleName, error)
            } finally {
                if (!deferred) result.finish()
            }
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> publish(context, manager, id) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager,
                                           id: Int, options: android.os.Bundle) {
        onUpdate(context, manager, intArrayOf(id))
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        ids.forEach { context.deleteSharedPreferences(file(it)) }
    }
}
