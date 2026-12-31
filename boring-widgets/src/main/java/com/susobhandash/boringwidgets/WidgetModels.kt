package com.susobhandash.boringwidgets

import android.content.SharedPreferences
import android.media.session.PlaybackState
import java.net.URLDecoder
import java.net.URLEncoder
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale
import java.util.UUID

internal object WidgetCodec {
    fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")
    fun dec(value: String): String = runCatching { URLDecoder.decode(value, "UTF-8") }.getOrDefault("")
}

// ---------------------------------------------------------------------------
// 1. Habit Tracker (Build51WidgetModels parity + Build 7 repeat-safe migration)
// ---------------------------------------------------------------------------

internal enum class HabitMark(val code: String) {
    NONE("0"),
    CHECK("1"),
    CROSS("2");

    companion object {
        fun fromCode(raw: String?): HabitMark = when (raw) {
            "1" -> CHECK
            "2" -> CROSS
            else -> NONE
        }
    }
}

internal data class HabitEntry(
    val id: String,
    val name: String,
    val history: Map<String, HabitMark> = emptyMap()
) {
    fun markFor(date: LocalDate): HabitMark = history[date.toString()] ?: HabitMark.NONE

    fun withMark(date: LocalDate, mark: HabitMark): HabitEntry {
        val key = date.toString()
        val updated = history.toMutableMap()
        if (mark == HabitMark.NONE) {
            updated.remove(key)
        } else {
            updated[key] = mark
        }
        val trimmed = updated.entries
            .sortedByDescending { it.key }
            .take(MAX_HISTORY_DAYS)
            .associate { it.key to it.value }
        return copy(history = trimmed)
    }

    fun currentStreak(today: LocalDate): Int {
        var streak = 0
        var cursor = if (markFor(today) == HabitMark.CHECK) today else today.minusDays(1)
        var guard = 0
        while (guard < MAX_HISTORY_DAYS) {
            if (markFor(cursor) == HabitMark.CHECK) {
                streak++
                cursor = cursor.minusDays(1)
                guard++
            } else {
                break
            }
        }
        return streak
    }

    companion object {
        const val MAX_HISTORY_DAYS = 60
    }
}

