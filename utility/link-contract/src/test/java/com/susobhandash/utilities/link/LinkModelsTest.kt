package com.susobhandash.utilities.link

import org.junit.Assert.assertEquals
import org.junit.Test

class LinkModelsTest {

    @Test
    fun linkEnvelope_roundTripsWithEscapedTextAndMeta() {
        val original = LinkEnvelope(
            type = LinkMessageType.TEXT_SHARE,
            msgId = "msg-42",
            fromDeviceId = "dev-pixel8",
            ts = 1767029000123L,
            payloadBytes = 4096L,
            meta = mapOf(
                "text" to "Line 1\n\"Quoted\" \\ slash",
                "title" to "Tablet Handoff"
            )
        )
        val decoded = LinkEnvelope.fromJson(original.toJson())
        assertEquals(original, decoded)
    }

    @Test
    fun pairingPayload_roundTripsJsonAndUriAndSymmetricVerificationCode() {
        val payload = PairingPayload(
            deviceId = "dev-123",
            name = "OnePlus Pad Go",
            port = 48155,
            lanIps = listOf("192.168.1.25"),
            vpnIps = listOf("100.90.10.2"),
            certFingerprint = "abc123fingerprint",
            nonce = "nonce-99"
        )
        val fromJson = PairingPayload.parse(payload.toJson())
        val fromUri = PairingPayload.parse(payload.toPairingUri())
        assertEquals(payload, fromJson)
        assertEquals(payload, fromUri)

        val codeAB = PairingPayload.shortVerificationCode("fpA", "fpB")
        val codeBA = PairingPayload.shortVerificationCode("fpB", "fpA")
        assertEquals(codeAB, codeBA)
        assertEquals(6, codeAB.length)
    }
}
