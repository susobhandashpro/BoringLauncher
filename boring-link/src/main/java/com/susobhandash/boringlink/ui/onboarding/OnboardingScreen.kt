package com.susobhandash.boringlink.ui.onboarding

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.susobhandash.boringlink.data.BoringLinkManager
import com.susobhandash.boringlink.data.features.LinkNotificationHelper
import com.susobhandash.boringlink.service.ClipboardTileService
import kotlinx.coroutines.launch

/**
 * Progressive 3-step onboarding with zero Shizuku requirement:
 * 1. Device Name -> 2. Pair First Device (skippable) -> 3. Optional Permissions & Keep-Alive Checklist.
 */
@Composable
fun OnboardingScreen(
    manager: BoringLinkManager,
    onShowQr: () -> Unit,
    onPairDevice: () -> Unit,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by manager.preferences.collectAsStateWithLifecycle()
    val peers by manager.store.peers.collectAsStateWithLifecycle()
    val bridgeStatus by manager.launcherBridgeStatus.collectAsStateWithLifecycle()

    var step by remember { mutableIntStateOf(0) }
    var nameInput by remember(prefs.deviceName) { mutableStateOf(prefs.deviceName) }
    var notifGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> notifGranted = granted }

    val (oemTitle, oemSteps) = remember { LinkNotificationHelper.oemKeepAliveGuidance(Build.MANUFACTURER) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Step ${step + 1} of 3",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )

        when (step) {
            0 -> {
                Text(
                    text = "Welcome to BoringLink",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Link your own phones and tablets directly over local Wi-Fi or Tailscale — zero accounts, zero cloud, zero Shizuku required.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Name this device") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        scope.launch {
                            manager.preferencesRepository.setDeviceName(nameInput)
                            step = 1
                        }
                    },
                    enabled = nameInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Continue")
                }
            }

            1 -> {
                Text(
                    text = "Pair your first device",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Open BoringLink on your other phone or tablet, show QR on one device, and scan on the other.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(onClick = onShowQr, modifier = Modifier.weight(1f)) {
                        Text("Show QR")
                    }
                    OutlinedButton(onClick = onPairDevice, modifier = Modifier.weight(1f)) {
                        Text("Pair Device")
                    }
                }
                if (peers.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Paired: ${peers.joinToString { it.name }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = { step = 0 }) { Text("Back") }
                    Button(onClick = { step = 2 }) {
                        Text(if (peers.isEmpty()) "Skip for now" else "Continue")
                    }
                }
            }

            else -> {
                Text(
                    text = "Optional extras",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Enable only what you want — core transfers and BoringLauncher sync work without special hacks.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                ChecklistItemCard(
                    title = "Notifications",
                    detail = if (notifGranted) "Granted — alerts ready for links, clips & files." else "Shows incoming links, clipboard Copy action, and saved files.",
                    actionLabel = if (notifGranted) "Granted" else "Allow",
                    actionEnabled = !notifGranted,
                    onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                )

                ChecklistItemCard(
                    title = oemTitle,
                    detail = oemSteps.firstOrNull() ?: "Allow unrestricted background usage.",
                    actionLabel = "Battery Settings",
                    actionEnabled = true,
                    onClick = { LinkNotificationHelper.openAppBatterySettings(context) }
                )

                ChecklistItemCard(
                    title = "Send Clipboard Quick Tile",
                    detail = "Push your clipboard to paired devices with one tap from Quick Settings.",
                    actionLabel = "Add Tile",
                    actionEnabled = true,
                    onClick = { ClipboardTileService.requestAddTile(context) }
                )

                ChecklistItemCard(
                    title = "BoringLauncher Sync Bridge",
                    detail = bridgeStatus.message ?: "Optional layout, theme & settings sync.",
                    actionLabel = "Refresh",
                    actionEnabled = true,
                    onClick = { scope.launch { manager.refreshLauncherBridgeStatus() } }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = { step = 1 }) { Text("Back") }
                    Button(
                        onClick = {
                            scope.launch {
                                manager.preferencesRepository.setOnboardingCompleted(true)
                                onFinished()
                            }
                        }
                    ) { Text("Finish Setup") }
                }
            }
        }
    }
}

@Composable
private fun ChecklistItemCard(
    title: String,
    detail: String,
    actionLabel: String,
    actionEnabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = onClick, enabled = actionEnabled) {
                Text(actionLabel)
            }
        }
    }
}
