package com.susobhandash.boringlauncher.core.model

/**
 * Priority order for executing screen lock:
 * 1. [ACCESSIBILITY] when manually enabled (biometric-safe; do not disable on lock)
 * 2. [EPHEMERAL_ACCESSIBILITY] when WRITE_SECURE_SETTINGS is granted (biometric-safe & GPay-safe)
 * 3. [DEVICE_ADMIN] fallback when Device Admin is active (requires PIN/pattern on unlock)
 */
enum class ScreenLockBackend {
    ACCESSIBILITY,
    EPHEMERAL_ACCESSIBILITY,
    DEVICE_ADMIN,
    NONE
}

/**
 * Pure decision helper separating lock execution backend priority and enabled-service list edits
 * from Android framework APIs.
 */
object ScreenLockPlanner {

    fun resolveLockBackend(
        isDeviceAdminActive: Boolean,
        isAccessibilityActive: Boolean,
        hasWriteSecureSettings: Boolean = false
    ): ScreenLockBackend = when {
        isAccessibilityActive -> ScreenLockBackend.ACCESSIBILITY
        hasWriteSecureSettings -> ScreenLockBackend.EPHEMERAL_ACCESSIBILITY
        isDeviceAdminActive -> ScreenLockBackend.DEVICE_ADMIN
        else -> ScreenLockBackend.NONE
    }

    fun isAnyLockReady(
        isDeviceAdminActive: Boolean,
        isAccessibilityActive: Boolean,
        hasWriteSecureSettings: Boolean = false
    ): Boolean = resolveLockBackend(
        isDeviceAdminActive = isDeviceAdminActive,
        isAccessibilityActive = isAccessibilityActive,
        hasWriteSecureSettings = hasWriteSecureSettings
    ) != ScreenLockBackend.NONE

    /**
     * Parses a colon-separated `ENABLED_ACCESSIBILITY_SERVICES` string into normalized entries.
     */
    fun parseEnabledServices(rawList: String?): List<String> =
        rawList
            ?.split(':')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            .orEmpty()

    /**
     * Appends [targetComponent] if none of [equivalentNames] are already present, preserving all
     * existing enabled Accessibility services.
     */
    fun addServiceComponent(
        rawList: String?,
        targetComponent: String,
        equivalentNames: Set<String> = setOf(targetComponent)
    ): String {
        val current = parseEnabledServices(rawList)
        val alreadyListed = current.any { entry ->
            equivalentNames.any { eq -> entry.equals(eq, ignoreCase = true) }
        }
        return if (alreadyListed) {
            current.joinToString(":")
        } else {
            (current + targetComponent).joinToString(":")
        }
    }

    /**
     * Removes any entry matching [targetComponents] while preserving all other enabled services.
     */
    fun removeServiceComponent(
        rawList: String?,
        targetComponents: Set<String>
    ): String {
        val remaining = parseEnabledServices(rawList).filterNot { entry ->
            targetComponents.any { eq -> entry.equals(eq, ignoreCase = true) }
        }
        return remaining.joinToString(":")
    }

    fun shouldAutoPauseAccessibilityForLaunch(
        packageName: String,
        autoPauseEnabled: Boolean,
        autoPausePackages: Set<String>,
        hasWriteSecureSettings: Boolean,
        isAccessibilityActive: Boolean
    ): Boolean = autoPauseEnabled &&
        hasWriteSecureSettings &&
        isAccessibilityActive &&
        packageName.isNotBlank() &&
        packageName in autoPausePackages

    fun shouldAutoPauseForProtectedApp(
        packageName: String,
        autoPauseEnabled: Boolean,
        autoPausePackages: Set<String>,
        hasWriteSecureSettings: Boolean,
        isAccessibilityActive: Boolean,
        isPillEnabled: Boolean
    ): Boolean {
        if (!autoPauseEnabled || packageName.isBlank() || packageName !in autoPausePackages) {
            return false
        }
        return (hasWriteSecureSettings && isAccessibilityActive) || isPillEnabled
    }

    fun isSuggestedPaymentOrBankingApp(packageName: String, label: String): Boolean {
        val pkg = packageName.lowercase()
        val name = label.lowercase()
        if (pkg in KNOWN_PAYMENT_PACKAGES) return true
        return PAYMENT_KEYWORD_REGEX.containsMatchIn("$pkg $name")
    }

    private val KNOWN_PAYMENT_PACKAGES = setOf(
        "com.google.android.apps.nbu.paisa.user",
        "com.google.android.apps.walletnfcrel",
        "com.phonepe.app",
        "net.one97.paytm",
        "in.org.npci.upiapp",
        "com.dreamplug.androidapp",
        "in.amazon.mShop.android.shopping",
        "com.whatsapp",
        "com.csam.icici.bank.imobile",
        "com.snapwork.hdfc",
        "com.hdfcbank.android.now",
        "com.sbi.lotusintouch",
        "com.sbi.SBIFreedomPlus",
        "com.axis.mobile",
        "com.msf.kbank.mobile",
        "com.kotak811mobilebankingapp.instep"
    )

    private val PAYMENT_KEYWORD_REGEX = Regex(
        """\b(gpay|google\s*pay|wallet|upi|bhim|phonepe|paytm|cred|bank|banking|paisa|imobile|yono|hdfc|icici|sbi|axis|kotak|paypal|razorpay|stripe)\b""",
        RegexOption.IGNORE_CASE
    )
}
