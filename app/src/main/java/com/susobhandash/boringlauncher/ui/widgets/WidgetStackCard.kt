package com.susobhandash.boringlauncher.ui.widgets

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.susobhandash.boringlauncher.core.model.LinkNoteItem
import com.susobhandash.boringlauncher.core.model.LinkNotesCodec
import com.susobhandash.boringlauncher.data.db.BuiltinWidgetType
import com.susobhandash.boringlauncher.data.db.LauncherDao
import com.susobhandash.boringlauncher.data.db.PlacementItemType
import com.susobhandash.boringlauncher.data.db.ScribbleNoteEntity
import com.susobhandash.boringlauncher.data.db.WidgetStackItemEntity
import com.susobhandash.boringlauncher.data.media.MediaPlaybackSnapshot
import com.susobhandash.boringlauncher.data.usage.UsageSummaryState
import com.susobhandash.boringlauncher.data.widgets.LauncherWidgetHost
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics
import kotlinx.coroutines.launch

/**
 * Swipeable Home container holding multiple built-in and/or 3rd-party Android widgets
 * with bottom pagination dots and nested horizontal swipe isolation.
 */
@Composable
fun WidgetStackCard(
    stackPlacementId: Long,
    spanCols: Int,
    spanRows: Int,
    stackItems: List<WidgetStackItemEntity>,
    widgetHost: LauncherWidgetHost,
    scribbleNotes: Map<Long, ScribbleNoteEntity>,
    isTorchOn: Boolean,
    torchAvailable: Boolean,
    isAccessibilityEnabled: Boolean = false,
    wallpaperSourceLabel: String?,
    nextWallpaperPreview: androidx.compose.ui.graphics.ImageBitmap? = null,
    isWallpaperBusy: Boolean,
    mediaSnapshot: MediaPlaybackSnapshot,
    usageState: UsageSummaryState,
    inMoveMode: Boolean,
    isMoveSource: Boolean,
    transparentBackground: Boolean,
    onSelectMoveTarget: () -> Unit,
    onOpenAddWidgetToStack: () -> Unit,
    onOpenSystemClock: () -> Unit,
    onToggleTorch: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onLockFromWidget: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit = {},
    onEnterMinimalMode: () -> Unit = {},
    onEditScribble: (Long) -> Unit,
    onOpenLinkNoteItem: (LinkNoteItem) -> Unit = {},
    onOpenLinkNotesManager: () -> Unit = {},
    onPickPhotoSliderFolderForStackItem: (Long) -> Unit,
    onPersistPhotoSliderStackPosition: (Long, Int, String?) -> Unit = { _, _, _ -> },
    onNextWallpaper: () -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onOpenMediaSessionApp: (String?) -> Unit,
    onTogglePlayPause: (String?) -> Unit,
    onSkipPrevious: (String?) -> Unit,
    onSkipNext: (String?) -> Unit,
    onRequestUsageAccess: () -> Unit,
    onRefreshUsage: () -> Unit,
    onSearchSubmit: (String, SearchEnginePreset) -> Unit = { _, _ -> },
    onSearchEditingChanged: (Boolean, androidx.compose.ui.geometry.Rect?) -> Unit = { _, _ -> },
    onUpdateStackItemConfig: (Long, String) -> Unit = { _, _ -> },
    appliedImeShiftPx: Float = 0f,
    modifier: Modifier = Modifier
) {
    val quietEffects = BoringThemeTokens.reducedEffects
    val haptics = rememberBoringHaptics()
    val scope = rememberCoroutineScope()

    ThemeWidgetSurface(
        transparentBackground = transparentBackground,
        isMoveSource = isMoveSource,
        shape = RoundedCornerShape(24.dp),
        modifier = modifier
    ) {
        val (ink, mutedInk) = resolveWidgetOverlayInk(BoringThemeTokens.surfaces, transparentBackground)
        if (stackItems.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable {
                        haptics.tap()
                        if (inMoveMode) {
                            onSelectMoveTarget()
                        } else {
                            onOpenAddWidgetToStack()
                        }
                    }
                    .padding(14.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (inMoveMode) Icons.Outlined.ViewCarousel else Icons.Outlined.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Widget Stack",
                    style = MaterialTheme.typography.titleSmall.withOptionalWallpaperShadow(transparentBackground, ink),
                    color = ink,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    text = "Tap to add widgets · Long-press to manage",
                    style = MaterialTheme.typography.bodySmall.withOptionalWallpaperShadow(transparentBackground, ink),
                    color = mutedInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            val pagerState = rememberPagerState(pageCount = { stackItems.size })
            LaunchedEffect(stackItems.size) {
                if (pagerState.currentPage >= stackItems.size && stackItems.isNotEmpty()) {
                    pagerState.scrollToPage(stackItems.lastIndex)
                }
            }
            LaunchedEffect(pagerState) {
                var lastPage = pagerState.settledPage
                snapshotFlow { pagerState.settledPage }.collect { page ->
                    if (page != lastPage) {
                        lastPage = page
                        haptics.tick()
                    }
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    userScrollEnabled = !inMoveMode && stackItems.size > 1,
                    modifier = Modifier.fillMaxSize()
                ) { pageIdx ->
                    val item = stackItems[pageIdx]
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(20.dp))
                    ) {
                        if (item.itemType == PlacementItemType.APP_WIDGET.name) {
                            HostedAppWidgetCard(
                                appWidgetId = item.appWidgetId,
                                widgetHost = widgetHost,
                                inMoveMode = inMoveMode,
                                isMoveSource = false,
                                dragAndMenuEnabled = false,
                                transparentBackground = transparentBackground ||
                                    WidgetAppearanceConfig.parse(item.widgetConfigJson).transparentBackground,
                                useThemedBackground = !transparentBackground &&
                                    WidgetAppearanceConfig.parse(item.widgetConfigJson).useThemedBackground,
                                onMoveSelect = onSelectMoveTarget,
                                onLongPress = {},
                                onDragStart = { _, _ -> },
                                onDragMove = { _, _ -> },
                                onDragEnd = { _, _ -> },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            val childType = BuiltinWidgetType.entries
                                .firstOrNull { it.name == item.builtinWidgetType }
                                ?: BuiltinWidgetType.CLOCK
                            val childConfigJson = if (transparentBackground) {
                                WidgetAppearanceConfig.withTransparentBackground(item.widgetConfigJson, true)
                            } else {
                                WidgetAppearanceConfig.withTransparentBackground(item.widgetConfigJson, false)
                            }

                            when (childType) {
                                BuiltinWidgetType.CLOCK -> ClockWidgetCard(
                                    config = ClockWidgetConfig.parse(childConfigJson),
                                    isMoveSource = false,
                                    onOpenSystemClock = {
                                        if (inMoveMode) onSelectMoveTarget() else onOpenSystemClock()
                                    },
                                    onLongPress = {},
                                    modifier = Modifier.fillMaxSize()
                                )

                                BuiltinWidgetType.SEARCH -> SearchWidgetCard(
                                    config = SearchWidgetConfig.parse(childConfigJson),
                                    isMoveSource = false,
                                    inMoveMode = inMoveMode,
                                    holdArmed = false,
                                    onSelectMoveTarget = onSelectMoveTarget,
                                    onSearchSubmit = onSearchSubmit,
                                    onEditingChanged = onSearchEditingChanged,
                                    appliedImeShiftPx = appliedImeShiftPx,
                                    modifier = Modifier.fillMaxSize()
                                )

                                BuiltinWidgetType.CONTROL_GRID,
                                BuiltinWidgetType.VOLUME_DIAL,
                                BuiltinWidgetType.RINGER -> HomeControls(
                                    type = childType, raw = childConfigJson,
                                    columns = spanCols, rows = spanRows,
                                    moving = inMoveMode, moveSource = false,
                                    transparent = transparentBackground,
                                    torchOn = isTorchOn, torchAvailable = torchAvailable,
                                    onTorch = onToggleTorch, onLock = onLockFromWidget,
                                    onFocus = onEnterMinimalMode, onWallpaper = onNextWallpaper
                                )

                                BuiltinWidgetType.QUICK_ACTIONS -> QuickActionsWidgetCard(
                                    spanCols = spanCols,
                                    spanRows = spanRows,
                                    config = QuickActionsWidgetConfig.parse(childConfigJson),
                                    isTorchOn = isTorchOn,
                                    torchAvailable = torchAvailable,
                                    isAccessibilityEnabled = isAccessibilityEnabled,
                                    isMoveSource = false,
                                    transparentBackground = transparentBackground,
                                    onToggleTorch = {
                                        if (inMoveMode) onSelectMoveTarget() else onToggleTorch()
                                    },
                                    onOpenSystemSettings = {
                                        if (inMoveMode) onSelectMoveTarget() else onOpenSystemSettings()
                                    },
                                    onLockScreen = {
                                        if (inMoveMode) onSelectMoveTarget() else onLockFromWidget()
                                    },
                                    onOpenAccessibilitySettings = {
                                        if (inMoveMode) onSelectMoveTarget() else onOpenAccessibilitySettings()
                                    },
                                    onEnterMinimalMode = {
                                        if (inMoveMode) onSelectMoveTarget() else onEnterMinimalMode()
                                    },
                                    onLongPress = {},
                                    modifier = Modifier.fillMaxSize()
                                )

                                BuiltinWidgetType.SCRIBBLE_PAD -> {
                                    val scribbleId = LauncherDao.STACK_SCRIBBLE_ID_OFFSET - item.id
                                    ScribblePadWidgetCard(
                                        content = scribbleNotes[scribbleId]?.content.orEmpty(),
                                        updatedAtEpochMs = scribbleNotes[scribbleId]?.updatedAtEpochMs ?: 0L,
                                        isMoveSource = false,
                                        transparentBackground = transparentBackground,
                                        onOpenEditor = {
                                            if (inMoveMode) onSelectMoveTarget() else onEditScribble(scribbleId)
                                        },
                                        onLongPress = {},
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                BuiltinWidgetType.LINK_NOTES -> {
                                    val linkItems = remember(scribbleNotes[LinkNotesCodec.LINK_NOTES_PLACEMENT_ID]?.content) {
                                        LinkNotesCodec.parse(scribbleNotes[LinkNotesCodec.LINK_NOTES_PLACEMENT_ID]?.content)
                                    }
                                    LinkNotesWidgetCard(
                                        items = linkItems,
                                        isMoveSource = false,
                                        transparentBackground = transparentBackground,
                                        onOpenItem = { linkItem ->
                                            if (inMoveMode) onSelectMoveTarget() else onOpenLinkNoteItem(linkItem)
                                        },
                                        onOpenManager = {
                                            if (inMoveMode) onSelectMoveTarget() else onOpenLinkNotesManager()
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                BuiltinWidgetType.PHOTO_SLIDER -> PhotoSliderWidgetCard(
                                    config = PhotoSliderConfig.parse(childConfigJson),
                                    isMoveSource = false,
                                    sliderKey = "stack_${item.id}",
                                    onChooseFolder = {
                                        if (inMoveMode) {
                                            onSelectMoveTarget()
                                        } else {
                                            onPickPhotoSliderFolderForStackItem(item.id)
                                        }
                                    },
                                    onPersistPosition = { idx, uri ->
                                        onPersistPhotoSliderStackPosition(item.id, idx, uri)
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )

                                BuiltinWidgetType.NEXT_WALLPAPER -> NextWallpaperWidgetCard(
                                    sourceLabel = wallpaperSourceLabel,
                                    previewBitmap = nextWallpaperPreview,
                                    isBusy = isWallpaperBusy,
                                    isMoveSource = false,
                                    transparentBackground = transparentBackground,
                                    onNextWallpaper = {
                                        if (inMoveMode) onSelectMoveTarget() else onNextWallpaper()
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )

                                BuiltinWidgetType.MEDIA_PLAYER -> {
                                    val mediaConfig = MediaPlayerWidgetConfig.parse(childConfigJson)
                                    val targetPkg = mediaConfig.preferredPlayerPackage
                                    MediaPlayerWidgetCard(
                                        snapshot = mediaSnapshot,
                                        config = mediaConfig,
                                        isMoveSource = false,
                                        transparentBackground = transparentBackground,
                                        onRequestNotificationAccess = {
                                            if (inMoveMode) onSelectMoveTarget() else onRequestNotificationAccess()
                                        },
                                        onOpenSessionApp = {
                                            if (inMoveMode) onSelectMoveTarget() else onOpenMediaSessionApp(targetPkg)
                                        },
                                        onTogglePlayPause = {
                                            if (inMoveMode) onSelectMoveTarget() else onTogglePlayPause(targetPkg)
                                        },
                                        onSkipPrevious = {
                                            if (inMoveMode) onSelectMoveTarget() else onSkipPrevious(targetPkg)
                                        },
                                        onSkipNext = {
                                            if (inMoveMode) onSelectMoveTarget() else onSkipNext(targetPkg)
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                BuiltinWidgetType.USAGE_INSIGHTS -> UsageInsightsWidgetCard(isMoveSource=false, enabled=!inMoveMode, modifier=Modifier.fillMaxSize())
                                BuiltinWidgetType.SCREEN_TIME, BuiltinWidgetType.WIDGET_STACK -> ScreenTimeWidgetCard(
                                    config = ScreenTimeWidgetConfig.parse(childConfigJson),
                                    usageState = usageState,
                                    isMoveSource = false,
                                    onRequestUsageAccess = {
                                        if (inMoveMode) onSelectMoveTarget() else onRequestUsageAccess()
                                    },
                                    onRefreshUsage = {
                                        if (inMoveMode) onSelectMoveTarget() else onRefreshUsage()
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )

                                BuiltinWidgetType.TAP_COUNTER -> TapCounterWidgetCard(
                                    config = TapCounterConfig.parse(childConfigJson),
                                    isMoveSource = false,
                                    inMoveMode = inMoveMode,
                                    onMoveSelect = onSelectMoveTarget,
                                    onUpdateConfig = { onUpdateStackItemConfig(item.id, it.toJson()) },
                                    modifier = Modifier.fillMaxSize()
                                )

                                BuiltinWidgetType.HABIT_TRACKER -> HabitTrackerWidgetCard(
                                    config = HabitTrackerConfig.parse(childConfigJson),
                                    isMoveSource = false,
                                    inMoveMode = inMoveMode,
                                    onMoveSelect = onSelectMoveTarget,
                                    onUpdateConfig = { onUpdateStackItemConfig(item.id, it.toJson()) },
                                    modifier = Modifier.fillMaxSize()
                                )

                                BuiltinWidgetType.CALENDAR_AGENDA -> CalendarAgendaWidgetCard(
                                    config = CalendarAgendaConfig.parse(childConfigJson),
                                    isMoveSource = false,
                                    inMoveMode = inMoveMode,
                                    onMoveSelect = onSelectMoveTarget,
                                    onUpdateConfig = { onUpdateStackItemConfig(item.id, it.toJson()) },
                                    modifier = Modifier.fillMaxSize()
                                )

                                BuiltinWidgetType.QUICK_CONTACTS -> QuickContactsWidgetCard(
                                    config = QuickContactsConfig.parse(childConfigJson),
                                    isMoveSource = false,
                                    inMoveMode = inMoveMode,
                                    onMoveSelect = onSelectMoveTarget,
                                    onUpdateConfig = { onUpdateStackItemConfig(item.id, it.toJson()) },
                                    modifier = Modifier.fillMaxSize()
                                )

                                BuiltinWidgetType.DAILY_QUOTE -> DailyQuoteWidgetCard(
                                    config = DailyQuoteConfig.parse(childConfigJson),
                                    isMoveSource = false,
                                    inMoveMode = inMoveMode,
                                    onMoveSelect = onSelectMoveTarget,
                                    onUpdateConfig = { onUpdateStackItemConfig(item.id, it.toJson()) },
                                    modifier = Modifier.fillMaxSize()
                                )

                                BuiltinWidgetType.COFFEE_TRACKER -> CoffeeTrackerWidgetCard(
                                    config = CoffeeTrackerConfig.parse(childConfigJson),
                                    isMoveSource = false,
                                    inMoveMode = inMoveMode,
                                    onMoveSelect = onSelectMoveTarget,
                                    onUpdateConfig = { onUpdateStackItemConfig(item.id, it.toJson()) },
                                    modifier = Modifier.fillMaxSize()
                                )

                                BuiltinWidgetType.BUDDY_PLAYGROUND -> BuddyPlaygroundWidgetCard(
                                    config = BuddyPlaygroundConfig.parse(childConfigJson),
                                    isMoveSource = false,
                                    inMoveMode = inMoveMode,
                                    onMoveSelect = onSelectMoveTarget,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                if (stackItems.size > 1) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.86f))
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        stackItems.forEachIndexed { idx, stackItem ->
                            val isSelected = idx == pagerState.currentPage
                            val dotWidth by animateDpAsState(
                                targetValue = if (isSelected) 16.dp else 6.dp,
                                animationSpec = tween(if (quietEffects) 0 else 180),
                                label = "stackDotWidth_${stackItem.id}"
                            )
                            val dotColor = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f)
                            }
                            val dotInteraction = remember(stackItem.id) { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .width(dotWidth)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .clickable(
                                        interactionSource = dotInteraction,
                                        indication = null
                                    ) {
                                        scope.launch { pagerState.animateScrollToPage(idx) }
                                    }
                            )
                            if (idx < stackItems.lastIndex) {
                                Spacer(Modifier.width(5.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
