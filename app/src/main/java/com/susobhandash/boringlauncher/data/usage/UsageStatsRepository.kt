package com.susobhandash.boringlauncher.data.usage

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Process
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

data class RawUsageEvent(
    val packageName: String,
    val className: String?,
    val eventType: Int,
    val timestampMs: Long
)

data class AppUsageEntry(
    val packageName: String,
    val appLabel: String,
    val foregroundMs: Long
)

sealed interface UsageSummaryState {
    data object PermissionRequired : UsageSummaryState
    data class Unavailable(val reason: String) : UsageSummaryState
    data class Ready(
        val totalForegroundMs: Long,
        val entries: List<AppUsageEntry>,
        val scopeNote: String
    ) : UsageSummaryState
}

/**
 * Pure local-timezone foreground duration aggregator for today's UsageEvents.
 */
object UsageStatsAggregator {
    const val TYPE_RESUMED = UsageEvents.Event.ACTIVITY_RESUMED
    const val TYPE_PAUSED = UsageEvents.Event.ACTIVITY_PAUSED
    const val TYPE_STOPPED = UsageEvents.Event.ACTIVITY_STOPPED

    fun aggregateToday(
        events: List<RawUsageEvent>,
        startOfTodayMs: Long,
        nowMs: Long,
        excludedPackages: Set<String> = emptySet()
    ): Map<String, Long> {
        if (events.isEmpty() || nowMs <= startOfTodayMs) return emptyMap()
        val sorted = events.sortedBy { it.timestampMs }
        val activeStarts = HashMap<String, Long>()
        val seenAnyStart = HashSet<String>()
        val totals = HashMap<String, Long>()

        for (ev in sorted) {
            if (ev.packageName in excludedPackages) continue
            val ts = ev.timestampMs.coerceIn(startOfTodayMs, nowMs)
            val componentKey = "${ev.packageName}/${ev.className.orEmpty()}"
            when (ev.eventType) {
                TYPE_RESUMED -> {
                    seenAnyStart += componentKey
                    activeStarts.putIfAbsent(componentKey, ts)
                }
                TYPE_PAUSED, TYPE_STOPPED -> {
                    val startTs = activeStarts.remove(componentKey)
                    if (startTs != null) {
                        val delta = (ts - startTs).coerceAtLeast(0L)
                        totals[ev.packageName] = (totals[ev.packageName] ?: 0L) + delta
                    } else if (componentKey !in seenAnyStart && ev.eventType == TYPE_PAUSED) {
                        // App was already in foreground across midnight boundary.
                        seenAnyStart += componentKey
                        val delta = (ts - startOfTodayMs).coerceAtLeast(0L)
                        totals[ev.packageName] = (totals[ev.packageName] ?: 0L) + delta
                    }
                }
            }
        }

        // Only close the single most recent still-resumed session up to nowMs so stale
        // unclosed component events don't double-count multi-hour idle windows.
        val lastActive = activeStarts.maxByOrNull { it.value }
        if (lastActive != null) {
            val pkg = lastActive.key.substringBefore('/')
            val delta = (nowMs - lastActive.value).coerceAtLeast(0L)
            totals[pkg] = (totals[pkg] ?: 0L) + delta
        }

        return totals.filterValues { it >= 1_000L }
    }
}

/**
 * Local-only UsageStats repository querying today's exact local-timezone activity events.
 */
class UsageStatsRepository(private val context: Context) {

    private val appOpsManager = context.getSystemService(AppOpsManager::class.java)
    private val usageStatsManager = context.getSystemService(UsageStatsManager::class.java)

    fun hasUsageAccess(): Boolean {
        val manager = appOpsManager ?: return false
        val mode = runCatching {
            manager.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }.getOrDefault(AppOpsManager.MODE_ERRORED)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageAccessSettings() {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    suspend fun loadTodayUsage(hasOtherProfiles: Boolean): UsageSummaryState = withContext(Dispatchers.IO) {
        if (!hasUsageAccess()) return@withContext UsageSummaryState.PermissionRequired
        val manager = usageStatsManager
            ?: return@withContext UsageSummaryState.Unavailable("Usage stats service is unavailable on this device.")

        val zone = ZoneId.systemDefault()
        val nowMs = System.currentTimeMillis()
        val startOfTodayMs = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()

        val rawEvents = runCatching {
            val queried = manager.queryEvents(startOfTodayMs, nowMs)
                ?: return@withContext UsageSummaryState.Unavailable("Android returned no usage event stream.")
            val list = ArrayList<RawUsageEvent>()
            val event = UsageEvents.Event()
            while (queried.hasNextEvent()) {
                if (queried.getNextEvent(event)) {
                    if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                        event.eventType == UsageEvents.Event.ACTIVITY_PAUSED ||
                        event.eventType == UsageEvents.Event.ACTIVITY_STOPPED
                    ) {
                        list += RawUsageEvent(
                            packageName = event.packageName,
                            className = event.className,
                            eventType = event.eventType,
                            timestampMs = event.timeStamp
                        )
                    }
                }
            }
            list
        }.getOrElse { err ->
            return@withContext UsageSummaryState.Unavailable(
                err.message ?: "Could not read local usage data."
            )
        }

        val excluded = setOf(context.packageName, "com.android.systemui")
        val totalsByPkg = UsageStatsAggregator.aggregateToday(
            events = rawEvents,
            startOfTodayMs = startOfTodayMs,
            nowMs = nowMs,
            excludedPackages = excluded
        )

        val pm = context.packageManager
        val entries = totalsByPkg.entries
            .mapNotNull { (pkg, ms) ->
                val label = runCatching {
                    val info = pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
                    pm.getApplicationLabel(info).toString().trim()
                }.getOrNull()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                AppUsageEntry(packageName = pkg, appLabel = label, foregroundMs = ms)
            }
            .sortedByDescending { it.foregroundMs }

        val totalMs = entries.sumOf { it.foregroundMs }
        val scopeNote = if (hasOtherProfiles) {
            "Today • personal profile only (Android separates work/private profile usage)"
        } else {
            "Today • local device usage"
        }
        UsageSummaryState.Ready(
            totalForegroundMs = totalMs,
            entries = entries,
            scopeNote = scopeNote
        )
    }
}
