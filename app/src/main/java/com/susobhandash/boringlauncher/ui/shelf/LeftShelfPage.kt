package com.susobhandash.boringlauncher.ui.shelf

import android.Manifest
import android.app.ActivityManager
import android.app.usage.StorageStatsManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import android.provider.CalendarContract
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.susobhandash.boringlauncher.core.model.DailyChecklistItem
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.core.model.SurfaceStyle
import com.susobhandash.boringlauncher.data.apps.InstalledAppsRepository
import com.susobhandash.boringlauncher.data.db.AppOverrideEntity
import com.susobhandash.boringlauncher.data.db.BuiltinWidgetType
import com.susobhandash.boringlauncher.data.db.HomePlacementEntity
import com.susobhandash.boringlauncher.data.db.PlacementItemType
import com.susobhandash.boringlauncher.data.notifications.ShelfNotificationTracker
import com.susobhandash.boringlauncher.data.widgets.LauncherWidgetHost
import com.susobhandash.boringlauncher.ui.components.AppIconTile
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.ui.theme.FrostedGlassBackdropLayer
import com.susobhandash.boringlauncher.ui.theme.ProvideFrostedSurfaceContrast
import com.susobhandash.boringlauncher.ui.theme.adaptiveCardCorner
import com.susobhandash.boringlauncher.ui.theme.neonGlowBorder
import com.susobhandash.boringlauncher.ui.theme.nothingDotMatrix
import com.susobhandash.boringlauncher.ui.theme.overlayFilterChipBorder
import com.susobhandash.boringlauncher.ui.theme.overlayFilterChipColors
import com.susobhandash.boringlauncher.ui.theme.rememberAdaptiveCardShape
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics
import com.susobhandash.boringlauncher.ui.theme.rememberExpressivePressShape
import com.susobhandash.boringlauncher.ui.theme.rememberFrostedLayerState
import com.susobhandash.boringlauncher.ui.theme.rememberResolvedSurfaceTokensAndBrushes
import com.susobhandash.boringlauncher.ui.theme.rememberSurfaceBrushes
import com.susobhandash.boringlauncher.ui.theme.tactilePressScale
import com.susobhandash.boringlauncher.ui.widgets.BuddyPlaygroundConfig
import com.susobhandash.boringlauncher.ui.widgets.BuddyPlaygroundWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.CalendarAgendaConfig
import com.susobhandash.boringlauncher.ui.widgets.CalendarAgendaWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.ClockWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.ClockWidgetConfig
import com.susobhandash.boringlauncher.ui.widgets.CoffeeTrackerConfig
import com.susobhandash.boringlauncher.ui.widgets.CoffeeTrackerWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.DailyQuoteConfig
import com.susobhandash.boringlauncher.ui.widgets.DailyQuoteWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.HabitTrackerConfig
import com.susobhandash.boringlauncher.ui.widgets.HabitTrackerWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.HomeControls
import com.susobhandash.boringlauncher.ui.widgets.HostedAppWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.QuickActionsWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.QuickActionsWidgetConfig
import com.susobhandash.boringlauncher.ui.widgets.QuickContactsConfig
import com.susobhandash.boringlauncher.ui.widgets.QuickContactsWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.ShelfChecklistCardContent
import com.susobhandash.boringlauncher.ui.widgets.TapCounterConfig
import com.susobhandash.boringlauncher.ui.widgets.TapCounterWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.UsageInsightsWidgetCard
import com.susobhandash.boringlauncher.ui.widgets.WidgetAppearanceConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

const val SHELF_NOTE_PLACEMENT_ID = -100L

enum class ShelfCardType(val id: String, val label: String) {
    TODAY("today", "Today & Calendar"),
    NOTIFICATIONS("notifs", "Notifications"),
    CHECKLIST("checklist", "Checklist"),
    NOTES("notes", "Scribble Notes"),
    CONTROLS("controls", "Controls & Battery"),
    RECENT_APPS("recent", "Recent Apps"),
    WIDGETS("widgets", "Shelf Widgets")
}

private data class UpcomingCalendarEvent(
    val title: String,
    val startEpochMs: Long,
    val allDay: Boolean
)

