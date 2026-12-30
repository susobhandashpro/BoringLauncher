package com.susobhandash.boringlink.ui.devices

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.pm.PackageManager
import android.util.Size
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.susobhandash.boringlink.core.crypto.QrCodeHelper
import com.susobhandash.boringlink.core.model.PeerDevice
import com.susobhandash.boringlink.core.model.PendingPairingRequest
import com.susobhandash.boringlink.data.BoringLinkManager
import com.susobhandash.boringlink.data.PendingIncomingLauncherSync
import com.susobhandash.utilities.link.PairingPayload
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun ShowPairingQrDialog(
    manager: BoringLinkManager,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val payload = remember { manager.startPairingSession() }
    val pairingUri = remember(payload) { payload.toPairingUri() }
    val qrBitmap = remember(pairingUri) { QrCodeHelper.generateQrBitmap(pairingUri, sizePx = 640) }

    DisposableEffect(Unit) {
        onDispose { manager.stopPairingSession() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pair this device") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Scan this QR code in BoringLink on your other phone or tablet (same Wi-Fi or Tailscale).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White)
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "BoringLink pairing QR code",
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Text(
                    text = "${payload.name} • Port ${payload.port}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                val endpointLine = (payload.lanIps + payload.vpnIps).joinToString(" • ").ifBlank {
                    "No active Wi-Fi/VPN IP detected"
                }
                Text(
                    text = endpointLine,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    val cm = context.getSystemService(ClipboardManager::class.java)
                    cm?.setPrimaryClip(ClipData.newPlainText("BoringLink Pairing", pairingUri))
                    Toast.makeText(context, "Pairing code copied", Toast.LENGTH_SHORT).show()
                }
            ) {
                Text("Copy Code")
            }
        }
    )
}

@Composable
fun PairRemoteDeviceDialog(
    manager: BoringLinkManager,
    onPaired: (PeerDevice) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var modeTab by remember { mutableIntStateOf(0) } // 0 = Scan QR, 1 = Paste Code
    var codeInput by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var statusPhase by remember { mutableStateOf("Connecting...") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var activeJob by remember { mutableStateOf<Job?>(null) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    fun cancelActiveAndClose() {
        activeJob?.cancel()
        activeJob = null
        busy = false
        onDismiss()
    }

    fun submitPairing(rawPayload: String) {
        if (busy) return
        busy = true
        statusPhase = "Connecting..."
        errorMessage = null
        activeJob = scope.launch {
            val result = manager.pairWithPayload(rawPayload) { phase ->
                statusPhase = phase
            }
            busy = false
            activeJob = null
            if (result.isSuccess) {
                onPaired(result.getOrThrow())
            } else {
                errorMessage = result.exceptionOrNull()?.message ?: "Pairing failed"
            }
        }
    }

    AlertDialog(
        onDismissRequest = { cancelActiveAndClose() },
        title = { Text("Pair a Device") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = modeTab == 0,
                        onClick = { modeTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) { Text("Scan QR") }
                    SegmentedButton(
                        selected = modeTab == 1,
                        onClick = { modeTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) { Text("Paste Code") }
                }

                if (modeTab == 0) {
                    if (hasCameraPermission) {
                        QrScannerViewport(
                            enabled = !busy && errorMessage == null,
                            onQrDetected = { raw ->
                                submitPairing(raw)
                            }
                        )
                        Text(
                            text = "Point at the QR code shown on your other device. Keep that screen open to approve.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!busy && errorMessage != null) {
                            OutlinedButton(
                                onClick = { errorMessage = null },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Scan Again")
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Camera is optional. Grant access to scan a QR code, or switch to Paste Code.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Button(
                                    onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Allow Camera for QR Scan")
                                }
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = it },
                        label = { Text("Pairing code or JSON") },
                        placeholder = { Text("boringlink://pair?d=...") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { submitPairing(codeInput) },
                        enabled = !busy && codeInput.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Connect & Pair")
                    }
                }

                if (busy) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = statusPhase,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { cancelActiveAndClose() }) {
                Text(if (busy) "Cancel" else "Close")
            }
        }
    )
}

@Composable
private fun QrScannerViewport(
    enabled: Boolean,
    onQrDetected: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val detected = remember { AtomicBoolean(false) }

    LaunchedEffect(enabled) {
        if (enabled) detected.set(false)
    }

    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) {
        onDispose { analyzerExecutor.shutdown() }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val providerFuture = ProcessCameraProvider.getInstance(ctx)
                providerFuture.addListener({
                    val provider = runCatching { providerFuture.get() }.getOrNull() ?: return@addListener
                    val preview = Preview.Builder().build().apply {
                        surfaceProvider = previewView.surfaceProvider
                    }
                    val analysis = ImageAnalysis.Builder()
                        .setResolutionSelector(
                            ResolutionSelector.Builder()
                                .setResolutionStrategy(
                                    ResolutionStrategy(
                                        Size(1280, 720),
                                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                    )
                                )
                                .build()
                        )
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .apply {
                            setAnalyzer(analyzerExecutor) { image ->
                                try {
                                    if (!enabled || detected.get()) return@setAnalyzer
                                    val plane = image.planes.firstOrNull() ?: return@setAnalyzer
                                    val buffer = plane.buffer
                                    val data = ByteArray(buffer.remaining())
                                    buffer.get(data)
                                    val decoded = QrCodeHelper.decodeQrFromYuvPlane(
                                        yPlaneData = data,
                                        width = image.width,
                                        height = image.height,
                                        rowStride = plane.rowStride
                                    )
                                    if (decoded != null &&
                                        runCatching { PairingPayload.parse(decoded) }.isSuccess &&
                                        detected.compareAndSet(false, true)
                                    ) {
                                        ContextCompat.getMainExecutor(ctx).execute {
                                            onQrDetected(decoded)
                                        }
                                    }
                                } finally {
                                    image.close()
                                }
                            }
                        }

                    runCatching {
                        provider.unbindAll()
                        provider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            analysis
                        )
                    }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            }
        )
    }
}

@Composable
fun IncomingPairingConfirmDialog(
    request: PendingPairingRequest,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDecline,
        title = { Text("Accept new device?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${request.remoteName} (${request.remoteIp}) wants to pair with this device.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Verification Code",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = request.verificationCode,
                            style = MaterialTheme.typography.headlineMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onAccept) { Text("Trust Device") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDecline) { Text("Decline") }
        }
    )
}

@Composable
fun IncomingLauncherSyncDialog(
    pending: PendingIncomingLauncherSync,
    onApply: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Apply BoringLauncher layout?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${pending.fromName} sent a BoringLauncher backup (${BoringLinkManager.formatBytes(pending.payloadBytes.size.toLong())}).",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Applying replaces this device's BoringLauncher layout, theme, folders, categories, and Minimal Mode setup. Third-party Android widgets are skipped by OS design.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = onApply) { Text("Apply Layout") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Dismiss") }
        }
    )
}

@Composable
fun EditPeerEndpointDialog(
    peer: PeerDevice,
    onSave: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember(peer.deviceId) { mutableStateOf(peer.customEndpoint.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Remote Endpoint (${peer.name})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Optional Tailscale IP (100.x.x.x), MagicDNS name, or WireGuard IP for remote sync outside home Wi-Fi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        error = null
                    },
                    label = { Text("IP or hostname") },
                    placeholder = { Text("100.80.12.5 or pixel-8.tailnet.ts.net") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = input.trim().takeIf { it.isNotEmpty() }
                    runCatching { onSave(trimmed) }
                        .onSuccess { onDismiss() }
                        .onFailure { error = it.message ?: "Invalid endpoint" }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
