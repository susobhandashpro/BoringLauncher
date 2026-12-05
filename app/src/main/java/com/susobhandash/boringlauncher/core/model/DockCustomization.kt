package com.susobhandash.boringlauncher.core.model

/**
 * Structural presentation modes for the persistent launcher dock.
 */
enum class DockStylePreset(val displayName: String) {
    EDGE_SHELF("Edge Shelf"),
    FLOATING_DOCK("Floating Bar"),
    MINIMAL_TRANSPARENT("Borderless"),
    TOP_ACCENT_BAR("Line Shelf")
}

/**
 * Background fill styles for the dock container.
 */
enum class DockBackgroundPreset(val displayName: String) {
    THEME_DEFAULT("Theme"),
    CLEAR("Ghost"),
    DARK_MATTE("Obsidian"),
    ACCENT_TINT("Accent")
}

/**
 * Corner rounding presets for floating/shelf dock styles.
 */
enum class DockCornerPreset(val displayName: String) {
    SHARP("Crisp"),
    SOFT("Soft"),
    PILL("Pill")
}
