package com.susobhandash.boringlauncher.ui.drawer

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.ui.graphics.vector.ImageVector

data class CategoryGlyphOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

/**
 * Curated minimalist monochrome vector glyphs for drawer categories (non-app-icon geometry).
 */
object CategoryGlyphs {
    val options: List<CategoryGlyphOption> = listOf(
        CategoryGlyphOption("apps", "Apps", Icons.Outlined.Apps),
        CategoryGlyphOption("chat", "Social", Icons.Outlined.Forum),
        CategoryGlyphOption("games", "Games", Icons.Outlined.SportsEsports),
        CategoryGlyphOption("work", "Work", Icons.Outlined.WorkOutline),
        CategoryGlyphOption("music", "Audio", Icons.Outlined.Headphones),
        CategoryGlyphOption("camera", "Media", Icons.Outlined.PhotoCamera),
        CategoryGlyphOption("tools", "Tools", Icons.Outlined.Build),
        CategoryGlyphOption("globe", "Web", Icons.Outlined.Public),
        CategoryGlyphOption("wallet", "Finance", Icons.Outlined.Payments),
        CategoryGlyphOption("shop", "Shop", Icons.Outlined.ShoppingBag),
        CategoryGlyphOption("book", "Read", Icons.AutoMirrored.Outlined.MenuBook),
        CategoryGlyphOption("learn", "Learn", Icons.Outlined.School),
        CategoryGlyphOption("travel", "Travel", Icons.Outlined.Flight),
        CategoryGlyphOption("maps", "Maps", Icons.Outlined.DirectionsCar),
        CategoryGlyphOption("health", "Health", Icons.Outlined.FavoriteBorder),
        CategoryGlyphOption("bolt", "Quick", Icons.Outlined.Bolt)
    )

    private val byKey: Map<String, ImageVector> = options.associate { it.key to it.icon }

    fun resolve(iconKey: String?, systemKey: String? = null, name: String = ""): ImageVector {
        iconKey?.let { byKey[it] }?.let { return it }
        val hint = "${systemKey.orEmpty()} $name".lowercase()
        return when {
            hint.contains("social") || hint.contains("comm") || hint.contains("chat") -> Icons.Outlined.Forum
            hint.contains("game") -> Icons.Outlined.SportsEsports
            hint.contains("prod") || hint.contains("work") || hint.contains("office") -> Icons.Outlined.WorkOutline
            hint.contains("audio") || hint.contains("music") -> Icons.Outlined.Headphones
            hint.contains("video") || hint.contains("photo") || hint.contains("media") || hint.contains("camera") -> Icons.Outlined.PhotoCamera
            hint.contains("news") || hint.contains("read") || hint.contains("book") -> Icons.AutoMirrored.Outlined.MenuBook
            hint.contains("map") || hint.contains("nav") -> Icons.Outlined.DirectionsCar
            hint.contains("travel") -> Icons.Outlined.Flight
            hint.contains("fin") || hint.contains("bank") || hint.contains("pay") -> Icons.Outlined.Payments
            hint.contains("shop") -> Icons.Outlined.ShoppingBag
            hint.contains("health") || hint.contains("fit") -> Icons.Outlined.FavoriteBorder
            hint.contains("util") || hint.contains("tool") -> Icons.Outlined.Build
            else -> Icons.Outlined.Apps
        }
    }
}
