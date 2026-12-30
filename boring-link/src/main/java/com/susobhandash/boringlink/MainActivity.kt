package com.susobhandash.boringlink

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.susobhandash.boringlink.service.LinkForegroundService
import com.susobhandash.boringlink.ui.devices.DevicesTab
import com.susobhandash.boringlink.ui.devices.IncomingLauncherSyncDialog
import com.susobhandash.boringlink.ui.devices.IncomingPairingConfirmDialog
import com.susobhandash.boringlink.ui.devices.PairRemoteDeviceDialog
import com.susobhandash.boringlink.ui.devices.ShowPairingQrDialog
import com.susobhandash.boringlink.ui.onboarding.OnboardingScreen
import com.susobhandash.boringlink.ui.settings.SettingsTab
import com.susobhandash.boringlink.ui.theme.BoringLinkTheme
import com.susobhandash.boringlink.ui.transfers.TransfersTab
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var manager: com.susobhandash.boringlink.data.BoringLinkManager

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        manager = (application as BoringLinkApplication).manager

        setContent {
            BoringLinkTheme {
                val scope = rememberCoroutineScope()
                val prefs by manager.preferences.collectAsStateWithLifecycle()
                val pendingPairing by manager.pendingPairingRequest.collectAsStateWithLifecycle()
                val pendingLauncherSync by manager.pendingLauncherSync.collectAsStateWithLifecycle()

                var selectedTab by rememberSaveable { mutableIntStateOf(0) }
                var showQrDialog by remember { mutableStateOf(false) }
                var showPairDialog by remember { mutableStateOf(false) }

                LaunchedEffect(prefs.serviceEnabled) {
                    if (prefs.serviceEnabled) {
                        LinkForegroundService.start(this@MainActivity)
                    } else {
                        LinkForegroundService.stop(this@MainActivity)
                    }
                }

                if (!prefs.onboardingCompleted) {
                    Scaffold { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            OnboardingScreen(
                                manager = manager,
                                onShowQr = { showQrDialog = true },
                                onPairDevice = { showPairDialog = true },
                                onFinished = {
                                    if (prefs.serviceEnabled) {
                                        LinkForegroundService.start(this@MainActivity)
                                    }
                                }
                            )
                        }
                    }
                } else {
                    Scaffold(
                        topBar = {
                            TopAppBar(
                                title = {
                                    Text(
                                        text = when (selectedTab) {
                                            0 -> "BoringLink"
                                            1 -> "Activity"
                                            else -> "Settings"
                                        },
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            )
                        },
                        bottomBar = {
                            NavigationBar {
                                NavigationBarItem(
                                    selected = selectedTab == 0,
                                    onClick = { selectedTab = 0 },
                                    icon = { Icon(Icons.Outlined.Devices, contentDescription = "Devices") },
                                    label = { Text("Devices") }
                                )
                                NavigationBarItem(
                                    selected = selectedTab == 1,
                                    onClick = { selectedTab = 1 },
                                    icon = { Icon(Icons.Outlined.History, contentDescription = "Activity") },
                                    label = { Text("Activity") }
                                )
                                NavigationBarItem(
                                    selected = selectedTab == 2,
                                    onClick = { selectedTab = 2 },
                                    icon = { Icon(Icons.Outlined.Settings, contentDescription = "Settings") },
                                    label = { Text("Settings") }
                                )
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            when (selectedTab) {
                                0 -> DevicesTab(
                                    manager = manager,
                                    onShowQr = { showQrDialog = true },
                                    onPairDevice = { showPairDialog = true }
                                )
                                1 -> TransfersTab(manager = manager)
                                else -> SettingsTab(manager = manager)
                            }
                        }
                    }
                }

                if (showQrDialog) {
                    ShowPairingQrDialog(
                        manager = manager,
                        onDismiss = { showQrDialog = false }
                    )
                }

                if (showPairDialog) {
                    PairRemoteDeviceDialog(
                        manager = manager,
                        onPaired = { peer ->
                            showPairDialog = false
                            Toast.makeText(this@MainActivity, "Paired with ${peer.name}", Toast.LENGTH_SHORT).show()
                        },
                        onDismiss = { showPairDialog = false }
                    )
                }

                pendingPairing?.let { req ->
                    IncomingPairingConfirmDialog(
                        request = req,
                        onAccept = { manager.respondToPairingRequest(true) },
                        onDecline = { manager.respondToPairingRequest(false) }
                    )
                }

                pendingLauncherSync?.let { pending ->
                    if (prefs.onboardingCompleted) {
                        IncomingLauncherSyncDialog(
                            pending = pending,
                            onApply = {
                                scope.launch {
                                    val res = manager.applyPendingLauncherSync()
                                    Toast.makeText(
                                        this@MainActivity,
                                        res.getOrElse { it.message ?: "Restore failed" },
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            },
                            onDismiss = { manager.dismissPendingLauncherSync() }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            manager.refreshLauncherBridgeStatus()
        }
    }
}
