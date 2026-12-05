package com.susobhandash.boringlauncher.data.wallpaper

import com.susobhandash.boringlauncher.core.model.WallpaperScheduleMode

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
    ): WallpaperPick? {
        if (candidates.isEmpty()) return null
        val sorted = candidates.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.displayName })

        return when (mode) {
            WallpaperScheduleMode.DAY_NIGHT -> {
                val slot = resolveDayNightSlot(hourOfDay)
                val pool = resolvePoolForDayNight(sorted, slot)
                val slotTag = slot.name
                val shouldKeepIndex = !forceAdvanceInSameSlot && lastSlot == slotTag && lastIndex in pool.indices
                val nextIndex = if (shouldKeepIndex) {
                    lastIndex
                } else {
                    (lastIndex + 1).mod(pool.size)
                }
                WallpaperPick(
                    candidate = pool[nextIndex],
                    slotTag = slotTag,
                    indexInPool = nextIndex
                )
            }

            WallpaperScheduleMode.INTERVAL -> {
                val nextIndex = (lastIndex + 1).mod(sorted.size)
                WallpaperPick(
                    candidate = sorted[nextIndex],
                    slotTag = "INTERVAL",
                    indexInPool = nextIndex
                )
            }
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
