package com.susobhandash.utilities.link

import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress

/**
 * Enforces BoringLink's LAN-only vs opt-in Private VPN (Tailscale / WireGuard) IP policy
 * without performing DNS lookups on untrusted hostnames in LAN-only mode.
 */
object LinkNetworkPolicy {

    fun isPrivateLanAddress(address: InetAddress, allowLoopback: Boolean = false): Boolean {
        if (address.isLoopbackAddress) return allowLoopback
        return when (address) {
            is Inet4Address -> isPrivateLanIpv4Bytes(address.address)
            is Inet6Address -> {
                val bytes = address.address
                val mapped = unwrapIpv4MappedBytes(bytes)
                if (mapped != null) {
                    isPrivateLanIpv4Bytes(mapped)
                } else {
                    isPrivateLanIpv6Bytes(bytes)
                }
            }
            else -> false
        }
    }

    fun isTailscaleCgnatAddress(address: InetAddress): Boolean {
        return when (address) {
            is Inet4Address -> isTailscaleCgnatIpv4Bytes(address.address)
            is Inet6Address -> {
                val bytes = address.address
                val mapped = unwrapIpv4MappedBytes(bytes)
                if (mapped != null) {
                    isTailscaleCgnatIpv4Bytes(mapped)
                } else {
                    isTailscaleUlaIpv6Bytes(bytes)
                }
            }
            else -> false
        }
    }

    fun isEndpointAllowed(
        hostOrIp: String,
        mode: LinkNetworkMode,
        explicitlySavedHosts: Set<String> = emptySet(),
        allowLoopback: Boolean = false
    ): Boolean {
        val cleaned = cleanHostInput(hostOrIp) ?: return false
        val literal = parseNumericIpLiteralOrNull(cleaned)
        if (literal != null) {
            if (isPrivateLanAddress(literal, allowLoopback = allowLoopback)) return true
            if (mode == LinkNetworkMode.LAN_AND_PRIVATE_VPN) {
                if (isTailscaleCgnatAddress(literal)) return true
                if (explicitlySavedHosts.any { cleanHostInput(it)?.equals(cleaned, ignoreCase = true) == true }) {
                    return true
                }
            }
            return false
        }

        // Hostnames (e.g. Tailscale MagicDNS like "pixel-8.tailnet.ts.net") are only permitted
        // when Private VPN mode is enabled AND explicitly saved by the user on a paired peer.
        if (mode != LinkNetworkMode.LAN_AND_PRIVATE_VPN) return false
        return explicitlySavedHosts.any { cleanHostInput(it)?.equals(cleaned, ignoreCase = true) == true }
    }

    fun isValidPeerEndpointInput(rawInput: String): Boolean {
        val cleaned = cleanHostInput(rawInput) ?: return false
        if (parseNumericIpLiteralOrNull(cleaned) != null) return true
        // Accept RFC-style hostname (MagicDNS / WireGuard FQDN) without URL schemes or paths.
        if (cleaned.length > 253) return false
        val hostRegex = Regex("^[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)*$")
        return hostRegex.matches(cleaned)
    }

    fun cleanHostInput(rawInput: String): String? {
        var s = rawInput.trim()
        if (s.isEmpty() || s.contains("://") || s.contains('/') || s.any { it.isWhitespace() }) {
            return null
        }
        if (s.startsWith("[") && s.endsWith("]") && s.length > 2) {
            s = s.substring(1, s.length - 1)
        }
        val zoneIdx = s.indexOf('%')
        if (zoneIdx > 0) {
            s = s.substring(0, zoneIdx)
        }
        return s.takeIf { it.isNotEmpty() }
    }

    fun parseNumericIpLiteralOrNull(host: String): InetAddress? {
        val cleaned = cleanHostInput(host) ?: return null
        val ipv4Bytes = parseIpv4LiteralOrNull(cleaned)
        if (ipv4Bytes != null) {
            return InetAddress.getByAddress(ipv4Bytes)
        }
        if (cleaned.contains(':')) {
            val ipv6Bytes = parseIpv6LiteralOrNull(cleaned) ?: return null
            return InetAddress.getByAddress(ipv6Bytes)
        }
        return null
    }

    private fun isPrivateLanIpv4Bytes(b: ByteArray): Boolean {
        if (b.size != 4) return false
        val b0 = b[0].toInt() and 0xFF
        val b1 = b[1].toInt() and 0xFF
        return when {
            b0 == 10 -> true // 10.0.0.0/8
            b0 == 172 && b1 in 16..31 -> true // 172.16.0.0/12
            b0 == 192 && b1 == 168 -> true // 192.168.0.0/16
            b0 == 169 && b1 == 254 -> true // 169.254.0.0/16 link-local
            else -> false
        }
    }

