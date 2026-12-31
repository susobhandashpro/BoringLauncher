package com.susobhandash.boringlauncher.ui.widgets

import android.content.pm.ApplicationInfo
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.susobhandash.boringlauncher.core.model.GridSpec
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.data.db.BuiltinWidgetType
import com.susobhandash.boringlauncher.data.db.HomePlacementEntity
import com.susobhandash.boringlauncher.data.db.LauncherDao
import com.susobhandash.boringlauncher.data.db.PlacementItemType
import com.susobhandash.boringlauncher.data.db.WidgetStackItemEntity
import com.susobhandash.boringlauncher.data.widgets.GridCellMetrics
import com.susobhandash.boringlauncher.data.widgets.LauncherWidgetHost
import com.susobhandash.boringlauncher.data.widgets.WidgetResizeBounds
import com.susobhandash.boringlauncher.ui.components.ActionSheetQuickBar
import com.susobhandash.boringlauncher.ui.components.QuickBarAction
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.ui.theme.ThemedActionPill
import com.susobhandash.boringlauncher.ui.theme.ThemedLauncherDialog
import com.susobhandash.boringlauncher.ui.theme.launcherTextFieldColors
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics
import com.susobhandash.boringlauncher.ui.theme.tactilePressScale
import com.susobhandash.utilities.buddy.BuddyRuntime
import com.susobhandash.utilities.buddy.model.BuddyAnimationFrequency
import com.susobhandash.utilities.buddy.model.BuddyBehaviorMode

