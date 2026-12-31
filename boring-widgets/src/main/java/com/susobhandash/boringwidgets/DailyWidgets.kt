package com.susobhandash.boringwidgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.text.Layout
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import java.time.LocalDate
import java.time.LocalDateTime

internal fun LabProvider.editor(context: Context, id: Int): PendingIntent = PendingIntent.getActivity(
    context,
    id,
    Intent(context, AppearanceActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id),
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
)

internal fun LabProvider.activityTap(
    context: Context,
    id: Int,
    activityClass: Class<*>,
    requestSalt: Int = 0,
    configureIntent: Intent.() -> Unit = {}
): PendingIntent = PendingIntent.getActivity(
    context,
    id * 31 + requestSalt,
    Intent(context, activityClass)
        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        .apply(configureIntent),
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
)

internal fun LabProvider.dayCard(
    context: Context,
    id: Int,
    style: WidgetStyle,
    layout: Int,
    title: String,
    titleRole: FontRole = FontRole.DISPLAY,
    titleColor: Int = style.ink,
    titleSizeSp: Float = 15.5f,
    widthDp: Float = style.targetWidthDp,
    heightDp: Float = style.targetHeightDp
) = RemoteViews(context.packageName, layout).apply {
    style.paint(this, widthDp = widthDp, heightDp = heightDp)
    style.setFontText(
        rv = this,
        imgViewId = R.id.day_title,
        text = title,
        role = titleRole,
        color = titleColor,
        sizeSp = titleSizeSp,
        maxWidthDp = (widthDp.toInt() - 104).coerceIn(80, 200),
        bold = true,
        contentDescription = title
    )
    setOnClickPendingIntent(R.id.day_title, editor(context, id))
}

internal fun RemoteViews.action(key: Int, symbol: String, label: String, color: Int, tap: PendingIntent?) {
    setTextViewText(key, symbol)
    setContentDescription(key, label)
    setTextColor(key, color)
    setOnClickPendingIntent(key, tap)
}

