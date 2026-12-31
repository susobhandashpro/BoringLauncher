package com.susobhandash.boringwidgets

import android.app.PendingIntent
import android.content.Context
import android.text.Layout
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews

internal interface GridRenderer {
    fun render(
        context: Context,
        slots: List<ControlPresentation>,
        clicks: List<PendingIntent?>,
        settings: PendingIntent
    ): RemoteViews
}

internal class NothingGrid(private val style: WidgetStyle) : GridRenderer {
    private data class Slot(val key: Int, val icon: Int, val caption: Int)
    private val ids = listOf(
        Slot(R.id.key_first, R.id.control_first, R.id.caption_first),
        Slot(R.id.key_second, R.id.control_second, R.id.caption_second),
        Slot(R.id.key_third, R.id.control_third, R.id.caption_third),
        Slot(R.id.key_fourth, R.id.control_fourth, R.id.caption_fourth),
        Slot(R.id.key_fifth, R.id.control_fifth, R.id.caption_fifth),
        Slot(R.id.key_sixth, R.id.control_sixth, R.id.caption_sixth),
    )

    override fun render(
        context: Context,
        slots: List<ControlPresentation>,
        clicks: List<PendingIntent?>,
        settings: PendingIntent
    ): RemoteViews {
        val secondRow = slots.drop(3).any { it.control != Control.EMPTY }
        // Share each immutable bitmap across every size in the same RemoteViews parcel.
        val artwork = slots.map { NothingPucks.draw(context, it, style) }
        fun layout(
            twoRows: Boolean,
            showLabels: Boolean,
            expanded: Boolean = false,
            strip: Boolean = false,
            mini: Boolean = false,
            fallbackW: Float,
            fallbackH: Float
        ) = RemoteViews(context.packageName, if (strip) R.layout.grid_strip else R.layout.grid_refined).apply {
            val wDp = if (context is PreviewContext) fallbackW else style.targetWidthDp.coerceAtLeast(fallbackW * 0.8f)
            val hDp = if (context is PreviewContext) fallbackH else style.targetHeightDp.coerceAtLeast(fallbackH * 0.8f)
            style.paint(this, widthDp = wDp, heightDp = hDp)
            tint(R.id.control_settings, style.secondary)
            tint(R.id.grid_editor, style.secondary)
            setViewVisibility(R.id.control_second_row, if (twoRows) View.VISIBLE else View.GONE)
            setOnClickPendingIntent(R.id.control_settings, settings)
            setViewVisibility(R.id.grid_header, if (expanded) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.control_settings, if (expanded || mini) View.GONE else View.VISIBLE)
            setOnClickPendingIntent(R.id.grid_editor, settings)
            val locked = slots.indexOfFirst { it.mode == ControlMode.ACCESS }
            val titleText = if (locked >= 0) "Allow brightness access" else "Controls"
            style.setFontText(
                rv = this,
                imgViewId = R.id.grid_title,
                text = titleText,
                role = FontRole.DISPLAY,
                color = if (locked >= 0) style.accent else style.ink,
                sizeSp = 15f,
                maxWidthDp = (wDp.toInt() - 72).coerceIn(90, 220),
                bold = true,
                contentDescription = titleText
            )
            setOnClickPendingIntent(R.id.grid_title, if (locked >= 0) clicks[locked] else settings)
            ids.forEachIndexed { i, slot ->
                val item = slots[i]
                val hiddenInMini = mini && i >= 2
                setViewVisibility(
                    slot.key,
                    when {
                        hiddenInMini -> View.GONE
                        item.control == Control.EMPTY -> View.INVISIBLE
                        else -> View.VISIBLE
                    }
                )
                setImageViewBitmap(slot.icon, artwork[i])
                setContentDescription(slot.key, item.description)
                setOnClickPendingIntent(slot.key, clicks[i])
                setViewVisibility(slot.caption, if (showLabels && !hiddenInMini) View.VISIBLE else View.GONE)
                if (showLabels && item.control != Control.EMPTY) {
                    val captionColor = when (item.mode) {
                        ControlMode.ACTIVE -> if (style.spec == Appearance()) context.getColor(NothingPucks.accent(item.control)) else style.accent
                        ControlMode.READY -> style.ink
                        else -> style.secondary
                    }
                    style.setFontText(
                        rv = this,
                        imgViewId = slot.caption,
                        text = item.shortLabel(),
                        role = FontRole.BODY,
                        color = captionColor,
                        sizeSp = 11.5f,
                        maxWidthDp = 64,
                        align = Layout.Alignment.ALIGN_CENTER,
                        bold = item.mode == ControlMode.ACTIVE,
                        contentDescription = null
                    )
                }
            }
        }
        return style.variants(mapOf(
            SizeF(48f, 48f) to layout(false, false, mini = true, fallbackW = 56f, fallbackH = 56f),
            SizeF(104f, 48f) to layout(false, false, fallbackW = 128f, fallbackH = 52f),
            SizeF(144f, 44f) to layout(false, false, fallbackW = 144f, fallbackH = 44f),
            SizeF(144f, 74f) to layout(false, true, fallbackW = 144f, fallbackH = 74f),
            SizeF(144f, 100f) to layout(secondRow, !secondRow, fallbackW = 144f, fallbackH = 100f),
            SizeF(144f, 150f) to layout(secondRow, true, fallbackW = 144f, fallbackH = 150f),
            SizeF(224f, 202f) to layout(secondRow, true, expanded = true, fallbackW = 224f, fallbackH = 202f),
            SizeF(300f, 48f) to layout(secondRow, false, strip = true, fallbackW = 300f, fallbackH = 48f),
            SizeF(300f, 74f) to layout(secondRow, true, strip = true, fallbackW = 300f, fallbackH = 74f),
            SizeF(300f, 150f) to layout(secondRow, true, fallbackW = 300f, fallbackH = 150f),
            SizeF(300f, 202f) to layout(secondRow, true, expanded = true, fallbackW = 300f, fallbackH = 202f)
        ))
    }

    private fun ControlPresentation.shortLabel() = when (audioGlyph) {
        AudioGlyph.MUTED -> "Muted"
        AudioGlyph.VIBRATE -> "Vibrate"
        AudioGlyph.SILENT -> "Silent"
        null -> when (control) {
            Control.TORCH -> if (mode == ControlMode.ACTIVE) "Torch on" else "Torch"
            Control.MEDIA_MUTE -> "Sound"
            Control.MEDIA_DOWN -> "Vol −"
            Control.MEDIA_UP -> "Vol +"
            Control.RINGER -> "Ringer"
            Control.RING -> "Ring"
            Control.VIBRATE -> "Vibrate"
            Control.SILENT -> "Silent"
            Control.DND -> "DND"
            Control.BRIGHTNESS_DOWN -> "Dim"
            Control.BRIGHTNESS_UP -> "Bright"
            Control.AUTO_BRIGHTNESS -> "Auto"
            Control.EMPTY -> ""
        }
    }
}
