package com.susobhandash.boringlauncher.ui.folders

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.ui.graphics.vector.ImageVector

data class FolderGlyph(
    val key: String,
    val label: String,
    val icon: ImageVector
)

/**
 * Curated minimalist vector glyphs available for folder covers.
 */
object FolderGlyphs {
    val all: List<FolderGlyph> = listOf(
        FolderGlyph("FOLDER", "Folder", Icons.Outlined.Folder),
        FolderGlyph("APPS", "Grid", Icons.Outlined.Apps),
        FolderGlyph("WORK", "Work", Icons.Outlined.WorkOutline),
        FolderGlyph("STAR", "Star", Icons.Outlined.StarOutline),
        FolderGlyph("HOME", "Home", Icons.Outlined.Home),
        FolderGlyph("BOLT", "Quick", Icons.Outlined.Bolt),
        FolderGlyph("MUSIC", "Audio", Icons.Outlined.MusicNote),
        FolderGlyph("PHOTO", "Media", Icons.Outlined.PhotoLibrary),
        FolderGlyph("TERMINAL", "Dev", Icons.Outlined.Terminal),
        FolderGlyph("BOOKMARK", "Read", Icons.Outlined.BookmarkBorder),
        FolderGlyph("HEART", "Social", Icons.Outlined.FavoriteBorder),
        FolderGlyph("GAME", "Games", Icons.Outlined.SportsEsports)
    )

    fun resolve(key: String?): FolderGlyph {
        return all.firstOrNull { it.key == key } ?: all.first()
    }
}
