package com.susobhandash.boringlauncher.core.model

import android.content.pm.ApplicationInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class AppCategoryMapperTest {

    @Test
    fun seedSpecForAndroidCategory_mapsKnownCategories() {
        assertEquals("Games", AppCategoryMapper.seedSpecForAndroidCategory(ApplicationInfo.CATEGORY_GAME).displayName)
        assertEquals("Media", AppCategoryMapper.seedSpecForAndroidCategory(ApplicationInfo.CATEGORY_AUDIO).displayName)
        assertEquals("Media", AppCategoryMapper.seedSpecForAndroidCategory(ApplicationInfo.CATEGORY_VIDEO).displayName)
        assertEquals("Social", AppCategoryMapper.seedSpecForAndroidCategory(ApplicationInfo.CATEGORY_SOCIAL).displayName)
        assertEquals("Productivity", AppCategoryMapper.seedSpecForAndroidCategory(ApplicationInfo.CATEGORY_PRODUCTIVITY).displayName)
        assertEquals("Utilities", AppCategoryMapper.seedSpecForAndroidCategory(ApplicationInfo.CATEGORY_UNDEFINED).displayName)
    }

    @Test
    fun groupAlphabetically_groupsLettersAZAndNonAlphaAtEnd() {
        val apps = listOf(
            sampleApp("1", "1Password"),
            sampleApp("2", "calendar"),
            sampleApp("3", "Browser"),
            sampleApp("4", "Camera")
        )

        val sections = AppCategoryMapper.groupAlphabetically(apps)
        assertEquals(listOf('B', 'C', '#'), sections.map { it.letter })
        assertEquals(listOf("calendar", "Camera"), sections[1].apps.map { it.label })
        assertEquals(listOf("1Password"), sections[2].apps.map { it.label })
    }

    private fun sampleApp(id: String, label: String) = InstalledApp(
        appKey = "0:pkg.$id/Act",
        packageName = "pkg.$id",
        activityName = "Act",
        userSerial = 0L,
        label = label,
        systemCategory = ApplicationInfo.CATEGORY_UNDEFINED,
        isSystemApp = false
    )
}
