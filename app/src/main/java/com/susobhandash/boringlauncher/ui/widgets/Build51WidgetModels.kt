package com.susobhandash.boringlauncher.ui.widgets

import com.susobhandash.boringlauncher.core.model.DailyChecklistItem
import java.net.URLDecoder
import java.net.URLEncoder
import java.time.LocalDate
import java.util.UUID

/**
 * Minimal pure-Kotlin JSON helpers for flat `{"transparentBg":bool,"payload":"..."}` widget configs.
 * Output is valid JSON compatible with `WidgetAppearanceConfig` (`org.json.JSONObject`) while
 * remaining 100% testable in plain JVM unit tests without Robolectric.
 */
internal object FlatWidgetJson {
    fun encode(transparentBg: Boolean, payload: String): String {
        val escaped = buildString(payload.length + 16) {
            for (ch in payload) {
                when (ch) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> append(ch)
                }
            }
        }
        return """{"transparentBg":$transparentBg,"payload":"$escaped"}"""
    }

    fun readTransparentBg(raw: String?): Boolean {
        if (raw.isNullOrBlank()) return false
        return Regex(""""transparentBg"\s*:\s*(true|false)""")
            .find(raw)
            ?.groupValues
            ?.getOrNull(1) == "true"
    }

    fun readPayload(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val keyIdx = raw.indexOf("\"payload\"")
        if (keyIdx < 0) return ""
        val colonIdx = raw.indexOf(':', keyIdx + 9)
        if (colonIdx < 0) return ""
        var i = colonIdx + 1
        while (i < raw.length && raw[i].isWhitespace()) i++
        if (i >= raw.length || raw[i] != '"') return ""
        i++
        val out = StringBuilder()
        while (i < raw.length) {
            val ch = raw[i]
            if (ch == '\\' && i + 1 < raw.length) {
                val next = raw[i + 1]
                when (next) {
                    '\\' -> out.append('\\')
                    '"' -> out.append('"')
                    'n' -> out.append('\n')
                    'r' -> out.append('\r')
                    't' -> out.append('\t')
                    else -> out.append(next)
                }
                i += 2
            } else if (ch == '"') {
                break
            } else {
                out.append(ch)
                i++
            }
        }
        return out.toString()
    }

    fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")
    fun dec(value: String): String = runCatching { URLDecoder.decode(value, "UTF-8") }.getOrDefault("")
}

/**
 * Extended checklist codec for the Left Shelf Checklist card (up to 12 items).
 * Reuses [DailyChecklistItem] so Minimal Mode's Top-3 and Shelf checklists share one model type.
 */
object ShelfChecklistCodec {
    const val MAX_ITEMS = 12

    fun sanitize(items: List<DailyChecklistItem>): List<DailyChecklistItem> =
        items.mapNotNull { item ->
            val trimmed = item.text.trim()
            if (trimmed.isEmpty()) null else item.copy(text = trimmed.take(160))
        }.take(MAX_ITEMS)

    fun encode(items: List<DailyChecklistItem>): String =
        sanitize(items).joinToString("\n") { item ->
            val flag = if (item.done) "1" else "0"
            "${FlatWidgetJson.enc(item.id)}|$flag|${FlatWidgetJson.enc(item.text)}"
        }

    fun decode(raw: String?): List<DailyChecklistItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val parts = line.split('|', limit = 3)
                if (parts.size < 3) return@mapNotNull null
                val id = FlatWidgetJson.dec(parts[0]).takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val done = parts[1] == "1"
                val text = FlatWidgetJson.dec(parts[2]).trim().takeIf { it.isNotBlank() } ?: return@mapNotNull null
                DailyChecklistItem(id = id, text = text, done = done)
            }
            .take(MAX_ITEMS)
            .toList()
    }
}

// ---------------------------------------------------------------------------
// 1. Tap Counter Widget
// ---------------------------------------------------------------------------

