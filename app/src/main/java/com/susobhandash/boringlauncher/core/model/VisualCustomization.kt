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
    SANS_CLEAN("Clean Sans"),
    SERIF_EDITORIAL("Serif"),
    MONOSPACE_TECH("Mono"),
    CUSTOM("Custom Font")
}
