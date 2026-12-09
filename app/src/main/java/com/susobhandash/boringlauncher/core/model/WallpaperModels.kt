package com.susobhandash.boringlauncher.core.model

/**
 * Wallpaper media source backing the built-in Wallpaper Engine.
 */
enum class WallpaperSourceMode(val displayName: String) {
    MANUAL("Manual"),
    LOCAL_FOLDER("Local Folder"),
    MUZEI_PROVIDER("Muzei (Backdrops)")
}

/**
 * Simple, intuitive wallpaper rotation schedule modes.
 */
enum class WallpaperScheduleMode(val displayName: String) {
    DAY_NIGHT("Day / Night"),
    INTERVAL("Interval")
}

/**
 * System screens updated by the wallpaper engine.
 */
enum class WallpaperTarget(val displayName: String) {
    HOME("Home"),
    LOCK("Lock"),
    BOTH("Both")
}