data class TapCounterConfig(
    val count: Int = 0,
    val label: String = "Tap Counter",
    val transparentBackground: Boolean = false
) {
    fun increment(): TapCounterConfig = copy(count = (count + 1).coerceAtLeast(0))
    fun reset(): TapCounterConfig = copy(count = 0)
    fun rename(newLabel: String): TapCounterConfig =
        copy(label = newLabel.trim().take(32).ifEmpty { "Tap Counter" })

    fun toJson(): String {
        val payload = "v1|${count.coerceAtLeast(0)}|${FlatWidgetJson.enc(label.trim().ifEmpty { "Tap Counter" })}"
        return FlatWidgetJson.encode(transparentBackground, payload)
    }

    companion object {
        fun parse(raw: String?): TapCounterConfig {
            val transparent = FlatWidgetJson.readTransparentBg(raw)
            val payload = FlatWidgetJson.readPayload(raw)
            if (payload.isBlank()) return TapCounterConfig(transparentBackground = transparent)
            val parts = payload.split('|', limit = 3)
            if (parts.size < 3 || parts[0] != "v1") {
                return TapCounterConfig(transparentBackground = transparent)
            }
            val count = parts[1].toIntOrNull()?.coerceAtLeast(0) ?: 0
            val label = FlatWidgetJson.dec(parts[2]).trim().take(32).ifEmpty { "Tap Counter" }
            return TapCounterConfig(count = count, label = label, transparentBackground = transparent)
        }
    }
}

// ---------------------------------------------------------------------------
// 2. Mini Habit Tracker / Tally Grid Widget
// ---------------------------------------------------------------------------

enum class HabitMark(val code: String) {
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

data class HabitEntry(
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
        // Keep the latest 14 entries to bound config JSON size cleanly.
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
        const val MAX_HISTORY_DAYS = 14
    }
}

data class HabitTrackerConfig(
    val habits: List<HabitEntry> = defaultHabits(),
    val transparentBackground: Boolean = false
) {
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

    fun toJson(): String {
        val lines = habits.take(MAX_HABITS).joinToString(";") { entry ->
            val hist = entry.history.entries
                .sortedByDescending { it.key }
                .take(HabitEntry.MAX_HISTORY_DAYS)
                .joinToString(",") { (d, m) -> "${d}:${m.code}" }
            "${FlatWidgetJson.enc(entry.id)}~${FlatWidgetJson.enc(entry.name)}~${FlatWidgetJson.enc(hist)}"
        }
        return FlatWidgetJson.encode(transparentBackground, "v1|$lines")
    }

    companion object {
        const val MAX_HABITS = 8

        fun defaultHabits(): List<HabitEntry> = listOf(
            HabitEntry(id = "h_water", name = "Hydrate"),
            HabitEntry(id = "h_read", name = "Read"),
            HabitEntry(id = "h_move", name = "Move")
        )

        fun parse(raw: String?): HabitTrackerConfig {
            val transparent = FlatWidgetJson.readTransparentBg(raw)
            val payload = FlatWidgetJson.readPayload(raw)
            if (payload.isBlank()) return HabitTrackerConfig(transparentBackground = transparent)
            val parts = payload.split('|', limit = 2)
            if (parts.size < 2 || parts[0] != "v1") {
                return HabitTrackerConfig(transparentBackground = transparent)
            }
            if (parts[1].isBlank()) {
                return HabitTrackerConfig(habits = emptyList(), transparentBackground = transparent)
            }
            val parsed = parts[1].split(';')
                .filter { it.isNotBlank() }
                .mapNotNull { chunk ->
                    val fields = chunk.split('~', limit = 3)
                    if (fields.size < 2) return@mapNotNull null
                    val id = FlatWidgetJson.dec(fields[0]).takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val name = FlatWidgetJson.dec(fields[1]).trim().take(28).takeIf { it.isNotBlank() }
                        ?: return@mapNotNull null
                    val histRaw = if (fields.size >= 3) FlatWidgetJson.dec(fields[2]) else ""
                    val history = histRaw.split(',')
                        .mapNotNull { pair ->
                            val kv = pair.split(':', limit = 2)
                            if (kv.size != 2 || kv[0].isBlank()) return@mapNotNull null
                            kv[0] to HabitMark.fromCode(kv[1])
                        }
                        .filter { it.second != HabitMark.NONE }
                        .toMap()
                    HabitEntry(id = id, name = name, history = history)
                }
                .take(MAX_HABITS)
            return HabitTrackerConfig(habits = parsed, transparentBackground = transparent)
        }
    }
}

// ---------------------------------------------------------------------------
// 3. Calendar Month & Agenda Widget (Multi-Variant, Like Clock Faces)
// ---------------------------------------------------------------------------

enum class CalendarWidgetVariant(val displayName: String, val subtitle: String) {
    MONTH_GRID("Month Grid", "Classic calendar grid with event dots"),
    DAY_STRIP("Day Strip", "Scrollable horizontal strip with event dots"),
    MONTH_EVENTS("Month Events", "Sorted list of current month events");

