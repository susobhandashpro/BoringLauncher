package com.susobhandash.boringlauncher.data.wallpaper

import com.susobhandash.boringlauncher.core.model.WallpaperScheduleMode
import com.susobhandash.boringlauncher.core.model.WallpaperSourceMode

enum class DayNightSlot {
    DAY,
    NIGHT
}

data class WallpaperCandidate(
    val uriString: String,
    val displayName: String,
    val subfolderTag: String? = null
)

data class WallpaperPick(
    val candidate: WallpaperCandidate,
    val slotTag: String,
    val indexInPool: Int
)

/**
 * Pure selection logic for Day/Night and Interval wallpaper rotation.
 */
object WallpaperPlanner {

    private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "bmp")

    fun isSupportedImage(displayName: String, mimeType: String?): Boolean {
        if (mimeType != null && mimeType.startsWith("image/", ignoreCase = true)) {
            return true
        }
        val ext = displayName.substringAfterLast('.', "").lowercase()
        return ext in IMAGE_EXTENSIONS
    }

    fun resolveDayNightSlot(hourOfDay: Int): DayNightSlot {
        return if (hourOfDay in 6..17) DayNightSlot.DAY else DayNightSlot.NIGHT
    }

    fun pickNextWallpaper(
        candidates: List<WallpaperCandidate>,
        mode: WallpaperScheduleMode,
        hourOfDay: Int,
        lastIndex: Int,
        forceAdvanceInSameSlot: Boolean = false,
        lastSlot: String? = null
    ): WallpaperPick? = pickWallpaperAttemptOrder(
        candidates = candidates,
        mode = mode,
        hourOfDay = hourOfDay,
        lastIndex = lastIndex,
        forceAdvanceInSameSlot = forceAdvanceInSameSlot,
        lastSlot = lastSlot
    ).firstOrNull()

    /**
     * Returns the primary next pick followed by wrap-around fallback candidates in the same pool so
     * one stale or unreadable item never traps rotation at a fixed index.
     */
    fun pickWallpaperAttemptOrder(
        candidates: List<WallpaperCandidate>,
        mode: WallpaperScheduleMode,
        hourOfDay: Int,
        lastIndex: Int,
        forceAdvanceInSameSlot: Boolean = false,
        lastSlot: String? = null
    ): List<WallpaperPick> {
        if (candidates.isEmpty()) return emptyList()
        val (pool, slotTag) = resolvePoolAndTag(candidates, mode, hourOfDay)
        val startIndex = when (mode) {
            WallpaperScheduleMode.DAY_NIGHT -> {
                val shouldKeepIndex = !forceAdvanceInSameSlot && lastSlot == slotTag && lastIndex in pool.indices
                if (shouldKeepIndex) lastIndex else (lastIndex + 1).mod(pool.size)
            }

            WallpaperScheduleMode.INTERVAL -> (lastIndex + 1).mod(pool.size)
        }

        return List(pool.size) { offset ->
            val idx = (startIndex + offset).mod(pool.size)
            WallpaperPick(
                candidate = pool[idx],
                slotTag = slotTag,
                indexInPool = idx
            )
        }
    }

    /**
     * Promotes [preferredUri] to the front of [attempts] when still present in the candidate pool,
     * ensuring a user tap applies the exact artwork already shown in Next Wallpaper previews.
     */
    fun prioritizeUri(
        attempts: List<WallpaperPick>,
        preferredUri: String?
    ): List<WallpaperPick> {
        if (preferredUri.isNullOrBlank() || attempts.size <= 1) return attempts
        val matchIdx = attempts.indexOfFirst { it.candidate.uriString == preferredUri }
        return if (matchIdx > 0) {
            listOf(attempts[matchIdx]) + attempts.filterIndexed { index, _ -> index != matchIdx }
        } else {
            attempts
        }
    }

    /**
     * Resolves the canonical pool index of [uriString] after pool membership changes.
     */
    fun resolveIndexForUri(
        candidates: List<WallpaperCandidate>,
        mode: WallpaperScheduleMode,
        hourOfDay: Int,
        uriString: String
    ): Int? {
        if (candidates.isEmpty()) return null
        val (pool, _) = resolvePoolAndTag(candidates, mode, hourOfDay)
        return pool.indexOfFirst { it.uriString == uriString }.takeIf { it >= 0 }
    }

    private fun resolvePoolAndTag(
        candidates: List<WallpaperCandidate>,
        mode: WallpaperScheduleMode,
        hourOfDay: Int
    ): Pair<List<WallpaperCandidate>, String> {
        val sorted = candidates.sortedWith(
            compareBy<WallpaperCandidate, String>(String.CASE_INSENSITIVE_ORDER) { it.displayName }
                .thenBy { it.uriString }
        )
        return when (mode) {
            WallpaperScheduleMode.DAY_NIGHT -> {
                val slot = resolveDayNightSlot(hourOfDay)
                resolvePoolForDayNight(sorted, slot) to slot.name
            }

            WallpaperScheduleMode.INTERVAL -> sorted to "INTERVAL"
        }
    }

    private fun resolvePoolForDayNight(
        sorted: List<WallpaperCandidate>,
        slot: DayNightSlot
    ): List<WallpaperCandidate> {
        val targetTag = if (slot == DayNightSlot.DAY) "day" else "night"

        // 1. Subfolder match ("day/" or "night/")
        val bySubfolder = sorted.filter { it.subfolderTag.equals(targetTag, ignoreCase = true) }
        if (bySubfolder.isNotEmpty()) return bySubfolder

        // 2. Filename keyword match ("day" or "night")
        val byName = sorted.filter { it.displayName.contains(targetTag, ignoreCase = true) }
        if (byName.isNotEmpty()) return byName

        // 3. Intuitive fallback: split sorted folder images into Day (first half) & Night (second half)
        if (sorted.size == 1) return sorted
        val mid = (sorted.size + 1) / 2
        val split = if (slot == DayNightSlot.DAY) {
            sorted.subList(0, mid)
        } else {
            sorted.subList(mid, sorted.size)
        }
        return split.ifEmpty { sorted }
    }
}

