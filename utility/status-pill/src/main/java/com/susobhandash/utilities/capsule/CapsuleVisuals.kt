package com.susobhandash.utilities.capsule

import android.app.PendingIntent
import android.graphics.Bitmap
import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontFamily

enum class PillExpandedStyle(val id: String) {
    BLACK("black"),
    THEME("theme");

    companion object {
        fun fromId(id: String?): PillExpandedStyle =
            entries.firstOrNull { it.id == id } ?: BLACK
    }
}

enum class PillMode {
    CIRCLE,
    COMPACT_PILL,
    PEEK,
    EXPANDED
}

data class ProgressSegment(val length: Int, val color: Int)
data class ProgressPoint(val position: Int, val color: Int)

data class CapsuleProgress(
    val current: Int,
    val max: Int,
    val indeterminate: Boolean = false,
    val segments: List<ProgressSegment> = emptyList(),
    val points: List<ProgressPoint> = emptyList(),
    val trackerIcon: Bitmap? = null,
    val startIcon: Bitmap? = null,
    val endIcon: Bitmap? = null
) {
    val fraction: Float?
        get() = if (!indeterminate && max > 0) (current.toFloat() / max).coerceIn(0f, 1f) else null

    val primaryColor: Int?
        get() = segments.firstOrNull { it.color != 0 }?.color
}

/** Resolved by the host's actual theme; standalone hosts can supply their own appearance. */
data class CapsuleAppearance(
    val container: Color = Color(0xFF1A1A1D),
    val ink: Color = Color(0xFFF4F4F5),
    val secondary: Color = Color(0xFFB4B4BC),
    val border: Color = Color(0x33FFFFFF),
    val accent: Color = Color(0xFFBCA6FF),
    val font: FontFamily = FontFamily.Default,
    val typography: Typography = Typography(),
    val backdrop: ImageBitmap? = null,
    val frosted: Boolean = false,
    val fontScale: Float = 1f
)

data class CapsuleAction(val title: String, val intent: PendingIntent, val icon: Bitmap? = null)

data class ActivityCard(
    val id: String,
    val label: String,
    val title: String,
    val detail: String,
    val action: PendingIntent? = null,
    val progress: Float? = null,
    val timerEnd: Long? = null,
    val timerStart: Long? = null,
    val media: Boolean = false,
    val icon: Bitmap? = null,
    val artwork: Bitmap? = null,
    val largeIcon: Bitmap? = null,
    val actions: List<CapsuleAction> = emptyList(),
    val playing: Boolean = false,
    val mediaToken: android.media.session.MediaSession.Token? = null,
    val trackId: String? = null,
    val mediaPosition: Long = 0,
    val mediaDuration: Long = 0,
    val mediaActions: Long = 0,
    val activity: String? = null,
    val clockMetric: ClockMetric? = null,
    val pkg: String = "",
    val shortText: String? = null,
    val progressStyle: CapsuleProgress? = null,
    val promoted: Boolean = false,
    val liveInfo: LiveInfo? = null,
    val foregroundProgress: Boolean = false,
    val incoming: Boolean = false,
    val arrivalUntil: Long = 0,
    val finish: PillFinish? = null,
    val burstCount: Int = 1,
    val batteryFraction: Float? = null
) {
    val kind: String
        get() = activity ?: when {
            media -> "music"
            id == "charge" -> "battery"
            timerEnd != null || timerStart != null || id == "stopwatch" -> "timer"
            progressStyle != null || progress != null || promoted || label.endsWith(" · Order") -> "order"
            id == "idle" -> "idle"
            else -> "notification"
        }

    val isOngoingActivity: Boolean
        get() = kind in setOf("music", "timer", "recording", "call", "order", "battery", "camera")

    val effectiveProgress: Float?
        get() = progressStyle?.fraction ?: progress ?: batteryFraction
}

data class CapsuleGeometry(
    val screenWidth: Int = 1,
    val screenHeight: Int = 1,
    val cameraLeft: Float = 0f,
    val cameraTop: Float = 0f,
    val cameraWidth: Float = 1f,
    val cameraHeight: Float = 1f,
    val circleSize: Float = 1f,
    val circleCenterX: Float = 0f,
    val circleCenterY: Float = 0f,
    val circleHitLeft: Int = 0,
    val circleHitTop: Int = 0,
    val circleHitSize: Int = 1,
    val satelliteSide: Int = 0,
    val compactLeft: Int = 0,
    val compactTop: Int = 0,
    val compactWidth: Int = 1,
    val compactHeight: Int = 1,
    val peekLeft: Int = 0,
    val peekTop: Int = 0,
    val peekWidth: Int = 1,
    val peekHeight: Int = 1,
    val panelLeft: Int = 0,
    val panelTop: Int = 0,
    val panelWidth: Int = 1,
    val panelHeight: Int = 1,
    val panelCornerPx: Float = 64f,
    val cameraClearTop: Float = 0f,
    val hostLeft: Int = 0,
    val hostTop: Int = 0,
    val hostWidth: Int = 1,
    val hostHeight: Int = 1,
    val pathAvailable: Boolean = false
)

data class CapsuleScene(
    val card: ActivityCard = ActivityCard("idle", "", "", ""),
    val ongoingCard: ActivityCard? = null,
    val companions: List<ActivityCard> = emptyList(),
    val count: Int = 0,
    val index: Int = 0,
    val mode: PillMode = PillMode.CIRCLE,
    val expanded: Boolean = false,
    val previewing: Boolean = false,
    val drag: Float? = null,
    val pages: List<ActivityCard> = emptyList(),
    val releaseVelocity: Float = 0f,
    val geometry: CapsuleGeometry = CapsuleGeometry(),
    val appearance: CapsuleAppearance = CapsuleAppearance(),
    val expandedStyle: PillExpandedStyle = PillExpandedStyle.BLACK,
    val showActivityRing: Boolean = true,
    val reduced: Boolean = false
)
