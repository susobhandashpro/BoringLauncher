package com.susobhandash.boringlink.data.features

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Telephony
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat

/**
 * Dynamically registers call and SMS broadcast receivers strictly when the user opts in
 * and grants the corresponding permissions. Never active when disabled.
 */
class CallAndSmsMonitor(
    context: Context,
    private val onIncomingCall: (state: String, rawNumber: String?, contactName: String?) -> Unit,
    private val onIncomingSms: (sender: String, contactName: String?, body: String) -> Unit
) {
    private val appContext = context.applicationContext
    private var phoneReceiver: BroadcastReceiver? = null
    private var smsReceiver: BroadcastReceiver? = null

    @Volatile
    private var lastCallState: String = TelephonyManager.EXTRA_STATE_IDLE

    @Volatile
    private var lastRingingNumberSentAtMs: Long = 0L

    @Volatile
    private var lastRingingNumber: String? = null

    @Synchronized
    fun syncRegistration(callsEnabled: Boolean, smsEnabled: Boolean) {
        val canCall = callsEnabled && hasPerm(Manifest.permission.READ_PHONE_STATE)
        val canSms = smsEnabled && hasPerm(Manifest.permission.RECEIVE_SMS)

        if (canCall && phoneReceiver == null) {
            val r = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    if (intent?.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
                    handlePhoneStateChanged(intent)
                }
            }
            phoneReceiver = r
            ContextCompat.registerReceiver(
                appContext,
                r,
                IntentFilter(TelephonyManager.ACTION_PHONE_STATE_CHANGED),
                ContextCompat.RECEIVER_EXPORTED
            )
        } else if (!canCall && phoneReceiver != null) {
            runCatching { appContext.unregisterReceiver(phoneReceiver) }
            phoneReceiver = null
        }

        if (canSms && smsReceiver == null) {
            val r = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    if (intent?.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
                    handleSmsReceived(intent)
                }
            }
            smsReceiver = r
            ContextCompat.registerReceiver(
                appContext,
                r,
                IntentFilter(Telephony.Sms.Intents.SMS_RECEIVED_ACTION),
                ContextCompat.RECEIVER_EXPORTED
            )
        } else if (!canSms && smsReceiver != null) {
            runCatching { appContext.unregisterReceiver(smsReceiver) }
            smsReceiver = null
        }
    }

    @Synchronized
    fun stopAll() {
        phoneReceiver?.let { runCatching { appContext.unregisterReceiver(it) } }
        smsReceiver?.let { runCatching { appContext.unregisterReceiver(it) } }
        phoneReceiver = null
        smsReceiver = null
    }

    @Suppress("DEPRECATION")
    private fun handlePhoneStateChanged(intent: Intent) {
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        val number = if (hasPerm(Manifest.permission.READ_CALL_LOG)) {
            intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)?.trim()?.takeIf { it.isNotEmpty() }
        } else {
            null
        }
        val now = System.currentTimeMillis()
        when (state) {
            TelephonyManager.EXTRA_STATE_RINGING -> {
                // Android often fires ACTION_PHONE_STATE_CHANGED twice on ringing: once without
                // number and once with number when READ_CALL_LOG is held.
                if (lastCallState == TelephonyManager.EXTRA_STATE_RINGING &&
                    number == null &&
                    (now - lastRingingNumberSentAtMs) < 4_000L
                ) {
                    return
                }
                if (lastCallState == TelephonyManager.EXTRA_STATE_RINGING &&
                    number != null &&
                    number == lastRingingNumber &&
                    (now - lastRingingNumberSentAtMs) < 4_000L
                ) {
                    return
                }
                lastCallState = TelephonyManager.EXTRA_STATE_RINGING
                lastRingingNumber = number
                lastRingingNumberSentAtMs = now
                val contactName = number?.let { resolveContactNameOrNull(it) }
                onIncomingCall("RINGING", number, contactName)
            }

            TelephonyManager.EXTRA_STATE_IDLE -> {
                val wasRinging = lastCallState == TelephonyManager.EXTRA_STATE_RINGING
                val prevNum = lastRingingNumber
                lastCallState = TelephonyManager.EXTRA_STATE_IDLE
                lastRingingNumber = null
                if (wasRinging) {
                    val contactName = prevNum?.let { resolveContactNameOrNull(it) }
                    onIncomingCall("ENDED", prevNum, contactName)
                }
            }

            TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                lastCallState = TelephonyManager.EXTRA_STATE_OFFHOOK
            }
        }
    }

    private fun handleSmsReceived(intent: Intent) {
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return
        val sender = messages.firstNotNullOfOrNull { it.displayOriginatingAddress ?: it.originatingAddress }
            ?.trim()?.takeIf { it.isNotEmpty() } ?: "Unknown"
        val body = messages.joinToString(separator = "") { it.messageBody.orEmpty() }.trim()
        if (body.isEmpty()) return
        val contactName = resolveContactNameOrNull(sender)
        onIncomingSms(sender, contactName, body)
    }

    private fun resolveContactNameOrNull(phoneNumber: String): String? {
        if (!hasPerm(Manifest.permission.READ_CONTACTS)) return null
        return runCatching {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(phoneNumber)
            )
            appContext.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0)?.takeIf { it.isNotBlank() } else null
            }
        }.getOrNull()
    }

    private fun hasPerm(permission: String): Boolean =
        ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED
}
