package com.susobhandash.boringlauncher.core.model

import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Base64
import java.util.Locale

/**
 * Top-level launcher experience mode, persisted independently from [SurfaceStyle] and grids.
 */
enum class LauncherMode {
    REGULAR,
    MINIMAL
}

/**
 * Direct Light / Dark matte surface preference scoped exclusively to Minimal Mode.
 */
enum class MinimalAppearance(val label: String) {
    LIGHT("Light"),
    DARK("Dark")
}

/**
 * Ordered destinations of Minimal Mode's compact four-icon bottom dock.
 */
enum class MinimalDestination(val label: String) {
    CLOCK_SOUND("Clock & Sound"),
    ESSENTIALS("Essentials & Tools"),
    APPS("Apps & Notifications"),
    FOCUS("Appearance & Focus")
}

/**
 * Volume stream controlled by Minimal Mode's rotary dial.
 */
enum class VolumeStreamTarget(val label: String) {
    MEDIA("Media"),
    RING("Ring")
}

/**
 * System sound profile segmented options on Clock & Sound.
 */
enum class MinimalRingerMode(val label: String) {
    RING("Ring"),
    VIBRATE("Vibrate"),
    SILENT("Silent")
}

/**
 * Monotonic, reboot-aware stopwatch state persisted across tab switches and app recreation.
 */
data class StopwatchState(
    val isRunning: Boolean = false,
    val accumulatedMs: Long = 0L,
    val startedElapsedRealtimeMs: Long = 0L,
    val bootCount: Int = -1,
    val lapsMs: List<Long> = emptyList()
) {
    fun elapsedMs(nowElapsedRealtimeMs: Long, currentBootCount: Int): Long {
        val base = accumulatedMs.coerceAtLeast(0L)
        if (!isRunning) return base
        if (bootCount != currentBootCount || startedElapsedRealtimeMs <= 0L) return base
        return base + (nowElapsedRealtimeMs - startedElapsedRealtimeMs).coerceAtLeast(0L)
    }

    fun reconcileReboot(currentBootCount: Int): StopwatchState {
        if (!isRunning || bootCount == currentBootCount) return this
        return copy(
            isRunning = false,
            startedElapsedRealtimeMs = 0L,
            bootCount = currentBootCount
        )
    }

    fun toggleRun(nowElapsedRealtimeMs: Long, currentBootCount: Int): StopwatchState {
        return if (isRunning && bootCount == currentBootCount) {
            copy(
                isRunning = false,
                accumulatedMs = elapsedMs(nowElapsedRealtimeMs, currentBootCount),
                startedElapsedRealtimeMs = 0L,
                bootCount = currentBootCount
            )
        } else {
            copy(
                isRunning = true,
                accumulatedMs = elapsedMs(nowElapsedRealtimeMs, currentBootCount),
                startedElapsedRealtimeMs = nowElapsedRealtimeMs,
                bootCount = currentBootCount
            )
        }
    }

    fun recordLap(nowElapsedRealtimeMs: Long, currentBootCount: Int): StopwatchState {
        val currentElapsed = elapsedMs(nowElapsedRealtimeMs, currentBootCount)
        if (currentElapsed <= 0L) return this
        return copy(lapsMs = (listOf(currentElapsed) + lapsMs).take(MAX_LAPS))
    }

    fun reset(): StopwatchState = StopwatchState()

    fun toJson(): String = buildString {
        append("v1")
        append("|running=").append(isRunning)
        append("|acc=").append(accumulatedMs)
        append("|start=").append(startedElapsedRealtimeMs)
        append("|boot=").append(bootCount)
        append("|laps=").append(lapsMs.joinToString(","))
    }

    companion object {
        const val MAX_LAPS = 30

        fun parse(raw: String?): StopwatchState {
            if (raw.isNullOrBlank()) return StopwatchState()
            return runCatching {
                val pairs = raw.split('|')
                    .mapNotNull { part ->
                        val eq = part.indexOf('=')
                        if (eq > 0) part.substring(0, eq) to part.substring(eq + 1) else null
                    }
                    .toMap()
                if (pairs.isEmpty()) return StopwatchState()
                val laps = pairs["laps"]
                    ?.split(',')
                    ?.mapNotNull { it.trim().toLongOrNull()?.takeIf { v -> v >= 0L } }
                    .orEmpty()
                StopwatchState(
                    isRunning = pairs["running"]?.toBooleanStrictOrNull() ?: false,
                    accumulatedMs = (pairs["acc"]?.toLongOrNull() ?: 0L).coerceAtLeast(0L),
                    startedElapsedRealtimeMs = (pairs["start"]?.toLongOrNull() ?: 0L).coerceAtLeast(0L),
                    bootCount = pairs["boot"]?.toIntOrNull() ?: -1,
                    lapsMs = laps
                )
            }.getOrDefault(StopwatchState())
        }
    }
}

