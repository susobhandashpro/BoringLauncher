package com.susobhandash.boringlauncher.core.model

/**
 * Form factor & tablet orientation profile used to keep phone, tablet portrait, and tablet landscape layouts independent.
 */
enum class DeviceFormFactor {
    PHONE,
    TABLET,
    TABLET_LANDSCAPE;

    val isTablet: Boolean
        get() = this == TABLET || this == TABLET_LANDSCAPE

    val isLandscape: Boolean
        get() = this == TABLET_LANDSCAPE

    val displayName: String
        get() = when (this) {
            PHONE -> "Phone"
            TABLET -> "Tablet Portrait"
            TABLET_LANDSCAPE -> "Tablet Landscape"
        }
}

/**
 * Visual surface preset applied across launcher overlays, dock, folders, and built-in widgets.
 */
enum class SurfaceStyle(val displayName: String, val description: String) {
    MINIMALIST("Minimalist", "Clean matte contrast with restrained accents"),
    MATERIAL("Material", "Flat tonal Material 3 surfaces with crisp dynamic colour"),
    FLUID_EXPRESSIVE("Fluid Expressive", "Lively M3 Expressive motion, shape morphing & glowing accents"),
    FROSTED("Frosted", "Smoky translucent glass with live backdrop blur & specular rims"),
    NEON("Neon", "Deep OLED obsidian glass with luminous neon borders & derived accents"),
    NOTHING("Nothing", "Monochrome industrial precision, dot-matrix texture & red accent")
}

/**
 * Grid and dock capacity specification for a device profile.
 */
data class GridSpec(
    val columns: Int,
    val rows: Int,
    val dockCapacity: Int,
    val pageCount: Int = DEFAULT_PAGE_COUNT
) {
    init {
        require(columns in MIN_GRID_COLUMNS..MAX_GRID_COLUMNS) {
            "Grid columns must be between $MIN_GRID_COLUMNS and $MAX_GRID_COLUMNS"
        }
        require(rows in MIN_GRID_ROWS..MAX_TABLET_ROWS) {
            "Grid rows must be between $MIN_GRID_ROWS and $MAX_TABLET_ROWS"
        }
        require(dockCapacity in 1..MAX_TABLET_DOCK) { "Dock capacity out of range" }
        require(pageCount >= 1) { "At least one home page is required" }
    }

    companion object {
        const val MIN_GRID_COLUMNS = 3
        const val MAX_GRID_COLUMNS = 10
        const val MIN_GRID_ROWS = 3
        const val MAX_PHONE_ROWS = 12
        const val MAX_TABLET_ROWS = 14
        const val DEFAULT_PAGE_COUNT = 2
        const val PHONE_DOCK_CAPACITY = 5
        const val TABLET_DOCK_CAPACITY = 8
        const val MAX_PHONE_DOCK = 8
        const val MAX_TABLET_DOCK = 11
    }
}

/**
 * Resolves defaults and adaptive dimensions for phones vs. tablets.
 */
object DeviceProfileDefaults {
    private const val TABLET_SMALLEST_WIDTH_DP = 600

    val defaultPhoneGrid = GridSpec(
        columns = 4,
        rows = 5,
        dockCapacity = GridSpec.PHONE_DOCK_CAPACITY
    )

    val defaultTabletGrid = GridSpec(
        columns = 6,
        rows = 5,
        dockCapacity = GridSpec.TABLET_DOCK_CAPACITY
    )

    val defaultTabletLandscapeGrid = GridSpec(
        columns = 7,
        rows = 5,
        dockCapacity = GridSpec.TABLET_DOCK_CAPACITY
    )

    fun resolveFormFactor(smallestScreenWidthDp: Int): DeviceFormFactor {
        return if (smallestScreenWidthDp >= TABLET_SMALLEST_WIDTH_DP) {
            DeviceFormFactor.TABLET
        } else {
            DeviceFormFactor.PHONE
        }
    }

    fun resolveLayoutProfile(
        smallestScreenWidthDp: Int,
        isLandscape: Boolean
    ): DeviceFormFactor {
        return if (smallestScreenWidthDp >= TABLET_SMALLEST_WIDTH_DP) {
            if (isLandscape) DeviceFormFactor.TABLET_LANDSCAPE else DeviceFormFactor.TABLET
        } else {
            DeviceFormFactor.PHONE
        }
    }

    fun maxRowsFor(formFactor: DeviceFormFactor): Int = when (formFactor) {
        DeviceFormFactor.PHONE -> GridSpec.MAX_PHONE_ROWS
        DeviceFormFactor.TABLET,
        DeviceFormFactor.TABLET_LANDSCAPE -> GridSpec.MAX_TABLET_ROWS
    }

    fun maxColumnsFor(formFactor: DeviceFormFactor): Int = when (formFactor) {
        DeviceFormFactor.PHONE -> 8
        DeviceFormFactor.TABLET,
        DeviceFormFactor.TABLET_LANDSCAPE -> GridSpec.MAX_GRID_COLUMNS
    }

    fun defaultGridFor(formFactor: DeviceFormFactor): GridSpec = when (formFactor) {
        DeviceFormFactor.PHONE -> defaultPhoneGrid
        DeviceFormFactor.TABLET -> defaultTabletGrid
        DeviceFormFactor.TABLET_LANDSCAPE -> defaultTabletLandscapeGrid
    }

    fun maxDockFor(formFactor: DeviceFormFactor): Int = when (formFactor) {
        DeviceFormFactor.PHONE -> GridSpec.MAX_PHONE_DOCK
        DeviceFormFactor.TABLET,
        DeviceFormFactor.TABLET_LANDSCAPE -> GridSpec.MAX_TABLET_DOCK
    }
}
