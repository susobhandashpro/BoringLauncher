package com.susobhandash.boringlink.data.transport

import com.susobhandash.boringlink.core.crypto.LinkIdentityStore
import com.susobhandash.boringlink.core.crypto.LocalIdentity
import com.susobhandash.boringlink.core.crypto.PinnedTlsFactory
import com.susobhandash.boringlink.core.model.PeerDevice
import com.susobhandash.boringlink.core.protocol.LinkFrameCodec
import com.susobhandash.utilities.link.LinkContract
import com.susobhandash.utilities.link.LinkEnvelope
import com.susobhandash.utilities.link.LinkMessageType
import com.susobhandash.utilities.link.LinkNetworkMode
import com.susobhandash.utilities.link.LinkNetworkPolicy
import com.susobhandash.utilities.link.PairingPayload
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.cert.X509Certificate
import java.util.UUID
import javax.net.ssl.SSLServerSocket
import javax.net.ssl.SSLSocket

data class ActivePairingSession(
    val nonce: String,
    val expiresAtEpochMs: Long
)

data class IncomingTlsSession(
    val remoteIp: String,
    val remoteCertFingerprint: String,
    val pairedPeer: PeerDevice?,
    val isPairingSessionMatch: Boolean,
    val envelope: LinkEnvelope,
    val input: BufferedInputStream,
    val output: BufferedOutputStream
)

