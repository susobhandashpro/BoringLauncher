package com.susobhandash.boringlauncher.data.usage

import com.susobhandash.boringlauncher.data.preferences.LauncherPreferences
import com.susobhandash.boringlauncher.data.preferences.LauncherPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap

sealed interface AppLockStatus {
    data object Allowed : AppLockStatus
    data class AllowedWithRemaining(
        val packageName: String,
        val remainingMs: Long,
        val usedMs: Long,
        val limitMs: Long
    ) : AppLockStatus
    data class Locked(
        val packageName: String,
        val usedMs: Long,
        val limitMs: Long
    ) : AppLockStatus
}

private data class TimedBypass(
    val untilEpochMs: Long,
    val grantedDate: LocalDate
)

/**
 * Coordinates Focus Mode per-app daily limits, PIN verification, and temporary PIN-unlock passes.
 */
class AppLockManager(
    private val preferencesRepository: LauncherPreferencesRepository,
    private val usageStatsRepository: UsageStatsRepository
) {
    @Volatile
    private var singleVisitPackage: String? = null

    private val timedBypasses = ConcurrentHashMap<String, TimedBypass>()

    private val _bypassRevision = MutableStateFlow(0)
    val bypassRevision: StateFlow<Int> = _bypassRevision.asStateFlow()

    fun hasActiveBypass(packageName: String): Boolean {
        if (singleVisitPackage == packageName) return true
        val timed = timedBypasses[packageName] ?: return false
        val today = LocalDate.now()
        val now = System.currentTimeMillis()
        if (timed.grantedDate == today && now < timed.untilEpochMs) {
            return true
        }
        timedBypasses.remove(packageName, timed)
        return false
    }

    fun grantSingleVisitBypass(packageName: String) {
        singleVisitPackage = packageName
        _bypassRevision.value += 1
    }

    fun grantTimedBypass(packageName: String, minutes: Int) {
        val now = System.currentTimeMillis()
        val until = now + minutes.coerceAtLeast(1) * 60_000L
        timedBypasses[packageName] = TimedBypass(untilEpochMs = until, grantedDate = LocalDate.now())
        if (singleVisitPackage == packageName) singleVisitPackage = null
        _bypassRevision.value += 1
    }

    fun grantTodayBypass(packageName: String) {
        val zone = ZoneId.systemDefault()
        val endOfToday = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        timedBypasses[packageName] = TimedBypass(untilEpochMs = endOfToday, grantedDate = LocalDate.now(zone))
        if (singleVisitPackage == packageName) singleVisitPackage = null
        _bypassRevision.value += 1
    }

    fun revokeBypass(packageName: String) {
        var changed = false
        if (singleVisitPackage == packageName) {
            singleVisitPackage = null
            changed = true
        }
        if (timedBypasses.remove(packageName) != null) {
            changed = true
        }
        if (changed) _bypassRevision.value += 1
    }

    fun onLauncherResumed() {
        if (singleVisitPackage != null) {
            singleVisitPackage = null
            _bypassRevision.value += 1
        }
    }

    fun onDifferentNonSystemPackageForeground(packageName: String) {
        val current = singleVisitPackage ?: return
        if (current != packageName) {
            singleVisitPackage = null
            _bypassRevision.value += 1
        }
    }

    suspend fun verifyPin(pin: String): Boolean = preferencesRepository.verifyAppLockPin(pin)

    suspend fun checkPackageLockState(packageName: String): AppLockStatus {
        val prefs = preferencesRepository.preferences.first()
        if (!prefs.hasAppLockPin) return AppLockStatus.Allowed
        val rule = prefs.minimal.appTimeLimits.firstOrNull { it.packageName == packageName }
            ?: return AppLockStatus.Allowed
        if (hasActiveBypass(packageName)) return AppLockStatus.Allowed
        if (!usageStatsRepository.hasUsageAccess()) return AppLockStatus.Allowed

        val usedMs = usageStatsRepository.loadTodayUsageForPackage(packageName)
        val limitMs = rule.dailyLimitMinutes.coerceAtLeast(1) * 60_000L
        return if (usedMs >= limitMs) {
            AppLockStatus.Locked(
                packageName = packageName,
                usedMs = usedMs,
                limitMs = limitMs
            )
        } else {
            AppLockStatus.AllowedWithRemaining(
                packageName = packageName,
                remainingMs = (limitMs - usedMs).coerceAtLeast(0L),
                usedMs = usedMs,
                limitMs = limitMs
            )
        }
    }

    fun isLimitReached(
        packageName: String,
        usageMap: Map<String, Long>,
        prefs: LauncherPreferences
    ): Boolean {
        val rule = prefs.minimal.appTimeLimits.firstOrNull { it.packageName == packageName }
            ?: return false
        val usedMs = usageMap[packageName] ?: 0L
        return usedMs >= rule.dailyLimitMinutes.coerceAtLeast(1) * 60_000L
    }
}