/**
 * Timed Focus session state governed by a monotonic deadline within a boot and wall-clock end across reboots.
 */
data class FocusSessionState(
    val isActive: Boolean = false,
    val durationMs: Long = 0L,
    val startedElapsedRealtimeMs: Long = 0L,
    val endWallClockMs: Long = 0L,
    val bootCount: Int = -1
) {
    fun remainingMs(
        nowElapsedRealtimeMs: Long,
        nowWallClockMs: Long,
        currentBootCount: Int
    ): Long {
        if (!isActive || durationMs <= 0L) return 0L
        return if (bootCount == currentBootCount && startedElapsedRealtimeMs > 0L) {
            ((startedElapsedRealtimeMs + durationMs) - nowElapsedRealtimeMs).coerceAtLeast(0L)
        } else {
            (endWallClockMs - nowWallClockMs).coerceAtLeast(0L)
        }
    }

    fun reconcile(
        nowElapsedRealtimeMs: Long,
        nowWallClockMs: Long,
        currentBootCount: Int
    ): FocusSessionState {
        if (!isActive) return FocusSessionState()
        val rem = remainingMs(nowElapsedRealtimeMs, nowWallClockMs, currentBootCount)
        if (rem <= 0L) return FocusSessionState()
        return if (bootCount == currentBootCount) {
            this
        } else {
            copy(
                durationMs = rem,
                startedElapsedRealtimeMs = nowElapsedRealtimeMs,
                endWallClockMs = nowWallClockMs + rem,
                bootCount = currentBootCount
            )
        }
    }

    fun toJson(): String = buildString {
        append("v1")
        append("|active=").append(isActive)
        append("|dur=").append(durationMs)
        append("|start=").append(startedElapsedRealtimeMs)
        append("|end=").append(endWallClockMs)
        append("|boot=").append(bootCount)
    }

    companion object {
        fun start(
            durationMinutes: Int,
            nowElapsedRealtimeMs: Long,
            nowWallClockMs: Long,
            currentBootCount: Int
        ): FocusSessionState {
            val safeMinutes = durationMinutes.coerceIn(1, 240)
            val duration = safeMinutes * 60_000L
            return FocusSessionState(
                isActive = true,
                durationMs = duration,
                startedElapsedRealtimeMs = nowElapsedRealtimeMs,
                endWallClockMs = nowWallClockMs + duration,
                bootCount = currentBootCount
            )
        }

        fun parse(raw: String?): FocusSessionState {
            if (raw.isNullOrBlank()) return FocusSessionState()
            return runCatching {
                val pairs = raw.split('|')
                    .mapNotNull { part ->
                        val eq = part.indexOf('=')
                        if (eq > 0) part.substring(0, eq) to part.substring(eq + 1) else null
                    }
                    .toMap()
                if (pairs.isEmpty()) return FocusSessionState()
                FocusSessionState(
                    isActive = pairs["active"]?.toBooleanStrictOrNull() ?: false,
                    durationMs = (pairs["dur"]?.toLongOrNull() ?: 0L).coerceAtLeast(0L),
                    startedElapsedRealtimeMs = (pairs["start"]?.toLongOrNull() ?: 0L).coerceAtLeast(0L),
                    endWallClockMs = (pairs["end"]?.toLongOrNull() ?: 0L).coerceAtLeast(0L),
                    bootCount = pairs["boot"]?.toIntOrNull() ?: -1
                )
            }.getOrDefault(FocusSessionState())
        }
    }
}

