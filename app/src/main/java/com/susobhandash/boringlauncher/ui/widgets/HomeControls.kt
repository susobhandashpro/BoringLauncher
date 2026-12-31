package com.susobhandash.boringlauncher.ui.widgets

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.susobhandash.boringlauncher.core.model.MinimalRingerMode
import com.susobhandash.boringlauncher.core.model.VolumeStreamTarget
import com.susobhandash.boringlauncher.data.db.BuiltinWidgetType
import com.susobhandash.boringlauncher.system.MinimalSoundController
import com.susobhandash.boringlauncher.ui.minimal.MinimalTokens
import com.susobhandash.boringlauncher.ui.minimal.VolumeDialPanel
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics
import org.json.JSONObject

internal enum class Control(val label: String, val icon: ImageVector, val intent: String? = null) {
    TORCH("Torch", Icons.Outlined.FlashlightOn),
    LOCK("Lock", Icons.Outlined.Lock),
    FOCUS("Minimal", Icons.Outlined.CenterFocusStrong),
    WALLPAPER("Wallpaper", Icons.Outlined.Wallpaper),
    RING("Ring", Icons.Outlined.Notifications),
    VIBRATE("Vibrate", Icons.Outlined.Vibration),
    SILENT("Silent", Icons.Outlined.NotificationsOff),
    VOLUME("Volume", Icons.AutoMirrored.Outlined.VolumeUp, Settings.Panel.ACTION_VOLUME),
    INTERNET("Internet", Icons.Outlined.Language, Settings.Panel.ACTION_INTERNET_CONNECTIVITY),
    WIFI("Wi-Fi", Icons.Outlined.Wifi, Settings.Panel.ACTION_WIFI),
    BLUETOOTH("Bluetooth", Icons.Outlined.Bluetooth, Settings.ACTION_BLUETOOTH_SETTINGS),
    AIRPLANE("Airplane", Icons.Outlined.AirplanemodeActive, Settings.ACTION_AIRPLANE_MODE_SETTINGS),
    NFC("NFC", Icons.Outlined.Nfc, Settings.ACTION_NFC_SETTINGS),
    DISPLAY("Display", Icons.Outlined.Brightness6, Settings.ACTION_DISPLAY_SETTINGS),
    BATTERY("Battery", Icons.Outlined.BatterySaver, Settings.ACTION_BATTERY_SAVER_SETTINGS),
    SOUND("Sound", Icons.Outlined.MusicNote, Settings.ACTION_SOUND_SETTINGS),
    APPS("Apps", Icons.Outlined.Apps, Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS),
    ACCESS("Access", Icons.Outlined.Accessibility, Settings.ACTION_ACCESSIBILITY_SETTINGS),
    SETTINGS("Settings", Icons.Outlined.Settings, Settings.ACTION_SETTINGS);

    val mode get() = when (this) {
        RING -> MinimalRingerMode.RING
        VIBRATE -> MinimalRingerMode.VIBRATE
        SILENT -> MinimalRingerMode.SILENT
        else -> null
    }
}

// Coordinates stay fixed across width changes. Out-of-bounds assignments remain in the payload.
internal data class Cell(val row: Int, val col: Int) {
    val key get() = "$row,$col"
}

internal fun Map<Cell, Control>.swapCells(from: Cell, to: Cell): Map<Cell, Control> =
    toMutableMap().apply {
        val a = remove(from)
        val b = remove(to)
        if (a != null) put(to, a)
        if (b != null) put(from, b)
    }

private fun readGrid(raw: String?): Map<Cell, Control> {
    val slots = runCatching { JSONObject(raw.orEmpty()).getJSONObject("slots") }.getOrNull()
        ?: return emptyMap()
    return buildMap {
        for (key in slots.keys()) {
            val row = key.substringBefore(',').toIntOrNull() ?: continue
            val col = key.substringAfter(',').toIntOrNull() ?: continue
            val action = Control.entries.find { it.name == slots.optString(key) } ?: continue
            put(Cell(row, col), action)
        }
    }
}

