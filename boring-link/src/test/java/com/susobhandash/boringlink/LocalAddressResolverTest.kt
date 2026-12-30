package com.susobhandash.boringlink

import com.susobhandash.boringlink.data.discovery.LocalAddressResolver
import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.Inet4Address
import java.net.InetAddress

class LocalAddressResolverTest {

    @Test
    fun classifyInterfaces_excludesCellularRmnetAndPrioritizesWlan() {
        val entries = listOf(
            "rmnet16" to (InetAddress.getByName("10.22.29.238") as Inet4Address),
            "v4-rmnet16" to (InetAddress.getByName("192.0.0.4") as Inet4Address),
            "ccmni0" to (InetAddress.getByName("172.20.1.9") as Inet4Address),
            "eth0" to (InetAddress.getByName("192.168.50.10") as Inet4Address),
            "wlan0" to (InetAddress.getByName("192.168.1.8") as Inet4Address),
            "tun0" to (InetAddress.getByName("100.80.12.5") as Inet4Address)
        )
        val result = LocalAddressResolver.classifyInterfaces(entries)
        assertEquals(listOf("192.168.50.10", "192.168.1.8"), result.lanIps)
        assertEquals(listOf("100.80.12.5"), result.vpnIps)
    }
}
