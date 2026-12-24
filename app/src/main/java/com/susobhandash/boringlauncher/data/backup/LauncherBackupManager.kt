package com.susobhandash.boringlauncher.data.backup

import android.content.Context
import android.net.Uri
import com.susobhandash.boringlauncher.BuildConfig
import com.susobhandash.boringlauncher.core.model.AppTimeLimitCodec
import com.susobhandash.boringlauncher.core.model.AppTimeLimitRule
import com.susobhandash.boringlauncher.core.model.AutoMinimalRule
import com.susobhandash.boringlauncher.core.model.DeviceProfileDefaults
import com.susobhandash.boringlauncher.core.model.DockBackgroundPreset
import com.susobhandash.boringlauncher.core.model.DockCornerPreset
import com.susobhandash.boringlauncher.core.model.DockStylePreset
import com.susobhandash.boringlauncher.core.model.DrawerFolderPreviewGrid
import com.susobhandash.boringlauncher.core.model.DrawerViewMode
import com.susobhandash.boringlauncher.core.model.FocusSessionState
import com.susobhandash.boringlauncher.core.model.FontFamilyPreset
import com.susobhandash.boringlauncher.core.model.GridSpec
import com.susobhandash.boringlauncher.core.model.IconShapePreset
import com.susobhandash.boringlauncher.core.model.LauncherMode
import com.susobhandash.boringlauncher.core.model.MinimalAppearance
import com.susobhandash.boringlauncher.core.model.DailyChecklistItem
import com.susobhandash.boringlauncher.core.model.MinimalChecklistCodec
import com.susobhandash.boringlauncher.ui.widgets.ShelfChecklistCodec
import com.susobhandash.boringlauncher.core.model.MinimalDestination
import com.susobhandash.boringlauncher.core.model.MinimalPreferences
import com.susobhandash.boringlauncher.core.model.NeonAccentPreset
import com.susobhandash.boringlauncher.core.model.StopwatchState
import com.susobhandash.boringlauncher.core.model.SurfaceStyle
import com.susobhandash.boringlauncher.core.model.VolumeStreamTarget
import com.susobhandash.boringlauncher.core.model.WallpaperScheduleMode
import com.susobhandash.boringlauncher.core.model.WallpaperSourceMode
import com.susobhandash.boringlauncher.core.model.WallpaperTarget
import com.susobhandash.boringlauncher.data.apps.InstalledAppsRepository
import com.susobhandash.boringlauncher.data.db.AppCategoryEntity
import com.susobhandash.boringlauncher.data.db.AppOverrideEntity
import com.susobhandash.boringlauncher.data.db.FolderCoverStyle
import com.susobhandash.boringlauncher.data.db.FolderEntity
import com.susobhandash.boringlauncher.data.db.FolderItemEntity
import com.susobhandash.boringlauncher.data.db.HomePlacementEntity
import com.susobhandash.boringlauncher.data.db.LauncherDao
import com.susobhandash.boringlauncher.data.db.PlacementItemType
import com.susobhandash.boringlauncher.data.db.ScribbleNoteEntity
import com.susobhandash.boringlauncher.data.db.WidgetStackItemEntity
import com.susobhandash.boringlauncher.data.preferences.CustomFontStorage
import com.susobhandash.boringlauncher.data.preferences.LauncherPreferences
import com.susobhandash.boringlauncher.data.preferences.LauncherPreferencesRepository
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class BackupExportReport(
    val placementCount: Int,
    val folderCount: Int,
    val categoryCount: Int,
    val overrideCount: Int,
    val scribbleCount: Int,
    val includesCustomFont: Boolean
)

data class BackupImportReport(
    val placementCount: Int,
    val folderCount: Int,
    val categoryCount: Int,
    val overrideCount: Int,
    val scribbleCount: Int,
    val customFontRestored: Boolean,
    val skippedAppWidgets: Int,
    val skippedMissingApps: Int,
    val restoredMode: LauncherMode
)

/**
 * Full portable JSON backup and restore manager covering settings, Minimal Mode setup,
 * phone/tablet workspace placements, folders, categories, app overrides, scribble notes,
 * and optional imported custom font data.
 */
