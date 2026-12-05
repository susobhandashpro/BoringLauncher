package com.susobhandash.boringlauncher.ui.minimal

import android.content.Context
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.susobhandash.boringlauncher.core.model.MinimalCalendarHelper
import com.susobhandash.boringlauncher.core.model.MinimalDayCell
import com.susobhandash.boringlauncher.core.model.MinimalRingerMode
import com.susobhandash.boringlauncher.core.model.VolumeStreamTarget
import com.susobhandash.boringlauncher.system.MinimalSoundSnapshot
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun MinimalClockSoundScreen(
    selectedStream: VolumeStreamTarget,
    soundSnapshot: MinimalSoundSnapshot,
    bottomContentPadding: Dp,
    onSelectStream: (VolumeStreamTarget) -> Unit,
    onSetStreamVolume: (VolumeStreamTarget, Int) -> Unit,
    onAdjustStreamBy: (VolumeStreamTarget, Int) -> Unit,
    onSelectRingerMode: (MinimalRingerMode) -> Unit,
    onOpenPolicyAccess: () -> Unit,
    onOpenSystemClock: () -> Unit,
    onOpenCalendarDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val p = MinimalTokens.palette
    val haptics = rememberBoringHaptics()

    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            val sleepMs = ((60 - now.second).coerceAtLeast(1)) * 1000L
            delay(sleepMs)
        }
    }

    val is24Hour = DateFormat.is24HourFormat(context)
    val locale = LocalLocale.current.platformLocale
    val batteryPct = remember(now.minute) { readDeviceBatteryPercent(context) }
    val weekDays = remember(now.toLocalDate(), locale) {
        MinimalCalendarHelper.buildWeekStrip(now.toLocalDate(), locale)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wideLayout = maxWidth >= 700.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = if (wideLayout) 980.dp else 540.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                val clockBlock: @Composable () -> Unit = {
                    ClockAndWeekHeader(
                        now = now,
                        is24Hour = is24Hour,
                        locale = locale,
                        batteryPct = batteryPct,
                        weekDays = weekDays,
                        onOpenClock = {
                            haptics.tap()
                            onOpenSystemClock()
                        },
                        onSelectDay = { cell ->
                            haptics.tap()
                            onOpenCalendarDate(cell.date)
                        }
                    )
                }

                val soundBlock: @Composable () -> Unit = {
                    SoundInstrumentSection(
                        selectedStream = selectedStream,
                        soundSnapshot = soundSnapshot,
                        onSelectStream = onSelectStream,
                        onSetStreamVolume = onSetStreamVolume,
                        onAdjustStreamBy = onAdjustStreamBy,
                        onSelectRingerMode = onSelectRingerMode,
                        onOpenPolicyAccess = onOpenPolicyAccess
                    )
                }

                if (wideLayout) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) { clockBlock() }
                        Box(modifier = Modifier.weight(1f)) { soundBlock() }
                    }
                } else {
                    clockBlock()
                    soundBlock()
                }
            }
        }
    }
}

