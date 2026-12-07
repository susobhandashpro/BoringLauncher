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
 * Handles pre-midnight lookback, screen-off / keyguard / shutdown boundaries,
 * and per-package activity overlap merging to closely align with Digital Wellbeing.
 */
object UsageStatsAggregator {
    const val TYPE_RESUMED = UsageEvents.Event.ACTIVITY_RESUMED
    const val TYPE_PAUSED = UsageEvents.Event.ACTIVITY_PAUSED
    const val TYPE_STOPPED = UsageEvents.Event.ACTIVITY_STOPPED
    const val TYPE_SCREEN_INTERACTIVE = UsageEvents.Event.SCREEN_INTERACTIVE
    const val TYPE_SCREEN_NON_INTERACTIVE = UsageEvents.Event.SCREEN_NON_INTERACTIVE
    const val TYPE_KEYGUARD_SHOWN = UsageEvents.Event.KEYGUARD_SHOWN
    const val TYPE_KEYGUARD_HIDDEN = UsageEvents.Event.KEYGUARD_HIDDEN
    const val TYPE_DEVICE_SHUTDOWN = UsageEvents.Event.DEVICE_SHUTDOWN
    const val TYPE_DEVICE_STARTUP = UsageEvents.Event.DEVICE_STARTUP

    const val PRE_MIDNIGHT_LOOKBACK_MS = 12L * 60L * 60L * 1000L

