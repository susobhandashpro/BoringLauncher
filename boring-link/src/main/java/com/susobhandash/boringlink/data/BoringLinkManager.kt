package com.susobhandash.boringlink.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.susobhandash.boringlink.core.crypto.LinkIdentityStore
import com.susobhandash.boringlink.core.model.ConnectionKind
import com.susobhandash.boringlink.core.model.LinkPreferences
import com.susobhandash.boringlink.core.model.MirroredNotificationItem
import com.susobhandash.boringlink.core.model.PeerDevice
import com.susobhandash.boringlink.core.model.PeerLiveStatus
import com.susobhandash.boringlink.core.model.PendingPairingRequest
import com.susobhandash.boringlink.core.model.TransferDirection
import com.susobhandash.boringlink.core.model.TransferKind
import com.susobhandash.boringlink.core.model.TransferRecord
import com.susobhandash.boringlink.core.model.TransferState
import com.susobhandash.boringlink.core.protocol.LinkFrameCodec
import com.susobhandash.boringlink.data.discovery.LocalAddressResolver
import com.susobhandash.boringlink.data.discovery.NsdDiscoveryManager
import com.susobhandash.boringlink.data.features.BatteryMonitor
import com.susobhandash.boringlink.data.features.CallAndSmsMonitor
import com.susobhandash.boringlink.data.features.DndSyncMonitor
import com.susobhandash.boringlink.data.features.IncomingMediaSaver
import com.susobhandash.boringlink.data.features.LinkNotificationHelper
import com.susobhandash.boringlink.data.launcher.LauncherBridgeStatus
import com.susobhandash.boringlink.data.launcher.LauncherSyncClient
import com.susobhandash.boringlink.data.store.LinkPreferencesRepository
import com.susobhandash.boringlink.data.store.PeerAndTransferStore
import com.susobhandash.boringlink.data.transport.ActivePairingSession
import com.susobhandash.boringlink.data.transport.IncomingTlsSession
import com.susobhandash.boringlink.data.transport.LinkTlsClient
import com.susobhandash.boringlink.data.transport.LinkTlsServer
import com.susobhandash.boringlink.service.LinkNotificationListener
import com.susobhandash.utilities.link.BatterySnapshot
import com.susobhandash.utilities.link.DndSnapshot
import com.susobhandash.utilities.link.LinkContract
import com.susobhandash.utilities.link.LinkEnvelope
import com.susobhandash.utilities.link.LinkMessageType
import com.susobhandash.utilities.link.LinkNetworkMode
import com.susobhandash.utilities.link.LinkNetworkPolicy
import com.susobhandash.utilities.link.LinkNotificationPolicy
import com.susobhandash.utilities.link.MirroredNotifAction
import com.susobhandash.utilities.link.PairingPayload
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.UUID

data class PendingIncomingLauncherSync(
    val id: String,
    val fromDeviceId: String,
    val fromName: String,
    val payloadBytes: ByteArray,
    val receivedAtEpochMs: Long
)

data class ResolvedEndpoint(
    val host: String,
    val port: Int,
    val kind: ConnectionKind
)

/**
 * Central application coordinator wiring TLS transport, mDNS discovery, pairing,
 * battery sync, clipboard/file/link transfer, and BoringLauncher sync.
 */
