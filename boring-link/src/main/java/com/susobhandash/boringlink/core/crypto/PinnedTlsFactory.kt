package com.susobhandash.boringlink.core.crypto

import java.net.Socket
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLEngine
import javax.net.ssl.SSLServerSocket
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManager
import javax.net.ssl.X509ExtendedTrustManager

/**
 * Creates mutual-authenticated TLS contexts pinned strictly by peer SHA-256 certificate fingerprint.
 */
object PinnedTlsFactory {

    private val PREFERRED_PROTOCOLS = arrayOf("TLSv1.3", "TLSv1.2")

    fun createClientSslContext(
        identity: LocalIdentity,
        keyPassword: CharArray,
        expectedPeerFingerprint: String
    ): SSLContext {
        val kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm()).apply {
            init(identity.keyStore, keyPassword)
        }
        val trustManager = object : X509ExtendedTrustManager() {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) =
                throw CertificateException("Client cert not expected on client socket")

            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?, socket: Socket?) =
                throw CertificateException("Client cert not expected on client socket")

            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?, engine: SSLEngine?) =
                throw CertificateException("Client cert not expected on client socket")

            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) =
                verifyPeerChain(chain) { fp -> LinkIdentityStore.fingerprintsEqual(fp, expectedPeerFingerprint) }

            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?, socket: Socket?) =
                verifyPeerChain(chain) { fp -> LinkIdentityStore.fingerprintsEqual(fp, expectedPeerFingerprint) }

            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?, engine: SSLEngine?) =
                verifyPeerChain(chain) { fp -> LinkIdentityStore.fingerprintsEqual(fp, expectedPeerFingerprint) }

            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        return SSLContext.getInstance("TLSv1.3").apply {
            init(kmf.keyManagers, arrayOf<TrustManager>(trustManager), SecureRandom())
        }
    }

    fun createServerSslContext(
        identity: LocalIdentity,
        keyPassword: CharArray,
        isPeerFingerprintAccepted: (fingerprint: String) -> Boolean
    ): SSLContext {
        val kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm()).apply {
            init(identity.keyStore, keyPassword)
        }
        val trustManager = object : X509ExtendedTrustManager() {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) =
                verifyPeerChain(chain, isPeerFingerprintAccepted)

            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?, socket: Socket?) =
                verifyPeerChain(chain, isPeerFingerprintAccepted)

            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?, engine: SSLEngine?) =
                verifyPeerChain(chain, isPeerFingerprintAccepted)

            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) =
                throw CertificateException("Server cert check not used on server socket")

            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?, socket: Socket?) =
                throw CertificateException("Server cert check not used on server socket")

            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?, engine: SSLEngine?) =
                throw CertificateException("Server cert check not used on server socket")

            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        return SSLContext.getInstance("TLSv1.3").apply {
            init(kmf.keyManagers, arrayOf<TrustManager>(trustManager), SecureRandom())
        }
    }

    fun configureServerSocket(serverSocket: SSLServerSocket) {
        val supported = serverSocket.supportedProtocols.toSet()
        val chosen = PREFERRED_PROTOCOLS.filter { it in supported }.toTypedArray()
        if (chosen.isNotEmpty()) serverSocket.enabledProtocols = chosen
        serverSocket.needClientAuth = true
    }

    fun configureClientSocket(socket: SSLSocket) {
        val supported = socket.supportedProtocols.toSet()
        val chosen = PREFERRED_PROTOCOLS.filter { it in supported }.toTypedArray()
        if (chosen.isNotEmpty()) socket.enabledProtocols = chosen
    }

    private fun verifyPeerChain(
        chain: Array<out X509Certificate>?,
        matcher: (String) -> Boolean
    ) {
        val leaf = chain?.firstOrNull() ?: throw CertificateException("Peer presented no certificate")
        val fp = LinkIdentityStore.certSha256Fingerprint(leaf)
        if (!matcher(fp)) {
            throw CertificateException("Peer certificate fingerprint mismatch: $fp")
        }
    }
}