    companion object {
        fun resolve(raw: String?): CalendarWidgetVariant =
            entries.firstOrNull { it.name == raw } ?: MONTH_GRID
    }
}

data class CalendarAgendaConfig(
    val variant: CalendarWidgetVariant = CalendarWidgetVariant.MONTH_GRID,
    val transparentBackground: Boolean = false
) {
    fun toJson(): String = FlatWidgetJson.encode(transparentBackground, "v1|${variant.name}")

    companion object {
        fun parse(raw: String?): CalendarAgendaConfig {
            val transparent = FlatWidgetJson.readTransparentBg(raw)
            val payload = FlatWidgetJson.readPayload(raw)
            val parts = payload.split('|', limit = 2)
            val variant = if (parts.size >= 2 && parts[0] == "v1") {
                CalendarWidgetVariant.resolve(parts[1])
            } else {
                CalendarWidgetVariant.MONTH_GRID
            }
            return CalendarAgendaConfig(variant = variant, transparentBackground = transparent)
        }
    }
}

// ---------------------------------------------------------------------------
// 4. Quick Contacts / Priority Contacts Widget
// ---------------------------------------------------------------------------

data class PriorityContactEntry(
    val id: String,
    val name: String,
    val phone: String,
    val accentIndex: Int = 0,
    val badge: String = ""
) {
    val initials: String
        get() {
            val words = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            return when {
                words.isEmpty() -> "?"
                words.size == 1 -> words[0].take(2).uppercase()
                else -> "${words[0].first()}${words[1].first()}".uppercase()
            }
        }
}

data class QuickContactsConfig(
    val contacts: List<PriorityContactEntry> = emptyList(),
    val transparentBackground: Boolean = false
) {
    fun addOrUpdate(name: String, phone: String, badge: String = "", existingId: String? = null): QuickContactsConfig {
        val cleanName = name.trim().take(30)
        val cleanPhone = phone.trim().take(28)
        val cleanBadge = badge.trim().take(12)
        if (cleanName.isEmpty() || cleanPhone.isEmpty()) return this
        if (existingId != null) {
            return copy(
                contacts = contacts.map {
                    if (it.id == existingId) it.copy(name = cleanName, phone = cleanPhone, badge = cleanBadge) else it
                }
            )
        }
        if (contacts.size >= MAX_CONTACTS) return this
        val nextAccent = contacts.size % 6
        return copy(
            contacts = contacts + PriorityContactEntry(
                id = UUID.randomUUID().toString(),
                name = cleanName,
                phone = cleanPhone,
                accentIndex = nextAccent,
                badge = cleanBadge
            )
        )
    }

    fun removeContact(contactId: String): QuickContactsConfig =
        copy(contacts = contacts.filterNot { it.id == contactId })

    fun toJson(): String {
        val encoded = contacts.take(MAX_CONTACTS).joinToString(";") { entry ->
            listOf(
                FlatWidgetJson.enc(entry.id),
                FlatWidgetJson.enc(entry.name),
                FlatWidgetJson.enc(entry.phone),
                entry.accentIndex.toString(),
                FlatWidgetJson.enc(entry.badge)
            ).joinToString("~")
        }
        return FlatWidgetJson.encode(transparentBackground, "v1|$encoded")
    }

    companion object {
        const val MAX_CONTACTS = 6

        fun parse(raw: String?): QuickContactsConfig {
            val transparent = FlatWidgetJson.readTransparentBg(raw)
            val payload = FlatWidgetJson.readPayload(raw)
            val parts = payload.split('|', limit = 2)
            if (parts.size < 2 || parts[0] != "v1" || parts[1].isBlank()) {
                return QuickContactsConfig(transparentBackground = transparent)
            }
            val parsed = parts[1].split(';')
                .filter { it.isNotBlank() }
                .mapNotNull { chunk ->
                    val fields = chunk.split('~', limit = 5)
                    if (fields.size < 3) return@mapNotNull null
                    val id = FlatWidgetJson.dec(fields[0]).takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val name = FlatWidgetJson.dec(fields[1]).trim().take(30).takeIf { it.isNotBlank() }
                        ?: return@mapNotNull null
                    val phone = FlatWidgetJson.dec(fields[2]).trim().take(28).takeIf { it.isNotBlank() }
                        ?: return@mapNotNull null
                    val accent = fields.getOrNull(3)?.toIntOrNull()?.coerceIn(0, 5) ?: 0
                    val badge = fields.getOrNull(4)?.let { FlatWidgetJson.dec(it).trim().take(12) }.orEmpty()
                    PriorityContactEntry(id = id, name = name, phone = phone, accentIndex = accent, badge = badge)
                }
                .take(MAX_CONTACTS)
            return QuickContactsConfig(contacts = parsed, transparentBackground = transparent)
        }
    }
}

