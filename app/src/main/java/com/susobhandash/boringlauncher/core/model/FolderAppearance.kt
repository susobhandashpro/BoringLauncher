package com.susobhandash.boringlauncher.core.model

/**
 * Per-folder container shapes supported on the home grid and dock.
 */
enum class FolderShapePreset(val displayName: String) {
    ROUNDED("Rounded"),
    SQUIRCLE("Squircle"),
    CIRCLE("Circle"),
    PILL("Soft Pill"),
    TEARDROP("Teardrop"),
    PEBBLE("Pebble"),
    CLOVER("Clover"),
    ARCH("Arch"),
    FLOWER("Scallop"),
    HEXAGON("Hexagon"),
    CUT_CORNER("Chamfer"),
    SHARP("Crisp")
}

/**
 * Per-folder background fill styles supported independently of the global surface preset.
 */
enum class FolderBackgroundPreset(val displayName: String) {
    THEME_DEFAULT("Theme"),
    TRANSPARENT("Transparent"),
    OUTLINE("Outline"),
    DARK_MATTE("Obsidian"),
    LIGHT_MATTE("Alabaster"),
    ACCENT_TINT("Accent"),
    CUSTOM_COLOR("Custom")
}

data class FolderColorSwatch(
    val name: String,
    val argb: Long
)

object FolderColorSwatches {
    val all: List<FolderColorSwatch> = listOf(
        FolderColorSwatch("Slate", 0xD9272C36L),
        FolderColorSwatch("Indigo", 0xD92C3359L),
        FolderColorSwatch("Teal", 0xD91D3D3FL),
        FolderColorSwatch("Sage", 0xD9293D30L),
        FolderColorSwatch("Amber", 0xD94A3820L),
        FolderColorSwatch("Terracotta", 0xD94F2D24L),
        FolderColorSwatch("Rose", 0xD94A2838L),
        FolderColorSwatch("Sand", 0xD9EAE2D6L)
    )
}
