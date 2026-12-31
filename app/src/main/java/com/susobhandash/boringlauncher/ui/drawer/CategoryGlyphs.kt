package com.susobhandash.boringlauncher.ui.drawer

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsBike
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
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.SportsBasketball
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ShoppingCart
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
        CategoryGlyphOption("bolt", "Quick", Icons.Outlined.Bolt),
        CategoryGlyphOption("calendar", "Calendar", Icons.Outlined.CalendarMonth),
        CategoryGlyphOption("clock", "Time", Icons.Outlined.Schedule),
        CategoryGlyphOption("cloud", "Cloud", Icons.Outlined.Cloud),
        CategoryGlyphOption("ai", "AI & Assistants", Icons.Outlined.SmartToy),
        CategoryGlyphOption("sparkles", "Creative AI", Icons.Outlined.AutoAwesome),
        CategoryGlyphOption("code", "Development", Icons.Outlined.Code),
        CategoryGlyphOption("terminal", "Terminal", Icons.Outlined.Terminal),
        CategoryGlyphOption("security", "Security", Icons.Outlined.Security),
        CategoryGlyphOption("key", "Passwords", Icons.Outlined.Key),
        CategoryGlyphOption("wifi", "Network", Icons.Outlined.Wifi),
        CategoryGlyphOption("bluetooth", "Bluetooth", Icons.Outlined.Bluetooth),
        CategoryGlyphOption("home", "Home", Icons.Outlined.Home),
        CategoryGlyphOption("family", "Family", Icons.Outlined.FamilyRestroom),
        CategoryGlyphOption("pets", "Pets", Icons.Outlined.Pets),
        CategoryGlyphOption("food", "Food", Icons.Outlined.Restaurant),
        CategoryGlyphOption("coffee", "Coffee", Icons.Outlined.LocalCafe),
        CategoryGlyphOption("fitness", "Fitness", Icons.Outlined.FitnessCenter),
        CategoryGlyphOption("cycling", "Cycling", Icons.AutoMirrored.Outlined.DirectionsBike),
        CategoryGlyphOption("train", "Transport", Icons.Outlined.Train),
        CategoryGlyphOption("location", "Navigation", Icons.Outlined.Map),
        CategoryGlyphOption("medical", "Medical", Icons.Outlined.LocalHospital),
        CategoryGlyphOption("bank", "Banking", Icons.Outlined.AccountBalance),
        CategoryGlyphOption("card", "Cards", Icons.Outlined.CreditCard),
        CategoryGlyphOption("movies", "Movies", Icons.Outlined.Movie),
        CategoryGlyphOption("art", "Art & Design", Icons.Outlined.Palette),
        CategoryGlyphOption("sport", "Sports", Icons.Outlined.SportsBasketball),
        CategoryGlyphOption("science", "Science", Icons.Outlined.Science),
        CategoryGlyphOption("saved", "Bookmarks", Icons.Outlined.Bookmark),
        CategoryGlyphOption("star", "Favourites", Icons.Outlined.Star),
        CategoryGlyphOption("folder", "Files", Icons.Outlined.Folder),
        CategoryGlyphOption("settings", "Settings", Icons.Outlined.Tune),
        CategoryGlyphOption("cart", "Shopping", Icons.Outlined.ShoppingCart)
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