internal data class HabitTrackerConfig(
    val habits: List<HabitEntry> = defaultHabits()
) {
    fun toggleCheck(habitId: String, today: LocalDate): HabitTrackerConfig {
        val target = habits.firstOrNull { it.id == habitId } ?: return this
        val next = if (target.markFor(today) == HabitMark.CHECK) HabitMark.NONE else HabitMark.CHECK
        return setMark(habitId, today, next)
    }

    fun toggleCross(habitId: String, today: LocalDate): HabitTrackerConfig {
        val target = habits.firstOrNull { it.id == habitId } ?: return this
        val next = if (target.markFor(today) == HabitMark.CROSS) HabitMark.NONE else HabitMark.CROSS
        return setMark(habitId, today, next)
    }

    fun setMark(habitId: String, date: LocalDate, mark: HabitMark): HabitTrackerConfig =
        copy(habits = habits.map { if (it.id == habitId) it.withMark(date, mark) else it })

    fun addHabit(name: String): HabitTrackerConfig {
        val clean = name.trim().take(28)
        if (clean.isEmpty() || habits.size >= MAX_HABITS) return this
        return copy(habits = habits + HabitEntry(id = UUID.randomUUID().toString(), name = clean))
    }

    fun renameHabit(habitId: String, newName: String): HabitTrackerConfig {
        val clean = newName.trim().take(28)
        if (clean.isEmpty()) return this
        return copy(habits = habits.map { if (it.id == habitId) it.copy(name = clean) else it })
    }

    fun removeHabit(habitId: String): HabitTrackerConfig =
        copy(habits = habits.filterNot { it.id == habitId })

    fun clearDate(date: LocalDate): HabitTrackerConfig =
        copy(habits = habits.map { it.withMark(date, HabitMark.NONE) })

    fun encode(): String {
        val lines = habits.take(MAX_HABITS).joinToString(";") { entry ->
            val hist = entry.history.entries
                .sortedByDescending { it.key }
                .take(HabitEntry.MAX_HISTORY_DAYS)
                .joinToString(",") { (d, m) -> "$d:${m.code}" }
            "${WidgetCodec.enc(entry.id)}~${WidgetCodec.enc(entry.name)}~${WidgetCodec.enc(hist)}"
        }
        return "v1|$lines"
    }

    companion object {
        const val MAX_HABITS = 8

        fun defaultHabits(): List<HabitEntry> = listOf(
            HabitEntry(id = "h_water", name = "Hydrate"),
            HabitEntry(id = "h_read", name = "Read"),
            HabitEntry(id = "h_move", name = "Move")
        )

        fun decode(raw: String?): HabitTrackerConfig {
            if (raw.isNullOrBlank()) return HabitTrackerConfig()
            val parts = raw.split('|', limit = 2)
            if (parts.size < 2 || parts[0] != "v1") return HabitTrackerConfig()
            if (parts[1].isBlank()) return HabitTrackerConfig(habits = emptyList())
            val parsed = parts[1].split(';')
                .filter { it.isNotBlank() }
                .mapNotNull { chunk ->
                    val fields = chunk.split('~', limit = 3)
                    if (fields.size < 2) return@mapNotNull null
                    val id = WidgetCodec.dec(fields[0]).takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val name = WidgetCodec.dec(fields[1]).trim().take(28).takeIf { it.isNotBlank() }
                        ?: return@mapNotNull null
                    val histRaw = if (fields.size >= 3) WidgetCodec.dec(fields[2]) else ""
                    val history = histRaw.split(',')
                        .mapNotNull { pair ->
                            val kv = pair.split(':', limit = 2)
                            if (kv.size != 2 || kv[0].isBlank()) return@mapNotNull null
                            val validDate = runCatching { LocalDate.parse(kv[0]) }.getOrNull() ?: return@mapNotNull null
                            validDate.toString() to HabitMark.fromCode(kv[1])
                        }
                        .filter { it.second != HabitMark.NONE }
                        .toMap()
                    HabitEntry(id = id, name = name, history = history)
                }
                .take(MAX_HABITS)
            return HabitTrackerConfig(habits = parsed)
        }
    }
}

internal object HabitStore {
    private const val KEY_V8 = "habits_v8"
    private const val KEY_MIGRATED = "habits_migrated_v8"
    private const val KEY_NEEDS_SETUP = "habits_needs_setup"

    fun migrateFromLegacy(content: String, doneEpochDays: Set<String>): HabitTrackerConfig {
        val name = content.trim().take(28).ifBlank { "Drink water" }
        val history = doneEpochDays
            .mapNotNull { raw -> raw.toLongOrNull()?.let { LocalDate.ofEpochDay(it).toString() } }
            .sortedDescending()
            .take(HabitEntry.MAX_HISTORY_DAYS)
            .associateWith { HabitMark.CHECK }
        return HabitTrackerConfig(
            habits = listOf(HabitEntry(id = "h_legacy", name = name, history = history))
        )
    }

    fun readOrMigrate(prefs: SharedPreferences): HabitTrackerConfig {
        val existing = prefs.getString(KEY_V8, null)
        if (existing != null) {
            return HabitTrackerConfig.decode(existing)
        }
        val hasLegacyPlacement = prefs.contains("done") ||
            prefs.contains("content") ||
            prefs.contains("look") ||
            prefs.contains("opacity")
        val config = if (hasLegacyPlacement) {
            migrateFromLegacy(
                content = prefs.getString("content", "").orEmpty(),
                doneEpochDays = prefs.getStringSet("done", emptySet()).orEmpty()
            )
        } else {
            HabitTrackerConfig(habits = HabitTrackerConfig.defaultHabits())
        }
        prefs.edit()
            .putString(KEY_V8, config.encode())
            .putBoolean(KEY_MIGRATED, true)
            .putBoolean(KEY_NEEDS_SETUP, !hasLegacyPlacement)
            .apply()
        return config
    }

    fun save(prefs: SharedPreferences, config: HabitTrackerConfig, clearIntroHint: Boolean = true) {
        prefs.edit()
            .putString(KEY_V8, config.encode())
            .putBoolean(KEY_MIGRATED, true)
            .apply {
                if (clearIntroHint) putBoolean(KEY_NEEDS_SETUP, false)
            }
            .apply()
    }

