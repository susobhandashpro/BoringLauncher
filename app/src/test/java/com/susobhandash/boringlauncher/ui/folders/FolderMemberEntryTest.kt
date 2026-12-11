package com.susobhandash.boringlauncher.ui.folders

import com.susobhandash.boringlauncher.core.model.FolderShapePreset
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.data.db.FolderCoverStyle
import com.susobhandash.boringlauncher.data.db.FolderItemEntity
import com.susobhandash.boringlauncher.data.db.PlacementItemType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderMemberEntryTest {

    @Test
    fun resolveFolderMemberEntries_keepsMixedAppsAndPinnedShortcutsInOrder() {
        val browserApp = InstalledApp(
            appKey = "0:org.mozilla.firefox/Main",
            packageName = "org.mozilla.firefox",
            activityName = "Main",
            userSerial = 0L,
            label = "Firefox",
            systemCategory = 0,
            isSystemApp = false
        )
        val items = listOf(
            FolderItemEntity(
                id = 1L,
                folderId = 7L,
                packageName = "org.mozilla.firefox",
                activityName = "Main",
                userSerial = 0L,
                sortOrder = 0,
                itemType = PlacementItemType.APP.name
            ),
            FolderItemEntity(
                id = 2L,
                folderId = 7L,
                packageName = "org.mozilla.firefox",
                activityName = "shortcut-123",
                userSerial = 0L,
                sortOrder = 1,
                itemType = PlacementItemType.SHORTCUT.name,
                customLabel = "Hacker News"
            ),
            FolderItemEntity(
                id = 3L,
                folderId = 7L,
                packageName = "com.missing.app",
                activityName = "Main",
                userSerial = 0L,
                sortOrder = 2,
                itemType = PlacementItemType.APP.name
            )
        )

        val entries = resolveFolderMemberEntries(
            folderItems = items,
            appsByKey = mapOf(browserApp.appKey to browserApp)
        )

        assertEquals(2, entries.size)
        assertTrue(entries[0] is FolderMemberEntry.App)
        assertTrue(entries[1] is FolderMemberEntry.Shortcut)
        assertEquals("Hacker News", (entries[1] as FolderMemberEntry.Shortcut).label)
    }

    @Test
    fun folderShapePresetsAndRotaryCoverStyle_includeAndroidShapesAndRotaryDial() {
        val shapes = FolderShapePreset.entries.toSet()
        assertTrue(FolderShapePreset.TEARDROP in shapes)
        assertTrue(FolderShapePreset.PEBBLE in shapes)
        assertTrue(FolderShapePreset.CLOVER in shapes)
        assertTrue(FolderShapePreset.ARCH in shapes)
        assertTrue(FolderShapePreset.FLOWER in shapes)
        assertTrue(FolderShapePreset.HEXAGON in shapes)
        assertTrue(FolderCoverStyle.ROTARY_DIAL in FolderCoverStyle.entries)
    }
}
