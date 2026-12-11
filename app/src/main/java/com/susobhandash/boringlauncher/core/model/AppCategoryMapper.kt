package com.susobhandash.boringlauncher.core.model

import android.content.pm.ApplicationInfo
import java.text.Normalizer

data class SeedCategorySpec(
    val systemKey: String,
    val displayName: String,
    val sortOrder: Int
)

data class LetterSection(
    val letter: Char,
    val apps: List<InstalledApp>
)

enum class DrawerViewMode {
    ALPHABETICAL,
    CATEGORIES,
    FOLDERS
}

enum class DrawerFolderPreviewGrid(val gridSize: Int, val displayName: String) {
    GRID_2X2(2, "2×2"),
    GRID_3X3(3, "3×3")
}

/**
 * Maps Android [ApplicationInfo.category] values to concise, intuitive drawer categories
 * and groups apps cleanly into A–Z letter sections.
 */
object AppCategoryMapper {

    val orderedSeedCategories: List<SeedCategorySpec> = listOf(
        SeedCategorySpec("PRODUCTIVITY", "Productivity", 0),
        SeedCategorySpec("SOCIAL", "Social", 1),
        SeedCategorySpec("MEDIA", "Media", 2),
        SeedCategorySpec("MAPS", "Maps", 3),
        SeedCategorySpec("NEWS", "News", 4),
        SeedCategorySpec("GAMES", "Games", 5),
        SeedCategorySpec("UTILITIES", "Utilities", 6)
    )

    fun seedSpecForAndroidCategory(category: Int): SeedCategorySpec = when (category) {
        ApplicationInfo.CATEGORY_PRODUCTIVITY -> orderedSeedCategories[0]
        ApplicationInfo.CATEGORY_SOCIAL -> orderedSeedCategories[1]
        ApplicationInfo.CATEGORY_AUDIO,
        ApplicationInfo.CATEGORY_VIDEO,
        ApplicationInfo.CATEGORY_IMAGE -> orderedSeedCategories[2]
        ApplicationInfo.CATEGORY_MAPS -> orderedSeedCategories[3]
        ApplicationInfo.CATEGORY_NEWS -> orderedSeedCategories[4]
        ApplicationInfo.CATEGORY_GAME -> orderedSeedCategories[5]
        else -> orderedSeedCategories[6]
    }

    fun letterBucketFor(label: String): Char {
        val trimmed = label.trim()
        if (trimmed.isEmpty()) return '#'
        val normalized = Normalizer.normalize(trimmed.substring(0, 1), Normalizer.Form.NFD)
        val firstAscii = normalized.firstOrNull { it in 'A'..'Z' || it in 'a'..'z' }
        return firstAscii?.uppercaseChar() ?: '#'
    }

    fun groupAlphabetically(apps: List<InstalledApp>): List<LetterSection> {
        if (apps.isEmpty()) return emptyList()
        val sorted = apps.sortedWith(
            compareBy<InstalledApp> {
                val bucket = letterBucketFor(it.label)
                if (bucket == '#') 1 else 0
            }.thenBy { letterBucketFor(it.label) }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.label }
        )

        return sorted
            .groupBy { letterBucketFor(it.label) }
            .map { (letter, sectionApps) -> LetterSection(letter, sectionApps) }
    }
}