    fun needsIntro(prefs: SharedPreferences): Boolean = prefs.getBoolean(KEY_NEEDS_SETUP, false)
}

// ---------------------------------------------------------------------------
// 2. Checklist (Stable UUID items + rename-safe completion + Build 7 migration)
// ---------------------------------------------------------------------------

internal data class ChecklistItem(
    val id: String,
    val text: String,
    val done: Boolean = false
)

internal data class ChecklistConfig(
    val items: List<ChecklistItem> = emptyList()
) {
    fun add(rawText: String): ChecklistConfig {
        val clean = rawText.trim().take(160)
        if (clean.isEmpty() || items.size >= MAX_ITEMS) return this
        return copy(items = items + ChecklistItem(id = UUID.randomUUID().toString(), text = clean, done = false))
    }

    fun toggle(id: String): ChecklistConfig =
        copy(items = items.map { if (it.id == id) it.copy(done = !it.done) else it })

    fun rename(id: String, newText: String): ChecklistConfig {
        val clean = newText.trim().take(160)
        if (clean.isEmpty()) return this
        return copy(items = items.map { if (it.id == id) it.copy(text = clean) else it })
    }

    fun remove(id: String): ChecklistConfig =
        copy(items = items.filterNot { it.id == id })

    fun move(fromIndex: Int, toIndex: Int): ChecklistConfig {
        if (fromIndex !in items.indices || toIndex !in items.indices || fromIndex == toIndex) return this
        val mutable = items.toMutableList()
        mutable.add(toIndex, mutable.removeAt(fromIndex))
        return copy(items = mutable)
    }

    fun clearDone(): ChecklistConfig =
        copy(items = items.filterNot { it.done })

    fun encode(): String = items.take(MAX_ITEMS).joinToString("\n") { item ->
        val flag = if (item.done) "1" else "0"
        "${WidgetCodec.enc(item.id)}|$flag|${WidgetCodec.enc(item.text)}"
    }

    companion object {
        const val MAX_ITEMS = 60

        fun decode(raw: String?): ChecklistConfig {
            if (raw.isNullOrBlank()) return ChecklistConfig()
            val items = raw.lineSequence()
                .filter { it.isNotBlank() }
                .mapNotNull { line ->
                    val parts = line.split('|', limit = 3)
                    if (parts.size < 3) return@mapNotNull null
                    val id = WidgetCodec.dec(parts[0]).takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val done = parts[1] == "1"
                    val text = WidgetCodec.dec(parts[2]).trim().take(160).takeIf { it.isNotBlank() }
                        ?: return@mapNotNull null
                    ChecklistItem(id = id, text = text, done = done)
                }
                .take(MAX_ITEMS)
                .toList()
            return ChecklistConfig(items = items)
        }
    }
}

internal object ChecklistStore {
    private const val KEY_V8 = "checklist_v8"
    private const val KEY_MIGRATED = "checklist_migrated_v8"

