package com.susobhandash.boringlink.core.crypto

import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.math.BigInteger
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.security.spec.ECGenParameterSpec
import java.util.Base64
import java.util.Date
import java.util.UUID

data class LocalIdentity(
    val deviceId: String,
    val keyStore: KeyStore,
    val certificate: X509Certificate,
    val certFingerprint: String
)

/**
 * Generates and persists BoringLink's device UUID and self-signed ECDSA P-256 certificate in PKCS#12.
 * Uses a local BouncyCastleProvider instance without modifying global JCA security providers.
 */
class LinkIdentityStore(
    private val storageDir: File
) {
    private val keyStoreFile = File(storageDir, "boring_link_identity.p12")
    private val deviceIdFile = File(storageDir, "boring_link_device_id.txt")
    private val lock = Any()

    @Volatile
    private var cached: LocalIdentity? = null

    fun getOrCreateIdentity(): LocalIdentity {
        cached?.let { return it }
        synchronized(lock) {
            cached?.let { return it }
            storageDir.mkdirs()

            val deviceId = loadOrCreateDeviceId()
            val keyStore = loadExistingKeyStoreOrNull() ?: createAndPersistKeyStore(deviceId)
            val cert = keyStore.getCertificate(KEY_ALIAS) as X509Certificate
            val identity = LocalIdentity(
                deviceId = deviceId,
                keyStore = keyStore,
                certificate = cert,
                certFingerprint = certSha256Fingerprint(cert)
            )
            cached = identity
            return identity
        }
    }

    fun keyStorePassword(): CharArray = INTERNAL_KEYSTORE_PASSWORD.toCharArray()

    private fun loadOrCreateDeviceId(): String {
        if (deviceIdFile.exists()) {
            val existing = deviceIdFile.readText().trim()
            if (existing.isNotEmpty()) return existing
        }
        val created = UUID.randomUUID().toString()
        deviceIdFile.writeText(created)
        return created
    }

    private fun loadExistingKeyStoreOrNull(): KeyStore? {
        if (!keyStoreFile.exists()) return null
        return runCatching {
            val ks = KeyStore.getInstance("PKCS12")
            FileInputStream(keyStoreFile).use { input ->
                ks.load(input, INTERNAL_KEYSTORE_PASSWORD.toCharArray())
            }
            if (ks.containsAlias(KEY_ALIAS) && ks.getCertificate(KEY_ALIAS) is X509Certificate) {
                ks
            } else {
                null
            }
        }.getOrNull()
    }

    private fun createAndPersistKeyStore(deviceId: String): KeyStore {
        val random = SecureRandom()
        val kpg = KeyPairGenerator.getInstance("EC")
        kpg.initialize(ECGenParameterSpec("secp256r1"), random)
        val keyPair = kpg.generateKeyPair()

        val now = System.currentTimeMillis()
        val notBefore = Date(now - 24L * 60L * 60L * 1000L)
        val notAfter = Date(now + 20L * 365L * 24L * 60L * 60L * 1000L)
        val serial = BigInteger(128, random).abs().max(BigInteger.ONE)
        val subject = X500Name("CN=BoringLink-$deviceId")

        val bcProvider = BouncyCastleProvider()
        val certBuilder = JcaX509v3CertificateBuilder(
            subject,
            serial,
            notBefore,
            notAfter,
            subject,
            keyPair.public
        )
        val signer = JcaContentSignerBuilder("SHA256withECDSA")
            .setProvider(bcProvider)
            .build(keyPair.private)
        val cert = JcaX509CertificateConverter()
            .setProvider(bcProvider)
            .getCertificate(certBuilder.build(signer))

        val ks = KeyStore.getInstance("PKCS12")
        ks.load(null, null)
        val pwd = INTERNAL_KEYSTORE_PASSWORD.toCharArray()
        ks.setKeyEntry(KEY_ALIAS, keyPair.private, pwd, arrayOf(cert))

        val tmp = File(storageDir, "boring_link_identity.p12.tmp")
        FileOutputStream(tmp).use { out ->
            ks.store(out, pwd)
        }
        if (!tmp.renameTo(keyStoreFile)) {
            tmp.copyTo(keyStoreFile, overwrite = true)
            tmp.delete()
        }
        return ks
    }

    companion object {
        private const val KEY_ALIAS = "boringlink_peer"
        private const val INTERNAL_KEYSTORE_PASSWORD = "boringlink-local-pkcs12"

        fun certSha256Fingerprint(cert: X509Certificate): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(cert.encoded)
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest)
        }

        fun fingerprintsEqual(a: String, b: String): Boolean {
            val bytesA = a.trim().toByteArray(Charsets.UTF_8)
            val bytesB = b.trim().toByteArray(Charsets.UTF_8)
            return bytesA.isNotEmpty() && MessageDigest.isEqual(bytesA, bytesB)
        }
    }
}
