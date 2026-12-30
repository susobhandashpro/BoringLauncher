package com.susobhandash.boringlink.data.store

import android.content.Context
import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.susobhandash.boringlink.core.model.LinkPreferences
import com.susobhandash.utilities.link.LinkNetworkMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.boringLinkDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "boring_link_prefs"
)

class LinkPreferencesRepository(private val context: Context) {

    val preferences: Flow<LinkPreferences> = context.boringLinkDataStore.data.map { prefs ->
        val rawMode = prefs[KEY_NETWORK_MODE]
        val mode = LinkNetworkMode.entries.firstOrNull { it.name == rawMode } ?: LinkNetworkMode.LAN_ONLY
        val defaultName = defaultDeviceDisplayName()
        val excludedRaw = prefs[KEY_EXCLUDED_NOTIF_PACKAGES].orEmpty()
        val excludedSet = excludedRaw.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        LinkPreferences(
            onboardingCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false,
            deviceName = prefs[KEY_DEVICE_NAME]?.takeIf { it.isNotBlank() } ?: defaultName,
            serviceEnabled = prefs[KEY_SERVICE_ENABLED] ?: true,
            networkMode = mode,
            autoWriteIncomingClipboard = prefs[KEY_AUTO_WRITE_CLIPBOARD] ?: false,
            mirrorNotificationsOutgoing = prefs[KEY_MIRROR_NOTIFS_OUT] ?: false,
            mirrorNotificationsIncoming = prefs[KEY_MIRROR_NOTIFS_IN] ?: false,
            excludedNotificationPackages = excludedSet,
            dndSyncEnabled = prefs[KEY_DND_SYNC_ENABLED] ?: false,
            forwardCallsEnabled = prefs[KEY_FORWARD_CALLS_ENABLED] ?: false,
            forwardSmsEnabled = prefs[KEY_FORWARD_SMS_ENABLED] ?: false,
            receiveCallSmsAlertsEnabled = prefs[KEY_RECEIVE_CALL_SMS_ALERTS] ?: true
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.boringLinkDataStore.edit { it[KEY_ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setDeviceName(name: String) {
        val cleaned = name.trim().take(48)
        context.boringLinkDataStore.edit { prefs ->
            if (cleaned.isEmpty()) prefs.remove(KEY_DEVICE_NAME) else prefs[KEY_DEVICE_NAME] = cleaned
        }
    }

    suspend fun setServiceEnabled(enabled: Boolean) {
        context.boringLinkDataStore.edit { it[KEY_SERVICE_ENABLED] = enabled }
    }

    suspend fun setNetworkMode(mode: LinkNetworkMode) {
        context.boringLinkDataStore.edit { it[KEY_NETWORK_MODE] = mode.name }
    }

    suspend fun setAutoWriteIncomingClipboard(enabled: Boolean) {
        context.boringLinkDataStore.edit { it[KEY_AUTO_WRITE_CLIPBOARD] = enabled }
    }

    suspend fun setMirrorNotificationsOutgoing(enabled: Boolean) {
        context.boringLinkDataStore.edit { it[KEY_MIRROR_NOTIFS_OUT] = enabled }
    }

    suspend fun setMirrorNotificationsIncoming(enabled: Boolean) {
        context.boringLinkDataStore.edit { it[KEY_MIRROR_NOTIFS_IN] = enabled }
    }

    suspend fun setExcludedNotificationPackages(packages: Set<String>) {
        val cleaned = packages.map { it.trim() }.filter { it.isNotEmpty() }.toSortedSet().joinToString(",")
        context.boringLinkDataStore.edit { prefs ->
            if (cleaned.isEmpty()) prefs.remove(KEY_EXCLUDED_NOTIF_PACKAGES)
            else prefs[KEY_EXCLUDED_NOTIF_PACKAGES] = cleaned
        }
    }

    suspend fun setDndSyncEnabled(enabled: Boolean) {
        context.boringLinkDataStore.edit { it[KEY_DND_SYNC_ENABLED] = enabled }
    }

    suspend fun setForwardCallsEnabled(enabled: Boolean) {
        context.boringLinkDataStore.edit { it[KEY_FORWARD_CALLS_ENABLED] = enabled }
    }

    suspend fun setForwardSmsEnabled(enabled: Boolean) {
        context.boringLinkDataStore.edit { it[KEY_FORWARD_SMS_ENABLED] = enabled }
    }

    suspend fun setReceiveCallSmsAlertsEnabled(enabled: Boolean) {
        context.boringLinkDataStore.edit { it[KEY_RECEIVE_CALL_SMS_ALERTS] = enabled }
    }

    companion object {
        private val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        private val KEY_DEVICE_NAME = stringPreferencesKey("device_name")
        private val KEY_SERVICE_ENABLED = booleanPreferencesKey("service_enabled")
        private val KEY_NETWORK_MODE = stringPreferencesKey("network_mode")
        private val KEY_AUTO_WRITE_CLIPBOARD = booleanPreferencesKey("auto_write_clipboard")
        private val KEY_MIRROR_NOTIFS_OUT = booleanPreferencesKey("mirror_notifs_outgoing")
        private val KEY_MIRROR_NOTIFS_IN = booleanPreferencesKey("mirror_notifs_incoming")
        private val KEY_EXCLUDED_NOTIF_PACKAGES = stringPreferencesKey("excluded_notif_packages")
        private val KEY_DND_SYNC_ENABLED = booleanPreferencesKey("dnd_sync_enabled")
        private val KEY_FORWARD_CALLS_ENABLED = booleanPreferencesKey("forward_calls_enabled")
        private val KEY_FORWARD_SMS_ENABLED = booleanPreferencesKey("forward_sms_enabled")
        private val KEY_RECEIVE_CALL_SMS_ALERTS = booleanPreferencesKey("receive_call_sms_alerts")

        fun defaultDeviceDisplayName(): String {
            val mfg = Build.MANUFACTURER.trim()
            val model = Build.MODEL.trim()
            if (model.isEmpty()) return mfg.ifEmpty { "Android Device" }
            if (mfg.isEmpty() || model.startsWith(mfg, ignoreCase = true)) {
                return model
            }
            return "$mfg $model"
        }
    }
}
