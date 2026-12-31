package com.susobhandash.boringlauncher.core.model

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

enum class AutoRuleTriggerType(val displayName: String) {
    TIME_WINDOW("Time Schedule"),
    CHARGING_WINDOW("Charging / Bedtime")
}

/**
 * Zero-server, zero-location rule for automatically entering (and optionally exiting) Minimal Mode.
 */
data class AutoMinimalRule(
    val id: String,
    val name: String,
    val enabled: Boolean = true,
    val triggerType: AutoRuleTriggerType = AutoRuleTriggerType.TIME_WINDOW,
    val startMinuteOfDay: Int = 22 * 60,
    val endMinuteOfDay: Int = 7 * 60,
    val daysOfWeekMask: Int = ALL_DAYS_MASK,
    val exitOnEnd: Boolean = true
) {
    val hasTimeBounds: Boolean
        get() = triggerType == AutoRuleTriggerType.TIME_WINDOW || startMinuteOfDay != endMinuteOfDay

    fun includesDay(day: DayOfWeek): Boolean {
        val bit = 1 shl (day.value - 1)
        return (daysOfWeekMask and bit) != 0
    }

    fun formatScheduleSummary(): String {
        val daysText = when (daysOfWeekMask) {
            ALL_DAYS_MASK -> "Every day"
            WEEKDAYS_MASK -> "Mon–Fri"
            WEEKENDS_MASK -> "Sat–Sun"
            else -> DayOfWeek.entries
                .filter { includesDay(it) }
                .joinToString(" ") { dayShortLabel(it) }
                .ifEmpty { "No days" }
        }
        val windowText = if (triggerType == AutoRuleTriggerType.CHARGING_WINDOW && startMinuteOfDay == endMinuteOfDay) {
            "While charging"
        } else {
            val base = "${formatMinuteOfDay(startMinuteOfDay)}–${formatMinuteOfDay(endMinuteOfDay)}"
            if (triggerType == AutoRuleTriggerType.CHARGING_WINDOW) "$base · Charging" else base
        }
        return "$daysText · $windowText"
    }

    companion object {
        const val ALL_DAYS_MASK = 0b1111111
        const val WEEKDAYS_MASK = 0b0011111
        const val WEEKENDS_MASK = 0b1100000

        fun dayShortLabel(day: DayOfWeek): String = when (day) {
            DayOfWeek.MONDAY -> "Mon"
            DayOfWeek.TUESDAY -> "Tue"
            DayOfWeek.WEDNESDAY -> "Wed"
            DayOfWeek.THURSDAY -> "Thu"
            DayOfWeek.FRIDAY -> "Fri"
            DayOfWeek.SATURDAY -> "Sat"
            DayOfWeek.SUNDAY -> "Sun"
        }

        fun formatMinuteOfDay(minute: Int): String {
            val clamped = minute.coerceIn(0, 23 * 60 + 59)
            val h = clamped / 60
            val m = clamped % 60
            return String.format(Locale.US, "%02d:%02d", h, m)
        }

        fun defaultPresets(): List<AutoMinimalRule> = listOf(
            AutoMinimalRule(
                id = "preset_work",
                name = "Work Hours",
                enabled = true,
                triggerType = AutoRuleTriggerType.TIME_WINDOW,
                startMinuteOfDay = 9 * 60,
                endMinuteOfDay = 17 * 60,
                daysOfWeekMask = WEEKDAYS_MASK,
                exitOnEnd = true
            ),
            AutoMinimalRule(
                id = "preset_night",
                name = "Night Wind-Down",
                enabled = true,
                triggerType = AutoRuleTriggerType.TIME_WINDOW,
                startMinuteOfDay = 22 * 60 + 30,
                endMinuteOfDay = 7 * 60,
                daysOfWeekMask = ALL_DAYS_MASK,
                exitOnEnd = true
            ),
            AutoMinimalRule(
                id = "preset_charging_bedtime",
                name = "Bedtime Charging",
                enabled = true,
                triggerType = AutoRuleTriggerType.CHARGING_WINDOW,
                startMinuteOfDay = 21 * 60 + 30,
                endMinuteOfDay = 8 * 60,
                daysOfWeekMask = ALL_DAYS_MASK,
                exitOnEnd = true
            )
        )

        fun encodeList(rules: List<AutoMinimalRule>): String {
            val arr = JSONArray()
            rules.forEach { rule ->
                arr.put(
                    JSONObject().apply {
                        put("id", rule.id)
                        put("name", rule.name)
                        put("enabled", rule.enabled)
                        put("triggerType", rule.triggerType.name)
                        put("startMinute", rule.startMinuteOfDay)
                        put("endMinute", rule.endMinuteOfDay)
                        put("daysMask", rule.daysOfWeekMask)
                        put("exitOnEnd", rule.exitOnEnd)
                    }
                )
            }
            return arr.toString()
        }

        fun decodeList(raw: String?): List<AutoMinimalRule> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                        val name = obj.optString("name").takeIf { it.isNotBlank() } ?: "Auto Rule"
                        val trigger = obj.optString("triggerType")
                            .let { t -> AutoRuleTriggerType.entries.firstOrNull { it.name == t } }
                            ?: AutoRuleTriggerType.TIME_WINDOW
                        add(
                            AutoMinimalRule(
                                id = id,
                                name = name,
                                enabled = obj.optBoolean("enabled", true),
                                triggerType = trigger,
                                startMinuteOfDay = obj.optInt("startMinute", 22 * 60).coerceIn(0, 1439),
                                endMinuteOfDay = obj.optInt("endMinute", 7 * 60).coerceIn(0, 1439),
                                daysOfWeekMask = obj.optInt("daysMask", ALL_DAYS_MASK) and ALL_DAYS_MASK,
                                exitOnEnd = obj.optBoolean("exitOnEnd", true)
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}

data class AutoRuleMatch(
    val rule: AutoMinimalRule,
    val windowSignature: String
)

object SmartAutoRuleEvaluator {

    fun findActiveMatch(
        rules: List<AutoMinimalRule>,
        now: LocalDateTime,
        isCharging: Boolean,
        chargingSessionId: Long
    ): AutoRuleMatch? {
        for (rule in rules) {
            if (!rule.enabled) continue
            val signature = matchSignature(rule, now, isCharging, chargingSessionId)
            if (signature != null) {
                return AutoRuleMatch(rule = rule, windowSignature = signature)
            }
        }
        return null
    }

    fun matchSignature(
        rule: AutoMinimalRule,
        now: LocalDateTime,
        isCharging: Boolean,
        chargingSessionId: Long
    ): String? {
        if (!rule.enabled) return null
        if (rule.triggerType == AutoRuleTriggerType.CHARGING_WINDOW && !isCharging) {
            return null
        }

        val currentMin = now.hour * 60 + now.minute
        val today = now.toLocalDate()
        val start = rule.startMinuteOfDay
        val end = rule.endMinuteOfDay

        if (rule.triggerType == AutoRuleTriggerType.CHARGING_WINDOW && start == end) {
            if (!rule.includesDay(today.dayOfWeek)) return null
            return "${rule.id}@CHARGE:$chargingSessionId"
        }

        val anchorDate = when {
            start == end -> if (rule.includesDay(today.dayOfWeek)) today else null
            start < end -> {
                if (currentMin in start until end && rule.includesDay(today.dayOfWeek)) today else null
            }
            else -> {
                // Cross-midnight window (e.g. 22:00 -> 07:00)
                when {
                    currentMin >= start && rule.includesDay(today.dayOfWeek) -> today
                    currentMin < end -> {
                        val yesterday = today.minusDays(1)
                        if (rule.includesDay(yesterday.dayOfWeek)) yesterday else null
                    }
                    else -> null
                }
            }
        } ?: return null

        val suffix = if (rule.triggerType == AutoRuleTriggerType.CHARGING_WINDOW) {
            ":CHARGE:$chargingSessionId"
        } else {
            ""
        }
        return "${rule.id}@${anchorDate}:$start-$end$suffix"
    }
}