    fun migrateFromLegacy(rawContent: String, checkedNames: Set<String>): ChecklistConfig {
        val legacyLines = rawContent.lines()
            .map { it.trim().take(160) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(ChecklistConfig.MAX_ITEMS)
        val items = legacyLines.map { line ->
            ChecklistItem(
                id = UUID.randomUUID().toString(),
                text = line,
                done = line in checkedNames
            )
        }
        return ChecklistConfig(items = items)
    }

    fun readOrMigrate(prefs: SharedPreferences): ChecklistConfig {
        val existing = prefs.getString(KEY_V8, null)
        if (existing != null) {
            return ChecklistConfig.decode(existing)
        }
        val config = migrateFromLegacy(
            rawContent = prefs.getString("content", "").orEmpty(),
            checkedNames = prefs.getStringSet("checked", emptySet()).orEmpty()
        )
        prefs.edit()
            .putString(KEY_V8, config.encode())
            .putBoolean(KEY_MIGRATED, true)
            .apply()
        return config
    }

    fun save(prefs: SharedPreferences, config: ChecklistConfig) {
        prefs.edit()
            .putString(KEY_V8, config.encode())
            .putBoolean(KEY_MIGRATED, true)
            .apply()
    }
}

// ---------------------------------------------------------------------------
// 3. Calendar Grid & Locale-Aware Week Layout (7 Equal Columns)
// ---------------------------------------------------------------------------

internal data class CalendarCell(
    val date: LocalDate?,
    val dayNumber: Int?,
    val inMonth: Boolean,
    val isToday: Boolean,
    val isSelected: Boolean,
    val eventCount: Int
)

internal data class CalendarGridData(
    val month: YearMonth,
    val title: String,
    val weekdayHeaders: List<String>,
    val weeks: List<List<CalendarCell>>
)

internal object CalendarGridBuilder {
    fun build(
        month: YearMonth,
        today: LocalDate,
        selectedDate: LocalDate?,
        locale: Locale,
        eventCountsByDate: Map<LocalDate, Int> = emptyMap()
    ): CalendarGridData {
        val firstDayOfWeek = WeekFields.of(locale).firstDayOfWeek
        val weekdayHeaders = (0 until 7).map { offset ->
            val dow = DayOfWeek.of(((firstDayOfWeek.value - 1 + offset) % 7) + 1)
            dow.getDisplayName(TextStyle.NARROW, locale)
        }
        val firstOfMonth = month.atDay(1)
        val leadingBlanks = (firstOfMonth.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
        val daysInMonth = month.lengthOfMonth()
        val weekCount = ((leadingBlanks + daysInMonth + 6) / 7).coerceIn(4, 6)

        val weeks = List(weekCount) { weekIndex ->
            List(7) { colIndex ->
                val cellIndex = weekIndex * 7 + colIndex
                val dayNum = cellIndex - leadingBlanks + 1
                if (dayNum !in 1..daysInMonth) {
                    CalendarCell(
                        date = null,
                        dayNumber = null,
                        inMonth = false,
                        isToday = false,
                        isSelected = false,
                        eventCount = 0
                    )
                } else {
                    val date = month.atDay(dayNum)
                    CalendarCell(
                        date = date,
                        dayNumber = dayNum,
                        inMonth = true,
                        isToday = date == today,
                        isSelected = date == selectedDate,
                        eventCount = eventCountsByDate[date] ?: 0
                    )
                }
            }
        }
        val title = month.format(DateTimeFormatter.ofPattern("MMM yyyy", locale))
        return CalendarGridData(
            month = month,
            title = title,
            weekdayHeaders = weekdayHeaders,
            weeks = weeks
        )
    }
}

// ---------------------------------------------------------------------------
// 4. Daily Quote (BoringLauncher 30-item library + custom quote parity)
// ---------------------------------------------------------------------------

internal data class DailyQuoteItem(
    val id: String,
    val text: String,
    val author: String = "",
    val category: String = "Inspirational",
    val isCustom: Boolean = false
)

internal object DailyQuoteLibrary {
    val categories = listOf("All", "Inspirational", "Motivational", "Positive", "Calm", "Focus", "Custom")