/**
 * Independent Minimal Mode configuration isolated from Regular surface style & grid placements.
 */
data class DailyChecklistItem(
    val id: String,
    val text: String,
    val done: Boolean = false
)

object MinimalChecklistCodec {
    const val MAX_ITEMS = 3

    fun encode(items: List<DailyChecklistItem>): String =
        items.take(MAX_ITEMS).joinToString("\n") { item ->
            val safeId = java.net.URLEncoder.encode(item.id, "UTF-8")
            val safeText = java.net.URLEncoder.encode(item.text.trim(), "UTF-8")
            val flag = if (item.done) "1" else "0"
            "$safeId|$flag|$safeText"
        }

    fun decode(raw: String?): List<DailyChecklistItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val parts = line.split("|", limit = 3)
                if (parts.size < 3) return@mapNotNull null
                val id = runCatching { java.net.URLDecoder.decode(parts[0], "UTF-8") }
                    .getOrNull()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val done = parts[1] == "1"
                val text = runCatching { java.net.URLDecoder.decode(parts[2], "UTF-8") }
                    .getOrNull()?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                DailyChecklistItem(id = id, text = text, done = done)
            }
            .take(MAX_ITEMS)
            .toList()
    }
}

/**
 * Per-app daily time limit enforced in Focus mode and locked via the Launcher PIN.
 */
data class AppTimeLimitRule(
    val packageName: String,
    val dailyLimitMinutes: Int
)

object AppTimeLimitCodec {
    const val MIN_MINUTES = 1
    const val MAX_MINUTES = 720

    fun sanitize(rules: List<AppTimeLimitRule>): List<AppTimeLimitRule> {
        val deduped = LinkedHashMap<String, AppTimeLimitRule>()
        for (rule in rules) {
            val pkg = rule.packageName.trim()
            if (pkg.isEmpty()) continue
            deduped[pkg] = AppTimeLimitRule(
                packageName = pkg,
                dailyLimitMinutes = rule.dailyLimitMinutes.coerceIn(MIN_MINUTES, MAX_MINUTES)
            )
        }
        return deduped.values.toList()
    }

    fun encode(rules: List<AppTimeLimitRule>): String =
        sanitize(rules).joinToString("\n") { rule ->
            val safePkg = URLEncoder.encode(rule.packageName, "UTF-8")
            "$safePkg|${rule.dailyLimitMinutes}"
        }

    fun decode(raw: String?): List<AppTimeLimitRule> {
        if (raw.isNullOrBlank()) return emptyList()
        return sanitize(
            raw.lineSequence()
                .filter { it.isNotBlank() }
                .mapNotNull { line ->
                    val parts = line.split('|', limit = 2)
                    if (parts.size < 2) return@mapNotNull null
                    val pkg = runCatching { URLDecoder.decode(parts[0], "UTF-8") }
                        .getOrNull()?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                    val mins = parts[1].trim().toIntOrNull() ?: return@mapNotNull null
                    AppTimeLimitRule(pkg, mins.coerceIn(MIN_MINUTES, MAX_MINUTES))
                }
                .toList()
        )
    }
}

/**
 * Pure-JDK salted SHA-256 PIN hashing helper so the Launcher App Lock PIN is never stored in plaintext.
 */
object PinHashHelper {
    private const val ITERATIONS = 10_000
    private val random = SecureRandom()

    fun isValidPinFormat(pin: String): Boolean =
        pin.length in 4..8 && pin.all { it in '0'..'9' }

    fun generateSaltBase64(): String {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        return Base64.getEncoder().encodeToString(bytes)
    }

    fun hashPin(pin: String, saltBase64: String): String {
        val salt = runCatching { Base64.getDecoder().decode(saltBase64) }.getOrNull() ?: ByteArray(0)
        val digest = MessageDigest.getInstance("SHA-256")
        var current = salt + pin.toByteArray(Charsets.UTF_8)
        repeat(ITERATIONS) {
            digest.reset()
            digest.update(salt)
            current = digest.digest(current)
        }
        return Base64.getEncoder().encodeToString(current)
    }

