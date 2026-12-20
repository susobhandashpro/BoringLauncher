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
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.outlined.BatteryStd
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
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
        val compactHeight = maxHeight < 680.dp
        val topPadding = if (compactHeight) 12.dp else 28.dp
        val minVerticalSpace = (maxHeight - bottomContentPadding - topPadding).coerceAtLeast(0.dp)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = topPadding, bottom = bottomContentPadding),
            horizontalAlignment = Alignment.CenterHorizontally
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
                    dialSizeDp = if (compactHeight) 196.dp else 232.dp,
                    onSelectStream = onSelectStream,
                    onSetStreamVolume = onSetStreamVolume,
                    onAdjustStreamBy = onAdjustStreamBy,
                    onSelectRingerMode = onSelectRingerMode,
                    onOpenPolicyAccess = onOpenPolicyAccess
                )
            }

            if (wideLayout) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 980.dp)
                        .heightIn(min = minVerticalSpace),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) { clockBlock() }
                        Box(modifier = Modifier.weight(1f)) { soundBlock() }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 540.dp)
                ) {
                    PortraitClockSoundLayout(
                        minTotalHeight = minVerticalSpace,
                        minGap = 28.dp,
                        header = clockBlock,
                        soundSection = soundBlock
                    )
                }
            }
        }
    }
}