@Composable
private fun ClockAndWeekHeader(
    now: LocalDateTime,
    is24Hour: Boolean,
    locale: Locale,
    batteryPct: Int?,
    weekDays: List<MinimalDayCell>,
    onOpenClock: () -> Unit,
    onSelectDay: (MinimalDayCell) -> Unit
) {
    val p = MinimalTokens.palette
    val timeString = remember(now.hour, now.minute, is24Hour, locale) {
        now.format(DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm", locale))
    }
    val amPm = remember(now.hour, is24Hour, locale) {
        if (is24Hour) "" else now.format(DateTimeFormatter.ofPattern("a", locale)).uppercase(locale)
    }
    val monthYear = remember(now.year, now.month, locale) {
        now.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale)).uppercase(locale)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (batteryPct != null) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = p.surface,
                border = BorderStroke(1.dp, p.border)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.BatteryStd,
                        contentDescription = null,
                        tint = p.inkMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "$batteryPct%",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = p.inkMuted,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        val clockInteraction = remember { MutableInteractionSource() }
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .minimalPressScale(clockInteraction, pressedScale = 0.97f)
                .clickable(
                    interactionSource = clockInteraction,
                    indication = null,
                    onClick = onOpenClock
                )
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text(
                text = timeString,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 62.sp,
                    lineHeight = 68.sp,
                    fontFeatureSettings = "tnum",
                    letterSpacing = (-1.5).sp
                ),
                color = p.ink,
                fontWeight = FontWeight.Bold
            )
            if (amPm.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = amPm,
                    style = MaterialTheme.typography.titleMedium,
                    color = p.inkMuted,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(p.accent)
            )
            Text(
                text = monthYear,
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.6.sp),
                color = p.inkMuted,
                fontWeight = FontWeight.SemiBold
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            weekDays.forEach { cell ->
                val dayInteraction = remember { MutableInteractionSource() }
                val dateDesc = remember(cell.date, cell.isToday) {
                    val formatted = cell.date.format(DateTimeFormatter.ofPattern("EEEE d MMMM"))
                    if (cell.isToday) "Today, $formatted" else formatted
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .minimalPressScale(dayInteraction, pressedScale = 0.93f)
                        .semantics {
                            contentDescription = dateDesc
                            selected = cell.isToday
                        }
                        .clickable(
                            interactionSource = dayInteraction,
                            indication = null,
                            onClick = { onSelectDay(cell) }
                        )
                        .padding(vertical = 2.dp)
                ) {
                    Text(
                        text = cell.weekdayLetter,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (cell.isToday) p.ink else p.inkMuted,
                        fontWeight = if (cell.isToday) FontWeight.Bold else FontWeight.Medium
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (cell.isToday) p.surfaceSelected else p.surface,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (cell.isToday) p.surfaceSelected else p.border
                        ),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = cell.dayOfMonth.toString(),
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = if (cell.isToday) p.onSurfaceSelected else p.ink,
                                fontWeight = if (cell.isToday) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SoundInstrumentSection(
    selectedStream: VolumeStreamTarget,
    soundSnapshot: MinimalSoundSnapshot,
    onSelectStream: (VolumeStreamTarget) -> Unit,
    onSetStreamVolume: (VolumeStreamTarget, Int) -> Unit,
    onAdjustStreamBy: (VolumeStreamTarget, Int) -> Unit,
    onSelectRingerMode: (MinimalRingerMode) -> Unit,
    onOpenPolicyAccess: () -> Unit
) {
    val p = MinimalTokens.palette
    val haptics = rememberBoringHaptics()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val stacked = maxWidth < 330.dp
            if (stacked) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    RingerModeSegmentColumn(
                        snapshot = soundSnapshot,
                        onSelectMode = {
                            haptics.tap()
                            onSelectRingerMode(it)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    VolumeDialPanel(
                        selectedStream = selectedStream,
                        snapshot = soundSnapshot,
                        onSelectStream = onSelectStream,
                        onSetStreamVolume = onSetStreamVolume,
                        onAdjustStreamBy = onAdjustStreamBy,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RingerModeSegmentColumn(
                        snapshot = soundSnapshot,
                        onSelectMode = {
                            haptics.tap()
                            onSelectRingerMode(it)
                        },
                        modifier = Modifier.width(106.dp)
                    )
                    VolumeDialPanel(
                        selectedStream = selectedStream,
                        snapshot = soundSnapshot,
                        onSelectStream = onSelectStream,
                        onSetStreamVolume = onSetStreamVolume,
                        onAdjustStreamBy = onAdjustStreamBy,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (!soundSnapshot.statusMessage.isNullOrBlank()) {
            MinimalPanel(cornerRadius = 18.dp, contentPadding = 12.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = soundSnapshot.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = p.ink,
                        modifier = Modifier.weight(1f)
                    )
                    if (soundSnapshot.requiresPolicyAccessForAction) {
                        Spacer(Modifier.width(8.dp))
                        MinimalPillButton(
                            label = "Policy Access",
                            accent = true,
                            onClick = onOpenPolicyAccess
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RingerModeSegmentColumn(
    snapshot: MinimalSoundSnapshot,
    onSelectMode: (MinimalRingerMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = MinimalTokens.palette
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = p.surface,
        border = BorderStroke(1.dp, p.border),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            MinimalRingerMode.entries.forEachIndexed { idx, mode ->
                val isSelected = snapshot.ringerMode == mode
                val vibrateMissing = mode == MinimalRingerMode.VIBRATE && !snapshot.hasVibrator
                val interaction = remember { MutableInteractionSource() }
                val bg by animateColorAsState(
                    targetValue = if (isSelected) p.surfaceSelected else p.surfaceElevated.copy(alpha = 0.55f),
                    animationSpec = tween(if (MinimalTokens.reducedMotion) 0 else 150),
                    label = "ringerSegBg"
                )
                val fg = when {
                    vibrateMissing -> p.inkMuted.copy(alpha = 0.48f)
                    isSelected -> p.onSurfaceSelected
                    else -> p.ink
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = bg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .minimalPressScale(interaction, pressedScale = 0.95f)
                        .clip(RoundedCornerShape(16.dp))
                        .semantics {
                            contentDescription = if (vibrateMissing) {
                                "${mode.label}, unavailable on this device"
                            } else {
                                mode.label
                            }
                        }
                        .selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            interactionSource = interaction,
                            indication = null,
                            onClick = { onSelectMode(mode) }
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = fg,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                        if (vibrateMissing) {
                            Text(
                                text = "Unavailable",
                                style = MaterialTheme.typography.labelSmall,
                                color = fg,
                                maxLines = 1
                            )
                        }
                    }
                }
                if (idx < MinimalRingerMode.entries.lastIndex && !isSelected) {
                    HorizontalDivider(
                        color = Color.Transparent,
                        thickness = 0.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun VolumeDialPanel(
    selectedStream: VolumeStreamTarget,
    snapshot: MinimalSoundSnapshot,
    onSelectStream: (VolumeStreamTarget) -> Unit,
    onSetStreamVolume: (VolumeStreamTarget, Int) -> Unit,
    onAdjustStreamBy: (VolumeStreamTarget, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = MinimalTokens.palette
    val haptics = rememberBoringHaptics()
    val minVol = snapshot.minVolume(selectedStream)
    val maxVol = snapshot.maxVolume(selectedStream)
    val currentVol = snapshot.currentVolume(selectedStream)
    val muted = snapshot.isMuted(selectedStream)
    val span = (maxVol - minVol).coerceAtLeast(1)
    val fraction = ((currentVol - minVol).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    val percent = (fraction * 100f).roundToInt()

    MinimalPanel(
        modifier = modifier,
        cornerRadius = 24.dp,
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MinimalSegmentedToggle(
                options = listOf(
                    VolumeStreamTarget.MEDIA to "Media",
                    VolumeStreamTarget.RING to "Ring"
                ),
                selected = selectedStream,
                onSelect = {
                    haptics.tap()
                    onSelectStream(it)
                },
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (muted) "Muted" else "$percent%",
                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                    color = if (muted) p.accent else p.ink,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$currentVol / $maxVol",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = p.inkMuted
                )
            }
        }

        var lastHapticStep by remember(selectedStream) { mutableIntStateOf(currentVol) }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .size(168.dp)
                    .aspectRatio(1f)
                    .semantics {
                        contentDescription = "${selectedStream.label} volume dial, $currentVol of $maxVol" +
                            if (muted) ", muted" else ""
                    }
                    .pointerInput(selectedStream, minVol, maxVol) {
                        fun levelFromOffset(pos: Offset): Int {
                            val cx = size.width * 0.5f
                            val cy = size.height * 0.5f
                            val rawDeg = Math.toDegrees(atan2((pos.y - cy).toDouble(), (pos.x - cx).toDouble())).toFloat()
                            val normalized = (rawDeg + 360f) % 360f
                            // Active sweep: 135 deg -> 405 deg (270 deg clockwise through top)
                            val shifted = when {
                                normalized >= 135f -> normalized - 135f
                                normalized <= 45f -> normalized + 225f
                                normalized in 45f..90f -> 270f
                                else -> 0f
                            }
                            val f = (shifted / 270f).coerceIn(0f, 1f)
                            return (minVol + (f * span).roundToInt()).coerceIn(minVol, maxVol)
                        }

                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            val initial = levelFromOffset(down.position)
                            if (initial != lastHapticStep) {
                                lastHapticStep = initial
                                haptics.tick()
                                onSetStreamVolume(selectedStream, initial)
                            }
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                change.consume()
                                val next = levelFromOffset(change.position)
                                if (next != lastHapticStep) {
                                    lastHapticStep = next
                                    haptics.tick()
                                    onSetStreamVolume(selectedStream, next)
                                }
                            }
                        }
                    }
            ) {
                val outerR = size.minDimension * 0.47f
                val discR = size.minDimension * 0.37f
                val tickCount = 27
                for (i in 0..tickCount) {
                    val t = i / tickCount.toFloat()
                    val deg = 135.0 + t * 270.0
                    val rad = deg * PI / 180.0
                    val cosA = cos(rad).toFloat()
                    val sinA = sin(rad).toFloat()
                    val innerTickR = outerR - 8.dp.toPx()
                    val start = Offset(center.x + cosA * innerTickR, center.y + sinA * innerTickR)
                    val end = Offset(center.x + cosA * outerR, center.y + sinA * outerR)
                    val tickActive = t <= fraction + 0.001f && !muted
                    drawLine(
                        color = if (tickActive) p.ink else p.border,
                        start = start,
                        end = end,
                        strokeWidth = if (tickActive) 2.2.dp.toPx() else 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                drawCircle(
                    color = p.surfaceElevated,
                    radius = discR,
                    center = center
                )
                drawCircle(
                    color = p.border,
                    radius = discR,
                    center = center,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                )

                val markerDeg = 135.0 + fraction * 270.0
                val markerRad = markerDeg * PI / 180.0
                val markerDist = discR * 0.68f
                val markerCenter = Offset(
                    x = center.x + cos(markerRad).toFloat() * markerDist,
                    y = center.y + sin(markerRad).toFloat() * markerDist
                )
                drawCircle(
                    color = if (muted) p.inkMuted else p.accent,
                    radius = 6.dp.toPx(),
                    center = markerCenter
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = p.surfaceElevated,
                border = BorderStroke(1.dp, p.border),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .semantics(mergeDescendants = true) {
                        contentDescription = "Decrease ${selectedStream.label} volume"
                    }
                    .clickable(enabled = currentVol > minVol) {
                        haptics.tick()
                        onAdjustStreamBy(selectedStream, -1)
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Remove,
                        contentDescription = null,
                        tint = if (currentVol > minVol) p.ink else p.inkMuted.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = if (muted) "${selectedStream.label} Muted" else "${selectedStream.label} Volume",
                style = MaterialTheme.typography.labelLarge,
                color = p.inkMuted
            )

            Surface(
                shape = CircleShape,
                color = p.surfaceElevated,
                border = BorderStroke(1.dp, p.border),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .semantics(mergeDescendants = true) {
                        contentDescription = "Increase ${selectedStream.label} volume"
                    }
                    .clickable(enabled = currentVol < maxVol) {
                        haptics.tick()
                        onAdjustStreamBy(selectedStream, +1)
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        tint = if (currentVol < maxVol) p.ink else p.inkMuted.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

private fun readDeviceBatteryPercent(context: Context): Int? = runCatching {
    val bm = context.getSystemService(BatteryManager::class.java) ?: return@runCatching null
    val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    if (pct in 0..100) pct else null
}.getOrNull()
