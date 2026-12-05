package com.susobhandash.boringlauncher.core.model

/**
 * Form factor classification used to keep phone and tablet layouts independent.
 */
enum class DeviceFormFactor {
    PHONE,
    TABLET
}

/**
 * Visual surface preset applied across launcher overlays, dock, folders, and built-in widgets.
 */
enum class SurfaceStyle(val displayName: String, val description: String) {
    MINIMALIST("Minimalist", "Clean matte contrast with restrained accents"),
    MATERIAL("Material", "Flat tonal Material 3 surfaces with crisp dynamic colour"),
    FLUID_EXPRESSIVE("Fluid Expressive", "Lively M3 Expressive motion, shape morphing & glowing accents"),
    FROSTED("Frosted", "Smoky translucent glass with live backdrop blur & specular rims"),
    NEON("Neon", "Deep OLED obsidian glass with luminous neon borders & derived accents")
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
        require(columns in 3..10) { "Grid columns must be between 3 and 10" }
        require(rows in 3..10) { "Grid rows must be between 3 and 10" }
        require(dockCapacity in 1..MAX_TABLET_DOCK) { "Dock capacity out of range" }
        require(pageCount >= 1) { "At least one home page is required" }
    }

    companion object {
        const val DEFAULT_PAGE_COUNT = 2
        const val PHONE_DOCK_CAPACITY = 5
        const val TABLET_DOCK_CAPACITY = 8
        const val MAX_TABLET_DOCK = 8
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

    fun resolveFormFactor(smallestScreenWidthDp: Int): DeviceFormFactor {
        return if (smallestScreenWidthDp >= TABLET_SMALLEST_WIDTH_DP) {
            DeviceFormFactor.TABLET
        } else {
            DeviceFormFactor.PHONE
        }
    }

    fun defaultGridFor(formFactor: DeviceFormFactor): GridSpec = when (formFactor) {
        DeviceFormFactor.PHONE -> defaultPhoneGrid
        DeviceFormFactor.TABLET -> defaultTabletGrid
    }
}