@Composable
internal fun GridEditor(
    columns: Int, rows: Int, raw: String?, onSave: (String) -> Unit, onDismiss: () -> Unit
) {
    var slots by remember(raw) { mutableStateOf(readGrid(raw)) }
    var editing by remember { mutableStateOf<Cell?>(null) }
    var dragging by remember { mutableStateOf<Cell?>(null) }
    var hover by remember { mutableStateOf<Cell?>(null) }
    val bounds = remember { mutableMapOf<Cell, Rect>() }
    val selected = editing
    AlertDialog(
        onDismissRequest = { if (selected != null) editing = null else onDismiss() },
        title = { Text(if (selected == null) "Control Grid" else "Choose a control") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (selected == null) {
                    Text("Tap a slot to assign it. Hold and drag to swap.", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(12.dp))
                    Column(Modifier.horizontalScroll(rememberScrollState())) {
                        repeat(rows) { row ->
                            Row {
                                repeat(columns) { col ->
                                    val cell = Cell(row, col)
                                    val item = slots[cell]
                                    val highlight = cell == hover || cell == dragging
                                    Box(
                                        Modifier.size(56.dp).padding(2.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (highlight) MaterialTheme.colorScheme.primaryContainer
                                                else MaterialTheme.colorScheme.surfaceContainerHighest)
                                            .onGloballyPositioned { bounds[cell] = it.boundsInRoot() }
                                            .pointerInput(cell) {
                                                var point = Offset.Zero
                                                detectDragGesturesAfterLongPress(
                                                    onDragStart = {
                                                        dragging = cell
                                                        point = (bounds[cell]?.topLeft ?: Offset.Zero) + it
                                                    },
                                                    onDrag = { change, delta ->
                                                        change.consume()
                                                        point += delta
                                                        hover = bounds.entries.find { point in it.value }?.key
                                                    },
                                                    onDragEnd = {
                                                        hover?.let { slots = slots.swapCells(cell, it) }
                                                        dragging = null
                                                        hover = null
                                                    },
                                                    onDragCancel = { dragging = null; hover = null }
                                                )
                                            }.clickable { editing = cell },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(item?.icon ?: Icons.Outlined.Add,
                                            "${row + 1}, ${col + 1}: ${item?.label ?: "Add"}")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    TextButton(onClick = { slots = slots - selected; editing = null }) { Text("Clear slot") }
                    Control.entries.forEach { action ->
                        if (action == Control.TORCH || action == Control.VOLUME) {
                            Text(if (action.intent == null) "Direct actions" else "Android panels and settings",
                                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        Row(Modifier.fillMaxWidth().clickable {
                            slots = slots + (selected to action)
                            editing = null
                        }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(action.icon, null)
                            Spacer(Modifier.width(12.dp))
                            Text(action.label, Modifier.weight(1f))
                            if (slots[selected] == action) Icon(Icons.Outlined.Check, "Selected")
                            else if (action.intent != null) Icon(Icons.AutoMirrored.Outlined.OpenInNew, "Opens settings", Modifier.size(16.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (selected == null) TextButton(onClick = {
                val config = runCatching { JSONObject(raw.orEmpty()) }.getOrElse { JSONObject() }
                val data = JSONObject()
                slots.forEach { (cell, action) -> data.put(cell.key, action.name) }
                onSave(config.put("slots", data).toString())
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = { if (selected == null) onDismiss() else editing = null }) {
                Text(if (selected == null) "Cancel" else "Back")
            }
        }
    )
}

@Composable
internal fun HomeControls(
    type: BuiltinWidgetType, raw: String?, columns: Int, rows: Int,
    moving: Boolean, moveSource: Boolean, transparent: Boolean,
    torchOn: Boolean, torchAvailable: Boolean,
    onTorch: () -> Unit, onLock: () -> Unit, onFocus: () -> Unit, onWallpaper: () -> Unit
) {
    val context = LocalContext.current
    val haptics = rememberBoringHaptics()
    val slots = remember(raw) { readGrid(raw) }
    val sound = remember(context) { MinimalSoundController(context.applicationContext) }
    val snapshot by sound.snapshot.collectAsState()
    if (type != BuiltinWidgetType.CONTROL_GRID || slots.values.any { it.mode != null }) {
        DisposableEffect(sound) {
            sound.startObserving()
            onDispose { sound.stopObserving() }
        }
        LaunchedEffect(snapshot.statusMessage) {
            snapshot.statusMessage?.let {
                Toast.makeText(context, it, Toast.LENGTH_LONG).show()
                sound.refresh()
            }
        }
    }
    fun execute(control: Control) {
        if (moving) return
        haptics.tap()
        when (control) {
            Control.TORCH -> onTorch()
            Control.LOCK -> onLock()
            Control.FOCUS -> onFocus()
            Control.WALLPAPER -> onWallpaper()
            Control.RING, Control.SILENT, Control.VIBRATE -> sound.setRingerMode(requireNotNull(control.mode))
            else -> runCatching {
                context.startActivity(Intent(control.intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.onFailure {
                Toast.makeText(context, "This setting is unavailable on this device.", Toast.LENGTH_SHORT).show()
            }
        }
    }
    val ringer = type == BuiltinWidgetType.RINGER
    ThemeWidgetSurface(transparent, moveSource, Modifier.fillMaxSize(),
        shape = RoundedCornerShape(if (ringer) 32.dp else 24.dp)) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (type == BuiltinWidgetType.VOLUME_DIAL) {
                var stream by rememberSaveable { mutableStateOf(VolumeStreamTarget.MEDIA) }
                val (ink, muted) = resolveWidgetOverlayInk(BoringThemeTokens.surfaces, transparent)
                val compact = maxWidth < 124.dp || maxHeight < 120.dp
                Column(Modifier.fillMaxSize().padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth().height(if (compact) 26.dp else 36.dp)
                        .clip(RoundedCornerShape(50)).background(ink.copy(alpha = 0.08f))) {
                        VolumeStreamTarget.entries.forEach { target ->
                            val selected = stream == target
                            val fg = if (selected) MaterialTheme.colorScheme.onPrimary else ink
                            Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(50))
                                .background(if (selected) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent)
                                .clickable(enabled = !moving) { haptics.tap(); stream = target },
                                contentAlignment = Alignment.Center) {
                                if (compact) Icon(if (target == VolumeStreamTarget.MEDIA) Icons.Outlined.MusicNote
                                    else Icons.Outlined.Notifications, target.label, Modifier.size(16.dp), tint = fg)
                                else Text(target.label, style = MaterialTheme.typography.labelMedium, color = fg)
                            }
                        }
                    }
                    VolumeDialPanel(
                        stream, snapshot,
                        { target, level -> if (!moving) sound.setStreamVolume(target, level) },
                        { target, delta -> if (!moving) sound.adjustStreamBy(target, delta) },
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        p = MinimalTokens.palette.copy(
                            isDark = false, surface = ink.copy(alpha = 0.09f), ink = ink,
                            border = ink.copy(alpha = 0.22f), inkMuted = muted, accent = MaterialTheme.colorScheme.primary
                        ),
                        requireDrag = true
                    )
                }
            } else {
                val modes = listOf(Control.RING, Control.VIBRATE, Control.SILENT)
                val width = if (ringer) (if (maxWidth >= maxHeight) 3 else 1) else columns
                val height = if (ringer) 3 / width else rows
                val labels = maxWidth / width >= 60.dp && maxHeight / height >= 62.dp
                if (!ringer && slots.keys.none { it.row in 0 until rows && it.col in 0 until columns }) {
                    val ink = resolveWidgetOverlayInk(BoringThemeTokens.surfaces, transparent).first
                    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.GridView, "Hold to customize controls", tint = ink)
                        if (this@BoxWithConstraints.maxWidth >= 132.dp) Text("Hold to customize", style = MaterialTheme.typography.labelMedium, color = ink)
                    }
                }
                val innerPad = 3.dp
                val outerCorner = if (ringer) 29.dp else 21.dp
                val innerCorner = 10.dp
                Column(Modifier.fillMaxSize().padding(innerPad)) {
                    repeat(height) { row ->
                        Row(Modifier.weight(1f).fillMaxWidth()) {
                            repeat(width) { col ->
                                val control = if (ringer) modes[row * width + col] else slots[Cell(row, col)]
                                val tile = Modifier.weight(1f).fillMaxHeight()
                                val tileShape = RoundedCornerShape(
                                    topStart = if (row == 0 && col == 0) outerCorner else innerCorner,
                                    topEnd = if (row == 0 && col == width - 1) outerCorner else innerCorner,
                                    bottomStart = if (row == height - 1 && col == 0) outerCorner else innerCorner,
                                    bottomEnd = if (row == height - 1 && col == width - 1) outerCorner else innerCorner
                                )
                                if (control == null) Spacer(tile)
                                else QuickActionTile(
                                    icon = control.icon, label = control.label,
                                    active = (control == Control.TORCH && torchOn) || control.mode == snapshot.ringerMode,
                                    activeColor = MaterialTheme.colorScheme.primary,
                                    enabled = !moving && (control != Control.TORCH || torchAvailable),
                                    showLabel = labels, transparentSurface = transparent,
                                    shapeOverride = tileShape,
                                    solidActiveFill = ringer,
                                    onClick = { execute(control) }, modifier = tile
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
