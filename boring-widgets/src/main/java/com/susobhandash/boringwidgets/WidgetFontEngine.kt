package com.susobhandash.boringwidgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.fonts.Font
import android.graphics.fonts.FontFamily
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.util.LruCache
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.ceil
import kotlin.math.roundToInt

internal enum class FontRole {
    DISPLAY,
    BODY,
    MONO
}

/**
 * Self-contained font loader and crisp Bitmap text renderer for RemoteViews widgets.
 * Bundled TTF/variable fonts are loaded natively inside BoringWidgets so AppWidgetHostView
 * displays the user's chosen FontPreset (Doto, Space Grotesk, Space Mono, Poppins, Montserrat)
 * consistently across any launcher.
 */
internal object WidgetFontEngine {
    private data class FontKey(val preset: FontPreset, val role: FontRole, val bold: Boolean)
    private data class BitmapTextKey(
        val text: String,
        val preset: FontPreset,
        val role: FontRole,
        val color: Int,
        val sizeSp: Float,
        val maxWidthDp: Int,
        val maxLines: Int,
        val italic: Boolean,
        val strike: Boolean,
        val align: Layout.Alignment,
        val bold: Boolean,
        val scaleBucket: Int
    )

    private val typefaceCache = ConcurrentHashMap<FontKey, Typeface>()
    private val bitmapCache = object : LruCache<BitmapTextKey, Bitmap>(160) {
        override fun sizeOf(key: BitmapTextKey, value: Bitmap): Int = 1
    }

    fun typeface(
        context: Context,
        preset: FontPreset,
        role: FontRole,
        bold: Boolean = role == FontRole.DISPLAY
    ): Typeface {
        val key = FontKey(preset, role, bold)
        typefaceCache[key]?.let { return it }
        val loaded = loadTypeface(context, preset, role, bold)
        typefaceCache[key] = loaded
        return loaded
    }

    private fun loadTypeface(
        context: Context,
        preset: FontPreset,
        role: FontRole,
        bold: Boolean
    ): Typeface {
        fun variableFont(resId: Int, variation: String, fallback: Typeface): Typeface = runCatching {
            val font = Font.Builder(context.resources, resId)
                .setFontVariationSettings(variation)
                .build()
            Typeface.CustomFallbackBuilder(FontFamily.Builder(font).build()).build()
        }.getOrElse {
            runCatching { context.resources.getFont(resId) }.getOrDefault(fallback)
        }

        fun staticFont(resId: Int, fallback: Typeface): Typeface = runCatching {
            context.resources.getFont(resId)
        }.getOrDefault(fallback)

        val sysFallback = Typeface.create(
            when (role) {
                FontRole.MONO -> "monospace"
                else -> "sans-serif"
            },
            if (bold) Typeface.BOLD else Typeface.NORMAL
        )

        return when (preset) {
            FontPreset.NOTHING -> when (role) {
                FontRole.DISPLAY -> variableFont(
                    R.font.doto_variable,
                    if (bold) "'wght' 850, 'ROND' 100" else "'wght' 700, 'ROND' 100",
                    sysFallback
                )
                FontRole.BODY -> variableFont(
                    R.font.space_grotesk_variable,
                    if (bold) "'wght' 650" else "'wght' 500",
                    sysFallback
                )
                FontRole.MONO -> staticFont(
                    if (bold) R.font.space_mono_bold else R.font.space_mono_regular,
                    sysFallback
                )
            }

            FontPreset.POPPINS -> when (role) {
                FontRole.DISPLAY -> staticFont(R.font.poppins_bold, sysFallback)
                FontRole.BODY -> staticFont(if (bold) R.font.poppins_semibold else R.font.poppins_regular, sysFallback)
                FontRole.MONO -> staticFont(if (bold) R.font.poppins_semibold else R.font.poppins_medium, sysFallback)
            }

            FontPreset.MONTSERRAT -> variableFont(
                R.font.montserrat_variable,
                when {
                    role == FontRole.DISPLAY -> "'wght' 700"
                    bold -> "'wght' 600"
                    else -> "'wght' 500"
                },
                sysFallback
            )

            FontPreset.SPACE_GROTESK -> variableFont(
                R.font.space_grotesk_variable,
                when {
                    role == FontRole.DISPLAY -> "'wght' 700"
                    bold -> "'wght' 600"
                    else -> "'wght' 500"
                },
                sysFallback
            )

            FontPreset.SPACE_MONO -> staticFont(
                if (bold || role == FontRole.DISPLAY) R.font.space_mono_bold else R.font.space_mono_regular,
                sysFallback
            )

            FontPreset.SYSTEM -> when (role) {
                FontRole.MONO -> Typeface.create("sans-serif-medium", if (bold) Typeface.BOLD else Typeface.NORMAL)
                FontRole.DISPLAY -> Typeface.create("sans-serif", Typeface.BOLD)
                FontRole.BODY -> Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
            }
        }
    }

