package com.susobhandash.boringlauncher.system

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent

/**
 * Minimal Device Admin receiver granted only the `force-lock` policy so double-tap and lock
 * shortcuts can turn off the screen without enabling an Accessibility Service.
 */
class BoringDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        return "Double-tap to lock and quick Lock buttons will stop locking the screen if Device Admin is removed."
    }
}
