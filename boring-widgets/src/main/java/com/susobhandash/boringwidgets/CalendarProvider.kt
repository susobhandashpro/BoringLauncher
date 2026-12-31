package com.susobhandash.boringwidgets

import android.Manifest
import android.app.PendingIntent
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.provider.CalendarContract
import android.provider.CalendarContract.Attendees
import android.provider.CalendarContract.Events
import android.provider.CalendarContract.Instances
import android.text.Layout
import android.view.View
import android.widget.RemoteViews
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale

internal fun Context.hasAgenda() =
    checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

internal data class MonthCalendarEvent(
    val title: String,
    val startEpochMs: Long,
    val allDay: Boolean,
    val localDate: LocalDate
)

internal fun queryCurrentMonthEvents(context: Context, yearMonth: YearMonth): List<MonthCalendarEvent> {
    if (context is PreviewContext) return emptyList()
    val zone = ZoneId.systemDefault()
    val firstDayOfMonth = yearMonth.atDay(1)
    val lastDayOfMonth = yearMonth.atEndOfMonth()
    val startMs = firstDayOfMonth.minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val endMs = lastDayOfMonth.plusDays(2).atStartOfDay(zone).toInstant().toEpochMilli() - 1L
    val builder = Instances.CONTENT_URI.buildUpon()
    ContentUris.appendId(builder, startMs)
    ContentUris.appendId(builder, endMs)
    val projection = arrayOf(
        Instances.EVENT_ID,
        Instances.TITLE,
        Instances.BEGIN,
        Instances.END,
        Instances.ALL_DAY,
        Instances.STATUS,
        Instances.SELF_ATTENDEE_STATUS
    )
    val out = mutableListOf<MonthCalendarEvent>()
    val seenKeys = HashSet<String>()
    runCatching {
        context.contentResolver.query(
            builder.build(),
            projection,
            null,
            null,
            "${Instances.BEGIN} ASC"
        )?.use { cursor ->
            val eventIdIdx = cursor.getColumnIndex(Instances.EVENT_ID)
            val titleIdx = cursor.getColumnIndex(Instances.TITLE)
            val beginIdx = cursor.getColumnIndex(Instances.BEGIN)
            val endIdx = cursor.getColumnIndex(Instances.END)
            val allDayIdx = cursor.getColumnIndex(Instances.ALL_DAY)
            val statusIdx = cursor.getColumnIndex(Instances.STATUS)
            val attendeeIdx = cursor.getColumnIndex(Instances.SELF_ATTENDEE_STATUS)
            while (cursor.moveToNext() && out.size < 320) {
                val status = if (statusIdx >= 0) cursor.getInt(statusIdx) else Events.STATUS_CONFIRMED
                if (status == Events.STATUS_CANCELED) continue
                val attendee = if (attendeeIdx >= 0) cursor.getInt(attendeeIdx) else Attendees.ATTENDEE_STATUS_NONE
                if (attendee == Attendees.ATTENDEE_STATUS_DECLINED) continue

                val rawTitle = if (titleIdx >= 0) cursor.getString(titleIdx).orEmpty().trim() else ""
                val title = rawTitle.ifEmpty { "Busy" }
                val begin = if (beginIdx >= 0) cursor.getLong(beginIdx) else startMs
                val end = if (endIdx >= 0) cursor.getLong(endIdx).coerceAtLeast(begin) else begin
                val allDay = allDayIdx >= 0 && cursor.getInt(allDayIdx) == 1
                val eventId = if (eventIdIdx >= 0) cursor.getLong(eventIdIdx) else 0L
                val eventZone = if (allDay) ZoneId.of("UTC") else zone
                val startDate = Instant.ofEpochMilli(begin).atZone(eventZone).toLocalDate()
                val endDate = Instant.ofEpochMilli((end - 1L).coerceAtLeast(begin)).atZone(eventZone).toLocalDate()

                var day = maxOf(startDate, firstDayOfMonth)
                val lastDay = minOf(endDate, lastDayOfMonth)
                var guard = 0
                while (!day.isAfter(lastDay) && guard < 31 && out.size < 320) {
                    val dedupKey = "$eventId|$day|$begin"
                    if (seenKeys.add(dedupKey)) {
                        out += MonthCalendarEvent(title = title, startEpochMs = begin, allDay = allDay, localDate = day)
                    }
                    day = day.plusDays(1)
                    guard++
                }
            }
        }
    }
    return out.sortedWith(
        compareBy<MonthCalendarEvent> { it.localDate }
            .thenBy { !it.allDay }
            .thenBy { it.startEpochMs }
    )
}

