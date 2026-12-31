package com.susobhandash.boringwidgets

import android.graphics.*
import android.graphics.drawable.Icon
import kotlin.math.*

/**
 * Renders all 16 BoringLauncher analog clock dials & hands cleanly into native Android <AnalogClock> bitmaps.
 * Preserves existing Build 6–10 Face ordinals while adding full BoringLauncher visual parity.
 */
internal class ClockArt(private val style: WidgetStyle) {
    private val spec = style.spec
    private val face = spec.face
    private val ink = style.ink
    private val secondaryInk = style.secondary
    private val accent = style.accent

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = WidgetFontEngine.typeface(
            context = this@ClockArt.style.hostContext,
            preset = when (face) {
                Face.Glyph -> FontPreset.NOTHING
                Face.Bloom, Face.Bold, Face.Eclipse, Face.Orbit, Face.Memphis -> FontPreset.MONTSERRAT
                else -> this@ClockArt.spec.fontPreset
            },
            role = FontRole.DISPLAY,
            bold = !this@ClockArt.style.minimal
        )
    }

    private fun layer(size: Int = 384, draw: Canvas.() -> Unit): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        bitmap.density = 160
        Canvas(bitmap).apply {
            translate(size / 2f, size / 2f)
            scale(size / 200f, size / 200f)
            draw()
        }
        return bitmap
    }

    private fun Canvas.dot(x: Float, y: Float, r: Float, color: Int) {
        paint.style = Paint.Style.FILL
        paint.pathEffect = null
        paint.color = color
        drawCircle(x, y, r, paint)
    }

    private fun Canvas.ring(x: Float, y: Float, r: Float, color: Int, weight: Float, dash: FloatArray? = null) {
        paint.color = color
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = weight
        paint.pathEffect = dash?.let { DashPathEffect(it, 0f) }
        drawCircle(x, y, r, paint)
        paint.pathEffect = null
        paint.style = Paint.Style.FILL
    }

    private fun Canvas.bar(width: Float, start: Float, end: Float, color: Int, radius: Float = width / 2) {
        paint.style = Paint.Style.FILL
        paint.pathEffect = null
        paint.color = color
        drawRoundRect(-width / 2, start, width / 2, end, radius, radius, paint)
    }

    private val nothingRed = 0xFFD71921.toInt()
    private val ramsOrange = 0xFFFF6D00.toInt()
    private val red = if (spec.accent != 0 || style.material) accent else if (style.isLight) 0xffbb1e32.toInt() else 0xffff4756.toInt()
    private val gold = 0xffffba45.toInt()
    private val teal = if (spec.accent != 0) accent else 0xFF56C596.toInt()
    private val pink = 0xFFFF5252.toInt()
    private val contrastPanel = blendColors(accent, if (style.isLight) Color.BLACK else Color.WHITE, 0.24f)
    private fun shade(color: Int, alpha: Int) = (color and 0xffffff) or ((alpha.coerceIn(0, 255)) shl 24)
    private fun blendColors(a: Int, b: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        return Color.rgb(
            (Color.red(a) * (1f - t) + Color.red(b) * t).roundToInt(),
            (Color.green(a) * (1f - t) + Color.green(b) * t).roundToInt(),
            (Color.blue(a) * (1f - t) + Color.blue(b) * t).roundToInt()
        )
    }

    private fun Canvas.drawLabel(text: String, x: Float, y: Float, sizeSp: Float, color: Int, tiltDeg: Float = 0f) {
        paint.style = Paint.Style.FILL
        paint.pathEffect = null
        paint.color = color
        paint.textSize = sizeSp
        save()
        if (tiltDeg != 0f) rotate(tiltDeg, x, y)
        drawText(text, x, y - (paint.ascent() + paint.descent()) / 2f, paint)
        restore()
    }

    fun dial(size: Int = 384) = layer(size) {
        val faint = shade(ink, 72)
        when (face) {
            Face.Swiss -> {
                dot(0f, 0f, 94f, shade(style.badgeContainer, 128))
                ring(0f, 0f, 94f, style.borderColor, 2.2f)
                repeat(60) { i ->
                    save()
                    rotate(i * 6f)
                    val isHour = i % 5 == 0
                    val isQuarter = i % 15 == 0
                    bar(
                        width = if (isQuarter) 4.2f else if (isHour) 2.6f else 1.3f,
                        start = -90f,
                        end = if (isQuarter) -75f else if (isHour) -80f else -84f,
                        color = when {
                            isQuarter -> shade(ink, 225)
                            isHour -> shade(secondaryInk, 185)
                            else -> shade(secondaryInk, 68)
                        }
                    )
                    restore()
                }
            }

            Face.Dot -> {
                // BoringLauncher Pure Dot: hairline bezel + four quiet cardinal dots only
                ring(0f, 0f, 94f, shade(style.borderColor, 178), 2.0f)
                repeat(4) { q ->
                    save()
                    rotate(q * 90f)
                    dot(0f, -80f, if (q == 0) 6.2f else 4.2f, if (q == 0) accent else shade(ink, 165))
                    restore()
                }
            }

            Face.Glyph -> {
                // BoringLauncher NDot Glyph Dial: hairline ring + 60 ring dots with red 12 o'clock beacon
                ring(0f, 0f, 95f, shade(ink, 62), 2.2f)
                repeat(60) { i ->
                    save()
                    rotate(i * 6f)
                    val isCardinal = i % 15 == 0
                    val isHour = i % 5 == 0
                    val dotColor = when {
                        i == 0 -> nothingRed
                        isCardinal -> ink
                        isHour -> shade(ink, 200)
                        else -> shade(secondaryInk, 82)
                    }
                    val dotRadius = when {
                        isCardinal -> 4.6f
                        isHour -> 2.9f
                        else -> 1.45f
                    }
                    dot(0f, -81f, dotRadius, dotColor)
                    restore()
                }
            }

            Face.Bauhaus -> {
                paint.style = Paint.Style.FILL
                paint.color = shade(accent, 58)
                drawArc(-92f, -92f, 92f, 92f, -90f, 90f, true, paint)
                paint.color = shade(gold, 58)
                drawArc(-92f, -92f, 92f, 92f, 90f, 90f, true, paint)
                paint.color = pink
                drawPath(Path().apply { moveTo(0f, -86f); lineTo(-8f, -72f); lineTo(8f, -72f); close() }, paint)
                paint.color = accent
                drawRect(74f, -5f, 84f, 5f, paint)
                drawRect(-84f, -5f, -74f, 5f, paint)
                dot(0f, 79f, 6f, gold)
            }

            Face.Chrono -> {
                ring(0f, 0f, 94f, shade(teal, 110), 2.8f)
                paint.color = shade(teal, 42)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1.6f
                drawLine(-50f, 0f, 50f, 0f, paint)
                drawLine(0f, -50f, 0f, 50f, paint)
                paint.style = Paint.Style.FILL
                repeat(12) { i ->
                    save()
                    rotate(i * 30f)
                    bar(if (i % 3 == 0) 4.2f else 2.4f, -90f, if (i % 3 == 0) -72f else -80f, if (i == 0) teal else shade(ink, 215))
                    restore()
                }
            }

            Face.Rams -> {
                dot(0f, 0f, 94f, shade(style.badgeContainer, 150))
                ring(0f, 0f, 94f, shade(ink, 58), 2.0f)
                repeat(60) { i ->
                    save()
                    rotate(i * 6f)
                    val isHour = i % 5 == 0
                    bar(
                        width = if (isHour) 3.4f else 1.4f,
                        start = -89f,
                        end = if (isHour) -75f else -82f,
                        color = if (isHour) ink else shade(secondaryInk, 115),
                        radius = 0f
                    )
                    restore()
                }
            }

            Face.Bloom -> {
                // BoringLauncher Jelly Bloom: 12 overlapping tonal petals + central cushion disk + chunky pills + 12/6
                val petalPrimary = shade(accent, 92)
                val petalContrast = shade(contrastPanel, 130)
                repeat(12) { i ->
                    save()
                    rotate(i * 30f)
                    dot(0f, -70f, 26f, if (i % 3 == 0) petalContrast else petalPrimary)
                    restore()
                }
                dot(0f, 0f, 79f, blendColors(style.surface, accent, 0.25f))
                repeat(12) { i ->
                    save()
                    rotate(i * 30f)
                    bar(5.8f, -78f, -66f, if (i % 3 == 0) ink else shade(ink, 95))
                    restore()
                }
                drawLabel("12", 0f, -44f, 26f, ink)
                drawLabel("6", 0f, 48f, 24f, ink)
            }

            Face.Eclipse -> {
                // BoringLauncher diagonal split dual-tone dial
                val clip = Path().apply { addCircle(0f, 0f, 94f, Path.Direction.CW) }
                save()
                clipPath(clip)
                dot(0f, 0f, 94f, shade(accent, 78))
                val split = Path().apply {
                    moveTo(-104f, 104f)
                    lineTo(104f, -104f)
                    lineTo(104f, 104f)
                    close()
                }
                paint.color = shade(accent, 145)
                drawPath(split, paint)
                restore()
                ring(0f, 0f, 94f, shade(accent, 130), 2.2f)
                drawLabel("12", 0f, -64f, 24f, ink)
                drawLabel("3", 66f, 0f, 24f, ink)
                drawLabel("6", 0f, 64f, 24f, ink)
                drawLabel("9", -66f, 0f, 24f, ink)
            }

            Face.Sunburst -> {
                // Disco Gold starburst
                repeat(24) { i ->
                    save()
                    rotate(i * 15f)
                    bar(
                        width = if (i % 2 == 0) 3.8f else 1.8f,
                        start = if (i % 2 == 0) -90f else -72f,
                        end = -24f,
                        color = if (i % 2 == 0) shade(gold, 148) else shade(0xFFFFA000.toInt(), 95)
                    )
                    restore()
                }
                ring(0f, 0f, 95f, gold, 3.0f)
            }

            Face.Bold -> {
                // Bold Dial: vertical split disk + oversized 12/3/6/9 numerals
                dot(0f, 0f, 94f, shade(accent, 76))
                paint.color = shade(contrastPanel, 128)
                drawArc(-94f, -94f, 94f, 94f, -90f, 180f, true, paint)
                drawLabel("12", 0f, -58f, 32f, ink)
                drawLabel("3", 60f, 0f, 34f, ink)
                drawLabel("6", 0f, 60f, 32f, ink)
                drawLabel("9", -60f, 0f, 34f, ink)
            }

            Face.Orbit -> {
                dot(0f, 0f, 74f, shade(ink, 14))
                ring(0f, 0f, 92f, shade(accent, 65), 1.6f)
                paint.style = Paint.Style.STROKE
                paint.strokeCap = Paint.Cap.ROUND
                paint.strokeWidth = 9.5f
                paint.color = accent
                drawArc(-92f, -92f, 92f, 92f, 202f, 117f, false, paint)
                paint.strokeWidth = 5.2f
                paint.color = teal
                drawArc(-72f, -72f, 72f, 72f, 21f, 86f, false, paint)
                paint.style = Paint.Style.FILL
                repeat(12) { i ->
                    save()
                    rotate(i * 30f)
                    dot(0f, -81f, if (i % 3 == 0) 3.2f else 1.4f, shade(ink, 175))
                    restore()
                }
                dot(0f, -92f, 7f, gold)
                drawLabel("12", 4f, -50f, 24f, ink)
            }

            Face.Memphis -> {
                save()
                rotate(-9f)
                paint.color = shade(accent, 82)
                drawRoundRect(-78f, -84f, 78f, 84f, 32f, 32f, paint)
                paint.color = shade(contrastPanel, 128)
                drawRoundRect(-72f, 26f, -14f, 72f, 16f, 16f, paint)
                restore()
                dot(64f, -58f, 20f, gold)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 4f
                paint.color = shade(ink, 120)
                drawArc(-76f, -64f, -40f, -28f, 60f, 180f, false, paint)
                paint.style = Paint.Style.FILL
                drawLabel("12", -10f, -52f, 26f, ink, -8f)
                drawLabel("3", 52f, 0f, 30f, ink, 8f)
                drawLabel("6", 8f, 54f, 28f, ink, -5f)
                drawLabel("9", -54f, 4f, 26f, ink, -12f)
            }

            Face.Cushion -> {
                val r = 88f
                paint.color = shade(style.badgeContainer, 175)
                drawRoundRect(-r, -r, r, r, 44f, 44f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3f
                paint.color = shade(accent, 120)
                drawRoundRect(-r, -r, r, r, 44f, 44f, paint)
                paint.style = Paint.Style.FILL
                repeat(12) { i ->
                    save()
                    rotate(i * 30f)
                    val isCard = i % 3 == 0
                    bar(if (isCard) 4.8f else 2.5f, -80f, if (isCard) -66f else -72f, if (isCard) accent else shade(ink, 165))
                    restore()
                }
                // 6 o'clock heritage sub-dial ring
                dot(0f, 38f, 23f, shade(ink, 20))
                ring(0f, 38f, 23f, shade(ink, 75), 1.6f)
                repeat(4) { q ->
                    val rad = q * PI / 2
                    dot(sin(rad).toFloat() * 17f, 38f - cos(rad).toFloat() * 17f, 1.8f, shade(ink, 160))
                }
            }

            Face.Rings -> {
                ring(0f, 0f, 82f, shade(ink, 28), 10f)
                ring(0f, 0f, 58f, shade(ink, 28), 9f)
                paint.style = Paint.Style.STROKE
                paint.strokeCap = Paint.Cap.ROUND
                paint.strokeWidth = 10f
                paint.color = shade(accent, 170)
                drawArc(-82f, -82f, 82f, 82f, -90f, 235f, false, paint)
                paint.strokeWidth = 9f
                paint.color = shade(teal, 170)
                drawArc(-58f, -58f, 58f, 58f, -90f, 145f, false, paint)
                paint.style = Paint.Style.FILL
                repeat(12) { i ->
                    save()
                    rotate(i * 30f)
                    dot(0f, -95f, if (i % 3 == 0) 2.5f else 1.2f, shade(ink, 140))
                    restore()
                }
            }

            Face.Skeleton -> {
                ring(0f, 0f, 90f, shade(accent, 85), 2.5f)
                ring(0f, 0f, 64f, shade(ink, 72), 4.6f, dash = floatArrayOf(8f, 6f))
                dot(-24f, 24f, 25f, shade(accent, 44))
                ring(-24f, 24f, 25f, shade(accent, 180), 2.2f)
                for (s in 0 until 3) {
                    val a = s * 2.0 * PI / 3.0
                    paint.color = shade(accent, 170)
                    paint.strokeWidth = 1.8f
                    drawLine(-24f, 24f, -24f + cos(a).toFloat() * 22f, 24f + sin(a).toFloat() * 22f, paint)
                }
                repeat(12) { i ->
                    save()
                    rotate(i * 30f)
                    bar(if (i % 3 == 0) 4.2f else 2f, -86f, -74f, if (i % 3 == 0) accent else shade(ink, 145))
                    restore()
                }
            }

            Face.Radar -> {
                dot(0f, 0f, 92f, shade(accent, 28))
                ring(0f, 0f, 92f, shade(accent, 100), 2f)
                ring(0f, 0f, 62f, shade(ink, 42), 1.4f)
                ring(0f, 0f, 32f, shade(ink, 42), 1.4f)
                paint.color = shade(ink, 36)
                paint.strokeWidth = 1f
                drawLine(-88f, 0f, 88f, 0f, paint)
                drawLine(0f, -88f, 0f, 88f, paint)
                paint.shader = SweepGradient(
                    0f, 0f,
                    intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, shade(accent, 95)),
                    floatArrayOf(0f, 0.78f, 1f)
                )
                drawArc(-90f, -90f, 90f, 90f, -110f, 80f, true, paint)
                paint.shader = null
                repeat(12) { i ->
                    save()
                    rotate(i * 30f)
                    dot(0f, -81f, if (i % 3 == 0) 3.4f else 1.8f, if (i % 3 == 0) accent else shade(ink, 118))
                    restore()
                }
            }
        }

        if (spec.numbers && face !in setOf(Face.Bloom, Face.Eclipse, Face.Bold, Face.Memphis, Face.Orbit)) {
            paint.color = ink
            paint.textSize = if (face == Face.Rams) 13f else 17f
            for (n in 1..12) {
                if (face != Face.Rams && n % 3 != 0) continue
                val angle = n * PI / 6
                val radius = 61f
                drawText(
                    n.toString(),
                    sin(angle).toFloat() * radius,
                    -cos(angle).toFloat() * radius - (paint.ascent() + paint.descent()) / 2f,
                    paint
                )
            }
        }
    }

    private fun Canvas.needle(hour: Boolean) {
        val width = when (face) {
            Face.Dot, Face.Bloom -> if (hour) 12.5f else 8f
            Face.Bold, Face.Memphis, Face.Eclipse -> if (hour) 9.5f else 6f
            Face.Rams -> if (hour) 7.5f else 4.8f
            Face.Cushion, Face.Skeleton -> if (hour) 9f else 6.4f
            Face.Bauhaus, Face.Radar -> if (hour) 9f else 5.4f
            else -> if (hour) 5.8f else 3.6f
        }
        val tip = if (hour) -45f else if (face in setOf(Face.Chrono, Face.Rams, Face.Skeleton)) -78f else -70f
        val tail = if (face in setOf(Face.Rams, Face.Cushion, Face.Bold, Face.Eclipse)) 14f else 10f
        val color = when {
            hour -> ink
            face == Face.Chrono -> teal
            face == Face.Skeleton -> accent
            face in setOf(Face.Dot, Face.Bauhaus, Face.Orbit) -> accent
            else -> shade(ink, 236)
        }
        if (face == Face.Skeleton) {
            bar(width, tip, 0f, color)
            bar(width * 0.38f, tip + 12f, -12f, style.surface)
        } else {
            bar(width, tip, tail, color, if (face == Face.Rams) 2f else width / 2f)
        }
        if (face == Face.Cushion) {
            bar(width * 0.34f, tip + 8f, -4f, accent)
        }
        dot(0f, 0f, 5.5f, when (face) {
            Face.Rams -> ramsOrange
            Face.Glyph -> nothingRed
            Face.Sunburst -> gold
            else -> accent
        })
        dot(0f, 0f, 2.2f, style.surface)
    }

    private fun Canvas.sweep() {
        val color = when (face) {
            Face.Glyph -> nothingRed
            Face.Rams -> ramsOrange
            Face.Chrono -> gold
            Face.Bauhaus -> pink
            else -> accent
        }
        bar(2.0f, -88f, 16f, color)
        dot(0f, 0f, 4.0f, color)
        dot(0f, 0f, 1.8f, style.surface)
    }

    fun hand(hour: Boolean): Icon = Icon.createWithBitmap(layer { needle(hour) })
    fun seconds(): Icon? = if (!spec.seconds) null else Icon.createWithBitmap(layer { sweep() })

    fun sample(): Bitmap = dial(180).also {
        Canvas(it).apply {
            translate(90f, 90f)
            scale(.9f, .9f)
            rotate(-55f)
            needle(true)
            rotate(115f)
            needle(false)
            if (spec.seconds) {
                rotate(120f)
                sweep()
            }
        }
    }
}
