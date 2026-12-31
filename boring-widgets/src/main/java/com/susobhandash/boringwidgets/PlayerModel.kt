package com.susobhandash.boringwidgets

import android.app.PendingIntent
import android.graphics.Bitmap

internal data class PlayerModel(val openLabel: String, val status: PlayerStatus)

internal sealed interface PlayerStatus {
    data object Idle : PlayerStatus
    data object AccessRequired : PlayerStatus
    data class Session(
        val title: String,
        val artist: String?,
        val source: String,
        val sourcePackage: String,
        val artwork: Bitmap?,
        val playing: Boolean,
        val timing: MediaTimingSnapshot?
    ) : PlayerStatus
}

internal data class PlayerActions(
    val open: PendingIntent,
    val previous: PendingIntent? = null,
    val toggle: PendingIntent? = null,
    val next: PendingIntent? = null
)
