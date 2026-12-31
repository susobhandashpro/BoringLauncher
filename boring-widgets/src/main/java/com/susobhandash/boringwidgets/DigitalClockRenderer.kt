package com.susobhandash.boringwidgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.text.format.DateFormat
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

internal val digitalFaces = listOf(
    "Soft Digits",
    "Big Stack",
    "Split Bar",
    "NDot Matrix",
    "Retro 7-Seg",
    "Pop Sticker",
    "Cyber HUD",
    "Dayline",
    "Bold Day",
    "Bubble Time",
    "Handwritten"
)

/**
 * Renders all 11 BoringLauncher Digital Clock faces into crisp high-DPI bitmaps using real bundled TTFs
 * so third-party launchers (HyperOS/MIUI, Smart Launcher, Pixel Launcher, etc.) never fall back to Roboto.
 */
internal object DigitalClockRenderer {

    fun render(
        context: Context,
        style: WidgetStyle,
        faceIndex: Int,
        now: LocalDateTime,
        widthDp: Float,
        heightDp: Float,
        previewMode: Boolean = false
    ): Bitmap {
        val wDp = widthDp.coerceIn(48f, 420f)
        val hDp = heightDp.coerceIn(44f, 360f)
        val maxSide = maxOf(wDp, hDp)
        val scale = minOf(2.0f, 440f / maxSide).coerceAtLeast(1.35f)
        val wPx = (wDp * scale).roundToInt().coerceAtLeast(64)
        val hPx = (hDp * scale).roundToInt().coerceAtLeast(64)

        val bmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        bmp.density = (160f * scale).roundToInt()
        val canvas = Canvas(bmp)
        val use24 = DateFormat.is24HourFormat(context)
        val locale = Locale.getDefault()
        val showDate = style.spec.date && hDp >= 74f

        when (faceIndex.coerceIn(0, digitalFaces.lastIndex)) {
            2 -> drawSplitBar(canvas, context, style, now, use24, locale, showDate, wDp, hDp, scale, wPx, hPx)
            1 -> drawBigStack(canvas, context, style, now, use24, locale, showDate, wDp, hDp, scale, wPx, hPx)
            3 -> drawNDotMatrix(canvas, context, style, now, use24, locale, showDate, wDp, hDp, scale, wPx, hPx, previewMode)
            4 -> drawRetroLcd(canvas, context, style, now, use24, locale, showDate, wDp, hDp, scale, wPx, hPx)
            5 -> drawPopSticker(canvas, context, style, now, use24, locale, showDate, wDp, hDp, scale, wPx, hPx)
            6 -> drawCyberHud(canvas, context, style, now, use24, locale, showDate, wDp, hDp, scale, wPx, hPx)
            7 -> drawDayline(canvas, context, style, now, use24, locale, showDate, wDp, hDp, scale, wPx, hPx)
            8 -> drawBoldDay(canvas, context, style, now, use24, locale, showDate, wDp, hDp, scale, wPx, hPx)
            9 -> drawBubbleTime(canvas, context, style, now, use24, locale, showDate, wDp, hDp, scale, wPx, hPx)
            10 -> drawHandwritten(canvas, context, style, now, use24, locale, showDate, wDp, hDp, scale, wPx, hPx)
            else -> drawSoftDigits(canvas, context, style, now, use24, locale, showDate, wDp, hDp, scale, wPx, hPx)
        }
        return bmp
    }