class DigitalProvider : LabProvider() {
    override fun render(context: Context, id: Int): RemoteViews {
        val style = widgetStyle(context, id)
        val faceIdx = style.spec.digital.coerceIn(0, digitalFaces.lastIndex)
        val isPreview = context is PreviewContext
        val useBitmapClock = isPreview || context.canScheduleDigitalTick()
        if (!isPreview) DigitalClockScheduler.syncSchedule(context)

        val openClock = PendingIntent.getActivity(
            context,
            id,
            Intent(context, OpenClockActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        fun buildVariant(fallbackW: Float, fallbackH: Float): RemoteViews {
            val wDp = if (isPreview) fallbackW else style.targetWidthDp.coerceAtLeast(fallbackW * 0.85f)
            val hDp = if (isPreview) fallbackH else style.targetHeightDp.coerceAtLeast(fallbackH * 0.85f)
            val layout = when (faceIdx) {
                1 -> R.layout.day_time_1
                2 -> R.layout.day_time_2
                3 -> R.layout.day_time_3
                else -> R.layout.day_time_0
            }
            return RemoteViews(context.packageName, layout).apply {
                style.paint(this, widthDp = wDp, heightDp = hDp)
                setOnClickPendingIntent(R.id.day_card, openClock)
                if (useBitmapClock) {
                    val now = LocalDateTime.now()
                    val bmp = DigitalClockRenderer.render(
                        context = context,
                        style = style,
                        faceIndex = faceIdx,
                        now = now,
                        widthDp = wDp,
                        heightDp = hDp,
                        previewMode = isPreview && minOf(wDp, hDp) < 92f
                    )
                    setViewVisibility(R.id.day_time, View.GONE)
                    setViewVisibility(R.id.day_date, View.GONE)
                    setViewVisibility(R.id.day_date_bmp, View.GONE)
                    setViewVisibility(R.id.day_time_bmp, View.VISIBLE)
                    setImageViewBitmap(R.id.day_time_bmp, bmp)
                    setContentDescription(R.id.day_time_bmp, digitalFaces[faceIdx])
                } else {
                    setViewVisibility(R.id.day_time_bmp, View.GONE)
                    setViewVisibility(R.id.day_date_bmp, View.GONE)
                    setViewVisibility(R.id.day_time, View.VISIBLE)
                    val (fmt12, fmt24, dateFmt) = when (faceIdx) {
                        1 -> Triple("hh\nmm", "HH\nmm", "EEE · d MMM")
                        2 -> Triple("hh · mm", "HH · mm", "EEE · d MMM")
                        3 -> Triple("h:mm", "HH:mm", "EEE · dd MMM")
                        else -> Triple("hh:mm", "HH:mm", "EEE · d MMM")
                    }
                    setTextColor(R.id.day_time, style.ink)
                    setCharSequence(R.id.day_time, "setFormat12Hour", style.type(fmt12))
                    setCharSequence(R.id.day_time, "setFormat24Hour", style.type(fmt24))
                    val showDate = style.spec.date && hDp >= 78f
                    setTextColor(R.id.day_date, if (faceIdx == 3) style.secondary else style.accent)
                    setCharSequence(R.id.day_date, "setFormat12Hour", style.type(dateFmt))
                    setCharSequence(R.id.day_date, "setFormat24Hour", style.type(dateFmt))
                    setViewVisibility(R.id.day_date, if (showDate) View.VISIBLE else View.GONE)
                }
            }
        }

        return style.variants(
            mapOf(
                SizeF(48f, 48f) to buildVariant(56f, 56f),
                SizeF(110f, 48f) to buildVariant(132f, 54f),
                SizeF(160f, 100f) to buildVariant(180f, 118f),
                SizeF(220f, 176f) to buildVariant(240f, 188f)
            )
        )
    }
}

class CounterProvider : LabProvider() {
    override fun act(context: Context, id: Int, action: String) {
        val state = prefs(context, id)
        val count = state.getInt("count", 0)
        val delta = when (action) {
            "plus" -> 1
            "minus" -> -1
            "reset" -> {
                state.edit().putInt("count", 0).apply()
                return
            }
            else -> return
        }
        state.edit().putInt("count", (count + delta).coerceIn(0, 999_999_999)).apply()
    }

    override fun render(context: Context, id: Int): RemoteViews {
        val style = widgetStyle(context, id)
        val count = prefs(context, id).getInt("count", 0)
        val title = style.spec.content.ifBlank { "Tap Counter" }
        val plusTap = click(context, id, "plus")
        val resetTap = click(context, id, "reset")
        val compactW = if (context is PreviewContext) style.targetWidthDp else 108f
        val compactH = if (context is PreviewContext) style.targetHeightDp else 108f
        val compact = RemoteViews(context.packageName, R.layout.day_counter_compact).apply {
            style.paint(this, widthDp = compactW, heightDp = compactH)
            bgTint(R.id.day_reset, style.badgeContainer)
            action(R.id.day_reset, "↻", "Reset counter", style.secondary, resetTap)
            style.setFontText(
                rv = this,
                imgViewId = R.id.day_value,
                text = count.toString(),
                role = FontRole.DISPLAY,
                color = style.ink,
                sizeSp = 30f,
                maxWidthDp = 96,
                align = Layout.Alignment.ALIGN_CENTER,
                bold = true,
                contentDescription = "$title, $count"
            )
            setContentDescription(R.id.counter_pad, "$title, $count, tap to increment")
            setOnClickPendingIntent(R.id.counter_pad, plusTap)
        }
        val fullW = if (context is PreviewContext) style.targetWidthDp else style.targetWidthDp.coerceAtLeast(136f)
        val fullH = if (context is PreviewContext) style.targetHeightDp else style.targetHeightDp.coerceAtLeast(126f)
        val full = dayCard(
            context = context,
            id = id,
            style = style,
            layout = R.layout.day_counter,
            title = title,
            titleSizeSp = 14.5f,
            widthDp = fullW,
            heightDp = fullH
        ).apply {
            bgTint(R.id.counter_pad, style.rowContainer)
            bgTint(R.id.day_reset, style.badgeContainer)
            action(R.id.day_minus, "−", "Decrease", style.secondary, click(context, id, "minus"))
            action(R.id.day_reset, "↻", "Reset counter", style.secondary, resetTap)
            action(R.id.day_plus, "＋", "Increase", style.accent, plusTap)
            style.setFontText(
                rv = this,
                imgViewId = R.id.day_value,
                text = count.toString(),
                role = FontRole.DISPLAY,
                color = style.ink,
                sizeSp = if (count >= 10_000) 28f else 44f,
                maxWidthDp = (fullW.toInt() - 84).coerceIn(72, 190),
                align = Layout.Alignment.ALIGN_CENTER,
                bold = true,
                contentDescription = "$count"
            )
            setContentDescription(R.id.counter_pad, "$count, tap to increase")
            setOnClickPendingIntent(R.id.counter_pad, plusTap)
        }
        return style.variants(
            mapOf(
                SizeF(56f, 56f) to compact,
                SizeF(126f, 108f) to full
            )
        )
    }
}

class QuoteProvider : LabProvider() {
    override fun act(context: Context, id: Int, action: String) {
        if (action != "next") return
        val state = prefs(context, id)
        val day = LocalDate.now().toEpochDay()
        val offset = if (state.getLong("day", -1L) == day) state.getInt("offset", 0) else 0
        state.edit()
            .putLong("day", day)
            .putInt("offset", offset + 1)
            .apply()
    }

    override fun render(context: Context, id: Int): RemoteViews {
        val state = prefs(context, id)
        val today = LocalDate.now()
        val day = today.toEpochDay()
        val offset = if (state.getLong("day", -1L) == day) state.getInt("offset", 0) else 0
        val style = widgetStyle(context, id)
        val config = DailyQuoteConfig.decode(state.getString("quotes_v8", null))
        val quote = config.resolveActiveQuote(today, legacyOffset = offset)
        val libraryTap = activityTap(context, id, QuoteLibraryActivity::class.java, requestSalt = 5)
        val addTap = activityTap(context, id, QuoteLibraryActivity::class.java, requestSalt = 6) {
            putExtra(QuoteLibraryActivity.EXTRA_OPEN_ADD, true)
        }
        val wDp = style.targetWidthDp.coerceAtLeast(96f)
        val hDp = style.targetHeightDp.coerceAtLeast(48f)
        val quoteLabel = if (config.dailyRotate) "Daily" else "Pinned"
        return dayCard(
            context = context,
            id = id,
            style = style,
            layout = R.layout.day_quote,
            title = quoteLabel,
            titleRole = FontRole.MONO,
            titleColor = style.secondary,
            titleSizeSp = 11f,
            widthDp = wDp,
            heightDp = hDp
        ).apply {
            setOnClickPendingIntent(R.id.quote_card_tap, libraryTap)
            setOnClickPendingIntent(R.id.day_title, libraryTap)
            bgTint(R.id.quote_badge, style.badgeContainer)
            style.setFontText(
                rv = this,
                imgViewId = R.id.quote_badge,
                text = quote.category,
                role = FontRole.MONO,
                color = style.accent,
                sizeSp = 10.5f,
                maxWidthDp = 100,
                bold = true,
                contentDescription = quote.category
            )
            setOnClickPendingIntent(R.id.quote_badge, libraryTap)
            bgTint(R.id.quote_add, style.badgeContainer)
            action(R.id.quote_add, "＋", "Add custom quote or browse library", style.accent, addTap)

            val compact = hDp < 92f
            val quoteSize = when {
                compact -> 12f
                quote.text.length > 105 -> 14f
                quote.text.length > 65 -> 16f
                else -> 18f
            }
            style.setFontText(
                rv = this,
                imgViewId = R.id.day_value,
                text = quote.text,
                role = FontRole.BODY,
                color = style.ink,
                sizeSp = quoteSize,
                maxWidthDp = (wDp.toInt() - 28).coerceIn(72, 260),
                maxLines = if (compact) 2 else 4,
                italic = true,
                bold = true,
                fillWidth = true,
                contentDescription = quote.text
            )
            setOnClickPendingIntent(R.id.day_value, libraryTap)

            val authorText = quote.author.ifBlank { "Personal mantra" }
            setViewVisibility(R.id.day_sub, if (compact) View.GONE else View.VISIBLE)
            if (!compact) {
                style.setFontText(
                    rv = this,
                    imgViewId = R.id.day_sub,
                    text = authorText,
                    role = FontRole.MONO,
                    color = style.secondary,
                    sizeSp = 11f,
                    maxWidthDp = (wDp.toInt() - 32).coerceIn(100, 240),
                    bold = false,
                    contentDescription = authorText
                )
            }
            setOnClickPendingIntent(R.id.day_sub, libraryTap)
        }
    }
}

class HabitProvider : LabProvider() {
    override fun act(context: Context, id: Int, action: String) {
        val state = prefs(context, id)
        val today = LocalDate.now()
        val current = HabitStore.readOrMigrate(state)
        val updated = when {
            action.startsWith("card-check:") -> current.toggleCheck(action.removePrefix("card-check:"), today)
            action.startsWith("card-cross:") -> current.toggleCross(action.removePrefix("card-cross:"), today)
            else -> return
        }
        HabitStore.save(state, updated)
    }

    private fun buildHabitRow(
        context: Context,
        style: WidgetStyle,
        habit: HabitEntry,
        today: LocalDate,
        recentDays: List<LocalDate>,
        interactive: Boolean
    ): RemoteViews = RemoteViews(context.packageName, R.layout.day_habit_row).apply {
        val todayMark = habit.markFor(today)
        val streak = habit.currentStreak(today)
        val streakText = when {
            streak > 0 -> "${streak}d"
            todayMark == HabitMark.CROSS -> "missed"
            else -> "0d"
        }
        val streakColor = when {
            streak > 0 -> HABIT_GREEN
            todayMark == HabitMark.CROSS -> HABIT_RED
            else -> style.secondary
        }
        val marks = recentDays.map { habit.markFor(it) }
        val summaryBmp = WidgetFontEngine.renderHabitSummaryBitmap(
            context = context,
            name = habit.name,
            streakText = streakText,
            streakColor = streakColor,
            marks = marks,
            preset = style.spec.fontPreset,
            inkColor = style.ink,
            mutedColor = style.secondary,
            greenColor = HABIT_GREEN,
            redColor = HABIT_RED
        )

        bgTint(R.id.habit_row_root, style.rowContainer)
        setImageViewBitmap(R.id.habit_summary_img, summaryBmp)
        setContentDescription(
            R.id.habit_summary_img,
            "${habit.name}, $streakText streak"
        )

        bgTint(
            R.id.habit_check,
            if (todayMark == HabitMark.CHECK) HABIT_GREEN else (HABIT_GREEN and 0x00FFFFFF) or 0x33000000
        )
        setTextColor(R.id.habit_check, if (todayMark == HabitMark.CHECK) android.graphics.Color.WHITE else HABIT_GREEN)
        setContentDescription(
            R.id.habit_check,
            if (todayMark == HabitMark.CHECK) "Undo ${habit.name} completed today" else "Mark ${habit.name} done today"
        )

        bgTint(
            R.id.habit_cross,
            if (todayMark == HabitMark.CROSS) HABIT_RED else (HABIT_RED and 0x00FFFFFF) or 0x33000000
        )
        setTextColor(R.id.habit_cross, if (todayMark == HabitMark.CROSS) android.graphics.Color.WHITE else HABIT_RED)
        setContentDescription(
            R.id.habit_cross,
            if (todayMark == HabitMark.CROSS) "Undo ${habit.name} missed today" else "Mark ${habit.name} missed today"
        )

        if (interactive) {
            setOnClickFillInIntent(R.id.habit_check, Intent().putExtra("card", "check:${habit.id}"))
            setOnClickFillInIntent(R.id.habit_cross, Intent().putExtra("card", "cross:${habit.id}"))
        }
    }

    override fun render(context: Context, id: Int): RemoteViews {
        val style = widgetStyle(context, id)
        val state = prefs(context, id)
        val config = if (context is PreviewContext && id <= 0) {
            HabitTrackerConfig()
        } else {
            HabitStore.readOrMigrate(state)
        }
        val today = LocalDate.now()
        val recentDays = (6L downTo 0L).map { today.minusDays(it) }
        val doneToday = config.habits.count { it.markFor(today) == HabitMark.CHECK }
        val manageTap = activityTap(context, id, HabitManagerActivity::class.java, requestSalt = 1)
        val isPreview = context is PreviewContext

        return dayCard(context, id, style, R.layout.day_habit, "Habits", titleSizeSp = 15.5f).apply {
            setOnClickPendingIntent(R.id.day_title, manageTap)
            bgTint(R.id.habit_summary, style.badgeContainer)
            style.setFontText(
                rv = this,
                imgViewId = R.id.habit_summary,
                text = "$doneToday/${config.habits.size}",
                role = FontRole.MONO,
                color = style.accent,
                sizeSp = 11f,
                maxWidthDp = 64,
                bold = true,
                contentDescription = "$doneToday of ${config.habits.size} done today"
            )
            setOnClickPendingIntent(R.id.habit_summary, manageTap)

            bgTint(R.id.habit_manage, style.badgeContainer)
            action(R.id.habit_manage, "＋", "Manage habits", style.ink, manageTap)

            if (config.habits.isEmpty()) {
                setViewVisibility(R.id.habit_list, View.GONE)
                setViewVisibility(R.id.habit_preview_box, View.GONE)
                setViewVisibility(R.id.habit_empty, View.VISIBLE)
                setTextViewText(R.id.habit_empty, style.type("Tap ＋ to add habits"))
                setTextColor(R.id.habit_empty, style.secondary)
                setOnClickPendingIntent(R.id.habit_empty, manageTap)
            } else if (isPreview) {
                setViewVisibility(R.id.habit_list, View.GONE)
                setViewVisibility(R.id.habit_empty, View.GONE)
                setViewVisibility(R.id.habit_preview_box, View.VISIBLE)
                removeAllViews(R.id.habit_preview_box)
                config.habits.take(3).forEach { habit ->
                    addView(R.id.habit_preview_box, buildHabitRow(context, style, habit, today, recentDays, interactive = false))
                }
            } else {
                setViewVisibility(R.id.habit_empty, View.GONE)
                setViewVisibility(R.id.habit_preview_box, View.GONE)
                setViewVisibility(R.id.habit_list, View.VISIBLE)
                val rows = RemoteViews.RemoteCollectionItems.Builder()
                    .setHasStableIds(true)
                    .setViewTypeCount(1)
                config.habits.forEach { habit ->
                    rows.addItem(
                        habit.id.hashCode().toLong(),
                        buildHabitRow(context, style, habit, today, recentDays, interactive = true)
                    )
                }
                setRemoteAdapter(R.id.habit_list, rows.build())
                setPendingIntentTemplate(R.id.habit_list, template(context, id))
            }
        }
    }

    private companion object {
        const val HABIT_GREEN = 0xFF2EB67D.toInt()
        const val HABIT_RED = 0xFFE5484D.toInt()
    }
}

class ChecklistProvider : LabProvider() {
    override fun act(context: Context, id: Int, action: String) {
        if (!action.startsWith("card-toggle:")) return
        val itemId = action.removePrefix("card-toggle:")
        val state = prefs(context, id)
        val current = ChecklistStore.readOrMigrate(state)
        ChecklistStore.save(state, current.toggle(itemId))
    }

    private fun buildTaskRow(
        context: Context,
        style: WidgetStyle,
        item: ChecklistItem,
        interactive: Boolean
    ): RemoteViews = RemoteViews(context.packageName, R.layout.day_checklist_row).apply {
        bgTint(R.id.task_row, style.rowContainer)
        bgTint(
            R.id.task_check,
            if (item.done) 0xFF2EB67D.toInt() else style.badgeContainer
        )
        setTextViewText(R.id.task_check, if (item.done) "✓" else "○")
        setTextColor(
            R.id.task_check,
            if (item.done) android.graphics.Color.WHITE else style.secondary
        )
        style.setFontText(
            rv = this,
            imgViewId = R.id.task_label,
            text = item.text,
            role = FontRole.BODY,
            color = if (item.done) style.secondary else style.ink,
            sizeSp = 13f,
            maxWidthDp = (style.targetWidthDp.toInt() - 78).coerceIn(120, 220),
            maxLines = 2,
            strike = item.done,
            bold = false,
            contentDescription = null
        )
        setContentDescription(
            R.id.task_row,
            "${item.text}, ${if (item.done) "completed" else "pending"}"
        )
        if (interactive) {
            setOnClickFillInIntent(R.id.task_row, Intent().putExtra("card", "toggle:${item.id}"))
        }
    }

    override fun render(context: Context, id: Int): RemoteViews {
        val style = widgetStyle(context, id)
        val state = prefs(context, id)
        val config = if (context is PreviewContext && id <= 0) {
            ChecklistConfig(
                listOf(
                    ChecklistItem("p1", "Buy fruit", done = true),
                    ChecklistItem("p2", "Read a chapter", done = false),
                    ChecklistItem("p3", "Call home", done = false)
                )
            )
        } else {
            ChecklistStore.readOrMigrate(state)
        }
        val completed = config.items.count { it.done }
        val addTap = activityTap(context, id, ChecklistEditorActivity::class.java, requestSalt = 2) {
            putExtra(ChecklistEditorActivity.EXTRA_FOCUS_ADD, true)
        }
        val manageTap = activityTap(context, id, ChecklistEditorActivity::class.java, requestSalt = 3)
        val isPreview = context is PreviewContext

        return dayCard(context, id, style, R.layout.day_checklist, "Checklist", titleSizeSp = 15.5f).apply {
            setOnClickPendingIntent(R.id.day_title, manageTap)
            bgTint(R.id.checklist_count, style.badgeContainer)
            style.setFontText(
                rv = this,
                imgViewId = R.id.checklist_count,
                text = "$completed/${config.items.size}",
                role = FontRole.MONO,
                color = style.secondary,
                sizeSp = 11f,
                maxWidthDp = 64,
                bold = true,
                contentDescription = "$completed of ${config.items.size} completed"
            )
            setOnClickPendingIntent(R.id.checklist_count, manageTap)

            bgTint(R.id.checklist_add, style.badgeContainer)
            style.setFontText(
                rv = this,
                imgViewId = R.id.checklist_add,
                text = "＋ Add",
                role = FontRole.BODY,
                color = style.accent,
                sizeSp = 12f,
                maxWidthDp = 80,
                bold = true,
                contentDescription = "Add checklist task"
            )
            setOnClickPendingIntent(R.id.checklist_add, addTap)

            if (config.items.isEmpty()) {
                setViewVisibility(R.id.checklist_list, View.GONE)
                setViewVisibility(R.id.checklist_preview_box, View.GONE)
                setViewVisibility(R.id.checklist_empty, View.VISIBLE)
                setTextViewText(R.id.checklist_empty, style.type("Tap ＋ Add to create tasks"))
                setTextColor(R.id.checklist_empty, style.secondary)
                setOnClickPendingIntent(R.id.checklist_empty, addTap)
            } else if (isPreview) {
                setViewVisibility(R.id.checklist_list, View.GONE)
                setViewVisibility(R.id.checklist_empty, View.GONE)
                setViewVisibility(R.id.checklist_preview_box, View.VISIBLE)
                removeAllViews(R.id.checklist_preview_box)
                config.items.take(4).forEach { item ->
                    addView(R.id.checklist_preview_box, buildTaskRow(context, style, item, interactive = false))
                }
            } else {
                setViewVisibility(R.id.checklist_empty, View.GONE)
                setViewVisibility(R.id.checklist_preview_box, View.GONE)
                setViewVisibility(R.id.checklist_list, View.VISIBLE)
                val rows = RemoteViews.RemoteCollectionItems.Builder()
                    .setHasStableIds(true)
                    .setViewTypeCount(1)
                config.items.forEach { item ->
                    rows.addItem(
                        item.id.hashCode().toLong(),
                        buildTaskRow(context, style, item, interactive = true)
                    )
                }
                setRemoteAdapter(R.id.checklist_list, rows.build())
                setPendingIntentTemplate(R.id.checklist_list, template(context, id))
                val revealIndex = state.getInt("reveal_index", -1)
                if (revealIndex in config.items.indices) {
                    setScrollPosition(R.id.checklist_list, revealIndex)
                    state.edit().remove("reveal_index").apply()
                }
            }
        }
    }
}
