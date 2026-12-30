package com.susobhandash.boringlink.core.model

import com.susobhandash.utilities.link.BatterySnapshot
import com.susobhandash.utilities.link.DndSnapshot
import com.susobhandash.utilities.link.LinkContract
import com.susobhandash.utilities.link.LinkNetworkMode
import com.susobhandash.utilities.link.MiniJson
import com.susobhandash.utilities.link.MirroredNotifAction

data class PeerDevice(
    val deviceId: String,
    val name: String,
    val certFingerprint: String,
    val port: Int = LinkContract.DEFAULT_PORT,
    val lanIps: List<String> = emptyList(),
    val vpnIps: List<String> = emptyList(),
    val customEndpoint: String? = null,
    val lastKnownIp: String? = null,
    val pairedAtEpochMs: Long = System.currentTimeMillis()
) {
    fun toJsonMap(): Map<String, Any?> = linkedMapOf(
        "id" to deviceId,
        "name" to name,
        "fp" to certFingerprint,
        "port" to port,
        "lanIps" to lanIps,
        "vpnIps" to vpnIps,
        "customEndpoint" to customEndpoint,
        "lastKnownIp" to lastKnownIp,
        "pairedAtEpochMs" to pairedAtEpochMs
    )

    companion object {
        fun fromJsonMap(obj: Map<*, *>): PeerDevice? {
            val id = (obj["id"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            val name = (obj["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: "Android Device"
            val fp = (obj["fp"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            val port = (obj["port"] as? Number)?.toInt() ?: LinkContract.DEFAULT_PORT
            val lanIps = (obj["lanIps"] as? List<*>).orEmpty().mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotEmpty) }
            val vpnIps = (obj["vpnIps"] as? List<*>).orEmpty().mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotEmpty) }
            val customEndpoint = (obj["customEndpoint"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
            val lastKnownIp = (obj["lastKnownIp"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
            val pairedAt = (obj["pairedAtEpochMs"] as? Number)?.toLong() ?: 0L
            return PeerDevice(
                deviceId = id,
                name = name,
                certFingerprint = fp,
                port = port,
                lanIps = lanIps,
                vpnIps = vpnIps,
                customEndpoint = customEndpoint,
                lastKnownIp = lastKnownIp,
                pairedAtEpochMs = pairedAt
            )
        }

        fun encodeList(peers: List<PeerDevice>): String = MiniJson.encodeArray(peers.map { it.toJsonMap() })

        fun decodeList(raw: String): List<PeerDevice> {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return emptyList()
            return MiniJson.parseArray(trimmed).mapNotNull { entry ->
                (entry as? Map<*, *>)?.let(::fromJsonMap)
            }
        }
    }
}

enum class ConnectionKind {
    OFFLINE,
    LAN,
    VPN
}

data class PeerLiveStatus(
    val deviceId: String,
    val isOnline: Boolean = false,
    val connectionKind: ConnectionKind = ConnectionKind.OFFLINE,
    val activeHost: String? = null,
    val activePort: Int = LinkContract.DEFAULT_PORT,
    val battery: BatterySnapshot? = null,
    val dnd: DndSnapshot? = null,
    val lastClipboardPreview: String? = null,
    val lastSeenEpochMs: Long = 0L
)

enum class TransferDirection { INCOMING, OUTGOING }

enum class TransferKind { LINK, TEXT, CLIPBOARD, FILE, LAUNCHER_SYNC, NOTIFICATION, CALL, SMS }

enum class TransferState { IN_PROGRESS, COMPLETED, FAILED }

data class TransferRecord(
    val id: String,
    val peerDeviceId: String,
    val peerName: String,
    val direction: TransferDirection,
    val kind: TransferKind,
    val title: String,
    val detail: String,
    val bytesTransferred: Long = 0L,
    val totalBytes: Long = 0L,
    val savedUri: String? = null,
    val state: TransferState = TransferState.COMPLETED,
    val timestampEpochMs: Long = System.currentTimeMillis()
) {
    fun toJsonMap(): Map<String, Any?> = linkedMapOf(
        "id" to id,
        "peerDeviceId" to peerDeviceId,
        "peerName" to peerName,
        "direction" to direction.name,
        "kind" to kind.name,
        "title" to title,
        "detail" to detail,
        "bytesTransferred" to bytesTransferred,
        "totalBytes" to totalBytes,
        "savedUri" to savedUri,
        "state" to state.name,
        "timestampEpochMs" to timestampEpochMs
    )

    companion object {
        fun fromJsonMap(obj: Map<*, *>): TransferRecord? {
            val id = (obj["id"] as? String)?.takeIf { it.isNotBlank() } ?: return null
            val peerDeviceId = (obj["peerDeviceId"] as? String).orEmpty()
            val peerName = (obj["peerName"] as? String).orEmpty()
            val direction = TransferDirection.entries.firstOrNull { it.name == obj["direction"] } ?: TransferDirection.INCOMING
            val kind = TransferKind.entries.firstOrNull { it.name == obj["kind"] } ?: TransferKind.TEXT
            val title = (obj["title"] as? String).orEmpty()
            val detail = (obj["detail"] as? String).orEmpty()
            val bytesTransferred = (obj["bytesTransferred"] as? Number)?.toLong() ?: 0L
            val totalBytes = (obj["totalBytes"] as? Number)?.toLong() ?: 0L
            val savedUri = (obj["savedUri"] as? String)?.takeIf { it.isNotBlank() }
            val state = TransferState.entries.firstOrNull { it.name == obj["state"] } ?: TransferState.COMPLETED
            val ts = (obj["timestampEpochMs"] as? Number)?.toLong() ?: 0L
            return TransferRecord(
                id = id,
                peerDeviceId = peerDeviceId,
                peerName = peerName,
                direction = direction,
                kind = kind,
                title = title,
                detail = detail,
                bytesTransferred = bytesTransferred,
                totalBytes = totalBytes,
                savedUri = savedUri,
                state = state,
                timestampEpochMs = ts
            )
        }

        fun encodeList(records: List<TransferRecord>): String = MiniJson.encodeArray(records.map { it.toJsonMap() })

        fun decodeList(raw: String): List<TransferRecord> {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return emptyList()
            return MiniJson.parseArray(trimmed).mapNotNull { entry ->
                (entry as? Map<*, *>)?.let(::fromJsonMap)
            }
        }
    }
}

data class LinkPreferences(
    val onboardingCompleted: Boolean = false,
    val deviceName: String = "",
    val serviceEnabled: Boolean = true,
    val networkMode: LinkNetworkMode = LinkNetworkMode.LAN_ONLY,
    val autoWriteIncomingClipboard: Boolean = false,
    val mirrorNotificationsOutgoing: Boolean = false,
    val mirrorNotificationsIncoming: Boolean = false,
    val excludedNotificationPackages: Set<String> = emptySet(),
    val dndSyncEnabled: Boolean = false,
    val forwardCallsEnabled: Boolean = false,
    val forwardSmsEnabled: Boolean = false,
    val receiveCallSmsAlertsEnabled: Boolean = true
)

data class MirroredNotificationItem(
    val peerDeviceId: String,
    val peerName: String,
    val sourceKey: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val actions: List<MirroredNotifAction> = emptyList(),
    val iconBase64: String? = null,
    val postedAtEpochMs: Long = System.currentTimeMillis()
) {
    val compositeId: String get() = "$peerDeviceId::$sourceKey"
}

data class PendingPairingRequest(
    val requestId: String,
    val remoteDeviceId: String,
    val remoteName: String,
    val remoteIp: String,
    val remotePort: Int,
    val remoteCertFingerprint: String,
    val verificationCode: String
)
