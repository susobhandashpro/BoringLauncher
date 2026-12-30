package com.susobhandash.boringlauncher.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.susobhandash.boringlauncher.core.model.AppTimeLimitCodec
import com.susobhandash.boringlauncher.core.model.AppTimeLimitRule
import com.susobhandash.boringlauncher.core.model.AutoMinimalRule
import com.susobhandash.boringlauncher.core.model.DailyChecklistItem
import com.susobhandash.boringlauncher.core.model.DeviceFormFactor
import com.susobhandash.boringlauncher.core.model.DeviceProfileDefaults
import com.susobhandash.boringlauncher.core.model.DockBackgroundPreset
import com.susobhandash.boringlauncher.core.model.DockCornerPreset
import com.susobhandash.boringlauncher.core.model.DockStylePreset
import com.susobhandash.boringlauncher.core.model.DrawerFolderPreviewGrid
import com.susobhandash.boringlauncher.core.model.DrawerViewMode
import com.susobhandash.boringlauncher.core.model.FontFamilyPreset
import com.susobhandash.boringlauncher.core.model.GridSpec
import com.susobhandash.boringlauncher.core.model.IconShapePreset
import com.susobhandash.boringlauncher.core.model.LauncherMode
import com.susobhandash.boringlauncher.core.model.MinimalAppearance
import com.susobhandash.boringlauncher.core.model.MinimalChecklistCodec
import com.susobhandash.boringlauncher.core.model.MinimalDestination
import com.susobhandash.boringlauncher.core.model.MinimalPreferences
import com.susobhandash.boringlauncher.core.model.NeonAccentPreset
import com.susobhandash.boringlauncher.core.model.PinHashHelper
import com.susobhandash.boringlauncher.core.model.StopwatchState
import com.susobhandash.boringlauncher.core.model.SurfaceStyle
import com.susobhandash.boringlauncher.core.model.FocusSessionState
import com.susobhandash.boringlauncher.core.model.VolumeStreamTarget
import com.susobhandash.boringlauncher.core.model.WallpaperScheduleMode
import com.susobhandash.boringlauncher.core.model.WallpaperSourceMode
import com.susobhandash.boringlauncher.core.model.WallpaperTarget
import com.susobhandash.boringlauncher.ui.widgets.ShelfChecklistCodec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "boring_launcher_prefs"
)

/**
 * Persisted launcher preferences covering per-device grids, gestures, and Phase 3 visual customization.
 */
data class LauncherPreferences(
    val reducedEffects: Boolean = false,
    val compactDrawerLabels: Boolean = false,
    val surfaceStyle: SurfaceStyle = SurfaceStyle.MINIMALIST,
    val phoneGrid: GridSpec = DeviceProfileDefaults.defaultPhoneGrid,
    val tabletGrid: GridSpec = DeviceProfileDefaults.defaultTabletGrid,
    val tabletLandscapeGrid: GridSpec = DeviceProfileDefaults.defaultTabletLandscapeGrid,
    val tabletLandscapeSeeded: Boolean = false,
    val doubleTapToLockEnabled: Boolean = true,
    val swipeDownNotificationsEnabled: Boolean = true,
    val iconPackPackage: String? = null,
    val useSeparateDrawerIconPack: Boolean = false,
    val drawerIconPackPackage: String? = null,
    val themedIconsEnabled: Boolean = false,
    val matchIconsToTheme: Boolean = true,
    val iconShape: IconShapePreset = IconShapePreset.DEFAULT,
    val iconScale: Float = 1.0f,
    val drawerIconScale: Float = 1.0f,
    val fontPreset: FontFamilyPreset = FontFamilyPreset.SYSTEM,
    val customFontName: String? = null,
    val fontScale: Float = 1.0f,
    val showHomeLabels: Boolean = true,
    val wallpaperEngineEnabled: Boolean = false,
    val wallpaperSourceMode: WallpaperSourceMode = WallpaperSourceMode.MANUAL,
    val wallpaperFolderUri: String? = null,
    val wallpaperFolderName: String? = null,
    val wallpaperMuzeiAuthority: String? = null,
    val wallpaperMuzeiLabel: String? = null,
    val wallpaperScheduleMode: WallpaperScheduleMode = WallpaperScheduleMode.DAY_NIGHT,
    val wallpaperIntervalHours: Int = 6,
    val wallpaperTarget: WallpaperTarget = WallpaperTarget.BOTH,
    val wallpaperScrimAlpha: Float = 0.0f,
    val wallpaperBlurDp: Float = 0.0f,
    val adaptiveSmokedFrost: Boolean = false,
    val wallpaperLastSlot: String? = null,
    val wallpaperLastIndex: Int = -1,
    val wallpaperLastAppliedEpochMs: Long = 0L,
    val wallpaperLastSystemId: Int = -1,
    val dockEnabled: Boolean = true,
    val dockStyle: DockStylePreset = DockStylePreset.EDGE_SHELF,
    val dockBackground: DockBackgroundPreset = DockBackgroundPreset.THEME_DEFAULT,
    val dockOpacity: Float = 0.65f,
    val dockCorners: DockCornerPreset = DockCornerPreset.SOFT,
    val dockShowLabels: Boolean = false,
    val drawerViewMode: DrawerViewMode = DrawerViewMode.ALPHABETICAL,
    val drawerFolderPreviewGrid: DrawerFolderPreviewGrid = DrawerFolderPreviewGrid.GRID_2X2,
    val folderPreviewDirectLaunch: Boolean = false,
    val lastDrawerCategoryId: Long? = null,
    val showDrawerCategoryLabels: Boolean = true,
    val neonPrimaryArgb: Long = NeonAccentPreset.ELECTRIC_CYAN.primaryArgb,
    val shelfEnabled: Boolean = true,
    val shelfHiddenCardIds: Set<String> = emptySet(),
    val shelfChecklist: List<DailyChecklistItem> = emptyList(),
    val launcherMode: LauncherMode = LauncherMode.REGULAR,
    val minimal: MinimalPreferences = MinimalPreferences(),
    val autoMinimalRulesEnabled: Boolean = false,
    val autoMinimalRules: List<AutoMinimalRule> = emptyList(),
    val autoMinimalEnteredRuleId: String? = null,
    val autoMinimalPausedSignature: String? = null,
    val hasAppLockPin: Boolean = false,
    val accessibilityAutoPauseEnabled: Boolean = true,
    val accessibilityAutoPausePackages: Set<String> = emptySet(),
    val boringLinkSyncEnabled: Boolean = false
) {
    fun gridFor(formFactor: DeviceFormFactor): GridSpec = when (formFactor) {
        DeviceFormFactor.PHONE -> phoneGrid
        DeviceFormFactor.TABLET -> tabletGrid
        DeviceFormFactor.TABLET_LANDSCAPE -> tabletLandscapeGrid
    }
}

/**
 * DataStore-backed repository for launcher-wide visual and per-device layout preferences.
 */
class LauncherPreferencesRepository(private val context: Context) {

