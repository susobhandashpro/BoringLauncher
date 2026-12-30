package com.susobhandash.utilities.link

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkNetworkPolicyTest {

    @Test
    fun lanOnly_allowsRfc1918AndLinkLocal_rejectsPublicCgnatAndHostnames() {
        assertTrue(LinkNetworkPolicy.isEndpointAllowed("192.168.1.42", LinkNetworkMode.LAN_ONLY))
        assertTrue(LinkNetworkPolicy.isEndpointAllowed("10.0.0.5", LinkNetworkMode.LAN_ONLY))
        assertTrue(LinkNetworkPolicy.isEndpointAllowed("172.16.0.1", LinkNetworkMode.LAN_ONLY))
        assertTrue(LinkNetworkPolicy.isEndpointAllowed("172.31.255.254", LinkNetworkMode.LAN_ONLY))
        assertTrue(LinkNetworkPolicy.isEndpointAllowed("169.254.10.1", LinkNetworkMode.LAN_ONLY))
        assertTrue(LinkNetworkPolicy.isEndpointAllowed("fe80::1%wlan0", LinkNetworkMode.LAN_ONLY))
        assertTrue(LinkNetworkPolicy.isEndpointAllowed("fd12:3456:789a::1", LinkNetworkMode.LAN_ONLY))

        // 172.15/32 boundary check
        assertFalse(LinkNetworkPolicy.isEndpointAllowed("172.15.255.255", LinkNetworkMode.LAN_ONLY))
        assertFalse(LinkNetworkPolicy.isEndpointAllowed("172.32.0.1", LinkNetworkMode.LAN_ONLY))

        // Public IP, Tailscale CGNAT, Tailscale IPv6, and hostnames blocked in LAN_ONLY
        assertFalse(LinkNetworkPolicy.isEndpointAllowed("8.8.8.8", LinkNetworkMode.LAN_ONLY))
        assertFalse(LinkNetworkPolicy.isEndpointAllowed("100.64.0.1", LinkNetworkMode.LAN_ONLY))
        assertFalse(LinkNetworkPolicy.isEndpointAllowed("fd7a:115c:a1e0::1", LinkNetworkMode.LAN_ONLY))
        assertFalse(
            LinkNetworkPolicy.isEndpointAllowed(
                hostOrIp = "pixel-8.tailnet.ts.net",
                mode = LinkNetworkMode.LAN_ONLY,
                explicitlySavedHosts = setOf("pixel-8.tailnet.ts.net")
            )
        )
        assertFalse(LinkNetworkPolicy.isEndpointAllowed("127.0.0.1", LinkNetworkMode.LAN_ONLY))
    }

    @Test
    fun vpnMode_allowsTailscaleCgnatAndSavedHosts_stillBlocksArbitraryPublicIps() {
        assertTrue(LinkNetworkPolicy.isEndpointAllowed("100.64.0.1", LinkNetworkMode.LAN_AND_PRIVATE_VPN))
        assertTrue(LinkNetworkPolicy.isEndpointAllowed("100.127.255.254", LinkNetworkMode.LAN_AND_PRIVATE_VPN))
        assertTrue(LinkNetworkPolicy.isEndpointAllowed("fd7a:115c:a1e0::1234", LinkNetworkMode.LAN_AND_PRIVATE_VPN))

        // Exact CGNAT boundaries 100.63.255.255 and 100.128.0.0 are public unless explicitly saved
        assertFalse(LinkNetworkPolicy.isEndpointAllowed("100.63.255.255", LinkNetworkMode.LAN_AND_PRIVATE_VPN))
        assertFalse(LinkNetworkPolicy.isEndpointAllowed("100.128.0.0", LinkNetworkMode.LAN_AND_PRIVATE_VPN))
        assertFalse(LinkNetworkPolicy.isEndpointAllowed("1.1.1.1", LinkNetworkMode.LAN_AND_PRIVATE_VPN))

        assertTrue(
            LinkNetworkPolicy.isEndpointAllowed(
                hostOrIp = "oneplus-pad.tailnet.ts.net",
                mode = LinkNetworkMode.LAN_AND_PRIVATE_VPN,
                explicitlySavedHosts = setOf("oneplus-pad.tailnet.ts.net")
            )
        )
        assertFalse(
            LinkNetworkPolicy.isEndpointAllowed(
                hostOrIp = "unpaired.tailnet.ts.net",
                mode = LinkNetworkMode.LAN_AND_PRIVATE_VPN,
                explicitlySavedHosts = setOf("oneplus-pad.tailnet.ts.net")
            )
        )
    }

    @Test
    fun endpointValidation_rejectsUrlsSpacesAndControlInput() {
        assertTrue(LinkNetworkPolicy.isValidPeerEndpointInput("100.80.12.5"))
        assertTrue(LinkNetworkPolicy.isValidPeerEndpointInput("pixel-8.tailnet.ts.net"))
        assertFalse(LinkNetworkPolicy.isValidPeerEndpointInput("https://100.80.12.5"))
        assertFalse(LinkNetworkPolicy.isValidPeerEndpointInput("100.80.12.5/path"))
        assertFalse(LinkNetworkPolicy.isValidPeerEndpointInput("pixel 8"))
    }
}