    private fun makePaint(
        context: Context,
        preset: FontPreset,
        role: FontRole,
        color: Int,
        sizePx: Float,
        bold: Boolean = true,
        italic: Boolean = false,
        align: Paint.Align = Paint.Align.CENTER
    ) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = sizePx
        textAlign = align
        typeface = WidgetFontEngine.typeface(context, preset, role, bold)
        if (italic) textSkewX = -0.22f
    }

    private fun fitTextSize(paint: Paint, text: String, maxWidthPx: Float, startSizePx: Float, minSizePx: Float): Float {
        var s = startSizePx
        paint.textSize = s
        while (s > minSizePx && paint.measureText(text) > maxWidthPx) {
            s *= 0.90f
            paint.textSize = s
        }
        return s
    }

    private fun drawBaselineCentered(canvas: Canvas, paint: Paint, text: String, x: Float, cy: Float) {
        val fm = paint.fontMetrics
        canvas.drawText(text, x, cy - (fm.ascent + fm.descent) / 2f, paint)
    }

    private fun drawSoftDigits(
        c: Canvas, ctx: Context, st: WidgetStyle, now: LocalDateTime, use24: Boolean,
        loc: Locale, showDate: Boolean, wDp: Float, hDp: Float, s: Float, w: Int, h: Int
    ) {
        val preset = if (st.spec.fontPreset == FontPreset.NOTHING) FontPreset.POPPINS else st.spec.fontPreset
        val time = now.format(DateTimeFormatter.ofPattern(if (use24) "HH:mm" else "h:mm", loc))
        val timeP = makePaint(ctx, preset, FontRole.DISPLAY, st.ink, h * (if (showDate) 0.42f else 0.50f), bold = true)
        fitTextSize(timeP, time, w * 0.84f, timeP.textSize, 14f * s)
        drawBaselineCentered(c, timeP, time, w / 2f, h * if (showDate) 0.44f else 0.50f)
        if (showDate) {
            val dateStr = now.format(DateTimeFormatter.ofPattern("EEE · d MMM", loc))
            val dateP = makePaint(ctx, preset, FontRole.MONO, st.accent, (min(wDp, hDp) * 0.11f).coerceIn(10f, 14f) * s, bold = false)
            fitTextSize(dateP, dateStr, w * 0.84f, dateP.textSize, 8f * s)
            drawBaselineCentered(c, dateP, dateStr, w / 2f, h * 0.78f)
        }
    }

    private fun drawBigStack(
        c: Canvas, ctx: Context, st: WidgetStyle, now: LocalDateTime, use24: Boolean,
        loc: Locale, showDate: Boolean, wDp: Float, hDp: Float, s: Float, w: Int, h: Int
    ) {
        val preset = if (st.spec.fontPreset == FontPreset.NOTHING) FontPreset.MONTSERRAT else st.spec.fontPreset
        val hr = now.format(DateTimeFormatter.ofPattern(if (use24) "HH" else "hh", loc))
        val min = now.format(DateTimeFormatter.ofPattern("mm", loc))
        val pad = 12f * s
        if (hDp < 92f) {
            val sp = min(w * 0.28f, h * 0.58f)
            val hrP = makePaint(ctx, preset, FontRole.DISPLAY, st.accent, sp, bold = true, align = Paint.Align.LEFT)
            val minP = makePaint(ctx, preset, FontRole.BODY, st.ink, sp, bold = false, align = Paint.Align.LEFT)
            val hrW = hrP.measureText(hr)
            drawBaselineCentered(c, hrP, hr, pad, h * 0.50f)
            drawBaselineCentered(c, minP, min, pad + hrW + 4f * s, h * 0.50f)
            if (showDate && wDp >= 120f) {
                val dateP = makePaint(ctx, preset, FontRole.MONO, st.secondary, 11f * s, bold = true, align = Paint.Align.RIGHT)
                drawBaselineCentered(c, dateP, now.format(DateTimeFormatter.ofPattern("EEE d", loc)).uppercase(loc), w - pad, h * 0.50f)
            }
            return
        }
        val stackSp = min(w * 0.42f, h * 0.37f)
        val hrP = makePaint(ctx, preset, FontRole.DISPLAY, st.accent, stackSp, bold = true, align = Paint.Align.LEFT)
        val minP = makePaint(ctx, preset, FontRole.BODY, st.ink, stackSp, bold = false, align = Paint.Align.LEFT)
        drawBaselineCentered(c, hrP, hr, pad, h * 0.33f)
        drawBaselineCentered(c, minP, min, pad, h * 0.69f)
        if (showDate) {
            val minW = minP.measureText(min)
            val dateP = makePaint(ctx, preset, FontRole.MONO, st.secondary, (stackSp * 0.28f).coerceIn(10f * s, 16f * s), bold = true, align = Paint.Align.LEFT)
            drawBaselineCentered(c, dateP, now.format(DateTimeFormatter.ofPattern("EEE d", loc)).uppercase(loc), pad + minW + 8f * s, h * 0.74f)
        }
    }

    private fun drawSplitBar(
        c: Canvas, ctx: Context, st: WidgetStyle, now: LocalDateTime, use24: Boolean,
        loc: Locale, showDate: Boolean, wDp: Float, hDp: Float, s: Float, w: Int, h: Int
    ) {
        val preset = st.spec.fontPreset
        val pad = 12f * s
        val barP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = st.accent }
        val barH = if (showDate) h * 0.54f else h * 0.62f
        val barTop = (h - barH) / 2f
        c.drawRoundRect(pad, barTop, pad + 3.5f * s, barTop + barH, 2f * s, 2f * s, barP)

        val time = now.format(DateTimeFormatter.ofPattern(if (use24) "HH:mm" else "h:mm", loc))
        val period = if (use24) "" else now.format(DateTimeFormatter.ofPattern("a", loc))
        val textX = pad + 13f * s
        val timeP = makePaint(ctx, preset, FontRole.DISPLAY, st.ink, min(w * 0.26f, h * 0.44f), bold = true, align = Paint.Align.LEFT)
        fitTextSize(timeP, time, w - textX - pad - if (period.isNotEmpty()) 30f * s else 0f, timeP.textSize, 13f * s)
        val cy = if (showDate) h * 0.40f else h * 0.50f
        drawBaselineCentered(c, timeP, time, textX, cy)

        if (period.isNotEmpty() && wDp >= 100f) {
            val tw = timeP.measureText(time)
            val amP = makePaint(ctx, preset, FontRole.MONO, st.accent, 10.5f * s, bold = true, align = Paint.Align.LEFT)
            val boxW = amP.measureText(period) + 12f * s
            val boxH = 18f * s
            val bx = textX + tw + 7f * s
            if (bx + boxW <= w - pad) {
                barP.color = (st.accent and 0x00FFFFFF) or 0x2E000000
                c.drawRoundRect(bx, cy - boxH / 2f, bx + boxW, cy + boxH / 2f, 6f * s, 6f * s, barP)
                drawBaselineCentered(c, amP, period, bx + 6f * s, cy)
            }
        }
        if (showDate) {
            val sub = now.format(DateTimeFormatter.ofPattern("EEEE · d MMM", loc))
            val subP = makePaint(ctx, preset, FontRole.BODY, st.secondary, (timeP.textSize * 0.36f).coerceIn(10f * s, 15f * s), bold = false, align = Paint.Align.LEFT)
            fitTextSize(subP, sub, w - textX - pad, subP.textSize, 9f * s)
            drawBaselineCentered(c, subP, sub, textX, h * 0.68f)
        }
    }

    private fun drawNDotMatrix(
        c: Canvas, ctx: Context, st: WidgetStyle, now: LocalDateTime, use24: Boolean,
        loc: Locale, showDate: Boolean, wDp: Float, hDp: Float, s: Float, w: Int, h: Int, preview: Boolean
    ) {
        val nothingRed = 0xFFD71921.toInt()
        val hr = now.format(DateTimeFormatter.ofPattern(if (use24) "HH" else "hh", loc))
        val min = now.format(DateTimeFormatter.ofPattern("mm", loc))
        val period = if (use24) "24H" else now.format(DateTimeFormatter.ofPattern("a", loc)).uppercase(loc)
        val dotP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = nothingRed }
        val pad = 12f * s
        val wide = w >= h * 1.35f || hDp < 92f

        if (showDate) {
            val meta = now.format(DateTimeFormatter.ofPattern("EEE · dd MMM", loc)).uppercase(loc)
            val metaP = makePaint(ctx, FontPreset.NOTHING, FontRole.MONO, st.secondary, (min(wDp, hDp) * 0.085f).coerceIn(9.5f, 12f) * s, bold = false, align = Paint.Align.LEFT)
            val dotR = 3f * s
            val totalW = if (wide) w - pad * 2 else (metaP.measureText(meta) + dotR * 2 + 6f * s)
            val startX = if (wide) pad else ((w - totalW) / 2f).coerceAtLeast(pad)
            c.drawCircle(startX + dotR, pad + 8f * s, dotR, dotP)
            drawBaselineCentered(c, metaP, meta, startX + dotR * 2 + 5f * s, pad + 8f * s)
        }

        if (wide) {
            val sp = min(h * (if (showDate) 0.54f else 0.64f), w * 0.25f)
            val digP = makePaint(ctx, FontPreset.NOTHING, FontRole.DISPLAY, st.ink, sp, bold = true, align = Paint.Align.LEFT)
            val hw = digP.measureText(hr)
            val mw = digP.measureText(min)
            val colonGap = sp * 0.20f
            val total = hw + mw + colonGap
            val x0 = if (showDate) pad else ((w - total) / 2f).coerceAtLeast(pad * 0.6f)
            val cy = if (showDate) h * 0.62f else h * 0.50f
            drawBaselineCentered(c, digP, hr, x0, cy)
            val cx = x0 + hw + colonGap * 0.5f
            val dr = (sp * 0.065f).coerceAtLeast(2.2f * s)
            c.drawCircle(cx, cy - sp * 0.14f, dr, dotP)
            c.drawCircle(cx, cy + sp * 0.14f, dr, dotP)
            drawBaselineCentered(c, digP, min, x0 + hw + colonGap, cy)
            if (wDp >= 135f && showDate) {
                val pP = makePaint(ctx, FontPreset.NOTHING, FontRole.MONO, st.secondary, 10.5f * s, bold = false, align = Paint.Align.LEFT)
                if (x0 + total + 28f * s < w) drawBaselineCentered(c, pP, period, x0 + total + 6f * s, cy + sp * 0.16f)
            }
        } else {
            val sp = min(h * 0.33f, w * 0.44f)
            val digP = makePaint(ctx, FontPreset.NOTHING, FontRole.DISPLAY, st.ink, sp, bold = true)
            drawBaselineCentered(c, digP, hr, w / 2f, h * (if (showDate) 0.43f else 0.33f))
            drawBaselineCentered(c, digP, min, w / 2f, h * (if (showDate) 0.72f else 0.69f))
            if (showDate && hDp >= 120f) {
                val pP = makePaint(ctx, FontPreset.NOTHING, FontRole.MONO, nothingRed, 10f * s, bold = true)
                drawBaselineCentered(c, pP, period, w / 2f, h - 12f * s)
            }
        }
    }

    private fun drawRetroLcd(
        c: Canvas, ctx: Context, st: WidgetStyle, now: LocalDateTime, use24: Boolean,
        loc: Locale, showDate: Boolean, wDp: Float, hDp: Float, s: Float, w: Int, h: Int
    ) {
        val m = 7f * s
        val lcdRect = RectF(m, m, w - m, h - m)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = 0xFFA7B992.toInt()
        c.drawRoundRect(lcdRect, 14f * s, 14f * s, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 1.6f * s
        p.color = 0xFF47543F.toInt()
        c.drawRoundRect(lcdRect, 14f * s, 14f * s, p)
        p.style = Paint.Style.FILL

        val lcdInk = 0xFF1A2416.toInt()
        val lcdGhost = 0x1A1A2416
        if (showDate && hDp >= 86f) {
            val topP = makePaint(ctx, FontPreset.SPACE_MONO, FontRole.MONO, lcdInk, 9.5f * s, bold = true, align = Paint.Align.LEFT)
            drawBaselineCentered(c, topP, if (use24) "24H" else if (now.hour < 12) "AM" else "PM", m + 8f * s, m + 12f * s)
            topP.textAlign = Paint.Align.RIGHT
            drawBaselineCentered(c, topP, now.format(DateTimeFormatter.ofPattern("EEE dd-MM", loc)).uppercase(loc), w - m - 8f * s, m + 12f * s)
        }

        val hrVal = if (use24) now.hour else { val v = now.hour % 12; if (v == 0) 12 else v }
        val d0 = if (hrVal >= 10) hrVal / 10 else if (use24) 0 else -1
        val d1 = hrVal % 10
        val d2 = now.minute / 10
        val d3 = now.minute % 10
        val topY = if (showDate && hDp >= 86f) m + 22f * s else m + 8f * s
        val availH = (h - m - 8f * s) - topY
        val availW = w - (m + 10f * s) * 2f
        val digW = min(availW * 0.19f, availH * 0.58f)
        val gap = digW * 0.22f
        val colW = digW * 0.32f
        val groupW = digW * 4f + gap * 3f + colW
        var dx = (w - groupW) / 2f
        val segT = (digW * 0.18f).coerceAtLeast(2f * s)

        drawSevenSegment(c, d0, dx, topY, digW, availH, segT, lcdInk, lcdGhost); dx += digW + gap
        drawSevenSegment(c, d1, dx, topY, digW, availH, segT, lcdInk, lcdGhost); dx += digW + colW * 0.25f
        p.color = lcdInk
        c.drawCircle(dx + colW * 0.25f, topY + availH * 0.34f, segT * 0.65f, p)
        c.drawCircle(dx + colW * 0.25f, topY + availH * 0.66f, segT * 0.65f, p)
        dx += colW * 0.75f + gap * 0.5f
        drawSevenSegment(c, d2, dx, topY, digW, availH, segT, lcdInk, lcdGhost); dx += digW + gap
        drawSevenSegment(c, d3, dx, topY, digW, availH, segT, lcdInk, lcdGhost)
    }

    private fun drawSevenSegment(
        c: Canvas, digit: Int, x: Float, y: Float, w: Float, h: Float, t: Float, ink: Int, ghost: Int
    ) {
        val segs = arrayOf(
            booleanArrayOf(true, true, true, true, true, true, false),
            booleanArrayOf(false, true, true, false, false, false, false),
            booleanArrayOf(true, true, false, true, true, false, true),
            booleanArrayOf(true, true, true, true, false, false, true),
            booleanArrayOf(false, true, true, false, false, true, true),
            booleanArrayOf(true, false, true, true, false, true, true),
            booleanArrayOf(true, false, true, true, true, true, true),
            booleanArrayOf(true, true, true, false, false, false, false),
            booleanArrayOf(true, true, true, true, true, true, true),
            booleanArrayOf(true, true, true, true, false, true, true)
        )
        val active = if (digit in 0..9) segs[digit] else BooleanArray(7)
        val midY = y + h * 0.5f
        val pad = t * 0.45f
        val rects = arrayOf(
            RectF(x + pad, y, x + w - pad, y + t),
            RectF(x + w - t, y + pad, x + w, midY - pad * 0.5f),
            RectF(x + w - t, midY + pad * 0.5f, x + w, y + h - pad),
            RectF(x + pad, y + h - t, x + w - pad, y + h),
            RectF(x, midY + pad * 0.5f, x + t, y + h - pad),
            RectF(x, y + pad, x + t, midY - pad * 0.5f),
            RectF(x + pad, midY - t * 0.5f, x + w - pad, midY + t * 0.5f)
        )
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0..6) {
            p.color = if (active[i]) ink else ghost
            c.drawRoundRect(rects[i], t * 0.45f, t * 0.45f, p)
        }
    }

    private fun drawPopSticker(
        c: Canvas, ctx: Context, st: WidgetStyle, now: LocalDateTime, use24: Boolean,
        loc: Locale, showDate: Boolean, wDp: Float, hDp: Float, s: Float, w: Int, h: Int
    ) {
        val hr = now.format(DateTimeFormatter.ofPattern(if (use24) "HH" else "hh", loc))
        val min = now.format(DateTimeFormatter.ofPattern("mm", loc))
        val sp = min(w * 0.23f, h * 0.46f)
        val p1 = makePaint(ctx, FontPreset.MONTSERRAT, FontRole.DISPLAY, Color.BLACK, sp, bold = true)
        val p2 = makePaint(ctx, FontPreset.MONTSERRAT, FontRole.DISPLAY, st.ink, sp, bold = true)
        val boxW = (sp * 1.48f).coerceAtMost(w * 0.40f)
        val boxH = (sp * 1.32f).coerceAtMost(h * 0.68f)
        val cy = h * 0.53f
        val fillP = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 1.6f * s; color = (st.ink and 0x00FFFFFF) or 0xAA000000.toInt()
        }

        c.save()
        c.rotate(-5f, w * 0.30f, cy)
        val r1 = RectF(w * 0.30f - boxW / 2f, cy - boxH / 2f, w * 0.30f + boxW / 2f, cy + boxH / 2f)
        fillP.color = st.accent
        c.drawRoundRect(r1, 12f * s, 12f * s, fillP)
        c.drawRoundRect(r1, 12f * s, 12f * s, strokeP)
        drawBaselineCentered(c, p1, hr, w * 0.30f, cy)
        c.restore()

        c.save()
        c.rotate(4f, w * 0.70f, cy)
        val r2 = RectF(w * 0.70f - boxW / 2f, cy - boxH / 2f, w * 0.70f + boxW / 2f, cy + boxH / 2f)
        fillP.color = 0xFF28303E.toInt()
        c.drawRoundRect(r2, 12f * s, 12f * s, fillP)
        c.drawRoundRect(r2, 12f * s, 12f * s, strokeP)
        drawBaselineCentered(c, p2, min, w * 0.70f, cy)
        c.restore()

        if (showDate && wDp >= 110f) {
            val badge = now.format(DateTimeFormatter.ofPattern("EEE d", loc)).uppercase(loc)
            val bp = makePaint(ctx, FontPreset.SPACE_MONO, FontRole.MONO, st.accent, 9.5f * s, bold = true, align = Paint.Align.RIGHT)
            drawBaselineCentered(c, bp, badge, w - 12f * s, 15f * s)
        }
    }

    private fun drawCyberHud(
        c: Canvas, ctx: Context, st: WidgetStyle, now: LocalDateTime, use24: Boolean,
        loc: Locale, showDate: Boolean, wDp: Float, hDp: Float, s: Float, w: Int, h: Int
    ) {
        val cyan = 0xFF00F0FF.toInt()
        val pink = 0xFFFF3D9A.toInt()
        val m = 10f * s
        val bl = min(w, h) * 0.20f
        val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 1.8f * s; color = cyan }
        c.drawLine(m, m, m + bl, m, bp)
        c.drawLine(m, m, m, m + bl, bp)
        bp.color = pink
        c.drawLine(w - m, h - m, w - m - bl, h - m, bp)
        c.drawLine(w - m, h - m, w - m, h - m - bl, bp)

        val time = now.format(DateTimeFormatter.ofPattern(if (use24) "HH:mm" else "h:mm", loc))
        val timeP = makePaint(ctx, FontPreset.SPACE_MONO, FontRole.DISPLAY, cyan, min(w * 0.24f, h * 0.44f), bold = true, align = Paint.Align.LEFT)
        fitTextSize(timeP, time, w - m * 3.2f, timeP.textSize, 13f * s)
        drawBaselineCentered(c, timeP, time, m + 6f * s, h * if (showDate) 0.42f else 0.50f)

        if (showDate) {
            val hud = "SYS // ${now.format(DateTimeFormatter.ofPattern("EEE · dd.MM", loc)).uppercase(loc)}"
            val subP = makePaint(ctx, FontPreset.SPACE_MONO, FontRole.MONO, st.ink, 10f * s, bold = false, align = Paint.Align.LEFT)
            drawBaselineCentered(c, subP, hud, m + 6f * s, h * 0.72f)
        }
    }

    private fun drawDayline(
        c: Canvas, ctx: Context, st: WidgetStyle, now: LocalDateTime, use24: Boolean,
        loc: Locale, showDate: Boolean, wDp: Float, hDp: Float, s: Float, w: Int, h: Int
    ) {
        val day = now.format(DateTimeFormatter.ofPattern("EEE", loc)).trimEnd('.').uppercase(loc)
        val outlineP = makePaint(ctx, FontPreset.SPACE_GROTESK, FontRole.DISPLAY, st.ink, h * 0.62f, bold = false).apply {
            style = Paint.Style.STROKE
            strokeWidth = (min(w, h) * 0.012f).coerceIn(1.1f * s, 2.6f * s)
        }
        fitTextSize(outlineP, day, w * 0.86f, outlineP.textSize, 18f * s)
        drawBaselineCentered(c, outlineP, day, w / 2f, h * if (showDate) 0.42f else 0.50f)

        val time = now.format(DateTimeFormatter.ofPattern(if (use24) "HH:mm" else "h:mm", loc))
        val sub = if (showDate) "$time  ·  ${now.format(DateTimeFormatter.ofPattern("dd MMM", loc))}" else time
        val subP = makePaint(ctx, FontPreset.SPACE_MONO, FontRole.MONO, st.accent, (min(wDp, hDp) * 0.105f).coerceIn(10f, 14f) * s, bold = true)
        drawBaselineCentered(c, subP, sub, w / 2f, h * 0.78f)
    }

    private fun drawBoldDay(
        c: Canvas, ctx: Context, st: WidgetStyle, now: LocalDateTime, use24: Boolean,
        loc: Locale, showDate: Boolean, wDp: Float, hDp: Float, s: Float, w: Int, h: Int
    ) {
        val day = now.format(DateTimeFormatter.ofPattern("EEE", loc)).trimEnd('.').uppercase(loc)
        val pad = 12f * s
        val size = min(h * (if (showDate) 0.56f else 0.66f), w / (day.length * 0.75f + 0.4f))
        val p = makePaint(ctx, FontPreset.MONTSERRAT, FontRole.DISPLAY, st.ink, size, bold = true, align = Paint.Align.CENTER)
        val tilts = floatArrayOf(-5.5f, 3.8f, -3.2f)
        val step = (size * 0.66f)
        val dotD = size * 0.22f
        val total = day.length * step + dotD * 0.9f
        var cx = ((w - total) / 2f + step * 0.45f).coerceAtLeast(pad)
        val cy = h * if (showDate) 0.40f else 0.50f

        day.forEachIndexed { i, ch ->
            c.save()
            c.rotate(tilts[i % tilts.size], cx, cy)
            drawBaselineCentered(c, p, ch.toString(), cx, cy)
            c.restore()
            cx += step
        }
        val dotP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = st.accent }
        c.save()
        c.rotate(14f, cx + dotD * 0.2f, cy + size * 0.18f)
        c.drawRoundRect(cx - dotD * 0.3f, cy + size * 0.18f - dotD / 2f, cx + dotD * 0.7f, cy + size * 0.18f + dotD / 2f, dotD * 0.32f, dotD * 0.32f, dotP)
        c.restore()

        val time = now.format(DateTimeFormatter.ofPattern(if (use24) "HH:mm" else "h:mm", loc))
        val sub = if (showDate) "$time  ·  ${now.format(DateTimeFormatter.ofPattern("d MMM", loc)).uppercase(loc)}" else time
        val subP = makePaint(ctx, FontPreset.SPACE_MONO, FontRole.MONO, st.secondary, 11f * s, bold = true)
        drawBaselineCentered(c, subP, sub, w / 2f, h * 0.78f)
    }

    private fun drawBubbleTime(
        c: Canvas, ctx: Context, st: WidgetStyle, now: LocalDateTime, use24: Boolean,
        loc: Locale, showDate: Boolean, wDp: Float, hDp: Float, s: Float, w: Int, h: Int
    ) {
        val hr = now.format(DateTimeFormatter.ofPattern(if (use24) "HH" else "hh", loc))
        val min = now.format(DateTimeFormatter.ofPattern("mm", loc))
        val fills = intArrayOf(0xFF9AC5FF.toInt(), 0xFFFFB5D8.toInt(), 0xFFB8F0C8.toInt(), 0xFFFFD8A6.toInt())
        val inks = intArrayOf(0xFF0E1D33.toInt(), 0xFF311124.toInt(), 0xFF0E2C1A.toInt(), 0xFF33200D.toInt())
        val chars = listOf(hr[0], hr[1], min[0], min[1])
        val tilts = floatArrayOf(-6f, 4f, -4f, 6f)
        val size = min(w * 0.21f, h * (if (showDate) 0.50f else 0.62f))
        val step = size * 0.74f
        val colonGap = size * 0.24f
        val xs = floatArrayOf(
            w / 2f - step * 1.5f - colonGap * 0.5f,
            w / 2f - step * 0.5f - colonGap * 0.5f,
            w / 2f + step * 0.5f + colonGap * 0.5f,
            w / 2f + step * 1.5f + colonGap * 0.5f
        )
        val cy = h * if (showDate) 0.43f else 0.50f
        val bubbleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = WidgetFontEngine.typeface(ctx, FontPreset.POPPINS, FontRole.DISPLAY, bold = true)
            textAlign = Paint.Align.CENTER
            textSize = size
        }
        chars.forEachIndexed { idx, ch ->
            c.save()
            c.rotate(tilts[idx], xs[idx], cy)
            bubbleP.style = Paint.Style.STROKE
            bubbleP.strokeWidth = size * 0.20f
            bubbleP.strokeJoin = Paint.Join.ROUND
            bubbleP.color = 0xFF0F141D.toInt()
            drawBaselineCentered(c, bubbleP, ch.toString(), xs[idx], cy)
            bubbleP.style = Paint.Style.STROKE
            bubbleP.strokeWidth = size * 0.11f
            bubbleP.color = fills[idx]
            drawBaselineCentered(c, bubbleP, ch.toString(), xs[idx], cy)
            bubbleP.style = Paint.Style.FILL
            bubbleP.color = inks[idx]
            drawBaselineCentered(c, bubbleP, ch.toString(), xs[idx], cy)
            c.restore()
        }
        val dotP = Paint(Paint.ANTI_ALIAS_FLAG)
        for ((dy, fill) in listOf(-size * 0.13f to fills[0], size * 0.13f to fills[2])) {
            dotP.color = 0xFF0F141D.toInt(); c.drawCircle(w / 2f, cy + dy, size * 0.08f, dotP)
            dotP.color = fill; c.drawCircle(w / 2f, cy + dy, size * 0.055f, dotP)
        }
        if (showDate) {
            val tag = now.format(DateTimeFormatter.ofPattern("EEE d MMM", loc)).uppercase(loc)
            val tp = makePaint(ctx, FontPreset.SPACE_MONO, FontRole.MONO, st.secondary, 10f * s, bold = true)
            drawBaselineCentered(c, tp, tag, w / 2f, h * 0.80f)
        }
    }

    private fun drawHandwritten(
        c: Canvas, ctx: Context, st: WidgetStyle, now: LocalDateTime, use24: Boolean,
        loc: Locale, showDate: Boolean, wDp: Float, hDp: Float, s: Float, w: Int, h: Int
    ) {
        val day = now.format(DateTimeFormatter.ofPattern("EEEE", loc))
        val time = now.format(DateTimeFormatter.ofPattern(if (use24) "HH:mm" else "h:mm", loc))
        val p = makePaint(ctx, FontPreset.POPPINS, FontRole.BODY, st.ink, min(h * 0.44f, w * 0.24f), bold = false, italic = true)
        fitTextSize(p, day, w * 0.84f, p.textSize, 15f * s)
        drawBaselineCentered(c, p, day, w / 2f, h * if (showDate) 0.40f else 0.50f)

        val sub = if (showDate) "$time  ·  ${now.format(DateTimeFormatter.ofPattern("d MMM", loc))}" else time
        val subP = makePaint(ctx, FontPreset.SPACE_GROTESK, FontRole.BODY, st.accent, 13f * s, bold = true)
        drawBaselineCentered(c, subP, sub, w / 2f, h * 0.74f)
    }
}
