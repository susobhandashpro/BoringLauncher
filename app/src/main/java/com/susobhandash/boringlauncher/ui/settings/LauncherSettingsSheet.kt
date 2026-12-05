package com.susobhandash.boringlauncher.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Widgets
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.susobhandash.boringlauncher.R
import com.susobhandash.boringlauncher.core.model.DeviceFormFactor
import com.susobhandash.boringlauncher.core.model.DockBackgroundPreset
import com.susobhandash.boringlauncher.core.model.DockCornerPreset
import com.susobhandash.boringlauncher.core.model.DockStylePreset
import com.susobhandash.boringlauncher.core.model.FontFamilyPreset
import com.susobhandash.boringlauncher.core.model.GridSpec
import com.susobhandash.boringlauncher.core.model.IconShapePreset
import com.susobhandash.boringlauncher.core.model.SurfaceStyle
import com.susobhandash.boringlauncher.core.model.WallpaperScheduleMode
import com.susobhandash.boringlauncher.core.model.WallpaperTarget
import com.susobhandash.boringlauncher.data.icons.IconPackInfo
import com.susobhandash.boringlauncher.data.icons.IconPackManager
import com.susobhandash.boringlauncher.data.preferences.LauncherPreferences
import com.susobhandash.boringlauncher.data.wallpaper.WallpaperEngine
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.ui.theme.toComposeShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class SettingsSection {
    ICONS,
    DOCK,
    TYPOGRAPHY,
    THEME,
    WALLPAPER,
    GRID_GESTURES
}

