package com.susobhandash.boringlink.data.store

import com.susobhandash.boringlink.core.model.PeerDevice
import com.susobhandash.boringlink.core.model.TransferRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * Atomic JSON store for paired devices and recent transfer/clipboard/sync records.
 */
class PeerAndTransferStore(private val storageDir: File) {

    private val peersFile = File(storageDir, "boring_link_peers.json")
    private val transfersFile = File(storageDir, "boring_link_transfers.json")
    private val lock = Any()

    private val _peers = MutableStateFlow(loadPeers())
    val peers: StateFlow<List<PeerDevice>> = _peers.asStateFlow()

    private val _transfers = MutableStateFlow(loadTransfers())
    val transfers: StateFlow<List<TransferRecord>> = _transfers.asStateFlow()

    fun upsertPeer(peer: PeerDevice) {
        synchronized(lock) {
            val updated = _peers.value.filterNot { it.deviceId == peer.deviceId } + peer
            val sorted = updated.sortedBy { it.name.lowercase() }
            _peers.value = sorted
            writeAtomic(peersFile, PeerDevice.encodeList(sorted))
        }
    }

    fun removePeer(deviceId: String) {
        synchronized(lock) {
            val updated = _peers.value.filterNot { it.deviceId == deviceId }
            _peers.value = updated
            writeAtomic(peersFile, PeerDevice.encodeList(updated))
        }
    }

    fun updatePeerEndpoints(
        deviceId: String,
        name: String? = null,
        port: Int? = null,
        lanIps: List<String>? = null,
        vpnIps: List<String>? = null,
        customEndpoint: String? = null,
        clearCustomEndpoint: Boolean = false,
        lastKnownIp: String? = null
    ) {
        synchronized(lock) {
            val existing = _peers.value.firstOrNull { it.deviceId == deviceId } ?: return
            val updated = existing.copy(
                name = name?.takeIf { it.isNotBlank() } ?: existing.name,
                port = port ?: existing.port,
                lanIps = lanIps ?: existing.lanIps,
                vpnIps = vpnIps ?: existing.vpnIps,
                customEndpoint = if (clearCustomEndpoint) null else customEndpoint ?: existing.customEndpoint,
                lastKnownIp = lastKnownIp ?: existing.lastKnownIp
            )
            upsertPeer(updated)
        }
    }

    fun findPeerById(deviceId: String): PeerDevice? = _peers.value.firstOrNull { it.deviceId == deviceId }

    fun findPeerByFingerprint(fingerprint: String): PeerDevice? =
        _peers.value.firstOrNull { it.certFingerprint == fingerprint }

    fun allSavedEndpoints(): Set<String> = buildSet {
        _peers.value.forEach { peer ->
            peer.lanIps.forEach { add(it) }
            peer.vpnIps.forEach { add(it) }
            peer.customEndpoint?.let { add(it) }
            peer.lastKnownIp?.let { add(it) }
        }
    }

    fun recordTransfer(record: TransferRecord) {
        synchronized(lock) {
            val updated = (listOf(record) + _transfers.value.filterNot { it.id == record.id })
                .take(MAX_TRANSFER_RECORDS)
            _transfers.value = updated
            writeAtomic(transfersFile, TransferRecord.encodeList(updated))
        }
    }

    fun clearTransfers() {
        synchronized(lock) {
            _transfers.value = emptyList()
            writeAtomic(transfersFile, "[]")
        }
    }

    private fun loadPeers(): List<PeerDevice> {
        if (!peersFile.exists()) return emptyList()
        return runCatching { PeerDevice.decodeList(peersFile.readText()) }.getOrDefault(emptyList())
    }

    private fun loadTransfers(): List<TransferRecord> {
        if (!transfersFile.exists()) return emptyList()
        return runCatching { TransferRecord.decodeList(transfersFile.readText()) }.getOrDefault(emptyList())
    }

    private fun writeAtomic(target: File, content: String) {
        storageDir.mkdirs()
        val tmp = File(storageDir, "${target.name}.tmp")
        tmp.writeText(content)
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
    }

    companion object {
        private const val MAX_TRANSFER_RECORDS = 100
    }
}
