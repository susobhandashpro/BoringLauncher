package com.susobhandash.boringlauncher.ui.widgets

import android.Manifest
import android.app.Activity
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CalendarContract
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.susobhandash.boringlauncher.core.model.DailyChecklistItem
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID

private val HabitCheckGreen = Color(0xFF2EB67D)
private val HabitCrossRed = Color(0xFFE5484D)

private val ContactAccentPalette = listOf(
    Color(0xFF5B8DEF),
    Color(0xFFE07A5F),
    Color(0xFF2EB67D),
    Color(0xFFA779E9),
    Color(0xFFE6A23C),
    Color(0xFFEC6B99)
)

// ---------------------------------------------------------------------------
// 1. Tap Counter Widget
// ---------------------------------------------------------------------------

@Composable
fun TapCounterWidgetCard(
    config: TapCounterConfig,
    isMoveSource: Boolean,
    onUpdateConfig: (TapCounterConfig) -> Unit,
    onMoveSelect: () -> Unit = {},
    inMoveMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tokens = BoringThemeTokens.surfaces
    val haptics = rememberBoringHaptics()
    val reducedEffects = BoringThemeTokens.reducedEffects
    var showRenameDialog by remember { mutableStateOf(false) }

    ThemeWidgetSurface(
        transparentBackground = config.transparentBackground,
        isMoveSource = isMoveSource,
        modifier = modifier
    ) {
        val cardTokens = BoringThemeTokens.surfaces
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
        ) {
            val isExtraSmall = maxWidth < 110.dp || maxHeight < 105.dp
            val isCompact = isExtraSmall || maxHeight < 120.dp || maxWidth < 130.dp
            val pad = if (isExtraSmall) 6.dp else 12.dp
            val countFontSize = when {
                isExtraSmall -> 26.sp
                maxHeight < 150.dp -> 44.sp
                else -> 58.sp
            }

            if (isExtraSmall) {
                // Dedicated 1×1 layout: hide label so full cell acts as +1 tap pad with tiny reset trigger.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(pad)
                        .clip(RoundedCornerShape(14.dp))
                        .background(cardTokens.badgeContainer.copy(alpha = if (config.transparentBackground) 0.14f else 0.34f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (inMoveMode) {
                                onMoveSelect()
                            } else {
                                haptics.tap()
                                onUpdateConfig(config.increment())
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (reducedEffects) {
                            Text(
                                text = config.count.toString(),
                                fontSize = countFontSize,
                                fontWeight = FontWeight.Bold,
                                color = cardTokens.contentOnOverlay,
                                style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum")
                            )
                        } else {
                            AnimatedContent(
                                targetState = config.count,
                                transitionSpec = {
                                    (fadeIn() + scaleIn(initialScale = 0.86f))
                                        .togetherWith(fadeOut() + scaleOut(targetScale = 1.08f))
                                },
                                label = "tap_counter_value_xs"
                            ) { target ->
                                Text(
                                    text = target.toString(),
                                    fontSize = countFontSize,
                                    fontWeight = FontWeight.Bold,
                                    color = cardTokens.contentOnOverlay,
                                    style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(3.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(cardTokens.badgeContainer.copy(alpha = 0.82f))
                            .clickable {
                                if (inMoveMode) {
                                    onMoveSelect()
                                } else if (config.count > 0) {
                                    haptics.confirm()
                                    onUpdateConfig(config.reset())
                                } else {
                                    haptics.tap()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Reset counter",
                            tint = cardTokens.badgeContent,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                if (inMoveMode) {
                                    onMoveSelect()
                                } else {
                                    haptics.tap()
                                    showRenameDialog = true
                                }
                            }
                            .padding(end = 4.dp)
                    ) {
                        Text(
                            text = config.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = cardTokens.contentOnOverlay,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = cardTokens.badgeContainer,
                        border = BorderStroke(0.75.dp, cardTokens.cardBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                if (inMoveMode) {
                                    onMoveSelect()
                                } else if (config.count > 0) {
                                    haptics.confirm()
                                    onUpdateConfig(config.reset())
                                } else {
                                    haptics.tap()
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = if (isCompact) 7.dp else 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Reset counter",
                                tint = cardTokens.badgeContent,
                                modifier = Modifier.size(13.dp)
                            )
                            if (!isCompact) {
                                Text(
                                    text = "Reset",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cardTokens.badgeContent
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Entire remaining empty surface increments +1 per tap.
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(cardTokens.badgeContainer.copy(alpha = if (config.transparentBackground) 0.14f else 0.34f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (inMoveMode) {
                                onMoveSelect()
                            } else {
                                haptics.tap()
                                onUpdateConfig(config.increment())
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (reducedEffects) {
                            Text(
                                text = config.count.toString(),
                                fontSize = countFontSize,
                                fontWeight = FontWeight.Bold,
                                color = cardTokens.contentOnOverlay,
                                style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum")
                            )
                        } else {
                            AnimatedContent(
                                targetState = config.count,
                                transitionSpec = {
                                    (fadeIn() + scaleIn(initialScale = 0.86f))
                                        .togetherWith(fadeOut() + scaleOut(targetScale = 1.08f))
                                },
                                label = "tap_counter_value"
                            ) { target ->
                                Text(
                                    text = target.toString(),
                                    fontSize = countFontSize,
                                    fontWeight = FontWeight.Bold,
                                    color = cardTokens.contentOnOverlay,
                                    style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum")
                                )
                            }
                        }
                        if (!isCompact) {
                            Text(
                                text = "Tap anywhere for +1",
                                style = MaterialTheme.typography.labelSmall,
                                color = cardTokens.mutedOnOverlay
                            )
                        }
                    }
                }
            }
            }
        }
    }

    if (showRenameDialog) {
        var draft by remember(config.label) { mutableStateOf(config.label) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename counter") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(32) },
                    singleLine = true,
                    label = { Text("Label") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateConfig(config.rename(draft))
                    showRenameDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") }
            }
        )
    }
    @Suppress("UNUSED_EXPRESSION")
    tokens
}

// ---------------------------------------------------------------------------
// 2. Mini Habit Tracker / Tally Grid Widget
// ---------------------------------------------------------------------------

@Composable
fun HabitTrackerWidgetCard(
    config: HabitTrackerConfig,
    isMoveSource: Boolean,
    onUpdateConfig: (HabitTrackerConfig) -> Unit,
    onMoveSelect: () -> Unit = {},
    inMoveMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val haptics = rememberBoringHaptics()
    val today = remember { LocalDate.now() }
    val recentDays = remember(today) { (6L downTo 0L).map { today.minusDays(it) } }
    var showManageDialog by remember { mutableStateOf(false) }

    val checkedCount = config.habits.count { it.markFor(today) == HabitMark.CHECK }

    ThemeWidgetSurface(
        transparentBackground = config.transparentBackground,
        isMoveSource = isMoveSource,
        modifier = modifier
    ) {
        val cardTokens = BoringThemeTokens.surfaces
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Habits",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = cardTokens.contentOnOverlay
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = cardTokens.badgeContainer
                        ) {
                            Text(
                                text = "$checkedCount/${config.habits.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = cardTokens.badgeContent,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            if (inMoveMode) onMoveSelect() else {
                                haptics.tap()
                                showManageDialog = true
                            }
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "Manage habits",
                            tint = cardTokens.contentOnOverlay,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                if (config.habits.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                if (inMoveMode) onMoveSelect() else showManageDialog = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Tap to add habits",
                            style = MaterialTheme.typography.bodySmall,
                            color = cardTokens.mutedOnOverlay
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        config.habits.forEach { habit ->
                            val todayMark = habit.markFor(today)
                            val streak = habit.currentStreak(today)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(cardTokens.badgeContainer.copy(alpha = if (config.transparentBackground) 0.16f else 0.45f))
                                    .padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = habit.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = cardTokens.contentOnOverlay,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        recentDays.forEach { d ->
                                            val dotColor = when (habit.markFor(d)) {
                                                HabitMark.CHECK -> HabitCheckGreen
                                                HabitMark.CROSS -> HabitCrossRed
                                                HabitMark.NONE -> cardTokens.mutedOnOverlay.copy(alpha = 0.28f)
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(dotColor)
                                            )
                                        }
                                        if (streak > 0) {
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = "${streak}d",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                color = HabitCheckGreen,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                }

                                // Explicit Green Check
                                Surface(
                                    shape = CircleShape,
                                    color = if (todayMark == HabitMark.CHECK) HabitCheckGreen else cardTokens.badgeContainer,
                                    border = BorderStroke(
                                        1.dp,
                                        if (todayMark == HabitMark.CHECK) HabitCheckGreen else HabitCheckGreen.copy(alpha = 0.55f)
                                    ),
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            if (inMoveMode) {
                                                onMoveSelect()
                                            } else {
                                                haptics.confirm()
                                                val next = if (todayMark == HabitMark.CHECK) HabitMark.NONE else HabitMark.CHECK
                                                onUpdateConfig(config.setMark(habit.id, today, next))
                                            }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = "Mark ${habit.name} done",
                                            tint = if (todayMark == HabitMark.CHECK) Color.White else HabitCheckGreen,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                // Explicit Red Uncheck / Missed
                                Surface(
                                    shape = CircleShape,
                                    color = if (todayMark == HabitMark.CROSS) HabitCrossRed else cardTokens.badgeContainer,
                                    border = BorderStroke(
                                        1.dp,
                                        if (todayMark == HabitMark.CROSS) HabitCrossRed else HabitCrossRed.copy(alpha = 0.55f)
                                    ),
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            if (inMoveMode) {
                                                onMoveSelect()
                                            } else {
                                                haptics.tap()
                                                val next = if (todayMark == HabitMark.CROSS) HabitMark.NONE else HabitMark.CROSS
                                                onUpdateConfig(config.setMark(habit.id, today, next))
                                            }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Mark ${habit.name} missed",
                                            tint = if (todayMark == HabitMark.CROSS) Color.White else HabitCrossRed,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showManageDialog) {
        HabitManagerDialog(
            config = config,
            today = today,
            onSave = onUpdateConfig,
            onDismiss = { showManageDialog = false }
        )
    }
}

@Composable
private fun HabitManagerDialog(
    config: HabitTrackerConfig,
    today: LocalDate,
    onSave: (HabitTrackerConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage Habits") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it.take(28) },
                        singleLine = true,
                        label = { Text("New habit") },
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        enabled = draft.isNotBlank() && config.habits.size < HabitTrackerConfig.MAX_HABITS,
                        onClick = {
                            onSave(config.addHabit(draft))
                            draft = ""
                        }
                    ) { Text("Add") }
                }
                if (config.habits.isEmpty()) {
                    Text(
                        text = "No habits yet. Add up to ${HabitTrackerConfig.MAX_HABITS}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    config.habits.forEach { habit ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(habit.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    text = "Streak: ${habit.currentStreak(today)} day(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onSave(config.removeHabit(habit.id)) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete habit")
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { onSave(config.clearDate(today)) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Clear today's marks") }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        }
    )
}

// ---------------------------------------------------------------------------
// 3. Calendar Month & Agenda Widget (Multi-Variant, Like Clock Faces)
// ---------------------------------------------------------------------------

data class MonthCalendarEvent(
    val title: String,
    val startEpochMs: Long,
    val allDay: Boolean,
    val localDate: LocalDate
)

private fun queryCurrentMonthEvents(context: Context, yearMonth: YearMonth): List<MonthCalendarEvent> {
    val zone = ZoneId.systemDefault()
    val firstDayOfMonth = yearMonth.atDay(1)
    val lastDayOfMonth = yearMonth.atEndOfMonth()
    // Pad +/- 1 day so UTC all-day events and cross-midnight invites are never clipped.
    val startMs = firstDayOfMonth.minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val endMs = lastDayOfMonth.plusDays(2).atStartOfDay(zone).toInstant().toEpochMilli() - 1L
    val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
    ContentUris.appendId(builder, startMs)
    ContentUris.appendId(builder, endMs)
    val projection = arrayOf(
        CalendarContract.Instances.EVENT_ID,
        CalendarContract.Instances.TITLE,
        CalendarContract.Instances.BEGIN,
        CalendarContract.Instances.END,
        CalendarContract.Instances.ALL_DAY,
        CalendarContract.Instances.STATUS,
        CalendarContract.Instances.SELF_ATTENDEE_STATUS
    )
    val out = mutableListOf<MonthCalendarEvent>()
    val seenKeys = HashSet<String>()
    runCatching {
        // Query all calendars (no VISIBLE = 1 gate) so invites/shared calendars appear reliably.
        context.contentResolver.query(
            builder.build(),
            projection,
            null,
            null,
            "${CalendarContract.Instances.BEGIN} ASC"
        )?.use { cursor ->
            val eventIdIdx = cursor.getColumnIndex(CalendarContract.Instances.EVENT_ID)
            val titleIdx = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
            val beginIdx = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
            val endIdx = cursor.getColumnIndex(CalendarContract.Instances.END)
            val allDayIdx = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)
            val statusIdx = cursor.getColumnIndex(CalendarContract.Instances.STATUS)
            val attendeeIdx = cursor.getColumnIndex(CalendarContract.Instances.SELF_ATTENDEE_STATUS)
            while (cursor.moveToNext() && out.size < 320) {
                val status = if (statusIdx >= 0) cursor.getInt(statusIdx) else CalendarContract.Events.STATUS_CONFIRMED
                if (status == CalendarContract.Events.STATUS_CANCELED) continue
                val attendee = if (attendeeIdx >= 0) cursor.getInt(attendeeIdx) else CalendarContract.Attendees.ATTENDEE_STATUS_NONE
                if (attendee == CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED) continue

                val rawTitle = if (titleIdx >= 0) cursor.getString(titleIdx).orEmpty().trim() else ""
                val title = rawTitle.ifEmpty { "Busy" }
                val begin = if (beginIdx >= 0) cursor.getLong(beginIdx) else startMs
                val end = if (endIdx >= 0) cursor.getLong(endIdx).coerceAtLeast(begin) else begin
                val allDay = allDayIdx >= 0 && cursor.getInt(allDayIdx) == 1
                val eventId = if (eventIdIdx >= 0) cursor.getLong(eventIdIdx) else 0L
                val eventZone = if (allDay) ZoneId.of("UTC") else zone
                val startDate = Instant.ofEpochMilli(begin).atZone(eventZone).toLocalDate()
                // Exclusive end for all-day / exact end instants: subtract 1ms so 00:00 ends stay on previous day.
                val endDate = Instant.ofEpochMilli((end - 1L).coerceAtLeast(begin)).atZone(eventZone).toLocalDate()

                var day = maxOf(startDate, firstDayOfMonth)
                val lastDay = minOf(endDate, lastDayOfMonth)
                var guard = 0
                while (!day.isAfter(lastDay) && guard < 31 && out.size < 320) {
                    val dedupKey = "$eventId|$day|$begin"
                    if (seenKeys.add(dedupKey)) {
                        out += MonthCalendarEvent(title = title, startEpochMs = begin, allDay = allDay, localDate = day)
                    }
                    day = day.plusDays(1)
                    guard++
                }
            }
        }
    }
    return out.sortedWith(compareBy<MonthCalendarEvent> { it.localDate }.thenBy { !it.allDay }.thenBy { it.startEpochMs })
}

private fun openSystemCalendar(context: Context, date: LocalDate? = null) {
    val builder = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
    if (date != null) {
        val epochMs = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        ContentUris.appendId(builder, epochMs)
    }
    val intent = Intent(Intent.ACTION_VIEW).apply {
        data = builder.build()
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

@Composable
fun CalendarAgendaWidgetCard(
    config: CalendarAgendaConfig,
    isMoveSource: Boolean,
    onUpdateConfig: (CalendarAgendaConfig) -> Unit,
    onMoveSelect: () -> Unit = {},
    inMoveMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = rememberBoringHaptics()
    var today by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            today = LocalDate.now()
            delay(60_000L)
        }
    }
    val yearMonth = remember(today) { YearMonth.from(today) }
    var selectedDate by remember(today) { mutableStateOf(today) }

    val lifecycleOwner = LocalLifecycleOwner.current
    var calendarGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var refreshTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                calendarGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
                    PackageManager.PERMISSION_GRANTED
                refreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        calendarGranted = granted
        refreshTick++
    }

    val monthEvents by produceState<List<MonthCalendarEvent>>(
        initialValue = emptyList(),
        key1 = calendarGranted,
        key2 = yearMonth,
        key3 = refreshTick
    ) {
        value = if (!calendarGranted) emptyList() else withContext(Dispatchers.IO) {
            queryCurrentMonthEvents(context, yearMonth)
        }
    }
    val eventsByDate = remember(monthEvents) { monthEvents.groupBy { it.localDate } }

    ThemeWidgetSurface(
        transparentBackground = config.transparentBackground,
        isMoveSource = isMoveSource,
        modifier = modifier
    ) {
        val cardTokens = BoringThemeTokens.surfaces
        val accent = MaterialTheme.colorScheme.primary
        val platformLocale = LocalLocale.current.platformLocale
        val timeFmt = remember(platformLocale) { DateTimeFormatter.ofPattern("HH:mm", platformLocale) }
        val dayNumFmt = remember(platformLocale) { DateTimeFormatter.ofPattern("dd", platformLocale) }
        val zone = remember { ZoneId.systemDefault() }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Shared header across all 3 variants
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            if (inMoveMode) onMoveSelect() else {
                                haptics.tap()
                                openSystemCalendar(context)
                            }
                        }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = yearMonth.month.getDisplayName(TextStyle.FULL, platformLocale) + " ${yearMonth.year}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = cardTokens.contentOnOverlay,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Quick variant cycle pill (also selectable in Widget options like Clock faces)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = cardTokens.badgeContainer,
                    border = BorderStroke(0.75.dp, cardTokens.cardBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            if (inMoveMode) onMoveSelect() else {
                                haptics.tap()
                                val all = CalendarWidgetVariant.entries
                                val next = all[(all.indexOf(config.variant) + 1) % all.size]
                                onUpdateConfig(config.copy(variant = next))
                            }
                        }
                ) {
                    Text(
                        text = when (config.variant) {
                            CalendarWidgetVariant.MONTH_GRID -> "Grid"
                            CalendarWidgetVariant.DAY_STRIP -> "Strip"
                            CalendarWidgetVariant.MONTH_EVENTS -> "${monthEvents.size} events"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = cardTokens.badgeContent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            if (!calendarGranted) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(cardTokens.badgeContainer.copy(alpha = 0.5f))
                        .clickable { permissionLauncher.launch(Manifest.permission.READ_CALENDAR) }
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Calendar access needed for event dots & agenda",
                            style = MaterialTheme.typography.bodySmall,
                            color = cardTokens.contentOnOverlay,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap to allow (offline, on-device only)",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                return@Column
            }

            when (config.variant) {
                CalendarWidgetVariant.MONTH_GRID -> {
                    val firstDay = yearMonth.atDay(1)
                    val leadingBlanks = (firstDay.dayOfWeek.value - 1).coerceIn(0, 6) // Mon=0
                    val daysInMonth = yearMonth.lengthOfMonth()
                    val totalCells = leadingBlanks + daysInMonth
                    val weeks = (totalCells + 6) / 7
                    val dayHeaders = listOf("M", "T", "W", "T", "F", "S", "S")

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            dayHeaders.forEach { d ->
                                Text(
                                    text = d,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cardTokens.mutedOnOverlay,
                                    textAlign = TextAlign.Center,
                                    fontSize = 10.sp,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        for (w in 0 until weeks) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                for (dow in 0 until 7) {
                                    val idx = w * 7 + dow
                                    val dayNum = idx - leadingBlanks + 1
                                    if (dayNum !in 1..daysInMonth) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    } else {
                                        val date = yearMonth.atDay(dayNum)
                                        val isToday = date == today
                                        val isSelected = date == selectedDate
                                        val hasEvents = !eventsByDate[date].isNullOrEmpty()
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    when {
                                                        isToday -> accent
                                                        isSelected -> accent.copy(alpha = 0.2f)
                                                        else -> Color.Transparent
                                                    }
                                                )
                                                .clickable {
                                                    if (inMoveMode) onMoveSelect() else {
                                                        haptics.tap()
                                                        if (isSelected) {
                                                            openSystemCalendar(context, date)
                                                        } else {
                                                            selectedDate = date
                                                        }
                                                    }
                                                }
                                                .padding(vertical = 1.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = dayNum.toString(),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                    fontSize = 10.sp,
                                                    fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isToday) MaterialTheme.colorScheme.onPrimary else cardTokens.contentOnOverlay
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .size(3.5.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            when {
                                                                !hasEvents -> Color.Transparent
                                                                isToday -> MaterialTheme.colorScheme.onPrimary
                                                                else -> accent
                                                            }
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        val dayEvents = eventsByDate[selectedDate].orEmpty()
                        if (dayEvents.isNotEmpty()) {
                            Text(
                                text = "${selectedDate.dayOfMonth}: ${dayEvents.first().title}" +
                                    if (dayEvents.size > 1) " (+${dayEvents.size - 1})" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { openSystemCalendar(context, selectedDate) }
                            )
                        }
                    }
                }

                CalendarWidgetVariant.DAY_STRIP -> {
                    val days = remember(yearMonth) { (1..yearMonth.lengthOfMonth()).map { yearMonth.atDay(it) } }
                    val listState = rememberLazyListState()
                    LaunchedEffect(today) {
                        val target = (today.dayOfMonth - 3).coerceAtLeast(0)
                        listState.scrollToItem(target)
                    }
                    LazyRow(
                        state = listState,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(days, key = { it.dayOfMonth }) { date ->
                            val isToday = date == today
                            val isSelected = date == selectedDate
                            val count = eventsByDate[date]?.size ?: 0
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = when {
                                    isToday -> accent
                                    isSelected -> cardTokens.badgeContainer
                                    else -> cardTokens.badgeContainer.copy(alpha = 0.42f)
                                },
                                border = if (isSelected && !isToday) BorderStroke(1.dp, accent) else null,
                                modifier = Modifier
                                    .width(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        if (inMoveMode) onMoveSelect() else {
                                            haptics.tap()
                                            if (isSelected) {
                                                openSystemCalendar(context, date)
                                            } else {
                                                selectedDate = date
                                            }
                                        }
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = date.dayOfWeek.getDisplayName(TextStyle.SHORT, platformLocale).take(3).uppercase(platformLocale),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 9.sp,
                                        color = if (isToday) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else cardTokens.mutedOnOverlay
                                    )
                                    Text(
                                        text = date.dayOfMonth.toString(),
                                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = if (isToday) MaterialTheme.colorScheme.onPrimary else cardTokens.contentOnOverlay
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        repeat(count.coerceAtMost(3)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isToday) MaterialTheme.colorScheme.onPrimary else accent)
                                            )
                                        }
                                        if (count == 0) Spacer(modifier = Modifier.height(4.dp))
                                    }
                                }
                            }
                        }
                    }

                    val selectedEvents = eventsByDate[selectedDate].orEmpty()
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (selectedEvents.isEmpty()) {
                            Text(
                                text = "No events on ${selectedDate.format(DateTimeFormatter.ofPattern("d MMM"))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = cardTokens.mutedOnOverlay
                            )
                        } else {
                            selectedEvents.take(3).forEach { ev ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { openSystemCalendar(context, selectedDate) }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .height(16.dp)
                                            .clip(CircleShape)
                                            .background(accent)
                                    )
                                    Text(
                                        text = ev.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = cardTokens.contentOnOverlay,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = if (ev.allDay) "All day" else Instant.ofEpochMilli(ev.startEpochMs)
                                            .atZone(zone).format(timeFmt),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = cardTokens.mutedOnOverlay
                                    )
                                }
                            }
                        }
                    }
                }

                CalendarWidgetVariant.MONTH_EVENTS -> {
                    if (monthEvents.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "No events this month",
                                style = MaterialTheme.typography.bodySmall,
                                color = cardTokens.mutedOnOverlay
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            items(monthEvents) { ev ->
                                val isPast = ev.localDate.isBefore(today)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(cardTokens.badgeContainer.copy(alpha = if (isPast) 0.22f else 0.45f))
                                        .clickable { openSystemCalendar(context, ev.localDate) }
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = ev.localDate.format(dayNumFmt),
                                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = if (ev.localDate == today) accent else cardTokens.contentOnOverlay.copy(alpha = if (isPast) 0.55f else 1f)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ev.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = cardTokens.contentOnOverlay.copy(alpha = if (isPast) 0.6f else 1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append(ev.localDate.dayOfWeek.getDisplayName(TextStyle.SHORT, platformLocale))
                                                append(" · ")
                                                append(
                                                    if (ev.allDay) "All day"
                                                    else Instant.ofEpochMilli(ev.startEpochMs).atZone(zone).format(timeFmt)
                                                )
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = cardTokens.mutedOnOverlay
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 4. Quick Contacts / Priority Contacts Widget
// ---------------------------------------------------------------------------

@Composable
fun QuickContactsWidgetCard(
    config: QuickContactsConfig,
    isMoveSource: Boolean,
    onUpdateConfig: (QuickContactsConfig) -> Unit,
    onMoveSelect: () -> Unit = {},
    inMoveMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = rememberBoringHaptics()
    var activeContact by remember { mutableStateOf<PriorityContactEntry?>(null) }
    var showManageDialog by remember { mutableStateOf(false) }

    ThemeWidgetSurface(
        transparentBackground = config.transparentBackground,
        isMoveSource = isMoveSource,
        modifier = modifier
    ) {
        val cardTokens = BoringThemeTokens.surfaces
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            val isTall = maxHeight >= 120.dp
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Star,
                            contentDescription = null,
                            tint = Color(0xFFF5B841),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Priority",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = cardTokens.contentOnOverlay
                        )
                    }
                    IconButton(
                        onClick = {
                            if (inMoveMode) onMoveSelect() else {
                                haptics.tap()
                                showManageDialog = true
                            }
                        },
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PersonAdd,
                            contentDescription = "Manage priority contacts",
                            tint = cardTokens.contentOnOverlay,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (config.contacts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                if (inMoveMode) onMoveSelect() else showManageDialog = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Tap + to pin favorite people",
                            style = MaterialTheme.typography.bodySmall,
                            color = cardTokens.mutedOnOverlay
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        config.contacts.forEach { contact ->
                            val ringColor = ContactAccentPalette[contact.accentIndex % ContactAccentPalette.size]
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .width(if (isTall) 64.dp else 54.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        if (inMoveMode) onMoveSelect() else {
                                            haptics.tap()
                                            activeContact = contact
                                        }
                                    }
                                    .padding(vertical = 2.dp)
                            ) {
                                Box(contentAlignment = Alignment.BottomEnd) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (isTall) 46.dp else 36.dp)
                                            .clip(CircleShape)
                                            .background(ringColor.copy(alpha = 0.2f))
                                            .border(2.dp, ringColor, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = contact.initials,
                                            style = if (isTall) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = cardTokens.contentOnOverlay
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(ringColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Star,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(9.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = contact.name.substringBefore(' '),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cardTokens.contentOnOverlay,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isTall && contact.badge.isNotBlank()) {
                                    Text(
                                        text = contact.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 9.sp,
                                        color = ringColor,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    activeContact?.let { contact ->
        AlertDialog(
            onDismissRequest = { activeContact = null },
            title = {
                Column {
                    Text(contact.name)
                    Text(
                        text = contact.phone + if (contact.badge.isNotBlank()) " · ${contact.badge}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            activeContact = null
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(contact.phone)}"))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Call")
                    }
                    OutlinedButton(
                        onClick = {
                            activeContact = null
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(contact.phone)}"))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Message, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("SMS")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeContact = null }) { Text("Close") }
            },
            dismissButton = {
                TextButton(onClick = {
                    onUpdateConfig(config.removeContact(contact.id))
                    activeContact = null
                }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
            }
        )
    }

    if (showManageDialog) {
        PriorityContactsManagerDialog(
            config = config,
            onSave = onUpdateConfig,
            onDismiss = { showManageDialog = false }
        )
    }
}

@Composable
private fun PriorityContactsManagerDialog(
    config: QuickContactsConfig,
    onSave: (QuickContactsConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var badge by remember { mutableStateOf("") }

    // Uses system contact picker URI — zero READ_CONTACTS permission required.
    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data ?: return@rememberLauncherForActivityResult
            runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(
                        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                        ContactsContract.CommonDataKinds.Phone.NUMBER
                    ),
                    null, null, null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val pickedName = cursor.getString(0).orEmpty()
                        val pickedPhone = cursor.getString(1).orEmpty()
                        if (pickedName.isNotBlank() && pickedPhone.isNotBlank()) {
                            onSave(config.addOrUpdate(pickedName, pickedPhone, badge))
                            badge = ""
                        }
                    }
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Priority Contacts") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    enabled = config.contacts.size < QuickContactsConfig.MAX_CONTACTS,
                    onClick = {
                        val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
                        runCatching { pickerLauncher.launch(intent) }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pick from Contacts")
                }

                HorizontalDivider()
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(30) },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(28) },
                    label = { Text("Phone number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = badge,
                    onValueChange = { badge = it.take(12) },
                    label = { Text("Tag (optional, e.g. Home)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    enabled = name.isNotBlank() && phone.isNotBlank() && config.contacts.size < QuickContactsConfig.MAX_CONTACTS,
                    onClick = {
                        onSave(config.addOrUpdate(name, phone, badge))
                        name = ""
                        phone = ""
                        badge = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Add contact") }

                config.contacts.forEach { entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                text = entry.phone + if (entry.badge.isNotBlank()) " · ${entry.badge}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onSave(config.removeContact(entry.id)) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove contact")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        }
    )
}

// ---------------------------------------------------------------------------
// 5. Daily Quote / Mantra Card (NO manual "Next" button!)
// ---------------------------------------------------------------------------

@Composable
fun DailyQuoteWidgetCard(
    config: DailyQuoteConfig,
    isMoveSource: Boolean,
    onUpdateConfig: (DailyQuoteConfig) -> Unit,
    onMoveSelect: () -> Unit = {},
    inMoveMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val haptics = rememberBoringHaptics()
    var today by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            today = LocalDate.now()
            delay(60_000L)
        }
    }
    val activeQuote = remember(config, today) { config.resolveActiveQuote(today) }
    var showLibraryDialog by remember { mutableStateOf(false) }

    ThemeWidgetSurface(
        transparentBackground = config.transparentBackground,
        isMoveSource = isMoveSource,
        modifier = modifier
    ) {
        val cardTokens = BoringThemeTokens.surfaces
        val accent = MaterialTheme.colorScheme.primary
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clickable {
                    if (inMoveMode) onMoveSelect() else {
                        haptics.tap()
                        showLibraryDialog = true
                    }
                }
                .padding(14.dp)
        ) {
            val isShortQuote = maxHeight < 110.dp
            val quoteStyle = if (maxHeight < 105.dp) {
                MaterialTheme.typography.bodyMedium
            } else {
                MaterialTheme.typography.titleMedium
            }
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FormatQuote,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = cardTokens.badgeContainer
                        ) {
                            Text(
                                text = activeQuote.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = cardTokens.badgeContent,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = if (config.dailyRotate) "Daily" else "Pinned",
                        style = MaterialTheme.typography.labelSmall,
                        color = cardTokens.mutedOnOverlay
                    )
                }

                Text(
                    text = activeQuote.text,
                    style = quoteStyle.copy(fontStyle = FontStyle.Italic),
                    fontWeight = FontWeight.Medium,
                    color = cardTokens.contentOnOverlay,
                    maxLines = if (isShortQuote) 2 else 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                Text(
                    text = activeQuote.author.ifBlank { "Personal mantra" },
                    style = MaterialTheme.typography.labelSmall,
                    color = cardTokens.mutedOnOverlay,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (showLibraryDialog) {
        DailyQuoteLibraryDialog(
            config = config,
            today = today,
            onSave = onUpdateConfig,
            onDismiss = { showLibraryDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyQuoteLibraryDialog(
    config: DailyQuoteConfig,
    today: LocalDate,
    onSave: (DailyQuoteConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf("All") }
    var newText by remember { mutableStateOf("") }
    var newAuthor by remember { mutableStateOf("") }
    var showAddForm by remember { mutableStateOf(false) }

    val active = config.resolveActiveQuote(today)
    val filtered = remember(config.allQuotes, selectedCategory) {
        if (selectedCategory == "All") config.allQuotes
        else config.allQuotes.filter { it.category == selectedCategory }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quotes & Mantras") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Rotate daily", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "Updates automatically each day",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = config.dailyRotate,
                        onCheckedChange = { onSave(config.setDailyRotate(it)) }
                    )
                }

                OutlinedButton(
                    onClick = { showAddForm = !showAddForm },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (showAddForm) "Hide custom quote form" else "Add custom quote / mantra")
                }

                if (showAddForm) {
                    OutlinedTextField(
                        value = newText,
                        onValueChange = { newText = it.take(200) },
                        label = { Text("Quote or mantra") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newAuthor,
                        onValueChange = { newAuthor = it.take(40) },
                        label = { Text("Author (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = newText.isNotBlank(),
                        onClick = {
                            onSave(config.addCustomQuote(newText, newAuthor, today))
                            newText = ""
                            newAuthor = ""
                            showAddForm = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save to list") }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DailyQuoteLibrary.categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        val isActive = item.id == active.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isActive) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onSave(config.selectQuote(item.id, today))
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                    Text(
                                        text = "${item.category}" + if (item.author.isNotBlank()) " · ${item.author}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (item.isCustom) {
                                    IconButton(
                                        onClick = { onSave(config.removeCustomQuote(item.id)) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete custom quote",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        }
    )
}

// ---------------------------------------------------------------------------
// 6. Left Shelf Checklist Card Body
// ---------------------------------------------------------------------------

@Composable
fun ShelfChecklistCardContent(
    items: List<DailyChecklistItem>,
    onUpdateItems: (List<DailyChecklistItem>) -> Unit
) {
    val cardTokens = BoringThemeTokens.surfaces
    val haptics = rememberBoringHaptics()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<DailyChecklistItem?>(null) }

    val doneCount = items.count { it.done }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Checklist",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = cardTokens.contentOnOverlay
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = cardTokens.badgeContainer
                ) {
                    Text(
                        text = "$doneCount/${items.size}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = cardTokens.badgeContent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (doneCount > 0) {
                    TextButton(
                        onClick = {
                            haptics.confirm()
                            onUpdateItems(items.filterNot { it.done })
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("Clear done", style = MaterialTheme.typography.labelSmall, color = cardTokens.mutedOnOverlay)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = cardTokens.badgeContainer,
                    border = BorderStroke(0.75.dp, cardTokens.cardBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(enabled = items.size < ShelfChecklistCodec.MAX_ITEMS) {
                            haptics.tap()
                            editingItem = null
                            showAddDialog = true
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Add,
                            contentDescription = "Add checklist item",
                            tint = cardTokens.badgeContent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Add",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = cardTokens.badgeContent
                        )
                    }
                }
            }
        }

        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(cardTokens.badgeContainer.copy(alpha = 0.4f))
                    .clickable {
                        editingItem = null
                        showAddDialog = true
                    }
                    .padding(horizontal = 12.dp, vertical = 14.dp)
            ) {
                Text(
                    text = "Tap Add to create quick tasks on your Shelf",
                    style = MaterialTheme.typography.bodySmall,
                    color = cardTokens.mutedOnOverlay
                )
            }
        } else {
            items.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(cardTokens.badgeContainer.copy(alpha = if (item.done) 0.25f else 0.5f))
                        .clickable {
                            haptics.tap()
                            onUpdateItems(items.map { if (it.id == item.id) it.copy(done = !it.done) else it })
                        }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = item.done,
                        onCheckedChange = { checked ->
                            haptics.confirm()
                            onUpdateItems(items.map { if (it.id == item.id) it.copy(done = checked) else it })
                        },
                        colors = CheckboxDefaults.colors(
                            checkedColor = HabitCheckGreen,
                            checkmarkColor = Color.White,
                            uncheckedColor = cardTokens.mutedOnOverlay
                        ),
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = item.text,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (item.done) cardTokens.mutedOnOverlay else cardTokens.contentOnOverlay,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                    )
                    IconButton(
                        onClick = {
                            editingItem = item
                            showAddDialog = true
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Edit,
                            contentDescription = "Edit task",
                            tint = cardTokens.mutedOnOverlay,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var draft by remember(editingItem) { mutableStateOf(editingItem?.text.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (editingItem == null) "Add Checklist Item" else "Edit Item") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(160) },
                    label = { Text("Task") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = draft.isNotBlank(),
                    onClick = {
                        val existing = editingItem
                        val next = if (existing == null) {
                            items + DailyChecklistItem(
                                id = UUID.randomUUID().toString(),
                                text = draft.trim(),
                                done = false
                            )
                        } else {
                            items.map { if (it.id == existing.id) it.copy(text = draft.trim()) else it }
                        }
                        onUpdateItems(ShelfChecklistCodec.sanitize(next))
                        showAddDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                Row {
                    if (editingItem != null) {
                        TextButton(onClick = {
                            onUpdateItems(items.filterNot { it.id == editingItem!!.id })
                            showAddDialog = false
                        }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                    }
                    TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
                }
            }
        )
    }
}