enum class WallpaperSyncDecision {
    NO_OP,
    INIT_KNOWN_ID,
    INTERNAL_OR_MUZEI_UPDATE,
    EXTERNAL_RESET_TO_MANUAL
}

/**
 * Pure decision table preventing process-restart / live-wallpaper / async-callback races
 * from spuriously resetting Muzei or Local Folder auto-rotation to Manual.
 */
object WallpaperSyncDecider {
    private const val INTERNAL_APPLY_GRACE_MS = 12_000L

    fun evaluate(
        sourceMode: WallpaperSourceMode,
        inMemorySystemId: Int,
        persistedSystemId: Int,
        currentSystemId: Int,
        fromColorsCallback: Boolean,
        elapsedSinceInternalApplyMs: Long,
        isMuzeiLiveWallpaper: Boolean
    ): WallpaperSyncDecision {
        val knownId = if (inMemorySystemId > 0) inMemorySystemId else persistedSystemId
        val withinGrace = elapsedSinceInternalApplyMs in 0L..INTERNAL_APPLY_GRACE_MS

        if (withinGrace) {
            return WallpaperSyncDecision.INTERNAL_OR_MUZEI_UPDATE
        }

        if (sourceMode == WallpaperSourceMode.MUZEI_PROVIDER && isMuzeiLiveWallpaper) {
            return if (fromColorsCallback || (currentSystemId > 0 && currentSystemId != knownId)) {
                WallpaperSyncDecision.INTERNAL_OR_MUZEI_UPDATE
            } else {
                WallpaperSyncDecision.NO_OP
            }
        }

        if (currentSystemId > 0 && knownId <= 0) {
            return WallpaperSyncDecision.INIT_KNOWN_ID
        }

        val idChanged = currentSystemId > 0 && knownId > 0 && currentSystemId != knownId
        if (idChanged) {
            return WallpaperSyncDecision.EXTERNAL_RESET_TO_MANUAL
        }

        // Ignore OnColorsChangedListener noise when system wallpaper ID did not change
        // (e.g., process restart where inMemorySystemId == -1, or dark-mode/theme palette re-evaluation).
        return WallpaperSyncDecision.NO_OP
    }
}