/**
 * Long-press context sheet for built-in and 3rd-party widgets with a fixed top bar
 * (Move, Resize, Options, Remove) and variable widget controls below.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WidgetActionSheet(
    placement: HomePlacementEntity,
    activeGrid: GridSpec,
    title: String,
    stackItems: List<WidgetStackItemEntity> = emptyList(),
    widgetHost: LauncherWidgetHost? = null,
    cellMetrics: GridCellMetrics? = null,
    installedApps: List<InstalledApp> = emptyList(),
    onStartEdgeResize: () -> Unit,
    onResize: (newSpanCols: Int, newSpanRows: Int) -> Unit,
    onToggleTransparentBackground: (Boolean) -> Unit,
    onToggleThemedBackground: (Boolean) -> Unit = {},
    onUpdateClockConfig: (ClockWidgetConfig) -> Unit,
    onUpdatePhotoSliderConfig: (PhotoSliderConfig) -> Unit,
    onUpdateScreenTimeConfig: (ScreenTimeWidgetConfig) -> Unit = {},
    onUpdateSearchConfig: (SearchWidgetConfig) -> Unit = {},
    onUpdateCalendarConfig: (CalendarAgendaConfig) -> Unit = {},
    onSaveGrid: (WidgetStackItemEntity?, String) -> Unit = { _, _ -> },
    onUpdateQuickActionsConfig: (QuickActionsWidgetConfig) -> Unit = {},
    onUpdateMediaPlayerConfig: (MediaPlayerWidgetConfig) -> Unit = {},
    onUpdateStackMediaPlayerConfig: (WidgetStackItemEntity, MediaPlayerWidgetConfig) -> Unit = { _, _ -> },
    onPickPhotoSliderFolder: () -> Unit,
    onEditScribble: () -> Unit,
    onAddWidgetToStack: () -> Unit = {},
    onMoveStackItem: (WidgetStackItemEntity, Int) -> Unit = { _, _ -> },
    onRemoveStackItem: (WidgetStackItemEntity) -> Unit = {},
    onPickStackPhotoFolder: (WidgetStackItemEntity) -> Unit = {},
    onEditStackScribble: (Long) -> Unit = {},
    onManageLinkNotes: () -> Unit = {},
    onOpenBuddySettings: () -> Unit = {},
    onStartMove: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = rememberBoringHaptics()
    val isClock = placement.itemType == PlacementItemType.BUILTIN_WIDGET.name &&
        placement.builtinWidgetType == BuiltinWidgetType.CLOCK.name
    val isScribble = placement.itemType == PlacementItemType.BUILTIN_WIDGET.name &&
        placement.builtinWidgetType == BuiltinWidgetType.SCRIBBLE_PAD.name
    val isLinkNotes = placement.itemType == PlacementItemType.BUILTIN_WIDGET.name &&
        placement.builtinWidgetType == BuiltinWidgetType.LINK_NOTES.name
    val isPhotoSlider = placement.itemType == PlacementItemType.BUILTIN_WIDGET.name &&
        placement.builtinWidgetType == BuiltinWidgetType.PHOTO_SLIDER.name
    val isScreenTime = placement.itemType == PlacementItemType.BUILTIN_WIDGET.name &&
        placement.builtinWidgetType == BuiltinWidgetType.SCREEN_TIME.name
    val isSearch = placement.itemType == PlacementItemType.BUILTIN_WIDGET.name &&
        placement.builtinWidgetType == BuiltinWidgetType.SEARCH.name
    val isQuickActions = placement.itemType == PlacementItemType.BUILTIN_WIDGET.name &&
        placement.builtinWidgetType == BuiltinWidgetType.QUICK_ACTIONS.name
    val isMediaPlayer = placement.itemType == PlacementItemType.BUILTIN_WIDGET.name &&
        placement.builtinWidgetType == BuiltinWidgetType.MEDIA_PLAYER.name
    val isWidgetStack = placement.itemType == PlacementItemType.BUILTIN_WIDGET.name &&
        placement.builtinWidgetType == BuiltinWidgetType.WIDGET_STACK.name
    val isCalendarAgenda = placement.itemType == PlacementItemType.BUILTIN_WIDGET.name &&
        placement.builtinWidgetType == BuiltinWidgetType.CALENDAR_AGENDA.name
    val isBuddyPlayground = placement.itemType == PlacementItemType.BUILTIN_WIDGET.name &&
        placement.builtinWidgetType == BuiltinWidgetType.BUDDY_PLAYGROUND.name
    val appearance = WidgetAppearanceConfig.parse(placement.widgetConfigJson)
    val resizeBounds = remember(placement.id, placement.appWidgetId, placement.spanCols, placement.spanRows, activeGrid, cellMetrics) {
        if (placement.itemType == PlacementItemType.APP_WIDGET.name && widgetHost != null) {
            widgetHost.resolveResizeBounds(
                appWidgetId = placement.appWidgetId,
                currentCols = placement.spanCols,
                currentRows = placement.spanRows,
                grid = activeGrid,
                cellMetrics = cellMetrics
            )
        } else {
            WidgetResizeBounds(1, activeGrid.columns, 1, activeGrid.rows)
        }
    }

    var showSizeSteppers by remember { mutableStateOf(false) }
    var showGrid by remember(placement.id) { mutableStateOf(false) }
    var gridChild by remember(placement.id) { mutableStateOf<WidgetStackItemEntity?>(null) }
    var editingMediaStackItem by remember { mutableStateOf<WidgetStackItemEntity?>(null) }
    var showMediaPlayerPicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            ActionSheetQuickBar(
                actions = listOf(
                    QuickBarAction(
                        icon = Icons.Outlined.OpenWith,
                        label = "Move",
                        onClick = {
                            onDismiss()
                            onStartMove()
                        }
                    ),
                    QuickBarAction(
                        icon = Icons.Outlined.AspectRatio,
                        label = "Resize",
                        onClick = {
                            onDismiss()
                            onStartEdgeResize()
                        }
                    ),
                    QuickBarAction(
                        icon = if (isScribble || isLinkNotes) Icons.Outlined.EditNote else Icons.Outlined.Tune,
                        label = if (isScribble || isLinkNotes) "Edit" else "Size Grid",
                        onClick = {
                            when {
                                isScribble -> {
                                    onDismiss()
                                    onEditScribble()
                                }
                                isLinkNotes -> {
                                    onDismiss()
                                    onManageLinkNotes()
                                }
                                else -> showSizeSteppers = !showSizeSteppers
                            }
                        }
                    ),
                    QuickBarAction(
                        icon = Icons.Outlined.DeleteOutline,
                        label = "Remove",
                        destructive = true,
                        onClick = {
                            onDismiss()
                            onRemove()
                        }
                    )
                )
            )

            if (showSizeSteppers) {
                HorizontalDivider()
                Text(
                    text = "Exact Grid Span",
                    style = MaterialTheme.typography.labelLarge
                )
                val stepMinCols = minOf(resizeBounds.minCols, placement.spanCols).coerceIn(1, activeGrid.columns)
                val stepMaxCols = maxOf(resizeBounds.maxCols, placement.spanCols).coerceIn(stepMinCols, activeGrid.columns)
                val stepMinRows = minOf(resizeBounds.minRows, placement.spanRows).coerceIn(1, activeGrid.rows)
                val stepMaxRows = maxOf(resizeBounds.maxRows, placement.spanRows).coerceIn(stepMinRows, activeGrid.rows)
                WidgetStepperRow(
                    label = "Width (cells)",
                    value = placement.spanCols,
                    min = stepMinCols,
                    max = stepMaxCols,
                    onChange = { onResize(it, placement.spanRows) }
                )
                WidgetStepperRow(
                    label = "Height (cells)",
                    value = placement.spanRows,
                    min = stepMinRows,
                    max = stepMaxRows,
                    onChange = { onResize(placement.spanCols, it) }
                )
                if (placement.itemType == PlacementItemType.APP_WIDGET.name &&
                    (resizeBounds.minCols > 1 || resizeBounds.maxCols < activeGrid.columns ||
                        resizeBounds.minRows > 1 || resizeBounds.maxRows < activeGrid.rows)
                ) {
                    Text(
                        text = if (!resizeBounds.canResizeHorizontal && !resizeBounds.canResizeVertical) {
                            "Provider locks this widget to ${resizeBounds.minCols}×${resizeBounds.minRows}."
                        } else {
                            "Provider limits: ${resizeBounds.minCols}×${resizeBounds.minRows} to ${resizeBounds.maxCols}×${resizeBounds.maxRows}."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isClock) {
                val clockConfig = ClockWidgetConfig.parse(placement.widgetConfigJson)
                val previewNow = remember { java.time.LocalDateTime.now() }
                val activeStyles = if (clockConfig.isAnalog) {
                    ClockStyle.analogStyles
                } else {
                    ClockStyle.digitalStyles
                }

                HorizontalDivider()
                Text(
                    text = "Clock Mode",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !clockConfig.isAnalog,
                        onClick = {
                            if (clockConfig.isAnalog) {
                                onUpdateClockConfig(
                                    clockConfig.copy(style = ClockStyle.EDITORIAL_BAR)
                                )
                            }
                        },
                        label = { Text("Digital") }
                    )
                    FilterChip(
                        selected = clockConfig.isAnalog,
                        onClick = {
                            if (!clockConfig.isAnalog) {
                                onUpdateClockConfig(
                                    clockConfig.copy(style = ClockStyle.CLASSIC_SWISS)
                                )
                            }
                        },
                        label = { Text("Analog") }
                    )
                    if (!clockConfig.isAnalog) {
                        FilterChip(
                            selected = clockConfig.use24Hour,
                            onClick = {
                                onUpdateClockConfig(clockConfig.copy(use24Hour = !clockConfig.use24Hour))
                            },
                            label = { Text("24-Hour") }
                        )
                    }
                }

                Text(
                    text = if (clockConfig.isAnalog) "Analog Faces" else "Digital Styles",
                    style = MaterialTheme.typography.labelLarge
                )

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(activeStyles, key = { it.name }) { candidate ->
                        val selected = candidate == clockConfig.style
                        val cardInteraction = remember { MutableInteractionSource() }
                        val cardBg by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            animationSpec = tween(200),
                            label = "clockPreviewBg"
                        )
                        val cardScale by animateFloatAsState(
                            targetValue = if (selected) 1.03f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "clockPreviewScale"
                        )
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = cardBg,
                            border = BorderStroke(
                                width = if (selected) 1.8.dp else 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier
                                .width(118.dp)
                                .tactilePressScale(cardInteraction, pressedScale = 0.93f)
                                .graphicsLayer {
                                    scaleX = cardScale
                                    scaleY = cardScale
                                }
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(
                                    interactionSource = cardInteraction,
                                    indication = null,
                                    onClick = {
                                        onUpdateClockConfig(clockConfig.copy(style = candidate))
                                    }
                                )
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ClockFaceContent(
                                    config = ClockWidgetConfig(
                                        style = candidate,
                                        use24Hour = clockConfig.use24Hour
                                    ),
                                    now = previewNow,
                                    previewMode = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                )
                                Text(
                                    text = candidate.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    }
                                ) {
                                    Text(
                                        text = candidate.vibeTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isPhotoSlider) {
                val photoConfig = PhotoSliderConfig.parse(placement.widgetConfigJson)
                HorizontalDivider()
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            onPickPhotoSliderFolder()
                            onDismiss()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = if (photoConfig.folderName != null) {
                                    "Photo Folder: ${photoConfig.folderName}"
                                } else {
                                    "Choose Photo Folder"
                                },
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Medium,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = if (photoConfig.folderName != null) "Change" else "Browse",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "Slide Animation",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PhotoSlideTransition.entries.forEach { transition ->
                        FilterChip(
                            selected = photoConfig.transition == transition,
                            onClick = {
                                onUpdatePhotoSliderConfig(photoConfig.copy(transition = transition))
                            },
                            label = { Text(transition.displayName) }
                        )
                    }
                }

                Text(
                    text = "Slide Duration",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(0, 3, 5, 8, 15, 30).forEach { sec ->
                        FilterChip(
                            selected = photoConfig.intervalSeconds == sec,
                            onClick = {
                                onUpdatePhotoSliderConfig(photoConfig.copy(intervalSeconds = sec))
                            },
                            label = { Text(if (sec == 0) "0s · Manual" else "${sec}s") }
                        )
                    }
                }
            }

            if (isScreenTime) {
                val screenTimeConfig = ScreenTimeWidgetConfig.parse(placement.widgetConfigJson)
                HorizontalDivider()
                Text(
                    text = "Daily Screen-Time Goal",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(60, 120, 180, 240, 300).forEach { mins ->
                        FilterChip(
                            selected = screenTimeConfig.dailyGoalMinutes == mins,
                            onClick = {
                                onUpdateScreenTimeConfig(screenTimeConfig.copy(dailyGoalMinutes = mins))
                            },
                            label = { Text("${mins / 60}h") }
                        )
                    }
                }
            }

            if (isSearch) {
                val searchConfig = SearchWidgetConfig.parse(placement.widgetConfigJson)
                HorizontalDivider()
                Text(
                    text = "Search Engine",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SearchEnginePreset.entries.forEach { preset ->
                        FilterChip(
                            selected = searchConfig.engine == preset,
                            onClick = {
                                haptics.tap()
                                onUpdateSearchConfig(searchConfig.copy(engine = preset))
                            },
                            label = { Text(preset.displayName) }
                        )
                    }
                }
            }

            if (placement.builtinWidgetType == BuiltinWidgetType.CONTROL_GRID.name) {
                androidx.compose.material3.Button(onClick = { showGrid = true }) {
                    Text("Customize control grid")
                }
            }

            if (isBuddyPlayground) {
                BuddyRuntime.ensureLoaded(context)
                val buddyPrefs by BuddyRuntime.preferences.collectAsState()
                HorizontalDivider()
                BuddySizeControl(
                    sizeScale = buddyPrefs.sizeScale,
                    onSizeScaleChange = { nextScale ->
                        BuddyRuntime.updatePreferences(context) { it.copy(sizeScale = nextScale) }
                    }
                )
                Text(
                    text = "Buddy Personality",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BuddyBehaviorMode.entries.forEach { mode ->
                        FilterChip(
                            selected = buddyPrefs.behaviorMode == mode,
                            onClick = {
                                haptics.tap()
                                BuddyRuntime.updatePreferences(context) { it.copy(behaviorMode = mode) }
                            },
                            label = { Text(mode.displayName) }
                        )
                    }
                }
                Text(
                    text = "Animation Frequency",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BuddyAnimationFrequency.entries.forEach { freq ->
                        FilterChip(
                            selected = buddyPrefs.animationFrequency == freq,
                            onClick = {
                                haptics.tap()
                                BuddyRuntime.updatePreferences(context) { it.copy(animationFrequency = freq) }
                            },
                            label = { Text(freq.displayName) }
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        haptics.confirm()
                        BuddyRuntime.triggerHideAndPeekNow(context, enableRoamOverlay = true)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Sneak Behind a Home Widget Now")
                }
                OutlinedButton(
                    onClick = {
                        haptics.tap()
                        onDismiss()
                        onOpenBuddySettings()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open Buddy Settings (Occasions & Shake)")
                }
            }

            if (isCalendarAgenda) {
                val calConfig = CalendarAgendaConfig.parse(placement.widgetConfigJson)
                HorizontalDivider()
                Text(
                    text = "Calendar Style",
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    text = "Choose a month grid, horizontal day strip, or sorted month events list.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CalendarWidgetVariant.entries.forEach { variant ->
                        FilterChip(
                            selected = calConfig.variant == variant,
                            onClick = {
                                haptics.tap()
                                onUpdateCalendarConfig(calConfig.copy(variant = variant))
                            },
                            label = { Text(variant.displayName) }
                        )
                    }
                }
            }

            if (isQuickActions) {
                val qaConfig = QuickActionsWidgetConfig.parse(placement.widgetConfigJson)
                HorizontalDivider()
                Text(
                    text = "Quick Actions (${qaConfig.actions.size}/4)",
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    text = "Select 1 to 4 actions. Widget width adjusts to match your selection.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    QuickActionItem.entries.forEach { item ->
                        val selected = item in qaConfig.actions
                        val canSelect = selected || qaConfig.actions.size < 4
                        val canDeselect = !selected || qaConfig.actions.size > 1
                        FilterChip(
                            selected = selected,
                            enabled = canSelect && canDeselect,
                            onClick = {
                                val nextActions = if (selected) {
                                    if (qaConfig.actions.size > 1) qaConfig.actions - item else qaConfig.actions
                                } else {
                                    if (qaConfig.actions.size < 4) qaConfig.actions + item else qaConfig.actions
                                }
                                if (nextActions != qaConfig.actions) {
                                    haptics.tap()
                                    onUpdateQuickActionsConfig(qaConfig.copy(actions = nextActions))
                                } else {
                                    haptics.reject()
                                }
                            },
                            label = { Text(item.displayName) }
                        )
                    }
                }
            }

            if (isMediaPlayer) {
                val mediaConfig = MediaPlayerWidgetConfig.parse(placement.widgetConfigJson)
                val selectedPkg = mediaConfig.preferredPlayerPackage
                val selectedLabel = remember(selectedPkg, installedApps) {
                    selectedPkg?.let { pkg ->
                        installedApps.firstOrNull { it.packageName == pkg }?.label
                            ?: runCatching {
                                val info = context.packageManager.getApplicationInfo(pkg, 0)
                                context.packageManager.getApplicationLabel(info).toString()
                            }.getOrNull()
                            ?: pkg.substringAfterLast('.')
                    }
                }
                HorizontalDivider()
                Text(
                    text = "Linked Music Player",
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    text = "Shown when idle and opened when tapping outside playback buttons.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            haptics.tap()
                            editingMediaStackItem = null
                            showMediaPlayerPicker = true
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = selectedLabel ?: "Auto (Active Session)",
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Medium,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = if (selectedPkg != null) "Change" else "Choose",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            if (isWidgetStack) {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Stacked Widgets (${stackItems.size})",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Button(
                        onClick = {
                            onDismiss()
                            onAddWidgetToStack()
                        }
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Widget")
                    }
                }
                if (stackItems.isEmpty()) {
                    Text(
                        text = "Stack is empty. Add built-in or 3rd-party widgets to swipe between them.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        stackItems.forEachIndexed { idx, child ->
                            val childLabel = if (child.itemType == PlacementItemType.APP_WIDGET.name) {
                                widgetHost?.getAppWidgetInfo(child.appWidgetId)
                                    ?.loadLabel(context.packageManager)
                                    ?.takeIf { it.isNotBlank() }
                                    ?: child.packageName.substringAfterLast('.')
                            } else {
                                BuiltinWidgetType.entries
                                    .firstOrNull { it.name == child.builtinWidgetType }
                                    ?.displayName
                                    ?: "Widget"
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${idx + 1}. $childLabel",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (child.itemType == PlacementItemType.BUILTIN_WIDGET.name &&
                                            child.builtinWidgetType == BuiltinWidgetType.SCRIBBLE_PAD.name
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    onDismiss()
                                                    onEditStackScribble(LauncherDao.STACK_SCRIBBLE_ID_OFFSET - child.id)
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Outlined.EditNote, "Edit scribble", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        if (child.itemType == PlacementItemType.BUILTIN_WIDGET.name &&
                                            child.builtinWidgetType == BuiltinWidgetType.PHOTO_SLIDER.name
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    onDismiss()
                                                    onPickStackPhotoFolder(child)
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Outlined.PhotoLibrary, "Pick photo folder", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        if (child.itemType == PlacementItemType.BUILTIN_WIDGET.name &&
                                            child.builtinWidgetType == BuiltinWidgetType.CONTROL_GRID.name
                                        ) {
                                            IconButton(onClick = { gridChild = child; showGrid = true }) {
                                                Icon(Icons.Outlined.Settings, "Customize control grid")
                                            }
                                        }
                                        if (child.itemType == PlacementItemType.BUILTIN_WIDGET.name &&
                                            child.builtinWidgetType == BuiltinWidgetType.MEDIA_PLAYER.name
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    haptics.tap()
                                                    editingMediaStackItem = child
                                                    showMediaPlayerPicker = true
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Outlined.MusicNote, "Choose music player", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        if (stackItems.size > 1) {
                                            IconButton(
                                                onClick = { onMoveStackItem(child, -1) },
                                                enabled = idx > 0,
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Outlined.KeyboardArrowUp, "Move up", modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(
                                                onClick = { onMoveStackItem(child, 1) },
                                                enabled = idx < stackItems.lastIndex,
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Outlined.KeyboardArrowDown, "Move down", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        IconButton(
                                            onClick = { onRemoveStackItem(child) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Outlined.Close, "Remove from stack", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isScribble || isPhotoSlider) {
                HorizontalDivider()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            haptics.tap()
                            showSizeSteppers = !showSizeSteppers
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = "Exact Grid Span (${placement.spanCols}×${placement.spanRows})",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }

            HorizontalDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        haptics.tap()
                        onToggleTransparentBackground(!appearance.transparentBackground)
                    }
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Transparent Background",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Hide card fill & border so widget floats on wallpaper",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = appearance.transparentBackground,
                    onCheckedChange = {
                        haptics.tap()
                        onToggleTransparentBackground(it)
                    }
                )
            }

            if (placement.itemType == PlacementItemType.APP_WIDGET.name) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            haptics.tap()
                            onToggleThemedBackground(!appearance.useThemedBackground)
                        }
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Themed Background",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Wrap transparent widget in active Frosted / Material / Minimal / Expressive / Neon surface",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = appearance.transparentBackground && appearance.useThemedBackground,
                        onCheckedChange = {
                            haptics.tap()
                            onToggleThemedBackground(it)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showGrid) {
        val target = gridChild
        GridEditor(
            placement.spanCols, placement.spanRows,
            if (target == null) placement.widgetConfigJson else target.widgetConfigJson,
            onSave = { onSaveGrid(target, it); showGrid = false; gridChild = null },
            onDismiss = { showGrid = false; gridChild = null }
        )
    }

    if (showMediaPlayerPicker) {
        val currentConfig = editingMediaStackItem?.let { MediaPlayerWidgetConfig.parse(it.widgetConfigJson) }
            ?: MediaPlayerWidgetConfig.parse(placement.widgetConfigJson)
        MediaPlayerAppPickerDialog(
            installedApps = installedApps,
            selectedPackage = currentConfig.preferredPlayerPackage,
            onSelectPackage = { pkg ->
                val updated = currentConfig.copy(preferredPlayerPackage = pkg)
                val stackTarget = editingMediaStackItem
                if (stackTarget != null) {
                    onUpdateStackMediaPlayerConfig(stackTarget, updated)
                } else {
                    onUpdateMediaPlayerConfig(updated)
                }
                showMediaPlayerPicker = false
                editingMediaStackItem = null
            },
            onDismiss = {
                showMediaPlayerPicker = false
                editingMediaStackItem = null
            }
        )
    }
}

@Composable
private fun MediaPlayerAppPickerDialog(
    installedApps: List<InstalledApp>,
    selectedPackage: String?,
    onSelectPackage: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tokens = BoringThemeTokens.surfaces
    var query by remember { mutableStateOf("") }
    val audioCandidates = remember(installedApps) {
        val knownMediaHints = setOf(
            "spotify", "music", "audio", "podcast", "youtube", "soundcloud",
            "tidal", "deezer", "poweramp", "musicolet", "symfonium", "vlc",
            "audible", "jiosaavn", "gaana", "wynk", "amazon.mp3", "apple.android.music"
        )
        installedApps
            .distinctBy { it.packageName }
            .sortedWith(
                compareByDescending<InstalledApp> { it.packageName == selectedPackage }
                    .thenByDescending { app ->
                        val pkg = app.packageName.lowercase()
                        val isAudioCat = runCatching {
                            context.packageManager.getApplicationInfo(app.packageName, 0).category == ApplicationInfo.CATEGORY_AUDIO
                        }.getOrDefault(false)
                        isAudioCat || knownMediaHints.any { hint -> pkg.contains(hint) }
                    }
                    .thenBy { it.label.lowercase() }
            )
    }
    val filtered = remember(audioCandidates, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) audioCandidates
        else audioCandidates.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
    }

    ThemedLauncherDialog(
        title = "Choose Music Player",
        subtitle = "Music and audio apps appear first",
        onDismiss = onDismiss
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text("Search installed apps") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            colors = launcherTextFieldColors(),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item(key = "auto_session") {
                val isSelected = selectedPackage == null
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else tokens.badgeContainer.copy(alpha = 0.72f),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else tokens.cardBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectPackage(null) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MusicNote,
                            contentDescription = null,
                            tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else tokens.badgeContent,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto (Active Session)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else tokens.badgeContent
                            )
                            Text(
                                text = "Follow whichever media session is active",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                } else {
                                    tokens.badgeContent.copy(alpha = 0.78f)
                                }
                            )
                        }
                    }
                }
            }
            items(filtered, key = { it.packageName }) { app ->
                val isSelected = app.packageName == selectedPackage
                val appIcon = remember(app.packageName) {
                    runCatching {
                        context.packageManager.getApplicationIcon(app.packageName)
                            .toBitmap(width = 96, height = 96)
                            .asImageBitmap()
                    }.getOrNull()
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else tokens.badgeContainer.copy(alpha = 0.72f),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else tokens.cardBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectPackage(app.packageName) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (appIcon != null) {
                            Image(
                                bitmap = appIcon,
                                contentDescription = app.label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.MusicNote,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else tokens.badgeContent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else tokens.badgeContent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            ThemedActionPill(label = "Cancel", onClick = onDismiss)
        }
    }
}

@Composable
private fun WidgetStepperRow(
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
