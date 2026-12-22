package com.susobhandash.boringlauncher.core.model

import com.susobhandash.boringlauncher.data.db.FolderEntity
import com.susobhandash.boringlauncher.data.db.FolderItemEntity
import com.susobhandash.boringlauncher.data.db.HomePlacementEntity
import com.susobhandash.boringlauncher.data.db.PlacementItemType
import com.susobhandash.boringlauncher.data.db.ScribbleNoteEntity
import com.susobhandash.boringlauncher.data.db.WidgetStackItemEntity
import org.json.JSONArray
import org.json.JSONObject

enum class LayoutProfileScope(val displayName: String, val shortLabel: String) {
    PHONE_PORTRAIT("Phone Portrait", "Portrait"),
    PHONE_LANDSCAPE("Phone Landscape", "Landscape"),
    TABLET_PORTRAIT("Tablet Portrait", "Portrait"),
    TABLET_LANDSCAPE("Tablet Landscape", "Landscape");

    fun matchesFormFactor(formFactor: DeviceFormFactor): Boolean = when (this) {
        PHONE_PORTRAIT, PHONE_LANDSCAPE -> formFactor == DeviceFormFactor.PHONE
        TABLET_PORTRAIT -> formFactor == DeviceFormFactor.TABLET
        TABLET_LANDSCAPE -> formFactor == DeviceFormFactor.TABLET_LANDSCAPE
    }

    companion object {
        fun resolve(formFactor: DeviceFormFactor, isLandscape: Boolean): LayoutProfileScope = when (formFactor) {
            DeviceFormFactor.PHONE -> if (isLandscape) PHONE_LANDSCAPE else PHONE_PORTRAIT
            DeviceFormFactor.TABLET -> if (isLandscape) TABLET_LANDSCAPE else TABLET_PORTRAIT
            DeviceFormFactor.TABLET_LANDSCAPE -> TABLET_LANDSCAPE
        }
    }
}

data class LayoutProfileStyle(
    val surfaceStyle: SurfaceStyle = SurfaceStyle.MINIMALIST,
    val iconShape: IconShapePreset = IconShapePreset.DEFAULT,
    val iconScale: Float = 1.0f,
    val drawerIconScale: Float = 1.0f,
    val iconPackPackage: String? = null,
    val useSeparateDrawerIconPack: Boolean = false,
    val drawerIconPackPackage: String? = null,
    val themedIconsEnabled: Boolean = false,
    val fontPreset: FontFamilyPreset = FontFamilyPreset.SYSTEM,
    val customFontName: String? = null,
    val fontScale: Float = 1.0f,
    val showHomeLabels: Boolean = true,
    val neonPrimaryArgb: Long = NeonAccentPreset.ELECTRIC_CYAN.primaryArgb,
    val dockEnabled: Boolean = true,
    val dockStyle: DockStylePreset = DockStylePreset.EDGE_SHELF,
    val dockBackground: DockBackgroundPreset = DockBackgroundPreset.THEME_DEFAULT,
    val dockOpacity: Float = 0.65f,
    val dockCorners: DockCornerPreset = DockCornerPreset.SOFT,
    val dockShowLabels: Boolean = false,
    val wallpaperScrimAlpha: Float = 0.0f,
    val wallpaperBlurDp: Float = 0.0f,
    val adaptiveSmokedFrost: Boolean = false
)

data class LayoutProfile(
    val id: String,
    val name: String,
    val scope: LayoutProfileScope,
    val updatedAtEpochMs: Long,
    val grid: GridSpec,
    val style: LayoutProfileStyle,
    val placements: List<HomePlacementEntity>,
    val folders: List<FolderEntity>,
    val folderItems: List<FolderItemEntity>,
    val widgetStackItems: List<WidgetStackItemEntity>,
    val scribbleNotes: List<ScribbleNoteEntity>,
    val skippedAppWidgetsCount: Int = 0
)

object LayoutProfileCodec {

    private const val FORMAT_VERSION = 1

    fun encodeList(profiles: List<LayoutProfile>): String = JSONObject().apply {
        put("formatVersion", FORMAT_VERSION)
        put("profiles", JSONArray().apply {
            profiles.forEach { put(encodeProfile(it)) }
        })
    }.toString()