    val preSeeded: List<DailyQuoteItem> = listOf(
        DailyQuoteItem("q01", "Small quiet steps still carry you miles ahead.", "Daily Mantra", "Inspirational"),
        DailyQuoteItem("q02", "Build a life that feels as good inside as it looks outside.", "Daily Mantra", "Inspirational"),
        DailyQuoteItem("q03", "Every ordinary morning holds a fresh beginning.", "Daily Mantra", "Inspirational"),
        DailyQuoteItem("q04", "Clarity arrives when you stop rushing past the moment.", "Daily Mantra", "Inspirational"),
        DailyQuoteItem("q05", "Become the calm energy you wish to meet today.", "Daily Mantra", "Inspirational"),
        DailyQuoteItem("q06", "Your future self is grateful for the patience you choose now.", "Daily Mantra", "Inspirational"),
        DailyQuoteItem("q07", "Start messy, stay steady, finish proud.", "Daily Mantra", "Motivational"),
        DailyQuoteItem("q08", "Consistency beats intensity on every long road.", "Daily Mantra", "Motivational"),
        DailyQuoteItem("q09", "Do the one hard thing first; the rest gets lighter.", "Daily Mantra", "Motivational"),
        DailyQuoteItem("q10", "Action dissolves doubt faster than thinking ever will.", "Daily Mantra", "Motivational"),
        DailyQuoteItem("q11", "Progress counts even when nobody else notices it.", "Daily Mantra", "Motivational"),
        DailyQuoteItem("q12", "Five focused minutes beat an hour of hesitation.", "Daily Mantra", "Motivational"),
        DailyQuoteItem("q13", "Good things are quietly making their way to you.", "Daily Mantra", "Positive"),
        DailyQuoteItem("q14", "Keep it simple, keep it kind, keep it moving.", "Daily Mantra", "Positive"),
        DailyQuoteItem("q15", "Notice three things working well right now.", "Daily Mantra", "Positive"),
        DailyQuoteItem("q16", "A warm smile resets more than just your own mood.", "Daily Mantra", "Positive"),
        DailyQuoteItem("q17", "Lighter thoughts make room for brighter days.", "Daily Mantra", "Positive"),
        DailyQuoteItem("q18", "Celebrate small wins before chasing the next peak.", "Daily Mantra", "Positive"),
        DailyQuoteItem("q19", "Not every notification deserves your heartbeat.", "Daily Mantra", "Calm"),
        DailyQuoteItem("q20", "Unclutter your screen to quiet your mind.", "Daily Mantra", "Calm"),
        DailyQuoteItem("q21", "Breathe out the rush; breathe in what matters.", "Daily Mantra", "Calm"),
        DailyQuoteItem("q22", "Rest is part of the work, not a reward for burning out.", "Daily Mantra", "Calm"),
        DailyQuoteItem("q23", "You do not have to carry tomorrow into this hour.", "Daily Mantra", "Calm"),
        DailyQuoteItem("q24", "Peace grows wherever you choose enough over more.", "Daily Mantra", "Calm"),
        DailyQuoteItem("q25", "Guard your attention like your most valuable hour.", "Daily Mantra", "Focus"),
        DailyQuoteItem("q26", "One tab, one task, one honest effort.", "Daily Mantra", "Focus"),
        DailyQuoteItem("q27", "What you ignore today shapes what you finish tonight.", "Daily Mantra", "Focus"),
        DailyQuoteItem("q28", "Less noise creates sharper craft.", "Daily Mantra", "Focus"),
        DailyQuoteItem("q29", "Presence turns routine into mastery.", "Daily Mantra", "Focus"),
        DailyQuoteItem("q30", "Slow down just enough to move with intention.", "Daily Mantra", "Focus")
    )
}

internal data class DailyQuoteConfig(
    val customQuotes: List<DailyQuoteItem> = emptyList(),
    val selectedQuoteId: String? = null,
    val selectedDate: String = "",
    val dailyRotate: Boolean = true
) {
    val allQuotes: List<DailyQuoteItem>
        get() = DailyQuoteLibrary.preSeeded + customQuotes

    fun resolveActiveQuote(today: LocalDate = LocalDate.now(), legacyOffset: Int = 0): DailyQuoteItem {
        val pool = allQuotes.ifEmpty { DailyQuoteLibrary.preSeeded }
        val chosen = selectedQuoteId?.let { id -> pool.firstOrNull { it.id == id } }
        if (chosen != null && (!dailyRotate || selectedDate == today.toString())) {
            return chosen
        }
        val index = Math.floorMod(today.toEpochDay() + legacyOffset.toLong(), pool.size.toLong()).toInt()
        return pool[index]
    }

    fun selectQuote(quoteId: String, today: LocalDate = LocalDate.now()): DailyQuoteConfig =
        copy(selectedQuoteId = quoteId, selectedDate = today.toString())

    fun addCustomQuote(text: String, author: String = "", today: LocalDate = LocalDate.now()): DailyQuoteConfig {
        val cleanText = text.trim().take(200)
        if (cleanText.isEmpty() || customQuotes.size >= MAX_CUSTOM_QUOTES) return this
        val cleanAuthor = author.trim().take(40)
        val entry = DailyQuoteItem(
            id = "c_${UUID.randomUUID().toString().take(8)}",
            text = cleanText,
            author = cleanAuthor,
            category = "Custom",
            isCustom = true
        )
        return copy(customQuotes = customQuotes + entry, selectedQuoteId = entry.id, selectedDate = today.toString())
    }

    fun removeCustomQuote(quoteId: String): DailyQuoteConfig =
        copy(
            customQuotes = customQuotes.filterNot { it.id == quoteId },
            selectedQuoteId = if (selectedQuoteId == quoteId) null else selectedQuoteId
        )

    fun encode(): String {
        val customEncoded = customQuotes.take(MAX_CUSTOM_QUOTES).joinToString(";") { item ->
            listOf(WidgetCodec.enc(item.id), WidgetCodec.enc(item.text), WidgetCodec.enc(item.author)).joinToString("~")
        }
        return listOf(
            "v1",
            if (dailyRotate) "1" else "0",
            WidgetCodec.enc(selectedQuoteId.orEmpty()),
            WidgetCodec.enc(selectedDate),
            customEncoded
        ).joinToString("|")
    }

    companion object {
        const val MAX_CUSTOM_QUOTES = 40

        fun decode(raw: String?): DailyQuoteConfig {
            if (raw.isNullOrBlank()) return DailyQuoteConfig()
            val parts = raw.split('|', limit = 5)
            if (parts.size < 5 || parts[0] != "v1") return DailyQuoteConfig()
            val rotate = parts[1] != "0"
            val selectedId = WidgetCodec.dec(parts[2]).takeIf { it.isNotBlank() }
            val selectedDate = WidgetCodec.dec(parts[3]).trim()
            val customs = if (parts[4].isBlank()) emptyList() else {
                parts[4].split(';').filter { it.isNotBlank() }.mapNotNull { chunk ->
                    val fields = chunk.split('~', limit = 3)
                    if (fields.size < 2) return@mapNotNull null
                    val id = WidgetCodec.dec(fields[0]).takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val text = WidgetCodec.dec(fields[1]).trim().take(200).takeIf { it.isNotBlank() }
                        ?: return@mapNotNull null
                    val author = fields.getOrNull(2)?.let { WidgetCodec.dec(it).trim().take(40) }.orEmpty()
                    DailyQuoteItem(id = id, text = text, author = author, category = "Custom", isCustom = true)
                }.take(MAX_CUSTOM_QUOTES)
            }
            return DailyQuoteConfig(customQuotes = customs, selectedQuoteId = selectedId, selectedDate = selectedDate, dailyRotate = rotate)
        }
    }
}

// ---------------------------------------------------------------------------
// 5. Media Playback Progress Interpolation Math
// ---------------------------------------------------------------------------

internal data class MediaTimingSnapshot(
    val positionMs: Long,
    val durationMs: Long,
    val playbackSpeed: Float,
    val isPlaying: Boolean,
    val permille: Int
)

internal object MediaProgressCalculator {
    private const val MAX_REASONABLE_DURATION_MS = 12L * 3_600_000L

