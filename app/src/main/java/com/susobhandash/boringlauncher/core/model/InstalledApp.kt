package com.susobhandash.boringlauncher.core.model

import android.graphics.drawable.Drawable

/**
 * Represents a launchable activity discovered across device user profiles.
 */
data class InstalledApp(
    val appKey: String,
    val packageName: String,
    val activityName: String,
    val userSerial: Long,
    val label: String,
    val systemCategory: Int,
    val isSystemApp: Boolean,
    val isPrivateProfile: Boolean = false
)

/**
 * Native dynamic/static/pinned Android app shortcut shown in the long-press menu.
 */
data class AppShortcutItem(
    val id: String,
    val packageName: String,
    val userSerial: Long,
    val shortLabel: String,
    val longLabel: String?,
    val icon: Drawable?
)

object AppKey {
    fun build(userSerial: Long, packageName: String, activityName: String): String {
        return "$userSerial:$packageName/$activityName"
    }
}