internal fun openSystemCalendarIntent(date: LocalDate): Intent {
    val builder = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
    val epochMs = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    ContentUris.appendId(builder, epochMs)
    return Intent(Intent.ACTION_VIEW).setData(builder.build()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}

class OpenCalendarActivity : android.app.Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val parsed = runCatching { LocalDate.parse(intent.getStringExtra(EXTRA_OPEN_DATE)) }.getOrNull()
            ?: LocalDate.now()
        runCatching { startActivity(openSystemCalendarIntent(parsed)) }
        finish()
    }

    companion object {
        const val EXTRA_OPEN_DATE = "open_date"
    }
}

class CalendarProvider : LabProvider() {
    private val weekRowIds = intArrayOf(
        R.id.cal_week_0, R.id.cal_week_1, R.id.cal_week_2,
        R.id.cal_week_3, R.id.cal_week_4, R.id.cal_week_5
    )
    private val cellViewIds = arrayOf(
        intArrayOf(R.id.cal_cell_0_0, R.id.cal_cell_0_1, R.id.cal_cell_0_2, R.id.cal_cell_0_3, R.id.cal_cell_0_4, R.id.cal_cell_0_5, R.id.cal_cell_0_6),
        intArrayOf(R.id.cal_cell_1_0, R.id.cal_cell_1_1, R.id.cal_cell_1_2, R.id.cal_cell_1_3, R.id.cal_cell_1_4, R.id.cal_cell_1_5, R.id.cal_cell_1_6),
        intArrayOf(R.id.cal_cell_2_0, R.id.cal_cell_2_1, R.id.cal_cell_2_2, R.id.cal_cell_2_3, R.id.cal_cell_2_4, R.id.cal_cell_2_5, R.id.cal_cell_2_6),
        intArrayOf(R.id.cal_cell_3_0, R.id.cal_cell_3_1, R.id.cal_cell_3_2, R.id.cal_cell_3_3, R.id.cal_cell_3_4, R.id.cal_cell_3_5, R.id.cal_cell_3_6),
        intArrayOf(R.id.cal_cell_4_0, R.id.cal_cell_4_1, R.id.cal_cell_4_2, R.id.cal_cell_4_3, R.id.cal_cell_4_4, R.id.cal_cell_4_5, R.id.cal_cell_4_6),
        intArrayOf(R.id.cal_cell_5_0, R.id.cal_cell_5_1, R.id.cal_cell_5_2, R.id.cal_cell_5_3, R.id.cal_cell_5_4, R.id.cal_cell_5_5, R.id.cal_cell_5_6)
    )
    private val stripCellIds = intArrayOf(
        R.id.cal_strip_0, R.id.cal_strip_1, R.id.cal_strip_2, R.id.cal_strip_3,
        R.id.cal_strip_4, R.id.cal_strip_5, R.id.cal_strip_6
    )