// ---------------------------------------------------------------------------
// 5. Daily Quote / Mantra Card Widget
// ---------------------------------------------------------------------------

data class DailyQuoteItem(
    val id: String,
    val text: String,
    val author: String = "",
    val category: String = "Inspirational",
    val isCustom: Boolean = false
)

object DailyQuoteLibrary {
    val categories = listOf("All", "Inspirational", "Motivational", "Positive", "Calm", "Focus", "Custom")

    val preSeeded: List<DailyQuoteItem> = listOf(
        // Inspirational (6)
        DailyQuoteItem("q01", "Small quiet steps still carry you miles ahead.", "Daily Mantra", "Inspirational"),
        DailyQuoteItem("q02", "Build a life that feels as good inside as it looks outside.", "Daily Mantra", "Inspirational"),
        DailyQuoteItem("q03", "Every ordinary morning holds a fresh beginning.", "Daily Mantra", "Inspirational"),
        DailyQuoteItem("q04", "Clarity arrives when you stop rushing past the moment.", "Daily Mantra", "Inspirational"),
        DailyQuoteItem("q05", "Become the calm energy you wish to meet today.", "Daily Mantra", "Inspirational"),
        DailyQuoteItem("q06", "Your future self is grateful for the patience you choose now.", "Daily Mantra", "Inspirational"),

        // Motivational (6)
        DailyQuoteItem("q07", "Start messy, stay steady, finish proud.", "Daily Mantra", "Motivational"),
        DailyQuoteItem("q08", "Consistency beats intensity on every long road.", "Daily Mantra", "Motivational"),
        DailyQuoteItem("q09", "Do the one hard thing first; the rest gets lighter.", "Daily Mantra", "Motivational"),
        DailyQuoteItem("q10", "Action dissolves doubt faster than thinking ever will.", "Daily Mantra", "Motivational"),
        DailyQuoteItem("q11", "Progress counts even when nobody else notices it.", "Daily Mantra", "Motivational"),
        DailyQuoteItem("q12", "Five focused minutes beat an hour of hesitation.", "Daily Mantra", "Motivational"),

        // Positive Vibe (6)
        DailyQuoteItem("q13", "Good things are quietly making their way to you.", "Daily Mantra", "Positive"),
        DailyQuoteItem("q14", "Keep it simple, keep it kind, keep it moving.", "Daily Mantra", "Positive"),
        DailyQuoteItem("q15", "Notice three things working well right now.", "Daily Mantra", "Positive"),
        DailyQuoteItem("q16", "A warm smile resets more than just your own mood.", "Daily Mantra", "Positive"),
        DailyQuoteItem("q17", "Lighter thoughts make room for brighter days.", "Daily Mantra", "Positive"),
        DailyQuoteItem("q18", "Celebrate small wins before chasing the next peak.", "Daily Mantra", "Positive"),

        // Calm (6)
        DailyQuoteItem("q19", "Not every notification deserves your heartbeat.", "Daily Mantra", "Calm"),
        DailyQuoteItem("q20", "Unclutter your screen to quiet your mind.", "Daily Mantra", "Calm"),
        DailyQuoteItem("q21", "Breathe out the rush; breathe in what matters.", "Daily Mantra", "Calm"),
        DailyQuoteItem("q22", "Rest is part of the work, not a reward for burning out.", "Daily Mantra", "Calm"),
        DailyQuoteItem("q23", "You do not have to carry tomorrow into this hour.", "Daily Mantra", "Calm"),
        DailyQuoteItem("q24", "Peace grows wherever you choose enough over more.", "Daily Mantra", "Calm"),

        // Focus (6)
        DailyQuoteItem("q25", "Guard your attention like your most valuable hour.", "Daily Mantra", "Focus"),
        DailyQuoteItem("q26", "One tab, one task, one honest effort.", "Daily Mantra", "Focus"),
        DailyQuoteItem("q27", "What you ignore today shapes what you finish tonight.", "Daily Mantra", "Focus"),
        DailyQuoteItem("q28", "Less noise creates sharper craft.", "Daily Mantra", "Focus"),
        DailyQuoteItem("q29", "Presence turns routine into mastery.", "Daily Mantra", "Focus"),
        DailyQuoteItem("q30", "Slow down just enough to move with intention.", "Daily Mantra", "Focus")
    )
}

