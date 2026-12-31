package com.susobhandash.boringlauncher.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.susobhandash.boringlauncher.core.model.DeviceFormFactor

/**
 * Container type for a placed item on the launcher workspace.
 */
enum class PlacementContainer {
    HOME,
    DOCK,
    SHELF
}

/**
 * Type of item occupying a home or dock placement.
 */
enum class PlacementItemType {
    APP,
    FOLDER,
    APP_WIDGET,
    BUILTIN_WIDGET,
    SHORTCUT
}

/**
 * First-party theme-synced widgets built into BoringLauncher.
 */
enum class BuiltinWidgetType(
    val displayName: String,
    val description: String,
    val defaultSpanCols: Int,
    val defaultSpanRows: Int
) {
    CLOCK(
        displayName = "Clock",
        description = "Digital or analog clock synced with launcher font and surface",
        defaultSpanCols = 2,
        defaultSpanRows = 1
    ),
    SEARCH(
        displayName = "Search",
        description = "Theme-synced web search bar opening your default browser",
        defaultSpanCols = 4,
        defaultSpanRows = 1
    ),
    CONTROL_GRID("Control Grid", "Assign a control or settings shortcut to each cell", 3, 1),
    VOLUME_DIAL("Volume Dial", "Rotate to adjust media or ring volume", 2, 2),
    RINGER("Ringer", "Switch between Ring, Vibrate and Silent", 3, 1),
    QUICK_ACTIONS(
        displayName = "Quick Actions",
        description = "Torch flashlight, Android Settings, and biometric-safe Lock",
        defaultSpanCols = 3,
        defaultSpanRows = 1
    ),
    SCRIBBLE_PAD(
        displayName = "Scribble Pad",
        description = "Typed quick thoughts persisted across lock/unlock and reboots",
        defaultSpanCols = 2,
        defaultSpanRows = 2
    ),
    LINK_NOTES(
        displayName = "Link Notes",
        description = "Drop browser shortcuts or share links to save visitable, copyable notes",
        defaultSpanCols = 3,
        defaultSpanRows = 2
    ),
    PHOTO_SLIDER(
        displayName = "Photo Slider",
        description = "Resizable photo frame cycling a local folder with custom transitions",
        defaultSpanCols = 3,
        defaultSpanRows = 2
    ),
    NEXT_WALLPAPER(
        displayName = "Next Wallpaper",
        description = "Tap to immediately switch to the next configured wallpaper",
        defaultSpanCols = 2,
        defaultSpanRows = 1
    ),
    MEDIA_PLAYER(
        displayName = "Media Player",
        description = "Now playing track info with Play/Pause and Skip controls",
        defaultSpanCols = 3,
        defaultSpanRows = 1
    ),
    SCREEN_TIME(
        displayName = "Screen-Time Budget",
        description = "Today's foreground usage across all apps vs your daily target",
        defaultSpanCols = 3,
        defaultSpanRows = 2
    ),
    USAGE_INSIGHTS(
        displayName = "Usage Insights",
        description = "Colourful time, app opens, rhythm and trend charts in separate tabs",
        defaultSpanCols = 4,
        defaultSpanRows = 3
    ),
    WIDGET_STACK(
        displayName = "Widget Stack",
        description = "Swipeable container holding built-in & 3rd-party widgets",
        defaultSpanCols = 4,
        defaultSpanRows = 2
    ),
    TAP_COUNTER(
        displayName = "Tap Counter",
        description = "Tap anywhere on the pad to count up, with a quick reset button",
        defaultSpanCols = 2,
        defaultSpanRows = 2
    ),
    HABIT_TRACKER(
        displayName = "Habit Tracker",
        description = "Compact habit grid with green check or red uncheck marks",
        defaultSpanCols = 3,
        defaultSpanRows = 2
    ),
    CALENDAR_AGENDA(
        displayName = "Calendar",
        description = "Month grid, horizontal day strip or sorted month events list",
        defaultSpanCols = 4,
        defaultSpanRows = 2
    ),
    QUICK_CONTACTS(
        displayName = "Priority Contacts",
        description = "Quick-call and message your favorite people",
        defaultSpanCols = 3,
        defaultSpanRows = 1
    ),
    DAILY_QUOTE(
        displayName = "Daily Quote",
        description = "Daily rotating quote or mantra from a curated & custom list",
        defaultSpanCols = 3,
        defaultSpanRows = 2
    ),
    COFFEE_TRACKER(
        displayName = "Coffee Tracker",
        description = "Count cups for people or brews with an animated teddy celebration",
        defaultSpanCols = 3,
        defaultSpanRows = 2
    ),
    BUDDY_PLAYGROUND(
        displayName = "Buddy Playground",
        description = "Interactive animated Teddy Buddy with coffee mode, mischief & nap time",
        defaultSpanCols = 3,
        defaultSpanRows = 2
    )
}

