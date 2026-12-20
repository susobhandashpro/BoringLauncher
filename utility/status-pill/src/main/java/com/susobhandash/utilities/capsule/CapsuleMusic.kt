package com.susobhandash.utilities.capsule

import android.graphics.Bitmap
import android.media.session.PlaybackState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.roundToLong

// Weight chromatic pixels more than neutral borders, then mute the winning hue.
private fun albumColour(art: Bitmap): Color? {
    val sample = Bitmap.createScaledBitmap(art, 24, 24, true)
    val pixels = if (sample.config == Bitmap.Config.HARDWARE)
        sample.copy(Bitmap.Config.ARGB_8888, false) ?: return null else sample
    val weights = FloatArray(24)
    val hsv = FloatArray(3)
    for (y in 0 until 24) for (x in 0 until 24) {
        val pixel = pixels.getPixel(x, y)
        if (pixel ushr 24 < 128) continue
        android.graphics.Color.colorToHSV(pixel, hsv)
        if (hsv[1] > 0.13f && hsv[2] > 0.14f) {
            weights[(hsv[0] / 15).toInt() % 24] += hsv[1] * hsv[2]
        }
    }
    val best = weights.indices.maxBy { weights[it] }
    if (weights[best] < 3f) return null
    return Color(android.graphics.Color.HSVToColor(floatArrayOf(best * 15f + 7.5f, 0.48f, 0.98f)))
}

@Composable
internal fun albumTint(art: Bitmap?, reduced: Boolean): Color {
    val hue by produceState<Color?>(null, art) {
        value = if (art == null) null else withContext(Dispatchers.Default) {
            runCatching { albumColour(art) }.getOrNull()
        }
    }
    return animateColorAsState(
        hue ?: Color(0xFFAAC4E3), tween(if (reduced) 0 else 360), label = "Album light"
    ).value
}

@Composable
internal fun MusicTimeline(
    card: ActivityCard,
    accent: Color,
    ink: Color,
    style: TextStyle,
    reduced: Boolean,
    onSeek: (ActivityCard, Long) -> Unit
) {
    val duration = card.mediaDuration
    if (duration <= 0) return
    val enabled = card.mediaActions and PlaybackState.ACTION_SEEK_TO != 0L
    val progress = (card.mediaPosition.toFloat() / duration).coerceIn(0f, 1f)
    var drag by remember { mutableStateOf<Float?>(null) }
    var pending by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(pending) {
        if (pending != null) {
            delay(850)
            pending = null
        }
    }
    val smooth by animateFloatAsState(
        pending ?: progress,
        if (reduced || !card.playing || pending != null) snap() else tween(850, easing = LinearEasing),
        label = "Position"
    )
    val thickness by animateDpAsState(
        if (drag == null) 3.dp else 5.dp, tween(if (reduced) 0 else 110), label = "Scrub thickness"
    )
    fun commit(fraction: Float) {
        pending = fraction.coerceIn(0f, 1f)
        onSeek(card, (pending!!.toDouble() * duration).roundToLong())
    }
    val preview = drag ?: pending
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(clock(preview?.let { (it.toDouble() * duration).roundToLong() } ?: card.mediaPosition),
            style = style, color = ink, maxLines = 1)
        val scrub = if (!enabled) Modifier else Modifier
            .semantics { setProgress { commit(it); true } }
            .pointerInput(duration) {
                fun fraction(x: Float) = (x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                try {
                    detectHorizontalDragGestures(
                        onDragStart = { drag = fraction(it.x) },
                        onDragCancel = { drag = null },
                        onDragEnd = {
                            drag?.let { commit(it) }
                            drag = null
                        }
                    ) { change, _ ->
                        change.consume()
                        drag = fraction(change.position.x)
                    }
                } finally { drag = null }
            }
        Canvas(Modifier.weight(1f).height(20.dp).semantics {
            contentDescription = "Playback position"
            progressBarRangeInfo = ProgressBarRangeInfo(preview ?: progress, 0f..1f)
        }.then(scrub)) {
            val start = Offset(3.dp.toPx(), center.y)
            val end = Offset((size.width - start.x).coerceAtLeast(start.x), center.y)
            val thumb = Offset(start.x + (end.x - start.x) * (drag ?: smooth), center.y)
            drawLine(ink.copy(alpha = 0.2f), start, end, thickness.toPx(), StrokeCap.Round)
            drawLine(accent, start, thumb, thickness.toPx(), StrokeCap.Round)
            if (enabled) drawCircle(accent, (if (drag == null) 3.dp else 5.dp).toPx(), thumb)
        }
        Text(clock(duration), style = style, color = ink, maxLines = 1)
    }
}
