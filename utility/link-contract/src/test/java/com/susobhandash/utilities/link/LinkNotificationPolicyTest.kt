package com.susobhandash.utilities.link

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkNotificationPolicyTest {

    @Test
    fun shouldMirrorNotification_blocksSelfOngoingGroupSummaryMinAndExcluded() {
        assertTrue(
            LinkNotificationPolicy.shouldMirrorNotification(
                packageName = "org.thoughtcrime.securesms",
                selfPackage = LinkContract.BORING_LINK_PACKAGE,
                isOngoing = false,
                isGroupSummary = false,
                isMinImportance = false,
                excludedPackages = setOf("com.example.noisy")
            )
        )
        assertFalse(
            LinkNotificationPolicy.shouldMirrorNotification(
                packageName = LinkContract.BORING_LINK_PACKAGE,
                selfPackage = LinkContract.BORING_LINK_PACKAGE,
                isOngoing = false,
                isGroupSummary = false,
                isMinImportance = false,
                excludedPackages = emptySet()
            )
        )
        assertFalse(
            LinkNotificationPolicy.shouldMirrorNotification(
                packageName = "com.example.noisy",
                selfPackage = LinkContract.BORING_LINK_PACKAGE,
                isOngoing = false,
                isGroupSummary = false,
                isMinImportance = false,
                excludedPackages = setOf("com.example.noisy")
            )
        )
        assertFalse(
            LinkNotificationPolicy.shouldMirrorNotification(
                packageName = "com.whatsapp",
                selfPackage = LinkContract.BORING_LINK_PACKAGE,
                isOngoing = true,
                isGroupSummary = false,
                isMinImportance = false,
                excludedPackages = emptySet()
            )
        )
        assertFalse(
            LinkNotificationPolicy.shouldMirrorNotification(
                packageName = "com.whatsapp",
                selfPackage = LinkContract.BORING_LINK_PACKAGE,
                isOngoing = false,
                isGroupSummary = true,
                isMinImportance = false,
                excludedPackages = emptySet()
            )
        )
    }

    @Test
    fun extractOtpCandidate_detectsCodesWithContextAndIgnoresPlainNumbers() {
        assertEquals("482910", LinkNotificationPolicy.extractOtpCandidate("Your OTP for login is 482910. Do not share."))
        assertEquals("7319", LinkNotificationPolicy.extractOtpCandidate("Use verification code 7319 within 5 mins"))
        assertNull(LinkNotificationPolicy.extractOtpCandidate("Your order total is 1499 rupees"))
    }

    @Test
    fun mirroredNotifAction_roundTripsJson() {
        val actions = listOf(
            MirroredNotifAction(id = "0", label = "Reply", hasRemoteInput = true),
            MirroredNotifAction(id = "1", label = "Mark read", hasRemoteInput = false)
        )
        val decoded = MirroredNotifAction.decodeList(MirroredNotifAction.encodeList(actions))
        assertEquals(actions, decoded)
    }
}