/**
 * Premium accordion-segmented Launcher Settings sheet where only one section expands at a time.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LauncherSettingsSheet(
    formFactor: DeviceFormFactor,
    storedGrid: GridSpec,
    preferences: LauncherPreferences,
    iconPackManager: IconPackManager,
    wallpaperEngine: WallpaperEngine,
    isDefaultHome: Boolean,
    isAccessibilityEnabled: Boolean,
    onSelectSurfaceStyle: (SurfaceStyle) -> Unit,
    onSelectIconPack: (String?) -> Unit,
    onSetUseSeparateDrawerIconPack: (Boolean) -> Unit,
    onSelectDrawerIconPack: (String?) -> Unit,
    onSetThemedIcons: (Boolean) -> Unit,
    onSelectIconShape: (IconShapePreset) -> Unit,
    onSetIconScale: (Float) -> Unit,
    onSelectFontPreset: (FontFamilyPreset) -> Unit,
    onImportCustomFont: () -> Unit,
    onSetFontScale: (Float) -> Unit,
    onSetShowHomeLabels: (Boolean) -> Unit,
    onSetDockEnabled: (Boolean) -> Unit,
    onSelectDockStyle: (DockStylePreset) -> Unit,
    onSelectDockBackground: (DockBackgroundPreset) -> Unit,
    onSetDockOpacity: (Float) -> Unit,
    onSelectDockCorners: (DockCornerPreset) -> Unit,
    onSetDockShowLabels: (Boolean) -> Unit,
    onSetWallpaperEnabled: (Boolean) -> Unit,
    onPickWallpaperFolder: () -> Unit,
    onSelectWallpaperMode: (WallpaperScheduleMode) -> Unit,
    onSelectWallpaperInterval: (Int) -> Unit,
    onSelectWallpaperTarget: (WallpaperTarget) -> Unit,
    onSelectWallpaperScrim: (Float) -> Unit,
    onApplyWallpaperNow: () -> Unit,
    onUpdateGrid: (GridSpec) -> Unit,
    onSetDoubleTapToLock: (Boolean) -> Unit,
    onSetSwipeDownNotifications: (Boolean) -> Unit,
    onCreateEmptyFolder: () -> Unit,
    onOpenWidgetPicker: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onRequestDefaultHome: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onDismiss: () -> Unit
) {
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

    var expandedSection by remember { mutableStateOf<SettingsSection?>(null) }
    fun toggleSection(section: SettingsSection) {
        expandedSection = if (expandedSection == section) null else section
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                        text = if (formFactor == DeviceFormFactor.TABLET) {
                            "Tablet profile • ${storedGrid.dockCapacity}-icon dock"
                        } else {
                            "Phone profile • ${storedGrid.dockCapacity}-icon dock"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                DefaultHomeBadge(
                    isDefaultHome = isDefaultHome,
                    onClick = if (isDefaultHome) onOpenHomeSettings else onRequestDefaultHome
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

            // 1. Icons & Shapes
            val homePackLabel = iconPacks.firstOrNull { it.packageName == preferences.iconPackPackage }?.label
                ?: if (preferences.themedIconsEnabled) "Themed System" else "Default"
            val drawerPackLabel = if (preferences.useSeparateDrawerIconPack) {
                iconPacks.firstOrNull { it.packageName == preferences.drawerIconPackPackage }?.label
                    ?: if (preferences.themedIconsEnabled) "Themed System" else "Default"
            } else null
            val packSummary = if (drawerPackLabel != null) {
                "Home: $homePackLabel • Drawer: $drawerPackLabel"
            } else {
                homePackLabel
            }

            SettingsAccordionCard(
                title = "Icons & Shapes",
                summary = "$packSummary • ${preferences.iconShape.displayName} • ${(preferences.iconScale * 100).roundToInt()}%",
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
                    label = "Icon Size",
                    percent = (preferences.iconScale * 100).roundToInt(),
                    minPercent = 80,
                    maxPercent = 125,
                    step = 5,
                    onChangePercent = { onSetIconScale(it / 100f) }
                )
            }

            // 2. Dock Customization
            val dockSummary = if (!preferences.dockEnabled) {
                "Hidden"
            } else {
                "${preferences.dockStyle.displayName} • ${storedGrid.dockCapacity} slots • ${preferences.dockBackground.displayName}"
            }
            val maxDock = if (formFactor == DeviceFormFactor.TABLET) {
                GridSpec.TABLET_DOCK_CAPACITY
            } else {
                GridSpec.PHONE_DOCK_CAPACITY
            }
            val minDock = if (formFactor == DeviceFormFactor.TABLET) 4 else 3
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

            // 2. Font & Labels
            val fontSummary = if (preferences.fontPreset == FontFamilyPreset.CUSTOM && preferences.customFontName != null) {
                preferences.customFontName
            } else {
                preferences.fontPreset.displayName
            }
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
                        val previewFamily = when (preset) {
                            FontFamilyPreset.SYSTEM -> FontFamily.Default
                            FontFamilyPreset.SANS_CLEAN -> FontFamily.SansSerif
                            FontFamilyPreset.SERIF_EDITORIAL -> FontFamily.Serif
                            FontFamilyPreset.MONOSPACE_TECH -> FontFamily.Monospace
                            FontFamilyPreset.CUSTOM -> FontFamily.Default
                        }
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
                        onCheckedChange = onSetShowHomeLabels
                    )
                }
            }

            // 3. Surface & Theme
            SettingsAccordionCard(
                title = "Surface Aesthetic",
                summary = preferences.surfaceStyle.displayName,
                icon = Icons.Outlined.Palette,
                expanded = expandedSection == SettingsSection.THEME,
                cardBorder = tokens.cardBorder,
                onToggle = { toggleSection(SettingsSection.THEME) }
            ) {
                SurfaceStyle.entries.forEach { style ->
                    val selected = style == preferences.surfaceStyle
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            else Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectSurfaceStyle(style) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SurfaceStyleMiniPreview(style = style)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = style.displayName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = style.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            RadioButton(
                                selected = selected,
                                onClick = { onSelectSurfaceStyle(style) }
                            )
                        }
                    }
                }
            }

            // 4. Wallpaper Engine
            val wallpaperSummary = if (preferences.wallpaperEngineEnabled) {
                "${preferences.wallpaperScheduleMode.displayName} • ${preferences.wallpaperTarget.displayName}"
            } else if (preferences.wallpaperScrimAlpha > 0f) {
                "Home dim ${(preferences.wallpaperScrimAlpha * 100).roundToInt()}%"
            } else {
                "Off"
            }
            SettingsAccordionCard(
                title = "Wallpaper Engine",
                summary = wallpaperSummary,
                icon = Icons.Outlined.Wallpaper,
                expanded = expandedSection == SettingsSection.WALLPAPER,
                cardBorder = tokens.cardBorder,
                onToggle = { toggleSection(SettingsSection.WALLPAPER) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-rotate from local folder", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Optional Day/Night or timed rotation",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.wallpaperEngineEnabled,
                        onCheckedChange = onSetWallpaperEnabled
                    )
                }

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

                if (preferences.wallpaperEngineEnabled || preferences.wallpaperFolderUri != null) {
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

                    if (preferences.wallpaperFolderUri != null) {
                        Button(
                            onClick = onApplyWallpaperNow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Rotate Wallpaper Now")
                        }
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
            }

            // 5. Grid & Gestures
            SettingsAccordionCard(
                title = "Grid & Gestures",
                summary = "${storedGrid.columns}×${storedGrid.rows} • ${storedGrid.pageCount} pages • ${if (isAccessibilityEnabled) "Gestures active" else "Setup lock"}",
                icon = Icons.Outlined.GridView,
                expanded = expandedSection == SettingsSection.GRID_GESTURES,
                cardBorder = tokens.cardBorder,
                onToggle = { toggleSection(SettingsSection.GRID_GESTURES) }
            ) {
                StepperRow(
                    label = "Columns",
                    value = storedGrid.columns,
                    min = 3,
                    max = 8,
                    onChange = { onUpdateGrid(storedGrid.copy(columns = it)) }
                )
                StepperRow(
                    label = "Rows",
                    value = storedGrid.rows,
                    min = 3,
                    max = 8,
                    onChange = { onUpdateGrid(storedGrid.copy(rows = it)) }
                )
                StepperRow(
                    label = "Home Pages",
                    value = storedGrid.pageCount,
                    min = 1,
                    max = 6,
                    onChange = { onUpdateGrid(storedGrid.copy(pageCount = it)) }
                )

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Double-tap empty home to lock", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Preserves fingerprint & face unlock",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.doubleTapToLockEnabled,
                        onCheckedChange = onSetDoubleTapToLock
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
                        onCheckedChange = onSetSwipeDownNotifications
                    )
                }

                if (isAccessibilityEnabled) {
                    Text(
                        text = "Accessibility gesture service is active",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    OutlinedButton(
                        onClick = onOpenAccessibilitySettings,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Enable Accessibility Gesture Service")
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SurfaceStyleMiniPreview(style: SurfaceStyle) {
    val bgBrush = when (style) {
        SurfaceStyle.MINIMALIST -> Brush.linearGradient(listOf(Color(0xFF1A1B1E), Color(0xFF2B2C32)))
        SurfaceStyle.MATERIAL -> Brush.linearGradient(
            listOf(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.surfaceContainer)
        )
        SurfaceStyle.FLUID_EXPRESSIVE -> Brush.linearGradient(
            listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
        )
        SurfaceStyle.FROSTED -> Brush.linearGradient(listOf(Color(0xFF5D6B82), Color(0xFF93A5C0)))
    }
    val dockColor = when (style) {
        SurfaceStyle.MINIMALIST -> Color(0xE6141416)
        SurfaceStyle.MATERIAL -> MaterialTheme.colorScheme.primaryContainer
        SurfaceStyle.FLUID_EXPRESSIVE -> MaterialTheme.colorScheme.secondaryContainer
        SurfaceStyle.FROSTED -> Color(0xB8F2F6FC)
    }
    val borderColor = when (style) {
        SurfaceStyle.FLUID_EXPRESSIVE -> MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
        SurfaceStyle.FROSTED -> Color.White.copy(alpha = 0.80f)
        else -> Color.White.copy(alpha = 0.25f)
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
    }
}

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
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "accordionChevron"
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (expanded) 0.55f else 0.36f),
        border = BorderStroke(1.dp, cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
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
                Icon(
                    imageVector = Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.rotate(chevronRotation)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { onChangePercent((percent - step).coerceAtLeast(minPercent)) },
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
                onClick = { onChangePercent((percent + step).coerceAtMost(maxPercent)) },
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { if (value > min) onChange(value - 1) },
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
                onClick = { if (value < max) onChange(value + 1) },
                enabled = value < max
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Increase $label")
            }
        }
    }
}
