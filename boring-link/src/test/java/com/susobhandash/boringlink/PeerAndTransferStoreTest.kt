package com.susobhandash.boringlink

import com.susobhandash.boringlink.core.model.PeerDevice
import com.susobhandash.boringlink.core.model.TransferDirection
import com.susobhandash.boringlink.core.model.TransferKind
import com.susobhandash.boringlink.core.model.TransferRecord
import com.susobhandash.boringlink.data.store.PeerAndTransferStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PeerAndTransferStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun store_persistsPeersEndpointsAndCapsTransferHistory() {
        val dir = tempFolder.newFolder("store")
        val store = PeerAndTransferStore(dir)

        val peer = PeerDevice(
            deviceId = "p-1",
            name = "OnePlus Pad Go",
            certFingerprint = "fp-pad",
            lanIps = listOf("192.168.1.33"),
            vpnIps = listOf("100.77.12.9")
        )
        store.upsertPeer(peer)
        store.updatePeerEndpoints("p-1", customEndpoint = "pad.tailnet.ts.net", lastKnownIp = "192.168.1.34")

        val reloaded = PeerAndTransferStore(dir)
        val loadedPeer = reloaded.findPeerById("p-1")!!
        assertEquals("pad.tailnet.ts.net", loadedPeer.customEndpoint)
        assertEquals("192.168.1.34", loadedPeer.lastKnownIp)
        assertTrue("100.77.12.9" in reloaded.allSavedEndpoints())

        for (i in 1..115) {
            reloaded.recordTransfer(
                TransferRecord(
                    id = "t-$i",
                    peerDeviceId = "p-1",
                    peerName = "OnePlus Pad Go",
                    direction = TransferDirection.OUTGOING,
                    kind = TransferKind.TEXT,
                    title = "Item $i",
                    detail = "Body $i",
                    timestampEpochMs = i.toLong()
                )
            )
        }
        assertEquals(100, reloaded.transfers.value.size)
        assertEquals("t-115", reloaded.transfers.value.first().id)

        reloaded.removePeer("p-1")
        assertNull(reloaded.findPeerById("p-1"))
    }
}
