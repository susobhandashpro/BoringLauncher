package com.susobhandash.boringlauncher.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.ui.zIndex
import com.susobhandash.boringlauncher.ui.widgets.WallpaperLibraryControls
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Widgets
import com.susobhandash.boringlauncher.core.model.AutoMinimalRule
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.susobhandash.boringlauncher.BuildConfig
import com.susobhandash.boringlauncher.R
import com.susobhandash.boringlauncher.core.model.DeviceFormFactor
import com.susobhandash.boringlauncher.core.model.DeviceProfileDefaults
import com.susobhandash.boringlauncher.core.model.DockBackgroundPreset
import com.susobhandash.boringlauncher.core.model.DockCornerPreset
import com.susobhandash.boringlauncher.core.model.DockStylePreset
import com.susobhandash.boringlauncher.core.model.FontFamilyPreset
import com.susobhandash.boringlauncher.core.model.GridSpec
import com.susobhandash.boringlauncher.core.model.IconShapePreset
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.core.model.NeonAccentPreset
import com.susobhandash.boringlauncher.core.model.SurfaceStyle
import com.susobhandash.boringlauncher.core.model.WallpaperScheduleMode
import com.susobhandash.boringlauncher.core.model.WallpaperSourceMode
import com.susobhandash.boringlauncher.core.model.WallpaperTarget
import com.susobhandash.boringlauncher.data.icons.IconPackInfo
import com.susobhandash.boringlauncher.data.icons.IconPackManager
import com.susobhandash.boringlauncher.data.preferences.LauncherPreferences
import com.susobhandash.boringlauncher.data.wallpaper.MuzeiProviderInfo
import com.susobhandash.boringlauncher.data.wallpaper.WallpaperEngine
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.ui.theme.AestheticPreview
import com.susobhandash.boringlauncher.ui.theme.adaptiveCardCorner
import com.susobhandash.boringlauncher.ui.theme.neonGlowBorder
import com.susobhandash.boringlauncher.ui.theme.presetFontFamily
import com.susobhandash.boringlauncher.ui.theme.rememberAdaptiveCardShape
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics
import com.susobhandash.boringlauncher.ui.theme.rememberExpressivePressShape
import com.susobhandash.boringlauncher.ui.theme.tactilePressScale
import com.susobhandash.boringlauncher.ui.theme.toComposeShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.material.icons.outlined.Lock
import com.susobhandash.boringlauncher.system.LauncherSystemActions
import com.susobhandash.boringlauncher.ui.components.ManageAppLockPinDialog
import com.susobhandash.boringlauncher.ui.components.PinManageMode
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class SettingsSection {
    ICONS,
    DOCK,
    TYPOGRAPHY,
    THEME,
    WALLPAPER,
    GRID_GESTURES,
    PROFILES,
    AUTO_RULES,
    APP_LOCK,
    BACKUP_RESTORE,
    UTILITIES,
    BUDDY
}

