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

// ---------------------------------------------------------------------------
// 6. Photo Slider Widget Config & Index Math (Build 12)
// ---------------------------------------------------------------------------

internal data class PhotoSliderConfig(
    val folderUri: String? = null,
    val folderName: String? = null,
    val intervalMinutes: Int = 0, // 0 = Manual, else 15 / 30 / 60 / 1440
    val currentIndex: Int = 0,
    val currentUri: String? = null,
    val fitCrop: Boolean = true
) {
    fun encode(): String = listOf(
        "v1",
        WidgetCodec.enc(folderUri.orEmpty()),
        WidgetCodec.enc(folderName.orEmpty()),
        intervalMinutes.coerceAtLeast(0).toString(),
        currentIndex.coerceAtLeast(0).toString(),
        WidgetCodec.enc(currentUri.orEmpty()),
        if (fitCrop) "1" else "0"
    ).joinToString("|")

    companion object {
        fun wrapIndex(current: Int, delta: Int, total: Int): Int {
            if (total <= 0) return 0
            return Math.floorMod(current + delta, total)
        }

        fun decode(raw: String?): PhotoSliderConfig {
            if (raw.isNullOrBlank()) return PhotoSliderConfig()
            val parts = raw.split('|', limit = 7)
            if (parts.size < 6 || parts[0] != "v1") return PhotoSliderConfig()
            return PhotoSliderConfig(
                folderUri = WidgetCodec.dec(parts[1]).takeIf { it.isNotBlank() },
                folderName = WidgetCodec.dec(parts[2]).takeIf { it.isNotBlank() },
                intervalMinutes = parts[3].toIntOrNull()?.coerceAtLeast(0) ?: 0,
                currentIndex = parts[4].toIntOrNull()?.coerceAtLeast(0) ?: 0,
                currentUri = WidgetCodec.dec(parts[5]).takeIf { it.isNotBlank() },
                fitCrop = parts.getOrNull(6) != "0"
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 7. Link Notes & Quick Notes (Build 12)
// ---------------------------------------------------------------------------

internal data class LinkNoteItem(
    val id: String,
    val title: String,
    val url: String? = null,
    val note: String? = null,
    val sourceLabel: String? = null,
    val createdAtEpochMs: Long = 0L
) {
    val hasDirectUrl: Boolean
        get() = !url.isNullOrBlank()

    fun displaySubtitle(): String = when {
        !note.isNullOrBlank() && !url.isNullOrBlank() -> "${compactHost(url)} · $note"
        !url.isNullOrBlank() -> compactHost(url)
        !note.isNullOrBlank() -> note
        else -> "Saved note"
    }

    private fun compactHost(rawUrl: String): String = rawUrl
        .removePrefix("https://")
        .removePrefix("http://")
        .removePrefix("www.")
        .trimEnd('/')
}

internal object LinkNotesCodec {
    const val MAX_ITEMS = 40
    private val HTTP_URL_REGEX = Regex("""https?://[^\s<>"'\)\]]+""", RegexOption.IGNORE_CASE)

    fun extractHttpUrl(vararg candidates: String?): String? {
        for (candidate in candidates) {
            if (candidate.isNullOrBlank()) continue
            val match = HTTP_URL_REGEX.find(candidate) ?: continue
            val cleaned = match.value.trimEnd('.', ',', ';', ')', ']', '>', '"', '\'')
            if (cleaned.startsWith("http://", ignoreCase = true) ||
                cleaned.startsWith("https://", ignoreCase = true)
            ) {
                return cleaned
            }
        }
        return null
    }

    fun normalizeUrl(rawUrl: String?): String? {
        val trimmed = rawUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val extracted = extractHttpUrl(trimmed)
        if (extracted != null) return extracted
        if (!trimmed.contains("://") && trimmed.contains('.') && !trimmed.contains(' ')) {
            return "https://$trimmed"
        }
        return trimmed
    }

    fun upsert(
        existing: List<LinkNoteItem>,
        title: String,
        url: String?,
        note: String? = null,
        sourceLabel: String? = null,
        nowEpochMs: Long = System.currentTimeMillis()
    ): List<LinkNoteItem> {
        val cleanUrl = normalizeUrl(url)
        val cleanNote = note?.trim()?.take(320)?.takeIf { it.isNotEmpty() }
        val cleanSource = sourceLabel?.trim()?.take(40)?.takeIf { it.isNotEmpty() }
        val cleanTitle = title.trim().take(120).ifBlank {
            cleanUrl ?: cleanNote?.lineSequence()?.firstOrNull()?.take(80) ?: cleanSource ?: "Quick note"
        }
        if (cleanUrl == null && cleanNote == null && title.isBlank()) return existing

        val dupIndex = if (cleanUrl != null) {
            existing.indexOfFirst { it.url?.equals(cleanUrl, ignoreCase = true) == true }
        } else {
            -1
        }
        if (dupIndex >= 0) {
            val prev = existing[dupIndex]
            val merged = prev.copy(
                title = cleanTitle.ifBlank { prev.title },
                url = cleanUrl ?: prev.url,
                note = cleanNote ?: prev.note,
                sourceLabel = cleanSource ?: prev.sourceLabel,
                createdAtEpochMs = nowEpochMs
            )
            return listOf(merged) + existing.filterIndexed { idx, _ -> idx != dupIndex }
        }

        val created = LinkNoteItem(
            id = "ln_${UUID.randomUUID().toString().take(8)}",
            title = cleanTitle,
            url = cleanUrl,
            note = cleanNote,
            sourceLabel = cleanSource,
            createdAtEpochMs = nowEpochMs
        )
        return (listOf(created) + existing).take(MAX_ITEMS)
    }

    fun update(existing: List<LinkNoteItem>, id: String, title: String, url: String?, note: String?): List<LinkNoteItem> {
        val cleanUrl = normalizeUrl(url)
        val cleanNote = note?.trim()?.take(320)?.takeIf { it.isNotEmpty() }
        return existing.map { item ->
            if (item.id != id) item
            else item.copy(
                title = title.trim().take(120).ifBlank { cleanUrl ?: item.title },
                url = cleanUrl,
                note = cleanNote
            )
        }
    }

    fun remove(existing: List<LinkNoteItem>, id: String): List<LinkNoteItem> =
        existing.filterNot { it.id == id }

    fun encode(items: List<LinkNoteItem>): String {
        val encoded = items.take(MAX_ITEMS).joinToString(";") { item ->
            listOf(
                WidgetCodec.enc(item.id),
                WidgetCodec.enc(item.title),
                WidgetCodec.enc(item.url.orEmpty()),
                WidgetCodec.enc(item.note.orEmpty()),
                WidgetCodec.enc(item.sourceLabel.orEmpty()),
                item.createdAtEpochMs.toString()
            ).joinToString("~")
        }
        return "v1|$encoded"
    }

    fun decode(raw: String?): List<LinkNoteItem> {
        if (raw.isNullOrBlank()) return emptyList()
        val parts = raw.split('|', limit = 2)
        if (parts.size < 2 || parts[0] != "v1" || parts[1].isBlank()) return emptyList()
        return parts[1].split(';')
            .filter { it.isNotBlank() }
            .mapNotNull { chunk ->
                val f = chunk.split('~', limit = 6)
                if (f.size < 2) return@mapNotNull null
                val id = WidgetCodec.dec(f[0]).takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val title = WidgetCodec.dec(f[1]).takeIf { it.isNotBlank() } ?: return@mapNotNull null
                LinkNoteItem(
                    id = id,
                    title = title,
                    url = f.getOrNull(2)?.let { WidgetCodec.dec(it) }?.takeIf { it.isNotBlank() },
                    note = f.getOrNull(3)?.let { WidgetCodec.dec(it) }?.takeIf { it.isNotBlank() },
                    sourceLabel = f.getOrNull(4)?.let { WidgetCodec.dec(it) }?.takeIf { it.isNotBlank() },
                    createdAtEpochMs = f.getOrNull(5)?.toLongOrNull() ?: 0L
                )
            }
            .take(MAX_ITEMS)
    }

    fun formatAsPlainText(items: List<LinkNoteItem>): String = items.joinToString("\n\n") { item ->
        buildString {
            append(item.title)
            item.url?.let { append('\n').append(it) }
            item.note?.let { append('\n').append(it) }
        }
    }
}

// ---------------------------------------------------------------------------
// 8. Screen-Time Budget Math (Build 12)
// ---------------------------------------------------------------------------

internal data class ScreenTimeBudgetSummary(
    val usedMs: Long,
    val goalMs: Long,
    val ratio: Float,
    val percent: Int,
    val isOverBudget: Boolean,
    val usedLabel: String,
    val goalLabel: String,
    val statusLabel: String
)

internal object ScreenTimeBudgetCalculator {
    const val MIN_GOAL_MINUTES = 30
    const val MAX_GOAL_MINUTES = 720
    const val DEFAULT_GOAL_MINUTES = 180

    fun clampGoalMinutes(minutes: Int): Int = minutes.coerceIn(MIN_GOAL_MINUTES, MAX_GOAL_MINUTES)

    fun compute(usedMs: Long, goalMinutes: Int): ScreenTimeBudgetSummary {
        val clampedGoalMin = clampGoalMinutes(goalMinutes)
        val goalMs = clampedGoalMin * 60_000L
        val safeUsedMs = usedMs.coerceAtLeast(0L)
        val ratio = (safeUsedMs.toFloat() / goalMs.toFloat()).coerceIn(0f, 1f)
        val percent = ((safeUsedMs.toDouble() / goalMs.toDouble()) * 100.0).toInt().coerceAtLeast(0)
        val over = safeUsedMs > goalMs
        val deltaMs = kotlin.math.abs(goalMs - safeUsedMs)
        val usedLabel = formatDuration(safeUsedMs)
        val goalLabel = formatDuration(goalMs)
        val statusLabel = if (over) {
            "${formatDuration(deltaMs)} over budget"
        } else {
            "${formatDuration(deltaMs)} left today"
        }
        return ScreenTimeBudgetSummary(
            usedMs = safeUsedMs,
            goalMs = goalMs,
            ratio = ratio,
            percent = percent,
            isOverBudget = over,
            usedLabel = usedLabel,
            goalLabel = goalLabel,
            statusLabel = statusLabel
        )
    }

    fun formatDuration(ms: Long): String {
        val totalMinutes = (ms.coerceAtLeast(0L) / 60_000L)
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        return when {
            hours > 0L && mins > 0L -> "${hours}h ${mins}m"
            hours > 0L -> "${hours}h"
            else -> "${mins}m"
        }
    }
}

// ---------------------------------------------------------------------------
// 9. Priority Contacts Config & Codec (Build 12)
// ---------------------------------------------------------------------------

internal data class PriorityContactEntry(
    val id: String,
    val name: String,
    val phone: String = "",
    val email: String = "",
    val badge: String = "",
    val accentIndex: Int = 0
) {
    val initials: String
        get() {
            val words = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            return when {
                words.isEmpty() -> "?"
                words.size == 1 -> words[0].take(2).uppercase(Locale.US)
                else -> "${words[0].first()}${words[1].first()}".uppercase(Locale.US)
            }
        }
}

internal data class PriorityContactsConfig(
    val contacts: List<PriorityContactEntry> = emptyList(),
    val directCall: Boolean = false
) {
    fun addOrUpdate(
        name: String,
        phone: String = "",
        email: String = "",
        badge: String = "",
        existingId: String? = null
    ): PriorityContactsConfig {
        val cleanName = name.trim().take(32)
        val cleanPhone = phone.trim().take(28)
        val cleanEmail = email.trim().take(64)
        val cleanBadge = badge.trim().take(16)
        if (cleanName.isEmpty() || (cleanPhone.isEmpty() && cleanEmail.isEmpty())) return this
        if (existingId != null) {
            return copy(
                contacts = contacts.map {
                    if (it.id == existingId) {
                        it.copy(name = cleanName, phone = cleanPhone, email = cleanEmail, badge = cleanBadge)
                    } else it
                }
            )
        }
        if (contacts.size >= MAX_CONTACTS) return this
        return copy(
            contacts = contacts + PriorityContactEntry(
                id = "pc_${UUID.randomUUID().toString().take(8)}",
                name = cleanName,
                phone = cleanPhone,
                email = cleanEmail,
                badge = cleanBadge,
                accentIndex = contacts.size % 6
            )
        )
    }

    fun removeContact(id: String): PriorityContactsConfig =
        copy(contacts = contacts.filterNot { it.id == id })

    fun encode(): String {
        val entriesEncoded = contacts.take(MAX_CONTACTS).joinToString(";") { c ->
            listOf(
                WidgetCodec.enc(c.id),
                WidgetCodec.enc(c.name),
                WidgetCodec.enc(c.phone),
                WidgetCodec.enc(c.email),
                WidgetCodec.enc(c.badge),
                c.accentIndex.toString()
            ).joinToString("~")
        }
        return "v1|${if (directCall) "1" else "0"}|$entriesEncoded"
    }

    companion object {
        const val MAX_CONTACTS = 6

        fun decode(raw: String?): PriorityContactsConfig {
            if (raw.isNullOrBlank()) return PriorityContactsConfig()
            val parts = raw.split('|', limit = 3)
            if (parts.size < 3 || parts[0] != "v1") return PriorityContactsConfig()
            val direct = parts[1] == "1"
            val list = if (parts[2].isBlank()) emptyList() else {
                parts[2].split(';')
                    .filter { it.isNotBlank() }
                    .mapIndexedNotNull { idx, chunk ->
                        val f = chunk.split('~', limit = 6)
                        if (f.size < 3) return@mapIndexedNotNull null
                        val id = WidgetCodec.dec(f[0]).takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
                        val name = WidgetCodec.dec(f[1]).takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
                        val phone = WidgetCodec.dec(f[2])
                        val email = f.getOrNull(3)?.let { WidgetCodec.dec(it) }.orEmpty()
                        if (phone.isBlank() && email.isBlank()) return@mapIndexedNotNull null
                        val badge = f.getOrNull(4)?.let { WidgetCodec.dec(it) }.orEmpty()
                        val accent = f.getOrNull(5)?.toIntOrNull() ?: (idx % 6)
                        PriorityContactEntry(id = id, name = name, phone = phone, email = email, badge = badge, accentIndex = accent)
                    }
                    .take(MAX_CONTACTS)
            }
            return PriorityContactsConfig(contacts = list, directCall = direct)
        }
    }
}

// ---------------------------------------------------------------------------
// 10. Coffee Tracker Config, Multi-Step Undo & Teddy Celebration (Build 12)
// ---------------------------------------------------------------------------

internal data class CoffeeTapSnapshot(
    val count: Int,
    val lastTapEpochMs: Long
)

internal data class CoffeeEntry(
    val id: String,
    val label: String,
    val count: Int = 0,
    val lastTapEpochMs: Long = 0L,
    val undoHistory: List<CoffeeTapSnapshot> = emptyList(),
    val celebrateUntilEpochMs: Long = 0L
) {
    val canUndo: Boolean
        get() = undoHistory.isNotEmpty() || count > 0

    fun isCelebrating(nowEpochMs: Long): Boolean =
        celebrateUntilEpochMs > nowEpochMs
}

internal data class CoffeeTrackerConfig(
    val entries: List<CoffeeEntry> = defaultEntries()
) {
    fun addEntry(label: String): CoffeeTrackerConfig {
        val clean = label.trim().take(24)
        if (clean.isEmpty() || entries.size >= MAX_ENTRIES) return this
        return copy(
            entries = entries + CoffeeEntry(
                id = "cf_${UUID.randomUUID().toString().take(8)}",
                label = clean
            )
        )
    }

    fun renameEntry(id: String, label: String): CoffeeTrackerConfig {
        val clean = label.trim().take(24)
        if (clean.isEmpty()) return this
        return copy(entries = entries.map { if (it.id == id) it.copy(label = clean) else it })
    }

    fun removeEntry(id: String): CoffeeTrackerConfig =
        copy(entries = entries.filterNot { it.id == id })

    fun recordTap(id: String, nowEpochMs: Long, celebrationWindowMs: Long = DEFAULT_CELEBRATION_MS): CoffeeTrackerConfig =
        copy(
            entries = entries.map { entry ->
                if (entry.id != id) {
                    // Clear celebration on other cards so only the newly tapped card celebrates.
                    if (entry.celebrateUntilEpochMs > 0L) entry.copy(celebrateUntilEpochMs = 0L) else entry
                } else {
                    val snapshot = CoffeeTapSnapshot(entry.count, entry.lastTapEpochMs)
                    val updatedHistory = (entry.undoHistory + snapshot).takeLast(MAX_UNDO_HISTORY)
                    entry.copy(
                        count = (entry.count + 1).coerceAtMost(9_999),
                        lastTapEpochMs = nowEpochMs,
                        undoHistory = updatedHistory,
                        celebrateUntilEpochMs = nowEpochMs + celebrationWindowMs
                    )
                }
            }
        )

    fun undoTap(id: String): CoffeeTrackerConfig =
        copy(
            entries = entries.map { entry ->
                if (entry.id != id) entry
                else if (entry.undoHistory.isNotEmpty()) {
                    val prev = entry.undoHistory.last()
                    entry.copy(
                        count = prev.count.coerceAtLeast(0),
                        lastTapEpochMs = prev.lastTapEpochMs.coerceAtLeast(0L),
                        undoHistory = entry.undoHistory.dropLast(1),
                        celebrateUntilEpochMs = 0L
                    )
                } else if (entry.count > 0) {
                    entry.copy(
                        count = entry.count - 1,
                        lastTapEpochMs = if (entry.count - 1 == 0) 0L else entry.lastTapEpochMs,
                        celebrateUntilEpochMs = 0L
                    )
                } else {
                    entry.copy(celebrateUntilEpochMs = 0L)
                }
            }
        )

    fun clearCelebrations(): CoffeeTrackerConfig =
        copy(entries = entries.map { if (it.celebrateUntilEpochMs > 0L) it.copy(celebrateUntilEpochMs = 0L) else it })

    fun resetAllCounts(): CoffeeTrackerConfig =
        copy(
            entries = entries.map {
                it.copy(count = 0, lastTapEpochMs = 0L, undoHistory = emptyList(), celebrateUntilEpochMs = 0L)
            }
        )

    fun encode(): String {
        val serialized = entries.take(MAX_ENTRIES).joinToString(";") { entry ->
            val hist = entry.undoHistory.takeLast(MAX_UNDO_HISTORY)
                .joinToString(",") { "${it.count}:${it.lastTapEpochMs}" }
            listOf(
                WidgetCodec.enc(entry.id),
                WidgetCodec.enc(entry.label),
                entry.count.toString(),
                entry.lastTapEpochMs.toString(),
                WidgetCodec.enc(hist),
                entry.celebrateUntilEpochMs.toString()
            ).joinToString("~")
        }
        return "v1|$serialized"
    }

    companion object {
        const val MAX_ENTRIES = 6
        const val MAX_UNDO_HISTORY = 12
        const val DEFAULT_CELEBRATION_MS = 3_000L

        fun defaultEntries(): List<CoffeeEntry> = listOf(
            CoffeeEntry(id = "cf_espresso", label = "Espresso"),
            CoffeeEntry(id = "cf_brew", label = "House Brew")
        )

        fun decode(raw: String?): CoffeeTrackerConfig {
            if (raw.isNullOrBlank()) return CoffeeTrackerConfig()
            val parts = raw.split('|', limit = 2)
            if (parts.size < 2 || parts[0] != "v1") return CoffeeTrackerConfig()
            if (parts[1].isBlank()) return CoffeeTrackerConfig(entries = emptyList())
            val list = parts[1].split(';')
                .filter { it.isNotBlank() }
                .mapNotNull { chunk ->
                    val f = chunk.split('~', limit = 6)
                    if (f.size < 4) return@mapNotNull null
                    val id = WidgetCodec.dec(f[0]).takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val label = WidgetCodec.dec(f[1]).takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val count = f[2].toIntOrNull()?.coerceAtLeast(0) ?: 0
                    val lastTap = f[3].toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                    val undo = f.getOrNull(4)?.let { WidgetCodec.dec(it) }.orEmpty()
                        .split(',')
                        .mapNotNull { pair ->
                            val kv = pair.split(':', limit = 2)
                            if (kv.size != 2) return@mapNotNull null
                            val c = kv[0].toIntOrNull() ?: return@mapNotNull null
                            val t = kv[1].toLongOrNull() ?: return@mapNotNull null
                            CoffeeTapSnapshot(c.coerceAtLeast(0), t.coerceAtLeast(0L))
                        }
                        .takeLast(MAX_UNDO_HISTORY)
                    val celebrateUntil = f.getOrNull(5)?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                    CoffeeEntry(
                        id = id,
                        label = label,
                        count = count,
                        lastTapEpochMs = lastTap,
                        undoHistory = undo,
                        celebrateUntilEpochMs = celebrateUntil
                    )
                }
                .take(MAX_ENTRIES)
            return CoffeeTrackerConfig(entries = list)
        }
    }
}