class LinkTlsServer(
    private val identity: LocalIdentity,
    private val keyPassword: CharArray,
    private val networkModeProvider: () -> LinkNetworkMode,
    private val savedEndpointsProvider: () -> Set<String>,
    private val findPeerByFingerprint: (String) -> PeerDevice?,
    private val activePairingSessionProvider: () -> ActivePairingSession?,
    private val onIncomingConnection: suspend (IncomingTlsSession) -> Unit
) {
    private var serverSocket: SSLServerSocket? = null
    private var acceptJob: Job? = null

    @Volatile
    var boundPort: Int = LinkContract.DEFAULT_PORT
        private set

    fun start(scope: CoroutineScope, preferredPort: Int = LinkContract.DEFAULT_PORT): Int {
        stop()
        val sslContext = PinnedTlsFactory.createServerSslContext(
            identity = identity,
            keyPassword = keyPassword,
            isPeerFingerprintAccepted = { fp ->
                val isPaired = findPeerByFingerprint(fp) != null
                val pairingSession = activePairingSessionProvider()
                val pairingOpen = pairingSession != null && pairingSession.expiresAtEpochMs >= System.currentTimeMillis()
                isPaired || pairingOpen
            }
        )
        val socketFactory = sslContext.serverSocketFactory
        val srv = try {
            socketFactory.createServerSocket(preferredPort)
        } catch (_: Exception) {
            socketFactory.createServerSocket(0)
        } as SSLServerSocket
        PinnedTlsFactory.configureServerSocket(srv)
        serverSocket = srv
        boundPort = srv.localPort

        acceptJob = scope.launch(Dispatchers.IO) {
            while (!srv.isClosed) {
                val client = try {
                    srv.accept() as SSLSocket
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    break
                }
                launch(Dispatchers.IO) {
                    handleClient(client)
                }
            }
        }
        return boundPort
    }

    fun stop() {
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private suspend fun handleClient(socket: SSLSocket) {
        socket.use { tlsSocket ->
            val remoteIp = tlsSocket.inetAddress?.hostAddress ?: return
            val mode = networkModeProvider()
            val saved = savedEndpointsProvider()
            if (!LinkNetworkPolicy.isEndpointAllowed(remoteIp, mode, saved, allowLoopback = false)) {
                return
            }
            runCatching {
                tlsSocket.soTimeout = 45_000
                tlsSocket.startHandshake()
                val leaf = tlsSocket.session.peerCertificates.firstOrNull() as? X509Certificate ?: return
                val fp = LinkIdentityStore.certSha256Fingerprint(leaf)
                val pairedPeer = findPeerByFingerprint(fp)
                val pairingSession = activePairingSessionProvider()
                val pairingOpen = pairingSession != null && pairingSession.expiresAtEpochMs >= System.currentTimeMillis()
                if (pairedPeer == null && !pairingOpen) return

                val input = BufferedInputStream(tlsSocket.inputStream)
                val output = BufferedOutputStream(tlsSocket.outputStream)
                val envelope = LinkFrameCodec.readHeaderOrNull(input) ?: return
                onIncomingConnection(
                    IncomingTlsSession(
                        remoteIp = remoteIp,
                        remoteCertFingerprint = fp,
                        pairedPeer = pairedPeer,
                        isPairingSessionMatch = pairedPeer == null && pairingOpen,
                        envelope = envelope,
                        input = input,
                        output = output
                    )
                )
            }
        }
    }
}

class LinkTlsClient(
    private val identity: LocalIdentity,
    private val keyPassword: CharArray
) {
    suspend fun <T> withPeerConnection(
        host: String,
        port: Int,
        expectedFingerprint: String,
        networkMode: LinkNetworkMode,
        explicitlySavedHosts: Set<String>,
        timeoutMs: Int = 3_500,
        allowLoopbackForTest: Boolean = false,
        block: suspend (BufferedInputStream, BufferedOutputStream) -> T
    ): Result<T> = withContext(Dispatchers.IO) {
        runCatching {
            require(
                LinkNetworkPolicy.isEndpointAllowed(
                    hostOrIp = host,
                    mode = networkMode,
                    explicitlySavedHosts = explicitlySavedHosts,
                    allowLoopback = allowLoopbackForTest
                )
            ) {
                "Blocked outbound connection to $host under $networkMode policy"
            }

            val sslContext = PinnedTlsFactory.createClientSslContext(
                identity = identity,
                keyPassword = keyPassword,
                expectedPeerFingerprint = expectedFingerprint
            )
            // Connect a plain Socket with explicit cancellation + timeout first so Android Conscrypt
            // cannot hang on black-holed NAT packets for minutes.
            val rawSocket = Socket()
            val cancelHandle = coroutineContext[Job]?.invokeOnCompletion {
                runCatching { rawSocket.close() }
            }
            try {
                withTimeout(timeoutMs.toLong() + 1_000L) {
                    val literal = LinkNetworkPolicy.parseNumericIpLiteralOrNull(host)
                    val sockAddr = if (literal != null) {
                        InetSocketAddress(literal, port)
                    } else {
                        InetSocketAddress(host, port)
                    }
                    rawSocket.connect(sockAddr, timeoutMs)
                }
                val tlsSocket = sslContext.socketFactory.createSocket(rawSocket, host, port, true) as SSLSocket
                tlsSocket.use { ssl ->
                    PinnedTlsFactory.configureClientSocket(ssl)
                    ssl.soTimeout = 45_000
                    ssl.startHandshake()
                    val input = BufferedInputStream(ssl.inputStream)
                    val output = BufferedOutputStream(ssl.outputStream)
                    block(input, output)
                }
            } finally {
                cancelHandle?.dispose()
                runCatching { rawSocket.close() }
            }
        }
    }

    suspend fun requestPairing(
        payload: PairingPayload,
        localDeviceName: String,
        localPort: Int,
        localLanIps: List<String>,
        localVpnIps: List<String>,
        networkMode: LinkNetworkMode,
        onPhaseUpdate: (String) -> Unit = {}
    ): Result<PeerDevice> {
        val candidates = when (networkMode) {
            LinkNetworkMode.LAN_ONLY -> payload.lanIps
            LinkNetworkMode.LAN_AND_PRIVATE_VPN -> payload.lanIps + payload.vpnIps
        }.distinct()
        val savedForPairing = candidates.toSet()
        var lastError: Throwable? = null
        for (host in candidates) {
            if (!LinkNetworkPolicy.isEndpointAllowed(host, networkMode, savedForPairing)) continue
            onPhaseUpdate("Connecting to ${payload.name} ($host)...")
            val attempt = withPeerConnection(
                host = host,
                port = payload.port,
                expectedFingerprint = payload.certFingerprint,
                networkMode = networkMode,
                explicitlySavedHosts = savedForPairing,
                timeoutMs = 4_000
            ) { input, output ->
                onPhaseUpdate("Waiting for approval on ${payload.name}...")
                val hello = LinkEnvelope(
                    type = LinkMessageType.HELLO,
                    msgId = UUID.randomUUID().toString(),
                    fromDeviceId = identity.deviceId,
                    ts = System.currentTimeMillis(),
                    meta = mapOf(
                        "pairingNonce" to payload.nonce,
                        "name" to localDeviceName,
                        "port" to localPort.toString(),
                        "lan" to localLanIps.joinToString(","),
                        "vpn" to localVpnIps.joinToString(",")
                    )
                )
                LinkFrameCodec.writeHeader(output, hello)
                val reply = LinkFrameCodec.readHeaderOrNull(input)
                    ?: error("Peer closed connection during pairing")
                if (reply.type == LinkMessageType.ERROR) {
                    error(reply.meta["message"] ?: "Pairing rejected")
                }
                if (reply.type != LinkMessageType.ACK || reply.meta["accepted"] != "true") {
                    error("Unexpected pairing response: ${reply.type}")
                }
                PeerDevice(
                    deviceId = payload.deviceId,
                    name = reply.meta["name"]?.takeIf { it.isNotBlank() } ?: payload.name,
                    certFingerprint = payload.certFingerprint,
                    port = reply.meta["port"]?.toIntOrNull() ?: payload.port,
                    lanIps = payload.lanIps,
                    vpnIps = payload.vpnIps,
                    lastKnownIp = host
                )
            }
            if (attempt.isSuccess) return attempt
            lastError = attempt.exceptionOrNull()
        }
        val hint = if (localLanIps.isEmpty() && networkMode == LinkNetworkMode.LAN_ONLY) {
            "Connect to the same Wi-Fi/hotspot as ${payload.name} (or switch Network Scope to Tailscale/VPN in Settings)."
        } else {
            "Could not reach ${payload.name} (${candidates.joinToString()}). Make sure both devices are on the same Wi-Fi or Tailscale."
        }
        return Result.failure(IllegalStateException(lastError?.message?.let { "$hint\n($it)" } ?: hint))
    }
}
