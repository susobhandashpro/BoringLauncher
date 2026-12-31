package com.susobhandash.boringwidgets

import android.app.PendingIntent
import android.content.Context
import android.text.Layout
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import kotlin.math.roundToInt

internal interface VolumeRenderer {
    fun render(
        context: Context,
        model: VolumeWidgetModel,
        click: (String) -> PendingIntent
    ): RemoteViews
}

internal class NothingVolume(private val style: WidgetStyle) : VolumeRenderer {
    private val COMPACT_MARKS = 7
    private val marks = intArrayOf(
        R.id.slider_mark_0, R.id.slider_mark_1, R.id.slider_mark_2, R.id.slider_mark_3,
        R.id.slider_mark_4, R.id.slider_mark_5, R.id.slider_mark_6, R.id.slider_mark_7,
        R.id.slider_mark_8, R.id.slider_mark_9, R.id.slider_mark_10
    )

    override fun render(
        context: Context,
        model: VolumeWidgetModel,
        click: (String) -> PendingIntent
    ): RemoteViews {
        val mini = renderSlider(context, model, R.layout.dial_volume_mini, 0, click, 56f, 56f)
        val bar = renderSlider(context, model, R.layout.dial_volume_bar, 0, click, 128f, 54f)
        val compact = renderSlider(context, model, R.layout.dial_volume_compact, COMPACT_MARKS, click, 116f, 132f)
        val wide = renderSlider(context, model, R.layout.dial_volume_wide, marks.size, click, 228f, 132f)
        val tall = renderSlider(context, model, R.layout.dial_volume_tall, marks.size, click, 166f, 224f)
        return style.variants(mapOf(
            SizeF(48f, 48f) to mini,
            SizeF(110f, 48f) to bar,
            SizeF(116f, 132f) to compact,
            SizeF(228f, 132f) to wide,
            SizeF(166f, 224f) to tall,
            SizeF(276f, 218f) to renderSlider(context, model, R.layout.dial_volume_roomy, marks.size, click, 276f, 218f)
        ))
    }