    fun aggregateToday(
        events: List<RawUsageEvent>,
        startOfTodayMs: Long,
        nowMs: Long,
        excludedPackages: Set<String> = emptySet()
    ): Map<String, Long> {
        if (events.isEmpty() || nowMs <= startOfTodayMs) return emptyMap()
        val sorted = events.sortedBy { it.timestampMs }

        val resumedComponentsByPkg = HashMap<String, MutableSet<String>>()
        val pkgOpenSince = HashMap<String, Long>()
        val seenAnyStart = HashSet<String>()
        val totals = HashMap<String, Long>()

        var isInteractive = true
        var isKeyguardShowing = false
        var lastResumedPkg: String? = null

        fun addInterval(pkg: String, rawStartMs: Long, rawEndMs: Long) {
            if (pkg in excludedPackages) return
            val clampedStart = maxOf(rawStartMs, startOfTodayMs)
            val clampedEnd = minOf(rawEndMs, nowMs)
            val delta = (clampedEnd - clampedStart).coerceAtLeast(0L)
            if (delta > 0L) {
                totals[pkg] = (totals[pkg] ?: 0L) + delta
            }
        }

        fun closeAllOpenIntervals(atMs: Long) {
            pkgOpenSince.forEach { (pkg, startTs) ->
                addInterval(pkg, startTs, atMs)
            }
            pkgOpenSince.clear()
        }

        fun reopenStillResumedPackages(atMs: Long) {
            if (!isInteractive || isKeyguardShowing) return
            val effectiveStart = maxOf(atMs, startOfTodayMs)
            resumedComponentsByPkg.forEach { (pkg, components) ->
                if (pkg !in excludedPackages && components.isNotEmpty() && pkg !in pkgOpenSince) {
                    pkgOpenSince[pkg] = effectiveStart
                }
            }
        }

        for (ev in sorted) {
            val ts = ev.timestampMs.coerceAtMost(nowMs)
            when (ev.eventType) {
                TYPE_SCREEN_NON_INTERACTIVE -> {
                    closeAllOpenIntervals(ts)
                    isInteractive = false
                }

                TYPE_SCREEN_INTERACTIVE -> {
                    isInteractive = true
                    reopenStillResumedPackages(ts)
                }

                TYPE_KEYGUARD_SHOWN -> {
                    closeAllOpenIntervals(ts)
                    isKeyguardShowing = true
                }

                TYPE_KEYGUARD_HIDDEN -> {
                    isKeyguardShowing = false
                    reopenStillResumedPackages(ts)
                }

                TYPE_DEVICE_SHUTDOWN, TYPE_DEVICE_STARTUP -> {
                    closeAllOpenIntervals(ts)
                    resumedComponentsByPkg.clear()
                    if (ev.eventType == TYPE_DEVICE_STARTUP) {
                        isInteractive = true
                        isKeyguardShowing = false
                    }
                    lastResumedPkg = null
                }

                TYPE_RESUMED -> {
                    val pkg = ev.packageName
                    val componentKey = "$pkg/${ev.className.orEmpty()}"
                    seenAnyStart += componentKey
                    lastResumedPkg = pkg
                    val activeSet = resumedComponentsByPkg.getOrPut(pkg) { HashSet() }
                    activeSet += componentKey
                    if (pkg !in excludedPackages && isInteractive && !isKeyguardShowing && pkg !in pkgOpenSince) {
                        pkgOpenSince[pkg] = maxOf(ts, startOfTodayMs)
                    }
                }

                TYPE_PAUSED, TYPE_STOPPED -> {
                    val pkg = ev.packageName
                    val componentKey = "$pkg/${ev.className.orEmpty()}"
                    val wasInSeen = componentKey in seenAnyStart
                    val activeSet = resumedComponentsByPkg[pkg]
                    activeSet?.remove(componentKey)
                    if (activeSet != null && activeSet.isEmpty()) {
                        resumedComponentsByPkg.remove(pkg)
                        val startTs = pkgOpenSince.remove(pkg)
                        if (startTs != null) {
                            addInterval(pkg, startTs, ts)
                        }
                    } else if (activeSet == null &&
                        !wasInSeen &&
                        ev.timestampMs >= startOfTodayMs &&
                        pkg !in excludedPackages &&
                        isInteractive &&
                        !isKeyguardShowing
                    ) {
                        // App was already open across midnight before the lookback window.
                        seenAnyStart += componentKey
                        addInterval(pkg, startOfTodayMs, ts)
                    }
                }
            }
        }

        // Only close a currently open foreground package up to nowMs if the screen is awake/unlocked
        // and the most recently resumed component is not an excluded launcher/systemUI surface.
        if (isInteractive && !isKeyguardShowing && (lastResumedPkg == null || lastResumedPkg !in excludedPackages)) {
            val activePkg = lastResumedPkg?.takeIf { it in pkgOpenSince }
                ?: pkgOpenSince.maxByOrNull { it.value }?.key
            if (activePkg != null) {
                val startTs = pkgOpenSince.remove(activePkg)
                if (startTs != null) {
                    addInterval(activePkg, startTs, nowMs)
                }
            }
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

    suspend fun loadTodayUsageMap(): Map<String, Long> = withContext(Dispatchers.IO) {
        if (!hasUsageAccess()) return@withContext emptyMap()
        val manager = usageStatsManager ?: return@withContext emptyMap()
        val zone = ZoneId.systemDefault()
        val nowMs = System.currentTimeMillis()
        val startOfTodayMs = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
        val queryStartMs = (startOfTodayMs - UsageStatsAggregator.PRE_MIDNIGHT_LOOKBACK_MS).coerceAtLeast(0L)

        val rawEvents = runCatching {
            readEvents(manager, queryStartMs, nowMs)
        }.getOrNull() ?: return@withContext emptyMap()

        val excluded = setOf(context.packageName, "com.android.systemui")
        UsageStatsAggregator.aggregateToday(
            events = rawEvents,
            startOfTodayMs = startOfTodayMs,
            nowMs = nowMs,
            excludedPackages = excluded
        )
    }

    suspend fun loadTodayUsageForPackage(packageName: String): Long {
        return loadTodayUsageMap()[packageName] ?: 0L
    }

    suspend fun loadTodayUsage(hasOtherProfiles: Boolean): UsageSummaryState = withContext(Dispatchers.IO) {
        if (!hasUsageAccess()) return@withContext UsageSummaryState.PermissionRequired
        val manager = usageStatsManager
            ?: return@withContext UsageSummaryState.Unavailable("Usage stats service is unavailable on this device.")

        val zone = ZoneId.systemDefault()
        val nowMs = System.currentTimeMillis()
        val startOfTodayMs = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
        val queryStartMs = (startOfTodayMs - UsageStatsAggregator.PRE_MIDNIGHT_LOOKBACK_MS).coerceAtLeast(0L)

        val rawEvents = runCatching {
            readEvents(manager, queryStartMs, nowMs)
                ?: return@withContext UsageSummaryState.Unavailable("Android returned no usage event stream.")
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
            "Today • personal profile only (Android restricts work/private profile usage to system Digital Wellbeing)"
        } else {
            "Today • screen-on unlocked personal profile usage"
        }
        UsageSummaryState.Ready(
            totalForegroundMs = totalMs,
            entries = entries,
            scopeNote = scopeNote
        )
    }

    private fun readEvents(
        manager: UsageStatsManager,
        startMs: Long,
        endMs: Long
    ): List<RawUsageEvent>? {
        val queried = manager.queryEvents(startMs, endMs) ?: return null
        val list = ArrayList<RawUsageEvent>()
        val event = UsageEvents.Event()
        while (queried.hasNextEvent()) {
            if (queried.getNextEvent(event)) {
                val type = event.eventType
                if (type == UsageStatsAggregator.TYPE_RESUMED ||
                    type == UsageStatsAggregator.TYPE_PAUSED ||
                    type == UsageStatsAggregator.TYPE_STOPPED ||
                    type == UsageStatsAggregator.TYPE_SCREEN_INTERACTIVE ||
                    type == UsageStatsAggregator.TYPE_SCREEN_NON_INTERACTIVE ||
                    type == UsageStatsAggregator.TYPE_KEYGUARD_SHOWN ||
                    type == UsageStatsAggregator.TYPE_KEYGUARD_HIDDEN ||
                    type == UsageStatsAggregator.TYPE_DEVICE_SHUTDOWN ||
                    type == UsageStatsAggregator.TYPE_DEVICE_STARTUP
                ) {
                    list += RawUsageEvent(
                        packageName = event.packageName.orEmpty(),
                        className = event.className,
                        eventType = type,
                        timestampMs = event.timeStamp
                    )
                }
            }
        }
        return list
    }
}