/**
 * Modular Left-of-Home Shelf (-1 page left of Page 1) housing 6 customizable glance/utility cards
 * plus scrollable 3rd-party AppWidgets synced with the active launcher aesthetic.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LeftShelfPage(
    hiddenCardIds: Set<String>,
    appsByKey: Map<String, InstalledApp>,
    overrides: Map<String, AppOverrideEntity>,
    appsRepository: InstalledAppsRepository,
    widgetHost: LauncherWidgetHost,
    shelfWidgets: List<HomePlacementEntity>,
    scribbleNoteContent: String,
    scribbleUpdatedAtMs: Long,
    shelfChecklist: List<DailyChecklistItem> = emptyList(),
    onUpdateShelfChecklist: (List<DailyChecklistItem>) -> Unit = {},
    onUpdateShelfWidgetConfig: (HomePlacementEntity, String) -> Unit = { _, _ -> },
    onConfigureShelfWidget: (HomePlacementEntity) -> Unit = {},
    onNextWallpaper: () -> Unit = {},
    onLockFromWidget: () -> Unit = {},
    onEnterMinimalMode: () -> Unit = {},
    isTorchOn: Boolean,
    torchAvailable: Boolean,
    onToggleCardHidden: (String, Boolean) -> Unit,
    onToggleTorch: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onExpandNotifications: () -> Unit,
    onOpenSystemClock: () -> Unit,
    onEditShelfScribble: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onAddShelfWidget: () -> Unit,
    onResizeShelfWidgetRows: (HomePlacementEntity, Int) -> Unit,
    onMoveShelfWidget: (HomePlacementEntity, Int) -> Unit,
    onRemoveShelfWidget: (HomePlacementEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = BoringThemeTokens.surfaces
    val brushes = rememberSurfaceBrushes(tokens)
    val haptics = rememberBoringHaptics()
    val recentAppKeys by appsRepository.recentAppKeys.collectAsStateWithLifecycle()
    val activeNotifications by ShelfNotificationTracker.activePreviews.collectAsStateWithLifecycle()
    val listenerConnected by ShelfNotificationTracker.listenerConnected.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    var showCustomizeCards by remember { mutableStateOf(false) }
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(((60 - now.second).coerceAtLeast(1)) * 1000L)
        }
    }

    var calendarGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        calendarGranted = granted
    }

    val nextEvents by produceState<List<UpcomingCalendarEvent>>(
        initialValue = emptyList(),
        key1 = calendarGranted,
        key2 = now.minute
    ) {
        value = if (!calendarGranted) {
            emptyList()
        } else {
            withContext(Dispatchers.IO) { queryUpcomingCalendarEvents(context) }
        }
    }

    var systemStatsTick by remember { mutableIntStateOf(0) }
    val batteryStatus = remember(now.minute, systemStatsTick) { readBatterySummary(context) }
    val storageSummary = remember(now.minute, systemStatsTick) { readStorageSummaryGb(context) }
    val ramSummary = remember(now.minute, systemStatsTick) { readRamUsageSummary(context) }
    var notifAccessGranted by remember {
        mutableStateOf(ShelfNotificationTracker.isPermissionGranted(context))
    }

    fun syncNotificationPermissionAndSnapshot() {
        val granted = ShelfNotificationTracker.isPermissionGranted(context)
        notifAccessGranted = granted
        ShelfNotificationTracker.refreshSnapshotIfConnected(context)
    }

    LaunchedEffect(Unit) {
        syncNotificationPermissionAndSnapshot()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                systemStatsTick++
                syncNotificationPermissionAndSnapshot()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(notifAccessGranted, listenerConnected) {
        if (notifAccessGranted) {
            ShelfNotificationTracker.refreshSnapshotIfConnected(context)
            if (!listenerConnected) {
                delay(500L)
                ShelfNotificationTracker.refreshSnapshotIfConnected(context)
            }
        }
    }

    val hasNotificationAccess = notifAccessGranted || listenerConnected

    val recentApps = remember(recentAppKeys, appsByKey) {
        val tracked = recentAppKeys.mapNotNull { appsByKey[it] }.take(8)
        if (tracked.isNotEmpty()) tracked
        else appsByKey.values.filter { !it.isPrivateProfile }.take(4)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "shelf_header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Shelf",
                            style = MaterialTheme.typography.headlineSmall,
                            color = tokens.contentOnOverlay,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedOnOverlay
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (showCustomizeCards) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            tokens.badgeContainer
                        },
                        border = BorderStroke(1.dp, tokens.cardBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { showCustomizeCards = !showCustomizeCards }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "Customize Shelf cards",
                                tint = if (showCustomizeCards) MaterialTheme.colorScheme.onPrimary else tokens.contentOnOverlay,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Cards",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (showCustomizeCards) MaterialTheme.colorScheme.onPrimary else tokens.contentOnOverlay,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = showCustomizeCards) {
                    ShelfCardContainer {
                        val cardTokens = BoringThemeTokens.surfaces
                        Text(
                            text = "Show or hide Shelf cards",
                            style = MaterialTheme.typography.labelLarge,
                            color = cardTokens.contentOnOverlay,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ShelfCardType.entries.forEach { card ->
                                val visible = card.id !in hiddenCardIds
                                FilterChip(
                                    selected = visible,
                                    onClick = {
                                        haptics.tap()
                                        onToggleCardHidden(card.id, visible)
                                    },
                                    label = { Text(card.label) },
                                    colors = overlayFilterChipColors(cardTokens.contentOnOverlay),
                                    border = overlayFilterChipBorder(
                                        selected = visible,
                                        ink = cardTokens.contentOnOverlay
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        if (ShelfCardType.TODAY.id !in hiddenCardIds) {
            item(key = ShelfCardType.TODAY.id) {
                ShelfCardContainer {
                    val cardTokens = BoringThemeTokens.surfaces
                    Text(
                        text = "Today's Briefing",
                        style = MaterialTheme.typography.titleSmall,
                        color = cardTokens.contentOnOverlay,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.tap()
                                onOpenSystemClock()
                            },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = now.format(DateTimeFormatter.ofPattern("h:mm")),
                                style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                                color = cardTokens.contentOnOverlay,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = now.format(DateTimeFormatter.ofPattern("a")).uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                color = cardTokens.contentOnOverlay,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            tint = cardTokens.contentOnOverlay.copy(alpha = 0.85f),
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    if (!calendarGranted) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cardTokens.badgeContainer,
                            border = BorderStroke(
                                1.dp,
                                cardTokens.cardBorder.copy(
                                    alpha = if (cardTokens.contentOnOverlay.luminance() < 0.5f) 0.72f else 0.45f
                                )
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    haptics.tap()
                                    calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.EventAvailable,
                                    contentDescription = null,
                                    tint = cardTokens.badgeContent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Tap to display upcoming calendar events",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cardTokens.badgeContent
                                )
                            }
                        }
                    } else if (nextEvents.isEmpty()) {
                        Text(
                            text = "No upcoming events in the next 7 days",
                            style = MaterialTheme.typography.bodySmall,
                            color = cardTokens.mutedOnOverlay
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cardTokens.badgeContainer,
                            border = BorderStroke(
                                0.75.dp,
                                cardTokens.cardBorder.copy(
                                    alpha = if (cardTokens.contentOnOverlay.luminance() < 0.5f) 0.65f else 0.35f
                                )
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                nextEvents.take(2).forEach { event ->
                                    val timeTag = if (event.allDay) {
                                        "All day"
                                    } else {
                                        Instant.ofEpochMilli(event.startEpochMs)
                                            .atZone(ZoneId.systemDefault())
                                            .format(DateTimeFormatter.ofPattern("EEE h:mm a"))
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${event.title} • $timeTag",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cardTokens.badgeContent,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = timeTag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cardTokens.badgeContent.copy(alpha = 0.78f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (ShelfCardType.NOTIFICATIONS.id !in hiddenCardIds) {
            item(key = ShelfCardType.NOTIFICATIONS.id) {
                ShelfCardContainer {
                    val cardTokens = BoringThemeTokens.surfaces
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = null,
                                tint = cardTokens.contentOnOverlay,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Notifications",
                                style = MaterialTheme.typography.titleSmall,
                                color = cardTokens.contentOnOverlay,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "Open Shade",
                            style = MaterialTheme.typography.labelMedium,
                            color = cardTokens.mutedOnOverlay,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    haptics.tap()
                                    onExpandNotifications()
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    if (!hasNotificationAccess) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    haptics.tap()
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Optional: enable Notification Access to preview active alerts here",
                                style = MaterialTheme.typography.bodySmall,
                                color = cardTokens.mutedOnOverlay
                            )
                        }
                    } else if (activeNotifications.isEmpty()) {
                        Text(
                            text = if (!listenerConnected) {
                                "Connecting notification service…"
                            } else {
                                "All clear — no unread alerts"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = cardTokens.mutedOnOverlay
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = cardTokens.badgeContainer,
                            border = BorderStroke(
                                0.75.dp,
                                cardTokens.cardBorder.copy(
                                    alpha = if (cardTokens.contentOnOverlay.luminance() < 0.5f) 0.65f else 0.28f
                                )
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                val shown = activeNotifications.take(3)
                                shown.forEachIndexed { idx, notif ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                haptics.tap()
                                                onExpandNotifications()
                                            }
                                            .padding(horizontal = 12.dp, vertical = 9.dp)
                                    ) {
                                        Text(
                                            text = "${notif.appName} • ${notif.title}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = cardTokens.badgeContent,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (notif.text.isNotBlank()) {
                                            Text(
                                                text = notif.text,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = cardTokens.badgeContent.copy(alpha = 0.78f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (idx < shown.lastIndex) {
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = cardTokens.cardBorder.copy(alpha = 0.25f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (ShelfCardType.NOTES.id !in hiddenCardIds) {
            item(key = ShelfCardType.NOTES.id) {
                ShelfCardContainer(
                    onClick = {
                        haptics.tap()
                        onEditShelfScribble()
                    }
                ) {
                    val cardTokens = BoringThemeTokens.surfaces
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EditNote,
                                contentDescription = null,
                                tint = cardTokens.contentOnOverlay,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Quick Notes",
                                style = MaterialTheme.typography.titleSmall,
                                color = cardTokens.contentOnOverlay,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (scribbleUpdatedAtMs > 0L && scribbleNoteContent.isNotBlank()) {
                            Text(
                                text = "Tap to edit",
                                style = MaterialTheme.typography.labelSmall,
                                color = cardTokens.mutedOnOverlay
                            )
                        }
                    }
                    Text(
                        text = scribbleNoteContent.ifBlank { "Tap to jot a quick note, checklist, or reminder..." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (scribbleNoteContent.isBlank()) cardTokens.mutedOnOverlay else cardTokens.contentOnOverlay,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis
                    )
                    val dashColor = cardTokens.cardBorder.copy(
                        alpha = if (cardTokens.contentOnOverlay.luminance() < 0.5f) 0.72f else 0.42f
                    )
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .padding(top = 1.dp)
                    ) {
                        drawLine(
                            color = dashColor,
                            start = Offset(0f, 0f),
                            end = Offset(size.width, 0f),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                        )
                    }
                }
            }
        }

        if (ShelfCardType.CHECKLIST.id !in hiddenCardIds) {
            item(key = ShelfCardType.CHECKLIST.id) {
                ShelfCardContainer {
                    ShelfChecklistCardContent(
                        items = shelfChecklist,
                        onUpdateItems = onUpdateShelfChecklist
                    )
                }
            }
        }

        if (ShelfCardType.CONTROLS.id !in hiddenCardIds) {
            item(key = ShelfCardType.CONTROLS.id) {
                ShelfCardContainer {
                    val cardTokens = BoringThemeTokens.surfaces
                    val torchActiveColor = if (cardTokens.contentOnOverlay.luminance() < 0.5f) {
                        Color(0xFFD97706)
                    } else {
                        Color(0xFFFFB74D)
                    }
                    Text(
                        text = "System & Utilities",
                        style = MaterialTheme.typography.titleSmall,
                        color = cardTokens.contentOnOverlay,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val batteryInteraction = remember { MutableInteractionSource() }
                        val batteryShape = rememberExpressivePressShape(
                            interactionSource = batteryInteraction,
                            restingCorner = 18.dp,
                            pressedCorner = 12.dp,
                            flatCorner = 12.dp
                        )
                        Surface(
                            shape = batteryShape,
                            color = cardTokens.badgeContainer,
                            border = BorderStroke(
                                0.75.dp,
                                cardTokens.cardBorder.copy(
                                    alpha = if (cardTokens.contentOnOverlay.luminance() < 0.5f) 0.72f else 0.38f
                                )
                            ),
                            modifier = Modifier
                                .weight(1.42f)
                                .fillMaxHeight()
                                .tactilePressScale(batteryInteraction, pressedScale = 0.96f)
                                .clip(batteryShape)
                                .clickable(
                                    interactionSource = batteryInteraction,
                                    indication = null
                                ) {
                                    haptics.tap()
                                    systemStatsTick++
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    val batteryIcon = when {
                                        batteryStatus.second -> Icons.Outlined.BatteryChargingFull
                                        batteryStatus.first <= 15 -> Icons.Outlined.BatteryAlert
                                        else -> Icons.Outlined.BatteryStd
                                    }
                                    Icon(
                                        imageVector = batteryIcon,
                                        contentDescription = "Battery",
                                        tint = cardTokens.badgeContent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${batteryStatus.first}%",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = cardTokens.badgeContent,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${storageSummary.first}/${storageSummary.second} GB free",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cardTokens.badgeContent.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        ShelfControlChip(
                            icon = if (isTorchOn) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff,
                            label = if (isTorchOn) "On" else "Torch",
                            active = isTorchOn,
                            activeColor = torchActiveColor,
                            enabled = torchAvailable,
                            onClick = {
                                haptics.confirm()
                                onToggleTorch()
                            },
                            modifier = Modifier.weight(0.92f).fillMaxHeight()
                        )
                        ShelfControlChip(
                            icon = Icons.Outlined.Settings,
                            label = "Settings",
                            active = false,
                            enabled = true,
                            onClick = {
                                haptics.tap()
                                onOpenSystemSettings()
                            },
                            modifier = Modifier.weight(0.92f).fillMaxHeight()
                        )
                        val ramInteraction = remember { MutableInteractionSource() }
                        val ramShape = rememberExpressivePressShape(
                            interactionSource = ramInteraction,
                            restingCorner = 18.dp,
                            pressedCorner = 11.dp,
                            flatCorner = 12.dp
                        )
                        Surface(
                            shape = ramShape,
                            color = cardTokens.badgeContainer,
                            border = BorderStroke(
                                0.9.dp,
                                cardTokens.cardBorder.copy(
                                    alpha = if (cardTokens.contentOnOverlay.luminance() < 0.5f) 0.72f else 0.38f
                                )
                            ),
                            modifier = Modifier
                                .weight(1.08f)
                                .fillMaxHeight()
                                .tactilePressScale(ramInteraction, pressedScale = 0.92f)
                                .clip(ramShape)
                                .clickable(
                                    interactionSource = ramInteraction,
                                    indication = null
                                ) {
                                    haptics.tap()
                                    systemStatsTick++
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Memory,
                                        contentDescription = "Used RAM",
                                        tint = cardTokens.badgeContent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${ramSummary.usedGbLabel}/${ramSummary.totalGbLabel}G",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = cardTokens.badgeContent,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "RAM ${ramSummary.usedPercent}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cardTokens.badgeContent.copy(alpha = 0.78f),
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

        if (ShelfCardType.RECENT_APPS.id !in hiddenCardIds && recentApps.isNotEmpty()) {
            item(key = ShelfCardType.RECENT_APPS.id) {
                ShelfCardContainer {
                    val cardTokens = BoringThemeTokens.surfaces
                    Text(
                        text = "Recent & Frequent",
                        style = MaterialTheme.typography.titleSmall,
                        color = cardTokens.contentOnOverlay,
                        fontWeight = FontWeight.SemiBold
                    )
                    recentApps.take(5).chunked(5).forEach { rowApps ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            rowApps.forEach { app ->
                                AppIconTile(
                                    app = app,
                                    override = overrides[app.appKey],
                                    appsRepository = appsRepository,
                                    showLabel = true,
                                    useDrawerIconPack = false,
                                    onClick = {
                                        haptics.tap()
                                        onLaunchApp(app)
                                    },
                                    onLongPress = {},
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(5 - rowApps.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        if (ShelfCardType.WIDGETS.id !in hiddenCardIds) {
            itemsIndexed(shelfWidgets, key = { _, placement -> placement.id }) { index, placement ->
                val appearance = WidgetAppearanceConfig.parse(placement.widgetConfigJson)
                val clampedRows = placement.spanRows.coerceIn(1, 4)
                val heightDp = when (clampedRows) {
                    1 -> 96.dp
                    2 -> 156.dp
                    3 -> 228.dp
                    else -> 316.dp
                }
                val sizeLabel = when (clampedRows) {
                    1 -> "S"
                    2 -> "M"
                    3 -> "L"
                    else -> "XL"
                }
                val builtinType = if (placement.itemType == PlacementItemType.BUILTIN_WIDGET.name) {
                    BuiltinWidgetType.entries.firstOrNull { it.name == placement.builtinWidgetType }
                } else null
                val widgetLabel = remember(placement.appWidgetId, placement.packageName, builtinType) {
                    if (builtinType != null) {
                        builtinType.displayName
                    } else {
                        widgetHost.getAppWidgetInfo(placement.appWidgetId)
                            ?.loadLabel(context.packageManager)
                            ?.takeIf { it.isNotBlank() }
                            ?: placement.packageName.substringAfterLast('.')
                    }
                }
                ShelfCardContainer(padding = 8.dp) {
                    val cardTokens = BoringThemeTokens.surfaces
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = widgetLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = cardTokens.contentOnOverlay,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(start = 6.dp)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                border = BorderStroke(0.75.dp, cardTokens.cardBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        haptics.tap()
                                        val nextRows = if (clampedRows >= 4) 1 else clampedRows + 1
                                        onResizeShelfWidgetRows(placement, nextRows)
                                    }
                            ) {
                                Text(
                                    text = "Size · $sizeLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cardTokens.contentOnOverlay,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            if (shelfWidgets.size > 1) {
                                IconButton(
                                    onClick = {
                                        haptics.tap()
                                        onMoveShelfWidget(placement, -1)
                                    },
                                    enabled = index > 0,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.KeyboardArrowUp,
                                        contentDescription = "Move widget up",
                                        tint = if (index > 0) cardTokens.contentOnOverlay else cardTokens.mutedOnOverlay.copy(alpha = 0.4f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptics.tap()
                                        onMoveShelfWidget(placement, 1)
                                    },
                                    enabled = index < shelfWidgets.lastIndex,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.KeyboardArrowDown,
                                        contentDescription = "Move widget down",
                                        tint = if (index < shelfWidgets.lastIndex) cardTokens.contentOnOverlay else cardTokens.mutedOnOverlay.copy(alpha = 0.4f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (builtinType != null && builtinType in setOf(
                                    BuiltinWidgetType.CLOCK,
                                    BuiltinWidgetType.CALENDAR_AGENDA,
                                    BuiltinWidgetType.QUICK_ACTIONS,
                                    BuiltinWidgetType.CONTROL_GRID,
                                    BuiltinWidgetType.MEDIA_PLAYER,
                                    BuiltinWidgetType.SEARCH,
                                    BuiltinWidgetType.SCREEN_TIME,
                                    BuiltinWidgetType.PHOTO_SLIDER
                                )
                            ) {
                                IconButton(
                                    onClick = {
                                        haptics.tap()
                                        onConfigureShelfWidget(placement)
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Tune,
                                        contentDescription = "Configure shelf widget",
                                        tint = cardTokens.contentOnOverlay,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    haptics.tap()
                                    onRemoveShelfWidget(placement)
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Remove shelf widget",
                                    tint = cardTokens.mutedOnOverlay,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(heightDp)
                            .clip(RoundedCornerShape(14.dp))
                    ) {
                        if (builtinType == null) {
                            HostedAppWidgetCard(
                                appWidgetId = placement.appWidgetId,
                                widgetHost = widgetHost,
                                inMoveMode = false,
                                isMoveSource = false,
                                dragAndMenuEnabled = false,
                                transparentBackground = appearance.transparentBackground,
                                onMoveSelect = {},
                                onLongPress = {},
                                onDragStart = { _, _ -> },
                                onDragMove = { _, _ -> },
                                onDragEnd = { _, _ -> },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            when (builtinType) {
                                BuiltinWidgetType.CLOCK -> ClockWidgetCard(
                                    config = ClockWidgetConfig.parse(placement.widgetConfigJson),
                                    isMoveSource = false,
                                    onOpenSystemClock = onOpenSystemClock,
                                    onLongPress = {},
                                    modifier = Modifier.fillMaxSize()
                                )
                                BuiltinWidgetType.TAP_COUNTER -> TapCounterWidgetCard(
                                    config = TapCounterConfig.parse(placement.widgetConfigJson),
                                    isMoveSource = false,
                                    onUpdateConfig = { onUpdateShelfWidgetConfig(placement, it.toJson()) },
                                    modifier = Modifier.fillMaxSize()
                                )
                                BuiltinWidgetType.HABIT_TRACKER -> HabitTrackerWidgetCard(
                                    config = HabitTrackerConfig.parse(placement.widgetConfigJson),
                                    isMoveSource = false,
                                    onUpdateConfig = { onUpdateShelfWidgetConfig(placement, it.toJson()) },
                                    modifier = Modifier.fillMaxSize()
                                )
                                BuiltinWidgetType.CALENDAR_AGENDA -> CalendarAgendaWidgetCard(
                                    config = CalendarAgendaConfig.parse(placement.widgetConfigJson),
                                    isMoveSource = false,
                                    onUpdateConfig = { onUpdateShelfWidgetConfig(placement, it.toJson()) },
                                    modifier = Modifier.fillMaxSize()
                                )
                                BuiltinWidgetType.QUICK_CONTACTS -> QuickContactsWidgetCard(
                                    config = QuickContactsConfig.parse(placement.widgetConfigJson),
                                    isMoveSource = false,
                                    onUpdateConfig = { onUpdateShelfWidgetConfig(placement, it.toJson()) },
                                    modifier = Modifier.fillMaxSize()
                                )
                                BuiltinWidgetType.DAILY_QUOTE -> DailyQuoteWidgetCard(
                                    config = DailyQuoteConfig.parse(placement.widgetConfigJson),
                                    isMoveSource = false,
                                    onUpdateConfig = { onUpdateShelfWidgetConfig(placement, it.toJson()) },
                                    modifier = Modifier.fillMaxSize()
                                )
                                BuiltinWidgetType.COFFEE_TRACKER -> CoffeeTrackerWidgetCard(
                                    config = CoffeeTrackerConfig.parse(placement.widgetConfigJson),
                                    isMoveSource = false,
                                    onUpdateConfig = { onUpdateShelfWidgetConfig(placement, it.toJson()) },
                                    modifier = Modifier.fillMaxSize()
                                )
                                BuiltinWidgetType.BUDDY_PLAYGROUND -> BuddyPlaygroundWidgetCard(
                                    config = BuddyPlaygroundConfig.parse(placement.widgetConfigJson),
                                    isMoveSource = false,
                                    modifier = Modifier.fillMaxSize()
                                )
                                BuiltinWidgetType.QUICK_ACTIONS -> QuickActionsWidgetCard(
                                    spanCols = 4,
                                    spanRows = clampedRows,
                                    config = QuickActionsWidgetConfig.parse(placement.widgetConfigJson),
                                    isTorchOn = isTorchOn,
                                    torchAvailable = torchAvailable,
                                    isMoveSource = false,
                                    transparentBackground = appearance.transparentBackground,
                                    onToggleTorch = onToggleTorch,
                                    onOpenSystemSettings = onOpenSystemSettings,
                                    onLockScreen = onLockFromWidget,
                                    onEnterMinimalMode = onEnterMinimalMode,
                                    onLongPress = {},
                                    modifier = Modifier.fillMaxSize()
                                )
                                BuiltinWidgetType.CONTROL_GRID,
                                BuiltinWidgetType.VOLUME_DIAL,
                                BuiltinWidgetType.RINGER -> HomeControls(
                                    type = builtinType,
                                    raw = placement.widgetConfigJson,
                                    columns = 4,
                                    rows = clampedRows,
                                    moving = false,
                                    moveSource = false,
                                    transparent = appearance.transparentBackground,
                                    torchOn = isTorchOn,
                                    torchAvailable = torchAvailable,
                                    onTorch = onToggleTorch,
                                    onLock = onLockFromWidget,
                                    onFocus = onEnterMinimalMode,
                                    onWallpaper = onNextWallpaper
                                )
                                BuiltinWidgetType.USAGE_INSIGHTS -> UsageInsightsWidgetCard(
                                    isMoveSource = false,
                                    enabled = true,
                                    modifier = Modifier.fillMaxSize()
                                )
                                else -> Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clickable { onConfigureShelfWidget(placement) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${builtinType.displayName} (tap to configure or add on Home)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cardTokens.mutedOnOverlay
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "add_shelf_widget_button") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = tokens.badgeContainer,
                    border = BorderStroke(1.dp, tokens.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onAddShelfWidget)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Widgets,
                            contentDescription = null,
                            tint = tokens.badgeContent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Add Widget to Shelf",
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.badgeContent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShelfCardContainer(
    padding: androidx.compose.ui.unit.Dp = 14.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val frostedState = rememberFrostedLayerState()
    val (panelTokens, brushes) = rememberResolvedSurfaceTokensAndBrushes(frostedState)
    val interaction = remember { MutableInteractionSource() }
    val shape = if (onClick != null) {
        rememberExpressivePressShape(
            interactionSource = interaction,
            restingCorner = adaptiveCardCorner(24.dp),
            pressedCorner = 16.dp,
            flatCorner = 16.dp
        )
    } else {
        rememberAdaptiveCardShape(24.dp)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.tactilePressScale(interaction, pressedScale = 0.97f) else Modifier)
            .neonGlowBorder(shape, glowRadius = 11.dp, strokeWidth = 1.3.dp)
            .clip(shape)
    ) {
        FrostedGlassBackdropLayer(
            modifier = Modifier.matchParentSize(),
            panel = true,
            state = frostedState
        )
        ProvideFrostedSurfaceContrast(frostedState.plan) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(brushes.cardFill)
                    .nothingDotMatrix(enabled = true)
                    .border(
                        if (panelTokens.style == SurfaceStyle.FROSTED) 0.85.dp else 1.dp,
                        brushes.cardBorder,
                        shape
                    )
                    .then(
                        if (onClick != null) {
                            Modifier.clickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = onClick
                            )
                        } else Modifier
                    )
                    .padding(padding),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun ShelfControlChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = BoringThemeTokens.surfaces
    val interaction = remember { MutableInteractionSource() }
    val shape = rememberExpressivePressShape(
        interactionSource = interaction,
        restingCorner = 18.dp,
        pressedCorner = 11.dp,
        flatCorner = 12.dp
    )
    Surface(
        shape = shape,
        color = if (active) activeColor.copy(alpha = 0.24f) else tokens.badgeContainer,
        border = BorderStroke(
            0.9.dp,
            if (active) activeColor
            else tokens.cardBorder.copy(alpha = if (tokens.contentOnOverlay.luminance() < 0.5f) 0.72f else 0.38f)
        ),
        modifier = modifier
            .tactilePressScale(interaction, pressedScale = 0.92f)
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = when {
                    !enabled -> tokens.badgeContent.copy(alpha = 0.4f)
                    active -> activeColor
                    else -> tokens.badgeContent
                },
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) tokens.badgeContent else tokens.badgeContent.copy(alpha = 0.4f),
                maxLines = 1
            )
        }
    }
}

private fun queryUpcomingCalendarEvents(context: android.content.Context): List<UpcomingCalendarEvent> {
    val nowMs = System.currentTimeMillis()
    val endMs = nowMs + 7L * 24L * 3_600_000L
    val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
    android.content.ContentUris.appendId(builder, nowMs)
    android.content.ContentUris.appendId(builder, endMs)
    val projection = arrayOf(
        CalendarContract.Instances.TITLE,
        CalendarContract.Instances.BEGIN,
        CalendarContract.Instances.ALL_DAY
    )
    val out = mutableListOf<UpcomingCalendarEvent>()
    runCatching {
        context.contentResolver.query(
            builder.build(),
            projection,
            null,
            null,
            "${CalendarContract.Instances.BEGIN} ASC"
        )?.use { cursor ->
            val titleIdx = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
            val beginIdx = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
            val allDayIdx = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)
            while (cursor.moveToNext() && out.size < 4) {
                val title = if (titleIdx >= 0) cursor.getString(titleIdx).orEmpty().trim() else ""
                if (title.isEmpty()) continue
                val begin = if (beginIdx >= 0) cursor.getLong(beginIdx) else nowMs
                val allDay = allDayIdx >= 0 && cursor.getInt(allDayIdx) == 1
                out += UpcomingCalendarEvent(title = title, startEpochMs = begin, allDay = allDay)
            }
        }
    }
    return out
}

private fun readBatterySummary(context: android.content.Context): Pair<Int, Boolean> {
    val bm = context.getSystemService(BatteryManager::class.java) ?: return 100 to false
    val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
    val charging = bm.isCharging
    return level to charging
}

private data class RamUsageSummary(
    val usedGbLabel: String,
    val totalGbLabel: String,
    val usedPercent: Int
)

private fun readRamUsageSummary(context: android.content.Context): RamUsageSummary {
    return runCatching {
        val am = context.getSystemService(ActivityManager::class.java)
        val info = ActivityManager.MemoryInfo()
        if (am != null) {
            am.getMemoryInfo(info)
            val total = info.totalMem.coerceAtLeast(1L)
            val used = (total - info.availMem).coerceAtLeast(0L)
            val gbDivisor = 1024.0 * 1024.0 * 1024.0
            val usedGb = used / gbDivisor
            val totalGb = Math.round(total / gbDivisor).coerceAtLeast(1L)
            val pct = ((used * 100L) / total).toInt().coerceIn(0, 100)
            RamUsageSummary(
                usedGbLabel = String.format(java.util.Locale.US, "%.1f", usedGb),
                totalGbLabel = totalGb.toString(),
                usedPercent = pct
            )
        } else {
            RamUsageSummary("0.0", "0", 0)
        }
    }.getOrDefault(RamUsageSummary("0.0", "0", 0))
}

private fun readStorageSummaryGb(context: android.content.Context): Pair<Int, Int> {
    return runCatching {
        val ssm = context.getSystemService(StorageStatsManager::class.java)
        if (ssm != null) {
            val freeBytes = ssm.getFreeBytes(StorageManager.UUID_DEFAULT)
            val totalBytes = ssm.getTotalBytes(StorageManager.UUID_DEFAULT)
            val freeGb = (freeBytes / 1_000_000_000L).toInt().coerceAtLeast(0)
            val totalGb = (totalBytes / 1_000_000_000L).toInt().coerceAtLeast(freeGb)
            freeGb to totalGb
        } else {
            val stat = StatFs(Environment.getDataDirectory().path)
            val freeGb = (stat.availableBytes / 1_000_000_000L).toInt().coerceAtLeast(0)
            val totalGb = (stat.totalBytes / 1_000_000_000L).toInt().coerceAtLeast(freeGb)
            freeGb to totalGb
        }
    }.getOrElse {
        runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            val freeGb = (stat.availableBytes / 1_000_000_000L).toInt().coerceAtLeast(0)
            val totalGb = (stat.totalBytes / 1_000_000_000L).toInt().coerceAtLeast(freeGb)
            freeGb to totalGb
        }.getOrDefault(0 to 0)
    }
}