    fun verifyPin(pin: String, saltBase64: String?, expectedHashBase64: String?): Boolean {
        if (!isValidPinFormat(pin) || saltBase64.isNullOrBlank() || expectedHashBase64.isNullOrBlank()) {
            return false
        }
        val actual = hashPin(pin, saltBase64).toByteArray(Charsets.UTF_8)
        val expected = expectedHashBase64.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(actual, expected)
    }
}

data class MinimalPreferences(
    val appearance: MinimalAppearance = MinimalAppearance.DARK,
    val activeScreen: MinimalDestination = MinimalDestination.CLOCK_SOUND,
    val essentialsCapacity: Int = 6,
    val essentialSlots: List<String> = List(9) { "" },
    val calculatorAppKey: String? = null,
    val volumeStream: VolumeStreamTarget = VolumeStreamTarget.MEDIA,
    val stopwatch: StopwatchState = StopwatchState(),
    val focus: FocusSessionState = FocusSessionState(),
    val dailyChecklist: List<DailyChecklistItem> = emptyList(),
    val appTimeLimits: List<AppTimeLimitRule> = emptyList()
) {
    fun normalizedCapacity(): Int = if (essentialsCapacity == 9) 9 else 6

    fun slotsForCapacity(): List<String> {
        val cap = normalizedCapacity()
        return (0 until cap).map { index -> essentialSlots.getOrElse(index) { "" } }
    }

    companion object {
        const val MAX_SLOTS = 9

        fun encodeSlots(slots: List<String>): String {
            return (0 until MAX_SLOTS).joinToString("\n") { idx ->
                URLEncoder.encode(slots.getOrElse(idx) { "" }, "UTF-8")
            }
        }

        fun decodeSlots(raw: String?): List<String> {
            if (raw.isNullOrBlank()) return List(MAX_SLOTS) { "" }
            return runCatching {
                val parts = raw.split('\n')
                (0 until MAX_SLOTS).map { idx ->
                    val encoded = parts.getOrElse(idx) { "" }
                    if (encoded.isEmpty()) "" else URLDecoder.decode(encoded, "UTF-8")
                }
            }.getOrDefault(List(MAX_SLOTS) { "" })
        }
    }
}

data class MinimalDayCell(
    val date: LocalDate,
    val weekdayLetter: String,
    val dayOfMonth: Int,
    val isToday: Boolean
)

object MinimalCalendarHelper {
    fun buildWeekStrip(
        today: LocalDate,
        locale: Locale = Locale.getDefault()
    ): List<MinimalDayCell> {
        val firstDay = WeekFields.of(locale).firstDayOfWeek
        val offsetFromStart = (today.dayOfWeek.value - firstDay.value + 7) % 7
        val weekStart = today.minusDays(offsetFromStart.toLong())
        return (0 until 7).map { i ->
            val d = weekStart.plusDays(i.toLong())
            val rawName = d.dayOfWeek.getDisplayName(TextStyle.NARROW, locale).trim()
            val letter = rawName.ifEmpty {
                d.dayOfWeek.getDisplayName(TextStyle.SHORT, locale).take(1)
            }.uppercase(locale)
            MinimalDayCell(
                date = d,
                weekdayLetter = letter,
                dayOfMonth = d.dayOfMonth,
                isToday = d == today
            )
        }
    }

    fun formatStopwatch(elapsedMs: Long): Pair<String, String> {
        val safe = elapsedMs.coerceAtLeast(0L)
        val totalSeconds = safe / 1000L
        val centiseconds = ((safe % 1000L) / 10L).toInt()
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        val main = if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
        val sub = String.format(Locale.US, ".%02d", centiseconds)
        return main to sub
    }

    fun formatCountdown(remainingMs: Long): String {
        val totalSeconds = ((remainingMs.coerceAtLeast(0L) + 999L) / 1000L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatUsageDuration(durationMs: Long): String {
        val totalMinutes = (durationMs.coerceAtLeast(0L) / 60_000L)
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
            hours > 0L -> "${hours}h"
            totalMinutes > 0L -> "${totalMinutes}m"
            durationMs >= 1_000L -> "<1m"
            else -> "0m"
        }
    }
}
