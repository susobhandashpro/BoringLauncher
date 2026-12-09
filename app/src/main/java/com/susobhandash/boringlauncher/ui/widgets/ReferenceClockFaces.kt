package com.susobhandash.boringlauncher.ui.widgets

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.susobhandash.boringlauncher.R
import com.susobhandash.boringlauncher.core.model.BubbleClockPaletteResolver
import com.susobhandash.boringlauncher.core.model.SurfaceStyle
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val roundedClockFont = FontFamily(Font(R.font.poppins_bold, FontWeight.Bold))

/** Reference-inspired typography; all information is live local time/date, never sample weather. */
@Composable
internal fun ReferenceDigitalFace(config: ClockWidgetConfig, now: LocalDateTime, previewMode: Boolean) {
    when (config.style) {
        ClockStyle.BUBBLE_TIME -> BubbleTimeClockFace(config, now, previewMode)
        ClockStyle.BOLD_WEEKDAY -> QuirkyBoldDayFace(config, now, previewMode)
        else -> {
            val tokens = BoringThemeTokens.surfaces
            val density = LocalDensity.current
            val locale = Locale.getDefault()
            val time = now.format(DateTimeFormatter.ofPattern(if (config.use24Hour) "HH:mm" else "h:mm", locale))
            val date = now.format(DateTimeFormatter.ofPattern("dd MMM", locale))
            val day = now.format(DateTimeFormatter.ofPattern("EEE", locale)).trimEnd('.')
            val period = if (config.use24Hour) "" else now.format(DateTimeFormatter.ofPattern("a", locale))
            val ink = tokens.contentOnOverlay
            val accent = MaterialTheme.colorScheme.primary
            val shadowStyle = MaterialTheme.typography.displayLarge

            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = if (previewMode) 6.dp else 14.dp,
                        vertical = if (previewMode) 4.dp else 10.dp
                    )
            ) {
                val fitScale = density.fontScale.coerceAtLeast(1f)
                val small = min(maxWidth.value * 0.065f, maxHeight.value * 0.14f).coerceIn(5f, 14f) / fitScale
                val subtitle = "$time${if (period.isEmpty()) "" else " $period"}  ·  $date"
                if (config.style == ClockStyle.OUTLINE_WEEKDAY) {
                    val outlinedDay = day.uppercase(locale)
                    val paint = remember {
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            typeface = Typeface.create("sans-serif-thin", Typeface.NORMAL)
                        }
                    }
                    Canvas(Modifier.fillMaxSize()) {
                        paint.color = ink.toArgb()
                        paint.style = Paint.Style.STROKE
                        paint.clearShadowLayer()
                        paint.strokeWidth = (size.minDimension * 0.009f).coerceIn(0.7f, 2.4f)
                        paint.textSize = size.height * 0.82f
                        val measured = paint.measureText(outlinedDay).coerceAtLeast(1f)
                        paint.textSize *= min(1f, size.width * 0.93f / measured)
                        val metrics = paint.fontMetrics
                        val baseline = center.y - (metrics.ascent + metrics.descent) / 2f
                        val x = center.x - paint.measureText(outlinedDay) / 2f
                        val gap = small.sp.toPx() * 1.8f
                        clipRect(bottom = center.y - gap / 2f) {
                            drawIntoCanvas { it.nativeCanvas.drawText(outlinedDay, x, baseline, paint) }
                        }
                        clipRect(top = center.y + gap / 2f) {
                            drawIntoCanvas { it.nativeCanvas.drawText(outlinedDay, x, baseline, paint) }
                        }
                    }
                    Text(
                        subtitle.uppercase(locale),
                        color = ink,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = small.sp,
                            letterSpacing = (small * 0.12f).sp
                        ),
                        maxLines = 1,
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else {
                    val isDay = config.style == ClockStyle.SCRIPT_WEEKDAY
                    val title = when (config.style) {
                        ClockStyle.SCRIPT_WEEKDAY -> "$day."
                        ClockStyle.SOFT_DIGITS -> time.replace(":", "")
                        else -> time
                    }
                    val family = if (config.style == ClockStyle.SCRIPT_WEEKDAY) FontFamily.Cursive else roundedClockFont
                    val font = min(
                        maxWidth.value / (title.length.coerceAtLeast(1) * if (isDay) 0.70f else 0.68f),
                        maxHeight.value * 0.66f
                    ).coerceAtLeast(6f) / fitScale
                    Column(
                        Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = if (config.style == ClockStyle.SOFT_DIGITS) Alignment.CenterHorizontally else Alignment.Start
                    ) {
                        Text(
                            title,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            color = if (config.style == ClockStyle.SOFT_DIGITS) lerp(ink, accent, 0.14f) else ink,
                            style = shadowStyle.copy(
                                fontFamily = family,
                                fontSize = font.sp,
                                lineHeight = (font * 1.06f).sp,
                                letterSpacing = (if (config.style == ClockStyle.SOFT_DIGITS) -font * 0.075f else -font * 0.035f).sp,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = if (config.style == ClockStyle.SCRIPT_WEEKDAY) FontWeight.Normal else FontWeight.Black
                        )
                        Text(
                            if (isDay) subtitle else "$day, $date${if (period.isEmpty()) "" else "  ·  $period"}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = small.sp,
                                lineHeight = (small * 1.4f).sp
                            ),
                            color = ink.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Pixel lockscreen-inspired Bubble clock with puffy inflated contours, alternating container fills,
 * playful staggered tilts, and specular highlights.
 */
@Composable
private fun BubbleTimeClockFace(
    config: ClockWidgetConfig,
    now: LocalDateTime,
    previewMode: Boolean
) {
    val context = LocalContext.current
    val tokens = BoringThemeTokens.surfaces
    val scheme = MaterialTheme.colorScheme
    val ambientColors = BoringThemeTokens.wallpaperAmbientColors
    val dynamicContainers = BoringThemeTokens.wallpaperDynamicContainers
    val isNeon = tokens.style == SurfaceStyle.NEON
    val isDarkSurface = BoringThemeTokens.isDarkTheme
    val locale = Locale.getDefault()
    val hourDigits = now.format(DateTimeFormatter.ofPattern(if (config.use24Hour) "HH" else "hh", locale))
    val minDigits = now.format(DateTimeFormatter.ofPattern("mm", locale))
    val dateTag = now.format(DateTimeFormatter.ofPattern("EEE d MMM", locale)).uppercase(locale)
    val period = if (config.use24Hour) "" else now.format(DateTimeFormatter.ofPattern("a", locale)).uppercase(locale)

    val bubbleTypeface = remember(context) {
        val poppins = runCatching { ResourcesCompat.getFont(context, R.font.poppins_bold) }.getOrNull()
        poppins ?: Typeface.create("sans-serif-rounded", Typeface.BOLD)
    }

    val bubblePalette = remember(ambientColors, dynamicContainers, isDarkSurface, isNeon, scheme) {
        if (isNeon) {
            BubbleClockPaletteResolver.resolve(
                ambientColorsArgb = emptyList(),
                dynamicContainersArgb = listOf(
                    scheme.primaryContainer.toArgb(),
                    scheme.tertiaryContainer.toArgb(),
                    scheme.secondaryContainer.toArgb(),
                    scheme.primary.toArgb()
                ),
                isDarkSurface = true,
                preferExplicitScheme = true
            )
        } else {
            BubbleClockPaletteResolver.resolve(
                ambientColorsArgb = ambientColors.map { it.toArgb() },
                dynamicContainersArgb = dynamicContainers.map { it.toArgb() },
                isDarkSurface = isDarkSurface,
                preferExplicitScheme = false
            )
        }
    }

    val outlineInk = Color(bubblePalette.outlineInkArgb)
    val bubbleFills = bubblePalette.bubbleFillsArgb.map(::Color)
    val bubbleInks = bubblePalette.bubbleInksArgb.map(::Color)
    val badgeBg = Color(bubblePalette.badgeFillArgb)
    val badgeFg = Color(bubblePalette.badgeInkArgb)

    val paint = remember(bubbleTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bubbleTypeface
            textAlign = Paint.Align.CENTER
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                horizontal = if (previewMode) 6.dp else 12.dp,
                vertical = if (previewMode) 4.dp else 8.dp
            )
    ) {
        val stacked = !previewMode && maxHeight >= maxWidth * 0.72f
        val showDateBadge = !previewMode && maxHeight >= 66.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                fun drawBubbleDigit(
                    ch: Char,
                    centerAt: Offset,
                    textSizePx: Float,
                    tiltDeg: Float,
                    fill: Color,
                    innerTextInk: Color
                ) {
                    paint.textSize = textSizePx
                    val metrics = paint.fontMetrics
                    val baseline = centerAt.y - (metrics.ascent + metrics.descent) / 2f
                    val label = ch.toString()

                    rotate(tiltDeg, centerAt) {
                        // Soft bubble drop contour
                        paint.style = Paint.Style.FILL_AND_STROKE
                        paint.strokeWidth = textSizePx * 0.25f
                        paint.color = outlineInk.copy(alpha = 0.26f).toArgb()
                        drawIntoCanvas {
                            it.nativeCanvas.drawText(
                                label,
                                centerAt.x + textSizePx * 0.03f,
                                baseline + textSizePx * 0.045f,
                                paint
                            )
                        }

                        // Thick puffy outer contour
                        paint.style = Paint.Style.STROKE
                        paint.strokeWidth = textSizePx * 0.23f
                        paint.color = outlineInk.copy(alpha = 0.85f).toArgb()
                        drawIntoCanvas { it.nativeCanvas.drawText(label, centerAt.x, baseline, paint) }

                        // Inflated colored body
                        paint.style = Paint.Style.FILL_AND_STROKE
                        paint.strokeWidth = textSizePx * 0.145f
                        paint.color = fill.toArgb()
                        drawIntoCanvas { it.nativeCanvas.drawText(label, centerAt.x, baseline, paint) }

                        // Specular bubble highlight on upper-left rim
                        paint.style = Paint.Style.STROKE
                        paint.strokeWidth = textSizePx * 0.035f
                        paint.color = Color.White.copy(alpha = 0.45f).toArgb()
                        drawIntoCanvas {
                            it.nativeCanvas.drawText(
                                label,
                                centerAt.x - textSizePx * 0.024f,
                                baseline - textSizePx * 0.028f,
                                paint
                            )
                        }

                        // Crisp inner glyph contrast core
                        paint.style = Paint.Style.FILL
                        paint.color = lerp(fill, innerTextInk, 0.24f).toArgb()
                        drawIntoCanvas { it.nativeCanvas.drawText(label, centerAt.x, baseline, paint) }
                    }
                }

                if (stacked) {
                    val digitSize = min(size.width * 0.44f, size.height * 0.46f).coerceAtLeast(18f)
                    val dx = digitSize * 0.34f
                    val dy = digitSize * 0.38f
                    drawBubbleDigit(
                        hourDigits[0],
                        Offset(center.x - dx, center.y - dy),
                        digitSize,
                        -7f,
                        bubbleFills[0],
                        bubbleInks[0]
                    )
                    drawBubbleDigit(
                        hourDigits[1],
                        Offset(center.x + dx, center.y - dy),
                        digitSize,
                        5.5f,
                        bubbleFills[1],
                        bubbleInks[1]
                    )
                    drawBubbleDigit(
                        minDigits[0],
                        Offset(center.x - dx, center.y + dy),
                        digitSize,
                        6f,
                        bubbleFills[2],
                        bubbleInks[2]
                    )
                    drawBubbleDigit(
                        minDigits[1],
                        Offset(center.x + dx, center.y + dy),
                        digitSize,
                        -5f,
                        bubbleFills[3],
                        bubbleInks[3]
                    )
                } else {
                    val digitSize = min(size.width * 0.24f, size.height * 0.80f).coerceAtLeast(14f)
                    val step = digitSize * 0.56f
                    val colonGap = digitSize * 0.24f
                    val chars = listOf(hourDigits[0], hourDigits[1], minDigits[0], minDigits[1])
                    val tilts = listOf(-6.5f, 4.5f, -4.5f, 6f)
                    val xs = listOf(
                        center.x - step * 1.5f - colonGap * 0.5f,
                        center.x - step * 0.5f - colonGap * 0.5f,
                        center.x + step * 0.5f + colonGap * 0.5f,
                        center.x + step * 1.5f + colonGap * 0.5f
                    )
                    val ys = listOf(
                        center.y - digitSize * 0.03f,
                        center.y + digitSize * 0.03f,
                        center.y - digitSize * 0.02f,
                        center.y + digitSize * 0.03f
                    )
                    chars.forEachIndexed { idx, ch ->
                        drawBubbleDigit(
                            ch = ch,
                            centerAt = Offset(xs[idx], ys[idx]),
                            textSizePx = digitSize,
                            tiltDeg = tilts[idx],
                            fill = bubbleFills[idx],
                            innerTextInk = bubbleInks[idx]
                        )
                    }
                    val dotR = (digitSize * 0.068f).coerceAtLeast(2.2f)
                    drawCircle(
                        color = outlineInk.copy(alpha = 0.85f),
                        radius = dotR * 1.25f,
                        center = Offset(center.x, center.y - digitSize * 0.14f)
                    )
                    drawCircle(
                        color = bubbleFills[0],
                        radius = dotR,
                        center = Offset(center.x, center.y - digitSize * 0.14f)
                    )
                    drawCircle(
                        color = outlineInk.copy(alpha = 0.85f),
                        radius = dotR * 1.25f,
                        center = Offset(center.x, center.y + digitSize * 0.14f)
                    )
                    drawCircle(
                        color = bubbleFills[2],
                        radius = dotR,
                        center = Offset(center.x, center.y + digitSize * 0.14f)
                    )
                }
            }

            if (showDateBadge) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeBg.copy(alpha = if (config.transparentBackground) 0.88f else 0.94f)
                ) {
                    Text(
                        text = if (period.isEmpty()) dateTag else "$dateTag  ·  $period",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 0.6.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = badgeFg,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

/**
 * Ultra-black, quirky editorial Bold Day face using Montserrat 900 with playful letter tilts,
 * rounded stroke fattening, and an oversized primary accent period.
 */
@Composable
private fun QuirkyBoldDayFace(
    config: ClockWidgetConfig,
    now: LocalDateTime,
    previewMode: Boolean
) {
    val context = LocalContext.current
    val tokens = BoringThemeTokens.surfaces
    val scheme = MaterialTheme.colorScheme
    val locale = Locale.getDefault()
    val dayLetters = now.format(DateTimeFormatter.ofPattern("EEE", locale))
        .trimEnd('.')
        .uppercase(locale)
    val time = now.format(DateTimeFormatter.ofPattern(if (config.use24Hour) "HH:mm" else "h:mm", locale))
    val period = if (config.use24Hour) "" else now.format(DateTimeFormatter.ofPattern("a", locale)).uppercase(locale)
    val date = now.format(DateTimeFormatter.ofPattern("d MMM", locale)).uppercase(locale)
    val ink = tokens.contentOnOverlay
    val accent = scheme.primary

    val blackTypeface = remember(context) {
        val base = runCatching { ResourcesCompat.getFont(context, R.font.montserrat_variable) }.getOrNull()
        if (base != null) {
            Typeface.create(base, 950, false)
        } else {
            Typeface.create(Typeface.DEFAULT, 900, false)
        }
    }

    val paint = remember(blackTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = blackTypeface
            textAlign = Paint.Align.CENTER
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                horizontal = if (previewMode) 6.dp else 12.dp,
                vertical = if (previewMode) 4.dp else 8.dp
            )
    ) {
        val compactHeight = maxHeight < 78.dp
        val subtitleFontSp = if (previewMode) 9f else min(maxWidth.value * 0.068f, maxHeight.value * 0.15f).coerceIn(10f, 14f)

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val count = dayLetters.length.coerceAtLeast(1)
                val maxTextSizeH = size.height * (if (previewMode) 0.88f else 0.84f)
                val maxTextSizeW = size.width / (count * 0.68f + 0.35f)
                val fontSize = min(maxTextSizeH, maxTextSizeW).coerceAtLeast(12f)

                paint.textSize = fontSize
                paint.style = Paint.Style.FILL_AND_STROKE
                paint.strokeWidth = fontSize * 0.068f
                val metrics = paint.fontMetrics
                val baseCenterY = size.height * 0.52f

                val tilts = floatArrayOf(-5.5f, 3.8f, -3.2f, 4.2f)
                val yBounces = floatArrayOf(-0.04f, 0.035f, -0.025f, 0.02f)

                val charWidths = dayLetters.map { paint.measureText(it.toString()) * 0.90f }
                val dotDiameter = fontSize * 0.24f
                val totalWidth = charWidths.sum() + dotDiameter * 1.1f
                var cursorX = ((size.width - totalWidth) * 0.15f).coerceAtLeast(charWidths.firstOrNull()?.times(0.55f) ?: 8f)

                dayLetters.forEachIndexed { idx, ch ->
                    val w = charWidths[idx]
                    val cx = cursorX + w * 0.45f
                    val cy = baseCenterY + fontSize * yBounces[idx % yBounces.size]
                    val baseline = cy - (metrics.ascent + metrics.descent) / 2f
                    val tilt = tilts[idx % tilts.size]
                    paint.color = if (idx == 1 && !previewMode) lerp(ink, accent, 0.18f).toArgb() else ink.toArgb()

                    rotate(tilt, Offset(cx, cy)) {
                        drawIntoCanvas { it.nativeCanvas.drawText(ch.toString(), cx, baseline, paint) }
                    }
                    cursorX += w * 0.96f
                }

                // Oversized quirky rounded square/pill dot accent at the end
                val dotRadius = dotDiameter * 0.5f
                val dotCenter = Offset(
                    x = (cursorX + dotRadius * 0.95f).coerceAtMost(size.width - dotRadius),
                    y = (baseCenterY - metrics.ascent * 0.04f + fontSize * 0.17f).coerceAtMost(size.height - dotRadius)
                )
                rotate(14f, dotCenter) {
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(dotCenter.x - dotRadius, dotCenter.y - dotRadius),
                        size = Size(dotDiameter, dotDiameter),
                        cornerRadius = CornerRadius(dotDiameter * 0.34f)
                    )
                }
            }

            if (!compactHeight || previewMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = 0.16f),
                        modifier = Modifier.clip(RoundedCornerShape(999.dp))
                    ) {
                        Text(
                            text = if (period.isEmpty()) time else "$time $period",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = subtitleFontSp.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (config.transparentBackground) ink else accent,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = if (previewMode) 5.dp else 8.dp, vertical = 2.dp)
                        )
                    }
                    if (!previewMode) {
                        Text(
                            text = date,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = (subtitleFontSp * 0.92f).sp,
                                letterSpacing = 0.8.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = ink.copy(alpha = 0.82f),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/** Four deliberately graphic analog faces; hands always remain the foreground layer. */
@Composable
internal fun ReferenceAnalogFace(style: ClockStyle, now: LocalDateTime, previewMode: Boolean) {
    val ink = BoringThemeTokens.surfaces.contentOnOverlay
    val scheme = MaterialTheme.colorScheme
    val primary = scheme.primary
    val secondary = scheme.tertiary
    val panel = scheme.primaryContainer
    val onPanel = scheme.onPrimaryContainer
    val contrastPanel = scheme.tertiaryContainer
    val onContrastPanel = scheme.onTertiaryContainer
    val paint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-rounded", Typeface.BOLD)
        }
    }
    val weekday = now.format(DateTimeFormatter.ofPattern("EEE", Locale.getDefault())).uppercase(Locale.getDefault())
    Canvas(Modifier.fillMaxSize().padding(if (previewMode) 4.dp else 10.dp)) {
        val r = size.minDimension * 0.43f
        val c = center
        val jelly = style == ClockStyle.PETAL_DIAL
        val orbit = style == ClockStyle.ORBIT_DIAL
        val memphis = style == ClockStyle.MEMPHIS_POP
        val handCenter = if (memphis) c + Offset(r * 0.045f, -r * 0.035f) else c

        fun number(label: String, at: Offset, fontSize: Float, color: Color, tilt: Float = 0f) {
            paint.textSize = fontSize
            paint.color = color.toArgb()
            rotate(tilt, at) {
                drawIntoCanvas { it.nativeCanvas.drawText(label, at.x, at.y - (paint.ascent() + paint.descent()) / 2f, paint) }
            }
        }

        when {
            jelly -> {
                repeat(12) { i ->
                    val a = (i * 30.0 - 90.0) * PI / 180.0
                    drawCircle(
                        if (i % 3 == 0) contrastPanel else panel,
                        r * 0.30f,
                        c + Offset(cos(a).toFloat(), sin(a).toFloat()) * (r * 0.77f)
                    )
                }
                drawCircle(panel, r * 0.87f, c)
                repeat(12) { i ->
                    rotate(i * 30f, c) {
                        drawRoundRect(
                            if (i % 3 == 0) onPanel else onPanel.copy(alpha = 0.35f),
                            Offset(c.x - r * 0.032f, c.y - r * 0.85f),
                            Size(r * 0.064f, r * 0.13f),
                            CornerRadius(r * 0.032f)
                        )
                    }
                }
                number("12", c + Offset(0f, -r * 0.48f), r * 0.30f, onPanel)
                number("6", c + Offset(0f, r * 0.53f), r * 0.26f, onPanel)
            }
            orbit -> {
                drawCircle(ink.copy(alpha = 0.045f), r * 0.80f, c)
                drawCircle(primary.copy(alpha = 0.24f), r, c, style = Stroke(r * 0.012f))
                drawArc(
                    primary,
                    202f,
                    117f,
                    false,
                    c - Offset(r, r),
                    Size(r * 2f, r * 2f),
                    style = Stroke(r * 0.10f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                )
                drawArc(
                    secondary,
                    21f,
                    86f,
                    false,
                    c - Offset(r * 0.78f, r * 0.78f),
                    Size(r * 1.56f, r * 1.56f),
                    style = Stroke(r * 0.055f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                )
                repeat(12) { i ->
                    val a = (i * 30.0 - 90.0) * PI / 180.0
                    drawCircle(
                        ink.copy(alpha = 0.68f),
                        r * if (i % 3 == 0) 0.034f else 0.014f,
                        c + Offset(cos(a).toFloat(), sin(a).toFloat()) * (r * 0.88f)
                    )
                }
                val a = (now.minute * 6.0 - 90) * PI / 180.0
                val satellite = c + Offset(cos(a).toFloat(), sin(a).toFloat()) * r
                drawCircle(secondary, r * 0.085f, satellite)
                drawCircle(onContrastPanel, r * 0.028f, satellite)
                number("12", c + Offset(r * 0.06f, -r * 0.56f), r * 0.28f, ink)
            }
            memphis -> {
                rotate(-9f, c) {
                    drawRoundRect(
                        panel,
                        c - Offset(r * 0.84f, r * 0.90f),
                        Size(r * 1.68f, r * 1.80f),
                        CornerRadius(r * 0.36f)
                    )
                    drawRoundRect(
                        contrastPanel,
                        c + Offset(-r * 0.79f, r * 0.30f),
                        Size(r * 0.65f, r * 0.48f),
                        CornerRadius(r * 0.18f)
                    )
                }
                drawCircle(secondary, r * 0.23f, c + Offset(r * 0.72f, -r * 0.64f))
                drawArc(
                    onPanel.copy(alpha = 0.45f),
                    60f,
                    180f,
                    false,
                    c + Offset(-r * 0.83f, -r * 0.69f),
                    Size(r * 0.38f, r * 0.38f),
                    style = Stroke(r * 0.045f)
                )
                number("12", c + Offset(-r * 0.11f, -r * 0.57f), r * 0.32f, onPanel, -8f)
                number("3", c + Offset(r * 0.57f, 0f), r * 0.40f, onPanel, 8f)
                number("6", c + Offset(r * 0.08f, r * 0.59f), r * 0.36f, onPanel, -5f)
                number("9", c + Offset(-r * 0.59f, r * 0.04f), r * 0.33f, onPanel, -12f)
            }
            else -> {
                drawCircle(panel, r, c)
                drawArc(contrastPanel, -90f, 180f, true, c - Offset(r, r), Size(r * 2f, r * 2f))
                number("12", c + Offset(0f, -r * 0.63f), r * 0.43f, onPanel)
                number("3", c + Offset(r * 0.65f, 0f), r * 0.48f, onContrastPanel)
                number("6", c + Offset(0f, r * 0.65f), r * 0.44f, onPanel)
                number("9", c + Offset(-r * 0.65f, 0f), r * 0.48f, onPanel)
            }
        }

        val faceInk = if (jelly || memphis || !orbit) onPanel else ink
        if (!previewMode && (orbit || jelly)) {
            number("$weekday ${now.dayOfMonth}", c + Offset(0f, r * 0.29f), r * 0.105f, faceInk.copy(alpha = 0.70f))
        }
        val minute = now.minute + now.second / 60f
        val hour = now.hour % 12 + minute / 60f
        fun hand(value: Float, anglePerUnit: Float, length: Float, width: Float, color: Color, tail: Float = 0.13f) {
            val a = (value * anglePerUnit - 90.0) * PI / 180.0
            val direction = Offset(cos(a).toFloat(), sin(a).toFloat())
            drawLine(
                color,
                handCenter - direction * (r * tail),
                handCenter + direction * (r * length),
                strokeWidth = r * width,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        }
        hand(hour, 30f, 0.43f, if (jelly) 0.14f else 0.10f, faceInk)
        hand(minute, 6f, 0.68f, if (jelly) 0.09f else 0.065f, faceInk.copy(alpha = 0.92f))
        if (!previewMode) {
            hand(
                now.second.toFloat(),
                6f,
                0.76f,
                0.014f,
                if (orbit) secondary else onPanel.copy(alpha = 0.65f),
                0.21f
            )
        }
        drawCircle(if (orbit) secondary else contrastPanel, r * 0.088f, handCenter)
        drawCircle(if (orbit) ink else onContrastPanel, r * 0.032f, handCenter)
    }
}