    private fun renderScale(context: Context): Float {
        val dm = context.resources.displayMetrics
        return dm.density.coerceIn(1.5f, 2.25f)
    }

    fun renderTextBitmap(
        context: Context,
        text: String,
        preset: FontPreset,
        role: FontRole,
        color: Int,
        sizeSp: Float,
        maxWidthDp: Int = 260,
        maxLines: Int = 1,
        italic: Boolean = false,
        strike: Boolean = false,
        align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
        bold: Boolean = role == FontRole.DISPLAY,
        fillWidth: Boolean = false
    ): Bitmap {
        val cleanText = text.ifEmpty { " " }
        val scale = renderScale(context)
        val scaleBucket = (scale * 10f).roundToInt()
        val fontScale = context.resources.configuration.fontScale.coerceIn(0.85f, 1.35f)
        val effectiveSizeSp = (sizeSp * fontScale).coerceIn(8f, 76f)
        val key = BitmapTextKey(
            text = cleanText,
            preset = preset,
            role = role,
            color = color,
            sizeSp = effectiveSizeSp,
            maxWidthDp = maxWidthDp,
            maxLines = maxLines,
            italic = italic,
            strike = strike,
            align = align,
            bold = bold,
            scaleBucket = if (fillWidth) -scaleBucket else scaleBucket
        )
        bitmapCache.get(key)?.takeUnless { it.isRecycled }?.let { return it }

        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            this.color = color
            typeface = typeface(context, preset, role, bold)
            textSize = effectiveSizeSp * scale
            if (italic) textSkewX = -0.20f
            if (strike) flags = flags or Paint.STRIKE_THRU_TEXT_FLAG
            if (preset == FontPreset.NOTHING && role == FontRole.DISPLAY) {
                letterSpacing = 0.03f
            }
            fontFeatureSettings = "tnum"
        }

        val maxWidthPx = (maxWidthDp.coerceAtLeast(16) * scale).roundToInt().coerceAtMost(600)
        val layout = StaticLayout.Builder.obtain(cleanText, 0, cleanText.length, paint, maxWidthPx)
            .setAlignment(align)
            .setMaxLines(maxLines.coerceAtLeast(1))
            .setEllipsize(TextUtils.TruncateAt.END)
            .setIncludePad(false)
            .build()

        var contentWidthPx = 1
        for (i in 0 until layout.lineCount) {
            contentWidthPx = maxOf(contentWidthPx, ceil(layout.getLineWidth(i)).toInt())
        }
        val extraPadX = if (italic) ceil(paint.textSize * 0.22f).toInt() else 2
        val targetW = if (fillWidth) maxWidthPx else (contentWidthPx + extraPadX * 2).coerceIn(4, maxWidthPx)
        val targetH = (layout.height + 2).coerceIn(4, 340)