data class DailyQuoteConfig(
    val customQuotes: List<DailyQuoteItem> = emptyList(),
    val selectedQuoteId: String? = null,
    val selectedDate: String = "",
    val dailyRotate: Boolean = true,
    val transparentBackground: Boolean = false
) {
    val allQuotes: List<DailyQuoteItem>
        get() = DailyQuoteLibrary.preSeeded + customQuotes

    /**
     * Resolves today's quote without any manual "next" skip control:
     * - If the user explicitly chose a quote today (or disabled daily rotation), show it.
     * - Otherwise rotate deterministically by local calendar day across the combined list.
     */
    fun resolveActiveQuote(today: LocalDate = LocalDate.now()): DailyQuoteItem {
        val pool = allQuotes.ifEmpty { DailyQuoteLibrary.preSeeded }
        val chosen = selectedQuoteId?.let { id -> pool.firstOrNull { it.id == id } }
        if (chosen != null && (!dailyRotate || selectedDate == today.toString())) {
            return chosen
        }
        val index = Math.floorMod(today.toEpochDay(), pool.size.toLong()).toInt()
        return pool[index]
    }

    fun selectQuote(quoteId: String, today: LocalDate = LocalDate.now()): DailyQuoteConfig =
        copy(selectedQuoteId = quoteId, selectedDate = today.toString())

    fun setDailyRotate(enabled: Boolean): DailyQuoteConfig = copy(dailyRotate = enabled)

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
        return copy(
            customQuotes = customQuotes + entry,
            selectedQuoteId = entry.id,
            selectedDate = today.toString()
        )
    }

    fun removeCustomQuote(quoteId: String): DailyQuoteConfig {
        val remaining = customQuotes.filterNot { it.id == quoteId }
        val clearedSelection = if (selectedQuoteId == quoteId) null else selectedQuoteId
        return copy(customQuotes = remaining, selectedQuoteId = clearedSelection)
    }

    fun toJson(): String {
        val customEncoded = customQuotes.take(MAX_CUSTOM_QUOTES).joinToString(";") { item ->
            listOf(
                FlatWidgetJson.enc(item.id),
                FlatWidgetJson.enc(item.text),
                FlatWidgetJson.enc(item.author)
            ).joinToString("~")
        }
        val payload = listOf(
            "v1",
            if (dailyRotate) "1" else "0",
            FlatWidgetJson.enc(selectedQuoteId.orEmpty()),
            FlatWidgetJson.enc(selectedDate),
            customEncoded
        ).joinToString("|")
        return FlatWidgetJson.encode(transparentBackground, payload)
    }

    companion object {
        const val MAX_CUSTOM_QUOTES = 40

        fun parse(raw: String?): DailyQuoteConfig {
            val transparent = FlatWidgetJson.readTransparentBg(raw)
            val payload = FlatWidgetJson.readPayload(raw)
            val parts = payload.split('|', limit = 5)
            if (parts.size < 5 || parts[0] != "v1") {
                return DailyQuoteConfig(transparentBackground = transparent)
            }
            val rotate = parts[1] != "0"
            val selectedId = FlatWidgetJson.dec(parts[2]).takeIf { it.isNotBlank() }
            val selectedDate = FlatWidgetJson.dec(parts[3]).trim()
            val customs = if (parts[4].isBlank()) {
                emptyList()
            } else {
                parts[4].split(';')
                    .filter { it.isNotBlank() }
                    .mapNotNull { chunk ->
                        val fields = chunk.split('~', limit = 3)
                        if (fields.size < 2) return@mapNotNull null
                        val id = FlatWidgetJson.dec(fields[0]).takeIf { it.isNotBlank() } ?: return@mapNotNull null
                        val text = FlatWidgetJson.dec(fields[1]).trim().take(200).takeIf { it.isNotBlank() }
                            ?: return@mapNotNull null
                        val author = fields.getOrNull(2)?.let { FlatWidgetJson.dec(it).trim().take(40) }.orEmpty()
                        DailyQuoteItem(id = id, text = text, author = author, category = "Custom", isCustom = true)
                    }
                    .take(MAX_CUSTOM_QUOTES)
            }
            return DailyQuoteConfig(
                customQuotes = customs,
                selectedQuoteId = selectedId,
                selectedDate = selectedDate,
                dailyRotate = rotate,
                transparentBackground = transparent
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 6. Coffee Tracker Config, Multi-Step Undo & Animated Teddy Celebration
// ---------------------------------------------------------------------------

data class CoffeeTapSnapshot(
    val count: Int,
    val lastTapEpochMs: Long
)

data class CoffeeEntry(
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

data class CoffeeTrackerConfig(
    val entries: List<CoffeeEntry> = defaultEntries(),
    val transparentBackground: Boolean = false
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

    fun recordTap(
        id: String,
        nowEpochMs: Long,
        celebrationWindowMs: Long = DEFAULT_CELEBRATION_MS
    ): CoffeeTrackerConfig = copy(
        entries = entries.map { entry ->
            if (entry.id != id) {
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

    fun undoTap(id: String): CoffeeTrackerConfig = copy(
        entries = entries.map { entry ->
            when {
                entry.id != id -> entry
                entry.undoHistory.isNotEmpty() -> {
                    val prev = entry.undoHistory.last()
                    entry.copy(
                        count = prev.count.coerceAtLeast(0),
                        lastTapEpochMs = prev.lastTapEpochMs.coerceAtLeast(0L),
                        undoHistory = entry.undoHistory.dropLast(1),
                        celebrateUntilEpochMs = 0L
                    )
                }
                entry.count > 0 -> entry.copy(
                    count = entry.count - 1,
                    lastTapEpochMs = if (entry.count - 1 == 0) 0L else entry.lastTapEpochMs,
                    celebrateUntilEpochMs = 0L
                )
                else -> entry.copy(celebrateUntilEpochMs = 0L)
            }
        }
    )

    fun clearCelebrations(): CoffeeTrackerConfig =
        copy(entries = entries.map { if (it.celebrateUntilEpochMs > 0L) it.copy(celebrateUntilEpochMs = 0L) else it })

    fun resetAllCounts(): CoffeeTrackerConfig = copy(
        entries = entries.map {
            it.copy(count = 0, lastTapEpochMs = 0L, undoHistory = emptyList(), celebrateUntilEpochMs = 0L)
        }
    )

    fun toJson(): String {
        val serialized = entries.take(MAX_ENTRIES).joinToString(";") { entry ->
            val hist = entry.undoHistory.takeLast(MAX_UNDO_HISTORY)
                .joinToString(",") { "${it.count}:${it.lastTapEpochMs}" }
            listOf(
                FlatWidgetJson.enc(entry.id),
                FlatWidgetJson.enc(entry.label),
                entry.count.toString(),
                entry.lastTapEpochMs.toString(),
                FlatWidgetJson.enc(hist),
                entry.celebrateUntilEpochMs.toString()
            ).joinToString("~")
        }
        return FlatWidgetJson.encode(transparentBackground, "v1|$serialized")
    }

    companion object {
        const val MAX_ENTRIES = 6
        const val MAX_UNDO_HISTORY = 12
        const val DEFAULT_CELEBRATION_MS = 3_000L

        fun defaultEntries(): List<CoffeeEntry> = listOf(
            CoffeeEntry(id = "cf_espresso", label = "Espresso"),
            CoffeeEntry(id = "cf_brew", label = "House Brew")
        )

        fun parse(raw: String?): CoffeeTrackerConfig {
            val transparent = FlatWidgetJson.readTransparentBg(raw)
            val payload = FlatWidgetJson.readPayload(raw)
            if (payload.isBlank()) return CoffeeTrackerConfig(transparentBackground = transparent)
            val parts = payload.split('|', limit = 2)
            if (parts.size < 2 || parts[0] != "v1") {
                return CoffeeTrackerConfig(transparentBackground = transparent)
            }
            if (parts[1].isBlank()) {
                return CoffeeTrackerConfig(entries = emptyList(), transparentBackground = transparent)
            }
            val list = parts[1].split(';')
                .filter { it.isNotBlank() }
                .mapNotNull { chunk ->
                    val f = chunk.split('~', limit = 6)
                    if (f.size < 4) return@mapNotNull null
                    val id = FlatWidgetJson.dec(f[0]).takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val label = FlatWidgetJson.dec(f[1]).takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val count = f[2].toIntOrNull()?.coerceAtLeast(0) ?: 0
                    val lastTap = f[3].toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                    val undo = f.getOrNull(4)?.let { FlatWidgetJson.dec(it) }.orEmpty()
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
            return CoffeeTrackerConfig(entries = list, transparentBackground = transparent)
        }
    }
}
