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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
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
            val locale = LocalLocale.current.platformLocale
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
    val locale = LocalLocale.current.platformLocale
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
    val locale = LocalLocale.current.platformLocale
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
    val locale = LocalLocale.current.platformLocale
    val weekday = now.format(DateTimeFormatter.ofPattern("EEE", locale)).uppercase(locale)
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

/** Six new expressive analog faces: Heritage, Industrial, Kinetic Rings, Graphic Eclipse, Tech Skeleton & Tactical Radar. */
@Composable
internal fun ExtendedAnalogFace(
    style: ClockStyle,
    now: LocalDateTime,
    previewMode: Boolean,
    transparentBackground: Boolean
) {
    val tokens = BoringThemeTokens.surfaces
    val scheme = MaterialTheme.colorScheme
    val ink = tokens.contentOnOverlay
    val mutedInk = tokens.mutedOnOverlay
    val primary = scheme.primary
    val onPrimary = scheme.onPrimary
    val secondary = scheme.secondary
    val panel = scheme.primaryContainer
    val onPanel = scheme.onPrimaryContainer
    val contrastPanel = scheme.tertiaryContainer
    val onContrastPanel = scheme.onTertiaryContainer
    val quietEffects = BoringThemeTokens.reducedEffects

    val paint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        }
    }
    val locale = LocalLocale.current.platformLocale
    val dateShort = now.format(DateTimeFormatter.ofPattern("EEE d", locale)).uppercase(locale)
    val dayNum = now.format(DateTimeFormatter.ofPattern("dd", locale))

    Canvas(Modifier.fillMaxSize().padding(if (previewMode) 4.dp else 9.dp)) {
        val r = size.minDimension * 0.44f
        val c = center
        val minute = now.minute + now.second / 60f
        val hour = (now.hour % 12) + minute / 60f

        fun polar(angleDeg: Float, dist: Float): Offset {
            val rad = (angleDeg - 90f) * (PI / 180.0)
            return Offset(c.x + (dist * cos(rad)).toFloat(), c.y + (dist * sin(rad)).toFloat())
        }

        fun drawTextAt(label: String, at: Offset, textSize: Float, color: Color) {
            paint.textSize = textSize
            paint.color = color.toArgb()
            drawIntoCanvas {
                it.nativeCanvas.drawText(label, at.x, at.y - (paint.ascent() + paint.descent()) / 2f, paint)
            }
        }

        when (style) {
            ClockStyle.CUSHION_CHRONO -> {
                // Rounded-squircle heritage bezel + 6 o'clock small-seconds sub-dial + 3 o'clock date badge
                val bezelSize = r * 1.92f
                val bezelTopLeft = Offset(c.x - bezelSize / 2f, c.y - bezelSize / 2f)
                if (!transparentBackground) {
                    drawRoundRect(
                        color = if (tokens.style == SurfaceStyle.FLUID_EXPRESSIVE) {
                            tokens.cardContainer
                        } else {
                            tokens.badgeContainer.copy(alpha = 0.72f)
                        },
                        topLeft = bezelTopLeft,
                        size = Size(bezelSize, bezelSize),
                        cornerRadius = CornerRadius(r * 0.56f)
                    )
                }
                drawRoundRect(
                    color = primary.copy(alpha = 0.45f),
                    topLeft = bezelTopLeft,
                    size = Size(bezelSize, bezelSize),
                    cornerRadius = CornerRadius(r * 0.56f),
                    style = Stroke(width = r * 0.032f)
                )
                for (i in 0 until 12) {
                    val isCardinal = i % 3 == 0
                    val p1 = polar(i * 30f, r * if (isCardinal) 0.74f else 0.80f)
                    val p2 = polar(i * 30f, r * 0.88f)
                    drawLine(
                        color = if (isCardinal) primary else ink.copy(alpha = 0.65f),
                        start = p1,
                        end = p2,
                        strokeWidth = r * if (isCardinal) 0.055f else 0.028f,
                        cap = StrokeCap.Round
                    )
                }
                // Small-seconds sub-dial at 6 o'clock
                val subCenter = c + Offset(0f, r * 0.40f)
                val subR = r * 0.27f
                drawCircle(ink.copy(alpha = 0.08f), subR, subCenter)
                drawCircle(ink.copy(alpha = 0.28f), subR, subCenter, style = Stroke(r * 0.016f))
                for (q in 0 until 4) {
                    val rad = (q * 90.0 - 90.0) * PI / 180.0
                    drawCircle(
                        ink.copy(alpha = 0.65f),
                        r * 0.016f,
                        subCenter + Offset(cos(rad).toFloat(), sin(rad).toFloat()) * (subR * 0.74f)
                    )
                }
                if (!previewMode) {
                    val secRad = (now.second * 6.0 - 90.0) * PI / 180.0
                    drawLine(
                        color = primary,
                        start = subCenter,
                        end = subCenter + Offset(cos(secRad).toFloat(), sin(secRad).toFloat()) * (subR * 0.78f),
                        strokeWidth = r * 0.025f,
                        cap = StrokeCap.Round
                    )
                    // 3 o'clock date chip
                    val dateCenter = c + Offset(r * 0.47f, 0f)
                    drawRoundRect(
                        color = panel,
                        topLeft = dateCenter - Offset(r * 0.16f, r * 0.12f),
                        size = Size(r * 0.32f, r * 0.24f),
                        cornerRadius = CornerRadius(r * 0.07f)
                    )
                    drawTextAt(dayNum, dateCenter, r * 0.15f, onPanel)
                }
                // Lume capsule hands
                drawLine(ink, polar(hour * 30f + 180f, r * 0.12f), polar(hour * 30f, r * 0.46f), r * 0.095f, StrokeCap.Round)
                drawLine(primary, polar(hour * 30f + 180f, r * 0.04f), polar(hour * 30f, r * 0.36f), r * 0.032f, StrokeCap.Round)
                drawLine(ink, polar(minute * 6f + 180f, r * 0.14f), polar(minute * 6f, r * 0.70f), r * 0.068f, StrokeCap.Round)
                drawLine(primary, polar(minute * 6f + 180f, r * 0.04f), polar(minute * 6f, r * 0.58f), r * 0.024f, StrokeCap.Round)
                drawCircle(primary, r * 0.065f, c)
                drawCircle(onPrimary, r * 0.024f, c)
            }

            ClockStyle.RAMS_MINIMAL -> {
                // Braun / Dieter Rams industrial dial: crisp 60 ticks, stark hands, signature accent second needle
                val dialBg = when {
                    transparentBackground -> Color.Transparent
                    tokens.style == SurfaceStyle.FLUID_EXPRESSIVE -> tokens.cardContainer
                    else -> tokens.badgeContainer.copy(alpha = 0.60f)
                }
                if (dialBg != Color.Transparent) {
                    drawCircle(dialBg, r, c)
                }
                drawCircle(ink.copy(alpha = 0.22f), r, c, style = Stroke(r * 0.02f))
                for (i in 0 until 60) {
                    if (previewMode && i % 5 != 0) continue
                    val isHour = i % 5 == 0
                    val inner = r * if (isHour) 0.78f else 0.86f
                    drawLine(
                        color = if (isHour) ink else mutedInk.copy(alpha = 0.45f),
                        start = polar(i * 6f, inner),
                        end = polar(i * 6f, r * 0.92f),
                        strokeWidth = r * if (isHour) 0.036f else 0.014f,
                        cap = StrokeCap.Butt
                    )
                }
                if (!previewMode) {
                    drawTextAt(dateShort, c + Offset(0f, r * 0.42f), r * 0.135f, mutedInk)
                }
                val ramsAccent = if (tokens.style == com.susobhandash.boringlauncher.core.model.SurfaceStyle.NEON) {
                    primary
                } else {
                    Color(0xFFFF6D00)
                }
                drawLine(ink, polar(hour * 30f + 180f, r * 0.14f), polar(hour * 30f, r * 0.48f), r * 0.072f, StrokeCap.Round)
                drawLine(ink, polar(minute * 6f + 180f, r * 0.16f), polar(minute * 6f, r * 0.75f), r * 0.048f, StrokeCap.Round)
                if (!previewMode) {
                    drawLine(ramsAccent, polar(now.second * 6f + 180f, r * 0.22f), polar(now.second * 6f, r * 0.84f), r * 0.022f, StrokeCap.Round)
                }
                drawCircle(ramsAccent, r * 0.056f, c)
                drawCircle(ink, r * 0.018f, c)
            }

            ClockStyle.CHRONO_RINGS -> {
                // Handless concentric progress arcs for Minute (outer) & Hour (inner) + orbiting seconds dot
                val outerR = r * 0.86f
                val innerR = r * 0.62f
                drawCircle(ink.copy(alpha = 0.10f), outerR, c, style = Stroke(r * 0.11f))
                drawCircle(ink.copy(alpha = 0.10f), innerR, c, style = Stroke(r * 0.10f))
                val minSweep = (minute / 60f * 360f).coerceAtLeast(8f)
                val hrSweep = (hour / 12f * 360f).coerceAtLeast(8f)
                drawArc(
                    color = primary,
                    startAngle = -90f,
                    sweepAngle = minSweep,
                    useCenter = false,
                    topLeft = Offset(c.x - outerR, c.y - outerR),
                    size = Size(outerR * 2f, outerR * 2f),
                    style = Stroke(width = r * 0.11f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = secondary,
                    startAngle = -90f,
                    sweepAngle = hrSweep,
                    useCenter = false,
                    topLeft = Offset(c.x - innerR, c.y - innerR),
                    size = Size(innerR * 2f, innerR * 2f),
                    style = Stroke(width = r * 0.10f, cap = StrokeCap.Round)
                )
                // Active tip markers
                drawCircle(onPrimary, r * 0.032f, polar(minute * 6f, outerR))
                if (!previewMode) {
                    val secPos = polar(now.second * 6f, r * 0.99f)
                    drawCircle(primary, r * 0.042f, secPos)
                }
                drawTextAt(
                    String.format(locale, "%02d:%02d", now.hour, now.minute),
                    c + Offset(0f, -r * 0.05f),
                    r * 0.23f,
                    ink
                )
                if (!previewMode) {
                    drawTextAt(dateShort, c + Offset(0f, r * 0.21f), r * 0.125f, mutedInk)
                }
            }

            ClockStyle.ECLIPSE_DIAL -> {
                // Diagonal dual-tone split dial with high-contrast numerals
                val circlePath = Path().apply {
                    addOval(androidx.compose.ui.geometry.Rect(c.x - r, c.y - r, c.x + r, c.y + r))
                }
                clipPath(circlePath) {
                    drawCircle(panel, r, c)
                    val splitPath = Path().apply {
                        moveTo(c.x - r * 1.1f, c.y + r * 1.1f)
                        lineTo(c.x + r * 1.1f, c.y - r * 1.1f)
                        lineTo(c.x + r * 1.1f, c.y + r * 1.1f)
                        close()
                    }
                    drawPath(splitPath, contrastPanel)
                }
                drawCircle(primary.copy(alpha = 0.45f), r, c, style = Stroke(r * 0.022f))
                drawTextAt("12", c + Offset(0f, -r * 0.68f), r * 0.28f, onPanel)
                drawTextAt("3", c + Offset(r * 0.70f, 0f), r * 0.28f, onContrastPanel)
                drawTextAt("6", c + Offset(0f, r * 0.68f), r * 0.28f, onContrastPanel)
                drawTextAt("9", c + Offset(-r * 0.70f, 0f), r * 0.28f, onPanel)
                drawLine(onPanel, polar(hour * 30f + 180f, r * 0.12f), polar(hour * 30f, r * 0.46f), r * 0.088f, StrokeCap.Round)
                drawLine(primary, polar(minute * 6f + 180f, r * 0.14f), polar(minute * 6f, r * 0.70f), r * 0.058f, StrokeCap.Round)
                if (!previewMode) {
                    drawLine(onContrastPanel, polar(now.second * 6f + 180f, r * 0.18f), polar(now.second * 6f, r * 0.80f), r * 0.02f, StrokeCap.Round)
                }
                drawCircle(primary, r * 0.075f, c)
                drawCircle(onPrimary, r * 0.026f, c)
            }

            ClockStyle.SKELETON_PULSE -> {
                // Translucent layered balance wheel + gear rings + open-frame skeleton hands
                drawCircle(primary.copy(alpha = 0.28f), r * 0.94f, c, style = Stroke(r * 0.026f))
                drawCircle(
                    color = ink.copy(alpha = 0.26f),
                    radius = r * 0.66f,
                    center = c,
                    style = Stroke(
                        width = r * 0.05f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(r * 0.09f, r * 0.07f), 0f)
                    )
                )
                // Offset escapement balance ring at 7:30
                val balCenter = c + Offset(-r * 0.24f, r * 0.24f)
                val balR = r * 0.26f
                drawCircle(primary.copy(alpha = 0.18f), balR, balCenter)
                drawCircle(primary.copy(alpha = 0.70f), balR, balCenter, style = Stroke(r * 0.024f))
                val spokes = if (quietEffects) 0f else (now.second * 6f)
                for (s in 0 until 3) {
                    val rad = (spokes + s * 120f) * PI / 180.0
                    drawLine(
                        color = primary.copy(alpha = 0.65f),
                        start = balCenter,
                        end = balCenter + Offset(cos(rad).toFloat(), sin(rad).toFloat()) * (balR * 0.9f),
                        strokeWidth = r * 0.018f
                    )
                }
                for (i in 0 until 12) {
                    val p1 = polar(i * 30f, r * 0.78f)
                    val p2 = polar(i * 30f, r * 0.89f)
                    drawLine(
                        color = if (i % 3 == 0) primary else ink.copy(alpha = 0.55f),
                        start = p1,
                        end = p2,
                        strokeWidth = r * if (i % 3 == 0) 0.044f else 0.02f,
                        cap = StrokeCap.Round
                    )
                }
                // Skeletonized hands (outer shell + inner cutout)
                drawLine(ink, c, polar(hour * 30f, r * 0.50f), r * 0.095f, StrokeCap.Round)
                drawLine(tokens.cardContainer, polar(hour * 30f, r * 0.12f), polar(hour * 30f, r * 0.36f), r * 0.036f, StrokeCap.Round)
                drawLine(primary, c, polar(minute * 6f, r * 0.75f), r * 0.068f, StrokeCap.Round)
                drawLine(tokens.cardContainer, polar(minute * 6f, r * 0.14f), polar(minute * 6f, r * 0.58f), r * 0.024f, StrokeCap.Round)
                if (!previewMode) {
                    drawLine(secondary, polar(now.second * 6f + 180f, r * 0.20f), polar(now.second * 6f, r * 0.82f), r * 0.02f, StrokeCap.Round)
                }
                drawCircle(primary, r * 0.07f, c)
                drawCircle(onPrimary, r * 0.028f, c)
            }

            ClockStyle.RADAR_SWEEP -> {
                // Tactical concentric rings + trailing sweep wedge + crisp cardinal markers
                drawCircle(primary.copy(alpha = 0.10f), r * 0.95f, c)
                drawCircle(primary.copy(alpha = 0.34f), r * 0.95f, c, style = Stroke(r * 0.02f))
                drawCircle(ink.copy(alpha = 0.14f), r * 0.64f, c, style = Stroke(r * 0.014f))
                drawCircle(ink.copy(alpha = 0.14f), r * 0.34f, c, style = Stroke(r * 0.014f))
                drawLine(ink.copy(alpha = 0.12f), c - Offset(r * 0.9f, 0f), c + Offset(r * 0.9f, 0f), r * 0.01f)
                drawLine(ink.copy(alpha = 0.12f), c - Offset(0f, r * 0.9f), c + Offset(0f, r * 0.9f), r * 0.01f)

                val sweepLeadDeg = (if (previewMode) 60f else now.second * 6f) - 90f
                if (!quietEffects) {
                    rotate(degrees = sweepLeadDeg, pivot = c) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                0.0f to Color.Transparent,
                                0.80f to Color.Transparent,
                                1.0f to primary.copy(alpha = 0.34f),
                                center = c
                            ),
                            startAngle = -72f,
                            sweepAngle = 72f,
                            useCenter = true,
                            topLeft = c - Offset(r * 0.93f, r * 0.93f),
                            size = Size(r * 1.86f, r * 1.86f)
                        )
                    }
                }
                for (i in 0 until 12) {
                    drawCircle(
                        color = if (i % 3 == 0) primary else ink.copy(alpha = 0.45f),
                        radius = r * if (i % 3 == 0) 0.036f else 0.018f,
                        center = polar(i * 30f, r * 0.84f)
                    )
                }
                drawLine(ink, polar(hour * 30f + 180f, r * 0.10f), polar(hour * 30f, r * 0.48f), r * 0.082f, StrokeCap.Round)
                drawLine(ink.copy(alpha = 0.92f), polar(minute * 6f + 180f, r * 0.12f), polar(minute * 6f, r * 0.72f), r * 0.052f, StrokeCap.Round)
                if (!previewMode) {
                    drawLine(primary, c, polar(now.second * 6f, r * 0.90f), r * 0.024f, StrokeCap.Round)
                }
                drawCircle(primary, r * 0.068f, c)
                drawCircle(onPrimary, r * 0.025f, c)
            }

            else -> Unit
        }
    }
}
