package com.susobhandash.boringlink

import com.susobhandash.boringlink.core.model.TransferDirection
import com.susobhandash.boringlink.core.model.TransferKind
import com.susobhandash.boringlink.core.model.TransferRecord
import com.susobhandash.boringlink.data.features.DndSyncMonitor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase2FeatureTest {

    @Test
    fun dndEchoGuard_suppressesWithinWindowAndExpiresAfter() {
        assertTrue(
            DndSyncMonitor.shouldSuppressEcho(
                currentFilter = 2,
                lastRemoteFilter = 2,
                lastRemoteAppliedAtMs = 10_000L,
                nowMs = 11_200L
            )
        )
        assertFalse(
            DndSyncMonitor.shouldSuppressEcho(
                currentFilter = 1,
                lastRemoteFilter = 2,
                lastRemoteAppliedAtMs = 10_000L,
                nowMs = 11_200L
            )
        )
        assertFalse(
            DndSyncMonitor.shouldSuppressEcho(
                currentFilter = 2,
                lastRemoteFilter = 2,
                lastRemoteAppliedAtMs = 10_000L,
                nowMs = 13_000L
            )
        )
    }

    @Test
    fun transferRecord_roundTripsCallAndSmsKinds() {
        val records = listOf(
            TransferRecord(
                id = "c1",
                peerDeviceId = "p8",
                peerName = "Pixel 8",
                direction = TransferDirection.INCOMING,
                kind = TransferKind.CALL,
                title = "Call on Pixel 8",
                detail = "Mom • +919876543210",
                timestampEpochMs = 100L
            ),
            TransferRecord(
                id = "s1",
                peerDeviceId = "p8",
                peerName = "Pixel 8",
                direction = TransferDirection.INCOMING,
                kind = TransferKind.SMS,
                title = "SMS from Bank",
                detail = "OTP: 482910 • Your OTP is 482910",
                timestampEpochMs = 200L
            )
        )
        val decoded = TransferRecord.decodeList(TransferRecord.encodeList(records))
        assertEquals(records, decoded)
    }
}