/**
 * Full-screen category/detail settings. Legacy function name keeps one shared action implementation.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LauncherSettingsSheet(
    formFactor: DeviceFormFactor,
    storedGrid: GridSpec,
    preferences: LauncherPreferences,
    installedApps: List<InstalledApp> = emptyList(),
    iconPackManager: IconPackManager,
    wallpaperEngine: WallpaperEngine,
    isDefaultHome: Boolean,
    isDeviceAdminActive: Boolean,
    isAccessibilityEnabled: Boolean,
    hasWriteSecureSettings: Boolean = false,
    onSelectSurfaceStyle: (SurfaceStyle) -> Unit,
    onSetReducedEffects: (Boolean) -> Unit,
    onSetCompactDrawerLabels: (Boolean) -> Unit,
    onSelectNeonPrimary: (Long) -> Unit,
    onSelectIconPack: (String?) -> Unit,
    onSetUseSeparateDrawerIconPack: (Boolean) -> Unit,
    onSelectDrawerIconPack: (String?) -> Unit,
    onSetThemedIcons: (Boolean) -> Unit,
    onSetMatchIconsToTheme: (Boolean) -> Unit = {},
    onSelectIconShape: (IconShapePreset) -> Unit,
    onSetIconScale: (Float) -> Unit,
    onSetDrawerIconScale: (Float) -> Unit,
    onSelectFontPreset: (FontFamilyPreset) -> Unit,
    onImportCustomFont: () -> Unit,
    onSetFontScale: (Float) -> Unit,
    onSetShowHomeLabels: (Boolean) -> Unit,
    onSetShowDrawerCategoryLabels: (Boolean) -> Unit,
    onSetDockEnabled: (Boolean) -> Unit,
    onSelectDockStyle: (DockStylePreset) -> Unit,
    onSelectDockBackground: (DockBackgroundPreset) -> Unit,
    onSetDockOpacity: (Float) -> Unit,
    onSelectDockCorners: (DockCornerPreset) -> Unit,
    onSetDockShowLabels: (Boolean) -> Unit,
    onSetWallpaperEnabled: (Boolean) -> Unit,
    onSelectWallpaperSourceMode: (WallpaperSourceMode) -> Unit,
    onPickWallpaperFolder: () -> Unit,
    onSelectMuzeiProvider: (String?, String?) -> Unit,
    onSelectWallpaperMode: (WallpaperScheduleMode) -> Unit,
    onSelectWallpaperInterval: (Int) -> Unit,
    onSelectWallpaperTarget: (WallpaperTarget) -> Unit,
    onSelectWallpaperScrim: (Float) -> Unit,
    onSelectWallpaperBlur: (Float) -> Unit,
    onSetAdaptiveSmokedFrost: (Boolean) -> Unit,
    onApplyWallpaperNow: () -> Unit,
    onSetShelfEnabled: (Boolean) -> Unit,
    onSetFolderPreviewDirectLaunch: (Boolean) -> Unit,
    onUpdateGrid: (GridSpec) -> Unit,
    onSetDoubleTapToLock: (Boolean) -> Unit,
    onSetSwipeDownNotifications: (Boolean) -> Unit,
    onCreateEmptyFolder: () -> Unit,
    onOpenWidgetPicker: () -> Unit,
    onRequestDeviceAdmin: () -> Unit,
    onDeactivateDeviceAdmin: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onRequestDefaultHome: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onEnterMinimalMode: () -> Unit,
    onSetAutoMinimalEnabled: (Boolean) -> Unit,
    onUpdateAutoMinimalRules: (List<AutoMinimalRule>) -> Unit,
    onSetAccessibilityAutoPauseEnabled: (Boolean) -> Unit = {},
    onSetAccessibilityAutoPausePackages: (Set<String>) -> Unit = {},
    activeProfileScope: com.susobhandash.boringlauncher.core.model.LayoutProfileScope =
        com.susobhandash.boringlauncher.core.model.LayoutProfileScope.PHONE_PORTRAIT,
    savedProfiles: List<com.susobhandash.boringlauncher.core.model.LayoutProfile> = emptyList(),
    onSaveLayoutProfile: (String, com.susobhandash.boringlauncher.core.model.LayoutProfileScope, String?) -> Unit = { _, _, _ -> },
    onApplyLayoutProfile: (com.susobhandash.boringlauncher.core.model.LayoutProfile) -> Unit = {},
    onRenameLayoutProfile: (String, String) -> Unit = { _, _ -> },
    onDeleteLayoutProfile: (String) -> Unit = {},
    onVerifyAppLockPin: suspend (String) -> Boolean,
    onSetAppLockPin: suspend (String) -> Boolean,
    onClearAppLockPin: suspend () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onSetBoringLinkSyncEnabled: (Boolean) -> Unit = {},
    openToBuddy: Boolean = false,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tokens = BoringThemeTokens.surfaces
    val iconPacks by produceState<List<IconPackInfo>>(initialValue = emptyList()) {
        value = withContext(Dispatchers.IO) { iconPackManager.discoverIconPacks() }
    }
    val wallpaperImageCount by produceState(
        initialValue = 0,
        key1 = preferences.wallpaperFolderUri
    ) {
        val uri = preferences.wallpaperFolderUri
        value = if (uri.isNullOrBlank()) 0 else wallpaperEngine.listImagesInFolder(uri).size
    }
    val nextWallpaperPreview by wallpaperEngine.nextWallpaperPreview.collectAsStateWithLifecycle()
    val muzeiPoolCount by wallpaperEngine.muzeiPoolCount.collectAsStateWithLifecycle()
    var muzeiSyncBusy by remember { mutableStateOf(false) }
    var muzeiSyncStatus by remember { mutableStateOf<String?>(null) }
    val settingsScope = rememberCoroutineScope()
    val muzeiProviders by produceState<List<MuzeiProviderInfo>>(initialValue = emptyList()) {
        value = withContext(Dispatchers.IO) { wallpaperEngine.discoverMuzeiProviders() }
    }
    val muzeiDiagnostic by produceState<String?>(
        initialValue = null,
        key1 = preferences.wallpaperSourceMode,
        key2 = preferences.wallpaperMuzeiAuthority
    ) {
        val auth = preferences.wallpaperMuzeiAuthority
        value = if (preferences.wallpaperSourceMode == WallpaperSourceMode.MUZEI_PROVIDER && !auth.isNullOrBlank()) {
            wallpaperEngine.diagnoseMuzeiProvider(auth)
        } else {
            null
        }
    }

    val routeStates = rememberSaveableStateHolder()
    val haptics = rememberBoringHaptics()
    var expandedSection by rememberSaveable { mutableStateOf<SettingsSection?>(if (openToBuddy) SettingsSection.BUDDY else null) }
    LaunchedEffect(openToBuddy) {
        if (openToBuddy) expandedSection = SettingsSection.BUDDY
    }
    fun toggleSection(section: SettingsSection) {
        haptics.tap()
        expandedSection = section
    }
    fun navigateBack() { if (expandedSection != null) expandedSection = null else onDismiss() }
    BackHandler { navigateBack() }

    Surface(modifier = Modifier.fillMaxSize().zIndex(30f), color = MaterialTheme.colorScheme.surface) {
      Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { navigateBack() }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back") }
            Text(if (expandedSection == null) "BoringLauncher" else when (expandedSection!!) {
                SettingsSection.ICONS -> "Icons & Shapes"
                SettingsSection.DOCK -> "Dock"
                SettingsSection.TYPOGRAPHY -> "Fonts & Labels"
                SettingsSection.THEME -> "Surface Aesthetic"
                SettingsSection.WALLPAPER -> "Wallpaper"
                SettingsSection.GRID_GESTURES -> "Home, Shelf & Gestures"
                SettingsSection.PROFILES -> "Layout Profiles"
                SettingsSection.AUTO_RULES -> "Minimal Auto-Rules"
                SettingsSection.APP_LOCK -> "App Lock"
                SettingsSection.BACKUP_RESTORE -> "Backup & Restore"
                SettingsSection.UTILITIES -> "Usage & Status Pill"
                SettingsSection.BUDDY -> "Buddy Companion"
            }, style = MaterialTheme.typography.titleLarge)
        }
        routeStates.SaveableStateProvider(expandedSection?.name ?: "landing") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (expandedSection == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${formFactor.displayName} • ${storedGrid.columns}×${storedGrid.rows} • ${storedGrid.dockCapacity}-icon dock",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                DefaultHomeBadge(
                    isDefaultHome = isDefaultHome,
                    onClick = {
                        haptics.tap()
                        if (isDefaultHome) onOpenHomeSettings() else onRequestDefaultHome()
                    }
                )
            }

            // Primary workspace actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            haptics.tap()
                            onOpenWidgetPicker()
                            onDismiss()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Widgets,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Add Widget",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, tokens.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            haptics.tap()
                            onCreateEmptyFolder()
                            onDismiss()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CreateNewFolder,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "New Folder",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Quick entry into Minimal Mode (preserves regular aesthetic & layout)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.62f),
                border = BorderStroke(1.dp, tokens.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable {
                        haptics.tap()
                        onDismiss()
                        onEnterMinimalMode()
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CenterFocusStrong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Enter Minimal Mode",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Four-screen calm instrument shell with timed Focus",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            }

            // 1. Icons & Shapes
            val homePackLabel = iconPacks.firstOrNull { it.packageName == preferences.iconPackPackage }?.label
                ?: when {
                    preferences.matchIconsToTheme -> "Match ${preferences.surfaceStyle.displayName}"
                    preferences.themedIconsEnabled -> "Themed System"
                    else -> "Default"
                }
            val drawerPackLabel = if (preferences.useSeparateDrawerIconPack) {
                iconPacks.firstOrNull { it.packageName == preferences.drawerIconPackPackage }?.label
                    ?: when {
                        preferences.matchIconsToTheme -> "Match ${preferences.surfaceStyle.displayName}"
                        preferences.themedIconsEnabled -> "Themed System"
                        else -> "Default"
                    }
            } else null
            val packSummary = if (drawerPackLabel != null) {
                "Home: $homePackLabel • Drawer: $drawerPackLabel"
            } else {
                homePackLabel
            }

            val sizeSummary = if ((preferences.drawerIconScale * 100).roundToInt() != (preferences.iconScale * 100).roundToInt()) {
                "Home ${(preferences.iconScale * 100).roundToInt()}% • Drawer ${(preferences.drawerIconScale * 100).roundToInt()}%"
            } else {
                "${(preferences.iconScale * 100).roundToInt()}%"
            }

            if (expandedSection == null || expandedSection == SettingsSection.ICONS) {
            SettingsAccordionCard(
                title = "Icons & Shapes",
                summary = "$packSummary • ${preferences.iconShape.displayName} • $sizeSummary",
                icon = Icons.Outlined.Apps,
                expanded = expandedSection == SettingsSection.ICONS,
                cardBorder = tokens.cardBorder,
                onToggle = { toggleSection(SettingsSection.ICONS) }
            ) {
                Text(
                    text = if (preferences.useSeparateDrawerIconPack) "Home Icon Pack" else "Icon Pack",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = preferences.iconPackPackage == null,
                        onClick = { onSelectIconPack(null) },
                        label = { Text("Default System") }
                    )
                    iconPacks.forEach { pack ->
                        FilterChip(
                            selected = preferences.iconPackPackage == pack.packageName,
                            onClick = { onSelectIconPack(pack.packageName) },
                            label = { Text(pack.label) }
                        )
                    }
                }
                if (iconPacks.isEmpty()) {
                    Text(
                        text = "No 3rd-party icon packs detected.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Separate Drawer Icon Pack", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Use a different icon pack or system icons inside the drawer",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.useSeparateDrawerIconPack,
                        onCheckedChange = onSetUseSeparateDrawerIconPack
                    )
                }

                AnimatedVisibility(visible = preferences.useSeparateDrawerIconPack) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Drawer Icon Pack", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilterChip(
                                selected = preferences.drawerIconPackPackage == null,
                                onClick = { onSelectDrawerIconPack(null) },
                                label = { Text("Default System") }
                            )
                            iconPacks.forEach { pack ->
                                FilterChip(
                                    selected = preferences.drawerIconPackPackage == pack.packageName,
                                    onClick = { onSelectDrawerIconPack(pack.packageName) },
                                    label = { Text(pack.label) }
                                )
                            }
                        }
                    }
                }

                val hasSystemIconsActive = preferences.iconPackPackage == null ||
                    (preferences.useSeparateDrawerIconPack && preferences.drawerIconPackPackage == null)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Themed icons (Default mode)", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = if (hasSystemIconsActive) {
                                "Material You monochrome tinting"
                            } else {
                                "Switch Home or Drawer to Default System icons to enable"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.themedIconsEnabled,
                        enabled = hasSystemIconsActive,
                        onCheckedChange = onSetThemedIcons
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Match icons to active theme", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = if (hasSystemIconsActive) {
                                "Auto-style icons (e.g. dot-matrix on Nothing) when no 3rd-party pack is set"
                            } else {
                                "Switch Home or Drawer to Default System icons to enable"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.matchIconsToTheme,
                        enabled = hasSystemIconsActive,
                        onCheckedChange = onSetMatchIconsToTheme
                    )
                }

                Text("Icon Shape", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconShapePreset.entries.forEach { shape ->
                        val isSelected = shape == preferences.iconShape
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectIconShape(shape) },
                            leadingIcon = {
                                val previewShape = if (shape == IconShapePreset.DEFAULT) {
                                    RoundedCornerShape(4.dp)
                                } else {
                                    shape.toComposeShape()
                                }
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(previewShape)
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                        )
                                )
                            },
                            label = { Text(shape.displayName) }
                        )
                    }
                }

                PercentStepperRow(
                    label = "Home Icon Size",
                    percent = (preferences.iconScale * 100).roundToInt(),
                    minPercent = 75,
                    maxPercent = 125,
                    step = 5,
                    onChangePercent = { onSetIconScale(it / 100f) }
                )

                PercentStepperRow(
                    label = "Drawer Icon Size",
                    percent = (preferences.drawerIconScale * 100).roundToInt(),
                    minPercent = 75,
                    maxPercent = 125,
                    step = 5,
                    onChangePercent = { onSetDrawerIconScale(it / 100f) }
                )
            }
            }

            // 2. Dock Customization
            val dockSummary = if (!preferences.dockEnabled) {
                "Hidden"
            } else {
                "${preferences.dockStyle.displayName} • ${storedGrid.dockCapacity} slots • ${preferences.dockBackground.displayName}"
            }
            val maxDock = DeviceProfileDefaults.maxDockFor(formFactor)
            val minDock = if (formFactor.isTablet) 4 else 3
            if (expandedSection == null || expandedSection == SettingsSection.DOCK) {
            SettingsAccordionCard(
                title = "Dock",
                summary = dockSummary,
                icon = Icons.Outlined.ViewCarousel,
                expanded = expandedSection == SettingsSection.DOCK,
                cardBorder = tokens.cardBorder,
                onToggle = { toggleSection(SettingsSection.DOCK) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Show Dock", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = preferences.dockEnabled,
                        onCheckedChange = onSetDockEnabled
                    )
                }

                if (preferences.dockEnabled) {
                    Text("Dock Style", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        DockStylePreset.entries.forEach { style ->
                            FilterChip(
                                selected = style == preferences.dockStyle,
                                onClick = { onSelectDockStyle(style) },
                                label = { Text(style.displayName) }
                            )
                        }
                    }

                    if (preferences.dockStyle != DockStylePreset.MINIMAL_TRANSPARENT) {
                        Text("Background", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            DockBackgroundPreset.entries.forEach { bg ->
                                FilterChip(
                                    selected = bg == preferences.dockBackground,
                                    onClick = { onSelectDockBackground(bg) },
                                    label = { Text(bg.displayName) }
                                )
                            }
                        }

                        if (preferences.dockBackground != DockBackgroundPreset.CLEAR) {
                            Text("Opacity", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(0.35f to "35%", 0.55f to "55%", 0.75f to "75%", 0.92f to "92%").forEach { (op, lbl) ->
                                    FilterChip(
                                        selected = abs(preferences.dockOpacity - op) < 0.06f,
                                        onClick = { onSetDockOpacity(op) },
                                        label = { Text(lbl) }
                                    )
                                }
                            }
                        }
                    }

                    if (preferences.dockStyle == DockStylePreset.FLOATING_DOCK ||
                        preferences.dockStyle == DockStylePreset.EDGE_SHELF
                    ) {
                        Text("Corners", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DockCornerPreset.entries.forEach { corner ->
                                FilterChip(
                                    selected = corner == preferences.dockCorners,
                                    onClick = { onSelectDockCorners(corner) },
                                    label = { Text(corner.displayName) }
                                )
                            }
                        }
                    }

                    StepperRow(
                        label = "Dock Icons",
                        value = storedGrid.dockCapacity.coerceIn(minDock, maxDock),
                        min = minDock,
                        max = maxDock,
                        onChange = { onUpdateGrid(storedGrid.copy(dockCapacity = it)) }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Show Dock Labels", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = preferences.dockShowLabels,
                            onCheckedChange = onSetDockShowLabels
                        )
                    }
                }
            }
            }

            // 2. Font & Labels
            val fontSummary = if (preferences.fontPreset == FontFamilyPreset.CUSTOM && preferences.customFontName != null) {
                preferences.customFontName
            } else {
                preferences.fontPreset.displayName
            }
            if (expandedSection == null || expandedSection == SettingsSection.TYPOGRAPHY) {
            SettingsAccordionCard(
                title = "Font & Labels",
                summary = "$fontSummary • ${(preferences.fontScale * 100).roundToInt()}% • ${if (preferences.showHomeLabels) "Labels on" else "Labels hidden"}",
                icon = Icons.Outlined.FontDownload,
                expanded = expandedSection == SettingsSection.TYPOGRAPHY,
                cardBorder = tokens.cardBorder,
                onToggle = { toggleSection(SettingsSection.TYPOGRAPHY) }
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FontFamilyPreset.entries.forEach { preset ->
                        val label = if (preset == FontFamilyPreset.CUSTOM && preferences.customFontName != null) {
                            preferences.customFontName
                        } else {
                            preset.displayName
                        }
                        val previewFamily = presetFontFamily(preset)
                        FilterChip(
                            selected = preset == preferences.fontPreset,
                            onClick = {
                                if (preset == FontFamilyPreset.CUSTOM && preferences.customFontName == null) {
                                    onImportCustomFont()
                                } else {
                                    onSelectFontPreset(preset)
                                }
                            },
                            label = { Text(label, maxLines = 1, fontFamily = previewFamily) }
                        )
                    }
                }

                OutlinedButton(
                    onClick = onImportCustomFont,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Import .ttf / .otf Font File")
                }

                PercentStepperRow(
                    label = "Font Size",
                    percent = (preferences.fontScale * 100).roundToInt(),
                    minPercent = 85,
                    maxPercent = 125,
                    step = 5,
                    onChangePercent = { onSetFontScale(it / 100f) }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Show Home Screen Labels",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = preferences.showHomeLabels,
                        onCheckedChange = {
                            haptics.tap()
                            onSetShowHomeLabels(it)
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Show Drawer Category Names",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = preferences.showDrawerCategoryLabels,
                        onCheckedChange = {
                            haptics.tap()
                            onSetShowDrawerCategoryLabels(it)
                        }
                    )
                }

                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Compact drawer labels", style = MaterialTheme.typography.bodyLarge)
                        Text("Use one line instead of two", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = preferences.compactDrawerLabels,
                        onCheckedChange = {
                            haptics.tap()
                            onSetCompactDrawerLabels(it)
                        }
                    )
                }
            }
            }



            // 3. Surface & Theme
            if (expandedSection == null || expandedSection == SettingsSection.THEME) {
            SettingsAccordionCard(
                title = "Surface Aesthetic",
                summary = preferences.surfaceStyle.displayName,
                icon = Icons.Outlined.Palette,
                expanded = expandedSection == SettingsSection.THEME,
                cardBorder = tokens.cardBorder,
                onToggle = { toggleSection(SettingsSection.THEME) }
            ) {
                var previewStyle by remember(preferences.surfaceStyle) { mutableStateOf(preferences.surfaceStyle) }
                Text("Choose a finish", style = MaterialTheme.typography.titleMedium)
                Text("Preview the same home and drawer composition before applying. Your layout, icons and fonts stay yours.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SurfaceStyle.entries.forEach { style ->
                        FilterChip(
                            selected = previewStyle == style,
                            onClick = {
                                haptics.segmentTick()
                                previewStyle = style
                            },
                            label = { Text(style.displayName) }
                        )
                    }
                }
                AestheticPreview(style = previewStyle, preferences = preferences)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        enabled = previewStyle != preferences.surfaceStyle,
                        onClick = {
                            haptics.confirm()
                            onSelectSurfaceStyle(previewStyle)
                        }
                    ) {
                        Text("Apply ${previewStyle.displayName}")
                    }
                    OutlinedButton(
                        enabled = previewStyle != preferences.surfaceStyle,
                        onClick = {
                            haptics.tap()
                            previewStyle = preferences.surfaceStyle
                        }
                    ) { Text("Cancel") }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Reduced effects", style = MaterialTheme.typography.bodyLarge)
                        Text("Disable glass blur, animated rims and press bounce", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = preferences.reducedEffects, onCheckedChange = onSetReducedEffects)
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Minimal Mode", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "Switch to the distraction-free instrument shell; your regular layout and theme remain saved",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    OutlinedButton(onClick = {
                        onDismiss()
                        onEnterMinimalMode()
                    }) {
                        Text("Switch")
                    }
                }

                if (preferences.surfaceStyle == SurfaceStyle.NEON) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Neon Primary Color", style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = "Secondary, glow rim, and obsidian tones derive automatically",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        NeonAccentPreset.entries.forEach { preset ->
                            val swatchColor = Color(preset.primaryArgb.toInt())
                            val isChosen = preferences.neonPrimaryArgb == preset.primaryArgb
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectNeonPrimary(preset.primaryArgb) }
                                    .padding(vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(androidx.compose.foundation.shape.CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (isChosen) 2.5.dp else 1.dp,
                                            color = if (isChosen) Color.White else swatchColor.copy(alpha = 0.5f),
                                            shape = androidx.compose.foundation.shape.CircleShape
                                        )
                                )
                                Text(
                                    text = preset.displayName.substringBefore(' '),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isChosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (isChosen) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            }

            // 4. Wallpaper Engine
            val wallpaperSummary = when {
                preferences.wallpaperEngineEnabled && preferences.wallpaperSourceMode != WallpaperSourceMode.MANUAL -> {
                    val srcTag = when (preferences.wallpaperSourceMode) {
                        WallpaperSourceMode.MUZEI_PROVIDER -> "Muzei (Backdrops)"
                        WallpaperSourceMode.LOCAL_FOLDER -> preferences.wallpaperScheduleMode.displayName
                        WallpaperSourceMode.MANUAL -> "Manual"
                    }
                    "$srcTag • ${preferences.wallpaperTarget.displayName}"
                }
                preferences.wallpaperSourceMode == WallpaperSourceMode.MANUAL && preferences.wallpaperBlurDp <= 0f && preferences.wallpaperScrimAlpha <= 0f ->
                    if (preferences.adaptiveSmokedFrost) "Manual • Smoked Frost" else "Manual"
                preferences.wallpaperBlurDp > 0f -> "Home blur ${preferences.wallpaperBlurDp.roundToInt()}dp"
                preferences.wallpaperScrimAlpha > 0f -> "Home dim ${(preferences.wallpaperScrimAlpha * 100).roundToInt()}%"
                else -> "Off"
            }
            if (expandedSection == null || expandedSection == SettingsSection.WALLPAPER) {
            SettingsAccordionCard(
                title = "Wallpaper Engine",
                summary = wallpaperSummary,
                icon = Icons.Outlined.Wallpaper,
                expanded = expandedSection == SettingsSection.WALLPAPER,
                cardBorder = tokens.cardBorder,
                onToggle = { toggleSection(SettingsSection.WALLPAPER) }
            ) {
                WallpaperLibraryControls(wallpaperEngine)

                val isManualSource = preferences.wallpaperSourceMode == WallpaperSourceMode.MANUAL
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-rotate Wallpaper", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = if (isManualSource) {
                                "Switch source to Local Folder or Muzei (Backdrops) to enable rotation"
                            } else {
                                "Local folder or Muzei (Backdrops)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.wallpaperEngineEnabled && !isManualSource,
                        enabled = !isManualSource,
                        onCheckedChange = onSetWallpaperEnabled
                    )
                }

                Text("Wallpaper Source", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WallpaperSourceMode.entries.forEach { mode ->
                        FilterChip(
                            selected = mode == preferences.wallpaperSourceMode,
                            onClick = { onSelectWallpaperSourceMode(mode) },
                            label = { Text(mode.displayName) }
                        )
                    }
                }

                when (preferences.wallpaperSourceMode) {
                    WallpaperSourceMode.MANUAL -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = "Manual mode tracks your active system wallpaper automatically. Changing wallpapers from System Picker, Photos, or Backdrops resets rotation to Manual and syncs Frosted surfaces.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    WallpaperSourceMode.LOCAL_FOLDER -> {
                        OutlinedButton(
                            onClick = onPickWallpaperFolder,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (preferences.wallpaperFolderName != null) {
                                    "Folder: ${preferences.wallpaperFolderName} ($wallpaperImageCount images)"
                                } else {
                                    "Choose Local Image Folder"
                                }
                            )
                        }
                        Text(
                            text = "Tip: works directly with Backdrops' downloaded wallpaper folder too.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    WallpaperSourceMode.MUZEI_PROVIDER -> {
                        if (muzeiProviders.isEmpty()) {
                            Text(
                                text = "Muzei is not installed. Install Muzei and select Backdrops under Muzei → Sources, or choose Local Folder for downloaded Backdrops wallpapers.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            muzeiProviders.forEach { provider ->
                                val selected = preferences.wallpaperMuzeiAuthority == provider.authority
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    } else {
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSelectMuzeiProvider(provider.authority, provider.label) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = selected,
                                            onClick = { onSelectMuzeiProvider(provider.authority, provider.label) }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(provider.label, style = MaterialTheme.typography.bodyMedium)
                                            Text(
                                                text = "Open Muzei → Sources → Backdrops",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            if (!muzeiDiagnostic.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
                                ) {
                                    Text(
                                        text = muzeiDiagnostic.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    if (!muzeiSyncBusy) {
                                        muzeiSyncBusy = true
                                        muzeiSyncStatus = "Loading Backdrops artworks into Muzei…"
                                        settingsScope.launch {
                                            val result = wallpaperEngine.syncMoreMuzeiArtworks(25) { added, total ->
                                                muzeiSyncStatus = "Loaded +$added ($total available in Muzei)"
                                            }
                                            muzeiSyncBusy = false
                                            muzeiSyncStatus = result.fold(
                                                onSuccess = { total -> "Muzei ready: $total artworks available" },
                                                onFailure = { err -> err.message ?: "Could not load from Muzei" }
                                            )
                                        }
                                    }
                                },
                                enabled = !muzeiSyncBusy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    if (muzeiSyncBusy) {
                                        "Loading from Muzei…"
                                    } else if (muzeiPoolCount > 0) {
                                        "Load More from Muzei ($muzeiPoolCount available)"
                                    } else {
                                        "Load More from Muzei"
                                    }
                                )
                            }
                            if (!muzeiSyncStatus.isNullOrBlank()) {
                                Text(
                                    text = muzeiSyncStatus.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val launchIntent = context.packageManager
                                        .getLaunchIntentForPackage("net.nurik.roman.muzei")
                                    if (launchIntent != null) {
                                        runCatching { context.startActivity(launchIntent) }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Open Muzei App (Choose Source)")
                            }
                        }
                    }
                }

                val hasActiveWallpaperSource = when (preferences.wallpaperSourceMode) {
                    WallpaperSourceMode.MANUAL -> false
                    WallpaperSourceMode.LOCAL_FOLDER -> preferences.wallpaperFolderUri != null
                    WallpaperSourceMode.MUZEI_PROVIDER -> preferences.wallpaperMuzeiAuthority != null
                }

                if (hasActiveWallpaperSource) {
                    Text("Schedule", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WallpaperScheduleMode.entries.forEach { mode ->
                            FilterChip(
                                selected = mode == preferences.wallpaperScheduleMode,
                                onClick = { onSelectWallpaperMode(mode) },
                                label = { Text(mode.displayName) }
                            )
                        }
                    }

                    if (preferences.wallpaperScheduleMode == WallpaperScheduleMode.INTERVAL) {
                        Text("Rotate Every", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1, 3, 6, 12, 24).forEach { hours ->
                                FilterChip(
                                    selected = preferences.wallpaperIntervalHours == hours,
                                    onClick = { onSelectWallpaperInterval(hours) },
                                    label = { Text("${hours}h") }
                                )
                            }
                        }
                    }

                    Text("Apply To", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WallpaperTarget.entries.forEach { target ->
                            FilterChip(
                                selected = target == preferences.wallpaperTarget,
                                onClick = { onSelectWallpaperTarget(target) },
                                label = { Text(target.displayName) }
                            )
                        }
                    }

                    nextWallpaperPreview?.let { preview ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    bitmap = preview,
                                    contentDescription = "Next wallpaper preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 88.dp, height = 58.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Next wallpaper preview",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (preferences.wallpaperSourceMode == WallpaperSourceMode.MUZEI_PROVIDER) {
                                            "Ready from ${preferences.wallpaperMuzeiLabel ?: "Muzei (Backdrops)"}"
                                        } else {
                                            "Ready from ${preferences.wallpaperFolderName ?: "Local Folder"}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onApplyWallpaperNow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Rotate Wallpaper Now")
                    }
                }

                Text("Home Readability Dim", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.0f to "Off", 0.15f to "15%", 0.30f to "30%", 0.45f to "45%").forEach { (alpha, label) ->
                        FilterChip(
                            selected = abs(preferences.wallpaperScrimAlpha - alpha) < 0.01f,
                            onClick = { onSelectWallpaperScrim(alpha) },
                            label = { Text(label) }
                        )
                    }
                }

                Text("Home Wallpaper Blur", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0f to "Off", 6f to "Soft", 12f to "Medium", 18f to "Deep", 25f to "Max").forEach { (blur, label) ->
                        FilterChip(
                            selected = abs(preferences.wallpaperBlurDp - blur) < 0.5f,
                            onClick = { onSelectWallpaperBlur(blur) },
                            label = { Text(label) }
                        )
                    }
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Adaptive Smoked Frost", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Extra contrast for Frosted glass; text stays crisp and light/dark styling stays consistent",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.adaptiveSmokedFrost,
                        onCheckedChange = {
                            haptics.tap()
                            onSetAdaptiveSmokedFrost(it)
                        }
                    )
                }
            }
            }

            // 5. Grid & Gestures
            if (expandedSection == null || expandedSection == SettingsSection.GRID_GESTURES) {
            SettingsAccordionCard(
                title = "Grid & Gestures",
                summary = "${formFactor.displayName} • ${storedGrid.columns}×${storedGrid.rows} • ${storedGrid.pageCount} pages",
                icon = Icons.Outlined.GridView,
                expanded = expandedSection == SettingsSection.GRID_GESTURES,
                cardBorder = tokens.cardBorder,
                onToggle = { toggleSection(SettingsSection.GRID_GESTURES) }
            ) {
                val maxColumns = DeviceProfileDefaults.maxColumnsFor(formFactor)
                val maxRows = DeviceProfileDefaults.maxRowsFor(formFactor)
                StepperRow(
                    label = "Columns",
                    value = storedGrid.columns,
                    min = GridSpec.MIN_GRID_COLUMNS,
                    max = maxColumns,
                    onChange = { onUpdateGrid(storedGrid.copy(columns = it)) }
                )
                StepperRow(
                    label = "Rows",
                    value = storedGrid.rows,
                    min = GridSpec.MIN_GRID_ROWS,
                    max = maxRows,
                    onChange = { onUpdateGrid(storedGrid.copy(rows = it)) }
                )
                StepperRow(
                    label = "Home Pages",
                    value = storedGrid.pageCount,
                    min = 1,
                    max = 8,
                    onChange = { onUpdateGrid(storedGrid.copy(pageCount = it)) }
                )

                HorizontalDivider()

                val lockBackend = com.susobhandash.boringlauncher.core.model.ScreenLockPlanner.resolveLockBackend(
                    isDeviceAdminActive = isDeviceAdminActive,
                    isAccessibilityActive = isAccessibilityEnabled,
                    hasWriteSecureSettings = hasWriteSecureSettings
                )
                val lockSubtitle = when (lockBackend) {
                    com.susobhandash.boringlauncher.core.model.ScreenLockBackend.EPHEMERAL_ACCESSIBILITY ->
                        "Biometric-safe On-Demand lock ready (Accessibility stays OFF for GPay)"
                    com.susobhandash.boringlauncher.core.model.ScreenLockBackend.ACCESSIBILITY ->
                        "Using active Accessibility Service (biometric-safe)"
                    com.susobhandash.boringlauncher.core.model.ScreenLockBackend.DEVICE_ADMIN ->
                        "Uses Device Admin fallback (avoids Accessibility for GPay; requires PIN on unlock)"
                    com.susobhandash.boringlauncher.core.model.ScreenLockBackend.NONE ->
                        "Set up On-Demand ADB grant (biometric-safe) or Device Admin fallback below"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Double-tap empty home to lock", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            lockSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.doubleTapToLockEnabled,
                        onCheckedChange = {
                            haptics.tap()
                            onSetDoubleTapToLock(it)
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Swipe down for notifications",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = preferences.swipeDownNotificationsEnabled,
                        onCheckedChange = {
                            haptics.tap()
                            onSetSwipeDownNotifications(it)
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Left-of-Home Shelf", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Swipe right from Page 1 for notes, agenda & widgets",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.shelfEnabled,
                        onCheckedChange = {
                            haptics.tap()
                            onSetShelfEnabled(it)
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Direct launch from folder preview", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Tap an icon inside a paged folder preview to launch it directly without opening the full folder",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.folderPreviewDirectLaunch,
                        onCheckedChange = {
                            haptics.tap()
                            onSetFolderPreviewDirectLaunch(it)
                        }
                    )
                }

                val context = LocalContext.current
                val adbGrantCommands =
                    "adb shell pm grant com.susobhandash.boringlauncher android.permission.WRITE_SECURE_SETTINGS\n" +
                        "adb shell appops set com.susobhandash.boringlauncher ACCESS_RESTRICTED_SETTINGS allow"

                if (hasWriteSecureSettings) {
                    Text(
                        text = "Biometric-safe lock ready (On-Demand — Accessibility stays OFF for GPay/UPI)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Biometric-safe On-Demand Lock (One-Time ADB)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Grant WRITE_SECURE_SETTINGS once via ADB (no root; you can turn USB Debugging OFF afterward) so double-tap locks with fingerprint/face unlock while keeping GPay unblocked:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = adbGrantCommands,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            OutlinedButton(
                                onClick = {
                                    haptics.tap()
                                    val clipboard = context.getSystemService(android.content.ClipboardManager::class.java)
                                    clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("ADB commands", adbGrantCommands))
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Copy ADB setup commands")
                            }
                        }
                    }
                }

                if (isDeviceAdminActive) {
                    Text(
                        text = if (hasWriteSecureSettings) {
                            "Device Admin lock is also active as fallback (optional)"
                        } else {
                            "Device Admin screen lock is active (zero-ADB fallback; requires PIN/pattern on unlock)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasWriteSecureSettings) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                    OutlinedButton(
                        onClick = onDeactivateDeviceAdmin,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Deactivate Device Admin Lock")
                    }
                } else {
                    OutlinedButton(
                        onClick = onRequestDeviceAdmin,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (hasWriteSecureSettings) {
                                "Enable Device Admin Fallback (Optional)"
                            } else {
                                "Enable Device Admin Lock (Zero-ADB Fallback)"
                            }
                        )
                    }
                }

                if (isAccessibilityEnabled) {
                    Text(
                        text = "Accessibility Gesture Service is ON — disable in Accessibility Settings if GPay blocks payments (Device Admin handles lock without it).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    OutlinedButton(
                        onClick = onOpenAccessibilitySettings,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open Accessibility Settings")
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Optional shade gesture: Accessibility is OFF (recommended for GPay)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onOpenAccessibilitySettings) {
                            Text("Shade")
                        }
                    }
                }
            }
            }

            // Smart Auto-Rules accordion
            val enabledRuleCount = preferences.autoMinimalRules.count { it.enabled }
            if (expandedSection == null || expandedSection == SettingsSection.AUTO_RULES) {
            SettingsAccordionCard(
                title = "Auto Minimal Rules",
                summary = if (preferences.autoMinimalRulesEnabled) {
                    "$enabledRuleCount active schedule/charging rules"
                } else {
                    "Off · Auto-enter Minimal Mode on schedule or charging"
                },
                icon = Icons.Outlined.Schedule,
                expanded = expandedSection == SettingsSection.AUTO_RULES,
                cardBorder = tokens.cardBorder,
                onToggle = { toggleSection(SettingsSection.AUTO_RULES) }
            ) {
                AutoMinimalRulesContent(
                    enabled = preferences.autoMinimalRulesEnabled,
                    rules = preferences.autoMinimalRules,
                    activeRuleId = preferences.autoMinimalEnteredRuleId,
                    onToggleEnabled = onSetAutoMinimalEnabled,
                    onUpdateRules = onUpdateAutoMinimalRules
                )
            }
            }

            // App Lock PIN accordion
            val settingsContext = LocalContext.current
            val settingsLifecycleOwner = LocalLifecycleOwner.current
            var hasUsageAccess by remember {
                mutableStateOf(LauncherSystemActions.hasUsageAccess(settingsContext))
            }
            var canDrawOverlays by remember {
                mutableStateOf(LauncherSystemActions.canDrawOverlays(settingsContext))
            }
            DisposableEffect(settingsLifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        hasUsageAccess = LauncherSystemActions.hasUsageAccess(settingsContext)
                        canDrawOverlays = LauncherSystemActions.canDrawOverlays(settingsContext)
                    }
                }
                settingsLifecycleOwner.lifecycle.addObserver(observer)
                onDispose { settingsLifecycleOwner.lifecycle.removeObserver(observer) }
            }

            var activePinDialog by remember { mutableStateOf<PinManageMode?>(null) }
            if (expandedSection == null || expandedSection == SettingsSection.APP_LOCK) {
            SettingsAccordionCard(
                title = "App Lock PIN",
                summary = if (preferences.hasAppLockPin) {
                    "PIN set · Locks Focus-limited apps after daily limit"
                } else {
                    "Not set · Required to lock Focus-limited apps"
                },
                icon = Icons.Outlined.Lock,
                expanded = expandedSection == SettingsSection.APP_LOCK,
                cardBorder = tokens.cardBorder,
                onToggle = { toggleSection(SettingsSection.APP_LOCK) }
            ) {
                Text(
                    text = "Used across all apps that reach their Focus daily time limit. Outside-launcher enforcement uses Usage Access (no Accessibility needed).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!hasUsageAccess) {
                    OutlinedButton(
                        onClick = { LauncherSystemActions.openUsageAccessSettings(settingsContext) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Allow Usage Access for App Time Limits")
                    }
                } else if (!canDrawOverlays) {
                    OutlinedButton(
                        onClick = { LauncherSystemActions.openOverlayPermissionSettings(settingsContext) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Allow Display Over Other Apps (Auto Lock Gate)")
                    }
                } else {
                    Text(
                        text = "Usage Access & Display-over-apps active for outside-launcher PIN lock",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (preferences.hasAppLockPin) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                haptics.tap()
                                activePinDialog = PinManageMode.CHANGE
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Change PIN")
                        }
                        OutlinedButton(
                            onClick = {
                                haptics.tap()
                                activePinDialog = PinManageMode.REMOVE
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Remove PIN")
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            haptics.tap()
                            activePinDialog = PinManageMode.SET
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Set Launcher PIN")
                    }
                }
            }
            }

            activePinDialog?.let { pinMode ->
                ManageAppLockPinDialog(
                    mode = pinMode,
                    onVerifyCurrentPin = onVerifyAppLockPin,
                    onSaveNewPin = onSetAppLockPin,
                    onRemovePin = onClearAppLockPin,
                    onDismiss = { activePinDialog = null }
                )
            }

            if (expandedSection == null || expandedSection == SettingsSection.UTILITIES) {
                SettingsAccordionCard(
                    title = "Usage & Status Pill",
                    summary = "Private usage insights and cross-app activity capsule",
                    icon = Icons.Outlined.ViewCarousel,
                    expanded = expandedSection == SettingsSection.UTILITIES,
                    cardBorder = tokens.cardBorder,
                    onToggle = { toggleSection(SettingsSection.UTILITIES) }
                ) {
                    com.susobhandash.boringlauncher.ui.settings.UtilitySettings(
                        onAddWidget = onOpenWidgetPicker,
                        installedApps = installedApps,
                        autoPauseEnabled = preferences.accessibilityAutoPauseEnabled,
                        autoPausePackages = preferences.accessibilityAutoPausePackages,
                        onSetAutoPauseEnabled = onSetAccessibilityAutoPauseEnabled,
                        onSetAutoPausePackages = onSetAccessibilityAutoPausePackages
                    )
                }
            }

            if (expandedSection == null || expandedSection == SettingsSection.BUDDY) {
                SettingsAccordionCard(
                    title = "Buddy Companion",
                    summary = "Interactive animated Teddy, modes, battery rhythm & offline occasions",
                    icon = Icons.Outlined.Pets,
                    expanded = expandedSection == SettingsSection.BUDDY,
                    cardBorder = tokens.cardBorder,
                    onToggle = { toggleSection(SettingsSection.BUDDY) }
                ) {
                    com.susobhandash.boringlauncher.ui.settings.BuddySettingsSection(
                        onAddWidget = {
                            onOpenWidgetPicker()
                            onDismiss()
                        },
                        onCloseSettings = onDismiss
                    )
                }
            }

            // Layout Profiles
            if (expandedSection == null || expandedSection == SettingsSection.PROFILES) {
                SettingsAccordionCard(
                    title = "Layout Profiles",
                    summary = "${savedProfiles.size} saved • ${activeProfileScope.displayName}",
                    icon = Icons.Outlined.ViewCarousel,
                    expanded = expandedSection == SettingsSection.PROFILES,
                    cardBorder = tokens.cardBorder,
                    onToggle = { toggleSection(SettingsSection.PROFILES) }
                ) {
                    LayoutProfilesSection(
                        formFactor = formFactor,
                        activeScope = activeProfileScope,
                        activeGrid = storedGrid,
                        savedProfiles = savedProfiles,
                        onSaveProfile = onSaveLayoutProfile,
                        onApplyProfile = onApplyLayoutProfile,
                        onRenameProfile = onRenameLayoutProfile,
                        onDeleteProfile = onDeleteLayoutProfile
                    )
                }
            }

            // Backup & Restore accordion
            if (expandedSection == null || expandedSection == SettingsSection.BACKUP_RESTORE) {
            SettingsAccordionCard(
                title = "Backup & Restore",
                summary = "Export or import settings, layout, folders & categories",
                icon = Icons.Outlined.SettingsBackupRestore,
                expanded = expandedSection == SettingsSection.BACKUP_RESTORE,
                cardBorder = tokens.cardBorder,
                onToggle = { toggleSection(SettingsSection.BACKUP_RESTORE) }
            ) {
                Text(
                    text = "Saves launcher settings, Phone & Tablet placements, dock, folders, drawer categories, app overrides, scribble notes, Minimal Mode setup, and custom fonts as portable JSON.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Third-party Android OS widgets cannot be migrated automatically by Android and are skipped on restore.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            haptics.tap()
                            onExportBackup()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Export Backup")
                    }
                    OutlinedButton(
                        onClick = {
                            haptics.tap()
                            onImportBackup()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Import Backup")
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                val boringLinkLaunchIntent = remember(context) {
                    runCatching {
                        context.packageManager.getLaunchIntentForPackage(
                            com.susobhandash.utilities.link.LinkContract.BORING_LINK_PACKAGE
                        )
                    }.getOrNull()
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Allow BoringLink sync",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (boringLinkLaunchIntent != null) {
                                "Let the paired BoringLink companion app export or restore this device's layout over local Wi-Fi or your VPN."
                            } else {
                                "Install BoringLink from GitHub Releases to sync layouts across devices while keeping BoringLauncher 100% offline."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.boringLinkSyncEnabled,
                        onCheckedChange = {
                            haptics.tap()
                            onSetBoringLinkSyncEnabled(it)
                        }
                    )
                }
                if (boringLinkLaunchIntent != null) {
                    OutlinedButton(
                        onClick = {
                            haptics.tap()
                            runCatching { context.startActivity(boringLinkLaunchIntent) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open BoringLink")
                    }
                }
            }
            }

            Text("BoringLauncher ${BuildConfig.VERSION_NAME} · Build ${BuildConfig.VERSION_CODE}",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp))

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
      }
      }
}

@Composable
private fun SurfaceStyleMiniPreview(style: SurfaceStyle) {
    val bgBrush = when (style) {
        SurfaceStyle.MINIMALIST -> Brush.linearGradient(listOf(Color(0xFF0E0E10), Color(0xFF151518)))
        SurfaceStyle.MATERIAL -> Brush.linearGradient(
            listOf(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.surfaceContainer)
        )
        SurfaceStyle.FLUID_EXPRESSIVE -> Brush.linearGradient(
            listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
        )
        SurfaceStyle.FROSTED -> Brush.linearGradient(listOf(Color(0xFF536982), Color(0xFF9EB5CF)))
        SurfaceStyle.NEON -> Brush.linearGradient(listOf(Color(0xFF05080D), Color(0xFF0E1D2D)))
        SurfaceStyle.NOTHING -> Brush.linearGradient(listOf(Color(0xFF000000), Color(0xFF111114)))
    }
    val dockColor = when (style) {
        SurfaceStyle.MINIMALIST -> Color(0xFF111113)
        SurfaceStyle.MATERIAL -> MaterialTheme.colorScheme.primaryContainer
        SurfaceStyle.FLUID_EXPRESSIVE -> MaterialTheme.colorScheme.secondaryContainer
        SurfaceStyle.FROSTED -> Color(0x66F2F6FC)
        SurfaceStyle.NEON -> Color(0xE60B1522)
        SurfaceStyle.NOTHING -> Color(0xFF0B0B0D)
    }
    val borderColor = when (style) {
        SurfaceStyle.MINIMALIST -> Color.White.copy(alpha = 0.28f)
        SurfaceStyle.FLUID_EXPRESSIVE -> MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
        SurfaceStyle.FROSTED -> Color.White.copy(alpha = 0.88f)
        SurfaceStyle.NEON -> Color(0xFF00E5FF)
        SurfaceStyle.NOTHING -> Color.White.copy(alpha = 0.34f)
        else -> Color.White.copy(alpha = 0.22f)
    }

    Box(
        modifier = Modifier
            .size(width = 44.dp, height = 34.dp)
            .clip(RoundedCornerShape(if (style == SurfaceStyle.MATERIAL) 8.dp else 11.dp))
            .background(bgBrush)
            .border(1.dp, borderColor, RoundedCornerShape(if (style == SurfaceStyle.MATERIAL) 8.dp else 11.dp))
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(if (style == SurfaceStyle.FLUID_EXPRESSIVE) 999.dp else 4.dp))
                .background(dockColor)
                .border(0.75.dp, borderColor, RoundedCornerShape(if (style == SurfaceStyle.FLUID_EXPRESSIVE) 999.dp else 4.dp))
        )
        if (style == SurfaceStyle.NOTHING) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFFD71921))
            )
            Row(
                modifier = Modifier.align(Alignment.TopStart).padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .size(2.5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.72f))
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SettingsAccordionCard(
    title: String,
    summary: String,
    icon: ImageVector,
    expanded: Boolean,
    cardBorder: Color,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val style = BoringThemeTokens.surfaces.style
    val isFlatMaterial = style == SurfaceStyle.MATERIAL
    val isExpressive = style == SurfaceStyle.FLUID_EXPRESSIVE
    val interactionSource = remember { MutableInteractionSource() }
    val cardShape = rememberAdaptiveCardShape(24.dp)
    val headerPressShape = rememberExpressivePressShape(
        interactionSource = interactionSource,
        restingCorner = adaptiveCardCorner(24.dp),
        pressedCorner = 14.dp,
        flatCorner = 16.dp
    )

    Surface(
        shape = cardShape,
        color = if (isExpressive) {
            androidx.compose.ui.graphics.lerp(
                MaterialTheme.colorScheme.surfaceContainerHigh,
                MaterialTheme.colorScheme.primaryContainer,
                if (expanded) 0.18f else 0.10f
            )
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (expanded) 0.72f else 0.44f)
        },
        modifier = Modifier
            .fillMaxWidth()
            .neonGlowBorder(cardShape, glowRadius = 10.dp, strokeWidth = 1.25.dp)

    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tactilePressScale(interactionSource, pressedScale = 0.97f)
                    .clip(headerPressShape)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        enabled = !expanded,
                        onClick = onToggle
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(if (isFlatMaterial) 10.dp else 13.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = if (isExpressive) 0.22f else 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!expanded) Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = "Open $title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(
                    animationSpec = if (isFlatMaterial) {
                        tween(durationMillis = 150)
                    } else {
                        spring(
                            dampingRatio = if (isExpressive) 0.68f else Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    }
                ) + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
private fun DefaultHomeBadge(
    isDefaultHome: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (isDefaultHome) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.errorContainer
        },
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (isDefaultHome) Icons.Outlined.CheckCircle else Icons.Outlined.Home,
                contentDescription = null,
                tint = if (isDefaultHome) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onErrorContainer
                },
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = if (isDefaultHome) "Default" else "Set Default",
                style = MaterialTheme.typography.labelMedium,
                color = if (isDefaultHome) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onErrorContainer
                },
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun PercentStepperRow(
    label: String,
    percent: Int,
    minPercent: Int,
    maxPercent: Int,
    step: Int,
    onChangePercent: (Int) -> Unit
) {
    val haptics = rememberBoringHaptics()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = {
                    val next = (percent - step).coerceAtLeast(minPercent)
                    if (next == minPercent) haptics.confirm() else haptics.tick()
                    onChangePercent(next)
                },
                enabled = percent > minPercent
            ) {
                Icon(Icons.Outlined.Remove, contentDescription = "Decrease $label")
            }
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            IconButton(
                onClick = {
                    val next = (percent + step).coerceAtMost(maxPercent)
                    if (next == maxPercent) haptics.confirm() else haptics.tick()
                    onChangePercent(next)
                },
                enabled = percent < maxPercent
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Increase $label")
            }
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    onChange: (Int) -> Unit
) {
    val haptics = rememberBoringHaptics()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = {
                    if (value > min) {
                        val next = value - 1
                        if (next == min) haptics.confirm() else haptics.tick()
                        onChange(next)
                    }
                },
                enabled = value > min
            ) {
                Icon(Icons.Outlined.Remove, contentDescription = "Decrease $label")
            }
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            IconButton(
                onClick = {
                    if (value < max) {
                        val next = value + 1
                        if (next == max) haptics.confirm() else haptics.tick()
                        onChange(next)
                    }
                },
                enabled = value < max
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Increase $label")
            }
        }
    }
}