class BoringLinkManager(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val preferencesRepository = LinkPreferencesRepository(appContext)
    val identityStore = LinkIdentityStore(appContext.filesDir)
    val identity = identityStore.getOrCreateIdentity()
    val store = PeerAndTransferStore(appContext.filesDir)
    val batteryMonitor = BatteryMonitor(appContext)
    val discoveryManager = NsdDiscoveryManager(appContext, identity.deviceId)
    val launcherSyncClient = LauncherSyncClient(appContext)
    val dndSyncMonitor = DndSyncMonitor(appContext) { snap -> onLocalDndChanged(snap) }
    val callAndSmsMonitor = CallAndSmsMonitor(
        context = appContext,
        onIncomingCall = { state, number, contactName -> onIncomingCallDetected(state, number, contactName) },
        onIncomingSms = { sender, contactName, body -> onIncomingSmsDetected(sender, contactName, body) }
    )

    private val tlsClient = LinkTlsClient(identity, identityStore.keyStorePassword())

    @Volatile
    private var currentPrefs = LinkPreferences()

    @Volatile
    private var activePairingSession: ActivePairingSession? = null

    private var pendingPairingDeferred: Pair<String, CompletableDeferred<Boolean>>? = null

    private val _preferences = MutableStateFlow(currentPrefs)
    val preferences: StateFlow<LinkPreferences> = _preferences.asStateFlow()

    private val _peerStatuses = MutableStateFlow<Map<String, PeerLiveStatus>>(emptyMap())
    val peerStatuses: StateFlow<Map<String, PeerLiveStatus>> = _peerStatuses.asStateFlow()

    private val _pendingPairingRequest = MutableStateFlow<PendingPairingRequest?>(null)
    val pendingPairingRequest: StateFlow<PendingPairingRequest?> = _pendingPairingRequest.asStateFlow()

    private val _pendingLauncherSync = MutableStateFlow<PendingIncomingLauncherSync?>(null)
    val pendingLauncherSync: StateFlow<PendingIncomingLauncherSync?> = _pendingLauncherSync.asStateFlow()

    private val _launcherBridgeStatus = MutableStateFlow(
        LauncherBridgeStatus(installed = false, syncEnabled = false, signatureMatched = false)
    )
    val launcherBridgeStatus: StateFlow<LauncherBridgeStatus> = _launcherBridgeStatus.asStateFlow()

    private val _serverRunning = MutableStateFlow(false)
    val serverRunning: StateFlow<Boolean> = _serverRunning.asStateFlow()

    private val _mirroredNotifications = MutableStateFlow<List<MirroredNotificationItem>>(emptyList())
    val mirroredNotifications: StateFlow<List<MirroredNotificationItem>> = _mirroredNotifications.asStateFlow()

    private val _localDnd = MutableStateFlow(dndSyncMonitor.readCurrentSnapshot())
    val localDnd: StateFlow<DndSnapshot> = _localDnd.asStateFlow()

    @Volatile
    private var latestLocalClipForPull: String? = null

    private val tlsServer = LinkTlsServer(
        identity = identity,
        keyPassword = identityStore.keyStorePassword(),
        networkModeProvider = { currentPrefs.networkMode },
        savedEndpointsProvider = { store.allSavedEndpoints() },
        findPeerByFingerprint = { fp -> store.findPeerByFingerprint(fp) },
        activePairingSessionProvider = { activePairingSession },
        onIncomingConnection = { session -> handleIncomingSession(session) }
    )

    private var heartbeatJob: Job? = null

    init {
        scope.launch {
            preferencesRepository.preferences.collect { prefs ->
                currentPrefs = prefs
                _preferences.value = prefs
                if (_serverRunning.value) {
                    callAndSmsMonitor.syncRegistration(prefs.forwardCallsEnabled, prefs.forwardSmsEnabled)
                }
            }
        }
        scope.launch {
            refreshLauncherBridgeStatus()
        }
    }

    @Synchronized
    fun startRuntime() {
        if (_serverRunning.value) return
        batteryMonitor.start()
        dndSyncMonitor.start()
        _localDnd.value = dndSyncMonitor.readCurrentSnapshot()
        callAndSmsMonitor.syncRegistration(currentPrefs.forwardCallsEnabled, currentPrefs.forwardSmsEnabled)
        LinkNotificationListener.requestRebindIfNeeded(appContext)
        val port = tlsServer.start(scope, LinkContract.DEFAULT_PORT)
        val devName = currentPrefs.deviceName.ifBlank { LinkPreferencesRepository.defaultDeviceDisplayName() }
        discoveryManager.start(devName, port)
        _serverRunning.value = true

        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            // Observe newly discovered LAN peers to refresh battery right away
            launch {
                discoveryManager.discoveredPeers.collect { discovered ->
                    discovered.keys.forEach { id ->
                        store.findPeerById(id)?.let { peer ->
                            launch { syncBatteryWithPeer(peer) }
                        }
                    }
                }
            }
            while (isActive) {
                refreshAllPeerStatuses()
                delay(25_000)
            }
        }
    }

    @Synchronized
    fun stopRuntime() {
        heartbeatJob?.cancel()
        heartbeatJob = null
        discoveryManager.stop()
        tlsServer.stop()
        batteryMonitor.stop()
        dndSyncMonitor.stop()
        callAndSmsMonitor.stopAll()
        _serverRunning.value = false
    }

    fun syncCallSmsMonitorsNow() {
        if (_serverRunning.value) {
            callAndSmsMonitor.syncRegistration(currentPrefs.forwardCallsEnabled, currentPrefs.forwardSmsEnabled)
        }
    }

    suspend fun refreshLauncherBridgeStatus(): LauncherBridgeStatus {
        val status = launcherSyncClient.queryStatus()
        _launcherBridgeStatus.value = status
        return status
    }

    fun startPairingSession(): PairingPayload {
        if (!_serverRunning.value) {
            startRuntime()
        }
        val nonce = UUID.randomUUID().toString().replace("-", "").take(16)
        activePairingSession = ActivePairingSession(
            nonce = nonce,
            expiresAtEpochMs = System.currentTimeMillis() + 3 * 60_000L
        )
        val addrs = LocalAddressResolver.collectLocalAddresses()
        return PairingPayload(
            deviceId = identity.deviceId,
            name = currentPrefs.deviceName.ifBlank { LinkPreferencesRepository.defaultDeviceDisplayName() },
            port = tlsServer.boundPort,
            lanIps = addrs.lanIps,
            vpnIps = addrs.vpnIps,
            certFingerprint = identity.certFingerprint,
            nonce = nonce
        )
    }

    fun stopPairingSession() {
        activePairingSession = null
    }

    fun respondToPairingRequest(accept: Boolean) {
        val current = _pendingPairingRequest.value ?: return
        _pendingPairingRequest.value = null
        val pair = pendingPairingDeferred
        if (pair != null && pair.first == current.requestId) {
            pair.second.complete(accept)
        }
    }

    suspend fun pairWithPayload(
        rawInput: String,
        onPhaseUpdate: (String) -> Unit = {}
    ): Result<PeerDevice> = runCatching {
        val payload = PairingPayload.parse(rawInput)
        require(payload.deviceId != identity.deviceId) { "Cannot pair a device with itself" }
        val addrs = LocalAddressResolver.collectLocalAddresses()
        if (currentPrefs.networkMode == LinkNetworkMode.LAN_ONLY && addrs.lanIps.isEmpty()) {
            error("This device is not connected to Wi-Fi or a Hotspot. Connect to the same Wi-Fi as ${payload.name}, or switch Network Scope to Tailscale/VPN in Settings.")
        }
        val devName = currentPrefs.deviceName.ifBlank { LinkPreferencesRepository.defaultDeviceDisplayName() }
        val peer = tlsClient.requestPairing(
            payload = payload,
            localDeviceName = devName,
            localPort = tlsServer.boundPort,
            localLanIps = addrs.lanIps,
            localVpnIps = addrs.vpnIps,
            networkMode = currentPrefs.networkMode,
            onPhaseUpdate = onPhaseUpdate
        ).getOrThrow()
        store.upsertPeer(peer)
        syncBatteryWithPeer(peer)
        peer
    }

    fun unpairPeer(deviceId: String) {
        store.removePeer(deviceId)
        _peerStatuses.value = _peerStatuses.value - deviceId
    }

    fun updateCustomEndpoint(deviceId: String, endpoint: String?) {
        val cleaned = endpoint?.trim()?.takeIf { it.isNotEmpty() }
        if (cleaned != null) {
            require(LinkNetworkPolicy.isValidPeerEndpointInput(cleaned)) {
                "Enter a valid IP or Tailscale/WireGuard hostname without http://"
            }
        }
        store.updatePeerEndpoints(
            deviceId = deviceId,
            customEndpoint = cleaned,
            clearCustomEndpoint = cleaned == null
        )
    }

    suspend fun refreshAllPeerStatuses() {
        val peers = store.peers.value
        peers.forEach { peer ->
            syncBatteryWithPeer(peer)
        }
    }

    suspend fun syncBatteryWithPeer(peer: PeerDevice): Result<BatterySnapshot?> {
        val localBattery = batteryMonitor.readCurrentSnapshot()
        val localDndSnap = dndSyncMonitor.readCurrentSnapshot()
        _localDnd.value = localDndSnap
        val addrs = LocalAddressResolver.collectLocalAddresses()
        val envelope = LinkEnvelope(
            type = LinkMessageType.BATTERY_STATUS,
            msgId = UUID.randomUUID().toString(),
            fromDeviceId = identity.deviceId,
            ts = System.currentTimeMillis(),
            meta = mapOf(
                "level" to localBattery.levelPct.toString(),
                "charging" to localBattery.isCharging.toString(),
                "dnd" to if (localDndSnap.isDndOn) "1" else "0",
                "dndFilter" to localDndSnap.interruptionFilter.toString(),
                "name" to currentPrefs.deviceName.ifBlank { LinkPreferencesRepository.defaultDeviceDisplayName() },
                "port" to tlsServer.boundPort.toString(),
                "lan" to addrs.lanIps.joinToString(","),
                "vpn" to addrs.vpnIps.joinToString(",")
            )
        )
        return sendSimpleExchange(peer, envelope).map { reply ->
            val remoteLevel = reply.meta["level"]?.toIntOrNull()
            val remoteCharging = reply.meta["charging"]?.toBooleanStrictOrNull() ?: false
            val remoteDnd = reply.meta["dnd"]?.let { d ->
                DndSnapshot(
                    isDndOn = d == "1" || d.equals("true", ignoreCase = true),
                    interruptionFilter = reply.meta["dndFilter"]?.toIntOrNull() ?: 1,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            }
            val snapshot = remoteLevel?.let {
                BatterySnapshot(it, remoteCharging, System.currentTimeMillis())
            }
            if (snapshot != null || remoteDnd != null) {
                updateLiveStatus(peer.deviceId) { old ->
                    old.copy(
                        isOnline = true,
                        battery = snapshot ?: old.battery,
                        dnd = remoteDnd ?: old.dnd,
                        lastSeenEpochMs = System.currentTimeMillis()
                    )
                }
            }
            snapshot
        }
    }

    suspend fun sendTextOrLink(peer: PeerDevice, text: String): Result<Unit> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Text is empty"))
        val isLink = LinkNotificationHelper.extractHttpUrlOrNull(trimmed) != null
        val msgId = UUID.randomUUID().toString()
        val envelope = LinkEnvelope(
            type = LinkMessageType.TEXT_SHARE,
            msgId = msgId,
            fromDeviceId = identity.deviceId,
            ts = System.currentTimeMillis(),
            meta = mapOf(
                "text" to trimmed,
                "senderName" to currentPrefs.deviceName
            )
        )
        return sendSimpleExchange(peer, envelope).map {
            store.recordTransfer(
                TransferRecord(
                    id = msgId,
                    peerDeviceId = peer.deviceId,
                    peerName = peer.name,
                    direction = TransferDirection.OUTGOING,
                    kind = if (isLink) TransferKind.LINK else TransferKind.TEXT,
                    title = if (isLink) "Link sent" else "Text sent",
                    detail = trimmed.take(240),
                    state = TransferState.COMPLETED
                )
            )
        }
    }

    suspend fun sendClipboard(peer: PeerDevice, text: String): Result<Unit> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Clipboard is empty"))
        latestLocalClipForPull = trimmed
        val msgId = UUID.randomUUID().toString()
        val envelope = LinkEnvelope(
            type = LinkMessageType.CLIPBOARD_PUSH,
            msgId = msgId,
            fromDeviceId = identity.deviceId,
            ts = System.currentTimeMillis(),
            meta = mapOf(
                "text" to trimmed,
                "senderName" to currentPrefs.deviceName
            )
        )
        return sendSimpleExchange(peer, envelope).map {
            store.recordTransfer(
                TransferRecord(
                    id = msgId,
                    peerDeviceId = peer.deviceId,
                    peerName = peer.name,
                    direction = TransferDirection.OUTGOING,
                    kind = TransferKind.CLIPBOARD,
                    title = "Clipboard pushed",
                    detail = trimmed.take(240),
                    state = TransferState.COMPLETED
                )
            )
        }
    }

    suspend fun pullClipboardFromPeer(peer: PeerDevice): Result<String> {
        val msgId = UUID.randomUUID().toString()
        val envelope = LinkEnvelope(
            type = LinkMessageType.CLIPBOARD_PULL_REQ,
            msgId = msgId,
            fromDeviceId = identity.deviceId,
            ts = System.currentTimeMillis()
        )
        return sendSimpleExchange(peer, envelope).map { reply ->
            val text = reply.meta["text"].orEmpty()
            if (text.isNotEmpty()) {
                LinkNotificationHelper.writeClipboard(appContext, text)
                updateLiveStatus(peer.deviceId) { it.copy(lastClipboardPreview = text.take(120)) }
                store.recordTransfer(
                    TransferRecord(
                        id = msgId,
                        peerDeviceId = peer.deviceId,
                        peerName = peer.name,
                        direction = TransferDirection.INCOMING,
                        kind = TransferKind.CLIPBOARD,
                        title = "Clipboard pulled",
                        detail = text.take(240),
                        state = TransferState.COMPLETED
                    )
                )
            }
            text
        }
    }

    suspend fun sendFiles(peer: PeerDevice, uris: List<Uri>): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            require(uris.isNotEmpty()) { "No files selected" }
            var sentCount = 0
            for (uri in uris) {
                sendSingleFile(peer, uri).getOrThrow()
                sentCount++
            }
            sentCount
        }
    }

    private suspend fun sendSingleFile(peer: PeerDevice, uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = appContext.contentResolver
            var displayName = "shared_file"
            var sizeBytes = -1L
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) displayName = c.getString(nameIdx)?.takeIf { it.isNotBlank() } ?: displayName
                    if (sizeIdx >= 0 && !c.isNull(sizeIdx)) sizeBytes = c.getLong(sizeIdx)
                }
            }
            val mimeType = resolver.getType(uri) ?: "application/octet-stream"
            val msgId = UUID.randomUUID().toString()

            var tempCacheCopy: File? = null
            val payloadLength: Long
            if (sizeBytes >= 0L) {
                payloadLength = sizeBytes
            } else {
                val tmp = File(appContext.cacheDir, "send_$msgId.tmp")
                resolver.openInputStream(uri)?.use { input ->
                    tmp.outputStream().use { out -> input.copyTo(out) }
                } ?: error("Unable to open file $displayName")
                tempCacheCopy = tmp
                payloadLength = tmp.length()
            }

            try {
                store.recordTransfer(
                    TransferRecord(
                        id = msgId,
                        peerDeviceId = peer.deviceId,
                        peerName = peer.name,
                        direction = TransferDirection.OUTGOING,
                        kind = TransferKind.FILE,
                        title = displayName,
                        detail = "Sending to ${peer.name}...",
                        bytesTransferred = 0L,
                        totalBytes = payloadLength,
                        state = TransferState.IN_PROGRESS
                    )
                )

                val envelope = LinkEnvelope(
                    type = LinkMessageType.FILE_OFFER,
                    msgId = msgId,
                    fromDeviceId = identity.deviceId,
                    ts = System.currentTimeMillis(),
                    payloadBytes = payloadLength,
                    meta = mapOf(
                        "fileName" to displayName,
                        "mimeType" to mimeType,
                        "senderName" to currentPrefs.deviceName
                    )
                )

                val endpoint = resolveReachableCandidates(peer).firstOrNull()
                    ?: error("${peer.name} is unreachable under ${currentPrefs.networkMode.label}")

                val savedHosts = store.allSavedEndpoints()
                tlsClient.withPeerConnection(
                    host = endpoint.host,
                    port = endpoint.port,
                    expectedFingerprint = peer.certFingerprint,
                    networkMode = currentPrefs.networkMode,
                    explicitlySavedHosts = savedHosts,
                    timeoutMs = 10_000
                ) { input, output ->
                    val stream = tempCacheCopy?.inputStream()
                        ?: resolver.openInputStream(uri)
                        ?: error("Unable to read $displayName")
                    stream.use { payloadIn ->
                        LinkFrameCodec.writeFrameStreaming(output, envelope, payloadIn)
                    }
                    val ack = LinkFrameCodec.readHeaderOrNull(input)
                        ?: error("No confirmation received from ${peer.name}")
                    if (ack.type == LinkMessageType.ERROR) {
                        error(ack.meta["message"] ?: "Transfer failed on ${peer.name}")
                    }
                    updateEndpointSuccess(peer.deviceId, endpoint)
                }.getOrThrow()

                store.recordTransfer(
                    TransferRecord(
                        id = msgId,
                        peerDeviceId = peer.deviceId,
                        peerName = peer.name,
                        direction = TransferDirection.OUTGOING,
                        kind = TransferKind.FILE,
                        title = displayName,
                        detail = "Sent (${formatBytes(payloadLength)})",
                        bytesTransferred = payloadLength,
                        totalBytes = payloadLength,
                        state = TransferState.COMPLETED
                    )
                )
            } catch (t: Throwable) {
                store.recordTransfer(
                    TransferRecord(
                        id = msgId,
                        peerDeviceId = peer.deviceId,
                        peerName = peer.name,
                        direction = TransferDirection.OUTGOING,
                        kind = TransferKind.FILE,
                        title = displayName,
                        detail = t.message ?: "Failed",
                        totalBytes = payloadLength,
                        state = TransferState.FAILED
                    )
                )
                throw t
            } finally {
                tempCacheCopy?.delete()
            }
        }
    }

    suspend fun pushLauncherLayoutToPeer(peer: PeerDevice): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = launcherSyncClient.exportBackupPayload().getOrThrow()
            val msgId = UUID.randomUUID().toString()
            val envelope = LinkEnvelope(
                type = LinkMessageType.LAUNCHER_SYNC_PUSH,
                msgId = msgId,
                fromDeviceId = identity.deviceId,
                ts = System.currentTimeMillis(),
                payloadBytes = payload.size.toLong(),
                meta = mapOf("senderName" to currentPrefs.deviceName)
            )
            val reply = sendPayloadExchange(peer, envelope, payload).getOrThrow()
            val summary = reply.meta["summary"] ?: "Delivered backup to ${peer.name} for confirmation"
            store.recordTransfer(
                TransferRecord(
                    id = msgId,
                    peerDeviceId = peer.deviceId,
                    peerName = peer.name,
                    direction = TransferDirection.OUTGOING,
                    kind = TransferKind.LAUNCHER_SYNC,
                    title = "BoringLauncher layout pushed",
                    detail = summary,
                    bytesTransferred = payload.size.toLong(),
                    totalBytes = payload.size.toLong(),
                    state = TransferState.COMPLETED
                )
            )
            summary
        }
    }

    suspend fun pullLauncherLayoutFromPeer(peer: PeerDevice): Result<PendingIncomingLauncherSync> = withContext(Dispatchers.IO) {
        runCatching {
            val msgId = UUID.randomUUID().toString()
            val req = LinkEnvelope(
                type = LinkMessageType.LAUNCHER_SYNC_PULL_REQ,
                msgId = msgId,
                fromDeviceId = identity.deviceId,
                ts = System.currentTimeMillis()
            )
            val endpointList = resolveReachableCandidates(peer)
            require(endpointList.isNotEmpty()) { "${peer.name} has no reachable endpoint under ${currentPrefs.networkMode.label}" }
            val savedHosts = store.allSavedEndpoints()
            var lastErr: Throwable? = null
            for (ep in endpointList) {
                val res = tlsClient.withPeerConnection(
                    host = ep.host,
                    port = ep.port,
                    expectedFingerprint = peer.certFingerprint,
                    networkMode = currentPrefs.networkMode,
                    explicitlySavedHosts = savedHosts
                ) { input, output ->
                    LinkFrameCodec.writeHeader(output, req)
                    val header = LinkFrameCodec.readHeaderOrNull(input) ?: error("No response from ${peer.name}")
                    if (header.type == LinkMessageType.ERROR) {
                        error(header.meta["message"] ?: "Remote pull denied")
                    }
                    require(header.type == LinkMessageType.LAUNCHER_SYNC_RES) {
                        "Unexpected reply: ${header.type}"
                    }
                    val bytes = LinkFrameCodec.readPayloadBytes(input, header.payloadBytes)
                    updateEndpointSuccess(peer.deviceId, ep)
                    PendingIncomingLauncherSync(
                        id = msgId,
                        fromDeviceId = peer.deviceId,
                        fromName = peer.name,
                        payloadBytes = bytes,
                        receivedAtEpochMs = System.currentTimeMillis()
                    )
                }
                if (res.isSuccess) {
                    val pending = res.getOrThrow()
                    _pendingLauncherSync.value = pending
                    return@runCatching pending
                }
                lastErr = res.exceptionOrNull()
            }
            throw (lastErr ?: IllegalStateException("Unable to reach ${peer.name}"))
        }
    }

    suspend fun applyPendingLauncherSync(): Result<String> {
        val pending = _pendingLauncherSync.value
            ?: return Result.failure(IllegalStateException("No pending layout sync"))
        val res = launcherSyncClient.importBackupPayload(pending.payloadBytes)
        if (res.isSuccess) {
            _pendingLauncherSync.value = null
            store.recordTransfer(
                TransferRecord(
                    id = pending.id,
                    peerDeviceId = pending.fromDeviceId,
                    peerName = pending.fromName,
                    direction = TransferDirection.INCOMING,
                    kind = TransferKind.LAUNCHER_SYNC,
                    title = "BoringLauncher layout applied",
                    detail = res.getOrNull().orEmpty(),
                    bytesTransferred = pending.payloadBytes.size.toLong(),
                    totalBytes = pending.payloadBytes.size.toLong(),
                    state = TransferState.COMPLETED
                )
            )
        }
        return res
    }

    fun dismissPendingLauncherSync() {
        _pendingLauncherSync.value = null
    }

    fun onLocalNotificationPosted(
        sourceKey: String,
        packageName: String,
        appName: String,
        title: String,
        text: String,
        actions: List<MirroredNotifAction>,
        iconBase64: String?,
        postedAtEpochMs: Long
    ) {
        if (!currentPrefs.mirrorNotificationsOutgoing) return
        val peers = store.peers.value
        if (peers.isEmpty()) return
        val meta = LinkedHashMap<String, String>().apply {
            put("key", sourceKey)
            put("pkg", packageName)
            put("appName", appName)
            put("title", title.take(300))
            put("text", text.take(2000))
            put("postedAt", postedAtEpochMs.toString())
            if (actions.isNotEmpty()) put("actions", MirroredNotifAction.encodeList(actions))
            if (!iconBase64.isNullOrBlank()) put("iconB64", iconBase64)
        }
        val envelope = LinkEnvelope(
            type = LinkMessageType.NOTIF_POST,
            msgId = UUID.randomUUID().toString(),
            fromDeviceId = identity.deviceId,
            ts = System.currentTimeMillis(),
            meta = meta
        )
        peers.forEach { peer ->
            scope.launch { sendSimpleExchange(peer, envelope) }
        }
    }

    fun onLocalNotificationRemoved(sourceKey: String, packageName: String) {
        if (!currentPrefs.mirrorNotificationsOutgoing) return
        val peers = store.peers.value
        if (peers.isEmpty()) return
        val envelope = LinkEnvelope(
            type = LinkMessageType.NOTIF_REMOVE,
            msgId = UUID.randomUUID().toString(),
            fromDeviceId = identity.deviceId,
            ts = System.currentTimeMillis(),
            meta = mapOf("key" to sourceKey, "pkg" to packageName)
        )
        peers.forEach { peer ->
            scope.launch { sendSimpleExchange(peer, envelope) }
        }
    }

    suspend fun triggerRemoteNotifAction(
        peerDeviceId: String,
        sourceKey: String,
        actionId: String,
        replyText: String?
    ): Result<Unit> {
        if (actionId == LinkNotificationPolicy.ACTION_DISMISS_ID) {
            removeMirroredNotification(peerDeviceId, sourceKey)
        }
        val peer = store.findPeerById(peerDeviceId)
            ?: return Result.failure(IllegalArgumentException("Peer not found"))
        val meta = LinkedHashMap<String, String>().apply {
            put("key", sourceKey)
            put("actionId", actionId)
            if (!replyText.isNullOrBlank()) put("replyText", replyText)
        }
        val env = LinkEnvelope(
            type = LinkMessageType.NOTIF_ACTION,
            msgId = UUID.randomUUID().toString(),
            fromDeviceId = identity.deviceId,
            ts = System.currentTimeMillis(),
            meta = meta
        )
        return sendSimpleExchange(peer, env).map { }
    }

    fun onLocalDndChanged(snapshot: DndSnapshot) {
        _localDnd.value = snapshot
        if (!currentPrefs.dndSyncEnabled) return
        val peers = store.peers.value
        if (peers.isEmpty()) return
        val env = LinkEnvelope(
            type = LinkMessageType.DND_STATE,
            msgId = UUID.randomUUID().toString(),
            fromDeviceId = identity.deviceId,
            ts = System.currentTimeMillis(),
            meta = mapOf(
                "dnd" to if (snapshot.isDndOn) "1" else "0",
                "dndFilter" to snapshot.interruptionFilter.toString()
            )
        )
        peers.forEach { peer ->
            scope.launch { sendSimpleExchange(peer, env) }
        }
    }

    suspend fun sendDndSetToPeer(peer: PeerDevice, enableDnd: Boolean): Result<DndSnapshot> {
        val env = LinkEnvelope(
            type = LinkMessageType.DND_SET,
            msgId = UUID.randomUUID().toString(),
            fromDeviceId = identity.deviceId,
            ts = System.currentTimeMillis(),
            meta = mapOf("dnd" to if (enableDnd) "1" else "0")
        )
        return sendSimpleExchange(peer, env).map { reply ->
            val snap = DndSnapshot(
                isDndOn = reply.meta["dnd"] == "1" || enableDnd,
                interruptionFilter = reply.meta["dndFilter"]?.toIntOrNull() ?: 1,
                updatedAtEpochMs = System.currentTimeMillis()
            )
            updateLiveStatus(peer.deviceId) { it.copy(dnd = snap) }
            snap
        }
    }

    private fun onIncomingCallDetected(state: String, rawNumber: String?, contactName: String?) {
        if (!currentPrefs.forwardCallsEnabled) return
        val peers = store.peers.value
        if (peers.isEmpty()) return
        val meta = LinkedHashMap<String, String>().apply {
            put("state", state)
            if (!rawNumber.isNullOrBlank()) put("number", rawNumber)
            if (!contactName.isNullOrBlank()) put("contactName", contactName)
        }
        val env = LinkEnvelope(
            type = LinkMessageType.CALL_ALERT,
            msgId = UUID.randomUUID().toString(),
            fromDeviceId = identity.deviceId,
            ts = System.currentTimeMillis(),
            meta = meta
        )
        peers.forEach { peer ->
            scope.launch { sendSimpleExchange(peer, env) }
        }
    }

    private fun onIncomingSmsDetected(sender: String, contactName: String?, body: String) {
        if (!currentPrefs.forwardSmsEnabled) return
        val peers = store.peers.value
        if (peers.isEmpty()) return
        val otp = LinkNotificationPolicy.extractOtpCandidate(body)
        val meta = LinkedHashMap<String, String>().apply {
            put("sender", sender)
            if (!contactName.isNullOrBlank()) put("contactName", contactName)
            put("body", body.take(2000))
            if (!otp.isNullOrBlank()) put("otp", otp)
        }
        val env = LinkEnvelope(
            type = LinkMessageType.SMS_ALERT,
            msgId = UUID.randomUUID().toString(),
            fromDeviceId = identity.deviceId,
            ts = System.currentTimeMillis(),
            meta = meta
        )
        peers.forEach { peer ->
            scope.launch { sendSimpleExchange(peer, env) }
        }
    }

    private fun removeMirroredNotification(peerDeviceId: String, sourceKey: String) {
        _mirroredNotifications.value = _mirroredNotifications.value.filterNot {
            it.peerDeviceId == peerDeviceId && it.sourceKey == sourceKey
        }
        LinkNotificationHelper.cancelMirroredNotification(appContext, peerDeviceId, sourceKey)
    }

    private suspend fun handleIncomingSession(session: IncomingTlsSession) {
        val env = session.envelope
        if (session.isPairingSessionMatch && env.type == LinkMessageType.HELLO) {
            handleIncomingPairing(session)
            return
        }
        val peer = session.pairedPeer ?: run {
            sendError(session, "Unpaired peer")
            return
        }

        // Update peer's latest reachable address quietly
        store.updatePeerEndpoints(deviceId = peer.deviceId, lastKnownIp = session.remoteIp)
        val kind = endpointKindForIp(session.remoteIp)
        updateLiveStatus(peer.deviceId) { old ->
            old.copy(
                isOnline = true,
                connectionKind = kind,
                activeHost = session.remoteIp,
                activePort = peer.port,
                lastSeenEpochMs = System.currentTimeMillis()
            )
        }

        when (env.type) {
            LinkMessageType.PING -> {
                sendAck(session, mapOf("name" to currentPrefs.deviceName))
            }

            LinkMessageType.BATTERY_STATUS -> {
                val remoteLevel = env.meta["level"]?.toIntOrNull()
                val remoteCharging = env.meta["charging"]?.toBooleanStrictOrNull() ?: false
                val remotePort = env.meta["port"]?.toIntOrNull()
                val remoteLan = env.meta["lan"]?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }
                val remoteVpn = env.meta["vpn"]?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }
                store.updatePeerEndpoints(
                    deviceId = peer.deviceId,
                    name = env.meta["name"],
                    port = remotePort,
                    lanIps = remoteLan?.takeIf { it.isNotEmpty() },
                    vpnIps = remoteVpn?.takeIf { it.isNotEmpty() },
                    lastKnownIp = session.remoteIp
                )
                if (remoteLevel != null) {
                    val remoteDnd = env.meta["dnd"]?.let { d ->
                        DndSnapshot(
                            isDndOn = d == "1" || d.equals("true", ignoreCase = true),
                            interruptionFilter = env.meta["dndFilter"]?.toIntOrNull() ?: 1,
                            updatedAtEpochMs = System.currentTimeMillis()
                        )
                    }
                    updateLiveStatus(peer.deviceId) { old ->
                        old.copy(
                            isOnline = true,
                            battery = BatterySnapshot(remoteLevel, remoteCharging, System.currentTimeMillis()),
                            dnd = remoteDnd ?: old.dnd,
                            lastSeenEpochMs = System.currentTimeMillis()
                        )
                    }
                }
                val mine = batteryMonitor.readCurrentSnapshot()
                val myDnd = dndSyncMonitor.readCurrentSnapshot()
                _localDnd.value = myDnd
                sendAck(
                    session,
                    mapOf(
                        "level" to mine.levelPct.toString(),
                        "charging" to mine.isCharging.toString(),
                        "dnd" to if (myDnd.isDndOn) "1" else "0",
                        "dndFilter" to myDnd.interruptionFilter.toString()
                    )
                )
            }

            LinkMessageType.TEXT_SHARE -> {
                val text = env.meta["text"].orEmpty()
                val isLink = LinkNotificationHelper.extractHttpUrlOrNull(text) != null
                store.recordTransfer(
                    TransferRecord(
                        id = env.msgId,
                        peerDeviceId = peer.deviceId,
                        peerName = peer.name,
                        direction = TransferDirection.INCOMING,
                        kind = if (isLink) TransferKind.LINK else TransferKind.TEXT,
                        title = if (isLink) "Link from ${peer.name}" else "Text from ${peer.name}",
                        detail = text.take(240),
                        state = TransferState.COMPLETED
                    )
                )
                LinkNotificationHelper.showIncomingTextOrLink(appContext, peer.name, text, isClipboard = false)
                sendAck(session)
            }

            LinkMessageType.CLIPBOARD_PUSH -> {
                val text = env.meta["text"].orEmpty()
                updateLiveStatus(peer.deviceId) { it.copy(lastClipboardPreview = text.take(120)) }
                if (currentPrefs.autoWriteIncomingClipboard && text.isNotEmpty()) {
                    LinkNotificationHelper.writeClipboard(appContext, text)
                }
                store.recordTransfer(
                    TransferRecord(
                        id = env.msgId,
                        peerDeviceId = peer.deviceId,
                        peerName = peer.name,
                        direction = TransferDirection.INCOMING,
                        kind = TransferKind.CLIPBOARD,
                        title = "Clipboard from ${peer.name}",
                        detail = text.take(240),
                        state = TransferState.COMPLETED
                    )
                )
                LinkNotificationHelper.showIncomingTextOrLink(appContext, peer.name, text, isClipboard = true)
                sendAck(session)
            }

            LinkMessageType.CLIPBOARD_PULL_REQ -> {
                val clip = latestLocalClipForPull.orEmpty()
                val reply = LinkEnvelope(
                    type = LinkMessageType.CLIPBOARD_PULL_RES,
                    msgId = env.msgId,
                    fromDeviceId = identity.deviceId,
                    ts = System.currentTimeMillis(),
                    meta = mapOf("text" to clip)
                )
                LinkFrameCodec.writeHeader(session.output, reply)
            }

            LinkMessageType.FILE_OFFER -> {
                val fileName = env.meta["fileName"] ?: "shared_file"
                val mime = env.meta["mimeType"] ?: "application/octet-stream"
                store.recordTransfer(
                    TransferRecord(
                        id = env.msgId,
                        peerDeviceId = peer.deviceId,
                        peerName = peer.name,
                        direction = TransferDirection.INCOMING,
                        kind = TransferKind.FILE,
                        title = fileName,
                        detail = "Receiving from ${peer.name}...",
                        totalBytes = env.payloadBytes,
                        state = TransferState.IN_PROGRESS
                    )
                )
                val saved = IncomingMediaSaver.saveStreamToDownloads(
                    context = appContext,
                    rawFileName = fileName,
                    mimeType = mime,
                    expectedBytes = env.payloadBytes,
                    inputStream = session.input
                )
                if (saved.isSuccess) {
                    val info = saved.getOrThrow()
                    store.recordTransfer(
                        TransferRecord(
                            id = env.msgId,
                            peerDeviceId = peer.deviceId,
                            peerName = peer.name,
                            direction = TransferDirection.INCOMING,
                            kind = TransferKind.FILE,
                            title = info.displayName,
                            detail = "Saved to Downloads/BoringLink (${formatBytes(info.bytesWritten)})",
                            bytesTransferred = info.bytesWritten,
                            totalBytes = info.bytesWritten,
                            savedUri = info.uri.toString(),
                            state = TransferState.COMPLETED
                        )
                    )
                    LinkNotificationHelper.showFileCompleted(appContext, peer.name, info.displayName, info.uri, mime)
                    sendAck(session)
                } else {
                    val errMsg = saved.exceptionOrNull()?.message ?: "Save failed"
                    store.recordTransfer(
                        TransferRecord(
                            id = env.msgId,
                            peerDeviceId = peer.deviceId,
                            peerName = peer.name,
                            direction = TransferDirection.INCOMING,
                            kind = TransferKind.FILE,
                            title = fileName,
                            detail = errMsg,
                            totalBytes = env.payloadBytes,
                            state = TransferState.FAILED
                        )
                    )
                    sendError(session, errMsg)
                }
            }

            LinkMessageType.LAUNCHER_SYNC_PUSH -> {
                val payload = LinkFrameCodec.readPayloadBytes(session.input, env.payloadBytes)
                _pendingLauncherSync.value = PendingIncomingLauncherSync(
                    id = env.msgId,
                    fromDeviceId = peer.deviceId,
                    fromName = peer.name,
                    payloadBytes = payload,
                    receivedAtEpochMs = System.currentTimeMillis()
                )
                store.recordTransfer(
                    TransferRecord(
                        id = env.msgId,
                        peerDeviceId = peer.deviceId,
                        peerName = peer.name,
                        direction = TransferDirection.INCOMING,
                        kind = TransferKind.LAUNCHER_SYNC,
                        title = "BoringLauncher layout received",
                        detail = "Ready in BoringLink to review & apply",
                        bytesTransferred = payload.size.toLong(),
                        totalBytes = payload.size.toLong(),
                        state = TransferState.COMPLETED
                    )
                )
                LinkNotificationHelper.showLauncherSyncPrompt(appContext, peer.name)
                sendAck(session, mapOf("summary" to "Received on ${currentPrefs.deviceName}; tap notification to apply"))
            }

            LinkMessageType.LAUNCHER_SYNC_PULL_REQ -> {
                val exported = launcherSyncClient.exportBackupPayload()
                if (exported.isFailure) {
                    sendError(session, exported.exceptionOrNull()?.message ?: "Launcher sync unavailable")
                    return
                }
                val bytes = exported.getOrThrow()
                val res = LinkEnvelope(
                    type = LinkMessageType.LAUNCHER_SYNC_RES,
                    msgId = env.msgId,
                    fromDeviceId = identity.deviceId,
                    ts = System.currentTimeMillis(),
                    payloadBytes = bytes.size.toLong()
                )
                LinkFrameCodec.writeFrameWithBytes(session.output, res, bytes)
            }

            LinkMessageType.NOTIF_POST -> {
                if (!currentPrefs.mirrorNotificationsIncoming) {
                    sendAck(session)
                    return
                }
                val sourceKey = env.meta["key"]?.takeIf { it.isNotBlank() } ?: env.msgId
                val pkg = env.meta["pkg"].orEmpty()
                val appName = env.meta["appName"]?.takeIf { it.isNotBlank() } ?: pkg
                val title = env.meta["title"].orEmpty()
                val text = env.meta["text"].orEmpty()
                val postedAt = env.meta["postedAt"]?.toLongOrNull() ?: env.ts
                val actions = MirroredNotifAction.decodeList(env.meta["actions"])
                val iconB64 = env.meta["iconB64"]

                val item = MirroredNotificationItem(
                    peerDeviceId = peer.deviceId,
                    peerName = peer.name,
                    sourceKey = sourceKey,
                    packageName = pkg,
                    appName = appName,
                    title = title,
                    text = text,
                    actions = actions,
                    iconBase64 = iconB64,
                    postedAtEpochMs = postedAt
                )
                _mirroredNotifications.value = (
                    listOf(item) + _mirroredNotifications.value.filterNot { it.compositeId == item.compositeId }
                    ).take(60)
                LinkNotificationHelper.showMirroredNotification(appContext, item)
                sendAck(session)
            }

            LinkMessageType.NOTIF_REMOVE -> {
                val sourceKey = env.meta["key"].orEmpty()
                if (sourceKey.isNotEmpty()) {
                    removeMirroredNotification(peer.deviceId, sourceKey)
                }
                sendAck(session)
            }

            LinkMessageType.NOTIF_ACTION -> {
                val sourceKey = env.meta["key"].orEmpty()
                val actionId = env.meta["actionId"].orEmpty()
                val replyText = env.meta["replyText"]
                val ok = if (sourceKey.isNotEmpty() && actionId.isNotEmpty()) {
                    LinkNotificationListener.executeRemoteAction(sourceKey, actionId, replyText)
                } else false
                if (ok) sendAck(session) else sendError(session, "Notification action unavailable or expired")
            }

            LinkMessageType.DND_STATE -> {
                val isDndOn = env.meta["dnd"] == "1" || env.meta["dnd"].equals("true", ignoreCase = true)
                val filter = env.meta["dndFilter"]?.toIntOrNull() ?: 1
                updateLiveStatus(peer.deviceId) {
                    it.copy(dnd = DndSnapshot(isDndOn = isDndOn, interruptionFilter = filter, updatedAtEpochMs = System.currentTimeMillis()))
                }
                if (currentPrefs.dndSyncEnabled) {
                    dndSyncMonitor.applyRemoteDnd(isDndOn, filter)
                    _localDnd.value = dndSyncMonitor.readCurrentSnapshot()
                }
                sendAck(session)
            }

            LinkMessageType.DND_SET -> {
                val isDndOn = env.meta["dnd"] == "1" || env.meta["dnd"].equals("true", ignoreCase = true)
                if (!currentPrefs.dndSyncEnabled) {
                    sendError(session, "DND sync is disabled on ${currentPrefs.deviceName}")
                    return
                }
                val applied = dndSyncMonitor.applyRemoteDnd(isDndOn)
                val nowSnap = dndSyncMonitor.readCurrentSnapshot()
                _localDnd.value = nowSnap
                if (applied) {
                    sendAck(
                        session,
                        mapOf(
                            "dnd" to if (nowSnap.isDndOn) "1" else "0",
                            "dndFilter" to nowSnap.interruptionFilter.toString()
                        )
                    )
                } else {
                    sendError(session, "Grant Do Not Disturb access on ${currentPrefs.deviceName}")
                }
            }

            LinkMessageType.CALL_ALERT -> {
                if (!currentPrefs.receiveCallSmsAlertsEnabled) {
                    sendAck(session)
                    return
                }
                val state = env.meta["state"] ?: "RINGING"
                val number = env.meta["number"]
                val contactName = env.meta["contactName"]
                LinkNotificationHelper.showIncomingCallAlert(
                    context = appContext,
                    peerDeviceId = peer.deviceId,
                    peerName = peer.name,
                    state = state,
                    number = number,
                    contactName = contactName
                )
                if (state == "RINGING") {
                    val caller = listOfNotNull(contactName, number).joinToString(" • ").ifBlank { "Incoming call" }
                    store.recordTransfer(
                        TransferRecord(
                            id = env.msgId,
                            peerDeviceId = peer.deviceId,
                            peerName = peer.name,
                            direction = TransferDirection.INCOMING,
                            kind = TransferKind.CALL,
                            title = "Call on ${peer.name}",
                            detail = caller,
                            state = TransferState.COMPLETED
                        )
                    )
                }
                sendAck(session)
            }

            LinkMessageType.SMS_ALERT -> {
                if (!currentPrefs.receiveCallSmsAlertsEnabled) {
                    sendAck(session)
                    return
                }
                val sender = env.meta["sender"] ?: "Unknown"
                val contactName = env.meta["contactName"]
                val body = env.meta["body"].orEmpty()
                val otp = env.meta["otp"] ?: LinkNotificationPolicy.extractOtpCandidate(body)
                val senderDisplay = if (!contactName.isNullOrBlank()) "$contactName ($sender)" else sender
                LinkNotificationHelper.showIncomingSmsAlert(
                    context = appContext,
                    peerName = peer.name,
                    senderDisplay = senderDisplay,
                    body = body,
                    otpCode = otp
                )
                store.recordTransfer(
                    TransferRecord(
                        id = env.msgId,
                        peerDeviceId = peer.deviceId,
                        peerName = peer.name,
                        direction = TransferDirection.INCOMING,
                        kind = TransferKind.SMS,
                        title = "SMS from $senderDisplay",
                        detail = if (!otp.isNullOrBlank()) "OTP: $otp • $body" else body,
                        state = TransferState.COMPLETED
                    )
                )
                sendAck(session)
            }

            else -> sendError(session, "Unsupported message type ${env.type}")
        }
    }

    private suspend fun handleIncomingPairing(session: IncomingTlsSession) {
        val activeSession = activePairingSession
        val env = session.envelope
        val suppliedNonce = env.meta["pairingNonce"].orEmpty()
        if (activeSession == null ||
            activeSession.expiresAtEpochMs < System.currentTimeMillis() ||
            activeSession.nonce != suppliedNonce
        ) {
            sendError(session, "Pairing session expired or nonce mismatch")
            return
        }

        val reqId = UUID.randomUUID().toString()
        val remoteName = env.meta["name"]?.takeIf { it.isNotBlank() } ?: "Android Device"
        val remotePort = env.meta["port"]?.toIntOrNull() ?: LinkContract.DEFAULT_PORT
        val remoteLan = env.meta["lan"]?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
        val remoteVpn = env.meta["vpn"]?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
        val code = PairingPayload.shortVerificationCode(identity.certFingerprint, session.remoteCertFingerprint)

        val deferred = CompletableDeferred<Boolean>()
        pendingPairingDeferred = reqId to deferred
        _pendingPairingRequest.value = PendingPairingRequest(
            requestId = reqId,
            remoteDeviceId = env.fromDeviceId,
            remoteName = remoteName,
            remoteIp = session.remoteIp,
            remotePort = remotePort,
            remoteCertFingerprint = session.remoteCertFingerprint,
            verificationCode = code
        )

        val accepted = withTimeoutOrNull(42_000L) { deferred.await() } ?: false
        if (_pendingPairingRequest.value?.requestId == reqId) {
            _pendingPairingRequest.value = null
        }
        pendingPairingDeferred = null

        if (!accepted) {
            sendError(session, "Pairing declined on ${currentPrefs.deviceName}")
            return
        }

        val peer = PeerDevice(
            deviceId = env.fromDeviceId,
            name = remoteName,
            certFingerprint = session.remoteCertFingerprint,
            port = remotePort,
            lanIps = (listOf(session.remoteIp) + remoteLan).distinct(),
            vpnIps = remoteVpn,
            lastKnownIp = session.remoteIp
        )
        store.upsertPeer(peer)
        activePairingSession = null

        val addrs = LocalAddressResolver.collectLocalAddresses()
        sendAck(
            session,
            mapOf(
                "accepted" to "true",
                "name" to currentPrefs.deviceName,
                "port" to tlsServer.boundPort.toString(),
                "lan" to addrs.lanIps.joinToString(","),
                "vpn" to addrs.vpnIps.joinToString(",")
            )
        )
    }

    private suspend fun sendSimpleExchange(peer: PeerDevice, envelope: LinkEnvelope): Result<LinkEnvelope> {
        val candidates = resolveReachableCandidates(peer)
        if (candidates.isEmpty()) {
            markPeerOffline(peer.deviceId)
            return Result.failure(IllegalStateException("${peer.name} has no reachable IP under ${currentPrefs.networkMode.label}"))
        }
        val savedHosts = store.allSavedEndpoints()
        var lastError: Throwable? = null
        for (ep in candidates) {
            val attempt = tlsClient.withPeerConnection(
                host = ep.host,
                port = ep.port,
                expectedFingerprint = peer.certFingerprint,
                networkMode = currentPrefs.networkMode,
                explicitlySavedHosts = savedHosts
            ) { input, output ->
                LinkFrameCodec.writeHeader(output, envelope)
                val reply = LinkFrameCodec.readHeaderOrNull(input) ?: error("Connection closed")
                if (reply.type == LinkMessageType.ERROR) {
                    error(reply.meta["message"] ?: "Remote error")
                }
                updateEndpointSuccess(peer.deviceId, ep)
                reply
            }
            if (attempt.isSuccess) return attempt
            lastError = attempt.exceptionOrNull()
        }
        markPeerOffline(peer.deviceId)
        return Result.failure(lastError ?: IllegalStateException("Unable to reach ${peer.name}"))
    }

    private suspend fun sendPayloadExchange(
        peer: PeerDevice,
        envelope: LinkEnvelope,
        payload: ByteArray
    ): Result<LinkEnvelope> {
        val candidates = resolveReachableCandidates(peer)
        if (candidates.isEmpty()) {
            return Result.failure(IllegalStateException("${peer.name} is offline"))
        }
        val savedHosts = store.allSavedEndpoints()
        var lastError: Throwable? = null
        for (ep in candidates) {
            val attempt = tlsClient.withPeerConnection(
                host = ep.host,
                port = ep.port,
                expectedFingerprint = peer.certFingerprint,
                networkMode = currentPrefs.networkMode,
                explicitlySavedHosts = savedHosts
            ) { input, output ->
                LinkFrameCodec.writeFrameWithBytes(output, envelope, payload)
                val reply = LinkFrameCodec.readHeaderOrNull(input) ?: error("Connection closed")
                if (reply.type == LinkMessageType.ERROR) {
                    error(reply.meta["message"] ?: "Remote error")
                }
                updateEndpointSuccess(peer.deviceId, ep)
                reply
            }
            if (attempt.isSuccess) return attempt
            lastError = attempt.exceptionOrNull()
        }
        return Result.failure(lastError ?: IllegalStateException("Unable to reach ${peer.name}"))
    }

    private fun resolveReachableCandidates(peer: PeerDevice): List<ResolvedEndpoint> {
        val mode = currentPrefs.networkMode
        val saved = store.allSavedEndpoints()
        val list = ArrayList<ResolvedEndpoint>()

        // 1. Live mDNS discovered endpoint takes highest priority
        discoveryManager.discoveredPeers.value[peer.deviceId]?.let { disc ->
            list.add(ResolvedEndpoint(disc.host, disc.port, ConnectionKind.LAN))
        }
        // 2. Last known IP & LAN hints
        peer.lastKnownIp?.let { ip ->
            list.add(ResolvedEndpoint(ip, peer.port, endpointKindForIp(ip)))
        }
        peer.lanIps.forEach { ip ->
            list.add(ResolvedEndpoint(ip, peer.port, ConnectionKind.LAN))
        }
        // 3. Saved custom VPN / Tailscale / WireGuard endpoints
        peer.customEndpoint?.let { ep ->
            list.add(ResolvedEndpoint(ep, peer.port, ConnectionKind.VPN))
        }
        peer.vpnIps.forEach { ip ->
            list.add(ResolvedEndpoint(ip, peer.port, ConnectionKind.VPN))
        }

        return list
            .distinctBy { "${it.host}:${it.port}" }
            .filter { LinkNetworkPolicy.isEndpointAllowed(it.host, mode, saved) }
    }

    private fun endpointKindForIp(host: String): ConnectionKind {
        val literal = LinkNetworkPolicy.parseNumericIpLiteralOrNull(host) ?: return ConnectionKind.VPN
        return if (LinkNetworkPolicy.isPrivateLanAddress(literal)) ConnectionKind.LAN else ConnectionKind.VPN
    }

    private fun updateEndpointSuccess(deviceId: String, ep: ResolvedEndpoint) {
        store.updatePeerEndpoints(deviceId = deviceId, lastKnownIp = ep.host)
        updateLiveStatus(deviceId) { old ->
            old.copy(
                isOnline = true,
                connectionKind = ep.kind,
                activeHost = ep.host,
                activePort = ep.port,
                lastSeenEpochMs = System.currentTimeMillis()
            )
        }
    }

    private fun markPeerOffline(deviceId: String) {
        updateLiveStatus(deviceId) { old ->
            old.copy(isOnline = false, connectionKind = ConnectionKind.OFFLINE)
        }
    }

    private fun updateLiveStatus(deviceId: String, transform: (PeerLiveStatus) -> PeerLiveStatus) {
        val current = _peerStatuses.value
        val existing = current[deviceId] ?: PeerLiveStatus(deviceId = deviceId)
        _peerStatuses.value = current + (deviceId to transform(existing))
    }

    private fun sendAck(session: IncomingTlsSession, meta: Map<String, String> = emptyMap()) {
        val ack = LinkEnvelope(
            type = LinkMessageType.ACK,
            msgId = session.envelope.msgId,
            fromDeviceId = identity.deviceId,
            ts = System.currentTimeMillis(),
            meta = meta
        )
        runCatching { LinkFrameCodec.writeHeader(session.output, ack) }
    }

    private fun sendError(session: IncomingTlsSession, message: String) {
        val err = LinkEnvelope(
            type = LinkMessageType.ERROR,
            msgId = session.envelope.msgId,
            fromDeviceId = identity.deviceId,
            ts = System.currentTimeMillis(),
            meta = mapOf("message" to message)
        )
        runCatching { LinkFrameCodec.writeHeader(session.output, err) }
    }

    companion object {
        fun formatBytes(bytes: Long): String {
            if (bytes < 1024L) return "$bytes B"
            val kb = bytes / 1024.0
            if (kb < 1024.0) return String.format(java.util.Locale.US, "%.1f KB", kb)
            val mb = kb / 1024.0
            if (mb < 1024.0) return String.format(java.util.Locale.US, "%.1f MB", mb)
            val gb = mb / 1024.0
            return String.format(java.util.Locale.US, "%.2f GB", gb)
        }
    }
}
