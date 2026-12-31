package com.susobhandash.boringwidgets

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.text.format.DateFormat
import android.widget.RemoteViews
import android.view.View
import java.text.NumberFormat
import java.util.Locale

class StackProvider : LabProvider() {
    override fun onAppWidgetOptionsChanged(context: Context, manager: android.appwidget.AppWidgetManager,
                                           id: Int, options: android.os.Bundle) {
        val children = pages(prefs(context, id)).mapNotNull { it.toIntOrNull() }
        if (children.isNotEmpty()) {
            val owned = android.appwidget.AppWidgetHost(context, id).appWidgetIds
            children.filter { it in owned }.forEach { child ->
                runCatching { manager.updateAppWidgetOptions(child, stackPageOptions(options)) }
            }
        }
        super.onAppWidgetOptionsChanged(context, manager, id, options)
    }

    override fun render(context: Context, id: Int): RemoteViews {
        val state = prefs(context, id)
        // Keep Build 1's native vertical collection available until the user edits the stack.
        if (state.contains(PAGES)) return composedStack(context, id, state)
        val selected = state.getInt(SELECTED, 0).coerceIn(Card.entries.indices)
        val items = RemoteViews.RemoteCollectionItems.Builder()
            .setHasStableIds(true)
            .setViewTypeCount(Card.entries.size)
            .addItem(1L, clock(context, state))
            .addItem(2L, counter(context, state))
            .addItem(3L, checklist(context, state))
            .build()

        return RemoteViews(context.packageName, R.layout.stack_vertical_chrome).apply {
            val style = widgetStyle(context, id)
            style.paint(this)
            tint(R.id.stack_edit, style.ink)
            setOnClickPendingIntent(R.id.stack_edit, stackLink(context, id, true))
            setRemoteAdapter(R.id.stack_collection, items)
            setPendingIntentTemplate(R.id.stack_collection, template(context, id))
            // A host swipe only changes the host view. Restore the last selection sent to us.
            setDisplayedChild(R.id.stack_collection, selected)
            Card.entries.forEach { card ->
                val saved = card.ordinal == selected
                setTextColor(card.control, if (saved && !style.isLight) style.accent else if (saved) Color.WHITE else 0xffccccd4.toInt())
                setInt(
                    card.control,
                    "setBackgroundResource",
                    if (saved) R.drawable.stack_selected else R.drawable.stack_control,
                )
                setContentDescription(
                    card.control,
                    if (saved) "${card.label}, saved card" else "Show and save ${card.label}",
                )
                setOnClickPendingIntent(card.control, click(context, id, card.action))
            }
        }
    }

    override fun act(context: Context, id: Int, action: String) {
        val state = prefs(context, id)
        if (action == "back" || action == "forward") {
            val list = pages(state)
            if (list.isEmpty()) return
            val index = list.indexOf(current(state)).coerceAtLeast(0)
            state.edit().putString(CURRENT, list[Math.floorMod(index + if (action == "back") -1 else 1, list.size)]).apply()
            return
        }
        val update = state.edit()
        val card = when (action) {
            "show-clock" -> Card.CLOCK
            "show-counter" -> Card.COUNTER
            "show-checklist" -> Card.CHECKLIST
            "card-clock-format" -> {
                val current = state.getBoolean(USE_24_HOUR, DateFormat.is24HourFormat(context))
                update.putBoolean(USE_24_HOUR, !current)
                Card.CLOCK
            }
            "card-counter-increment" -> {
                val count = state.getLong(COUNT, 0)
                if (count < Long.MAX_VALUE) update.putLong(COUNT, count + 1)
                Card.COUNTER
            }
            "card-counter-reset" -> {
                update.putLong(COUNT, 0)
                Card.COUNTER
            }
            "card-checklist-first" -> {
                update.putBoolean(FIRST_DONE, !state.getBoolean(FIRST_DONE, false))
                Card.CHECKLIST
            }
            "card-checklist-second" -> {
                update.putBoolean(SECOND_DONE, !state.getBoolean(SECOND_DONE, false))
                Card.CHECKLIST
            }
            else -> return
        }
        update.putInt(SELECTED, card.ordinal).apply()
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        ids.forEach { android.appwidget.AppWidgetHost(context, it).deleteHost() }
        super.onDeleted(context, ids)
    }

    fun localPage(context: Context, id: Int, key: String): RemoteViews {
        val state = prefs(context, id)
        return when (key) {
            "clock" -> clock(context, state, id)
            "counter" -> counter(context, state, id)
            else -> checklist(context, state, id)
        }
    }

    private fun clock(context: Context, state: SharedPreferences, direct: Int? = null): RemoteViews {
        val use24Hour = state.getBoolean(USE_24_HOUR, DateFormat.is24HourFormat(context))
        return RemoteViews(context.packageName, R.layout.stack_clock).apply {
            setViewVisibility(R.id.stack_time, if (use24Hour) View.GONE else View.VISIBLE)
            setViewVisibility(R.id.stack_time_24, if (use24Hour) View.VISIBLE else View.GONE)
            setTextViewText(R.id.stack_clock_format, if (use24Hour) "Use 12h" else "Use 24h")
            cardClick(context, direct, R.id.stack_clock_format, "clock-format")
        }
    }

    private fun counter(context: Context, state: SharedPreferences, direct: Int? = null): RemoteViews {
        val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
        val formatted = NumberFormat.getIntegerInstance(locale).format(state.getLong(COUNT, 0))
        return RemoteViews(context.packageName, R.layout.stack_counter).apply {
            setTextViewText(R.id.stack_count, formatted)
            cardClick(context, direct, R.id.stack_counter_increment, "counter-increment")
            cardClick(context, direct, R.id.stack_counter_reset, "counter-reset")
        }
    }

    private fun checklist(context: Context, state: SharedPreferences, direct: Int? = null) =
        RemoteViews(context.packageName, R.layout.stack_checklist).apply {
            checklistItem(R.id.stack_checklist_first, "Drink water", state.getBoolean(FIRST_DONE, false))
            checklistItem(R.id.stack_checklist_second, "Take a break", state.getBoolean(SECOND_DONE, false))
            cardClick(context, direct, R.id.stack_checklist_first, "checklist-first")
            cardClick(context, direct, R.id.stack_checklist_second, "checklist-second")
        }

    private fun RemoteViews.checklistItem(viewId: Int, label: String, done: Boolean) {
        setTextViewText(viewId, if (done) "✓  $label" else "○  $label")
        setContentDescription(viewId, if (done) "$label, completed" else "$label, pending")
    }

    private fun RemoteViews.cardClick(context: Context, direct: Int?, viewId: Int, action: String) {
        if (direct != null) setOnClickPendingIntent(viewId, click(context, direct, "card-$action"))
        else setOnClickFillInIntent(viewId, Intent().putExtra("card", action))
    }

    private enum class Card(val control: Int, val action: String, val label: String) {
        CLOCK(R.id.stack_show_clock, "show-clock", "Clock"),
        COUNTER(R.id.stack_show_counter, "show-counter", "Counter"),
        CHECKLIST(R.id.stack_show_checklist, "show-checklist", "Checklist"),
    }

    private companion object {
        const val SELECTED = "stack_selected"
        const val USE_24_HOUR = "stack_clock_24h"
        const val COUNT = "stack_counter"
        const val FIRST_DONE = "stack_checklist_first"
        const val SECOND_DONE = "stack_checklist_second"
    }
}
