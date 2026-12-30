package com.susobhandash.boringlink.service

import android.app.PendingIntent
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.susobhandash.boringlink.BoringLinkApplication
import com.susobhandash.boringlink.R

/**
 * Manual Quick Settings tile ("Send Clipboard") requiring zero Shizuku or background clipboard hacks.
 * Launches a brief focused translucent activity so Android 14+ grants primary clipboard read access.
 */
class ClipboardTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onTileAdded() {
        super.onTileAdded()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, ClipboardDispatchActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pending = PendingIntent.getActivity(
            this,
            5101,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching { startActivityAndCollapse(pending) }
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val peers = (application as? BoringLinkApplication)?.manager?.store?.peers?.value.orEmpty()
        tile.label = getString(R.string.qs_clipboard_label)
        tile.icon = Icon.createWithResource(this, R.drawable.ic_qs_clipboard_link)
        tile.state = if (peers.isNotEmpty()) Tile.STATE_INACTIVE else Tile.STATE_UNAVAILABLE
        tile.subtitle = when {
            peers.isEmpty() -> "Pair a device first"
            peers.size == 1 -> "To ${peers.first().name}"
            else -> "${peers.size} devices"
        }
        runCatching { tile.updateTile() }
    }

    companion object {
        fun requestAddTile(context: Context, onResult: (Int) -> Unit = {}) {
            val sbm = context.getSystemService(StatusBarManager::class.java) ?: run {
                onResult(-1)
                return
            }
            val icon = Icon.createWithResource(context, R.drawable.ic_qs_clipboard_link)
            runCatching {
                sbm.requestAddTileService(
                    ComponentName(context, ClipboardTileService::class.java),
                    context.getString(R.string.qs_clipboard_label),
                    icon,
                    context.mainExecutor
                ) { code -> onResult(code) }
            }.onFailure { onResult(-1) }
        }
    }
}
