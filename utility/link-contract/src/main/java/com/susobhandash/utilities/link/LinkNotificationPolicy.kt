package com.susobhandash.utilities.link

/**
 * Pure filtering and OTP-detection helpers shared across BoringLink notification and SMS handlers.
 */
object LinkNotificationPolicy {

    const val ACTION_DISMISS_ID = "__DISMISS__"

    fun shouldMirrorNotification(
        packageName: String,
        selfPackage: String,
        isOngoing: Boolean,
        isGroupSummary: Boolean,
        isMinImportance: Boolean,
        excludedPackages: Set<String>
    ): Boolean {
        if (packageName.isBlank()) return false
        if (packageName == selfPackage) return false
        if (packageName in excludedPackages) return false
        if (isOngoing) return false
        if (isGroupSummary) return false
        if (isMinImportance) return false
        return true
    }

    fun extractOtpCandidate(messageBody: String): String? {
        val text = messageBody.trim()
        if (text.length < 4) return null
        val lower = text.lowercase()
        val hasOtpContext = listOf("otp", "code", "pin", "verification", "verify", "passcode", "password")
            .any { lower.contains(it) }
        if (!hasOtpContext) return null
        val match = Regex("""\b(\d{4,8})\b""").find(text) ?: return null
        return match.groupValues[1]
    }
}
