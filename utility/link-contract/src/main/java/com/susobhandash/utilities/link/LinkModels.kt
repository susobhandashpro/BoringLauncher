package com.susobhandash.utilities.link

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Base64

enum class LinkNetworkMode(val label: String) {
    LAN_ONLY("LAN Only"),
    LAN_AND_PRIVATE_VPN("LAN + Private VPN (Tailscale / WireGuard)")
}

enum class LinkMessageType {
    HELLO,
    PING,
    PONG,
    BATTERY_STATUS,
    TEXT_SHARE,
    CLIPBOARD_PUSH,
    CLIPBOARD_PULL_REQ,
    CLIPBOARD_PULL_RES,
    FILE_OFFER,
    FILE_ACCEPT,
    FILE_DONE,
    LAUNCHER_SYNC_PUSH,
    LAUNCHER_SYNC_PULL_REQ,
    LAUNCHER_SYNC_RES,
    NOTIF_POST,
    NOTIF_REMOVE,
    NOTIF_ACTION,
    DND_STATE,
    DND_SET,
    CALL_ALERT,
    SMS_ALERT,
    ACK,
    ERROR
}

data class MirroredNotifAction(
    val id: String,
    val label: String,
    val hasRemoteInput: Boolean = false
) {
    fun toMap(): Map<String, Any?> = linkedMapOf(
        "id" to id,
        "label" to label,
        "reply" to hasRemoteInput
    )

    companion object {
        fun encodeList(actions: List<MirroredNotifAction>): String =
            MiniJson.encodeArray(actions.map { it.toMap() })

        fun decodeList(raw: String?): List<MirroredNotifAction> {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return emptyList()
            return runCatching {
                MiniJson.parseArray(trimmed).mapNotNull { entry ->
                    val obj = entry as? Map<*, *> ?: return@mapNotNull null
                    val id = (obj["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val label = (obj["label"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val reply = (obj["reply"] as? Boolean) ?: false
                    MirroredNotifAction(id = id, label = label, hasRemoteInput = reply)
                }
            }.getOrDefault(emptyList())
        }
    }
}

data class DndSnapshot(
    val isDndOn: Boolean,
    val interruptionFilter: Int,
    val updatedAtEpochMs: Long
)

data class BatterySnapshot(
    val levelPct: Int,
    val isCharging: Boolean,
    val updatedAtEpochMs: Long
)

data class LinkEnvelope(
    val v: Int = LinkContract.PROTOCOL_VERSION,
    val type: LinkMessageType,
    val msgId: String,
    val fromDeviceId: String,
    val ts: Long,
    val payloadBytes: Long = 0L,
    val meta: Map<String, String> = emptyMap()
) {
    fun toJson(): String {
        val map = LinkedHashMap<String, Any?>()
        map["v"] = v
        map["type"] = type.name
        map["msgId"] = msgId
        map["from"] = fromDeviceId
        map["ts"] = ts
        map["payloadBytes"] = payloadBytes
        if (meta.isNotEmpty()) {
            map["meta"] = meta
        }
        return MiniJson.encodeObject(map)
    }

    companion object {
        fun fromJson(raw: String): LinkEnvelope {
            require(raw.toByteArray(StandardCharsets.UTF_8).size <= LinkContract.MAX_HEADER_BYTES) {
                "Envelope header exceeds limit"
            }
            val obj = MiniJson.parseObject(raw)
            val version = (obj["v"] as? Number)?.toInt() ?: LinkContract.PROTOCOL_VERSION
            val rawType = obj["type"] as? String ?: error("Missing envelope type")
            val type = LinkMessageType.entries.firstOrNull { it.name == rawType }
                ?: error("Unsupported envelope type: $rawType")
            val msgId = (obj["msgId"] as? String)?.takeIf { it.isNotBlank() }
                ?: error("Missing msgId")
            val from = (obj["from"] as? String)?.takeIf { it.isNotBlank() }
                ?: error("Missing from deviceId")
            val ts = (obj["ts"] as? Number)?.toLong() ?: 0L
            val payloadBytes = ((obj["payloadBytes"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
            val rawMeta = obj["meta"] as? Map<*, *>
            val meta = buildMap<String, String> {
                rawMeta?.forEach { (k, v) ->
                    if (k is String && v != null) put(k, v.toString())
                }
            }
            return LinkEnvelope(
                v = version,
                type = type,
                msgId = msgId,
                fromDeviceId = from,
                ts = ts,
                payloadBytes = payloadBytes,
                meta = meta
            )
        }
    }
}

data class PairingPayload(
    val v: Int = LinkContract.PROTOCOL_VERSION,
    val deviceId: String,
    val name: String,
    val port: Int,
    val lanIps: List<String>,
    val vpnIps: List<String>,
    val certFingerprint: String,
    val nonce: String
) {
    fun toJson(): String {
        val map = LinkedHashMap<String, Any?>()
        map["v"] = v
        map["id"] = deviceId
        map["name"] = name
        map["port"] = port
        map["lan"] = lanIps
        map["vpn"] = vpnIps
        map["fp"] = certFingerprint
        map["nonce"] = nonce
        return MiniJson.encodeObject(map)
    }

    fun toPairingUri(): String {
        val encoded = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(toJson().toByteArray(StandardCharsets.UTF_8))
        return "boringlink://pair?d=$encoded"
    }

    companion object {
        fun parse(rawInput: String): PairingPayload {
            val trimmed = rawInput.trim()
            require(trimmed.toByteArray(StandardCharsets.UTF_8).size <= LinkContract.MAX_PAIRING_PAYLOAD_BYTES) {
                "Pairing payload too large"
            }
            val json = if (trimmed.startsWith("boringlink://pair?d=")) {
                val encoded = trimmed.removePrefix("boringlink://pair?d=").substringBefore('&')
                String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8)
            } else {
                trimmed
            }
            val obj = MiniJson.parseObject(json)
            val version = (obj["v"] as? Number)?.toInt() ?: 1
            require(version == LinkContract.PROTOCOL_VERSION) { "Unsupported pairing version: $version" }
            val deviceId = (obj["id"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
                ?: error("Missing device id")
            val name = (obj["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
                ?: error("Missing device name")
            val port = (obj["port"] as? Number)?.toInt() ?: LinkContract.DEFAULT_PORT
            require(port in 1024..65535) { "Invalid port: $port" }
            val lan = (obj["lan"] as? List<*>)?.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotEmpty) }.orEmpty()
            val vpn = (obj["vpn"] as? List<*>)?.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotEmpty) }.orEmpty()
            val fp = (obj["fp"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
                ?: error("Missing certificate fingerprint")
            val nonce = (obj["nonce"] as? String)?.trim().orEmpty()
            return PairingPayload(
                v = version,
                deviceId = deviceId,
                name = name,
                port = port,
                lanIps = lan,
                vpnIps = vpn,
                certFingerprint = fp,
                nonce = nonce
            )
        }

        fun shortVerificationCode(fingerprintA: String, fingerprintB: String): String {
            val ordered = listOf(fingerprintA.trim(), fingerprintB.trim()).sorted()
            val digest = MessageDigest.getInstance("SHA-256")
                .digest("${ordered[0]}:${ordered[1]}".toByteArray(StandardCharsets.UTF_8))
            val num = ((digest[0].toInt() and 0x7F) shl 24) or
                ((digest[1].toInt() and 0xFF) shl 16) or
                ((digest[2].toInt() and 0xFF) shl 8) or
                (digest[3].toInt() and 0xFF)
            return (num % 1_000_000).toString().padStart(6, '0')
        }
    }
}
