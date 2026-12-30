package com.susobhandash.boringlink

import com.susobhandash.boringlink.core.crypto.LinkIdentityStore
import com.susobhandash.boringlink.core.crypto.PinnedTlsFactory
import com.susobhandash.boringlink.core.protocol.LinkFrameCodec
import com.susobhandash.utilities.link.LinkEnvelope
import com.susobhandash.utilities.link.LinkMessageType
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.net.InetAddress
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLServerSocket
import javax.net.ssl.SSLSocket

class LinkCryptoAndTlsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun identityStore_persistsSameIdentityAcrossReload() {
        val dir = tempFolder.newFolder("id1")
        val first = LinkIdentityStore(dir).getOrCreateIdentity()
        val second = LinkIdentityStore(dir).getOrCreateIdentity()
        assertEquals(first.deviceId, second.deviceId)
        assertEquals(first.certFingerprint, second.certFingerprint)
    }

    @Test
    fun pinnedTls_allowsTrustedPeerAndRejectsMismatchedFingerprint() {
        val idA = LinkIdentityStore(tempFolder.newFolder("peerA"))
        val idB = LinkIdentityStore(tempFolder.newFolder("peerB"))
        val idEvil = LinkIdentityStore(tempFolder.newFolder("peerEvil"))

        val a = idA.getOrCreateIdentity()
        val b = idB.getOrCreateIdentity()
        val evil = idEvil.getOrCreateIdentity()
        assertNotEquals(a.certFingerprint, b.certFingerprint)

        val serverCtx = PinnedTlsFactory.createServerSslContext(
            identity = a,
            keyPassword = idA.keyStorePassword(),
            isPeerFingerprintAccepted = { fp -> LinkIdentityStore.fingerprintsEqual(fp, b.certFingerprint) }
        )
        val server = (serverCtx.serverSocketFactory.createServerSocket(0, 4, InetAddress.getLoopbackAddress()) as SSLServerSocket).apply {
            PinnedTlsFactory.configureServerSocket(this)
        }

        val executor = Executors.newSingleThreadExecutor()
        val serverFuture = executor.submit<Pair<LinkEnvelope, ByteArray>> {
            server.accept().use { sock ->
                val tls = sock as SSLSocket
                tls.startHandshake()
                val header = LinkFrameCodec.readHeaderOrNull(tls.inputStream)!!
                val body = LinkFrameCodec.readPayloadBytes(tls.inputStream, header.payloadBytes)
                LinkFrameCodec.writeHeader(
                    tls.outputStream,
                    LinkEnvelope(
                        type = LinkMessageType.ACK,
                        msgId = header.msgId,
                        fromDeviceId = a.deviceId,
                        ts = 2L
                    )
                )
                header to body
            }
        }

        try {
            val clientCtx = PinnedTlsFactory.createClientSslContext(
                identity = b,
                keyPassword = idB.keyStorePassword(),
                expectedPeerFingerprint = a.certFingerprint
            )
            val payload = "hello-boring-tls".encodeToByteArray()
            (clientCtx.socketFactory.createSocket(InetAddress.getLoopbackAddress(), server.localPort) as SSLSocket).use { client ->
                PinnedTlsFactory.configureClientSocket(client)
                client.startHandshake()
                val req = LinkEnvelope(
                    type = LinkMessageType.LAUNCHER_SYNC_PUSH,
                    msgId = "m1",
                    fromDeviceId = b.deviceId,
                    ts = 1L,
                    payloadBytes = payload.size.toLong()
                )
                LinkFrameCodec.writeFrameStreaming(client.outputStream, req, ByteArrayInputStream(payload))
                val ack = LinkFrameCodec.readHeaderOrNull(client.inputStream)!!
                assertEquals(LinkMessageType.ACK, ack.type)
            }

            val (receivedEnv, receivedBody) = serverFuture.get(5, TimeUnit.SECONDS)
            assertEquals("m1", receivedEnv.msgId)
            assertArrayEquals(payload, receivedBody)

            // Now verify an imposter cert is rejected even if it knows the server fingerprint
            val badAcceptFuture = executor.submit {
                runCatching {
                    server.accept().use { sock -> (sock as SSLSocket).startHandshake() }
                }
            }
            val evilCtx = PinnedTlsFactory.createClientSslContext(
                identity = evil,
                keyPassword = idEvil.keyStorePassword(),
                expectedPeerFingerprint = a.certFingerprint
            )
            var rejected = false
            try {
                (evilCtx.socketFactory.createSocket(InetAddress.getLoopbackAddress(), server.localPort) as SSLSocket).use { sock ->
                    PinnedTlsFactory.configureClientSocket(sock)
                    sock.startHandshake()
                    // TLS 1.3 delivers client-auth rejection alert on first read after handshake
                    LinkFrameCodec.readHeaderOrNull(sock.inputStream)
                }
            } catch (_: SSLHandshakeException) {
                rejected = true
            } catch (_: Exception) {
                rejected = true
            }
            badAcceptFuture.get(5, TimeUnit.SECONDS)
            assertTrue("Untrusted client cert should be rejected", rejected)
        } finally {
            runCatching { server.close() }
            executor.shutdownNow()
        }
    }
}
