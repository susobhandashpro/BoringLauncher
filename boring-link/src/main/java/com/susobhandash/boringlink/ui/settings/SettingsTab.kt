package com.susobhandash.boringlink.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.susobhandash.boringlink.data.BoringLinkManager
import com.susobhandash.boringlink.data.features.DndSyncMonitor
import com.susobhandash.boringlink.data.features.LinkNotificationHelper
import com.susobhandash.boringlink.service.ClipboardTileService
import com.susobhandash.boringlink.service.LinkForegroundService
import com.susobhandash.boringlink.service.LinkNotificationListener
import com.susobhandash.utilities.link.LinkContract
import com.susobhandash.utilities.link.LinkNetworkMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsTab(manager: BoringLinkManager) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    val prefs by manager.preferences.collectAsStateWithLifecycle()
    val bridgeStatus by manager.launcherBridgeStatus.collectAsStateWithLifecycle()
    val localDnd by manager.localDnd.collectAsStateWithLifecycle()

    var deviceNameDraft by remember(prefs.deviceName) { mutableStateOf(prefs.deviceName) }
    var resumeTick by remember { mutableIntStateOf(0) }
    var showExcludedAppsPicker by remember { mutableStateOf(false) }

    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeTick++
                LinkNotificationListener.requestRebindIfNeeded(context)
                manager.syncCallSmsMonitorsNow()
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    val notifGranted = remember(resumeTick) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }
    val listenerGranted = remember(resumeTick) { LinkNotificationListener.isAccessGranted(context) }
    val dndPolicyGranted = remember(resumeTick) { manager.dndSyncMonitor.isPolicyAccessGranted() }
    val callPermGranted = remember(resumeTick) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) ==
            PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) ==
            PackageManager.PERMISSION_GRANTED
    }
    val smsPermGranted = remember(resumeTick) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) ==
            PackageManager.PERMISSION_GRANTED
    }
    val contactsPermGranted = remember(resumeTick) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { resumeTick++ }

    val callPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        resumeTick++
        val ok = results[Manifest.permission.READ_PHONE_STATE] == true
        scope.launch {
            manager.preferencesRepository.setForwardCallsEnabled(ok)
            manager.syncCallSmsMonitorsNow()
        }
        if (!ok) {
            Toast.makeText(context, "Phone permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    val smsPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        resumeTick++
        scope.launch {
            manager.preferencesRepository.setForwardSmsEnabled(granted)
            manager.syncCallSmsMonitorsNow()
        }
        if (!granted) {
            Toast.makeText(context, "SMS permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    val contactsPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        resumeTick++
        if (granted) Toast.makeText(context, "Contact names enabled for Call & SMS alerts", Toast.LENGTH_SHORT).show()
    }

    val (oemTitle, oemSteps) = remember { LinkNotificationHelper.oemKeepAliveGuidance(Build.MANUFACTURER) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        // Identity & Listener
        item {
            SettingsCard(title = "Device & Listener") {
                OutlinedTextField(
                    value = deviceNameDraft,
                    onValueChange = { deviceNameDraft = it },
                    label = { Text("Device display name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        scope.launch {
                            manager.preferencesRepository.setDeviceName(deviceNameDraft)
                            Toast.makeText(context, "Device name updated", Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = deviceNameDraft.isNotBlank() && deviceNameDraft.trim() != prefs.deviceName
                ) { Text("Save Name") }

                SettingsSwitchRow(
                    title = "Background Listener",
                    detail = "Keep mDNS discovery and encrypted TLS receiver active.",
                    checked = prefs.serviceEnabled,
                    onCheckedChange = { enabled ->
                        scope.launch {
                            manager.preferencesRepository.setServiceEnabled(enabled)
                            if (enabled) LinkForegroundService.start(context)
                            else LinkForegroundService.stop(context)
                        }
                    }
                )

                if (!notifGranted) {
                    OutlinedButton(
                        onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Allow Notifications for Incoming Links & Files") }
                }
            }
        }

        // Network Mode
        item {
            SettingsCard(title = "Network Scope") {
                LinkNetworkMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = prefs.networkMode == mode,
                            onClick = {
                                scope.launch { manager.preferencesRepository.setNetworkMode(mode) }
                            }
                        )
                        Column(modifier = Modifier.padding(start = 6.dp)) {
                            Text(mode.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                text = when (mode) {
                                    LinkNetworkMode.LAN_ONLY -> "Allows only private Wi-Fi/hotspot subnets (RFC1918 & link-local)."
                                    LinkNetworkMode.LAN_AND_PRIVATE_VPN -> "Also allows Tailscale (100.64.0.0/10) and saved peer endpoints."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Clipboard & QS Tile
        item {
            SettingsCard(title = "Clipboard Handoff (Zero Shizuku)") {
                SettingsSwitchRow(
                    title = "Auto-apply incoming clipboard",
                    detail = "Write incoming clips directly to this device's clipboard in addition to showing a Copy alert.",
                    checked = prefs.autoWriteIncomingClipboard,
                    onCheckedChange = { enabled ->
                        scope.launch { manager.preferencesRepository.setAutoWriteIncomingClipboard(enabled) }
                    }
                )
                OutlinedButton(
                    onClick = { ClipboardTileService.requestAddTile(context) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Add \"Send Clipboard\" Quick Settings Tile") }
            }
        }

        // Phase 2: Notification Mirroring
        item {
            SettingsCard(title = "Notification Mirroring (Opt-In)") {
                Text(
                    text = if (listenerGranted) {
                        "Notification access granted."
                    } else {
                        "Grant Notification Access only if you want this device to send/dismiss/reply to notifications across devices."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (listenerGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!listenerGranted) {
                    OutlinedButton(
                        onClick = { LinkNotificationListener.openNotificationAccessSettings(context) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Grant Notification Access") }
                }

                SettingsSwitchRow(
                    title = "Send my notifications",
                    detail = "Mirror this device's notifications (and allow remote Dismiss/Reply) to paired devices.",
                    checked = prefs.mirrorNotificationsOutgoing,
                    onCheckedChange = { enabled ->
                        if (enabled && !listenerGranted) {
                            LinkNotificationListener.openNotificationAccessSettings(context)
                        }
                        scope.launch { manager.preferencesRepository.setMirrorNotificationsOutgoing(enabled) }
                    }
                )

                SettingsSwitchRow(
                    title = "Show notifications from paired devices",
                    detail = "Display incoming mirrored notifications and action buttons on this device.",
                    checked = prefs.mirrorNotificationsIncoming,
                    onCheckedChange = { enabled ->
                        scope.launch { manager.preferencesRepository.setMirrorNotificationsIncoming(enabled) }
                    }
                )

                OutlinedButton(
                    onClick = { showExcludedAppsPicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (prefs.excludedNotificationPackages.isEmpty()) {
                            "Excluded Apps (None)"
                        } else {
                            "Excluded Apps (${prefs.excludedNotificationPackages.size})"
                        }
                    )
                }
            }
        }

        // Phase 2: DND Sync
        item {
            SettingsCard(title = "Do Not Disturb Sync (Opt-In)") {
                Text(
                    text = "Local DND: ${if (localDnd.isDndOn) "ON" else "OFF"} • Policy Access: ${if (dndPolicyGranted) "Granted" else "Not granted"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!dndPolicyGranted) {
                    OutlinedButton(
                        onClick = { DndSyncMonitor.openPolicyAccessSettings(context) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Grant Do Not Disturb Access") }
                }
                SettingsSwitchRow(
                    title = "Mirror Do Not Disturb changes",
                    detail = "Sync DND state changes to and from paired devices (off by default).",
                    checked = prefs.dndSyncEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && !dndPolicyGranted) {
                            DndSyncMonitor.openPolicyAccessSettings(context)
                        }
                        scope.launch { manager.preferencesRepository.setDndSyncEnabled(enabled) }
                    }
                )
            }
        }

        // Phase 2: Call & SMS Alerts
        item {
            SettingsCard(title = "Calls & SMS Forwarding (Opt-In)") {
                SettingsSwitchRow(
                    title = "Forward incoming calls",
                    detail = "Alert paired devices when this phone rings (${if (callPermGranted) "Phone access granted" else "asks Phone & Call Log access"}).",
                    checked = prefs.forwardCallsEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && !callPermGranted) {
                            callPermLauncher.launch(
                                arrayOf(
                                    Manifest.permission.READ_PHONE_STATE,
                                    Manifest.permission.READ_CALL_LOG
                                )
                            )
                        } else {
                            scope.launch {
                                manager.preferencesRepository.setForwardCallsEnabled(enabled)
                                manager.syncCallSmsMonitorsNow()
                            }
                        }
                    }
                )

                SettingsSwitchRow(
                    title = "Forward incoming SMS",
                    detail = "Forward new SMS messages & OTP copy shortcuts to paired devices (${if (smsPermGranted) "SMS access granted" else "asks SMS access"}).",
                    checked = prefs.forwardSmsEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && !smsPermGranted) {
                            smsPermLauncher.launch(Manifest.permission.RECEIVE_SMS)
                        } else {
                            scope.launch {
                                manager.preferencesRepository.setForwardSmsEnabled(enabled)
                                manager.syncCallSmsMonitorsNow()
                            }
                        }
                    }
                )

                OutlinedButton(
                    onClick = {
                        if (!contactsPermGranted) {
                            contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS)
                        }
                    },
                    enabled = !contactsPermGranted,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (contactsPermGranted) "Contact Names Included (READ_CONTACTS Granted)"
                        else "Include Contact Names in Call & SMS Alerts (Optional)"
                    )
                }

                SettingsSwitchRow(
                    title = "Show Call & SMS alerts on this device",
                    detail = "Display call ringing and SMS/OTP alerts sent by paired phones.",
                    checked = prefs.receiveCallSmsAlertsEnabled,
                    onCheckedChange = { enabled ->
                        scope.launch { manager.preferencesRepository.setReceiveCallSmsAlertsEnabled(enabled) }
                    }
                )
            }
        }

        // BoringLauncher Bridge Status
        item {
            SettingsCard(title = "BoringLauncher Sync Bridge") {
                Text(
                    text = bridgeStatus.message ?: "Checking BoringLauncher status...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            scope.launch { manager.refreshLauncherBridgeStatus() }
                        }
                    ) { Text("Refresh Status") }
                    if (bridgeStatus.installed) {
                        OutlinedButton(
                            onClick = {
                                val intent = context.packageManager
                                    .getLaunchIntentForPackage(LinkContract.BORING_LAUNCHER_PACKAGE)
                                if (intent != null) runCatching { context.startActivity(intent) }
                            }
                        ) { Text("Open BoringLauncher") }
                    }
                }
            }
        }

        // OEM Keep-Alive Helper
        item {
            SettingsCard(title = oemTitle) {
                oemSteps.forEach { step ->
                    Text(
                        text = "• $step",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { LinkNotificationHelper.openOemAutostartOrBatteryHelper(context) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Battery / Autostart") }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.parse("package:${context.packageName}")
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("App Info") }
                }
            }
        }

        // Privacy & Identity Audit
        item {
            SettingsCard(title = "Privacy & Cryptographic Identity") {
                Text(
                    text = "No cloud, no account, no analytics, no Shizuku required. Only peers you QR-pair can connect.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Device ID: ${manager.identity.deviceId}",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "Cert SHA-256: ${manager.identity.certFingerprint}",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showExcludedAppsPicker) {
        ExcludedAppsDialog(
            initialExcluded = prefs.excludedNotificationPackages,
            onSave = { updated ->
                showExcludedAppsPicker = false
                scope.launch { manager.preferencesRepository.setExcludedNotificationPackages(updated) }
            },
            onDismiss = { showExcludedAppsPicker = false }
        )
    }
}

@Composable
private fun ExcludedAppsDialog(
    initialExcluded: Set<String>,
    onSave: (Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var draft by remember(initialExcluded) { mutableStateOf(initialExcluded) }

    val installedApps by produceState<List<Pair<String, String>>>(initialValue = emptyList()) {
        value = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            pm.queryIntentActivities(intent, 0)
                .mapNotNull { ri ->
                    val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == context.packageName) return@mapNotNull null
                    val label = ri.loadLabel(pm).toString().trim().takeIf { it.isNotEmpty() } ?: pkg
                    pkg to label
                }
                .distinctBy { it.first }
                .sortedBy { it.second.lowercase() }
        }
    }

    val filtered = remember(installedApps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) installedApps
        else installedApps.filter { (pkg, label) -> label.lowercase().contains(q) || pkg.lowercase().contains(q) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Exclude Apps from Mirroring") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search apps") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    items(filtered, key = { it.first }) { (pkg, label) ->
                        val checked = pkg in draft
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    draft = if (checked) draft - pkg else draft + pkg
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    draft = if (isChecked) draft + pkg else draft - pkg
                                }
                            )
                            Column(modifier = Modifier.weight(1f).padding(start = 6.dp)) {
                                Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    pkg,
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
        },
        confirmButton = {
            Button(onClick = { onSave(draft) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    detail: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            content()
        }
    }
}