    override fun act(context: Context, id: Int, action: String) {
        val state = prefs(context, id)
        val today = LocalDate.now()
        val offset = state.getInt("offset", 0)
        val edit = state.edit()
        when {
            action == "prev" || action == "strip_prev" -> {
                if (action == "strip_prev" || resolveVariant(state) == CalendarVariant.DAY_STRIP) {
                    val cur = selectedDate(state, today).minusDays(7)
                    val monthOffset = ((cur.year - today.year) * 12 + cur.monthValue - today.monthValue).coerceIn(-120, 120)
                    edit.putInt("offset", monthOffset).putString("selected_date", cur.toString())
                } else {
                    val nextOffset = (offset - 1).coerceAtLeast(-120)
                    val targetMonth = YearMonth.from(today).plusMonths(nextOffset.toLong())
                    edit.putInt("offset", nextOffset)
                        .putString("selected_date", if (nextOffset == 0) today.toString() else targetMonth.atDay(1).toString())
                }
            }
            action == "next" || action == "strip_next" -> {
                if (action == "strip_next" || resolveVariant(state) == CalendarVariant.DAY_STRIP) {
                    val cur = selectedDate(state, today).plusDays(7)
                    val monthOffset = ((cur.year - today.year) * 12 + cur.monthValue - today.monthValue).coerceIn(-120, 120)
                    edit.putInt("offset", monthOffset).putString("selected_date", cur.toString())
                } else {
                    val nextOffset = (offset + 1).coerceAtMost(120)
                    val targetMonth = YearMonth.from(today).plusMonths(nextOffset.toLong())
                    edit.putInt("offset", nextOffset)
                        .putString("selected_date", if (nextOffset == 0) today.toString() else targetMonth.atDay(1).toString())
                }
            }
            action == "today" -> {
                edit.putInt("offset", 0).putString("selected_date", today.toString())
            }
            action == "agenda" -> {
                val cur = resolveVariant(state)
                val next = if (cur == CalendarVariant.MONTH_EVENTS) CalendarVariant.MONTH_GRID else CalendarVariant.MONTH_EVENTS
                edit.putString("cal_variant", next.name).putBoolean("agenda", next == CalendarVariant.MONTH_EVENTS)
            }
            action.startsWith("variant:") -> {
                val target = CalendarVariant.resolve(action.removePrefix("variant:"))
                edit.putString("cal_variant", target.name).putBoolean("agenda", target == CalendarVariant.MONTH_EVENTS)
            }
            action == "cycle_variant" -> {
                val all = CalendarVariant.entries
                val cur = resolveVariant(state)
                val next = all[(all.indexOf(cur) + 1) % all.size]
                edit.putString("cal_variant", next.name).putBoolean("agenda", next == CalendarVariant.MONTH_EVENTS)
            }
            action.startsWith("day:") -> {
                val picked = runCatching { LocalDate.parse(action.removePrefix("day:")) }.getOrNull() ?: return
                val monthOffset = ((picked.year - today.year) * 12 + picked.monthValue - today.monthValue).coerceIn(-120, 120)
                edit.putInt("offset", monthOffset).putString("selected_date", picked.toString())
            }
            else -> return
        }
        edit.apply()
    }

    private fun resolveVariant(state: android.content.SharedPreferences): CalendarVariant {
        val stored = state.getString("cal_variant", null)
        if (stored != null) return CalendarVariant.resolve(stored)
        return if (state.getBoolean("agenda", false)) CalendarVariant.MONTH_EVENTS else CalendarVariant.MONTH_GRID
    }

    private fun selectedDate(state: android.content.SharedPreferences, today: LocalDate): LocalDate =
        runCatching { LocalDate.parse(state.getString("selected_date", null)) }.getOrNull() ?: today