@Composable
private fun PortraitClockSoundLayout(
    minTotalHeight: Dp,
    minGap: Dp,
    header: @Composable () -> Unit,
    soundSection: @Composable () -> Unit
) {
    Layout(
        content = {
            Box(contentAlignment = Alignment.TopCenter) { header() }
            Box(contentAlignment = Alignment.Center) { soundSection() }
        },
        modifier = Modifier.fillMaxWidth()
    ) { measurables, constraints ->
        val loose = constraints.copy(minHeight = 0)
        val headerPlaceable = measurables[0].measure(loose)
        val soundPlaceable = measurables[1].measure(loose)
        val minGapPx = minGap.roundToPx()
        val minTotalPx = minTotalHeight.roundToPx()
        val totalHeight = maxOf(
            minTotalPx,
            headerPlaceable.height + minGapPx + soundPlaceable.height
        )
        val bottomRegion = (totalHeight - headerPlaceable.height).coerceAtLeast(0)
        val soundOffsetInBottom = ((bottomRegion - soundPlaceable.height) / 2).coerceAtLeast(minGapPx)
        val soundY = headerPlaceable.height + soundOffsetInBottom

        layout(constraints.maxWidth, totalHeight) {
            headerPlaceable.placeRelative(
                x = ((constraints.maxWidth - headerPlaceable.width) / 2).coerceAtLeast(0),
                y = 0
            )
            soundPlaceable.placeRelative(
                x = ((constraints.maxWidth - soundPlaceable.width) / 2).coerceAtLeast(0),
                y = soundY
            )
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

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth(0.66f)
                    .widthIn(min = 240.dp, max = 286.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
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
                        verticalArrangement = Arrangement.spacedBy(5.dp),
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
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (cell.isToday) p.ink else p.inkMuted,
                            fontWeight = if (cell.isToday) FontWeight.Bold else FontWeight.Medium
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (cell.isToday) p.surfaceSelected else p.surfaceElevated,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (cell.isToday) p.surfaceSelected else p.border.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = cell.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 12.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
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
}

@Composable
private fun SoundInstrumentSection(
    selectedStream: VolumeStreamTarget,
    soundSnapshot: MinimalSoundSnapshot,
    dialSizeDp: androidx.compose.ui.unit.Dp,
    onSelectStream: (VolumeStreamTarget) -> Unit,
    onSetStreamVolume: (VolumeStreamTarget, Int) -> Unit,
    onAdjustStreamBy: (VolumeStreamTarget, Int) -> Unit,
    onSelectRingerMode: (MinimalRingerMode) -> Unit,
    onOpenPolicyAccess: () -> Unit
) {
    val p = MinimalTokens.palette
    val haptics = rememberBoringHaptics()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val stacked = maxWidth < 310.dp
            if (stacked) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RingerModeSegmentColumn(
                        snapshot = soundSnapshot,
                        onSelectMode = {
                            haptics.segmentTick()
                            onSelectRingerMode(it)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                    )
                    MinimalSegmentedToggle(
                        options = listOf(
                            VolumeStreamTarget.MEDIA to "Media",
                            VolumeStreamTarget.RING to "Ring"
                        ),
                        selected = selectedStream,
                        onSelect = {
                            haptics.segmentTick()
                            onSelectStream(it)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    VolumeDialPanel(
                        selectedStream = selectedStream,
                        snapshot = soundSnapshot,
                        onSetStreamVolume = onSetStreamVolume,
                        onAdjustStreamBy = onAdjustStreamBy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(dialSizeDp)
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    RingerModeSegmentColumn(
                        snapshot = soundSnapshot,
                        onSelectMode = {
                            haptics.segmentTick()
                            onSelectRingerMode(it)
                        },
                        modifier = Modifier
                            .width(104.dp)
                            .height(dialSizeDp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        MinimalSegmentedToggle(
                            options = listOf(
                                VolumeStreamTarget.MEDIA to "Media",
                                VolumeStreamTarget.RING to "Ring"
                            ),
                            selected = selectedStream,
                            onSelect = {
                                haptics.segmentTick()
                                onSelectStream(it)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        VolumeDialPanel(
                            selectedStream = selectedStream,
                            snapshot = soundSnapshot,
                            onSetStreamVolume = onSetStreamVolume,
                            onAdjustStreamBy = onAdjustStreamBy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(dialSizeDp)
                        )
                    }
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
                            onClick = {
                                haptics.tap()
                                onOpenPolicyAccess()
                            }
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
    val options = remember(snapshot.hasVibrator) {
        MinimalRingerMode.entries.map { mode ->
            val vibrateMissing = mode == MinimalRingerMode.VIBRATE && !snapshot.hasVibrator
            MinimalSegmentOption(
                value = mode,
                label = mode.label,
                subLabel = if (vibrateMissing) "Unavailable" else null
            )
        }
    }
    MinimalVerticalSegmentedToggle(
        options = options,
        selected = snapshot.ringerMode,
        onSelect = onSelectMode,
        modifier = modifier
    )
}

@Composable
internal fun VolumeDialPanel(
    selectedStream: VolumeStreamTarget,
    snapshot: MinimalSoundSnapshot,
    onSetStreamVolume: (VolumeStreamTarget, Int) -> Unit,
    onAdjustStreamBy: (VolumeStreamTarget, Int) -> Unit,
    modifier: Modifier = Modifier,
    p: MinimalPalette = MinimalTokens.palette,
    requireDrag: Boolean = false
) {
    val haptics = rememberBoringHaptics()
    val minVol = snapshot.minVolume(selectedStream)
    val maxVol = snapshot.maxVolume(selectedStream)
    val currentVol = snapshot.currentVolume(selectedStream)
    val muted = snapshot.isMuted(selectedStream)
    val span = (maxVol - minVol).coerceAtLeast(1)
    val fraction = ((currentVol - minVol).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    val percent = (fraction * 100f).roundToInt()

    var lastHapticStep by remember(selectedStream) { mutableIntStateOf(currentVol) }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .aspectRatio(1f),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .semantics {
                        contentDescription = "${selectedStream.label} volume dial, $currentVol of $maxVol" +
                            if (muted) ", muted" else ", $percent percent"
                        customActions = listOf(
                            CustomAccessibilityAction("Increase ${selectedStream.label} volume") {
                                onAdjustStreamBy(selectedStream, +1)
                                true
                            },
                            CustomAccessibilityAction("Decrease ${selectedStream.label} volume") {
                                onAdjustStreamBy(selectedStream, -1)
                                true
                            }
                        )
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
                            val start = if (requireDrag) {
                                // Home owns stationary holds for moving or configuring the widget.
                                awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                                    ?: return@awaitEachGesture
                            } else down
                            val initial = levelFromOffset(start.position)
                            if (initial != lastHapticStep) {
                                lastHapticStep = initial
                                if (initial == minVol || initial == maxVol) {
                                    haptics.confirm()
                                } else {
                                    haptics.segmentTick()
                                }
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
                                    if (next == minVol || next == maxVol) {
                                        haptics.confirm()
                                    } else {
                                        haptics.segmentTick()
                                    }
                                    onSetStreamVolume(selectedStream, next)
                                }
                            }
                        }
                    }
            ) {
                val outerR = size.minDimension * 0.48f
                val discR = size.minDimension * 0.38f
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
                        strokeWidth = if (tickActive) 2.dp.toPx() else 1.3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                drawCircle(
                    color = if (p.isDark) p.surfaceElevated else p.surface,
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

            // Subtle visible volume readout tucked into the open bottom arc gap
            Text(
                text = if (muted) "Muted" else "$percent%",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFeatureSettings = "tnum",
                    fontSize = 11.sp
                ),
                color = if (muted) p.accent else p.inkMuted,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
            )
        }
    }
}

private fun readDeviceBatteryPercent(context: Context): Int? = runCatching {
    val bm = context.getSystemService(BatteryManager::class.java) ?: return@runCatching null
    val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    if (pct in 0..100) pct else null
}.getOrNull()