        val drawLayout = if (!fillWidth && targetW < maxWidthPx) {
            StaticLayout.Builder.obtain(cleanText, 0, cleanText.length, paint, targetW)
                .setAlignment(align)
                .setMaxLines(maxLines.coerceAtLeast(1))
                .setEllipsize(TextUtils.TruncateAt.END)
                .setIncludePad(false)
                .build()
        } else {
            layout
        }

        val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        bmp.density = (160f * scale).roundToInt()
        val canvas = Canvas(bmp)
        val dx = if (!fillWidth && align == Layout.Alignment.ALIGN_NORMAL) extraPadX.toFloat() * 0.5f else 0f
        canvas.translate(dx, 1f)
        drawLayout.draw(canvas)

        bitmapCache.put(key, bmp)
        return bmp
    }

    fun renderWeekdaysBitmap(
        context: Context,
        headers: List<String>,
        preset: FontPreset,
        color: Int,
        widthDp: Int = 252
    ): Bitmap {
        val scale = renderScale(context)
        val wPx = (widthDp * scale).roundToInt().coerceIn(70, 560)
        val hPx = (16 * scale).roundToInt().coerceIn(18, 42)
        val bmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        bmp.density = (160f * scale).roundToInt()
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            typeface = typeface(context, preset, FontRole.MONO, bold = true)
            textSize = 10f * scale
            textAlign = Paint.Align.CENTER
        }
        val colW = wPx.toFloat() / headers.size.coerceAtLeast(1)
        val baseline = hPx / 2f - (paint.ascent() + paint.descent()) / 2f
        headers.forEachIndexed { idx, label ->
            canvas.drawText(label, colW * (idx + 0.5f), baseline, paint)
        }
        return bmp
    }

    fun renderCalendarCellBitmap(
        context: Context,
        dayText: String,
        preset: FontPreset,
        textColor: Int,
        isToday: Boolean,
        isSelected: Boolean,
        accentColor: Int,
        hasEvents: Boolean,
        dotColor: Int
    ): Bitmap {
        val scale = 1.5f
        val wDp = 32f
        val hDp = 26f
        val wPx = (wDp * scale).roundToInt()
        val hPx = (hDp * scale).roundToInt()
        val bmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        bmp.density = (160f * scale).roundToInt()
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(1.5f * scale, 1.5f * scale, (wDp - 1.5f) * scale, (hDp - 1.5f) * scale)
        val radius = 11f * scale

        if (isToday) {
            paint.style = Paint.Style.FILL
            paint.color = accentColor
            canvas.drawRoundRect(rect, radius, radius, paint)
        } else if (isSelected) {
            paint.style = Paint.Style.FILL
            paint.color = (accentColor and 0x00FFFFFF) or 0x26000000
            canvas.drawRoundRect(rect, radius, radius, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.35f * scale
            paint.color = accentColor
            canvas.drawRoundRect(rect, radius, radius, paint)
        }

        paint.style = Paint.Style.FILL
        paint.color = textColor
        paint.typeface = typeface(context, preset, FontRole.MONO, bold = isToday || isSelected)
        paint.textSize = 11.2f * scale
        paint.textAlign = Paint.Align.CENTER
        paint.fontFeatureSettings = "tnum"
        val textCenterY = if (hasEvents) hPx * 0.43f else hPx * 0.50f
        val baseline = textCenterY - (paint.ascent() + paint.descent()) / 2f
        canvas.drawText(dayText, wPx / 2f, baseline, paint)

        if (hasEvents) {
            paint.color = dotColor
            canvas.drawCircle(wPx / 2f, (hDp - 5.2f) * scale, 1.85f * scale, paint)
        }
        return bmp
    }

    fun renderStripDayBitmap(
        context: Context,
        weekday: String,
        dayText: String,
        preset: FontPreset,
        wdColor: Int,
        dayColor: Int,
        isToday: Boolean,
        isSelected: Boolean,
        fillColor: Int,
        accentColor: Int,
        eventCount: Int,
        dotColor: Int
    ): Bitmap {
        val scale = 2.0f
        val wDp = 42f
        val hDp = 54f
        val wPx = (wDp * scale).roundToInt()
        val hPx = (hDp * scale).roundToInt()
        val bmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        bmp.density = (160f * scale).roundToInt()
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(1f * scale, 1f * scale, (wDp - 1f) * scale, (hDp - 1f) * scale)
        val radius = 14f * scale

        paint.style = Paint.Style.FILL
        paint.color = fillColor
        canvas.drawRoundRect(rect, radius, radius, paint)

        if (isSelected && !isToday) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.4f * scale
            paint.color = accentColor
            canvas.drawRoundRect(rect, radius, radius, paint)
        }

        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.color = wdColor
        paint.typeface = typeface(context, preset, FontRole.MONO, bold = false)
        paint.textSize = 9.0f * scale
        val wdBaseline = 13.5f * scale - (paint.ascent() + paint.descent()) / 2f
        canvas.drawText(weekday, wPx / 2f, wdBaseline, paint)

        paint.color = dayColor
        paint.typeface = typeface(context, preset, FontRole.MONO, bold = true)
        paint.textSize = 14.5f * scale
        paint.fontFeatureSettings = "tnum"
        val dayBaseline = 31.0f * scale - (paint.ascent() + paint.descent()) / 2f
        canvas.drawText(dayText, wPx / 2f, dayBaseline, paint)

        val dots = eventCount.coerceIn(0, 3)
        if (dots > 0) {
            paint.color = dotColor
            val spacing = 5.0f * scale
            val startX = wPx / 2f - ((dots - 1) * spacing) / 2f
            val dotY = 44.5f * scale
            for (i in 0 until dots) {
                canvas.drawCircle(startX + i * spacing, dotY, 1.8f * scale, paint)
            }
        }
        return bmp
    }

    fun renderHabitSummaryBitmap(
        context: Context,
        name: String,
        streakText: String?,
        streakColor: Int,
        marks: List<HabitMark>,
        preset: FontPreset,
        inkColor: Int,
        mutedColor: Int,
        greenColor: Int,
        redColor: Int
    ): Bitmap {
        val scale = renderScale(context)
        val wDp = 176f
        val hDp = 34f
        val wPx = (wDp * scale).roundToInt()
        val hPx = (hDp * scale).roundToInt()
        val bmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        bmp.density = (160f * scale).roundToInt()
        val canvas = Canvas(bmp)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            typeface = typeface(context, preset, FontRole.BODY, bold = true)
            textSize = 13.0f * scale
        }
        val clipped = TextUtils.ellipsize(name, titlePaint, (wDp - 6f) * scale, TextUtils.TruncateAt.END).toString()
        val nameBaseline = 10.5f * scale - (titlePaint.ascent() + titlePaint.descent()) / 2f
        canvas.drawText(clipped, 1f * scale, nameBaseline, titlePaint)

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val dotRadius = 2.6f * scale
        val dotStep = 8.2f * scale
        val dotY = 25.5f * scale
        var dotX = 4f * scale
        marks.take(7).forEach { mark ->
            dotPaint.color = when (mark) {
                HabitMark.CHECK -> greenColor
                HabitMark.CROSS -> redColor
                HabitMark.NONE -> (mutedColor and 0x00FFFFFF) or 0x55000000
            }
            canvas.drawCircle(dotX, dotY, dotRadius, dotPaint)
            dotX += dotStep
        }

        if (!streakText.isNullOrBlank()) {
            val streakPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = streakColor
                typeface = typeface(context, preset, FontRole.MONO, bold = true)
                textSize = 10.0f * scale
                fontFeatureSettings = "tnum"
            }
            val streakBaseline = dotY - (streakPaint.ascent() + streakPaint.descent()) / 2f
            canvas.drawText(streakText, dotX + 3f * scale, streakBaseline, streakPaint)
        }
        return bmp
    }
}