    val preferences: Flow<LauncherPreferences> = context.launcherDataStore.data.map { prefs ->
        val surfaceStyle = prefs[KEY_SURFACE_STYLE]
            ?.let { raw -> SurfaceStyle.entries.firstOrNull { it.name == raw } }
            ?: SurfaceStyle.MINIMALIST

        val phoneGrid = GridSpec(
            columns = prefs[KEY_PHONE_COLUMNS] ?: DeviceProfileDefaults.defaultPhoneGrid.columns,
            rows = prefs[KEY_PHONE_ROWS] ?: DeviceProfileDefaults.defaultPhoneGrid.rows,
            dockCapacity = prefs[KEY_PHONE_DOCK] ?: GridSpec.PHONE_DOCK_CAPACITY,
            pageCount = prefs[KEY_PHONE_PAGES] ?: GridSpec.DEFAULT_PAGE_COUNT
        )

        val tabletGrid = GridSpec(
            columns = prefs[KEY_TABLET_COLUMNS] ?: DeviceProfileDefaults.defaultTabletGrid.columns,
            rows = prefs[KEY_TABLET_ROWS] ?: DeviceProfileDefaults.defaultTabletGrid.rows,
            dockCapacity = prefs[KEY_TABLET_DOCK] ?: GridSpec.TABLET_DOCK_CAPACITY,
            pageCount = prefs[KEY_TABLET_PAGES] ?: GridSpec.DEFAULT_PAGE_COUNT
        )

        val tabletLandscapeGrid = GridSpec(
            columns = prefs[KEY_TABLET_LAND_COLUMNS] ?: maxOf(tabletGrid.columns, DeviceProfileDefaults.defaultTabletLandscapeGrid.columns),
            rows = prefs[KEY_TABLET_LAND_ROWS] ?: minOf(tabletGrid.rows, 8),
            dockCapacity = prefs[KEY_TABLET_LAND_DOCK] ?: tabletGrid.dockCapacity,
            pageCount = prefs[KEY_TABLET_LAND_PAGES] ?: tabletGrid.pageCount
        )

        val iconShape = prefs[KEY_ICON_SHAPE]
            ?.let { raw -> IconShapePreset.entries.firstOrNull { it.name == raw } }
            ?: IconShapePreset.DEFAULT

        val fontPreset = prefs[KEY_FONT_PRESET]
            ?.let { raw -> FontFamilyPreset.entries.firstOrNull { it.name == raw } }
            ?: FontFamilyPreset.SYSTEM

        val wallpaperSourceMode = prefs[KEY_WALLPAPER_SOURCE_MODE]
            ?.let { raw -> WallpaperSourceMode.entries.firstOrNull { it.name == raw } }
            ?: if (!prefs[KEY_WALLPAPER_FOLDER_URI].isNullOrBlank()) {
                WallpaperSourceMode.LOCAL_FOLDER
            } else {
                WallpaperSourceMode.MANUAL
            }

        val scheduleMode = prefs[KEY_WALLPAPER_MODE]
            ?.let { raw -> WallpaperScheduleMode.entries.firstOrNull { it.name == raw } }
            ?: WallpaperScheduleMode.DAY_NIGHT

        val target = prefs[KEY_WALLPAPER_TARGET]
            ?.let { raw -> WallpaperTarget.entries.firstOrNull { it.name == raw } }
            ?: WallpaperTarget.BOTH

        val dockStyle = prefs[KEY_DOCK_STYLE]
            ?.let { raw -> DockStylePreset.entries.firstOrNull { it.name == raw } }
            ?: DockStylePreset.EDGE_SHELF

        val dockBackground = prefs[KEY_DOCK_BG]
            ?.let { raw -> DockBackgroundPreset.entries.firstOrNull { it.name == raw } }
            ?: DockBackgroundPreset.THEME_DEFAULT

        val dockCorners = prefs[KEY_DOCK_CORNERS]
            ?.let { raw -> DockCornerPreset.entries.firstOrNull { it.name == raw } }
            ?: DockCornerPreset.SOFT

        val drawerViewMode = prefs[KEY_DRAWER_VIEW_MODE]
            ?.let { raw -> DrawerViewMode.entries.firstOrNull { it.name == raw } }
            ?: DrawerViewMode.ALPHABETICAL

        val drawerFolderPreviewGrid = prefs[KEY_DRAWER_FOLDER_PREVIEW_GRID]
            ?.let { raw -> DrawerFolderPreviewGrid.entries.firstOrNull { it.name == raw } }
            ?: DrawerFolderPreviewGrid.GRID_2X2

        val launcherMode = prefs[KEY_LAUNCHER_MODE]
            ?.let { raw -> LauncherMode.entries.firstOrNull { it.name == raw } }
            ?: LauncherMode.REGULAR

        val minimalAppearance = prefs[KEY_MINIMAL_APPEARANCE]
            ?.let { raw -> MinimalAppearance.entries.firstOrNull { it.name == raw } }
            ?: MinimalAppearance.DARK

        val minimalScreen = prefs[KEY_MINIMAL_ACTIVE_SCREEN]
            ?.let { raw -> MinimalDestination.entries.firstOrNull { it.name == raw } }
            ?: MinimalDestination.CLOCK_SOUND

        val minimalStream = prefs[KEY_MINIMAL_VOLUME_STREAM]
            ?.let { raw -> VolumeStreamTarget.entries.firstOrNull { it.name == raw } }
            ?: VolumeStreamTarget.MEDIA

        val minimalPrefs = MinimalPreferences(
            appearance = minimalAppearance,
            activeScreen = minimalScreen,
            essentialsCapacity = if (prefs[KEY_MINIMAL_ESSENTIALS_CAP] == 9) 9 else 6,
            essentialSlots = MinimalPreferences.decodeSlots(prefs[KEY_MINIMAL_ESSENTIAL_SLOTS]),
            calculatorAppKey = prefs[KEY_MINIMAL_CALCULATOR_APP]?.takeIf { it.isNotBlank() },
            volumeStream = minimalStream,
            stopwatch = StopwatchState.parse(prefs[KEY_MINIMAL_STOPWATCH_JSON]),
            focus = FocusSessionState.parse(prefs[KEY_MINIMAL_FOCUS_JSON]),
            dailyChecklist = MinimalChecklistCodec.decode(prefs[KEY_MINIMAL_CHECKLIST]),
            appTimeLimits = AppTimeLimitCodec.decode(prefs[KEY_MINIMAL_APP_LIMITS])
        )

        LauncherPreferences(
            surfaceStyle = surfaceStyle,
            reducedEffects = prefs[KEY_REDUCED_EFFECTS] ?: false,
            compactDrawerLabels = prefs[KEY_COMPACT_DRAWER_LABELS] ?: false,
            phoneGrid = phoneGrid,
            tabletGrid = tabletGrid,
            tabletLandscapeGrid = tabletLandscapeGrid,
            tabletLandscapeSeeded = prefs[KEY_TABLET_LAND_SEEDED] ?: false,
            doubleTapToLockEnabled = prefs[KEY_DOUBLE_TAP_LOCK] ?: true,
            swipeDownNotificationsEnabled = prefs[KEY_SWIPE_DOWN_NOTIFS] ?: true,
            iconPackPackage = prefs[KEY_ICON_PACK]?.takeIf { it.isNotBlank() },
            useSeparateDrawerIconPack = prefs[KEY_SEPARATE_DRAWER_ICON_PACK] ?: false,
            drawerIconPackPackage = prefs[KEY_DRAWER_ICON_PACK]?.takeIf { it.isNotBlank() },
            themedIconsEnabled = prefs[KEY_THEMED_ICONS] ?: false,
            matchIconsToTheme = prefs[KEY_MATCH_ICONS_TO_THEME] ?: true,
            iconShape = iconShape,
            iconScale = (prefs[KEY_ICON_SCALE] ?: 1.0f).coerceIn(0.75f, 1.25f),
            drawerIconScale = (prefs[KEY_DRAWER_ICON_SCALE] ?: prefs[KEY_ICON_SCALE] ?: 1.0f).coerceIn(0.75f, 1.25f),
            fontPreset = fontPreset,
            customFontName = prefs[KEY_CUSTOM_FONT_NAME]?.takeIf { it.isNotBlank() },
            fontScale = (prefs[KEY_FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.25f),
            showHomeLabels = prefs[KEY_SHOW_HOME_LABELS] ?: true,
            wallpaperEngineEnabled = prefs[KEY_WALLPAPER_ENABLED] ?: false,
            wallpaperSourceMode = wallpaperSourceMode,
            wallpaperFolderUri = prefs[KEY_WALLPAPER_FOLDER_URI]?.takeIf { it.isNotBlank() },
            wallpaperFolderName = prefs[KEY_WALLPAPER_FOLDER_NAME]?.takeIf { it.isNotBlank() },
            wallpaperMuzeiAuthority = prefs[KEY_WALLPAPER_MUZEI_AUTH]?.takeIf { it.isNotBlank() },
            wallpaperMuzeiLabel = prefs[KEY_WALLPAPER_MUZEI_LABEL]?.takeIf { it.isNotBlank() },
            wallpaperScheduleMode = scheduleMode,
            wallpaperIntervalHours = (prefs[KEY_WALLPAPER_INTERVAL_HOURS] ?: 6).coerceIn(1, 24),
            wallpaperTarget = target,
            wallpaperScrimAlpha = (prefs[KEY_WALLPAPER_SCRIM] ?: 0.0f).coerceIn(0.0f, 0.55f),
            wallpaperBlurDp = (prefs[KEY_WALLPAPER_BLUR_DP] ?: 0.0f).coerceIn(0.0f, 25.0f),
            adaptiveSmokedFrost = prefs[KEY_ADAPTIVE_SMOKED_FROST] ?: false,
            wallpaperLastSlot = prefs[KEY_WALLPAPER_LAST_SLOT],
            wallpaperLastIndex = prefs[KEY_WALLPAPER_LAST_INDEX] ?: -1,
            wallpaperLastAppliedEpochMs = prefs[KEY_WALLPAPER_LAST_APPLIED_MS] ?: 0L,
            wallpaperLastSystemId = prefs[KEY_WALLPAPER_LAST_SYSTEM_ID] ?: -1,
            dockEnabled = prefs[KEY_DOCK_ENABLED] ?: true,
            dockStyle = dockStyle,
            dockBackground = dockBackground,
            dockOpacity = (prefs[KEY_DOCK_OPACITY] ?: 0.65f).coerceIn(0.20f, 0.98f),
            dockCorners = dockCorners,
            dockShowLabels = prefs[KEY_DOCK_SHOW_LABELS] ?: false,
            drawerViewMode = drawerViewMode,
            drawerFolderPreviewGrid = drawerFolderPreviewGrid,
            folderPreviewDirectLaunch = prefs[KEY_FOLDER_PREVIEW_DIRECT_LAUNCH] ?: false,
            lastDrawerCategoryId = prefs[KEY_DRAWER_LAST_CATEGORY_ID]?.takeIf { it >= 0L },
            showDrawerCategoryLabels = prefs[KEY_DRAWER_CATEGORY_LABELS] ?: true,
            neonPrimaryArgb = prefs[KEY_NEON_PRIMARY_ARGB] ?: NeonAccentPreset.ELECTRIC_CYAN.primaryArgb,
            shelfEnabled = prefs[KEY_SHELF_ENABLED] ?: true,
            shelfHiddenCardIds = prefs[KEY_SHELF_HIDDEN_CARDS]
                ?.split(',')
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.toSet()
                ?: emptySet(),
            shelfChecklist = ShelfChecklistCodec.decode(prefs[KEY_SHELF_CHECKLIST]),
            launcherMode = launcherMode,
            minimal = minimalPrefs,
            autoMinimalRulesEnabled = prefs[KEY_AUTO_MINIMAL_ENABLED] ?: false,
            autoMinimalRules = AutoMinimalRule.decodeList(prefs[KEY_AUTO_MINIMAL_RULES_JSON]),
            autoMinimalEnteredRuleId = prefs[KEY_AUTO_MINIMAL_ENTERED_RULE]?.takeIf { it.isNotBlank() },
            autoMinimalPausedSignature = prefs[KEY_AUTO_MINIMAL_PAUSED_SIG]?.takeIf { it.isNotBlank() },
            hasAppLockPin = !prefs[KEY_APP_LOCK_PIN_HASH].isNullOrBlank() &&
                !prefs[KEY_APP_LOCK_PIN_SALT].isNullOrBlank(),
            accessibilityAutoPauseEnabled = prefs[KEY_ACCESSIBILITY_AUTO_PAUSE_ENABLED] ?: true,
            accessibilityAutoPausePackages = prefs[KEY_ACCESSIBILITY_AUTO_PAUSE_PACKAGES]
                ?.split(',')
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.toSet()
                ?: emptySet(),
            boringLinkSyncEnabled = prefs[KEY_BORING_LINK_SYNC_ENABLED] ?: false
        )
    }

    suspend fun setReducedEffects(enabled: Boolean) {
        context.launcherDataStore.edit { it[KEY_REDUCED_EFFECTS] = enabled }
    }
    suspend fun setCompactDrawerLabels(enabled: Boolean) {
        context.launcherDataStore.edit { it[KEY_COMPACT_DRAWER_LABELS] = enabled }
    }

    suspend fun setSurfaceStyle(style: SurfaceStyle) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_SURFACE_STYLE] = style.name
        }
    }

    suspend fun setDoubleTapToLock(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_DOUBLE_TAP_LOCK] = enabled
        }
    }

    suspend fun setSwipeDownNotifications(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_SWIPE_DOWN_NOTIFS] = enabled
        }
    }

    suspend fun setAccessibilityAutoPauseEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_ACCESSIBILITY_AUTO_PAUSE_ENABLED] = enabled
        }
    }

    suspend fun setBoringLinkSyncEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_BORING_LINK_SYNC_ENABLED] = enabled
        }
    }

    suspend fun setAccessibilityAutoPausePackages(packages: Set<String>) {
        context.launcherDataStore.edit { prefs ->
            val sanitized = packages.map { it.trim() }.filter { it.isNotEmpty() }.toSortedSet()
            if (sanitized.isEmpty()) {
                prefs.remove(KEY_ACCESSIBILITY_AUTO_PAUSE_PACKAGES)
            } else {
                prefs[KEY_ACCESSIBILITY_AUTO_PAUSE_PACKAGES] = sanitized.joinToString(",")
            }
        }
    }

    suspend fun setIconPackPackage(packageName: String?) {
        context.launcherDataStore.edit { prefs ->
            if (packageName.isNullOrBlank()) {
                prefs.remove(KEY_ICON_PACK)
            } else {
                prefs[KEY_ICON_PACK] = packageName
            }
        }
    }

    suspend fun setUseSeparateDrawerIconPack(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_SEPARATE_DRAWER_ICON_PACK] = enabled
        }
    }

    suspend fun setDrawerIconPackPackage(packageName: String?) {
        context.launcherDataStore.edit { prefs ->
            if (packageName.isNullOrBlank()) {
                prefs.remove(KEY_DRAWER_ICON_PACK)
            } else {
                prefs[KEY_DRAWER_ICON_PACK] = packageName
            }
        }
    }

    suspend fun setThemedIconsEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_THEMED_ICONS] = enabled
        }
    }

    suspend fun setMatchIconsToTheme(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_MATCH_ICONS_TO_THEME] = enabled
        }
    }

    suspend fun setIconShape(shape: IconShapePreset) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_ICON_SHAPE] = shape.name
        }
    }

    suspend fun setIconScale(scale: Float) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_ICON_SCALE] = scale.coerceIn(0.75f, 1.25f)
        }
    }

    suspend fun setDrawerIconScale(scale: Float) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_DRAWER_ICON_SCALE] = scale.coerceIn(0.75f, 1.25f)
        }
    }

    suspend fun setFontPreset(preset: FontFamilyPreset, customFontName: String? = null) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_FONT_PRESET] = preset.name
            if (customFontName != null) {
                prefs[KEY_CUSTOM_FONT_NAME] = customFontName
            }
        }
    }

    suspend fun setFontScale(scale: Float) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_FONT_SCALE] = scale.coerceIn(0.85f, 1.25f)
        }
    }

    suspend fun setShowHomeLabels(show: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_SHOW_HOME_LABELS] = show
        }
    }

    suspend fun setWallpaperEngineEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_WALLPAPER_ENABLED] = enabled
        }
    }

    suspend fun setWallpaperFolder(uri: String?, folderName: String?) {
        context.launcherDataStore.edit { prefs ->
            if (uri.isNullOrBlank()) {
                prefs.remove(KEY_WALLPAPER_FOLDER_URI)
                prefs.remove(KEY_WALLPAPER_FOLDER_NAME)
            } else {
                prefs[KEY_WALLPAPER_FOLDER_URI] = uri
                if (!folderName.isNullOrBlank()) {
                    prefs[KEY_WALLPAPER_FOLDER_NAME] = folderName
                }
                prefs[KEY_WALLPAPER_SOURCE_MODE] = WallpaperSourceMode.LOCAL_FOLDER.name
            }
            prefs.remove(KEY_WALLPAPER_LAST_SLOT)
            prefs[KEY_WALLPAPER_LAST_INDEX] = -1
            prefs[KEY_WALLPAPER_LAST_APPLIED_MS] = 0L
        }
    }

    suspend fun setWallpaperScheduleMode(mode: WallpaperScheduleMode) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_WALLPAPER_MODE] = mode.name
        }
    }

    suspend fun setWallpaperIntervalHours(hours: Int) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_WALLPAPER_INTERVAL_HOURS] = hours.coerceIn(1, 24)
        }
    }

    suspend fun setWallpaperTarget(target: WallpaperTarget) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_WALLPAPER_TARGET] = target.name
        }
    }

    suspend fun setWallpaperScrimAlpha(alpha: Float) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_WALLPAPER_SCRIM] = alpha.coerceIn(0.0f, 0.55f)
        }
    }

    suspend fun setWallpaperBlurDp(blurDp: Float) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_WALLPAPER_BLUR_DP] = blurDp.coerceIn(0.0f, 25.0f)
        }
    }

    suspend fun setAdaptiveSmokedFrost(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_ADAPTIVE_SMOKED_FROST] = enabled
        }
    }

    suspend fun setWallpaperSourceMode(mode: WallpaperSourceMode) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_WALLPAPER_SOURCE_MODE] = mode.name
            if (mode == WallpaperSourceMode.MANUAL) {
                prefs[KEY_WALLPAPER_ENABLED] = false
            }
            prefs.remove(KEY_WALLPAPER_LAST_SLOT)
            prefs[KEY_WALLPAPER_LAST_INDEX] = -1
            prefs[KEY_WALLPAPER_LAST_APPLIED_MS] = 0L
        }
    }

    suspend fun setWallpaperMuzeiProvider(authority: String?, label: String?) {
        context.launcherDataStore.edit { prefs ->
            if (authority.isNullOrBlank()) {
                prefs.remove(KEY_WALLPAPER_MUZEI_AUTH)
                prefs.remove(KEY_WALLPAPER_MUZEI_LABEL)
            } else {
                prefs[KEY_WALLPAPER_MUZEI_AUTH] = authority
                prefs[KEY_WALLPAPER_MUZEI_LABEL] = label ?: authority
                prefs[KEY_WALLPAPER_SOURCE_MODE] = WallpaperSourceMode.MUZEI_PROVIDER.name
            }
            prefs.remove(KEY_WALLPAPER_LAST_SLOT)
            prefs[KEY_WALLPAPER_LAST_INDEX] = -1
            prefs[KEY_WALLPAPER_LAST_APPLIED_MS] = 0L
        }
    }

    suspend fun recordWallpaperApplied(
        slot: String?,
        index: Int,
        appliedAtEpochMs: Long,
        systemWallpaperId: Int? = null
    ) {
        context.launcherDataStore.edit { prefs ->
            if (slot != null) prefs[KEY_WALLPAPER_LAST_SLOT] = slot else prefs.remove(KEY_WALLPAPER_LAST_SLOT)
            prefs[KEY_WALLPAPER_LAST_INDEX] = index
            prefs[KEY_WALLPAPER_LAST_APPLIED_MS] = appliedAtEpochMs
            if (systemWallpaperId != null && systemWallpaperId > 0) {
                prefs[KEY_WALLPAPER_LAST_SYSTEM_ID] = systemWallpaperId
            }
        }
    }

    suspend fun resetWallpaperToManual(newSystemWallpaperId: Int) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_WALLPAPER_SOURCE_MODE] = WallpaperSourceMode.MANUAL.name
            prefs[KEY_WALLPAPER_ENABLED] = false
            prefs.remove(KEY_WALLPAPER_LAST_SLOT)
            prefs[KEY_WALLPAPER_LAST_INDEX] = -1
            prefs[KEY_WALLPAPER_LAST_APPLIED_MS] = 0L
            if (newSystemWallpaperId > 0) {
                prefs[KEY_WALLPAPER_LAST_SYSTEM_ID] = newSystemWallpaperId
            }
        }
    }

    suspend fun updateWallpaperLastSystemId(systemWallpaperId: Int) {
        if (systemWallpaperId <= 0) return
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_WALLPAPER_LAST_SYSTEM_ID] = systemWallpaperId
        }
    }

    suspend fun setDockEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_DOCK_ENABLED] = enabled
        }
    }

    suspend fun setDockStyle(style: DockStylePreset) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_DOCK_STYLE] = style.name
        }
    }

    suspend fun setDockBackground(background: DockBackgroundPreset) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_DOCK_BG] = background.name
        }
    }

    suspend fun setDockOpacity(opacity: Float) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_DOCK_OPACITY] = opacity.coerceIn(0.20f, 0.98f)
        }
    }

    suspend fun setDockCorners(corners: DockCornerPreset) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_DOCK_CORNERS] = corners.name
        }
    }

    suspend fun setDockShowLabels(show: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_DOCK_SHOW_LABELS] = show
        }
    }

    suspend fun setDrawerViewMode(mode: DrawerViewMode) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_DRAWER_VIEW_MODE] = mode.name
        }
    }

    suspend fun setDrawerFolderPreviewGrid(grid: DrawerFolderPreviewGrid) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_DRAWER_FOLDER_PREVIEW_GRID] = grid.name
        }
    }

    suspend fun setFolderPreviewDirectLaunch(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_FOLDER_PREVIEW_DIRECT_LAUNCH] = enabled
        }
    }

    suspend fun setLastDrawerCategoryId(categoryId: Long?) {
        context.launcherDataStore.edit { prefs ->
            if (categoryId == null) {
                prefs.remove(KEY_DRAWER_LAST_CATEGORY_ID)
            } else {
                prefs[KEY_DRAWER_LAST_CATEGORY_ID] = categoryId
            }
        }
    }

    suspend fun setShowDrawerCategoryLabels(show: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_DRAWER_CATEGORY_LABELS] = show
        }
    }

    suspend fun setNeonPrimaryArgb(argb: Long) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_NEON_PRIMARY_ARGB] = argb
        }
    }

    suspend fun setShelfEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_SHELF_ENABLED] = enabled
        }
    }

    suspend fun setShelfCardHidden(cardId: String, hidden: Boolean) {
        context.launcherDataStore.edit { prefs ->
            val current = prefs[KEY_SHELF_HIDDEN_CARDS]
                ?.split(',')
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.toMutableSet()
                ?: mutableSetOf()
            if (hidden) current += cardId else current -= cardId
            prefs[KEY_SHELF_HIDDEN_CARDS] = current.joinToString(",")
        }
    }

    suspend fun setLauncherMode(mode: LauncherMode) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_LAUNCHER_MODE] = mode.name
        }
    }

    suspend fun setMinimalAppearance(appearance: MinimalAppearance) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_MINIMAL_APPEARANCE] = appearance.name
        }
    }

    suspend fun setMinimalActiveScreen(screen: MinimalDestination) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_MINIMAL_ACTIVE_SCREEN] = screen.name
        }
    }

    suspend fun setMinimalEssentialsCapacity(capacity: Int) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_MINIMAL_ESSENTIALS_CAP] = if (capacity == 9) 9 else 6
        }
    }

    suspend fun setMinimalEssentialSlot(index: Int, appKey: String?) {
        if (index !in 0 until MinimalPreferences.MAX_SLOTS) return
        context.launcherDataStore.edit { prefs ->
            val current = MinimalPreferences.decodeSlots(prefs[KEY_MINIMAL_ESSENTIAL_SLOTS]).toMutableList()
            current[index] = appKey?.trim().orEmpty()
            prefs[KEY_MINIMAL_ESSENTIAL_SLOTS] = MinimalPreferences.encodeSlots(current)
        }
    }

    suspend fun setMinimalCalculatorAppKey(appKey: String?) {
        context.launcherDataStore.edit { prefs ->
            if (appKey.isNullOrBlank()) {
                prefs.remove(KEY_MINIMAL_CALCULATOR_APP)
            } else {
                prefs[KEY_MINIMAL_CALCULATOR_APP] = appKey
            }
        }
    }

    suspend fun setMinimalVolumeStream(stream: VolumeStreamTarget) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_MINIMAL_VOLUME_STREAM] = stream.name
        }
    }

    suspend fun setMinimalStopwatch(state: StopwatchState) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_MINIMAL_STOPWATCH_JSON] = state.toJson()
        }
    }

    suspend fun setMinimalFocus(state: FocusSessionState) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_MINIMAL_FOCUS_JSON] = state.toJson()
            if (state.isActive) {
                prefs[KEY_MINIMAL_ACTIVE_SCREEN] = MinimalDestination.FOCUS.name
            }
        }
    }

    suspend fun setMinimalDailyChecklist(items: List<DailyChecklistItem>) {
        context.launcherDataStore.edit { prefs ->
            val sanitized = items
                .mapNotNull { item ->
                    val trimmed = item.text.trim()
                    if (trimmed.isEmpty()) null else item.copy(text = trimmed)
                }
                .take(MinimalChecklistCodec.MAX_ITEMS)
            if (sanitized.isEmpty()) {
                prefs.remove(KEY_MINIMAL_CHECKLIST)
            } else {
                prefs[KEY_MINIMAL_CHECKLIST] = MinimalChecklistCodec.encode(sanitized)
            }
        }
    }

    suspend fun setShelfChecklist(items: List<DailyChecklistItem>) {
        context.launcherDataStore.edit { prefs ->
            val sanitized = ShelfChecklistCodec.sanitize(items)
            if (sanitized.isEmpty()) {
                prefs.remove(KEY_SHELF_CHECKLIST)
            } else {
                prefs[KEY_SHELF_CHECKLIST] = ShelfChecklistCodec.encode(sanitized)
            }
        }
    }

    suspend fun setMinimalAppTimeLimits(rules: List<AppTimeLimitRule>) {
        context.launcherDataStore.edit { prefs ->
            val sanitized = AppTimeLimitCodec.sanitize(rules)
            if (sanitized.isEmpty()) {
                prefs.remove(KEY_MINIMAL_APP_LIMITS)
            } else {
                prefs[KEY_MINIMAL_APP_LIMITS] = AppTimeLimitCodec.encode(sanitized)
            }
        }
    }

    suspend fun upsertMinimalAppTimeLimit(packageName: String, dailyLimitMinutes: Int) {
        val pkg = packageName.trim()
        if (pkg.isEmpty()) return
        context.launcherDataStore.edit { prefs ->
            val current = AppTimeLimitCodec.decode(prefs[KEY_MINIMAL_APP_LIMITS]).toMutableList()
            current.removeAll { it.packageName == pkg }
            current.add(
                AppTimeLimitRule(
                    packageName = pkg,
                    dailyLimitMinutes = dailyLimitMinutes.coerceIn(
                        AppTimeLimitCodec.MIN_MINUTES,
                        AppTimeLimitCodec.MAX_MINUTES
                    )
                )
            )
            prefs[KEY_MINIMAL_APP_LIMITS] = AppTimeLimitCodec.encode(current)
        }
    }

    suspend fun removeMinimalAppTimeLimit(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val updated = AppTimeLimitCodec.decode(prefs[KEY_MINIMAL_APP_LIMITS])
                .filterNot { it.packageName == packageName }
            if (updated.isEmpty()) {
                prefs.remove(KEY_MINIMAL_APP_LIMITS)
            } else {
                prefs[KEY_MINIMAL_APP_LIMITS] = AppTimeLimitCodec.encode(updated)
            }
        }
    }

    suspend fun setAppLockPin(pin: String): Boolean {
        if (!PinHashHelper.isValidPinFormat(pin)) return false
        val salt = PinHashHelper.generateSaltBase64()
        val hash = PinHashHelper.hashPin(pin, salt)
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_APP_LOCK_PIN_SALT] = salt
            prefs[KEY_APP_LOCK_PIN_HASH] = hash
        }
        return true
    }

    suspend fun verifyAppLockPin(pin: String): Boolean {
        val prefs = context.launcherDataStore.data.first()
        return PinHashHelper.verifyPin(
            pin = pin,
            saltBase64 = prefs[KEY_APP_LOCK_PIN_SALT],
            expectedHashBase64 = prefs[KEY_APP_LOCK_PIN_HASH]
        )
    }

    suspend fun clearAppLockPin() {
        context.launcherDataStore.edit { prefs ->
            prefs.remove(KEY_APP_LOCK_PIN_SALT)
            prefs.remove(KEY_APP_LOCK_PIN_HASH)
        }
    }

    suspend fun exitMinimalToRegular(pausedRuleSignature: String? = null) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_LAUNCHER_MODE] = LauncherMode.REGULAR.name
            prefs[KEY_MINIMAL_FOCUS_JSON] = FocusSessionState().toJson()
            prefs.remove(KEY_AUTO_MINIMAL_ENTERED_RULE)
            if (pausedRuleSignature.isNullOrBlank()) {
                prefs.remove(KEY_AUTO_MINIMAL_PAUSED_SIG)
            } else {
                prefs[KEY_AUTO_MINIMAL_PAUSED_SIG] = pausedRuleSignature
            }
        }
    }

    suspend fun setAutoMinimalRulesEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_AUTO_MINIMAL_ENABLED] = enabled
            if (!enabled) {
                prefs.remove(KEY_AUTO_MINIMAL_ENTERED_RULE)
                prefs.remove(KEY_AUTO_MINIMAL_PAUSED_SIG)
            }
        }
    }

    suspend fun setAutoMinimalRules(rules: List<AutoMinimalRule>) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_AUTO_MINIMAL_RULES_JSON] = AutoMinimalRule.encodeList(rules)
            prefs.remove(KEY_AUTO_MINIMAL_PAUSED_SIG)
        }
    }

    suspend fun applyAutoMinimalRuleEnter(ruleId: String) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_LAUNCHER_MODE] = LauncherMode.MINIMAL.name
            prefs[KEY_AUTO_MINIMAL_ENTERED_RULE] = ruleId
            prefs.remove(KEY_AUTO_MINIMAL_PAUSED_SIG)
        }
    }

    suspend fun applyAutoMinimalRuleExit() {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_LAUNCHER_MODE] = LauncherMode.REGULAR.name
            prefs.remove(KEY_AUTO_MINIMAL_ENTERED_RULE)
            prefs.remove(KEY_AUTO_MINIMAL_PAUSED_SIG)
        }
    }

    suspend fun clearAutoMinimalPausedSignature() {
        context.launcherDataStore.edit { prefs ->
            prefs.remove(KEY_AUTO_MINIMAL_PAUSED_SIG)
        }
    }

    suspend fun updateGridSpec(formFactor: DeviceFormFactor, grid: GridSpec) {
        context.launcherDataStore.edit { prefs ->
            when (formFactor) {
                DeviceFormFactor.PHONE -> {
                    prefs[KEY_PHONE_COLUMNS] = grid.columns
                    prefs[KEY_PHONE_ROWS] = grid.rows
                    prefs[KEY_PHONE_DOCK] = grid.dockCapacity
                    prefs[KEY_PHONE_PAGES] = grid.pageCount
                }
                DeviceFormFactor.TABLET -> {
                    prefs[KEY_TABLET_COLUMNS] = grid.columns
                    prefs[KEY_TABLET_ROWS] = grid.rows
                    prefs[KEY_TABLET_DOCK] = grid.dockCapacity
                    prefs[KEY_TABLET_PAGES] = grid.pageCount
                }
                DeviceFormFactor.TABLET_LANDSCAPE -> {
                    prefs[KEY_TABLET_LAND_COLUMNS] = grid.columns
                    prefs[KEY_TABLET_LAND_ROWS] = grid.rows
                    prefs[KEY_TABLET_LAND_DOCK] = grid.dockCapacity
                    prefs[KEY_TABLET_LAND_PAGES] = grid.pageCount
                    prefs[KEY_TABLET_LAND_SEEDED] = true
                }
            }
        }
    }

    suspend fun setTabletLandscapeSeeded(seeded: Boolean = true) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_TABLET_LAND_SEEDED] = seeded
        }
    }

    suspend fun applyProfileStyleAndGrid(
        formFactor: DeviceFormFactor,
        grid: GridSpec,
        surfaceStyle: SurfaceStyle,
        iconShape: IconShapePreset,
        iconScale: Float,
        drawerIconScale: Float,
        iconPackPackage: String?,
        useSeparateDrawerIconPack: Boolean,
        drawerIconPackPackage: String?,
        themedIconsEnabled: Boolean,
        fontPreset: FontFamilyPreset,
        customFontName: String?,
        fontScale: Float,
        showHomeLabels: Boolean,
        neonPrimaryArgb: Long,
        dockEnabled: Boolean,
        dockStyle: DockStylePreset,
        dockBackground: DockBackgroundPreset,
        dockOpacity: Float,
        dockCorners: DockCornerPreset,
        dockShowLabels: Boolean,
        wallpaperScrimAlpha: Float,
        wallpaperBlurDp: Float,
        adaptiveSmokedFrost: Boolean
    ) {
        context.launcherDataStore.edit { prefs ->
            when (formFactor) {
                DeviceFormFactor.PHONE -> {
                    prefs[KEY_PHONE_COLUMNS] = grid.columns
                    prefs[KEY_PHONE_ROWS] = grid.rows
                    prefs[KEY_PHONE_DOCK] = grid.dockCapacity
                    prefs[KEY_PHONE_PAGES] = grid.pageCount
                }
                DeviceFormFactor.TABLET -> {
                    prefs[KEY_TABLET_COLUMNS] = grid.columns
                    prefs[KEY_TABLET_ROWS] = grid.rows
                    prefs[KEY_TABLET_DOCK] = grid.dockCapacity
                    prefs[KEY_TABLET_PAGES] = grid.pageCount
                }
                DeviceFormFactor.TABLET_LANDSCAPE -> {
                    prefs[KEY_TABLET_LAND_COLUMNS] = grid.columns
                    prefs[KEY_TABLET_LAND_ROWS] = grid.rows
                    prefs[KEY_TABLET_LAND_DOCK] = grid.dockCapacity
                    prefs[KEY_TABLET_LAND_PAGES] = grid.pageCount
                    prefs[KEY_TABLET_LAND_SEEDED] = true
                }
            }
            prefs[KEY_SURFACE_STYLE] = surfaceStyle.name
            prefs[KEY_ICON_SHAPE] = iconShape.name
            prefs[KEY_ICON_SCALE] = iconScale.coerceIn(0.75f, 1.25f)
            prefs[KEY_DRAWER_ICON_SCALE] = drawerIconScale.coerceIn(0.75f, 1.25f)
            if (iconPackPackage.isNullOrBlank()) prefs.remove(KEY_ICON_PACK) else prefs[KEY_ICON_PACK] = iconPackPackage
            prefs[KEY_SEPARATE_DRAWER_ICON_PACK] = useSeparateDrawerIconPack
            if (drawerIconPackPackage.isNullOrBlank()) prefs.remove(KEY_DRAWER_ICON_PACK) else prefs[KEY_DRAWER_ICON_PACK] = drawerIconPackPackage
            prefs[KEY_THEMED_ICONS] = themedIconsEnabled
            prefs[KEY_FONT_PRESET] = fontPreset.name
            if (customFontName.isNullOrBlank()) prefs.remove(KEY_CUSTOM_FONT_NAME) else prefs[KEY_CUSTOM_FONT_NAME] = customFontName
            prefs[KEY_FONT_SCALE] = fontScale.coerceIn(0.85f, 1.25f)
            prefs[KEY_SHOW_HOME_LABELS] = showHomeLabels
            prefs[KEY_NEON_PRIMARY_ARGB] = neonPrimaryArgb
            prefs[KEY_DOCK_ENABLED] = dockEnabled
            prefs[KEY_DOCK_STYLE] = dockStyle.name
            prefs[KEY_DOCK_BG] = dockBackground.name
            prefs[KEY_DOCK_OPACITY] = dockOpacity.coerceIn(0.20f, 0.98f)
            prefs[KEY_DOCK_CORNERS] = dockCorners.name
            prefs[KEY_DOCK_SHOW_LABELS] = dockShowLabels
            prefs[KEY_WALLPAPER_SCRIM] = wallpaperScrimAlpha.coerceIn(0.0f, 0.55f)
            prefs[KEY_WALLPAPER_BLUR_DP] = wallpaperBlurDp.coerceIn(0.0f, 25.0f)
            prefs[KEY_ADAPTIVE_SMOKED_FROST] = adaptiveSmokedFrost
        }
    }

    /**
     * Atomically replaces all DataStore preferences from a parsed backup snapshot.
     */
    suspend fun restoreFromBackup(restored: LauncherPreferences) {
        context.launcherDataStore.edit { prefs ->
            val existingPinHash = prefs[KEY_APP_LOCK_PIN_HASH]
            val existingPinSalt = prefs[KEY_APP_LOCK_PIN_SALT]
            val existingBoringLinkSync = prefs[KEY_BORING_LINK_SYNC_ENABLED]
            prefs.clear()
            if (!existingPinHash.isNullOrBlank() && !existingPinSalt.isNullOrBlank()) {
                prefs[KEY_APP_LOCK_PIN_HASH] = existingPinHash
                prefs[KEY_APP_LOCK_PIN_SALT] = existingPinSalt
            }
            if (existingBoringLinkSync != null) {
                prefs[KEY_BORING_LINK_SYNC_ENABLED] = existingBoringLinkSync
            }
            prefs[KEY_REDUCED_EFFECTS] = restored.reducedEffects
            prefs[KEY_COMPACT_DRAWER_LABELS] = restored.compactDrawerLabels
            prefs[KEY_SURFACE_STYLE] = restored.surfaceStyle.name
            prefs[KEY_PHONE_COLUMNS] = restored.phoneGrid.columns
            prefs[KEY_PHONE_ROWS] = restored.phoneGrid.rows
            prefs[KEY_PHONE_DOCK] = restored.phoneGrid.dockCapacity
            prefs[KEY_PHONE_PAGES] = restored.phoneGrid.pageCount
            prefs[KEY_TABLET_COLUMNS] = restored.tabletGrid.columns
            prefs[KEY_TABLET_ROWS] = restored.tabletGrid.rows
            prefs[KEY_TABLET_DOCK] = restored.tabletGrid.dockCapacity
            prefs[KEY_TABLET_PAGES] = restored.tabletGrid.pageCount
            prefs[KEY_TABLET_LAND_COLUMNS] = restored.tabletLandscapeGrid.columns
            prefs[KEY_TABLET_LAND_ROWS] = restored.tabletLandscapeGrid.rows
            prefs[KEY_TABLET_LAND_DOCK] = restored.tabletLandscapeGrid.dockCapacity
            prefs[KEY_TABLET_LAND_PAGES] = restored.tabletLandscapeGrid.pageCount
            prefs[KEY_TABLET_LAND_SEEDED] = restored.tabletLandscapeSeeded
            prefs[KEY_DOUBLE_TAP_LOCK] = restored.doubleTapToLockEnabled
            prefs[KEY_SWIPE_DOWN_NOTIFS] = restored.swipeDownNotificationsEnabled
            restored.iconPackPackage?.let { prefs[KEY_ICON_PACK] = it }
            prefs[KEY_SEPARATE_DRAWER_ICON_PACK] = restored.useSeparateDrawerIconPack
            restored.drawerIconPackPackage?.let { prefs[KEY_DRAWER_ICON_PACK] = it }
            prefs[KEY_THEMED_ICONS] = restored.themedIconsEnabled
            prefs[KEY_MATCH_ICONS_TO_THEME] = restored.matchIconsToTheme
            prefs[KEY_ICON_SHAPE] = restored.iconShape.name
            prefs[KEY_ICON_SCALE] = restored.iconScale.coerceIn(0.75f, 1.25f)
            prefs[KEY_DRAWER_ICON_SCALE] = restored.drawerIconScale.coerceIn(0.75f, 1.25f)
            prefs[KEY_FONT_PRESET] = restored.fontPreset.name
            restored.customFontName?.let { prefs[KEY_CUSTOM_FONT_NAME] = it }
            prefs[KEY_FONT_SCALE] = restored.fontScale.coerceIn(0.85f, 1.25f)
            prefs[KEY_SHOW_HOME_LABELS] = restored.showHomeLabels
            prefs[KEY_WALLPAPER_ENABLED] = restored.wallpaperEngineEnabled
            prefs[KEY_WALLPAPER_SOURCE_MODE] = restored.wallpaperSourceMode.name
            restored.wallpaperFolderUri?.let { prefs[KEY_WALLPAPER_FOLDER_URI] = it }
            restored.wallpaperFolderName?.let { prefs[KEY_WALLPAPER_FOLDER_NAME] = it }
            restored.wallpaperMuzeiAuthority?.let { prefs[KEY_WALLPAPER_MUZEI_AUTH] = it }
            restored.wallpaperMuzeiLabel?.let { prefs[KEY_WALLPAPER_MUZEI_LABEL] = it }
            prefs[KEY_WALLPAPER_MODE] = restored.wallpaperScheduleMode.name
            prefs[KEY_WALLPAPER_INTERVAL_HOURS] = restored.wallpaperIntervalHours.coerceIn(1, 24)
            prefs[KEY_WALLPAPER_TARGET] = restored.wallpaperTarget.name
            prefs[KEY_WALLPAPER_SCRIM] = restored.wallpaperScrimAlpha.coerceIn(0.0f, 0.55f)
            prefs[KEY_WALLPAPER_BLUR_DP] = restored.wallpaperBlurDp.coerceIn(0.0f, 25.0f)
            prefs[KEY_ADAPTIVE_SMOKED_FROST] = restored.adaptiveSmokedFrost
            restored.wallpaperLastSlot?.let { prefs[KEY_WALLPAPER_LAST_SLOT] = it }
            prefs[KEY_WALLPAPER_LAST_INDEX] = restored.wallpaperLastIndex
            prefs[KEY_WALLPAPER_LAST_APPLIED_MS] = restored.wallpaperLastAppliedEpochMs
            prefs[KEY_DOCK_ENABLED] = restored.dockEnabled
            prefs[KEY_DOCK_STYLE] = restored.dockStyle.name
            prefs[KEY_DOCK_BG] = restored.dockBackground.name
            prefs[KEY_DOCK_OPACITY] = restored.dockOpacity.coerceIn(0.20f, 0.98f)
            prefs[KEY_DOCK_CORNERS] = restored.dockCorners.name
            prefs[KEY_DOCK_SHOW_LABELS] = restored.dockShowLabels
            prefs[KEY_DRAWER_VIEW_MODE] = restored.drawerViewMode.name
            prefs[KEY_DRAWER_FOLDER_PREVIEW_GRID] = restored.drawerFolderPreviewGrid.name
            prefs[KEY_FOLDER_PREVIEW_DIRECT_LAUNCH] = restored.folderPreviewDirectLaunch
            prefs[KEY_DRAWER_LAST_CATEGORY_ID] = restored.lastDrawerCategoryId ?: -1L
            prefs[KEY_DRAWER_CATEGORY_LABELS] = restored.showDrawerCategoryLabels
            prefs[KEY_NEON_PRIMARY_ARGB] = restored.neonPrimaryArgb
            prefs[KEY_SHELF_ENABLED] = restored.shelfEnabled
            if (restored.shelfHiddenCardIds.isNotEmpty()) {
                prefs[KEY_SHELF_HIDDEN_CARDS] = restored.shelfHiddenCardIds.joinToString(",")
            }
            val restoredShelfChecklist = ShelfChecklistCodec.sanitize(restored.shelfChecklist)
            if (restoredShelfChecklist.isEmpty()) {
                prefs.remove(KEY_SHELF_CHECKLIST)
            } else {
                prefs[KEY_SHELF_CHECKLIST] = ShelfChecklistCodec.encode(restoredShelfChecklist)
            }
            prefs[KEY_LAUNCHER_MODE] = restored.launcherMode.name
            prefs[KEY_MINIMAL_APPEARANCE] = restored.minimal.appearance.name
            prefs[KEY_MINIMAL_ACTIVE_SCREEN] = restored.minimal.activeScreen.name
            prefs[KEY_MINIMAL_ESSENTIALS_CAP] = if (restored.minimal.essentialsCapacity == 9) 9 else 6
            prefs[KEY_MINIMAL_ESSENTIAL_SLOTS] = MinimalPreferences.encodeSlots(restored.minimal.essentialSlots)
            restored.minimal.calculatorAppKey?.let { prefs[KEY_MINIMAL_CALCULATOR_APP] = it }
            prefs[KEY_MINIMAL_VOLUME_STREAM] = restored.minimal.volumeStream.name
            prefs[KEY_MINIMAL_STOPWATCH_JSON] = StopwatchState().toJson()
            prefs[KEY_MINIMAL_FOCUS_JSON] = FocusSessionState().toJson()
            val restoredChecklist = restored.minimal.dailyChecklist.take(MinimalChecklistCodec.MAX_ITEMS)
            if (restoredChecklist.isEmpty()) {
                prefs.remove(KEY_MINIMAL_CHECKLIST)
            } else {
                prefs[KEY_MINIMAL_CHECKLIST] = MinimalChecklistCodec.encode(restoredChecklist)
            }
            val restoredLimits = AppTimeLimitCodec.sanitize(restored.minimal.appTimeLimits)
            if (restoredLimits.isEmpty()) {
                prefs.remove(KEY_MINIMAL_APP_LIMITS)
            } else {
                prefs[KEY_MINIMAL_APP_LIMITS] = AppTimeLimitCodec.encode(restoredLimits)
            }
            prefs[KEY_AUTO_MINIMAL_ENABLED] = restored.autoMinimalRulesEnabled
            prefs[KEY_AUTO_MINIMAL_RULES_JSON] = AutoMinimalRule.encodeList(restored.autoMinimalRules)
            prefs[KEY_ACCESSIBILITY_AUTO_PAUSE_ENABLED] = restored.accessibilityAutoPauseEnabled
            val sanitizedPausePkgs = restored.accessibilityAutoPausePackages
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSortedSet()
            if (sanitizedPausePkgs.isEmpty()) {
                prefs.remove(KEY_ACCESSIBILITY_AUTO_PAUSE_PACKAGES)
            } else {
                prefs[KEY_ACCESSIBILITY_AUTO_PAUSE_PACKAGES] = sanitizedPausePkgs.joinToString(",")
            }
        }
    }

    companion object {
        private val KEY_REDUCED_EFFECTS = booleanPreferencesKey("reduced_effects")
        private val KEY_COMPACT_DRAWER_LABELS = booleanPreferencesKey("compact_drawer_labels")
        private val KEY_SURFACE_STYLE = stringPreferencesKey("surface_style")
        private val KEY_PHONE_COLUMNS = intPreferencesKey("phone_columns")
        private val KEY_PHONE_ROWS = intPreferencesKey("phone_rows")
        private val KEY_PHONE_DOCK = intPreferencesKey("phone_dock_capacity")
        private val KEY_PHONE_PAGES = intPreferencesKey("phone_pages")
        private val KEY_TABLET_COLUMNS = intPreferencesKey("tablet_columns")
        private val KEY_TABLET_ROWS = intPreferencesKey("tablet_rows")
        private val KEY_TABLET_DOCK = intPreferencesKey("tablet_dock_capacity")
        private val KEY_TABLET_PAGES = intPreferencesKey("tablet_pages")
        private val KEY_TABLET_LAND_COLUMNS = intPreferencesKey("tablet_land_columns")
        private val KEY_TABLET_LAND_ROWS = intPreferencesKey("tablet_land_rows")
        private val KEY_TABLET_LAND_DOCK = intPreferencesKey("tablet_land_dock_capacity")
        private val KEY_TABLET_LAND_PAGES = intPreferencesKey("tablet_land_pages")
        private val KEY_TABLET_LAND_SEEDED = booleanPreferencesKey("tablet_land_seeded")
        private val KEY_DOUBLE_TAP_LOCK = booleanPreferencesKey("double_tap_lock")
        private val KEY_SWIPE_DOWN_NOTIFS = booleanPreferencesKey("swipe_down_notifications")
        private val KEY_ICON_PACK = stringPreferencesKey("icon_pack_package")
        private val KEY_SEPARATE_DRAWER_ICON_PACK = booleanPreferencesKey("separate_drawer_icon_pack")
        private val KEY_DRAWER_ICON_PACK = stringPreferencesKey("drawer_icon_pack_package")
        private val KEY_THEMED_ICONS = booleanPreferencesKey("themed_icons_enabled")
    private val KEY_MATCH_ICONS_TO_THEME = booleanPreferencesKey("match_icons_to_theme")
        private val KEY_ICON_SHAPE = stringPreferencesKey("icon_shape")
        private val KEY_ICON_SCALE = floatPreferencesKey("icon_scale")
        private val KEY_DRAWER_ICON_SCALE = floatPreferencesKey("drawer_icon_scale")
        private val KEY_FONT_PRESET = stringPreferencesKey("font_preset")
        private val KEY_CUSTOM_FONT_NAME = stringPreferencesKey("custom_font_name")
        private val KEY_FONT_SCALE = floatPreferencesKey("font_scale")
        private val KEY_SHOW_HOME_LABELS = booleanPreferencesKey("show_home_labels")
        private val KEY_WALLPAPER_ENABLED = booleanPreferencesKey("wallpaper_enabled")
        private val KEY_WALLPAPER_SOURCE_MODE = stringPreferencesKey("wallpaper_source_mode")
        private val KEY_WALLPAPER_FOLDER_URI = stringPreferencesKey("wallpaper_folder_uri")
        private val KEY_WALLPAPER_FOLDER_NAME = stringPreferencesKey("wallpaper_folder_name")
        private val KEY_WALLPAPER_MUZEI_AUTH = stringPreferencesKey("wallpaper_muzei_authority")
        private val KEY_WALLPAPER_MUZEI_LABEL = stringPreferencesKey("wallpaper_muzei_label")
        private val KEY_WALLPAPER_MODE = stringPreferencesKey("wallpaper_schedule_mode")
        private val KEY_WALLPAPER_INTERVAL_HOURS = intPreferencesKey("wallpaper_interval_hours")
        private val KEY_WALLPAPER_TARGET = stringPreferencesKey("wallpaper_target")
        private val KEY_WALLPAPER_SCRIM = floatPreferencesKey("wallpaper_scrim_alpha")
        private val KEY_WALLPAPER_BLUR_DP = floatPreferencesKey("wallpaper_blur_dp")
        private val KEY_ADAPTIVE_SMOKED_FROST = booleanPreferencesKey("adaptive_smoked_frost")
        private val KEY_WALLPAPER_LAST_SLOT = stringPreferencesKey("wallpaper_last_slot")
        private val KEY_WALLPAPER_LAST_INDEX = intPreferencesKey("wallpaper_last_index")
        private val KEY_WALLPAPER_LAST_APPLIED_MS = longPreferencesKey("wallpaper_last_applied_ms")
        private val KEY_WALLPAPER_LAST_SYSTEM_ID = intPreferencesKey("wallpaper_last_system_id")
        private val KEY_DOCK_ENABLED = booleanPreferencesKey("dock_enabled")
        private val KEY_DOCK_STYLE = stringPreferencesKey("dock_style")
        private val KEY_DOCK_BG = stringPreferencesKey("dock_background")
        private val KEY_DOCK_OPACITY = floatPreferencesKey("dock_opacity")
        private val KEY_DOCK_CORNERS = stringPreferencesKey("dock_corners")
        private val KEY_DOCK_SHOW_LABELS = booleanPreferencesKey("dock_show_labels")
        private val KEY_DRAWER_VIEW_MODE = stringPreferencesKey("drawer_view_mode")
        private val KEY_DRAWER_FOLDER_PREVIEW_GRID = stringPreferencesKey("drawer_folder_preview_grid")
        private val KEY_FOLDER_PREVIEW_DIRECT_LAUNCH = booleanPreferencesKey("folder_preview_direct_launch")
        private val KEY_DRAWER_LAST_CATEGORY_ID = longPreferencesKey("drawer_last_category_id")
        private val KEY_DRAWER_CATEGORY_LABELS = booleanPreferencesKey("drawer_category_labels")
        private val KEY_NEON_PRIMARY_ARGB = longPreferencesKey("neon_primary_argb")
        private val KEY_SHELF_ENABLED = booleanPreferencesKey("shelf_enabled")
        private val KEY_SHELF_HIDDEN_CARDS = stringPreferencesKey("shelf_hidden_cards")
    private val KEY_SHELF_CHECKLIST = stringPreferencesKey("shelf_checklist")
        private val KEY_LAUNCHER_MODE = stringPreferencesKey("launcher_mode")
        private val KEY_MINIMAL_APPEARANCE = stringPreferencesKey("minimal_appearance")
        private val KEY_MINIMAL_ACTIVE_SCREEN = stringPreferencesKey("minimal_active_screen")
        private val KEY_MINIMAL_ESSENTIALS_CAP = intPreferencesKey("minimal_essentials_cap")
        private val KEY_MINIMAL_ESSENTIAL_SLOTS = stringPreferencesKey("minimal_essential_slots")
        private val KEY_MINIMAL_CALCULATOR_APP = stringPreferencesKey("minimal_calculator_app")
        private val KEY_MINIMAL_VOLUME_STREAM = stringPreferencesKey("minimal_volume_stream")
        private val KEY_MINIMAL_STOPWATCH_JSON = stringPreferencesKey("minimal_stopwatch_json")
        private val KEY_MINIMAL_FOCUS_JSON = stringPreferencesKey("minimal_focus_json")
        private val KEY_MINIMAL_CHECKLIST = stringPreferencesKey("minimal_daily_checklist")
        private val KEY_MINIMAL_APP_LIMITS = stringPreferencesKey("minimal_app_limits")
        private val KEY_APP_LOCK_PIN_HASH = stringPreferencesKey("app_lock_pin_hash")
        private val KEY_APP_LOCK_PIN_SALT = stringPreferencesKey("app_lock_pin_salt")
        private val KEY_AUTO_MINIMAL_ENABLED = booleanPreferencesKey("auto_minimal_enabled")
        private val KEY_AUTO_MINIMAL_RULES_JSON = stringPreferencesKey("auto_minimal_rules_json")
        private val KEY_AUTO_MINIMAL_ENTERED_RULE = stringPreferencesKey("auto_minimal_entered_rule")
        private val KEY_AUTO_MINIMAL_PAUSED_SIG = stringPreferencesKey("auto_minimal_paused_sig")
        private val KEY_ACCESSIBILITY_AUTO_PAUSE_ENABLED = booleanPreferencesKey("accessibility_auto_pause_enabled")
        private val KEY_ACCESSIBILITY_AUTO_PAUSE_PACKAGES = stringPreferencesKey("accessibility_auto_pause_packages")
        private val KEY_BORING_LINK_SYNC_ENABLED = booleanPreferencesKey("boring_link_sync_enabled")
    }
}
