package com.susobhandash.boringlauncher.ui.minimal

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.core.model.MinimalCalendarHelper
import com.susobhandash.boringlauncher.core.model.MinimalPreferences
import com.susobhandash.boringlauncher.core.model.StopwatchState
import com.susobhandash.boringlauncher.data.apps.IconRenderConfig
import com.susobhandash.boringlauncher.data.apps.InstalledAppsRepository
import com.susobhandash.boringlauncher.data.db.AppOverrideEntity
import com.susobhandash.boringlauncher.system.MinimalSystemActions
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics
import kotlinx.coroutines.delay

@Composable
fun MinimalEssentialsScreen(
    minimalPrefs: MinimalPreferences,
    apps: List<InstalledApp>,
    appsByKey: Map<String, InstalledApp>,
    overrides: Map<String, AppOverrideEntity>,
    appsRepository: InstalledAppsRepository,
    isTorchOn: Boolean,
    torchAvailable: Boolean,
    bottomContentPadding: Dp,
    onSetEssentialsCapacity: (Int) -> Unit,
    onSetEssentialSlot: (Int, String?) -> Unit,
    onUpdateStopwatch: (StopwatchState) -> Unit,
    onToggleTorch: () -> Unit,
    onOpenSettings: () -> Unit,
    onLaunchCalculator: () -> Boolean,
    onSetCalculatorApp: (String?) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onOpenAppInfo: (InstalledApp) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val p = MinimalTokens.palette
    val haptics = rememberBoringHaptics()
    val bootCount = remember { MinimalSystemActions.currentBootCount(context) }

    var editMode by remember { mutableStateOf(false) }
    var pickingSlotIndex by remember { mutableStateOf<Int?>(null) }
    var slotActionIndex by remember { mutableStateOf<Int?>(null) }
    var showCalculatorPicker by remember { mutableStateOf(false) }

    // Reconcile reboot if stopwatch was running before device restart.
    LaunchedEffect(minimalPrefs.stopwatch, bootCount) {
        val reconciled = minimalPrefs.stopwatch.reconcileReboot(bootCount)
        if (reconciled != minimalPrefs.stopwatch) {
            onUpdateStopwatch(reconciled)
        }
    }

    var nowRealtimeMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(minimalPrefs.stopwatch.isRunning) {
        nowRealtimeMs = SystemClock.elapsedRealtime()
        while (minimalPrefs.stopwatch.isRunning) {
            delay(50L)
            nowRealtimeMs = SystemClock.elapsedRealtime()
        }
    }

    val elapsedMs = minimalPrefs.stopwatch.elapsedMs(nowRealtimeMs, bootCount)
    val slots = minimalPrefs.slotsForCapacity()
    val monochromeFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wideLayout = maxWidth >= 700.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = bottomContentPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = if (wideLayout) 980.dp else 540.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val essentialsBlock: @Composable () -> Unit = {
                    EssentialsGridSection(
                        capacity = minimalPrefs.normalizedCapacity(),
                        slots = slots,
                        editMode = editMode,
                        appsByKey = appsByKey,
                        overrides = overrides,
                        appsRepository = appsRepository,
                        monochromeFilter = monochromeFilter,
                        onToggleEditMode = { editMode = !editMode },
                        onSelectCapacity = onSetEssentialsCapacity,
                        onSlotTap = { idx, appKey, resolvedApp ->
                            haptics.tap()
                            when {
                                editMode || appKey.isBlank() -> pickingSlotIndex = idx
                                resolvedApp == null -> slotActionIndex = idx
                                else -> onLaunchApp(resolvedApp)
                            }
                        },
                        onSlotLongPress = { idx, appKey ->
                            haptics.longPress()
                            if (appKey.isBlank()) {
                                pickingSlotIndex = idx
                            } else {
                                slotActionIndex = idx
                            }
                        }
                    )
                }

                val stopwatchAndToolsBlock: @Composable () -> Unit = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        StopwatchInstrumentPanel(
                            stopwatch = minimalPrefs.stopwatch,
                            elapsedMs = elapsedMs,
                            onToggleRun = {
                                haptics.confirm()
                                val rt = SystemClock.elapsedRealtime()
                                onUpdateStopwatch(minimalPrefs.stopwatch.toggleRun(rt, bootCount))
                            },
                            onRecordLap = {
                                haptics.tick()
                                val rt = SystemClock.elapsedRealtime()
                                onUpdateStopwatch(minimalPrefs.stopwatch.recordLap(rt, bootCount))
                            },
                            onReset = {
                                haptics.tap()
                                onUpdateStopwatch(minimalPrefs.stopwatch.reset())
                            }
                        )

                        UtilityToolsRow(
                            isTorchOn = isTorchOn,
                            torchAvailable = torchAvailable,
                            onToggleTorch = {
                                haptics.confirm()
                                onToggleTorch()
                            },
                            onOpenSettings = {
                                haptics.tap()
                                onOpenSettings()
                            },
                            onOpenCalculator = {
                                haptics.tap()
                                if (!onLaunchCalculator()) {
                                    showCalculatorPicker = true
                                }
                            },
                            onLongPressCalculator = {
                                haptics.longPress()
                                showCalculatorPicker = true
                            }
                        )
                    }
                }

                if (wideLayout) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(modifier = Modifier.weight(1.05f)) { essentialsBlock() }
                        Box(modifier = Modifier.weight(0.95f)) { stopwatchAndToolsBlock() }
                    }
                } else {
                    essentialsBlock()
                    stopwatchAndToolsBlock()
                }
            }
        }
    }

    pickingSlotIndex?.let { targetIdx ->
        MinimalAppPickerDialog(
            title = "Select Essential App",
            subtitle = "Slot ${targetIdx + 1} of ${minimalPrefs.normalizedCapacity()}",
            apps = apps,
            overrides = overrides,
            appsRepository = appsRepository,
            onSelectApp = { chosen ->
                onSetEssentialSlot(targetIdx, chosen.appKey)
                pickingSlotIndex = null
            },
            onDismiss = { pickingSlotIndex = null }
        )
    }

    slotActionIndex?.let { idx ->
        val rawKey = slots.getOrElse(idx) { "" }
        val app = appsByKey[rawKey]
        val title = if (app != null) {
            overrides[app.appKey]?.customLabel ?: app.label
        } else {
            "Unavailable App"
        }
        Dialog(
            onDismissRequest = { slotActionIndex = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = p.surface,
                    border = BorderStroke(1.dp, p.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 380.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = p.ink,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (app == null) {
                                "This app was uninstalled or moved. Replace or remove it from Essentials."
                            } else {
                                "Manage Essentials slot ${idx + 1}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = p.inkMuted
                        )
                        MinimalPillButton(
                            label = "Replace App",
                            strong = true,
                            onClick = {
                                slotActionIndex = null
                                pickingSlotIndex = idx
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (app != null) {
                            MinimalPillButton(
                                label = "App Info",
                                onClick = {
                                    slotActionIndex = null
                                    onOpenAppInfo(app)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        MinimalPillButton(
                            label = "Remove from Slot",
                            destructive = true,
                            onClick = {
                                onSetEssentialSlot(idx, null)
                                slotActionIndex = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        MinimalPillButton(
                            label = "Cancel",
                            onClick = { slotActionIndex = null },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    if (showCalculatorPicker) {
        MinimalAppPickerDialog(
            title = "Choose Calculator App",
            subtitle = "Pick the app launched by the Calculator shortcut.",
            apps = apps,
            overrides = overrides,
            appsRepository = appsRepository,
            onSelectApp = { chosen ->
                onSetCalculatorApp(chosen.appKey)
                showCalculatorPicker = false
                onLaunchApp(chosen)
            },
            onDismiss = { showCalculatorPicker = false }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EssentialsGridSection(
    capacity: Int,
    slots: List<String>,
    editMode: Boolean,
    appsByKey: Map<String, InstalledApp>,
    overrides: Map<String, AppOverrideEntity>,
    appsRepository: InstalledAppsRepository,
    monochromeFilter: ColorFilter,
    onToggleEditMode: () -> Unit,
    onSelectCapacity: (Int) -> Unit,
    onSlotTap: (Int, String, InstalledApp?) -> Unit,
    onSlotLongPress: (Int, String) -> Unit
) {
    val p = MinimalTokens.palette
    val cols = 3
    val rows = if (capacity == 9) 3 else 2

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Essentials",
                style = MaterialTheme.typography.titleMedium,
                color = p.ink,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MinimalSegmentedToggle(
                    options = listOf(6 to "6", 9 to "9"),
                    selected = capacity,
                    onSelect = onSelectCapacity,
                    modifier = Modifier.width(104.dp)
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (editMode) p.surfaceSelected else p.surface,
                    border = BorderStroke(1.dp, if (editMode) p.surfaceSelected else p.border),
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onToggleEditMode)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = if (editMode) "Done editing essentials" else "Edit essentials",
                            tint = if (editMode) p.onSurfaceSelected else p.ink,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (editMode) "Done" else "Edit",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (editMode) p.onSurfaceSelected else p.ink,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (r in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (c in 0 until cols) {
                        val idx = r * cols + c
                        val appKey = slots.getOrElse(idx) { "" }
                        val resolvedApp = if (appKey.isNotBlank()) appsByKey[appKey] else null
                        val isMissing = appKey.isNotBlank() && resolvedApp == null
                        val label = when {
                            resolvedApp != null -> overrides[resolvedApp.appKey]?.customLabel ?: resolvedApp.label
                            isMissing -> "Unavailable"
                            else -> "Add"
                        }
                        val iconBitmap by produceState<ImageBitmap?>(
                            initialValue = null,
                            key1 = resolvedApp?.appKey
                        ) {
                            value = resolvedApp?.let { appsRepository.getAppIcon(it.appKey, IconRenderConfig()) }
                        }

                        val interaction = remember { MutableInteractionSource() }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = p.surface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (editMode) p.accent.copy(alpha = 0.55f) else p.border
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = if (capacity == 9) 70.dp else 78.dp)
                                .minimalPressScale(interaction)
                                .clip(RoundedCornerShape(18.dp))
                                .combinedClickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    onClick = { onSlotTap(idx, appKey, resolvedApp) },
                                    onLongClick = { onSlotLongPress(idx, appKey) }
                                )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                                horizontalAlignment = Alignment.Start
                            ) {
                                if (resolvedApp != null) {
                                    if (iconBitmap != null) {
                                        Image(
                                            bitmap = iconBitmap!!,
                                            contentDescription = null,
                                            colorFilter = monochromeFilter,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(p.surfaceElevated)
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = null,
                                        tint = if (isMissing) p.danger else p.inkMuted,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }

                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = when {
                                        isMissing -> p.danger
                                        resolvedApp != null -> p.ink
                                        else -> p.inkMuted
                                    },
                                    fontWeight = if (resolvedApp != null) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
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
private fun StopwatchInstrumentPanel(
    stopwatch: StopwatchState,
    elapsedMs: Long,
    onToggleRun: () -> Unit,
    onRecordLap: () -> Unit,
    onReset: () -> Unit
) {
    val p = MinimalTokens.palette
    val (mainText, subText) = MinimalCalendarHelper.formatStopwatch(elapsedMs)
    val activeTicks = ((elapsedMs % 60_000L) / 2_500L).toInt().coerceIn(0, 24)

    MinimalPanel(cornerRadius = 24.dp, contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "STOPWATCH",
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.4.sp),
                color = p.inkMuted,
                fontWeight = FontWeight.SemiBold
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (stopwatch.isRunning) p.accent.copy(alpha = 0.16f) else p.surfaceElevated
            ) {
                Text(
                    text = when {
                        stopwatch.isRunning -> "RUNNING"
                        elapsedMs > 0L -> "PAUSED"
                        else -> "READY"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (stopwatch.isRunning) p.accent else p.inkMuted,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics {
                    contentDescription = "Stopwatch $mainText$subText"
                }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.Center
        ) {
            MinimalSegmentedReadout(
                text = mainText,
                color = if (stopwatch.isRunning || elapsedMs > 0L) p.accent else p.ink,
                ghostColor = p.surfaceElevated,
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = subText,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                color = p.inkMuted,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        // Dotted rhythm meter inspired by reference 04
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            repeat(24) { idx ->
                val lit = (stopwatch.isRunning || elapsedMs > 0L) && idx <= activeTicks
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (lit) p.accent else p.surfaceElevated)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MinimalPillButton(
                label = when {
                    stopwatch.isRunning -> "Pause"
                    elapsedMs > 0L -> "Resume"
                    else -> "Start"
                },
                accent = !stopwatch.isRunning,
                strong = stopwatch.isRunning,
                onClick = onToggleRun,
                modifier = Modifier.weight(1.3f)
            )
            MinimalPillButton(
                label = "Lap",
                enabled = stopwatch.isRunning || elapsedMs > 0L,
                onClick = onRecordLap,
                modifier = Modifier.weight(0.9f)
            )
            MinimalPillButton(
                label = "Reset",
                enabled = elapsedMs > 0L || stopwatch.lapsMs.isNotEmpty() || stopwatch.isRunning,
                onClick = onReset,
                modifier = Modifier.weight(0.9f)
            )
        }

        AnimatedVisibility(visible = stopwatch.lapsMs.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HorizontalDivider(color = p.border, thickness = 1.dp)
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(stopwatch.lapsMs) { idx, lapElapsed ->
                        val lapNum = stopwatch.lapsMs.size - idx
                        val prevElapsed = stopwatch.lapsMs.getOrElse(idx + 1) { 0L }
                        val delta = (lapElapsed - prevElapsed).coerceAtLeast(0L)
                        val (lapMain, lapSub) = MinimalCalendarHelper.formatStopwatch(lapElapsed)
                        val (deltaMain, deltaSub) = MinimalCalendarHelper.formatStopwatch(delta)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Lap $lapNum",
                                style = MaterialTheme.typography.labelMedium,
                                color = p.inkMuted
                            )
                            Text(
                                text = "+$deltaMain$deltaSub   ·   $lapMain$lapSub",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = p.ink,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UtilityToolsRow(
    isTorchOn: Boolean,
    torchAvailable: Boolean,
    onToggleTorch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCalculator: () -> Unit,
    onLongPressCalculator: () -> Unit
) {
    val p = MinimalTokens.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        UtilityToolButton(
            icon = if (isTorchOn) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff,
            label = when {
                !torchAvailable -> "No Flash"
                isTorchOn -> "Torch On"
                else -> "Torch"
            },
            active = isTorchOn,
            enabled = torchAvailable,
            onClick = onToggleTorch,
            modifier = Modifier.weight(1f)
        )
        UtilityToolButton(
            icon = Icons.Outlined.Settings,
            label = "Settings",
            active = false,
            enabled = true,
            onClick = onOpenSettings,
            modifier = Modifier.weight(1f)
        )
        UtilityToolButton(
            icon = Icons.Outlined.Calculate,
            label = "Calculator",
            active = false,
            enabled = true,
            onClick = onOpenCalculator,
            modifier = Modifier.weight(1f),
            onLongClick = onLongPressCalculator
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UtilityToolButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null
) {
    val p = MinimalTokens.palette
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(18.dp)
    val bg = when {
        !enabled -> p.surface.copy(alpha = 0.6f)
        active -> p.accent
        else -> p.surface
    }
    val fg = when {
        !enabled -> p.inkMuted.copy(alpha = 0.5f)
        active -> p.onAccent
        else -> p.ink
    }
    Surface(
        shape = shape,
        color = bg,
        border = BorderStroke(1.dp, if (active) p.accent else p.border),
        modifier = modifier
            .heightIn(min = 56.dp)
            .minimalPressScale(interaction)
            .clip(shape)
            .combinedClickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