class LauncherBackupManager(
    private val context: Context,
    private val preferencesRepository: LauncherPreferencesRepository,
    private val dao: LauncherDao,
    private val appsRepository: InstalledAppsRepository
) {

    suspend fun exportToUri(uri: Uri): Result<BackupExportReport> = withContext(Dispatchers.IO) {
        runCatching {
            val (json, report) = createBackupPayload()
            context.contentResolver.openOutputStream(uri, "wt")?.use { output ->
                OutputStreamWriter(output, Charsets.UTF_8).use { writer ->
                    writer.write(json)
                    writer.flush()
                }
            } ?: error("Unable to open backup destination for writing")
            report
        }
    }

    suspend fun importFromUri(uri: Uri): Result<BackupImportReport> = withContext(Dispatchers.IO) {
        runCatching {
            val rawJson = context.contentResolver.openInputStream(uri)?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
            } ?: error("Unable to open selected backup file")
            restoreBackupJson(rawJson)
        }
    }

    suspend fun createBackupPayload(): Pair<String, BackupExportReport> = withContext(Dispatchers.IO) {
        val prefs = preferencesRepository.preferences.first()
        val categories = dao.getCategories()
        val overrides = dao.getAllOverrides()
        val folders = dao.getAllFolders()
        val folderItems = dao.getAllFolderItems()
        val placements = dao.getAllPlacements()
        val scribbles = dao.getAllScribbleNotes()
        val widgetStackItems = dao.getAllWidgetStackItems()
        val fontBase64 = CustomFontStorage.exportFontBase64(context)

        val root = JSONObject().apply {
            put("format", BACKUP_FORMAT)
            put("schemaVersion", SCHEMA_VERSION)
            put("exportedAtEpochMs", System.currentTimeMillis())
            put("appVersionCode", BuildConfig.VERSION_CODE)
            put("appVersionName", BuildConfig.VERSION_NAME)
            put("preferences", encodePreferences(prefs))
            if (!fontBase64.isNullOrBlank()) {
                put("customFontBase64", fontBase64)
            }
            put("categories", JSONArray().apply {
                categories.forEach { cat ->
                    put(
                        JSONObject().apply {
                            put("id", cat.id)
                            put("name", cat.name)
                            putNullableString("systemKey", cat.systemKey)
                            put("sortOrder", cat.sortOrder)
                            putNullableString("iconKey", cat.iconKey)
                        }
                    )
                }
            })
            put("overrides", JSONArray().apply {
                overrides.forEach { ov ->
                    put(
                        JSONObject().apply {
                            put("appKey", ov.appKey)
                            putNullableLong("categoryId", ov.categoryId)
                            put("isHidden", ov.isHidden)
                            putNullableString("customIconPack", ov.customIconPack)
                            putNullableString("customIconDrawable", ov.customIconDrawable)
                            putNullableString("customLabel", ov.customLabel)
                        }
                    )
                }
            })
            put("folders", JSONArray().apply {
                folders.forEach { folder ->
                    put(
                        JSONObject().apply {
                            put("id", folder.id)
                            put("title", folder.title)
                            put("coverStyle", folder.coverStyle)
                            putNullableString("glyphKey", folder.glyphKey)
                            putNullableString("customCoverAppKey", folder.customCoverAppKey)
                            put("popupColumns", folder.popupColumns)
                            put("popupRows", folder.popupRows)
                            put("folderShape", folder.folderShape)
                            put("backgroundStyle", folder.backgroundStyle)
                            putNullableLong("customBgColorArgb", folder.customBgColorArgb)
                        }
                    )
                }
            })
            put("folderItems", JSONArray().apply {
                folderItems.forEach { item ->
                    put(
                        JSONObject().apply {
                            put("id", item.id)
                            put("folderId", item.folderId)
                            put("packageName", item.packageName)
                            put("activityName", item.activityName)
                            put("userSerial", item.userSerial)
                            put("sortOrder", item.sortOrder)
                            put("itemType", item.itemType)
                            putNullableString("customLabel", item.customLabel)
                        }
                    )
                }
            })
            put("placements", JSONArray().apply {
                placements.forEach { p ->
                    put(
                        JSONObject().apply {
                            put("id", p.id)
                            put("formFactor", p.formFactor)
                            put("container", p.container)
                            put("pageIndex", p.pageIndex)
                            put("column", p.column)
                            put("row", p.row)
                            put("dockSlot", p.dockSlot)
                            put("packageName", p.packageName)
                            put("activityName", p.activityName)
                            put("userSerial", p.userSerial)
                            putNullableString("customLabel", p.customLabel)
                            put("itemType", p.itemType)
                            putNullableLong("folderId", p.folderId)
                            put("spanCols", p.spanCols)
                            put("spanRows", p.spanRows)
                            put("appWidgetId", p.appWidgetId)
                            putNullableString("builtinWidgetType", p.builtinWidgetType)
                            putNullableString("widgetConfigJson", p.widgetConfigJson)
                        }
                    )
                }
            })
            put("scribbleNotes", JSONArray().apply {
                scribbles.forEach { note ->
                    put(
                        JSONObject().apply {
                            put("placementId", note.placementId)
                            put("content", note.content)
                            put("updatedAtEpochMs", note.updatedAtEpochMs)
                        }
                    )
                }
            })
            put("widgetStackItems", JSONArray().apply {
                widgetStackItems.forEach { item ->
                    put(
                        JSONObject().apply {
                            put("id", item.id)
                            put("stackPlacementId", item.stackPlacementId)
                            put("sortOrder", item.sortOrder)
                            put("itemType", item.itemType)
                            put("packageName", item.packageName)
                            put("activityName", item.activityName)
                            put("appWidgetId", item.appWidgetId)
                            putNullableString("builtinWidgetType", item.builtinWidgetType)
                            putNullableString("widgetConfigJson", item.widgetConfigJson)
                        }
                    )
                }
            })
        }

        val report = BackupExportReport(
            placementCount = placements.size,
            folderCount = folders.size,
            categoryCount = categories.size,
            overrideCount = overrides.size,
            scribbleCount = scribbles.size,
            includesCustomFont = !fontBase64.isNullOrBlank()
        )
        root.toString(2) to report
    }

    suspend fun restoreBackupJson(rawJson: String): BackupImportReport = withContext(Dispatchers.IO) {
        val trimmed = rawJson.trim()
        require(trimmed.startsWith("{")) { "Selected file is not a valid JSON backup" }
        val root = JSONObject(trimmed)

        val format = root.optStringOrNull("format")
        require(format == BACKUP_FORMAT) { "Unsupported backup file format" }
        val schemaVersion = root.optInt("schemaVersion", -1)
        require(schemaVersion in 1..SCHEMA_VERSION) { "Unsupported backup version: $schemaVersion" }

        if (appsRepository.apps.value.isEmpty()) {
            runCatching { appsRepository.refreshApps() }
        }
        val installedAppKeys = appsRepository.apps.value.map { it.appKey }.toSet()

        val categories = parseCategories(root.optJSONArray("categories"))
        val overrides = parseOverrides(root.optJSONArray("overrides"))
        val folders = parseFolders(root.optJSONArray("folders"))

        var skippedAppWidgets = 0
        var skippedMissingApps = 0

        val parsedFolderItems = parseFolderItems(root.optJSONArray("folderItems"))
        val filteredFolderItems = if (installedAppKeys.isEmpty()) {
            parsedFolderItems
        } else {
            parsedFolderItems.filter { item ->
                if (item.itemType == PlacementItemType.SHORTCUT.name) {
                    true
                } else {
                    val key = "${item.userSerial}:${item.packageName}/${item.activityName}"
                    val installed = key in installedAppKeys
                    if (!installed) skippedMissingApps++
                    installed
                }
            }
        }

        val parsedPlacements = parsePlacements(root.optJSONArray("placements"))
        val filteredPlacements = buildList {
            for (placement in parsedPlacements) {
                if (placement.itemType == PlacementItemType.APP_WIDGET.name) {
                    skippedAppWidgets++
                    continue
                }
                if (placement.itemType == PlacementItemType.APP.name && installedAppKeys.isNotEmpty()) {
                    val key = "${placement.userSerial}:${placement.packageName}/${placement.activityName}"
                    if (key !in installedAppKeys) {
                        skippedMissingApps++
                        continue
                    }
                }
                add(placement)
            }
        }

        val scribbleNotes = parseScribbleNotes(root.optJSONArray("scribbleNotes"))
        val parsedStackItems = parseWidgetStackItems(root.optJSONArray("widgetStackItems"))
        val filteredStackItems = parsedStackItems.filter { item ->
            if (item.itemType == PlacementItemType.APP_WIDGET.name) {
                skippedAppWidgets++
                false
            } else {
                true
            }
        }

        val categoryIdMap = dao.replaceWorkspaceSnapshot(
            categories = categories,
            overrides = overrides,
            folders = folders,
            folderItems = filteredFolderItems,
            placements = filteredPlacements,
            scribbleNotes = scribbleNotes,
            widgetStackItems = filteredStackItems
        )

        val parsedPrefs = decodePreferences(root.optJSONObject("preferences"))
        val fontBase64 = root.optStringOrNull("customFontBase64")
        val fontRestored = if (!fontBase64.isNullOrBlank()) {
            CustomFontStorage.importFontFromBase64(context, fontBase64)
        } else {
            false
        }

        val cleanedMinimalSlots = if (installedAppKeys.isEmpty()) {
            parsedPrefs.minimal.essentialSlots
        } else {
            parsedPrefs.minimal.essentialSlots.map { slot ->
                if (slot.isNotBlank() && slot in installedAppKeys) slot else ""
            }
        }
        val cleanedCalcKey = if (installedAppKeys.isEmpty()) {
            parsedPrefs.minimal.calculatorAppKey
        } else {
            parsedPrefs.minimal.calculatorAppKey?.takeIf { it in installedAppKeys }
        }
        val effectiveFontPreset = if (
            parsedPrefs.fontPreset == FontFamilyPreset.CUSTOM &&
            !fontRestored &&
            CustomFontStorage.loadCustomFontFamily(context) == null
        ) {
            FontFamilyPreset.SYSTEM
        } else {
            parsedPrefs.fontPreset
        }

        val restoredPrefs = parsedPrefs.copy(
            fontPreset = effectiveFontPreset,
            customFontName = if (effectiveFontPreset == FontFamilyPreset.CUSTOM) parsedPrefs.customFontName else null,
            lastDrawerCategoryId = parsedPrefs.lastDrawerCategoryId?.let { oldId -> categoryIdMap[oldId] },
            minimal = parsedPrefs.minimal.copy(
                essentialSlots = cleanedMinimalSlots,
                calculatorAppKey = cleanedCalcKey,
                stopwatch = StopwatchState(),
                focus = FocusSessionState()
            )
        )
        preferencesRepository.restoreFromBackup(restoredPrefs)

        BackupImportReport(
            placementCount = filteredPlacements.size,
            folderCount = folders.size,
            categoryCount = categories.size,
            overrideCount = overrides.size,
            scribbleCount = scribbleNotes.size,
            customFontRestored = fontRestored,
            skippedAppWidgets = skippedAppWidgets,
            skippedMissingApps = skippedMissingApps,
            restoredMode = restoredPrefs.launcherMode
        )
    }

    private fun encodePreferences(prefs: LauncherPreferences): JSONObject = JSONObject().apply {
        put("reducedEffects", prefs.reducedEffects)
        put("compactDrawerLabels", prefs.compactDrawerLabels)
        put("surfaceStyle", prefs.surfaceStyle.name)
        put("phoneGrid", encodeGrid(prefs.phoneGrid))
        put("tabletGrid", encodeGrid(prefs.tabletGrid))
        put("tabletLandscapeGrid", encodeGrid(prefs.tabletLandscapeGrid))
        put("tabletLandscapeSeeded", prefs.tabletLandscapeSeeded)
        put("doubleTapToLockEnabled", prefs.doubleTapToLockEnabled)
        put("swipeDownNotificationsEnabled", prefs.swipeDownNotificationsEnabled)
        putNullableString("iconPackPackage", prefs.iconPackPackage)
        put("useSeparateDrawerIconPack", prefs.useSeparateDrawerIconPack)
        putNullableString("drawerIconPackPackage", prefs.drawerIconPackPackage)
        put("themedIconsEnabled", prefs.themedIconsEnabled)
        put("matchIconsToTheme", prefs.matchIconsToTheme)
        put("iconShape", prefs.iconShape.name)
        put("iconScale", prefs.iconScale.toDouble())
        put("drawerIconScale", prefs.drawerIconScale.toDouble())
        put("fontPreset", prefs.fontPreset.name)
        putNullableString("customFontName", prefs.customFontName)
        put("fontScale", prefs.fontScale.toDouble())
        put("showHomeLabels", prefs.showHomeLabels)
        put("wallpaperEngineEnabled", prefs.wallpaperEngineEnabled)
        put("wallpaperSourceMode", prefs.wallpaperSourceMode.name)
        putNullableString("wallpaperFolderUri", prefs.wallpaperFolderUri)
        putNullableString("wallpaperFolderName", prefs.wallpaperFolderName)
        putNullableString("wallpaperMuzeiAuthority", prefs.wallpaperMuzeiAuthority)
        putNullableString("wallpaperMuzeiLabel", prefs.wallpaperMuzeiLabel)
        put("wallpaperScheduleMode", prefs.wallpaperScheduleMode.name)
        put("wallpaperIntervalHours", prefs.wallpaperIntervalHours)
        put("wallpaperTarget", prefs.wallpaperTarget.name)
        put("wallpaperScrimAlpha", prefs.wallpaperScrimAlpha.toDouble())
        put("wallpaperBlurDp", prefs.wallpaperBlurDp.toDouble())
        put("adaptiveSmokedFrost", prefs.adaptiveSmokedFrost)
        putNullableString("wallpaperLastSlot", prefs.wallpaperLastSlot)
        put("wallpaperLastIndex", prefs.wallpaperLastIndex)
        put("wallpaperLastAppliedEpochMs", prefs.wallpaperLastAppliedEpochMs)
        put("dockEnabled", prefs.dockEnabled)
        put("dockStyle", prefs.dockStyle.name)
        put("dockBackground", prefs.dockBackground.name)
        put("dockOpacity", prefs.dockOpacity.toDouble())
        put("dockCorners", prefs.dockCorners.name)
        put("dockShowLabels", prefs.dockShowLabels)
        put("drawerViewMode", prefs.drawerViewMode.name)
        put("drawerFolderPreviewGrid", prefs.drawerFolderPreviewGrid.name)
        put("folderPreviewDirectLaunch", prefs.folderPreviewDirectLaunch)
        putNullableLong("lastDrawerCategoryId", prefs.lastDrawerCategoryId)
        put("showDrawerCategoryLabels", prefs.showDrawerCategoryLabels)
        put("neonPrimaryArgb", prefs.neonPrimaryArgb)
        put("shelfEnabled", prefs.shelfEnabled)
        put("shelfHiddenCardIds", JSONArray(prefs.shelfHiddenCardIds.toList()))
        put(
            "shelfChecklist",
            JSONArray().apply {
                prefs.shelfChecklist.take(ShelfChecklistCodec.MAX_ITEMS).forEach { item ->
                    put(
                        JSONObject().apply {
                            put("id", item.id)
                            put("text", item.text)
                            put("done", item.done)
                        }
                    )
                }
            }
        )
        put("launcherMode", prefs.launcherMode.name)
        put("minimal", JSONObject().apply {
            put("appearance", prefs.minimal.appearance.name)
            put("activeScreen", prefs.minimal.activeScreen.name)
            put("essentialsCapacity", prefs.minimal.essentialsCapacity)
            put("essentialSlots", JSONArray(prefs.minimal.essentialSlots))
            putNullableString("calculatorAppKey", prefs.minimal.calculatorAppKey)
            put("volumeStream", prefs.minimal.volumeStream.name)
            put(
                "dailyChecklist",
                JSONArray().apply {
                    prefs.minimal.dailyChecklist.take(MinimalChecklistCodec.MAX_ITEMS).forEach { item ->
                        put(
                            JSONObject().apply {
                                put("id", item.id)
                                put("text", item.text)
                                put("done", item.done)
                            }
                        )
                    }
                }
            )
            put(
                "appTimeLimits",
                JSONArray().apply {
                    prefs.minimal.appTimeLimits.forEach { rule ->
                        put(
                            JSONObject().apply {
                                put("packageName", rule.packageName)
                                put("dailyLimitMinutes", rule.dailyLimitMinutes)
                            }
                        )
                    }
                }
            )
        })
        put("autoMinimalRulesEnabled", prefs.autoMinimalRulesEnabled)
        put("autoMinimalRulesJson", AutoMinimalRule.encodeList(prefs.autoMinimalRules))
        put("accessibilityAutoPauseEnabled", prefs.accessibilityAutoPauseEnabled)
        put("accessibilityAutoPausePackages", JSONArray(prefs.accessibilityAutoPausePackages.sorted()))
    }

    private fun encodeGrid(grid: GridSpec): JSONObject = JSONObject().apply {
        put("columns", grid.columns)
        put("rows", grid.rows)
        put("dockCapacity", grid.dockCapacity)
        put("pageCount", grid.pageCount)
    }

    private fun decodePreferences(obj: JSONObject?): LauncherPreferences {
        if (obj == null) return LauncherPreferences()
        val defaultPrefs = LauncherPreferences()
        val minimalObj = obj.optJSONObject("minimal")
        val minimalSlots = if (minimalObj != null) {
            val arr = minimalObj.optJSONArray("essentialSlots")
            (0 until MinimalPreferences.MAX_SLOTS).map { idx ->
                arr?.optString(idx).orEmpty().takeIf { it != "null" }.orEmpty()
            }
        } else {
            defaultPrefs.minimal.essentialSlots
        }
        val hiddenCardsArr = obj.optJSONArray("shelfHiddenCardIds")
        val hiddenCards = if (hiddenCardsArr != null) {
            buildSet {
                for (i in 0 until hiddenCardsArr.length()) {
                    val value = hiddenCardsArr.optString(i).trim()
                    if (value.isNotEmpty() && value != "null") add(value)
                }
            }
        } else {
            emptySet()
        }

        val checklistArr = minimalObj?.optJSONArray("dailyChecklist")
        val minimalChecklist = if (checklistArr != null) {
            buildList {
                for (i in 0 until checklistArr.length()) {
                    if (size >= MinimalChecklistCodec.MAX_ITEMS) break
                    val entry = checklistArr.optJSONObject(i) ?: continue
                    val text = entry.optString("text").trim()
                    if (text.isEmpty() || text == "null") continue
                    val id = entry.optString("id").trim()
                        .takeIf { it.isNotEmpty() && it != "null" }
                        ?: "task_${i + 1}"
                    add(
                        DailyChecklistItem(
                            id = id,
                            text = text,
                            done = entry.optBoolean("done", false)
                        )
                    )
                }
            }
        } else {
            emptyList()
        }

        val limitsArr = minimalObj?.optJSONArray("appTimeLimits")
        val minimalAppLimits = if (limitsArr != null) {
            AppTimeLimitCodec.sanitize(
                buildList {
                    for (i in 0 until limitsArr.length()) {
                        val entry = limitsArr.optJSONObject(i) ?: continue
                        val pkg = entry.optString("packageName").trim()
                        if (pkg.isEmpty() || pkg == "null") continue
                        val mins = entry.optInt("dailyLimitMinutes", -1)
                        if (mins <= 0) continue
                        add(AppTimeLimitRule(pkg, mins))
                    }
                }
            )
        } else {
            emptyList()
        }

        val minimal = MinimalPreferences(
            appearance = minimalObj?.optEnum("appearance", MinimalAppearance.DARK) ?: MinimalAppearance.DARK,
            activeScreen = minimalObj?.optEnum("activeScreen", MinimalDestination.CLOCK_SOUND)
                ?: MinimalDestination.CLOCK_SOUND,
            essentialsCapacity = if (minimalObj?.optInt("essentialsCapacity", 6) == 9) 9 else 6,
            essentialSlots = minimalSlots,
            calculatorAppKey = minimalObj?.optStringOrNull("calculatorAppKey"),
            volumeStream = minimalObj?.optEnum("volumeStream", VolumeStreamTarget.MEDIA) ?: VolumeStreamTarget.MEDIA,
            dailyChecklist = minimalChecklist,
            appTimeLimits = minimalAppLimits
        )

        val autoPauseArr = obj.optJSONArray("accessibilityAutoPausePackages")
        val autoPausePackages = if (autoPauseArr != null) {
            buildSet {
                for (i in 0 until autoPauseArr.length()) {
                    val pkg = autoPauseArr.optString(i).trim()
                    if (pkg.isNotEmpty() && pkg != "null") add(pkg)
                }
            }
        } else {
            emptySet()
        }

        val decodedTabletGrid = decodeGrid(obj.optJSONObject("tabletGrid"), DeviceProfileDefaults.defaultTabletGrid)
        val decodedTabletLandscapeGrid = decodeGrid(
            obj.optJSONObject("tabletLandscapeGrid"),
            decodedTabletGrid.copy(
                columns = maxOf(decodedTabletGrid.columns, DeviceProfileDefaults.defaultTabletLandscapeGrid.columns),
                rows = minOf(decodedTabletGrid.rows, 8)
            )
        )

        return LauncherPreferences(
            reducedEffects = obj.optBoolean("reducedEffects", defaultPrefs.reducedEffects),
            compactDrawerLabels = obj.optBoolean("compactDrawerLabels", defaultPrefs.compactDrawerLabels),
            surfaceStyle = obj.optEnum("surfaceStyle", defaultPrefs.surfaceStyle),
            phoneGrid = decodeGrid(obj.optJSONObject("phoneGrid"), DeviceProfileDefaults.defaultPhoneGrid),
            tabletGrid = decodedTabletGrid,
            tabletLandscapeGrid = decodedTabletLandscapeGrid,
            tabletLandscapeSeeded = obj.optBoolean("tabletLandscapeSeeded", obj.optJSONObject("tabletLandscapeGrid") != null),
            doubleTapToLockEnabled = obj.optBoolean("doubleTapToLockEnabled", defaultPrefs.doubleTapToLockEnabled),
            swipeDownNotificationsEnabled = obj.optBoolean(
                "swipeDownNotificationsEnabled",
                defaultPrefs.swipeDownNotificationsEnabled
            ),
            iconPackPackage = obj.optStringOrNull("iconPackPackage"),
            useSeparateDrawerIconPack = obj.optBoolean(
                "useSeparateDrawerIconPack",
                defaultPrefs.useSeparateDrawerIconPack
            ),
            drawerIconPackPackage = obj.optStringOrNull("drawerIconPackPackage"),
            themedIconsEnabled = obj.optBoolean("themedIconsEnabled", defaultPrefs.themedIconsEnabled),
            matchIconsToTheme = obj.optBoolean("matchIconsToTheme", defaultPrefs.matchIconsToTheme),
            iconShape = obj.optEnum("iconShape", defaultPrefs.iconShape),
            iconScale = obj.optDouble("iconScale", defaultPrefs.iconScale.toDouble()).toFloat().coerceIn(0.75f, 1.25f),
            drawerIconScale = obj.optDouble(
                "drawerIconScale",
                obj.optDouble("iconScale", defaultPrefs.iconScale.toDouble())
            ).toFloat().coerceIn(0.75f, 1.25f),
            fontPreset = obj.optEnum("fontPreset", defaultPrefs.fontPreset),
            customFontName = obj.optStringOrNull("customFontName"),
            fontScale = obj.optDouble("fontScale", defaultPrefs.fontScale.toDouble()).toFloat().coerceIn(0.85f, 1.25f),
            showHomeLabels = obj.optBoolean("showHomeLabels", defaultPrefs.showHomeLabels),
            wallpaperEngineEnabled = obj.optBoolean("wallpaperEngineEnabled", defaultPrefs.wallpaperEngineEnabled),
            wallpaperSourceMode = obj.optEnum("wallpaperSourceMode", defaultPrefs.wallpaperSourceMode),
            wallpaperFolderUri = obj.optStringOrNull("wallpaperFolderUri"),
            wallpaperFolderName = obj.optStringOrNull("wallpaperFolderName"),
            wallpaperMuzeiAuthority = obj.optStringOrNull("wallpaperMuzeiAuthority"),
            wallpaperMuzeiLabel = obj.optStringOrNull("wallpaperMuzeiLabel"),
            wallpaperScheduleMode = obj.optEnum("wallpaperScheduleMode", defaultPrefs.wallpaperScheduleMode),
            wallpaperIntervalHours = obj.optInt("wallpaperIntervalHours", defaultPrefs.wallpaperIntervalHours).coerceIn(1, 24),
            wallpaperTarget = obj.optEnum("wallpaperTarget", defaultPrefs.wallpaperTarget),
            wallpaperScrimAlpha = obj.optDouble("wallpaperScrimAlpha", defaultPrefs.wallpaperScrimAlpha.toDouble())
                .toFloat()
                .coerceIn(0.0f, 0.55f),
            wallpaperBlurDp = obj.optDouble("wallpaperBlurDp", defaultPrefs.wallpaperBlurDp.toDouble())
                .toFloat()
                .coerceIn(0.0f, 25.0f),
            adaptiveSmokedFrost = obj.optBoolean("adaptiveSmokedFrost", defaultPrefs.adaptiveSmokedFrost),
            wallpaperLastSlot = obj.optStringOrNull("wallpaperLastSlot"),
            wallpaperLastIndex = obj.optInt("wallpaperLastIndex", defaultPrefs.wallpaperLastIndex),
            wallpaperLastAppliedEpochMs = obj.optLong("wallpaperLastAppliedEpochMs", defaultPrefs.wallpaperLastAppliedEpochMs),
            dockEnabled = obj.optBoolean("dockEnabled", defaultPrefs.dockEnabled),
            dockStyle = obj.optEnum("dockStyle", defaultPrefs.dockStyle),
            dockBackground = obj.optEnum("dockBackground", defaultPrefs.dockBackground),
            dockOpacity = obj.optDouble("dockOpacity", defaultPrefs.dockOpacity.toDouble())
                .toFloat()
                .coerceIn(0.20f, 0.98f),
            dockCorners = obj.optEnum("dockCorners", defaultPrefs.dockCorners),
            dockShowLabels = obj.optBoolean("dockShowLabels", defaultPrefs.dockShowLabels),
            drawerViewMode = obj.optEnum("drawerViewMode", defaultPrefs.drawerViewMode),
            drawerFolderPreviewGrid = obj.optEnum("drawerFolderPreviewGrid", defaultPrefs.drawerFolderPreviewGrid),
            folderPreviewDirectLaunch = obj.optBoolean(
                "folderPreviewDirectLaunch",
                defaultPrefs.folderPreviewDirectLaunch
            ),
            lastDrawerCategoryId = obj.optLongOrNull("lastDrawerCategoryId")?.takeIf { it >= 0L },
            showDrawerCategoryLabels = obj.optBoolean("showDrawerCategoryLabels", defaultPrefs.showDrawerCategoryLabels),
            neonPrimaryArgb = obj.optLong("neonPrimaryArgb", NeonAccentPreset.ELECTRIC_CYAN.primaryArgb),
            shelfEnabled = obj.optBoolean("shelfEnabled", defaultPrefs.shelfEnabled),
            shelfHiddenCardIds = hiddenCards,
            shelfChecklist = buildList {
                val arr = obj.optJSONArray("shelfChecklist")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        if (size >= ShelfChecklistCodec.MAX_ITEMS) break
                        val itemObj = arr.optJSONObject(i) ?: continue
                        val id = itemObj.optString("id").trim().takeIf { it.isNotEmpty() } ?: continue
                        val text = itemObj.optString("text").trim().takeIf { it.isNotEmpty() } ?: continue
                        add(DailyChecklistItem(id = id, text = text, done = itemObj.optBoolean("done", false)))
                    }
                }
            },
            launcherMode = obj.optEnum("launcherMode", defaultPrefs.launcherMode),
            minimal = minimal,
            autoMinimalRulesEnabled = obj.optBoolean("autoMinimalRulesEnabled", false),
            autoMinimalRules = AutoMinimalRule.decodeList(obj.optStringOrNull("autoMinimalRulesJson")),
            accessibilityAutoPauseEnabled = obj.optBoolean("accessibilityAutoPauseEnabled", true),
            accessibilityAutoPausePackages = autoPausePackages
        )
    }

    private fun decodeGrid(obj: JSONObject?, fallback: GridSpec): GridSpec {
        if (obj == null) return fallback
        return GridSpec(
            columns = obj.optInt("columns", fallback.columns)
                .coerceIn(GridSpec.MIN_GRID_COLUMNS, GridSpec.MAX_GRID_COLUMNS),
            rows = obj.optInt("rows", fallback.rows)
                .coerceIn(GridSpec.MIN_GRID_ROWS, GridSpec.MAX_TABLET_ROWS),
            dockCapacity = obj.optInt("dockCapacity", fallback.dockCapacity).coerceIn(3, GridSpec.MAX_TABLET_DOCK),
            pageCount = obj.optInt("pageCount", fallback.pageCount).coerceIn(1, 9)
        )
    }

    private fun parseCategories(arr: JSONArray?): List<AppCategoryEntity> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val name = obj.optStringOrNull("name") ?: continue
                add(
                    AppCategoryEntity(
                        id = obj.optLong("id", (i + 1).toLong()),
                        name = name,
                        systemKey = obj.optStringOrNull("systemKey"),
                        sortOrder = obj.optInt("sortOrder", i),
                        iconKey = obj.optStringOrNull("iconKey")
                    )
                )
            }
        }
    }

    private fun parseOverrides(arr: JSONArray?): List<AppOverrideEntity> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val appKey = obj.optStringOrNull("appKey") ?: continue
                add(
                    AppOverrideEntity(
                        appKey = appKey,
                        categoryId = obj.optLongOrNull("categoryId"),
                        isHidden = obj.optBoolean("isHidden", false),
                        customIconPack = obj.optStringOrNull("customIconPack"),
                        customIconDrawable = obj.optStringOrNull("customIconDrawable"),
                        customLabel = obj.optStringOrNull("customLabel")
                    )
                )
            }
        }
    }

    private fun parseFolders(arr: JSONArray?): List<FolderEntity> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    FolderEntity(
                        id = obj.optLong("id", (i + 1).toLong()),
                        title = obj.optStringOrNull("title") ?: "Folder",
                        coverStyle = obj.optStringOrNull("coverStyle") ?: FolderCoverStyle.PREVIEW_GRID.name,
                        glyphKey = obj.optStringOrNull("glyphKey"),
                        customCoverAppKey = obj.optStringOrNull("customCoverAppKey"),
                        popupColumns = obj.optInt("popupColumns", 3).coerceIn(2, 5),
                        popupRows = obj.optInt("popupRows", 3).coerceIn(2, 6),
                        folderShape = obj.optStringOrNull("folderShape") ?: "ROUNDED",
                        backgroundStyle = obj.optStringOrNull("backgroundStyle") ?: "THEME_DEFAULT",
                        customBgColorArgb = obj.optLongOrNull("customBgColorArgb")
                    )
                )
            }
        }
    }

    private fun parseFolderItems(arr: JSONArray?): List<FolderItemEntity> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val packageName = obj.optStringOrNull("packageName") ?: continue
                val activityName = obj.optStringOrNull("activityName") ?: continue
                add(
                    FolderItemEntity(
                        id = obj.optLong("id", (i + 1).toLong()),
                        folderId = obj.optLong("folderId", -1L),
                        packageName = packageName,
                        activityName = activityName,
                        userSerial = obj.optLong("userSerial", 0L),
                        sortOrder = obj.optInt("sortOrder", i),
                        itemType = obj.optStringOrNull("itemType") ?: PlacementItemType.APP.name,
                        customLabel = obj.optStringOrNull("customLabel")
                    )
                )
            }
        }
    }

    private fun parsePlacements(arr: JSONArray?): List<HomePlacementEntity> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val formFactor = obj.optStringOrNull("formFactor") ?: continue
                val container = obj.optStringOrNull("container") ?: continue
                add(
                    HomePlacementEntity(
                        id = obj.optLong("id", (i + 1).toLong()),
                        formFactor = formFactor,
                        container = container,
                        pageIndex = obj.optInt("pageIndex", 0),
                        column = obj.optInt("column", 0),
                        row = obj.optInt("row", 0),
                        dockSlot = obj.optInt("dockSlot", -1),
                        packageName = obj.optStringRawOrEmpty("packageName"),
                        activityName = obj.optStringRawOrEmpty("activityName"),
                        userSerial = obj.optLong("userSerial", 0L),
                        customLabel = obj.optStringOrNull("customLabel"),
                        itemType = obj.optStringOrNull("itemType") ?: PlacementItemType.APP.name,
                        folderId = obj.optLongOrNull("folderId"),
                        spanCols = obj.optInt("spanCols", 1).coerceAtLeast(1),
                        spanRows = obj.optInt("spanRows", 1).coerceAtLeast(1),
                        appWidgetId = obj.optInt("appWidgetId", -1),
                        builtinWidgetType = obj.optStringOrNull("builtinWidgetType"),
                        widgetConfigJson = obj.optStringOrNull("widgetConfigJson")
                    )
                )
            }
        }
    }

    private fun parseScribbleNotes(arr: JSONArray?): List<ScribbleNoteEntity> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    ScribbleNoteEntity(
                        placementId = obj.optLong("placementId", -1L),
                        content = obj.optStringRawOrEmpty("content"),
                        updatedAtEpochMs = obj.optLong("updatedAtEpochMs", System.currentTimeMillis())
                    )
                )
            }
        }
    }

    private fun parseWidgetStackItems(arr: JSONArray?): List<WidgetStackItemEntity> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    WidgetStackItemEntity(
                        id = obj.optLong("id", (i + 1).toLong()),
                        stackPlacementId = obj.optLong("stackPlacementId", -1L),
                        sortOrder = obj.optInt("sortOrder", i),
                        itemType = obj.optStringOrNull("itemType") ?: PlacementItemType.BUILTIN_WIDGET.name,
                        packageName = obj.optStringRawOrEmpty("packageName"),
                        activityName = obj.optStringRawOrEmpty("activityName"),
                        appWidgetId = obj.optInt("appWidgetId", -1),
                        builtinWidgetType = obj.optStringOrNull("builtinWidgetType"),
                        widgetConfigJson = obj.optStringOrNull("widgetConfigJson")
                    )
                )
            }
        }
    }

    private fun JSONObject.putNullableString(key: String, value: String?) {
        if (value == null) put(key, JSONObject.NULL) else put(key, value)
    }

    private fun JSONObject.putNullableLong(key: String, value: Long?) {
        if (value == null) put(key, JSONObject.NULL) else put(key, value)
    }

    private fun JSONObject.optStringOrNull(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key).takeIf { it.isNotBlank() }
    }

    private fun JSONObject.optStringRawOrEmpty(key: String): String {
        if (!has(key) || isNull(key)) return ""
        return optString(key)
    }

    private fun JSONObject.optLongOrNull(key: String): Long? {
        if (!has(key) || isNull(key)) return null
        return optLong(key)
    }

    private inline fun <reified T : Enum<T>> JSONObject.optEnum(key: String, fallback: T): T {
        val raw = optStringOrNull(key) ?: return fallback
        return enumValues<T>().firstOrNull { it.name == raw } ?: fallback
    }

    companion object {
        const val BACKUP_FORMAT = "com.susobhandash.boringlauncher.backup"
        const val SCHEMA_VERSION = 1
    }
}
