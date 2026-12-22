package com.susobhandash.boringlauncher.ui.settings

import android.app.StatusBarManager
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.core.model.ScreenLockPlanner
import com.susobhandash.boringlauncher.data.notifications.ShelfNotificationTracker
import com.susobhandash.boringlauncher.system.CameraPillTileService
import com.susobhandash.boringlauncher.system.LauncherSystemActions
import com.susobhandash.boringlauncher.ui.theme.ThemedActionPill
import com.susobhandash.boringlauncher.ui.theme.ThemedLauncherDialog
import com.susobhandash.utilities.capsule.CapsuleRuntime
import com.susobhandash.utilities.capsule.PillExpandedStyle
import com.susobhandash.utilities.usage.UsageHistory
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun UtilitySettings(
    onAddWidget: () -> Unit = {},
    installedApps: List<InstalledApp> = emptyList(),
    autoPauseEnabled: Boolean = true,
    autoPausePackages: Set<String> = emptySet(),
    onSetAutoPauseEnabled: (Boolean) -> Unit = {},
    onSetAutoPausePackages: (Set<String>) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val history = remember { UsageHistory(context.applicationContext) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var revision by remember { mutableIntStateOf(0) }
    var collect by remember { mutableStateOf(history.enabled) }
    var pill by remember { mutableStateOf(CapsuleRuntime.enabled(context)) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    var showAutoPausePicker by remember { mutableStateOf(false) }
    var financeReadiness by remember { mutableStateOf(LauncherSystemActions.inspectFinanceReadiness(context)) }
    val prefs = remember { CapsuleRuntime.prefs(context) }
    val hostRevision by CapsuleRuntime.hostRevision.collectAsState()
    var hasWriteSecure by remember { mutableStateOf(LauncherSystemActions.hasWriteSecureSettings(context)) }
    var systemAccessibilityOn by remember { mutableStateOf(LauncherSystemActions.isAccessibilityEnabled(context)) }
    val accessReady = remember(hostRevision, systemAccessibilityOn) {
        CapsuleRuntime.hasAccessibilityHost() || systemAccessibilityOn
    }
    var cameraInteraction by remember { mutableStateOf(prefs.getBoolean("accessibility_overlay", false)) }
    var offsetX by remember { mutableIntStateOf(CapsuleRuntime.offsetXdp(context)) }
    var offsetY by remember { mutableIntStateOf(CapsuleRuntime.offsetYdp(context)) }
    var widthPct by remember { mutableIntStateOf(CapsuleRuntime.widthPercent(context)) }
    var expandedStyle by remember { mutableStateOf(CapsuleRuntime.expandedStyle(context)) }
    var showActivityRing by remember { mutableStateOf(CapsuleRuntime.showActivityRing(context)) }
    var privacy by remember { mutableStateOf(prefs.getBoolean("private", false)) }
    var notifications by remember { mutableStateOf(prefs.getBoolean("notifications", true)) }
    var blocked by remember { mutableStateOf(prefs.getStringSet("blocked", emptySet()).orEmpty().toSet()) }
    val notices by CapsuleRuntime.notices.collectAsState()
    val policy by CapsuleRuntime.policy.collectAsState()

    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                revision++
                pill = CapsuleRuntime.enabled(context)
                hasWriteSecure = LauncherSystemActions.hasWriteSecureSettings(context)
                systemAccessibilityOn = LauncherSystemActions.isAccessibilityEnabled(context)
                cameraInteraction = prefs.getBoolean("accessibility_overlay", false)
                expandedStyle = CapsuleRuntime.expandedStyle(context)
                showActivityRing = CapsuleRuntime.showActivityRing(context)
                financeReadiness = LauncherSystemActions.inspectFinanceReadiness(context)
                CapsuleRuntime.start(context)
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(revision, collect) {
        busy = true
        try {
            message = history.collect()
        } catch (_: Exception) {
            message = "History is temporarily unavailable. Try Refresh."
        } finally {
            busy = false
        }
    }

    fun open(action: String) {
        runCatching {
            context.startActivity(
                Intent(action).apply {
                    if (action == Settings.ACTION_MANAGE_OVERLAY_PERMISSION) {
                        data = Uri.parse("package:${context.packageName}")
                    }
                }
            )
        }
    }

    @Composable
    fun Toggle(title: String, description: String, value: Boolean, onChange: (Boolean) -> Unit) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(value, onChange)
        }
    }

    Text("Personal usage", style = MaterialTheme.typography.titleLarge)
    Text("On-device history · personal profile · retained for 90 days", style = MaterialTheme.typography.bodySmall)
    Toggle(
        "Collect usage history",
        "Independent of the pill. Pause keeps existing history.",
        collect
    ) {
        collect = it
        history.setEnabled(it)
        revision++
    }
    if (!history.hasAccess()) {
        OutlinedButton(onClick = { open(Settings.ACTION_USAGE_ACCESS_SETTINGS) }) {
            Text("Allow Usage Access")
        }
    }
    Text(
        "Add Usage Insights from the Home widget picker for Time, Opens, Rhythm and Trends charts.",
        style = MaterialTheme.typography.bodySmall
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onAddWidget) { Text("Add widget") }
        TextButton(onClick = { confirmClear = true }, enabled = !busy) { Text("Clear history") }
    }

    HorizontalDivider(Modifier.padding(vertical = 12.dp))
    Text("Status pill", style = MaterialTheme.typography.titleLarge)
    Text("Across apps in Regular mode. Always hidden in Minimal / Focus.", style = MaterialTheme.typography.bodyMedium)
    Text(
        if (policy.allowed) "Regular mode is active" else "Hidden by launcher mode / Focus",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    if (!Settings.canDrawOverlays(context)) {
        OutlinedButton(onClick = { open(Settings.ACTION_MANAGE_OVERLAY_PERMISSION) }) {
            Text("Allow display over apps")
        }
    }
    if (!ShelfNotificationTracker.isPermissionGranted(context)) {
        OutlinedButton(onClick = { open(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) }) {
            Text("Allow notification access")
        }
    }
    Toggle(
        "Enable status pill",
        "Charging, music, timers, notifications and delivery updates.",
        pill
    ) { value ->
        if (value && !Settings.canDrawOverlays(context)) {
            open(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
        } else {
            pill = value
            CapsuleRuntime.setEnabled(context, value)
            financeReadiness = LauncherSystemActions.inspectFinanceReadiness(context)
        }
    }

    Toggle(
        "Camera-area interaction",
        if (hasWriteSecure) {
            "Renders tappable pill around camera cutout; uses WRITE_SECURE_SETTINGS for 1-tap toggle & auto-pause."
        } else {
            "Optional Accessibility rendering around camera cutout; may affect payment apps."
        },
        cameraInteraction
    ) { value ->
        cameraInteraction = value
        CapsuleRuntime.setAccessibilityOverlay(context, value)
        if (hasWriteSecure) {
            LauncherSystemActions.clearPausedAccessibilityFlag(context)
            LauncherSystemActions.setPersistentAccessibilityEnabled(context, value)
            systemAccessibilityOn = value
            if (value) CapsuleRuntime.start(context)
        }
        financeReadiness = LauncherSystemActions.inspectFinanceReadiness(context)
    }

    if (accessReady) {
        Text(
            "Accessibility service is currently ON. Turn it off before using GPay, or use Auto-pause / the Quick Settings tile below.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    if (hasWriteSecure) {
                        LauncherSystemActions.clearPausedAccessibilityFlag(context)
                        CapsuleRuntime.setAccessibilityOverlay(context, false)
                        LauncherSystemActions.setPersistentAccessibilityEnabled(context, false)
                        cameraInteraction = false
                        systemAccessibilityOn = false
                    } else {
                        open(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(if (hasWriteSecure) "Turn off now" else "Turn off Accessibility")
            }
            OutlinedButton(
                onClick = {
                    CameraPillTileService.requestAddToQuickSettings(context) { code ->
                        val toastMsg = when (code) {
                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> "Camera Pill tile added to Quick Settings"
                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> "Camera Pill tile is already in Quick Settings"
                            else -> null
                        }
                        if (toastMsg != null) {
                            Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Add QS tile")
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (cameraInteraction) {
                OutlinedButton(
                    onClick = {
                        if (hasWriteSecure) {
                            LauncherSystemActions.clearPausedAccessibilityFlag(context)
                            LauncherSystemActions.setPersistentAccessibilityEnabled(context, true)
                            systemAccessibilityOn = true
                            CapsuleRuntime.start(context)
                        } else {
                            open(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (hasWriteSecure) "Enable Camera Pill" else "Enable optional service")
                }
            }
            OutlinedButton(
                onClick = {
                    CameraPillTileService.requestAddToQuickSettings(context) { code ->
                        val toastMsg = when (code) {
                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> "Camera Pill tile added to Quick Settings"
                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> "Camera Pill tile is already in Quick Settings"
                            else -> null
                        }
                        if (toastMsg != null) {
                            Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Add QS tile")
            }
        }
    }

    Toggle(
        "Auto-pause for payment apps",
        if (hasWriteSecure) {
            "Temporarily pauses Accessibility and Status Pill overlays before launching selected apps from BoringLauncher and restores only what was ON when returning Home."
        } else {
            "Pauses Status Pill overlays on launch. Grant WRITE_SECURE_SETTINGS via ADB to also pause Accessibility."
        },
        autoPauseEnabled
    ) { onSetAutoPauseEnabled(it) }

    OutlinedButton(
        onClick = { showAutoPausePicker = true },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Choose payment / banking apps (${autoPausePackages.size})")
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Finance app readiness", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                TextButton(
                    onClick = { financeReadiness = LauncherSystemActions.inspectFinanceReadiness(context) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("Refresh")
                }
            }
            @Composable
            fun ReadinessRow(
                label: String,
                statusText: String,
                isWarning: Boolean,
                actionLabel: String? = null,
                onAction: (() -> Unit)? = null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                        Text(
                            statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (actionLabel != null && onAction != null) {
                        TextButton(
                            onClick = onAction,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(actionLabel)
                        }
                    }
                }
            }

            ReadinessRow(
                label = "Camera Pill Accessibility",
                statusText = if (financeReadiness.boringAccessibilityOn) "ON — paused by QS tile or Auto-pause" else "OFF",
                isWarning = financeReadiness.boringAccessibilityOn
            )
            ReadinessRow(
                label = "Status Pill overlays",
                statusText = if (financeReadiness.pillEnabled) "ON — active window overlay (QS tile turns it OFF)" else "OFF — no overlay windows",
                isWarning = financeReadiness.pillEnabled
            )
            ReadinessRow(
                label = "Developer Options",
                statusText = if (financeReadiness.developerOptionsOn) "ON — many banking apps check this even if USB debugging is OFF" else "OFF",
                isWarning = financeReadiness.developerOptionsOn,
                actionLabel = if (financeReadiness.developerOptionsOn) "Open" else null,
                onAction = if (financeReadiness.developerOptionsOn) {
                    { LauncherSystemActions.openDeveloperOptionsSettings(context) }
                } else null
            )
            ReadinessRow(
                label = "USB Debugging",
                statusText = if (financeReadiness.usbDebuggingOn) "ON" else "OFF",
                isWarning = financeReadiness.usbDebuggingOn
            )
            ReadinessRow(
                label = "Device Admin Lock",
                statusText = if (financeReadiness.deviceAdminActive) "Active" else "OFF",
                isWarning = false
            )
            val otherText = if (financeReadiness.otherEnabledServices.isEmpty()) {
                "None"
            } else {
                financeReadiness.otherEnabledServices.joinToString("\n") { svc ->
                    "${svc.label} (${if (svc.fromPlayStore) "Play Store" else "Sideloaded"})"
                }
            }
            ReadinessRow(
                label = "Other Accessibility services",
                statusText = otherText,
                isWarning = financeReadiness.otherEnabledServices.any { !it.fromPlayStore },
                actionLabel = if (financeReadiness.otherEnabledServices.isNotEmpty()) "Settings" else null,
                onAction = if (financeReadiness.otherEnabledServices.isNotEmpty()) {
                    { open(Settings.ACTION_ACCESSIBILITY_SETTINGS) }
                } else null
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Pill position & width", fontWeight = FontWeight.SemiBold)
            if (offsetX != 0 || offsetY != 0 || widthPct != 100) {
                TextButton(
                    onClick = {
                        offsetX = 0
                        offsetY = 0
                        widthPct = 100
                        CapsuleRuntime.setManualGeometry(context, 0, 0, 100)
                    }
                ) { Text("Reset") }
            }
        }
        Text(
            "Horizontal offset: ${offsetX} dp",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = offsetX.toFloat(),
            onValueChange = {
                offsetX = it.roundToInt()
                CapsuleRuntime.setManualGeometry(context, offsetX, offsetY, widthPct)
            },
            valueRange = -160f..160f
        )
        Text(
            "Vertical offset: ${offsetY} dp",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = offsetY.toFloat(),
            onValueChange = {
                offsetY = it.roundToInt()
                CapsuleRuntime.setManualGeometry(context, offsetX, offsetY, widthPct)
            },
            valueRange = -80f..160f
        )
        Text(
            "Pill width: ${widthPct}%",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = widthPct.toFloat(),
            onValueChange = {
                widthPct = it.roundToInt()
                CapsuleRuntime.setManualGeometry(context, offsetX, offsetY, widthPct)
            },
            valueRange = 70f..160f
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Expanded pill style", fontWeight = FontWeight.SemiBold)
        Text(
            "Choose whether the expanded camera pill stays pure black or matches your active launcher theme.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = expandedStyle == PillExpandedStyle.BLACK,
                onClick = {
                    expandedStyle = PillExpandedStyle.BLACK
                    CapsuleRuntime.setExpandedStyle(context, PillExpandedStyle.BLACK)
                },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
            ) {
                Text("Unified black")
            }
            SegmentedButton(
                selected = expandedStyle == PillExpandedStyle.THEME,
                onClick = {
                    expandedStyle = PillExpandedStyle.THEME
                    CapsuleRuntime.setExpandedStyle(context, PillExpandedStyle.THEME)
                },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
            ) {
                Text("Active theme")
            }
        }
    }

    Toggle(
        "Show activity ring",
        "Subtle colored arc around the camera circle while delivery, timer, music, or charging is active.",
        showActivityRing
    ) { value ->
        showActivityRing = value
        CapsuleRuntime.setShowActivityRing(context, value)
    }

    Toggle(
        "Notification previews",
        "New alerts peek horizontally around the camera for two seconds, then return to a circle. DND is respected.",
        notifications
    ) {
        notifications = it
        prefs.edit().putBoolean("notifications", it).apply()
    }
    Toggle(
        "Hide notification content",
        "Show app identity; keep message text concealed.",
        privacy
    ) {
        privacy = it
        prefs.edit().putBoolean("private", it).apply()
    }
    Text("Tap circle to expand · swipe sideways to switch · swipe up or tap outside to close", style = MaterialTheme.typography.bodySmall)
    Text(
        "Delivery and ride status, ETA, and progress bars read Android 16+ Live Updates (ProgressStyle) and notifications from Zomato, Swiggy, Instamart, Blinkit, or any supported app. No account login or network access. Camera-aligned taps use the optional Accessibility mode; without Accessibility, the ordinary overlay defaults below the status bar for usable touch targets. If launching a payment app from Recents or notifications, toggle the Camera Pill Quick Settings tile OFF first.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    val sources = notices.values.distinctBy { it.pkg }.sortedBy { it.app }
    if (sources.isNotEmpty()) Text("Notification sources", style = MaterialTheme.typography.titleMedium)
    sources.forEach { n ->
        Toggle(n.app, "Show this app in the pill", n.pkg !in blocked) { show ->
            blocked = if (show) blocked - n.pkg else blocked + n.pkg
            prefs.edit().putStringSet("blocked", blocked).apply()
            revision++
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear usage history?") },
            text = { Text("Deletes only utility usage summaries. Launcher layouts and settings are preserved.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClear = false
                        scope.launch {
                            history.clear()
                            collect = false
                            history.setEnabled(false)
                            revision++
                        }
                    }
                ) { Text("Clear and pause") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            }
        )
    }

    if (showAutoPausePicker) {
        AutoPauseAppPickerDialog(
            installedApps = installedApps,
            initialSelected = autoPausePackages,
            onSave = { updated ->
                onSetAutoPausePackages(updated)
                showAutoPausePicker = false
            },
            onDismiss = { showAutoPausePicker = false }
        )
    }
}

@Composable
private fun AutoPauseAppPickerDialog(
    installedApps: List<InstalledApp>,
    initialSelected: Set<String>,
    onSave: (Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val distinctApps = remember(installedApps) {
        installedApps
            .distinctBy { it.packageName }
            .sortedWith(compareByDescending<InstalledApp> { it.packageName in initialSelected }.thenBy { it.label.lowercase() })
    }
    var selected by remember(initialSelected) { mutableStateOf(initialSelected) }
    var query by remember { mutableStateOf("") }

    val filtered = remember(distinctApps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) distinctApps
        else distinctApps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    ThemedLauncherDialog(
        title = "Payment & Banking Apps",
        subtitle = "Auto-pauses Camera-Pill Accessibility on launch from BoringLauncher",
        onDismiss = onDismiss
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            label = { Text("Search installed apps") },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val suggested = distinctApps
                        .filter { ScreenLockPlanner.isSuggestedPaymentOrBankingApp(it.packageName, it.label) }
                        .map { it.packageName }
                    selected = selected + suggested
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Select suggested", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = { selected = emptySet() },
                enabled = selected.isNotEmpty()
            ) {
                Text("Clear")
            }
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 300.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(filtered, key = { it.packageName }) { app ->
                val checked = app.packageName in selected
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            selected = if (checked) selected - app.packageName else selected + app.packageName
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isChecked ->
                                selected = if (isChecked) selected + app.packageName else selected - app.packageName
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = app.packageName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            ThemedActionPill(label = "Cancel", onClick = onDismiss)
            Spacer(Modifier.width(8.dp))
            ThemedActionPill(
                label = "Save (${selected.size})",
                primary = true,
                onClick = { onSave(selected) }
            )
        }
    }
}