    private fun renderSlider(
        context: Context,
        model: VolumeWidgetModel,
        layout: Int,
        capacity: Int,
        click: (String) -> PendingIntent,
        fallbackW: Float,
        fallbackH: Float
    ) = RemoteViews(context.packageName, layout).apply {
        val (stream, reading) = model
        val isMini = layout == R.layout.dial_volume_mini
        val isBar = layout == R.layout.dial_volume_bar
        val wDp = if (context is PreviewContext) fallbackW else style.targetWidthDp.coerceAtLeast(fallbackW * 0.8f)
        val hDp = if (context is PreviewContext) fallbackH else style.targetHeightDp.coerceAtLeast(fallbackH * 0.8f)
        val audible = reading.state == VolumeState.AUDIBLE
        val icon = when (reading.state) {
            VolumeState.AUDIBLE -> if (stream == VolumeStream.RING) R.drawable.slider_bell else R.drawable.slider_speaker
            VolumeState.MUTED -> R.drawable.slider_muted
            VolumeState.SILENT -> R.drawable.slider_bell_silent
            VolumeState.VIBRATE -> R.drawable.slider_vibrate
            VolumeState.FIXED -> R.drawable.slider_fixed
        }
        val status = when (reading.state) {
            VolumeState.AUDIBLE -> "${reading.percent} percent"
            VolumeState.VIBRATE -> "vibrate mode"
            else -> reading.state.label
        }
        if (layout != R.layout.dial_volume_compact) {
            setImageViewResource(R.id.slider_icon, icon)
            tint(R.id.slider_icon, if (style.material) style.accent else style.secondary)
        }
        style.paint(this, widthDp = wDp, heightDp = hDp)
        if (!isMini && !isBar && layout != R.layout.dial_volume_compact) {
            style.setFontText(
                rv = this,
                imgViewId = R.id.volume_title,
                text = "Volume",
                role = FontRole.DISPLAY,
                color = style.ink,
                sizeSp = 14f,
                maxWidthDp = 90,
                bold = true,
                contentDescription = null
            )
        }

        val showLevel = layout == R.layout.dial_volume_tall || layout == R.layout.dial_volume_roomy
        if (!isMini && !isBar) {
            setViewVisibility(R.id.slider_level, if (showLevel) View.VISIBLE else View.GONE)
        }
        if (showLevel) {
            style.setFontText(
                rv = this,
                imgViewId = R.id.slider_level,
                text = "Level ${reading.level} of ${reading.maximum}",
                role = FontRole.MONO,
                color = style.secondary,
                sizeSp = 11.5f,
                maxWidthDp = 120,
                bold = false,
                contentDescription = null
            )
        }
        setViewVisibility(R.id.slider_reading, if (audible) View.VISIBLE else View.GONE)
        setViewVisibility(R.id.slider_status, if (audible) View.GONE else View.VISIBLE)
        val readout = if (audible) R.id.slider_reading else R.id.slider_status
        val readoutText = if (audible) "${reading.percent}%" else reading.state.label
        val readoutColor = if (audible && style.material) style.accent else style.ink
        val readoutSize = when {
            isMini -> 17f
            isBar -> 18f
            layout == R.layout.dial_volume_compact -> 24f
            !audible -> 22f
            else -> 30f
        }
        style.setFontText(
            rv = this,
            imgViewId = readout,
            text = readoutText,
            role = FontRole.DISPLAY,
            color = readoutColor,
            sizeSp = readoutSize,
            maxWidthDp = if (isMini) 56 else if (isBar) 64 else (wDp.toInt() - 128).coerceIn(76, 180),
            bold = true,
            contentDescription = "${stream.label} volume, $status, level ${reading.level} of ${reading.maximum}"
        )

        fun select(view: Int, target: VolumeStream) {
            val selected = target == stream
            setInt(view, "setBackgroundResource", if (selected && !style.isLight && !style.minimal) R.drawable.slider_selected else R.drawable.bw_press)
            val fg = when {
                !selected -> style.secondary
                style.material || style.spec.accent != 0 -> style.accent
                else -> style.ink
            }
            style.setFontText(
                rv = this,
                imgViewId = view,
                text = target.label,
                role = FontRole.BODY,
                color = fg,
                sizeSp = if (isBar) 10.5f else 12.5f,
                maxWidthDp = if (isBar) 44 else 72,
                align = Layout.Alignment.ALIGN_CENTER,
                bold = selected,
                contentDescription = if (selected) "${target.label} volume, selected" else "Select ${target.label} volume"
            )
            setOnClickPendingIntent(view, click(target.name))
        }

        if (!isMini) {
            select(R.id.dial_media, VolumeStream.MEDIA)
            select(R.id.dial_ring, VolumeStream.RING)
        } else {
            val nextStream = if (stream == VolumeStream.MEDIA) VolumeStream.RING else VolumeStream.MEDIA
            setOnClickPendingIntent(R.id.slider_reading, click(nextStream.name))
            setOnClickPendingIntent(R.id.slider_status, click(nextStream.name))
        }

        if (capacity > 0) {
            val count = if (reading.fixed) capacity else (reading.steps + 1).coerceIn(2, capacity)
            val cursor = (reading.fraction * (count - 1)).roundToInt()
            marks.forEachIndexed { index, view ->
                val visible = index < count
                setViewVisibility(view, if (visible) View.VISIBLE else View.GONE)
                if (!visible) return@forEachIndexed

                setImageViewResource(view, when {
                    index == cursor && audible -> R.drawable.slider_mark_current
                    index == cursor && !reading.fixed -> R.drawable.slider_mark_idle
                    index < cursor && audible -> R.drawable.slider_mark_active
                    else -> R.drawable.slider_mark_off
                })

                tint(view, when {
                    index == cursor && audible -> style.accent
                    index < cursor && audible -> if (style.material) style.accent else style.ink
                    else -> (style.ink and 0xffffff) or 0x42000000
                })
                val position = (index * 100f / (count - 1)).roundToInt()
                val target = reading.levelAt(position)
                val targetPercent = (100f * (target - reading.minimum) / reading.steps.coerceAtLeast(1)).roundToInt()
                val destination = when (index) {
                    0 -> "minimum"
                    count - 1 -> "maximum"
                    else -> "$targetPercent percent"
                }
                val description = if (reading.fixed) null else "Set ${stream.label} volume to $destination, level $target"
                setContentDescription(view, description)
                setOnClickPendingIntent(view, if (reading.fixed) null else click("${stream.name}:$position"))
            }
        }

        fun step(view: Int, command: String, description: String, available: Boolean) {
            val enabled = available && !reading.fixed
            setTextColor(view, if (enabled) style.ink else style.secondary)
            setInt(view, "setBackgroundResource", when {
                style.minimal -> R.drawable.bw_press
                style.frosted -> R.drawable.circle_badge
                style.material || style.isLight -> R.drawable.tonal_step
                enabled -> R.drawable.slider_step
                else -> R.drawable.slider_inactive_button
            })
            if (style.frosted) {
                bgTint(view, if (enabled) style.badgeContainer else (style.rowContainer and 0x00FFFFFF) or 0x10000000)
            }
            setContentDescription(view, description)
            setOnClickPendingIntent(view, if (enabled) click("${stream.name}:$command") else null)
        }

        step(R.id.dial_lower, "lower", "Decrease ${stream.label} volume one step", reading.level > reading.minimum)
        step(R.id.dial_raise, "raise", "Increase ${stream.label} volume one step", reading.level < reading.maximum)
    }
}