/**
 * Visual cover style for a folder icon on the home screen or dock.
 */
enum class FolderCoverStyle(val displayName: String) {
    PREVIEW_GRID("App Preview"),
    GLYPH("Minimalist Glyph"),
    CUSTOM_ICON("App Icon Cover"),
    ROTARY_DIAL("Rotary Dial")
}

/**
 * Persisted placement of an app or folder on either the home grid or persistent dock,
 * scoped independently per [DeviceFormFactor].
 */
@Entity(tableName = "home_placements")
data class HomePlacementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val formFactor: String,
    val container: String,
    val pageIndex: Int,
    val column: Int,
    val row: Int,
    val dockSlot: Int,
    val packageName: String,
    val activityName: String,
    val userSerial: Long,
    val customLabel: String? = null,
    val itemType: String = PlacementItemType.APP.name,
    val folderId: Long? = null,
    val spanCols: Int = 1,
    val spanRows: Int = 1,
    val appWidgetId: Int = -1,
    val builtinWidgetType: String? = null,
    val widgetConfigJson: String? = null
)

/**
 * Persisted typed quick note belonging to a Scribble Pad widget placement.
 */
@Entity(tableName = "scribble_notes")
data class ScribbleNoteEntity(
    @PrimaryKey val placementId: Long,
    val content: String,
    val updatedAtEpochMs: Long
)

/**
 * Folder definition storing title, cover style, and independent popup grid sizing.
 */
@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val coverStyle: String = FolderCoverStyle.PREVIEW_GRID.name,
    val glyphKey: String? = null,
    val customCoverAppKey: String? = null,
    val popupColumns: Int = 3,
    val popupRows: Int = 3,
    val folderShape: String = "ROUNDED",
    val backgroundStyle: String = "THEME_DEFAULT",
    val customBgColorArgb: Long? = null
)

/**
 * Ordered app or pinned-shortcut membership inside a folder.
 */
@Entity(tableName = "folder_items")
data class FolderItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val folderId: Long,
    val packageName: String,
    val activityName: String,
    val userSerial: Long,
    val sortOrder: Int,
    val itemType: String = PlacementItemType.APP.name,
    val customLabel: String? = null
)

/**
 * User-visible drawer category (auto-seeded from Android categories or user-created).
 */
@Entity(tableName = "app_categories")
data class AppCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val systemKey: String? = null,
    val sortOrder: Int = 0,
    val iconKey: String? = null
)

/**
 * Per-app overrides for drawer category assignment, hidden state, and custom icon/label.
 * [appKey] format: "<userSerial>:<packageName>/<activityName>".
 */
@Entity(tableName = "app_overrides")
data class AppOverrideEntity(
    @PrimaryKey val appKey: String,
    val categoryId: Long? = null,
    val isHidden: Boolean = false,
    val customIconPack: String? = null,
    val customIconDrawable: String? = null,
    val customLabel: String? = null
)

/**
 * Ordered child widget hosted inside a [BuiltinWidgetType.WIDGET_STACK] home container.
 */
@Entity(tableName = "widget_stack_items")
data class WidgetStackItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val stackPlacementId: Long,
    val sortOrder: Int,
    val itemType: String,
    val packageName: String = "",
    val activityName: String = "",
    val appWidgetId: Int = -1,
    val builtinWidgetType: String? = null,
    val widgetConfigJson: String? = null
)