    private fun isTailscaleCgnatIpv4Bytes(b: ByteArray): Boolean {
        if (b.size != 4) return false
        val b0 = b[0].toInt() and 0xFF
        val b1 = b[1].toInt() and 0xFF
        return b0 == 100 && b1 in 64..127 // 100.64.0.0/10
    }

    private fun isTailscaleUlaIpv6Bytes(b: ByteArray): Boolean {
        if (b.size != 16) return false
        // fd7a:115c:a1e0::/48
        return (b[0].toInt() and 0xFF) == 0xFD &&
            (b[1].toInt() and 0xFF) == 0x7A &&
            (b[2].toInt() and 0xFF) == 0x11 &&
            (b[3].toInt() and 0xFF) == 0x5C &&
            (b[4].toInt() and 0xFF) == 0xA1 &&
            (b[5].toInt() and 0xFF) == 0xE0
    }

    private fun isPrivateLanIpv6Bytes(b: ByteArray): Boolean {
        if (b.size != 16) return false
        if (isTailscaleUlaIpv6Bytes(b)) return false
        val b0 = b[0].toInt() and 0xFF
        val b1 = b[1].toInt() and 0xFF
        val isUla = (b0 and 0xFE) == 0xFC // fc00::/7
        val isLinkLocal = b0 == 0xFE && (b1 and 0xC0) == 0x80 // fe80::/10
        return isUla || isLinkLocal
    }

    private fun unwrapIpv4MappedBytes(b: ByteArray): ByteArray? {
        if (b.size != 16) return null
        for (i in 0..9) {
            if (b[i].toInt() != 0) return null
        }
        if ((b[10].toInt() and 0xFF) != 0xFF || (b[11].toInt() and 0xFF) != 0xFF) return null
        return b.copyOfRange(12, 16)
    }

    private fun parseIpv4LiteralOrNull(s: String): ByteArray? {
        val parts = s.split('.')
        if (parts.size != 4) return null
        val bytes = ByteArray(4)
        for (i in 0..3) {
            val part = parts[i]
            if (part.isEmpty() || part.length > 3 || part.any { it !in '0'..'9' }) return null
            val num = part.toIntOrNull() ?: return null
            if (num !in 0..255) return null
            bytes[i] = num.toByte()
        }
        return bytes
    }

    private fun parseIpv6LiteralOrNull(s: String): ByteArray? {
        if (s.contains(":::")) return null
        val doubleColonIdx = s.indexOf("::")
        if (doubleColonIdx != -1 && s.indexOf("::", doubleColonIdx + 2) != -1) return null

        val hasEmbeddedIpv4 = s.contains('.')
        var working = s
        var embeddedV4: ByteArray? = null
        if (hasEmbeddedIpv4) {
            val lastColon = s.lastIndexOf(':')
            if (lastColon < 0) return null
            embeddedV4 = parseIpv4LiteralOrNull(s.substring(lastColon + 1)) ?: return null
            working = s.substring(0, lastColon) + ":0:0"
        }

        val leftGroups: List<String>
        val rightGroups: List<String>
        if (doubleColonIdx >= 0) {
            val leftPart = working.substring(0, doubleColonIdx)
            val rightPart = working.substring(doubleColonIdx + 2)
            leftGroups = if (leftPart.isEmpty()) emptyList() else leftPart.split(':')
            rightGroups = if (rightPart.isEmpty()) emptyList() else rightPart.split(':')
            if (leftGroups.size + rightGroups.size > 7) return null
        } else {
            leftGroups = working.split(':')
            rightGroups = emptyList()
            if (leftGroups.size != 8) return null
        }

        val totalZeroFill = 8 - (leftGroups.size + rightGroups.size)
        if (totalZeroFill < 0) return null

        val words = IntArray(8)
        var idx = 0
        for (g in leftGroups) {
            words[idx++] = parseHexGroupOrNull(g) ?: return null
        }
        idx += totalZeroFill
        for (g in rightGroups) {
            words[idx++] = parseHexGroupOrNull(g) ?: return null
        }

        val out = ByteArray(16)
        for (i in 0..7) {
            out[i * 2] = ((words[i] ushr 8) and 0xFF).toByte()
            out[i * 2 + 1] = (words[i] and 0xFF).toByte()
        }
        if (embeddedV4 != null) {
            System.arraycopy(embeddedV4, 0, out, 12, 4)
        }
        return out
    }

    private fun parseHexGroupOrNull(g: String): Int? {
        if (g.isEmpty() || g.length > 4) return null
        return g.toIntOrNull(16)?.takeIf { it in 0..0xFFFF }
    }
}