    fun compute(
        stateCode: Int,
        reportedPositionMs: Long,
        lastPositionUpdateTimeMs: Long,
        playbackSpeed: Float,
        durationMs: Long,
        nowElapsedRealtimeMs: Long
    ): MediaTimingSnapshot? {
        if (durationMs <= 0L || durationMs > MAX_REASONABLE_DURATION_MS || reportedPositionMs < 0L) return null
        val isPlaying = stateCode == PlaybackState.STATE_PLAYING
        val speed = if (playbackSpeed > 0f) playbackSpeed else 0f
        val extra = if (isPlaying && lastPositionUpdateTimeMs > 0L && speed > 0f) {
            ((nowElapsedRealtimeMs - lastPositionUpdateTimeMs).coerceAtLeast(0L) * speed).toLong().coerceAtLeast(0L)
        } else {
            0L
        }
        val position = (reportedPositionMs + extra).coerceIn(0L, durationMs)
        val permille = ((position * 1000L) / durationMs).toInt().coerceIn(0, 1000)
        return MediaTimingSnapshot(
            positionMs = position,
            durationMs = durationMs,
            playbackSpeed = speed,
            isPlaying = isPlaying,
            permille = permille
        )
    }

    fun formatElapsed(ms: Long): String {
        val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            "%d:%02d:%02d".format(Locale.US, hours, minutes, seconds)
        } else {
            "%d:%02d".format(Locale.US, minutes, seconds)
        }
    }
}
