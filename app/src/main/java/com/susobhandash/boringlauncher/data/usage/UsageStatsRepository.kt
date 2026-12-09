package com.susobhandash.boringlauncher.data.usage

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.susobhandash.boringlauncher.system.LauncherSystemActions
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
        var midnightContinuationEligible = true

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
                    midnightContinuationEligible = false
                }

                TYPE_SCREEN_INTERACTIVE -> {
                    isInteractive = true
                    reopenStillResumedPackages(ts)
                }

                TYPE_KEYGUARD_SHOWN -> {
                    closeAllOpenIntervals(ts)
                    isKeyguardShowing = true
                    midnightContinuationEligible = false
                }

                TYPE_KEYGUARD_HIDDEN -> {
                    isKeyguardShowing = false
                    reopenStillResumedPackages(ts)
                }

                TYPE_DEVICE_SHUTDOWN, TYPE_DEVICE_STARTUP -> {
                    closeAllOpenIntervals(ts)
                    resumedComponentsByPkg.clear()
                    midnightContinuationEligible = false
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
                    midnightContinuationEligible = false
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
                        midnightContinuationEligible &&
                        ev.timestampMs >= startOfTodayMs &&
                        pkg !in excludedPackages &&
                        isInteractive &&
                        !isKeyguardShowing
                    ) {
                        // App was already uninterruptedly in foreground across midnight before the lookback window.
                        midnightContinuationEligible = false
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

data class ForegroundTrackState(
    val currentPackage: String? = null,
    val isInteractive: Boolean = true,
    val isKeyguardShowing: Boolean = false,
    val lastEventTimestampMs: Long = 0L
)

sealed interface ForegroundTransition {
    data object LauncherResumed : ForegroundTransition
    data class AppForegrounded(val packageName: String) : ForegroundTransition
}

data class ForegroundStepResult(
    val state: ForegroundTrackState,
    val transitions: List<ForegroundTransition>
)

/**
 * Pure UsageEvents foreground tracker replacing Accessibility window listening for outside-launcher App Lock.
 * Preserves single-visit bypasses across transient system surfaces (SystemUI, IME, permission prompts) and
 * the App Lock gate overlay itself.
 */
object ForegroundPackageTracker {

    fun step(
        events: List<RawUsageEvent>,
        ownPackageName: String,
        gateActivityClassName: String,
        transientSystemPackages: Set<String>,
        previousState: ForegroundTrackState = ForegroundTrackState()
    ): ForegroundStepResult {
        if (events.isEmpty()) {
            return ForegroundStepResult(previousState, emptyList())
        }

        val sorted = events
            .asSequence()
            .filter { it.timestampMs > previousState.lastEventTimestampMs }
            .sortedBy { it.timestampMs }
            .toList()
        if (sorted.isEmpty()) {
            return ForegroundStepResult(previousState, emptyList())
        }

        var currentPkg = previousState.currentPackage
        var isInteractive = previousState.isInteractive
        var isKeyguardShowing = previousState.isKeyguardShowing
        var maxTs = previousState.lastEventTimestampMs
        val transitions = ArrayList<ForegroundTransition>()

        for (ev in sorted) {
            if (ev.timestampMs > maxTs) maxTs = ev.timestampMs
            when (ev.eventType) {
                UsageStatsAggregator.TYPE_SCREEN_NON_INTERACTIVE -> {
                    isInteractive = false
                }

                UsageStatsAggregator.TYPE_SCREEN_INTERACTIVE -> {
                    isInteractive = true
                }

                UsageStatsAggregator.TYPE_KEYGUARD_SHOWN -> {
                    isKeyguardShowing = true
                }

                UsageStatsAggregator.TYPE_KEYGUARD_HIDDEN -> {
                    isKeyguardShowing = false
                }

                UsageStatsAggregator.TYPE_DEVICE_SHUTDOWN,
                UsageStatsAggregator.TYPE_DEVICE_STARTUP -> {
                    currentPkg = null
                    if (ev.eventType == UsageStatsAggregator.TYPE_DEVICE_STARTUP) {
                        isInteractive = true
                        isKeyguardShowing = false
                    }
                }

                UsageStatsAggregator.TYPE_RESUMED -> {
                    val pkg = ev.packageName.trim()
                    if (pkg.isEmpty()) continue
                    if (pkg == ownPackageName) {
                        if (ev.className == gateActivityClassName) {
                            continue
                        }
                        currentPkg = ownPackageName
                        transitions += ForegroundTransition.LauncherResumed
                    } else if (pkg !in transientSystemPackages) {
                        currentPkg = pkg
                        transitions += ForegroundTransition.AppForegrounded(pkg)
                    }
                }
            }
        }

        return ForegroundStepResult(
            state = ForegroundTrackState(
                currentPackage = currentPkg,
                isInteractive = isInteractive,
                isKeyguardShowing = isKeyguardShowing,
                lastEventTimestampMs = maxTs
            ),
            transitions = transitions
        )
    }
}

/**
 * Local-only UsageStats repository querying today's exact local-timezone activity events.
 */
class UsageStatsRepository(private val context: Context) {

    private val usageStatsManager = context.getSystemService(UsageStatsManager::class.java)

    fun hasUsageAccess(): Boolean = LauncherSystemActions.hasUsageAccess(context)

    fun openUsageAccessSettings() {
        LauncherSystemActions.openUsageAccessSettings(context)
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

        val excluded = buildExcludedPackages()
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

    fun readUsageEvents(startMs: Long, endMs: Long): List<RawUsageEvent>? {
        if (!hasUsageAccess()) return null
        val manager = usageStatsManager ?: return null
        return runCatching { readEvents(manager, startMs, endMs) }.getOrNull()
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

        val excluded = buildExcludedPackages()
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

    private fun buildExcludedPackages(): Set<String> {
        val homeLaunchers = runCatching {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            context.packageManager.queryIntentActivities(
                homeIntent,
                PackageManager.ResolveInfoFlags.of(0)
            ).mapNotNull { it.activityInfo?.packageName?.takeIf { pkg -> pkg.isNotBlank() } }
        }.getOrDefault(emptyList())
        return buildSet {
            add(context.packageName)
            add("com.android.systemui")
            addAll(homeLaunchers)
        }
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
