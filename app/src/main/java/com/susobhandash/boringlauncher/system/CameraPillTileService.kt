package com.susobhandash.boringlauncher.system

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.susobhandash.boringlauncher.R
import com.susobhandash.utilities.capsule.CapsuleRuntime

/**
 * 1-tap Quick Settings tile to toggle Camera-Cutout Status Pill Accessibility mode ON/OFF
 * using `WRITE_SECURE_SETTINGS` without opening Android Settings (keeps GPay coexistence easy).
 */
class CameraPillTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTileState()
    }

    override fun onTileAdded() {
        super.onTileAdded()
        refreshTileState()
    }

    override fun onClick() {
        super.onClick()
        if (!LauncherSystemActions.hasWriteSecureSettings(this)) {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { startActivityAndCollapse(intent) }
            return
        }

        val currentlyActive = CapsuleRuntime.enabled(this) || (
            LauncherSystemActions.isAccessibilityEnabled(this) &&
                CapsuleRuntime.prefs(this).getBoolean("accessibility_overlay", false)
            )
        val nextEnabled = !currentlyActive

        LauncherSystemActions.clearPausedAccessibilityFlag(this)
        CapsuleRuntime.setAccessibilityOverlay(this, nextEnabled)
        LauncherSystemActions.setPersistentAccessibilityEnabled(this, nextEnabled)
        CapsuleRuntime.setEnabled(this, nextEnabled)
        refreshTileState(overrideActive = nextEnabled)
    }

    private fun refreshTileState(overrideActive: Boolean? = null) {
        val tile = qsTile ?: return
        val hasGrant = LauncherSystemActions.hasWriteSecureSettings(this)
        val isActive = overrideActive ?: (
            CapsuleRuntime.enabled(this) || (
                LauncherSystemActions.isAccessibilityEnabled(this) &&
                    CapsuleRuntime.prefs(this).getBoolean("accessibility_overlay", false)
                )
            )
        tile.label = "Camera Pill"
        tile.icon = Icon.createWithResource(this, R.drawable.ic_qs_camera_pill)
        tile.state = when {
            isActive -> Tile.STATE_ACTIVE
            hasGrant -> Tile.STATE_INACTIVE
            else -> Tile.STATE_INACTIVE
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                isActive -> "Pill + Cutout ON"
                hasGrant -> "OFF (overlays off)"
                else -> "Open Accessibility"
            }
        }
        runCatching { tile.updateTile() }
    }

    companion object {
        fun requestTileSync(context: Context) {
            runCatching {
                requestListeningState(
                    context.applicationContext,
                    ComponentName(context.applicationContext, CameraPillTileService::class.java)
                )
            }
        }

        fun requestAddToQuickSettings(
            context: Context,
            onResult: (Int) -> Unit = {}
        ) {
            val sbm = context.getSystemService(StatusBarManager::class.java) ?: run {
                onResult(-1)
                return
            }
            val icon = Icon.createWithResource(context, R.drawable.ic_qs_camera_pill)
            runCatching {
                sbm.requestAddTileService(
                    ComponentName(context, CameraPillTileService::class.java),
                    "Camera Pill",
                    icon,
                    context.mainExecutor
                ) { resultCode ->
                    onResult(resultCode)
                }
            }.onFailure {
                onResult(-1)
            }
        }
    }
}
