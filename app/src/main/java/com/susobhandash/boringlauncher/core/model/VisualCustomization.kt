package com.susobhandash.boringlauncher.core.model

/**
 * Selectable mask shapes for app icons across Home, Dock, Folders, and Drawer.
 */
enum class IconShapePreset(val displayName: String) {
    DEFAULT("Default"),
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    ROUNDED_SQUARE("Rounded"),
    TEARDROP("Teardrop"),
    PEBBLE("Pebble")
}

/**
 * Curated typography presets plus optional user-imported TTF/OTF font file.
 */
enum class FontFamilyPreset(val displayName: String) {
    SYSTEM("Default"),
    MONTSERRAT("Montserrat"),
    POPPINS("Poppins"),
    DOT_MATRIX("NDot Matrix"),
    SPACE_GROTESK("Space Grotesk"),
    SPACE_MONO("Space Mono"),
    SANS_CLEAN("Clean Sans"),
    SERIF_EDITORIAL("Serif"),
    MONOSPACE_TECH("Mono"),
    CUSTOM("Custom Font")
}

/**
 * Curated high-luminance Neon primary colours; secondary, tertiary, and OLED obsidian
 * surfaces are derived mathematically from the chosen primary.
 */
enum class NeonAccentPreset(val displayName: String, val primaryArgb: Long) {
    ELECTRIC_CYAN("Cyber Cyan", 0xFF00E5FF),
    PLASMA_MAGENTA("Neon Pink", 0xFFFF2E93),
    ACID_LIME("Volt Lime", 0xFFA6FF00),
    SOLAR_AMBER("Amber Pulse", 0xFFFFB300),
    ULTRAVIOLET("Ultraviolet", 0xFFB366FF),
    CRIMSON_RED("Laser Red", 0xFFFF3B5C)
}
