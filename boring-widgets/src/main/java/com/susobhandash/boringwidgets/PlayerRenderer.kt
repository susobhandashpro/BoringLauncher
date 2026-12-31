package com.susobhandash.boringwidgets

import android.app.PendingIntent
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.os.SystemClock
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews

internal interface PlayerRenderer {
    fun render(context: Context, model: PlayerModel, actions: PlayerActions): RemoteViews
    fun renderTimingOnly(context: Context, timing: MediaTimingSnapshot): RemoteViews
}

internal class NothingPlayer(private val style: WidgetStyle) : PlayerRenderer {
    override fun renderTimingOnly(context: Context, timing: MediaTimingSnapshot): RemoteViews {
        val elapsedText = MediaProgressCalculator.formatElapsed(timing.positionMs)
        val durationText = MediaProgressCalculator.formatElapsed(timing.durationMs)
        fun partial(layoutId: Int) = RemoteViews(context.packageName, layoutId).apply {
            if (layoutId == R.layout.media_card_mini || layoutId == R.layout.media_card_bar) return@apply
            setViewVisibility(R.id.player_timing, View.VISIBLE)
            val useLiveChrono = timing.isPlaying &&
                timing.playbackSpeed in 0.99f..1.01f &&
                timing.positionMs < timing.durationMs
            if (useLiveChrono) {
                setViewVisibility(R.id.player_elapsed_chrono, View.VISIBLE)
                setViewVisibility(R.id.player_elapsed, View.GONE)
            } else {
                setViewVisibility(R.id.player_elapsed_chrono, View.GONE)
                setViewVisibility(R.id.player_elapsed, View.VISIBLE)
                setChronometer(R.id.player_elapsed_chrono, SystemClock.elapsedRealtime(), null, false)
                setTextViewText(R.id.player_elapsed, style.type(elapsedText))
            }
            setTextViewText(R.id.player_duration, style.type(durationText))
            setProgressBar(R.id.progress, 1000, timing.permille, false)
        }
        return style.variants(
            mapOf(
                SizeF(48f, 48f) to partial(R.layout.media_card_mini),
                SizeF(110f, 48f) to partial(R.layout.media_card_bar),
                SizeF(174f, 124f) to partial(R.layout.media_card_compact),
                SizeF(244f, 154f) to partial(R.layout.media_card_wide),
                SizeF(296f, 218f) to partial(R.layout.media_card_roomy)
            )
        )
    }

