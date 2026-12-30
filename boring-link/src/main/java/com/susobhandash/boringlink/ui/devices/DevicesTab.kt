package com.susobhandash.boringlink.ui.devices

import android.content.ClipboardManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.susobhandash.boringlink.core.model.ConnectionKind
import com.susobhandash.boringlink.core.model.PeerDevice
import com.susobhandash.boringlink.data.BoringLinkManager
import com.susobhandash.boringlink.data.discovery.LocalAddressResolver
import com.susobhandash.boringlink.service.ClipboardTileService
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DevicesTab(
    manager: BoringLinkManager,
    onShowQr: () -> Unit,
    onPairDevice: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by manager.preferences.collectAsStateWithLifecycle()
    val peers by manager.store.peers.collectAsStateWithLifecycle()
    val statuses by manager.peerStatuses.collectAsStateWithLifecycle()
    val discovered by manager.discoveryManager.discoveredPeers.collectAsStateWithLifecycle()
    val localBattery by manager.batteryMonitor.snapshot.collectAsStateWithLifecycle()
    val serverRunning by manager.serverRunning.collectAsStateWithLifecycle()
    val bridgeStatus by manager.launcherBridgeStatus.collectAsStateWithLifecycle()
    val pendingLauncherSync by manager.pendingLauncherSync.collectAsStateWithLifecycle()

    val localAddrs = remember(serverRunning) { LocalAddressResolver.collectLocalAddresses() }

    var pendingFileTarget by remember { mutableStateOf<PeerDevice?>(null) }
    var sendTextTarget by remember { mutableStateOf<PeerDevice?>(null) }
    var editEndpointTarget by remember { mutableStateOf<PeerDevice?>(null) }
    var unpairConfirmTarget by remember { mutableStateOf<PeerDevice?>(null) }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        val target = pendingFileTarget
        pendingFileTarget = null
        if (target != null && uris.isNotEmpty()) {
            scope.launch {
                val res = manager.sendFiles(target, uris)
                val msg = res.fold(
                    onSuccess = { count -> "Sent $count file(s) to ${target.name}" },
                    onFailure = { err -> err.message ?: "File transfer failed" }
                )
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        pendingLauncherSync?.let { pending ->
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "BoringLauncher layout ready from ${pending.fromName}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        val res = manager.applyPendingLauncherSync()
                                        Toast.makeText(
                                            context,
                                            res.getOrElse { it.message ?: "Apply failed" },
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            ) {
                                Text("Apply Layout")
                            }
                            OutlinedButton(onClick = { manager.dismissPendingLauncherSync() }) {
                                Text("Dismiss")
                            }
                        }
                    }
                }
            }
        }

        // Local Device Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = prefs.deviceName.ifBlank { "This Device" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            val netSummary = buildList {
                                if (localAddrs.lanIps.isNotEmpty()) add("LAN ${localAddrs.lanIps.first()}")
                                if (localAddrs.vpnIps.isNotEmpty()) add("VPN ${localAddrs.vpnIps.first()}")
                            }.joinToString(" • ").ifBlank { "No Wi-Fi/VPN IP" }
                            Text(
                                text = "$netSummary • ${prefs.networkMode.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (localBattery.isCharging) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryStd,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${localBattery.levelPct}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onShowQr,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.QrCode2, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Show QR")
                        }
                        OutlinedButton(
                            onClick = onPairDevice,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.QrCodeScanner, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pair Device")
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AssistChip(
                            onClick = {
                                scope.launch { manager.refreshAllPeerStatuses() }
                            },
                            leadingIcon = { Icon(Icons.Outlined.Refresh, null, modifier = Modifier.size(16.dp)) },
                            label = { Text(if (serverRunning) "Listener Active" else "Listener Paused") }
                        )
                        AssistChip(
                            onClick = {
                                ClipboardTileService.requestAddTile(context)
                            },
                            leadingIcon = { Icon(Icons.Outlined.ContentPaste, null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Add Clipboard Tile") }
                        )
                    }
                }
            }
        }

        // Unpaired LAN discovery hint
        val unpairedLan = discovered.values.filter { d -> peers.none { it.deviceId == d.deviceId } }
        if (unpairedLan.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Nearby BoringLink device(s) on Wi-Fi",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = unpairedLan.joinToString(", ") { "${it.name} (${it.host})" } +
                                " — open Show QR on one device and tap Pair Device on the other.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        if (peers.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Devices,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "No paired devices yet",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Tap Show QR here and Pair Device on your other Android 14+ phone or tablet to link them over encrypted local Wi-Fi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(peers, key = { it.deviceId }) { peer ->
                val status = statuses[peer.deviceId]
                PeerDeviceCard(
                    peer = peer,
                    status = status,
                    launcherBridgeReady = bridgeStatus.installed && bridgeStatus.syncEnabled && bridgeStatus.signatureMatched,
                    onSendFiles = {
                        pendingFileTarget = peer
                        filePicker.launch(arrayOf("*/*"))
                    },
                    onSendText = { sendTextTarget = peer },
                    onPushClipboard = {
                        val cm = context.getSystemService(ClipboardManager::class.java)
                        val clip = cm?.primaryClip?.takeIf { it.itemCount > 0 }
                            ?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
                        if (clip.isNullOrEmpty()) {
                            Toast.makeText(context, "Local clipboard is empty", Toast.LENGTH_SHORT).show()
                        } else {
                            scope.launch {
                                val res = manager.sendClipboard(peer, clip)
                                Toast.makeText(
                                    context,
                                    res.fold(
                                        onSuccess = { "Clipboard pushed to ${peer.name}" },
                                        onFailure = { it.message ?: "Push failed" }
                                    ),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    onPullClipboard = {
                        scope.launch {
                            val res = manager.pullClipboardFromPeer(peer)
                            Toast.makeText(
                                context,
                                res.fold(
                                    onSuccess = { txt ->
                                        if (txt.isBlank()) "${peer.name} has no recent pushed clipboard"
                                        else "Copied clipboard from ${peer.name}"
                                    },
                                    onFailure = { it.message ?: "Pull failed" }
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onPushLauncher = {
                        scope.launch {
                            val res = manager.pushLauncherLayoutToPeer(peer)
                            Toast.makeText(
                                context,
                                res.getOrElse { it.message ?: "Push layout failed" },
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    onPullLauncher = {
                        scope.launch {
                            val res = manager.pullLauncherLayoutFromPeer(peer)
                            res.onFailure {
                                Toast.makeText(context, it.message ?: "Pull layout failed", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    onEditEndpoint = { editEndpointTarget = peer },
                    onTogglePeerDnd = {
                        val nextDnd = !(status?.dnd?.isDndOn ?: false)
                        scope.launch {
                            val res = manager.sendDndSetToPeer(peer, nextDnd)
                            Toast.makeText(
                                context,
                                res.fold(
                                    onSuccess = { snap ->
                                        "${peer.name}: DND ${if (snap.isDndOn) "ON" else "OFF"}"
                                    },
                                    onFailure = { it.message ?: "DND toggle failed" }
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onUnpair = { unpairConfirmTarget = peer }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    sendTextTarget?.let { target ->
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { sendTextTarget = null },
            title = { Text("Send Text or Link to ${target.name}") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("URL or note") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val toSend = text
                        sendTextTarget = null
                        scope.launch {
                            val res = manager.sendTextOrLink(target, toSend)
                            Toast.makeText(
                                context,
                                res.fold(
                                    onSuccess = { "Sent to ${target.name}" },
                                    onFailure = { it.message ?: "Send failed" }
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    enabled = text.isNotBlank()
                ) { Text("Send") }
            },
            dismissButton = {
                TextButton(onClick = { sendTextTarget = null }) { Text("Cancel") }
            }
        )
    }

    editEndpointTarget?.let { peer ->
        EditPeerEndpointDialog(
            peer = peer,
            onSave = { endpoint -> manager.updateCustomEndpoint(peer.deviceId, endpoint) },
            onDismiss = { editEndpointTarget = null }
        )
    }

    unpairConfirmTarget?.let { peer ->
        AlertDialog(
            onDismissRequest = { unpairConfirmTarget = null },
            title = { Text("Unpair ${peer.name}?") },
            text = { Text("This removes its pinned TLS certificate. You can re-pair anytime via QR.") },
            confirmButton = {
                Button(
                    onClick = {
                        manager.unpairPeer(peer.deviceId)
                        unpairConfirmTarget = null
                    }
                ) { Text("Unpair") }
            },
            dismissButton = {
                TextButton(onClick = { unpairConfirmTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeerDeviceCard(
    peer: PeerDevice,
    status: com.susobhandash.boringlink.core.model.PeerLiveStatus?,
    launcherBridgeReady: Boolean,
    onSendFiles: () -> Unit,
    onSendText: () -> Unit,
    onPushClipboard: () -> Unit,
    onPullClipboard: () -> Unit,
    onPushLauncher: () -> Unit,
    onPullLauncher: () -> Unit,
    onEditEndpoint: () -> Unit,
    onTogglePeerDnd: () -> Unit,
    onUnpair: () -> Unit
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = peer.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    val connLabel = when {
                        status?.isOnline == true && status.connectionKind == ConnectionKind.LAN ->
                            "Online (LAN • ${status.activeHost})"
                        status?.isOnline == true && status.connectionKind == ConnectionKind.VPN ->
                            "Online (VPN • ${status.activeHost})"
                        else -> "Waiting on network"
                    }
                    Text(
                        text = connLabel + if (status?.dnd?.isDndOn == true) " • DND ON" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (status?.isOnline == true) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                status?.battery?.let { bat ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (bat.isCharging) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryStd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${bat.levelPct}%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                IconButton(onClick = onUnpair) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Unpair ${peer.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AssistChip(
                    onClick = onSendFiles,
                    leadingIcon = { Icon(Icons.Outlined.AttachFile, null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Send File") }
                )
                AssistChip(
                    onClick = onSendText,
                    leadingIcon = { Icon(Icons.Outlined.Link, null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Send Link/Text") }
                )
                AssistChip(
                    onClick = onPushClipboard,
                    leadingIcon = { Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Push Clip") }
                )
                AssistChip(
                    onClick = onPullClipboard,
                    leadingIcon = { Icon(Icons.Outlined.ContentPaste, null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Pull Clip") }
                )
                AssistChip(
                    onClick = onPushLauncher,
                    enabled = launcherBridgeReady,
                    leadingIcon = { Icon(Icons.Outlined.Sync, null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Push Layout") }
                )
                AssistChip(
                    onClick = onPullLauncher,
                    leadingIcon = { Icon(Icons.Outlined.Sync, null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Pull Layout") }
                )
                AssistChip(
                    onClick = onTogglePeerDnd,
                    leadingIcon = { Icon(Icons.Outlined.DoNotDisturbOn, null, modifier = Modifier.size(16.dp)) },
                    label = { Text(if (status?.dnd?.isDndOn == true) "DND: ON" else "DND: OFF") }
                )
                AssistChip(
                    onClick = onEditEndpoint,
                    label = {
                        Text(
                            peer.customEndpoint?.let { "VPN: $it" } ?: "Set Tailscale/VPN IP"
                        )
                    }
                )
            }
        }
    }
}