    private fun buildEventRow(
        context: Context,
        style: WidgetStyle,
        event: MonthCalendarEvent,
        today: LocalDate,
        zone: ZoneId,
        timeFmt: DateTimeFormatter,
        interactive: Boolean
    ): RemoteViews = RemoteViews(context.packageName, R.layout.day_calendar_event_row).apply {
        val isPast = event.localDate.isBefore(today)
        val isToday = event.localDate == today
        bgTint(R.id.event_row, style.rowContainer)
        tint(R.id.event_bar, style.accent)
        style.setFontText(
            rv = this,
            imgViewId = R.id.event_day,
            text = event.localDate.dayOfMonth.toString().padStart(2, '0'),
            role = FontRole.MONO,
            color = when {
                isToday -> style.accent
                isPast -> style.secondary
                else -> style.ink
            },
            sizeSp = 12.5f,
            maxWidthDp = 26,
            align = Layout.Alignment.ALIGN_CENTER,
            bold = true,
            contentDescription = null
        )
        style.setFontText(
            rv = this,
            imgViewId = R.id.event_title,
            text = event.title,
            role = FontRole.BODY,
            color = if (isPast) style.secondary else style.ink,
            sizeSp = 12.5f,
            maxWidthDp = (style.targetWidthDp.toInt() - 86).coerceIn(110, 220),
            bold = true,
            contentDescription = null
        )
        val timeText = buildString {
            append(event.localDate.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()))
            append(" · ")
            if (event.allDay) append("All day")
            else append(Instant.ofEpochMilli(event.startEpochMs).atZone(zone).format(timeFmt))
        }
        style.setFontText(
            rv = this,
            imgViewId = R.id.event_time,
            text = timeText,
            role = FontRole.MONO,
            color = style.secondary,
            sizeSp = 10f,
            maxWidthDp = (style.targetWidthDp.toInt() - 86).coerceIn(110, 220),
            bold = false,
            contentDescription = null
        )
        if (interactive) {
            setOnClickFillInIntent(
                R.id.event_row,
                Intent().putExtra(OpenCalendarActivity.EXTRA_OPEN_DATE, event.localDate.toString())
            )
        }
    }

    private fun calendarDatePendingIntent(context: Context, salt: Int, date: LocalDate): PendingIntent =
        PendingIntent.getActivity(
            context,
            salt,
            openSystemCalendarIntent(date),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    override fun render(context: Context, id: Int): RemoteViews {
        val state = prefs(context, id)
        val style = widgetStyle(context, id)
        val today = LocalDate.now()
        val locale = Locale.getDefault()
        val activeVariant = if (context is PreviewContext) {
            style.spec.calendarVariant
        } else {
            resolveVariant(state)
        }
        val month = YearMonth.from(today).plusMonths(state.getInt("offset", 0).toLong())
        val selected = selectedDate(state, today).let {
            if (YearMonth.from(it) == month || activeVariant == CalendarVariant.DAY_STRIP) it
            else if (month == YearMonth.from(today)) today else month.atDay(1)
        }
        val granted = context.hasAgenda()
        val monthEvents = if (granted && context !is PreviewContext) queryCurrentMonthEvents(context, month) else emptyList()
        val eventsByDate = monthEvents.groupBy { it.localDate }
        val eventCounts = eventsByDate.mapValues { it.value.size }
        val gridData = CalendarGridBuilder.build(month, today, selected, locale, eventCounts)
        val zone = ZoneId.systemDefault()
        val timeFmt = DateTimeFormatter.ofPattern("HH:mm", locale)
        val onAccent = if (isColorLight(style.accent)) Color.BLACK else Color.WHITE

        val permissionTap = activityTap(context, id, CalendarPermissionActivity::class.java, requestSalt = 10)
        val wDp = style.targetWidthDp.coerceAtLeast(96f)
        val hDp = style.targetHeightDp.coerceAtLeast(48f)
        val compactBar = hDp < 105f && context !is PreviewContext
        val renderedVariant = if (compactBar) CalendarVariant.DAY_STRIP else activeVariant

        return dayCard(
            context = context,
            id = id,
            style = style,
            layout = R.layout.day_calendar,
            title = gridData.title,
            titleSizeSp = if (compactBar) 13f else 15f,
            widthDp = wDp,
            heightDp = hDp
        ).apply {
            setOnClickPendingIntent(R.id.day_title, click(context, id, "today"))

            bgTint(R.id.day_back, style.badgeContainer)
            action(R.id.day_back, "‹", if (renderedVariant == CalendarVariant.DAY_STRIP) "Previous week" else "Previous month", style.ink, click(context, id, "prev"))
            bgTint(R.id.day_next, style.badgeContainer)
            action(R.id.day_next, "›", if (renderedVariant == CalendarVariant.DAY_STRIP) "Next week" else "Next month", style.ink, click(context, id, "next"))

            setViewVisibility(R.id.cal_mode_tabs, if (compactBar) View.GONE else View.VISIBLE)
            // Direct 3-tab view selector: Grid | Strip | Agenda
            val tabs = listOf(
                Triple(R.id.cal_tab_grid, CalendarVariant.MONTH_GRID, "Grid"),
                Triple(R.id.cal_tab_strip, CalendarVariant.DAY_STRIP, "Strip"),
                Triple(R.id.cal_tab_agenda, CalendarVariant.MONTH_EVENTS, "Agenda")
            )
            tabs.forEach { (viewId, variant, label) ->
                val active = renderedVariant == variant
                bgTint(viewId, if (active) style.accent else style.rowContainer)
                style.setFontText(
                    rv = this,
                    imgViewId = viewId,
                    text = label,
                    role = FontRole.MONO,
                    color = if (active) onAccent else style.secondary,
                    sizeSp = 10.5f,
                    maxWidthDp = 80,
                    align = Layout.Alignment.ALIGN_CENTER,
                    bold = active,
                    contentDescription = "Show $label calendar view"
                )
                setOnClickPendingIntent(viewId, click(context, id, "variant:${variant.name}"))
            }

            setViewVisibility(R.id.cal_grid_container, if (renderedVariant == CalendarVariant.MONTH_GRID) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.cal_strip_container, if (renderedVariant == CalendarVariant.DAY_STRIP) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.cal_agenda_container, if (renderedVariant == CalendarVariant.MONTH_EVENTS) View.VISIBLE else View.GONE)

            when (renderedVariant) {
                CalendarVariant.MONTH_GRID -> {
                    val weekdaysBmp = WidgetFontEngine.renderWeekdaysBitmap(
                        context = context,
                        headers = gridData.weekdayHeaders,
                        preset = style.spec.fontPreset,
                        color = style.secondary,
                        widthDp = (wDp.toInt() - 24).coerceIn(160, 320)
                    )
                    setImageViewBitmap(R.id.cal_weekdays_img, weekdaysBmp)

                    for (weekIdx in 0 until 6) {
                        val rowId = weekRowIds[weekIdx]
                        if (weekIdx >= gridData.weeks.size) {
                            setViewVisibility(rowId, View.GONE)
                            continue
                        }
                        setViewVisibility(rowId, View.VISIBLE)
                        val week = gridData.weeks[weekIdx]
                        for (colIdx in 0 until 7) {
                            val cell = week[colIdx]
                            val cellId = cellViewIds[weekIdx][colIdx]
                            if (cell.date == null || cell.dayNumber == null) {
                                setImageViewBitmap(cellId, null)
                                setViewVisibility(cellId, View.INVISIBLE)
                                setOnClickPendingIntent(cellId, null)
                                setContentDescription(cellId, null)
                            } else {
                                setViewVisibility(cellId, View.VISIBLE)
                                val cellBmp = WidgetFontEngine.renderCalendarCellBitmap(
                                    context = context,
                                    dayText = cell.dayNumber.toString(),
                                    preset = style.spec.fontPreset,
                                    textColor = if (cell.isToday) onAccent else style.ink,
                                    isToday = cell.isToday,
                                    isSelected = cell.isSelected,
                                    accentColor = style.accent,
                                    hasEvents = cell.eventCount > 0,
                                    dotColor = if (cell.isToday) onAccent else style.accent
                                )
                                setImageViewBitmap(cellId, cellBmp)
                                val tap = if (cell.isSelected && context !is PreviewContext) {
                                    calendarDatePendingIntent(context, id * 500 + weekIdx * 7 + colIdx, cell.date)
                                } else {
                                    click(context, id, "day:${cell.date}")
                                }
                                setContentDescription(
                                    cellId,
                                    "${cell.date}${if (cell.eventCount > 0) ", ${cell.eventCount} events" else ""}"
                                )
                                setOnClickPendingIntent(cellId, tap)
                            }
                        }
                    }
                }

                CalendarVariant.DAY_STRIP -> {
                    val firstDay = WeekFields.of(locale).firstDayOfWeek
                    val weekStart = selected.with(TemporalAdjusters.previousOrSame(firstDay))
                    val weekEnd = weekStart.plusDays(6)
                    val stripEvents = if (context is PreviewContext) {
                        listOf(
                            MonthCalendarEvent("Design review", System.currentTimeMillis(), false, today),
                            MonthCalendarEvent("Sync with team", System.currentTimeMillis() + 3_600_000L, false, today)
                        )
                    } else if (granted && YearMonth.from(selected) != month) {
                        queryCurrentMonthEvents(context, YearMonth.from(selected)).filter { it.localDate == selected }
                    } else {
                        eventsByDate[selected].orEmpty()
                    }
                    val stripMonthCounts = if (YearMonth.from(selected) != month && granted && context !is PreviewContext) {
                        queryCurrentMonthEvents(context, YearMonth.from(selected)).groupingBy { it.localDate }.eachCount()
                    } else {
                        eventCounts
                    }

                    for (i in 0 until 7) {
                        val d = weekStart.plusDays(i.toLong())
                        val isToday = d == today
                        val isSelected = d == selected
                        val count = stripMonthCounts[d] ?: 0
                        val cellId = stripCellIds[i]
                        val cellBmp = WidgetFontEngine.renderStripDayBitmap(
                            context = context,
                            weekday = d.dayOfWeek.getDisplayName(TextStyle.SHORT, locale).take(3).uppercase(locale),
                            dayText = d.dayOfMonth.toString(),
                            preset = style.spec.fontPreset,
                            wdColor = if (isToday) onAccent else style.secondary,
                            dayColor = if (isToday) onAccent else style.ink,
                            isToday = isToday,
                            isSelected = isSelected,
                            fillColor = if (isToday) style.accent else style.rowContainer,
                            accentColor = style.accent,
                            eventCount = count,
                            dotColor = if (isToday) onAccent else style.accent
                        )
                        setImageViewBitmap(cellId, cellBmp)
                        setContentDescription(cellId, "${d.dayOfWeek.name} ${d.dayOfMonth}, $count events")
                        setOnClickPendingIntent(
                            cellId,
                            if (isSelected && context !is PreviewContext) calendarDatePendingIntent(context, id * 500 + 200 + i, d)
                            else click(context, id, "day:$d")
                        )
                    }

                    bgTint(R.id.cal_strip_prev, style.badgeContainer)
                    action(R.id.cal_strip_prev, "‹", "Previous week", style.ink, click(context, id, "strip_prev"))
                    bgTint(R.id.cal_strip_next, style.badgeContainer)
                    action(R.id.cal_strip_next, "›", "Next week", style.ink, click(context, id, "strip_next"))
                    val rangeFmt = DateTimeFormatter.ofPattern("d MMM", locale)
                    val weekCaption = if (selected == today) {
                        "${weekStart.format(rangeFmt)} – ${weekEnd.format(rangeFmt)}"
                    } else {
                        "${weekStart.format(rangeFmt)} – ${weekEnd.format(rangeFmt)} · Today"
                    }
                    style.setFontText(
                        rv = this,
                        imgViewId = R.id.cal_strip_week_label,
                        text = weekCaption,
                        role = FontRole.MONO,
                        color = if (selected != today) style.accent else style.secondary,
                        sizeSp = 10.5f,
                        maxWidthDp = (wDp.toInt() - 104).coerceIn(110, 220),
                        align = Layout.Alignment.ALIGN_CENTER,
                        bold = selected != today,
                        contentDescription = "Jump to today ($weekCaption)"
                    )
                    setOnClickPendingIntent(R.id.cal_strip_week_label, click(context, id, "today"))

                    if (!granted && context !is PreviewContext) {
                        setViewVisibility(R.id.cal_strip_events, View.GONE)
                        setViewVisibility(R.id.cal_strip_preview, View.GONE)
                        setViewVisibility(R.id.cal_strip_empty, View.VISIBLE)
                        setTextColor(R.id.cal_strip_empty, style.accent)
                        setTextViewText(R.id.cal_strip_empty, style.type("＋ Allow calendar access to see events"))
                        setOnClickPendingIntent(R.id.cal_strip_empty, permissionTap)
                    } else if (context is PreviewContext) {
                        setViewVisibility(R.id.cal_strip_events, View.GONE)
                        setViewVisibility(R.id.cal_strip_empty, View.GONE)
                        setViewVisibility(R.id.cal_strip_preview, View.VISIBLE)
                        removeAllViews(R.id.cal_strip_preview)
                        stripEvents.forEach { ev ->
                            addView(R.id.cal_strip_preview, buildEventRow(context, style, ev, today, zone, timeFmt, interactive = false))
                        }
                    } else if (stripEvents.isEmpty()) {
                        setViewVisibility(R.id.cal_strip_events, View.GONE)
                        setViewVisibility(R.id.cal_strip_preview, View.GONE)
                        setViewVisibility(R.id.cal_strip_empty, View.VISIBLE)
                        setTextColor(R.id.cal_strip_empty, style.secondary)
                        setTextViewText(
                            R.id.cal_strip_empty,
                            style.type("No events on ${selected.format(DateTimeFormatter.ofPattern("d MMM", locale))}")
                        )
                        setOnClickPendingIntent(
                            R.id.cal_strip_empty,
                            calendarDatePendingIntent(context, id * 500 + 260, selected)
                        )
                    } else {
                        setViewVisibility(R.id.cal_strip_empty, View.GONE)
                        setViewVisibility(R.id.cal_strip_preview, View.GONE)
                        setViewVisibility(R.id.cal_strip_events, View.VISIBLE)
                        val rows = RemoteViews.RemoteCollectionItems.Builder().setHasStableIds(true).setViewTypeCount(1)
                        stripEvents.forEachIndexed { idx, ev ->
                            rows.addItem(idx.toLong(), buildEventRow(context, style, ev, today, zone, timeFmt, interactive = true))
                        }
                        setRemoteAdapter(R.id.cal_strip_events, rows.build())
                        setPendingIntentTemplate(
                            R.id.cal_strip_events,
                            activityTap(context, id, OpenCalendarActivity::class.java, requestSalt = 41)
                        )
                    }
                }

                CalendarVariant.MONTH_EVENTS -> {
                    val displayed = if (month == YearMonth.from(today)) {
                        monthEvents.filter { !it.localDate.isBefore(today) }
                    } else {
                        monthEvents
                    }
                    if (!granted && context !is PreviewContext) {
                        setViewVisibility(R.id.cal_agenda_list, View.GONE)
                        setViewVisibility(R.id.cal_agenda_preview, View.GONE)
                        setViewVisibility(R.id.cal_agenda_empty, View.VISIBLE)
                        setTextColor(R.id.cal_agenda_empty, style.accent)
                        setTextViewText(R.id.cal_agenda_empty, style.type("＋ Allow calendar access to view month events"))
                        setOnClickPendingIntent(R.id.cal_agenda_empty, permissionTap)
                    } else if (context is PreviewContext) {
                        setViewVisibility(R.id.cal_agenda_list, View.GONE)
                        setViewVisibility(R.id.cal_agenda_empty, View.GONE)
                        setViewVisibility(R.id.cal_agenda_preview, View.VISIBLE)
                        removeAllViews(R.id.cal_agenda_preview)
                        addView(
                            R.id.cal_agenda_preview,
                            buildEventRow(
                                context, style,
                                MonthCalendarEvent("Agenda preview", System.currentTimeMillis(), false, today),
                                today, zone, timeFmt, interactive = false
                            )
                        )
                    } else if (displayed.isEmpty()) {
                        setViewVisibility(R.id.cal_agenda_list, View.GONE)
                        setViewVisibility(R.id.cal_agenda_preview, View.GONE)
                        setViewVisibility(R.id.cal_agenda_empty, View.VISIBLE)
                        setTextColor(R.id.cal_agenda_empty, style.secondary)
                        setTextViewText(
                            R.id.cal_agenda_empty,
                            style.type(if (month == YearMonth.from(today)) "No upcoming events this month" else "No events in ${gridData.title}")
                        )
                        setOnClickPendingIntent(
                            R.id.cal_agenda_empty,
                            calendarDatePendingIntent(context, id * 500 + 300, month.atDay(1))
                        )
                    } else {
                        setViewVisibility(R.id.cal_agenda_empty, View.GONE)
                        setViewVisibility(R.id.cal_agenda_preview, View.GONE)
                        setViewVisibility(R.id.cal_agenda_list, View.VISIBLE)
                        val rows = RemoteViews.RemoteCollectionItems.Builder().setHasStableIds(true).setViewTypeCount(1)
                        displayed.forEachIndexed { idx, ev ->
                            rows.addItem(
                                idx.toLong(),
                                buildEventRow(context, style, ev, today, zone, timeFmt, interactive = true)
                            )
                        }
                        setRemoteAdapter(R.id.cal_agenda_list, rows.build())
                        setPendingIntentTemplate(
                            R.id.cal_agenda_list,
                            activityTap(context, id, OpenCalendarActivity::class.java, requestSalt = 40)
                        )
                    }
                }
            }

            // Bottom selected-date event bar
            bgTint(R.id.cal_bottom_card, style.rowContainer)
            tint(R.id.cal_bottom_bar, style.accent)
            val dateBadgeFmt = DateTimeFormatter.ofPattern("d MMM", locale)
            val bottomMaxW = (wDp.toInt() - 46).coerceIn(140, 260)
            when {
                compactBar -> {
                    setViewVisibility(R.id.cal_bottom_card, View.GONE)
                }
                renderedVariant == CalendarVariant.DAY_STRIP -> {
                    setViewVisibility(R.id.cal_bottom_card, View.VISIBLE)
                    val caption = "${selected.format(dateBadgeFmt)} · Tap ‹ › to switch week"
                    style.setFontText(
                        rv = this,
                        imgViewId = R.id.day_sub,
                        text = caption,
                        role = FontRole.BODY,
                        color = style.secondary,
                        sizeSp = 11f,
                        maxWidthDp = bottomMaxW,
                        bold = false,
                        contentDescription = caption
                    )
                    val calTap = calendarDatePendingIntent(context, id * 500 + 440, selected)
                    setOnClickPendingIntent(R.id.day_sub, calTap)
                    setOnClickPendingIntent(R.id.cal_bottom_card, calTap)
                }
                renderedVariant == CalendarVariant.MONTH_EVENTS -> {
                    setViewVisibility(R.id.cal_bottom_card, View.VISIBLE)
                    val returnTap = click(context, id, "variant:MONTH_GRID")
                    val caption = "‹  Back to month grid"
                    style.setFontText(
                        rv = this,
                        imgViewId = R.id.day_sub,
                        text = caption,
                        role = FontRole.BODY,
                        color = style.accent,
                        sizeSp = 11f,
                        maxWidthDp = bottomMaxW,
                        bold = true,
                        contentDescription = "Return to month grid"
                    )
                    setOnClickPendingIntent(R.id.day_sub, returnTap)
                    setOnClickPendingIntent(R.id.cal_bottom_card, returnTap)
                }
                !granted -> {
                    setViewVisibility(R.id.cal_bottom_card, View.VISIBLE)
                    val caption = "＋ Enable agenda to show events on ${selected.format(dateBadgeFmt)}"
                    style.setFontText(
                        rv = this,
                        imgViewId = R.id.day_sub,
                        text = caption,
                        role = FontRole.BODY,
                        color = style.accent,
                        sizeSp = 11f,
                        maxWidthDp = bottomMaxW,
                        maxLines = 2,
                        bold = true,
                        contentDescription = "Allow calendar access for agenda"
                    )
                    setOnClickPendingIntent(R.id.day_sub, permissionTap)
                    setOnClickPendingIntent(R.id.cal_bottom_card, permissionTap)
                }
                else -> {
                    setViewVisibility(R.id.cal_bottom_card, View.VISIBLE)
                    val selectedEvents = if (YearMonth.from(selected) != month) {
                        queryCurrentMonthEvents(context, YearMonth.from(selected)).filter { it.localDate == selected }
                    } else {
                        eventsByDate[selected].orEmpty()
                    }
                    if (selectedEvents.isNotEmpty()) {
                        val first = selectedEvents.first()
                        val whenStr = if (first.allDay) "All day" else Instant.ofEpochMilli(first.startEpochMs).atZone(zone).format(timeFmt)
                        val extra = if (selectedEvents.size > 1) " (+${selectedEvents.size - 1} more)" else ""
                        val caption = "${selected.format(dateBadgeFmt)} · ${first.title} · $whenStr$extra"
                        val openTap = calendarDatePendingIntent(context, id * 500 + 450, selected)
                        style.setFontText(
                            rv = this,
                            imgViewId = R.id.day_sub,
                            text = caption,
                            role = FontRole.BODY,
                            color = style.ink,
                            sizeSp = 11f,
                            maxWidthDp = bottomMaxW,
                            maxLines = 2,
                            bold = false,
                            contentDescription = caption
                        )
                        setOnClickPendingIntent(R.id.day_sub, openTap)
                        setOnClickPendingIntent(R.id.cal_bottom_card, openTap)
                    } else {
                        val label = "${selected.format(dateBadgeFmt)} · No events · Open Agenda ›"
                        val agendaTap = click(context, id, "variant:MONTH_EVENTS")
                        style.setFontText(
                            rv = this,
                            imgViewId = R.id.day_sub,
                            text = label,
                            role = FontRole.BODY,
                            color = style.secondary,
                            sizeSp = 11f,
                            maxWidthDp = bottomMaxW,
                            bold = false,
                            contentDescription = label
                        )
                        setOnClickPendingIntent(R.id.day_sub, agendaTap)
                        setOnClickPendingIntent(R.id.cal_bottom_card, agendaTap)
                    }
                }
            }
        }
    }

    private fun isColorLight(color: Int): Boolean {
        val r = Color.red(color) / 255.0
        val g = Color.green(color) / 255.0
        val b = Color.blue(color) / 255.0
        return (0.2126 * r + 0.7152 * g + 0.0722 * b) > 0.52
    }
}