    override fun render(context: Context, model: PlayerModel, actions: PlayerActions): RemoteViews {
        val session = model.status as? PlayerStatus.Session
        val artwork = session?.artwork?.takeUnless { it.isRecycled }?.let(::widgetArtwork)
        val displayArtwork = artwork
        val accent = displayArtwork?.let(::artworkAccent) ?: style.secondary
        val timing = session?.timing
        val elapsedText = timing?.let { MediaProgressCalculator.formatElapsed(it.positionMs) }
        val durationText = timing?.let { MediaProgressCalculator.formatElapsed(it.durationMs) }
        val title = when (val status = model.status) {
            PlayerStatus.Idle -> model.openLabel.removePrefix("Open ").takeIf { it.isNotBlank() && it != "Choose a media app" } ?: "Music Player"
            PlayerStatus.AccessRequired -> "Music Player"
            is PlayerStatus.Session -> status.title
        }
        val supportingText = when (val status = model.status) {
            PlayerStatus.Idle -> if (model.openLabel == "Choose a media app") "Tap to select player" else "Tap to open player"
            PlayerStatus.AccessRequired -> "Allow notification access"
            is PlayerStatus.Session -> status.artist ?: status.source
        }
        val summary = listOfNotNull(
            title,
            supportingText,
            session?.source?.takeIf { it != supportingText },
            elapsedText?.let { "$it of $durationText" },
            model.openLabel
        ).joinToString(". ")

        fun layout(layoutId: Int, fallbackW: Float, fallbackH: Float) = RemoteViews(context.packageName, layoutId).apply {
            val isMini = layoutId == R.layout.media_card_mini
            val isBar = layoutId == R.layout.media_card_bar
            val wDp = if (context is PreviewContext) fallbackW else style.targetWidthDp.coerceAtLeast(fallbackW * 0.8f)
            val hDp = if (context is PreviewContext) fallbackH else style.targetHeightDp.coerceAtLeast(fallbackH * 0.8f)
            style.paint(this, widthDp = wDp, heightDp = hDp)
            setOnClickPendingIntent(R.id.media_open, actions.open)
            setContentDescription(R.id.media_open, summary)

            val artReserveDp = when (layoutId) {
                R.layout.media_card_roomy -> 128
                R.layout.media_card_wide -> 80
                R.layout.media_card_bar -> 144
                else -> 48
            }
            val textWidthDp = (wDp.toInt() - 28 - artReserveDp).coerceIn(64, 260)
            if (!isMini) {
                style.setFontText(
                    rv = this,
                    imgViewId = R.id.title,
                    text = title,
                    role = FontRole.DISPLAY,
                    color = style.ink,
                    sizeSp = when (layoutId) {
                        R.layout.media_card_roomy -> 19.5f
                        R.layout.media_card_wide -> 17.5f
                        R.layout.media_card_bar -> 13f
                        else -> 15.5f
                    },
                    maxWidthDp = textWidthDp,
                    maxLines = if (layoutId == R.layout.media_card_compact || isBar) 1 else 2,
                    bold = true,
                    contentDescription = null
                )
                val artistColor = when {
                    style.material || style.spec.accent != 0 -> style.accent
                    style.isLight || style.minimal -> style.secondary
                    else -> accent
                }
                style.setFontText(
                    rv = this,
                    imgViewId = R.id.source,
                    text = supportingText,
                    role = FontRole.BODY,
                    color = artistColor,
                    sizeSp = if (layoutId == R.layout.media_card_roomy) 13.5f else if (isBar) 10.5f else 12.5f,
                    maxWidthDp = textWidthDp,
                    maxLines = 1,
                    bold = false,
                    contentDescription = null
                )
            }

            if (!isMini && !isBar) {
                setTextColor(R.id.player_elapsed, style.secondary)
                setTextColor(R.id.player_elapsed_chrono, style.secondary)
                setTextColor(R.id.player_duration, style.secondary)
                tint(R.id.open_arrow, style.secondary)
            }
            if (!isMini) {
                tint(R.id.prev, style.ink)
                tint(R.id.next, style.ink)
            }
            tint(R.id.play, if (style.material || style.spec.accent != 0) style.accent else style.ink)
            setInt(
                R.id.play,
                "setBackgroundResource",
                when {
                    style.minimal -> R.drawable.bw_press
                    style.frosted -> R.drawable.pill_badge
                    style.material || style.isLight -> R.drawable.tonal_step
                    else -> R.drawable.player_play_surface
                }
            )
            if (style.frosted) {
                bgTint(R.id.play, style.badgeContainer)
            }
            if (displayArtwork == null) setImageViewResource(R.id.art, R.drawable.player_record)
            else setImageViewBitmap(R.id.art, displayArtwork)

            if (!isMini && !isBar) {
                setViewVisibility(R.id.player_timing, if (timing == null) View.GONE else View.VISIBLE)
                if (timing != null) {
                    val useLiveChrono = context !is PreviewContext &&
                        timing.isPlaying &&
                        timing.playbackSpeed in 0.99f..1.01f &&
                        timing.positionMs < timing.durationMs
                    if (useLiveChrono) {
                        val base = SystemClock.elapsedRealtime() - timing.positionMs
                        setViewVisibility(R.id.player_elapsed_chrono, View.VISIBLE)
                        setViewVisibility(R.id.player_elapsed, View.GONE)
                        setChronometer(R.id.player_elapsed_chrono, base, null, true)
                    } else {
                        setViewVisibility(R.id.player_elapsed_chrono, View.GONE)
                        setViewVisibility(R.id.player_elapsed, View.VISIBLE)
                        setChronometer(R.id.player_elapsed_chrono, SystemClock.elapsedRealtime(), null, false)
                        setTextViewText(R.id.player_elapsed, style.type(elapsedText.orEmpty()))
                    }
                    setTextViewText(R.id.player_duration, style.type(durationText.orEmpty()))
                    setProgressBar(R.id.progress, 1000, timing.permille, false)
                    setColorStateList(R.id.progress, "setProgressTintList", ColorStateList.valueOf(style.accent))
                    setColorStateList(
                        R.id.progress,
                        "setProgressBackgroundTintList",
                        ColorStateList.valueOf((style.ink and 0x00FFFFFF) or 0x33000000)
                    )
                }
            }

            val hasTransport = actions.previous != null || actions.toggle != null || actions.next != null
            setViewVisibility(R.id.player_transport, if (hasTransport) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.player_open_cta, if (session == null) View.VISIBLE else View.GONE)
            style.setFontText(
                rv = this,
                imgViewId = R.id.player_open_label,
                text = if (isMini) "Open" else model.openLabel,
                role = FontRole.BODY,
                color = if (style.minimal) style.ink else style.accent,
                sizeSp = if (isMini || isBar) 11f else 13f,
                maxWidthDp = if (isMini) 54 else (wDp.toInt() - 48).coerceIn(80, 240),
                maxLines = 1,
                bold = true,
                contentDescription = null
            )
            setInt(R.id.player_open_cta, "setBackgroundResource", R.drawable.bw_press)
            setOnClickPendingIntent(R.id.player_open_cta, if (session == null) actions.open else null)

            val playing = session?.playing == true
            setImageViewResource(R.id.play, if (playing) R.drawable.player_pause else R.drawable.player_play)
            if (!isMini) {
                bindControl(R.id.prev, "Previous track", actions.previous)
                bindControl(R.id.next, "Next track", actions.next)
            }
            bindControl(R.id.play, if (playing) "Pause" else "Play", actions.toggle)
        }

        return style.variants(
            mapOf(
                SizeF(48f, 48f) to layout(R.layout.media_card_mini, 56f, 56f),
                SizeF(110f, 48f) to layout(R.layout.media_card_bar, 132f, 54f),
                SizeF(174f, 124f) to layout(R.layout.media_card_compact, 174f, 124f),
                SizeF(244f, 154f) to layout(R.layout.media_card_wide, 244f, 154f),
                SizeF(296f, 218f) to layout(R.layout.media_card_roomy, 296f, 218f)
            )
        )
    }

