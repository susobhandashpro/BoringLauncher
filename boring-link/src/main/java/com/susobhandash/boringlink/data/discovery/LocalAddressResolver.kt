package com.susobhandash.boringlink.data.discovery

import com.susobhandash.utilities.link.LinkNetworkPolicy
import java.net.Inet4Address
import java.net.NetworkInterface

data class LocalAddresses(
    val lanIps: List<String>,
    val vpnIps: List<String>
)

/**
 * Enumerates active local interface addresses split cleanly into LAN (Wi-Fi/Hotspot/Ethernet)
 * and Private VPN (Tailscale CGNAT / tun / wg) candidates, excluding cellular carrier NATs (rmnet/clat).
 */
object LocalAddressResolver {

    private val CELLULAR_PREFIXES = listOf(
        "rmnet", "v4-rmnet", "ccmni", "pdp", "wwan", "clat", "seth_w", "radio"
    )
    private val PREFERRED_LAN_PREFIXES = listOf(
        "wlan", "ap", "swlan", "softap", "eth", "usb", "rndis"
    )
    private val VPN_PREFIXES = listOf("tun", "wg", "tailscale")

    fun collectLocalAddresses(): LocalAddresses {
        val candidates = ArrayList<Pair<String, Inet4Address>>()
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        candidates.add(iface.name to addr)
                    }
                }
            }
        }
        return classifyInterfaces(candidates)
    }

    internal fun classifyInterfaces(entries: List<Pair<String, Inet4Address>>): LocalAddresses {
        val preferredLan = LinkedHashSet<String>()
        val otherLan = LinkedHashSet<String>()
        val vpn = LinkedHashSet<String>()

        for ((rawName, addr) in entries) {
            if (addr.isLoopbackAddress) continue
            val ifaceName = rawName.lowercase()
            if (CELLULAR_PREFIXES.any { ifaceName.startsWith(it) }) continue

            val host = addr.hostAddress ?: continue
            val isTunnelIface = VPN_PREFIXES.any { ifaceName.startsWith(it) }
            val isPreferredLan = PREFERRED_LAN_PREFIXES.any { ifaceName.startsWith(it) }

            when {
                LinkNetworkPolicy.isTailscaleCgnatAddress(addr) || isTunnelIface -> vpn.add(host)
                LinkNetworkPolicy.isPrivateLanAddress(addr) -> {
                    if (isPreferredLan) preferredLan.add(host) else otherLan.add(host)
                }
            }
        }
        return LocalAddresses(
            lanIps = (preferredLan + otherLan).toList(),
            vpnIps = vpn.toList()
        )
    }
}
