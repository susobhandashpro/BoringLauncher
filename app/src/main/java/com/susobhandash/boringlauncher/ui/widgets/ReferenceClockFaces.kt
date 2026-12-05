package com.susobhandash.boringlauncher.ui.widgets

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.susobhandash.boringlauncher.core.model.SurfaceStyle
import com.susobhandash.boringlauncher.R
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.ui.theme.withWallpaperShadow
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
    val tokens = BoringThemeTokens.surfaces
    val density = LocalDensity.current
    val locale = Locale.getDefault()
    val time = now.format(DateTimeFormatter.ofPattern(if (config.use24Hour) "HH:mm" else "h:mm", locale))
    val date = now.format(DateTimeFormatter.ofPattern("dd MMM", locale))
    val day = now.format(DateTimeFormatter.ofPattern("EEE", locale)).trimEnd('.')
    val period = if (config.use24Hour) "" else now.format(DateTimeFormatter.ofPattern("a", locale))
    val ink = tokens.contentOnOverlay
    val accent = MaterialTheme.colorScheme.primary
    val glassInk = tokens.style == SurfaceStyle.FROSTED
    val shadowStyle = MaterialTheme.typography.displayLarge.let { if (config.transparentBackground) it else it }

    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = if (previewMode) 6.dp else 14.dp,
        vertical = if (previewMode) 4.dp else 10.dp)) {
        // Fit the available footprint while honoring the user's text scale. Both preview
        // tiles and wide/short grid spans use the same composition and sizing rules.
        val fitScale = density.fontScale.coerceAtLeast(1f)
        val small = min(maxWidth.value * 0.065f, maxHeight.value * 0.14f).coerceIn(5f, 14f) / fitScale
        val subtitle = "$time${if (period.isEmpty()) "" else " $period"}  ·  $date"
        if (config.style == ClockStyle.OUTLINE_WEEKDAY) {
            val outlinedDay = day.uppercase(locale)
            val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create("sans-serif-thin", Typeface.NORMAL) } }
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
                // Leave an actual transparent opening through the letters, not a black strip.
                clipRect(bottom = center.y - gap / 2f) { drawIntoCanvas { it.nativeCanvas.drawText(outlinedDay, x, baseline, paint) } }
                clipRect(top = center.y + gap / 2f) { drawIntoCanvas { it.nativeCanvas.drawText(outlinedDay, x, baseline, paint) } }
            }
            Text(subtitle.uppercase(locale), color = ink, fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = small.sp, letterSpacing = (small * 0.12f).sp),
                maxLines = 1, modifier = Modifier.align(Alignment.Center))
        } else {
            val isDay = config.style == ClockStyle.BOLD_WEEKDAY || config.style == ClockStyle.SCRIPT_WEEKDAY
            val title = when (config.style) {
                ClockStyle.BOLD_WEEKDAY, ClockStyle.SCRIPT_WEEKDAY -> "$day."
                ClockStyle.SOFT_DIGITS -> time.replace(":", "")
                else -> time
            }
            val family = when (config.style) {
                ClockStyle.SCRIPT_WEEKDAY -> FontFamily.Cursive
                ClockStyle.SERIF_TIME -> FontFamily.Serif
                else -> roundedClockFont
            }
            val font = min(maxWidth.value / (title.length.coerceAtLeast(1) * if (isDay) 0.70f else 0.68f),
                maxHeight.value * 0.66f).coerceAtLeast(6f) / fitScale
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center,
                horizontalAlignment = if (config.style == ClockStyle.SOFT_DIGITS) Alignment.CenterHorizontally else Alignment.Start) {
                Text(title, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip,
                    color = if (config.style == ClockStyle.SOFT_DIGITS) lerp(ink, accent, 0.14f) else ink,
                    style = shadowStyle.copy(fontFamily = family, fontSize = font.sp, lineHeight = (font * 1.06f).sp,
                        letterSpacing = (if (config.style == ClockStyle.SOFT_DIGITS) -font * 0.075f else -font * 0.035f).sp,
                        fontFeatureSettings = "tnum"),
                    fontWeight = when (config.style) {
                        ClockStyle.SERIF_TIME, ClockStyle.SCRIPT_WEEKDAY -> FontWeight.Normal
                        else -> FontWeight.Black
                    })
                Text(if (isDay) subtitle else "$day, $date${if (period.isEmpty()) "" else "  ·  $period"}",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = small.sp, lineHeight = (small * 1.4f).sp),
                    color = ink.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-rounded", Typeface.BOLD)
    } }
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
                // Twelve overlapping soft lobes form a scalloped silhouette.
                repeat(12) { i ->
                    val a = (i * 30.0 - 90.0) * PI / 180.0
                    drawCircle(if (i % 3 == 0) contrastPanel else panel,
                        r * 0.30f, c + Offset(cos(a).toFloat(), sin(a).toFloat()) * (r * 0.77f))
                }
                drawCircle(panel, r * 0.87f, c)
                repeat(12) { i ->
                    rotate(i * 30f, c) {
                        drawRoundRect(if (i % 3 == 0) onPanel else onPanel.copy(alpha = 0.35f),
                            Offset(c.x - r * 0.032f, c.y - r * 0.85f), Size(r * 0.064f, r * 0.13f),
                            CornerRadius(r * 0.032f))
                    }
                }
                number("12", c + Offset(0f, -r * 0.48f), r * 0.30f, onPanel)
                number("6", c + Offset(0f, r * 0.53f), r * 0.26f, onPanel)
            }
            orbit -> {
                // Offset orbits and open arcs replace a conventional watch bezel.
                drawCircle(ink.copy(alpha = 0.045f), r * 0.80f, c)
                drawCircle(primary.copy(alpha = 0.24f), r, c, style = Stroke(r * 0.012f))
                drawArc(primary, 202f, 117f, false, c - Offset(r, r), Size(r * 2f, r * 2f),
                    style = Stroke(r * 0.10f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                drawArc(secondary, 21f, 86f, false, c - Offset(r * 0.78f, r * 0.78f), Size(r * 1.56f, r * 1.56f),
                    style = Stroke(r * 0.055f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                repeat(12) { i ->
                    val a = (i * 30.0 - 90.0) * PI / 180.0
                    drawCircle(ink.copy(alpha = 0.68f), r * if (i % 3 == 0) 0.034f else 0.014f,
                        c + Offset(cos(a).toFloat(), sin(a).toFloat()) * (r * 0.88f))
                }
                val a = (now.minute * 6.0 - 90) * PI / 180.0
                val satellite = c + Offset(cos(a).toFloat(), sin(a).toFloat()) * r
                drawCircle(secondary, r * 0.085f, satellite)
                drawCircle(onContrastPanel, r * 0.028f, satellite)
                number("12", c + Offset(r * 0.06f, -r * 0.56f), r * 0.28f, ink)
            }
            memphis -> {
                // A tilted rounded tile, contrasting colour disc, asymmetric numerals.
                rotate(-9f, c) {
                    drawRoundRect(panel, c - Offset(r * 0.84f, r * 0.90f), Size(r * 1.68f, r * 1.80f), CornerRadius(r * 0.36f))
                    drawRoundRect(contrastPanel, c + Offset(-r * 0.79f, r * 0.30f), Size(r * 0.65f, r * 0.48f), CornerRadius(r * 0.18f))
                }
                drawCircle(secondary, r * 0.23f, c + Offset(r * 0.72f, -r * 0.64f))
                drawArc(onPanel.copy(alpha = 0.45f), 60f, 180f, false,
                    c + Offset(-r * 0.83f, -r * 0.69f), Size(r * 0.38f, r * 0.38f), style = Stroke(r * 0.045f))
                number("12", c + Offset(-r * 0.11f, -r * 0.57f), r * 0.32f, onPanel, -8f)
                number("3", c + Offset(r * 0.57f, 0f), r * 0.40f, onPanel, 8f)
                number("6", c + Offset(r * 0.08f, r * 0.59f), r * 0.36f, onPanel, -5f)
                number("9", c + Offset(-r * 0.59f, r * 0.04f), r * 0.33f, onPanel, -12f)
            }
            else -> {
                // Oversized soft numerals on a split-colour face, almost poster-like.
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
            drawLine(color, handCenter - direction * (r * tail), handCenter + direction * (r * length),
                strokeWidth = r * width, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
        // Capsule hands, a coloured counterweight and a clean center make the face
        // playful without sacrificing the actual hour/minute indication.
        hand(hour, 30f, 0.43f, if (jelly) 0.14f else 0.10f, faceInk)
        hand(minute, 6f, 0.68f, if (jelly) 0.09f else 0.065f, faceInk.copy(alpha = 0.92f))
        if (!previewMode) hand(now.second.toFloat(), 6f, 0.76f, 0.014f, if (orbit) secondary else onPanel.copy(alpha = 0.65f), 0.21f)
        drawCircle(if (orbit) secondary else contrastPanel, r * 0.088f, handCenter)
        drawCircle(if (orbit) ink else onContrastPanel, r * 0.032f, handCenter)
    }
}