    fun decodeList(raw: String?): List<LayoutProfile> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val root = JSONObject(raw)
            val arr = root.optJSONArray("profiles") ?: return emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    runCatching { decodeProfile(item) }.getOrNull()?.let { add(it) }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeProfile(p: LayoutProfile): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("name", p.name)
        put("scope", p.scope.name)
        put("updatedAtEpochMs", p.updatedAtEpochMs)
        put("skippedAppWidgetsCount", p.skippedAppWidgetsCount)
        put("grid", JSONObject().apply {
            put("columns", p.grid.columns)
            put("rows", p.grid.rows)
            put("dockCapacity", p.grid.dockCapacity)
            put("pageCount", p.grid.pageCount)
        })
        put("style", JSONObject().apply {
            val s = p.style
            put("surfaceStyle", s.surfaceStyle.name)
            put("iconShape", s.iconShape.name)
            put("iconScale", s.iconScale.toDouble())
            put("drawerIconScale", s.drawerIconScale.toDouble())
            putNullable("iconPackPackage", s.iconPackPackage)
            put("useSeparateDrawerIconPack", s.useSeparateDrawerIconPack)
            putNullable("drawerIconPackPackage", s.drawerIconPackPackage)
            put("themedIconsEnabled", s.themedIconsEnabled)
            put("fontPreset", s.fontPreset.name)
            putNullable("customFontName", s.customFontName)
            put("fontScale", s.fontScale.toDouble())
            put("showHomeLabels", s.showHomeLabels)
            put("neonPrimaryArgb", s.neonPrimaryArgb)
            put("dockEnabled", s.dockEnabled)
            put("dockStyle", s.dockStyle.name)
            put("dockBackground", s.dockBackground.name)
            put("dockOpacity", s.dockOpacity.toDouble())
            put("dockCorners", s.dockCorners.name)
            put("dockShowLabels", s.dockShowLabels)
            put("wallpaperScrimAlpha", s.wallpaperScrimAlpha.toDouble())
            put("wallpaperBlurDp", s.wallpaperBlurDp.toDouble())
            put("adaptiveSmokedFrost", s.adaptiveSmokedFrost)
        })
        put("placements", JSONArray().apply {
            p.placements.forEach { item ->
                if (item.itemType == PlacementItemType.APP_WIDGET.name) return@forEach
                put(JSONObject().apply {
                    put("id", item.id)
                    put("formFactor", item.formFactor)
                    put("container", item.container)
                    put("pageIndex", item.pageIndex)
                    put("column", item.column)
                    put("row", item.row)
                    put("dockSlot", item.dockSlot)
                    put("packageName", item.packageName)
                    put("activityName", item.activityName)
                    put("userSerial", item.userSerial)
                    putNullable("customLabel", item.customLabel)
                    put("itemType", item.itemType)
                    if (item.folderId != null) put("folderId", item.folderId)
                    put("spanCols", item.spanCols)
                    put("spanRows", item.spanRows)
                    putNullable("builtinWidgetType", item.builtinWidgetType)
                    putNullable("widgetConfigJson", item.widgetConfigJson)
                })
            }
        })
        put("folders", JSONArray().apply {
            p.folders.forEach { f ->
                put(JSONObject().apply {
                    put("id", f.id)
                    put("title", f.title)
                    put("coverStyle", f.coverStyle)
                    putNullable("glyphKey", f.glyphKey)
                    putNullable("customCoverAppKey", f.customCoverAppKey)
                    put("popupColumns", f.popupColumns)
                    put("popupRows", f.popupRows)
                    put("folderShape", f.folderShape)
                    put("backgroundStyle", f.backgroundStyle)
                    if (f.customBgColorArgb != null) put("customBgColorArgb", f.customBgColorArgb)
                })
            }
        })
        put("folderItems", JSONArray().apply {
            p.folderItems.forEach { fi ->
                put(JSONObject().apply {
                    put("id", fi.id)
                    put("folderId", fi.folderId)
                    put("packageName", fi.packageName)
                    put("activityName", fi.activityName)
                    put("userSerial", fi.userSerial)
                    put("sortOrder", fi.sortOrder)
                    put("itemType", fi.itemType)
                    putNullable("customLabel", fi.customLabel)
                })
            }
        })
        put("widgetStackItems", JSONArray().apply {
            p.widgetStackItems.forEach { si ->
                if (si.itemType == PlacementItemType.APP_WIDGET.name) return@forEach
                put(JSONObject().apply {
                    put("id", si.id)
                    put("stackPlacementId", si.stackPlacementId)
                    put("sortOrder", si.sortOrder)
                    put("itemType", si.itemType)
                    put("packageName", si.packageName)
                    put("activityName", si.activityName)
                    putNullable("builtinWidgetType", si.builtinWidgetType)
                    putNullable("widgetConfigJson", si.widgetConfigJson)
                })
            }
        })
        put("scribbleNotes", JSONArray().apply {
            p.scribbleNotes.forEach { note ->
                put(JSONObject().apply {
                    put("placementId", note.placementId)
                    put("content", note.content)
                    put("updatedAtEpochMs", note.updatedAtEpochMs)
                })
            }
        })
    }

    private fun decodeProfile(obj: JSONObject): LayoutProfile {
        val scope = obj.optEnum("scope", LayoutProfileScope.PHONE_PORTRAIT)
        val defaultGrid = when (scope) {
            LayoutProfileScope.PHONE_PORTRAIT, LayoutProfileScope.PHONE_LANDSCAPE -> DeviceProfileDefaults.defaultPhoneGrid
            LayoutProfileScope.TABLET_PORTRAIT -> DeviceProfileDefaults.defaultTabletGrid
            LayoutProfileScope.TABLET_LANDSCAPE -> DeviceProfileDefaults.defaultTabletLandscapeGrid
        }
        val g = obj.optJSONObject("grid")
        val grid = GridSpec(
            columns = (g?.optInt("columns", defaultGrid.columns) ?: defaultGrid.columns)
                .coerceIn(GridSpec.MIN_GRID_COLUMNS, GridSpec.MAX_GRID_COLUMNS),
            rows = (g?.optInt("rows", defaultGrid.rows) ?: defaultGrid.rows)
                .coerceIn(GridSpec.MIN_GRID_ROWS, GridSpec.MAX_TABLET_ROWS),
            dockCapacity = (g?.optInt("dockCapacity", defaultGrid.dockCapacity) ?: defaultGrid.dockCapacity)
                .coerceIn(1, GridSpec.MAX_TABLET_DOCK),
            pageCount = (g?.optInt("pageCount", defaultGrid.pageCount) ?: defaultGrid.pageCount).coerceIn(1, 8)
        )
        val s = obj.optJSONObject("style")
        val style = LayoutProfileStyle(
            surfaceStyle = s?.optEnum("surfaceStyle", SurfaceStyle.MINIMALIST) ?: SurfaceStyle.MINIMALIST,
            iconShape = s?.optEnum("iconShape", IconShapePreset.DEFAULT) ?: IconShapePreset.DEFAULT,
            iconScale = (s?.optDouble("iconScale", 1.0) ?: 1.0).toFloat().coerceIn(0.75f, 1.25f),
            drawerIconScale = (s?.optDouble("drawerIconScale", 1.0) ?: 1.0).toFloat().coerceIn(0.75f, 1.25f),
            iconPackPackage = s?.optStringOrNull("iconPackPackage"),
            useSeparateDrawerIconPack = s?.optBoolean("useSeparateDrawerIconPack", false) ?: false,
            drawerIconPackPackage = s?.optStringOrNull("drawerIconPackPackage"),
            themedIconsEnabled = s?.optBoolean("themedIconsEnabled", false) ?: false,
            fontPreset = s?.optEnum("fontPreset", FontFamilyPreset.SYSTEM) ?: FontFamilyPreset.SYSTEM,
            customFontName = s?.optStringOrNull("customFontName"),
            fontScale = (s?.optDouble("fontScale", 1.0) ?: 1.0).toFloat().coerceIn(0.85f, 1.25f),
            showHomeLabels = s?.optBoolean("showHomeLabels", true) ?: true,
            neonPrimaryArgb = s?.optLong("neonPrimaryArgb", NeonAccentPreset.ELECTRIC_CYAN.primaryArgb)
                ?: NeonAccentPreset.ELECTRIC_CYAN.primaryArgb,
            dockEnabled = s?.optBoolean("dockEnabled", true) ?: true,
            dockStyle = s?.optEnum("dockStyle", DockStylePreset.EDGE_SHELF) ?: DockStylePreset.EDGE_SHELF,
            dockBackground = s?.optEnum("dockBackground", DockBackgroundPreset.THEME_DEFAULT)
                ?: DockBackgroundPreset.THEME_DEFAULT,
            dockOpacity = (s?.optDouble("dockOpacity", 0.65) ?: 0.65).toFloat().coerceIn(0.20f, 0.98f),
            dockCorners = s?.optEnum("dockCorners", DockCornerPreset.SOFT) ?: DockCornerPreset.SOFT,
            dockShowLabels = s?.optBoolean("dockShowLabels", false) ?: false,
            wallpaperScrimAlpha = (s?.optDouble("wallpaperScrimAlpha", 0.0) ?: 0.0).toFloat().coerceIn(0.0f, 0.55f),
            wallpaperBlurDp = (s?.optDouble("wallpaperBlurDp", 0.0) ?: 0.0).toFloat().coerceIn(0.0f, 25.0f),
            adaptiveSmokedFrost = s?.optBoolean("adaptiveSmokedFrost", false) ?: false
        )

        val placements = buildList {
            val arr = obj.optJSONArray("placements") ?: return@buildList
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    HomePlacementEntity(
                        id = o.optLong("id", 0L),
                        formFactor = o.optString("formFactor", DeviceFormFactor.PHONE.name),
                        container = o.optString("container", "HOME"),
                        pageIndex = o.optInt("pageIndex", 0),
                        column = o.optInt("column", 0),
                        row = o.optInt("row", 0),
                        dockSlot = o.optInt("dockSlot", -1),
                        packageName = o.optString("packageName", ""),
                        activityName = o.optString("activityName", ""),
                        userSerial = o.optLong("userSerial", 0L),
                        customLabel = o.optStringOrNull("customLabel"),
                        itemType = o.optString("itemType", PlacementItemType.APP.name),
                        folderId = if (o.has("folderId") && !o.isNull("folderId")) o.optLong("folderId") else null,
                        spanCols = o.optInt("spanCols", 1).coerceAtLeast(1),
                        spanRows = o.optInt("spanRows", 1).coerceAtLeast(1),
                        appWidgetId = -1,
                        builtinWidgetType = o.optStringOrNull("builtinWidgetType"),
                        widgetConfigJson = o.optStringOrNull("widgetConfigJson")
                    )
                )
            }
        }

        val folders = buildList {
            val arr = obj.optJSONArray("folders") ?: return@buildList
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    FolderEntity(
                        id = o.optLong("id", 0L),
                        title = o.optString("title", "Folder"),
                        coverStyle = o.optString("coverStyle", "PREVIEW_GRID"),
                        glyphKey = o.optStringOrNull("glyphKey"),
                        customCoverAppKey = o.optStringOrNull("customCoverAppKey"),
                        popupColumns = o.optInt("popupColumns", 3).coerceIn(2, 6),
                        popupRows = o.optInt("popupRows", 3).coerceIn(2, 6),
                        folderShape = o.optString("folderShape", "ROUNDED"),
                        backgroundStyle = o.optString("backgroundStyle", "THEME_DEFAULT"),
                        customBgColorArgb = if (o.has("customBgColorArgb") && !o.isNull("customBgColorArgb")) {
                            o.optLong("customBgColorArgb")
                        } else null
                    )
                )
            }
        }

        val folderItems = buildList {
            val arr = obj.optJSONArray("folderItems") ?: return@buildList
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    FolderItemEntity(
                        id = o.optLong("id", 0L),
                        folderId = o.optLong("folderId", 0L),
                        packageName = o.optString("packageName", ""),
                        activityName = o.optString("activityName", ""),
                        userSerial = o.optLong("userSerial", 0L),
                        sortOrder = o.optInt("sortOrder", i),
                        itemType = o.optString("itemType", PlacementItemType.APP.name),
                        customLabel = o.optStringOrNull("customLabel")
                    )
                )
            }
        }

        val widgetStackItems = buildList {
            val arr = obj.optJSONArray("widgetStackItems") ?: return@buildList
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    WidgetStackItemEntity(
                        id = o.optLong("id", 0L),
                        stackPlacementId = o.optLong("stackPlacementId", 0L),
                        sortOrder = o.optInt("sortOrder", i),
                        itemType = o.optString("itemType", PlacementItemType.BUILTIN_WIDGET.name),
                        packageName = o.optString("packageName", ""),
                        activityName = o.optString("activityName", ""),
                        appWidgetId = -1,
                        builtinWidgetType = o.optStringOrNull("builtinWidgetType"),
                        widgetConfigJson = o.optStringOrNull("widgetConfigJson")
                    )
                )
            }
        }

        val scribbleNotes = buildList {
            val arr = obj.optJSONArray("scribbleNotes") ?: return@buildList
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    ScribbleNoteEntity(
                        placementId = o.optLong("placementId", 0L),
                        content = o.optString("content", ""),
                        updatedAtEpochMs = o.optLong("updatedAtEpochMs", 0L)
                    )
                )
            }
        }

        return LayoutProfile(
            id = obj.optString("id"),
            name = obj.optString("name", "Saved Profile"),
            scope = scope,
            updatedAtEpochMs = obj.optLong("updatedAtEpochMs", 0L),
            grid = grid,
            style = style,
            placements = placements,
            folders = folders,
            folderItems = folderItems,
            widgetStackItems = widgetStackItems,
            scribbleNotes = scribbleNotes,
            skippedAppWidgetsCount = obj.optInt("skippedAppWidgetsCount", 0)
        )
    }

    private fun JSONObject.putNullable(key: String, value: String?) {
        if (value == null) put(key, JSONObject.NULL) else put(key, value)
    }

    private fun JSONObject.optStringOrNull(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key).takeIf { it.isNotEmpty() && it != "null" }
    }

    private inline fun <reified T : Enum<T>> JSONObject.optEnum(key: String, fallback: T): T {
        val raw = optStringOrNull(key) ?: return fallback
        return enumValues<T>().firstOrNull { it.name == raw } ?: fallback
    }
}