    private fun RemoteViews.bindControl(id: Int, label: String, action: PendingIntent?) {
        setViewVisibility(id, if (action == null) View.INVISIBLE else View.VISIBLE)
        setContentDescription(id, label)
        setOnClickPendingIntent(id, action)
    }

    private fun artworkAccent(art: Bitmap): Int? = runCatching {
        val sample = Bitmap.createScaledBitmap(art, 6, 6, true)
        val pixels = if (sample.config == Bitmap.Config.HARDWARE)
            sample.copy(Bitmap.Config.ARGB_8888, false) ?: return null else sample
        val colors = List(36) { pixels.getPixel(it % 6, it / 6) }
        fun channel(shift: Int) = 151 + colors.sumOf { it shr shift and 255 } * 104 / (36 * 255)
        android.graphics.Color.rgb(channel(16), channel(8), channel(0))
    }.getOrNull()

    private fun widgetArtwork(art: Bitmap): Bitmap {
        val scale = minOf(1f, 224f / maxOf(art.width, art.height))
        return Bitmap.createScaledBitmap(
            art,
            (art.width * scale).toInt().coerceAtLeast(1),
            (art.height * scale).toInt().coerceAtLeast(1),
            true
        )
    }
}

internal fun drawableToWidgetBitmap(drawable: android.graphics.drawable.Drawable, sizePx: Int = 128): Bitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
        val bmp = drawable.bitmap
        val scale = minOf(1f, sizePx.toFloat() / maxOf(bmp.width, bmp.height).coerceAtLeast(1))
        return Bitmap.createScaledBitmap(
            bmp,
            (bmp.width * scale).toInt().coerceAtLeast(1),
            (bmp.height * scale).toInt().coerceAtLeast(1),
            true
        )
    }
    val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    drawable.setBounds(0, 0, sizePx, sizePx)
    drawable.draw(canvas)
    return out
}
