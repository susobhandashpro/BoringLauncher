package com.susobhandash.boringlauncher.ui.widgets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.core.model.SurfaceStyle
import com.susobhandash.boringlauncher.ui.theme.FrostedGlassBackdropLayer
import com.susobhandash.boringlauncher.ui.theme.ProvideFrostedSurfaceContrast
import com.susobhandash.boringlauncher.ui.theme.rememberFrostedLayerState
import com.susobhandash.boringlauncher.ui.theme.rememberResolvedSurfaceTokensAndBrushes
import com.susobhandash.boringlauncher.ui.theme.rememberSurfaceBrushes
import org.json.JSONObject
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

enum class ClockStyle(
    val displayName: String,
    val vibeTag: String,
    val isAnalog: Boolean
) {
    // Digital styles
    EDITORIAL_BAR("Split Bar", "Minimal", false),
    SWISS_STACK("Big Stack", "Modern", false),
    NDOT_DIGITAL("NDot Matrix", "Nothing", false),
    RETRO_LCD("Retro 7-Seg", "Tacky", false),
    FUNKY_STICKER("Pop Sticker", "Funky", false),
    NEON_CYBER("Cyber HUD", "Cool", false),
    OUTLINE_WEEKDAY("Dayline", "Outline", false),
    BOLD_WEEKDAY("Bold Day", "Editorial", false),
    SOFT_DIGITS("Soft Digits", "Rounded", false),
    BUBBLE_TIME("Bubble Time", "Playful", false),
    SCRIPT_WEEKDAY("Handwritten", "Personal", false),

    // Analog styles
    CLASSIC_SWISS("Swiss Dial", "Modern", true),
    MINIMAL_DOT("Pure Dot", "Minimal", true),
    NDOT_DIAL("Glyph Dial", "Nothing", true),
    FUNKY_BAUHAUS("Bauhaus Pop", "Funky", true),
    RETRO_SUNBURST("Disco Gold", "Tacky", true),
    COOL_CHRONO("Aero Chrono", "Cool", true),
    GLASS_NUMERAL("Bold Dial", "Graphic", true),
    ORBIT_DIAL("Orbit Pop", "Kinetic", true),
    PETAL_DIAL("Jelly Bloom", "Funky", true),
    MEMPHIS_POP("Memphis Pop", "Playful", true),
    CUSHION_CHRONO("Cushion Chrono", "Heritage", true),
    RAMS_MINIMAL("Rams Dial", "Industrial", true),
    CHRONO_RINGS("Chrono Rings", "Kinetic", true),
    ECLIPSE_DIAL("Eclipse Dial", "Graphic", true),
    SKELETON_PULSE("Skeleton Pulse", "Tech", true),
    RADAR_SWEEP("Radar Sweep", "Tactical", true);

    companion object {
        val digitalStyles: List<ClockStyle> = entries.filter { !it.isAnalog }
        val analogStyles: List<ClockStyle> = entries.filter { it.isAnalog }

        fun resolve(name: String?, fallbackAnalog: Boolean): ClockStyle {
            val normalized = if (name == "SERIF_TIME") BUBBLE_TIME.name else name
            val found = normalized?.let { raw -> entries.firstOrNull { it.name == raw } }
            return when {
                found != null -> found
                fallbackAnalog -> CLASSIC_SWISS
                else -> EDITORIAL_BAR
            }
        }
    }
}

data class WidgetAppearanceConfig(
    val transparentBackground: Boolean = false,
    val useThemedBackground: Boolean = false
) {
    companion object {
        fun parse(raw: String?): WidgetAppearanceConfig {
            if (raw.isNullOrBlank()) return WidgetAppearanceConfig()
            return runCatching {
                val obj = JSONObject(raw)
                WidgetAppearanceConfig(
                    transparentBackground = obj.optBoolean("transparentBg", false),
                    useThemedBackground = obj.optBoolean("themedBg", false)
                )
            }.getOrDefault(WidgetAppearanceConfig())
        }

        fun withTransparentBackground(raw: String?, transparent: Boolean): String {
            val obj = if (raw.isNullOrBlank()) {
                JSONObject()
            } else {
                runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
            }
            obj.put("transparentBg", transparent)
            if (!transparent) {
                obj.put("themedBg", false)
            }
            return obj.toString()
        }

        fun withThemedBackground(raw: String?, themed: Boolean): String {
            val obj = if (raw.isNullOrBlank()) {
                JSONObject()
            } else {
                runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
            }
            obj.put("themedBg", themed)
            if (themed) {
                obj.put("transparentBg", true)
            }
            return obj.toString()
        }
    }
}

data class ClockWidgetConfig(
    val style: ClockStyle = ClockStyle.EDITORIAL_BAR,
    val use24Hour: Boolean = false,
    val transparentBackground: Boolean = false
) {
    val isAnalog: Boolean
        get() = style.isAnalog

    fun toJson(): String = JSONObject().apply {
        put("analog", style.isAnalog)
        put("use24h", use24Hour)
        put("style", style.name)
        put("transparentBg", transparentBackground)
    }.toString()

    companion object {
        fun parse(raw: String?): ClockWidgetConfig {
            if (raw.isNullOrBlank()) return ClockWidgetConfig()
            return runCatching {
                val obj = JSONObject(raw)
                val legacyAnalog = obj.optBoolean("analog", false)
                val style = ClockStyle.resolve(
                    name = if (obj.has("style")) obj.optString("style") else null,
                    fallbackAnalog = legacyAnalog
                )
                ClockWidgetConfig(
                    style = style,
                    use24Hour = obj.optBoolean("use24h", false),
                    transparentBackground = obj.optBoolean("transparentBg", false)
                )
            }.getOrDefault(ClockWidgetConfig())
        }
    }
}

@Composable
fun ClockFaceContent(
    config: ClockWidgetConfig,
    now: LocalDateTime,
    isMoveSource: Boolean = false,
    previewMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isGlassBacked = !config.transparentBackground && config.style !in listOf(
        ClockStyle.RETRO_LCD,
        ClockStyle.FUNKY_STICKER,
        ClockStyle.NEON_CYBER,
        ClockStyle.RETRO_SUNBURST,
        ClockStyle.COOL_CHRONO
    )
    val frostedState = if (isGlassBacked) rememberFrostedLayerState() else null
    val (tokens, brushes) = rememberResolvedSurfaceTokensAndBrushes(frostedState)
    val outerShape = RoundedCornerShape(if (previewMode) 16.dp else 24.dp)

    val containerBgModifier = when {
        config.transparentBackground -> Modifier.background(Color.Transparent)
        config.style == ClockStyle.RETRO_LCD -> Modifier.background(Color(0xFF1F241D))
        config.style == ClockStyle.FUNKY_STICKER -> Modifier.background(
            Brush.linearGradient(
                listOf(
                    MaterialTheme.colorScheme.secondaryContainer,
                    MaterialTheme.colorScheme.primaryContainer
                )
            )
        )
        config.style == ClockStyle.NEON_CYBER -> Modifier.background(Color(0xFF0A0F17))
        config.style == ClockStyle.MINIMAL_DOT -> Modifier.background(tokens.cardContainer.copy(alpha = 0.25f))
        config.style == ClockStyle.RETRO_SUNBURST -> Modifier.background(
            Brush.radialGradient(
                listOf(Color(0xFF4A3412), Color(0xFF231709))
            )
        )
        config.style == ClockStyle.COOL_CHRONO -> Modifier.background(Color(0xFF101820))
        else -> Modifier.background(brushes.cardFill)
    }

    val containerBorderColor = when {
        isMoveSource -> MaterialTheme.colorScheme.primary
        config.transparentBackground -> Color.Transparent
        config.style == ClockStyle.RETRO_LCD -> Color(0xFF6B7B61)
        config.style == ClockStyle.FUNKY_STICKER -> MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.55f)
        config.style == ClockStyle.NEON_CYBER -> Color(0xFF00F0FF).copy(alpha = 0.65f)
        config.style == ClockStyle.RETRO_SUNBURST -> Color(0xFFFFD54F).copy(alpha = 0.65f)
        config.style == ClockStyle.COOL_CHRONO -> Color(0xFF56C596).copy(alpha = 0.5f)
        else -> Color.Transparent
    }

    val containerBorderModifier = when {
        isMoveSource -> Modifier.border(2.dp, MaterialTheme.colorScheme.primary, outerShape)
        config.transparentBackground -> Modifier
        config.style == ClockStyle.MINIMAL_DOT -> Modifier
        containerBorderColor != Color.Transparent -> Modifier.border(1.3.dp, containerBorderColor, outerShape)
        else -> Modifier.border(1.dp, brushes.cardBorder, outerShape)
    }

    Box(
        modifier = modifier
            .clip(outerShape)
            .then(containerBgModifier)
            .then(containerBorderModifier)
    ) {
        if (frostedState != null) {
            FrostedGlassBackdropLayer(
                modifier = Modifier.matchParentSize(),
                panel = true,
                state = frostedState
            )
        }
        val clockContent: @Composable () -> Unit = {
            when (config.style) {
                ClockStyle.EDITORIAL_BAR -> DigitalEditorialBarFace(now, config.use24Hour, previewMode)
                ClockStyle.SWISS_STACK -> DigitalSwissStackFace(now, config.use24Hour, previewMode)
                ClockStyle.NDOT_DIGITAL -> DigitalNDotMatrixFace(now, config.use24Hour, previewMode)
                ClockStyle.RETRO_LCD -> DigitalRetroLcdFace(now, config.use24Hour, previewMode)
                ClockStyle.FUNKY_STICKER -> DigitalFunkyStickerFace(now, config.use24Hour, previewMode)
                ClockStyle.NEON_CYBER -> DigitalNeonCyberFace(now, config.use24Hour, previewMode)
                ClockStyle.OUTLINE_WEEKDAY, ClockStyle.BOLD_WEEKDAY, ClockStyle.SOFT_DIGITS,
                ClockStyle.BUBBLE_TIME, ClockStyle.SCRIPT_WEEKDAY -> ReferenceDigitalFace(config, now, previewMode)

                ClockStyle.CLASSIC_SWISS -> AnalogClassicSwissFace(now, previewMode, config.transparentBackground)
                ClockStyle.MINIMAL_DOT -> AnalogMinimalDotFace(now)
                ClockStyle.NDOT_DIAL -> AnalogNDotGlyphDialFace(now, previewMode)
                ClockStyle.FUNKY_BAUHAUS -> AnalogBauhausFace(now, previewMode)
                ClockStyle.RETRO_SUNBURST -> AnalogRetroSunburstFace(now)
                ClockStyle.COOL_CHRONO -> AnalogAeroChronoFace(now, previewMode)
                ClockStyle.GLASS_NUMERAL, ClockStyle.ORBIT_DIAL, ClockStyle.PETAL_DIAL, ClockStyle.MEMPHIS_POP -> ReferenceAnalogFace(config.style, now, previewMode)
                ClockStyle.CUSHION_CHRONO, ClockStyle.RAMS_MINIMAL, ClockStyle.CHRONO_RINGS,
                ClockStyle.ECLIPSE_DIAL, ClockStyle.SKELETON_PULSE, ClockStyle.RADAR_SWEEP ->
                    ExtendedAnalogFace(config.style, now, previewMode, config.transparentBackground)
            }
        }
        if (frostedState != null) {
            ProvideFrostedSurfaceContrast(frostedState.plan, clockContent)
        } else {
            clockContent()
        }
    }
}

@Composable
private fun DigitalEditorialBarFace(
    now: LocalDateTime,
    use24Hour: Boolean,
    previewMode: Boolean
) {
    val tokens = BoringThemeTokens.surfaces
    val timePattern = if (use24Hour) "HH:mm" else "h:mm"
    val amPm = if (use24Hour) "" else now.format(DateTimeFormatter.ofPattern("a"))
    val timeText = now.format(DateTimeFormatter.ofPattern(timePattern))
    val dayText = now.format(DateTimeFormatter.ofPattern(if (previewMode) "EEE" else "EEEE"))
    val dateText = now.format(DateTimeFormatter.ofPattern("d MMM"))

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (previewMode) 8.dp else 14.dp, vertical = if (previewMode) 6.dp else 10.dp)
    ) {
        val scaledTimeSp = if (previewMode) {
            16f
        } else {
            min(maxWidth.value * 0.21f, maxHeight.value * 0.44f).coerceIn(22f, 64f)
        }
        val scaledDateSp = if (previewMode) 11f else (scaledTimeSp * 0.42f).coerceIn(11f, 18f)
        val barHeight = if (previewMode) 22.dp else (maxHeight * 0.56f).coerceIn(30.dp, 88.dp)

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(if (previewMode) 2.5.dp else 3.5.dp)
                    .height(barHeight)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Spacer(modifier = Modifier.width(if (previewMode) 7.dp else 12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = timeText,
                        style = (if (previewMode) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineMedium).copy(
                            fontSize = scaledTimeSp.sp,
                            lineHeight = (scaledTimeSp * 1.08f).sp,
                            fontFeatureSettings = "tnum",
                            letterSpacing = (-0.5).sp
                        ),
                        color = tokens.contentOnOverlay,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    if (amPm.isNotEmpty() && !previewMode) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = amPm,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = (scaledDateSp * 0.85f).coerceIn(10f, 15f).sp
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "$dayText • $dateText",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = scaledDateSp.sp),
                    color = tokens.mutedOnOverlay,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DigitalSwissStackFace(
    now: LocalDateTime,
    use24Hour: Boolean,
    previewMode: Boolean
) {
    val tokens = BoringThemeTokens.surfaces
    val hourText = now.format(DateTimeFormatter.ofPattern(if (use24Hour) "HH" else "hh"))
    val minText = now.format(DateTimeFormatter.ofPattern("mm"))
    val dateTag = now.format(DateTimeFormatter.ofPattern("EEE d"))

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (previewMode) 8.dp else 14.dp, vertical = if (previewMode) 6.dp else 10.dp)
    ) {
        val compact = previewMode || maxHeight < 92.dp
        if (compact) {
            val compactSp = if (previewMode) 20f else min(maxWidth.value * 0.22f, maxHeight.value * 0.48f).coerceIn(22f, 44f)
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = hourText,
                        style = (if (previewMode) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineLarge).copy(
                            fontSize = compactSp.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = minText,
                        style = (if (previewMode) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineLarge).copy(
                            fontSize = compactSp.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = tokens.contentOnOverlay,
                        fontWeight = FontWeight.Light,
                        modifier = Modifier.padding(start = 2.dp)
                    )
                }
                if (!previewMode) {
                    Text(
                        text = dateTag.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.mutedOnOverlay,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp
                    )
                }
            }
        } else {
            val stackSp = min(maxWidth.value * 0.34f, maxHeight.value * 0.36f).coerceIn(28f, 76f)
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = hourText,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = stackSp.sp,
                        lineHeight = (stackSp * 0.96f).sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Black
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = minText,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = stackSp.sp,
                            lineHeight = (stackSp * 0.96f).sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = tokens.contentOnOverlay,
                        fontWeight = FontWeight.Light
                    )
                    Text(
                        text = dateTag.uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = (stackSp * 0.28f).coerceIn(11f, 18f).sp
                        ),
                        color = tokens.mutedOnOverlay,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DigitalRetroLcdFace(
    now: LocalDateTime,
    use24Hour: Boolean,
    previewMode: Boolean
) {
    val lcdBg = Color(0xFFA7B992)
    val lcdInk = Color(0xFF1A2416)
    val lcdGhost = Color(0xFF1A2416).copy(alpha = 0.10f)

    val hourVal = if (use24Hour) now.hour else {
        val h = now.hour % 12
        if (h == 0) 12 else h
    }
    val d0 = if (hourVal >= 10) hourVal / 10 else if (use24Hour) 0 else -1
    val d1 = hourVal % 10
    val d2 = now.minute / 10
    val d3 = now.minute % 10
    val amPm = if (use24Hour) "24H" else if (now.hour < 12) "AM" else "PM"
    val dateLabel = now.format(DateTimeFormatter.ofPattern("EEE dd-MM")).uppercase()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(if (previewMode) 5.dp else 9.dp)
            .clip(RoundedCornerShape(if (previewMode) 10.dp else 14.dp))
            .background(lcdBg)
            .border(1.5.dp, Color(0xFF47543F), RoundedCornerShape(if (previewMode) 10.dp else 14.dp))
            .padding(horizontal = if (previewMode) 6.dp else 10.dp, vertical = if (previewMode) 5.dp else 8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (!previewMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = amPm,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = lcdInk,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = lcdInk,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = if (previewMode) 2.dp else 4.dp)
            ) {
                val totalW = size.width
                val h = size.height
                val digitW = (totalW * 0.19f).coerceAtMost(h * 0.62f)
                val gap = digitW * 0.22f
                val colonW = digitW * 0.35f
                val groupW = digitW * 4f + gap * 3f + colonW
                var x = (totalW - groupW) / 2f
                val segThick = (digitW * 0.18f).coerceAtLeast(2f)

                drawSevenSegmentDigit(d0, Offset(x, 0f), digitW, h, segThick, lcdInk, lcdGhost)
                x += digitW + gap
                drawSevenSegmentDigit(d1, Offset(x, 0f), digitW, h, segThick, lcdInk, lcdGhost)
                x += digitW + gap * 0.5f

                // Retro blinking/solid colon dots
                val colonX = x + colonW * 0.3f
                drawRect(
                    color = lcdInk,
                    topLeft = Offset(colonX, h * 0.30f),
                    size = Size(segThick, segThick)
                )
                drawRect(
                    color = lcdInk,
                    topLeft = Offset(colonX, h * 0.64f),
                    size = Size(segThick, segThick)
                )

                x += colonW + gap * 0.5f
                drawSevenSegmentDigit(d2, Offset(x, 0f), digitW, h, segThick, lcdInk, lcdGhost)
                x += digitW + gap
                drawSevenSegmentDigit(d3, Offset(x, 0f), digitW, h, segThick, lcdInk, lcdGhost)
            }
        }
    }
}

private fun DrawScope.drawSevenSegmentDigit(
    digit: Int,
    topLeft: Offset,
    w: Float,
    h: Float,
    t: Float,
    ink: Color,
    ghost: Color
) {
    // Segments: a(top), b(top-right), c(bot-right), d(bot), e(bot-left), f(top-left), g(mid)
    val mask = when (digit) {
        0 -> 0b1111110
        1 -> 0b0110000
        2 -> 0b1101101
        3 -> 0b1111001
        4 -> 0b0110011
        5 -> 0b1011011
        6 -> 0b1011111
        7 -> 0b1110000
        8 -> 0b1111111
        9 -> 0b1111011
        else -> 0
    }
    val x = topLeft.x
    val y = topLeft.y
    val midY = y + h / 2f
    val pad = t * 0.45f

    fun segColor(bit: Int): Color = if ((mask and (1 shl bit)) != 0) ink else ghost

    // a (bit 6)
    drawRoundRect(segColor(6), Offset(x + pad, y), Size((w - 2 * pad).coerceAtLeast(1f), t), CornerRadius(t / 2f))
    // d (bit 3)
    drawRoundRect(segColor(3), Offset(x + pad, y + h - t), Size((w - 2 * pad).coerceAtLeast(1f), t), CornerRadius(t / 2f))
    // g (bit 0)
    drawRoundRect(segColor(0), Offset(x + pad, midY - t / 2f), Size((w - 2 * pad).coerceAtLeast(1f), t), CornerRadius(t / 2f))

    val halfH = ((h - 3 * t) / 2f).coerceAtLeast(1f)
    // f (bit 1 - top left)
    drawRoundRect(segColor(1), Offset(x, y + t * 0.7f), Size(t, halfH), CornerRadius(t / 2f))
    // b (bit 5 - top right)
    drawRoundRect(segColor(5), Offset(x + w - t, y + t * 0.7f), Size(t, halfH), CornerRadius(t / 2f))
    // e (bit 2 - bottom left)
    drawRoundRect(segColor(2), Offset(x, midY + t * 0.35f), Size(t, halfH), CornerRadius(t / 2f))
    // c (bit 4 - bottom right)
    drawRoundRect(segColor(4), Offset(x + w - t, midY + t * 0.35f), Size(t, halfH), CornerRadius(t / 2f))
}

@Composable
private fun DigitalFunkyStickerFace(
    now: LocalDateTime,
    use24Hour: Boolean,
    previewMode: Boolean
) {
    val hourText = now.format(DateTimeFormatter.ofPattern(if (use24Hour) "HH" else "hh"))
    val minText = now.format(DateTimeFormatter.ofPattern("mm"))
    val dayBadge = now.format(DateTimeFormatter.ofPattern("EEE d")).uppercase()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (previewMode) 6.dp else 12.dp, vertical = if (previewMode) 4.dp else 8.dp),
        contentAlignment = Alignment.Center
    ) {
        val stickerSp = if (previewMode) {
            16f
        } else {
            min(maxWidth.value * 0.18f, maxHeight.value * 0.40f).coerceIn(22f, 54f)
        }
        val padH = if (previewMode) 7.dp else (stickerSp * 0.44f).dp
        val padV = if (previewMode) 3.dp else (stickerSp * 0.22f).dp

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (previewMode) 4.dp else 8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(if (previewMode) 10.dp else 14.dp),
                color = MaterialTheme.colorScheme.primary,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)),
                modifier = Modifier.rotate(-5f)
            ) {
                Text(
                    text = hourText,
                    style = (if (previewMode) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineMedium).copy(
                        fontSize = stickerSp.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = padH, vertical = padV)
                )
            }

            Surface(
                shape = RoundedCornerShape(if (previewMode) 10.dp else 14.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)),
                modifier = Modifier.rotate(4f)
            ) {
                Text(
                    text = minText,
                    style = (if (previewMode) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineMedium).copy(
                        fontSize = stickerSp.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = padH, vertical = padV)
                )
            }
        }

        if (!previewMode) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .rotate(3f)
            ) {
                Text(
                    text = dayBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun DigitalNeonCyberFace(
    now: LocalDateTime,
    use24Hour: Boolean,
    previewMode: Boolean
) {
    val neonCyan = Color(0xFF00F0FF)
    val neonPink = Color(0xFFFF3D9A)
    val pattern = if (use24Hour) "HH:mm" else "h:mm"
    val timeText = now.format(DateTimeFormatter.ofPattern(pattern))
    val amPm = if (use24Hour) "24H" else now.format(DateTimeFormatter.ofPattern("a"))
    val dateHud = now.format(DateTimeFormatter.ofPattern("EEE // dd.MM")).uppercase()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(if (previewMode) 6.dp else 12.dp)
    ) {
        val cyberSp = if (previewMode) {
            16f
        } else {
            min(maxWidth.value * 0.21f, maxHeight.value * 0.44f).coerceIn(22f, 58f)
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bracketLen = min(size.width, size.height) * 0.22f
            val sw = 1.6.dp.toPx()
            // Top-left cyan bracket
            drawLine(neonCyan, Offset.Zero, Offset(bracketLen, 0f), strokeWidth = sw)
            drawLine(neonCyan, Offset.Zero, Offset(0f, bracketLen), strokeWidth = sw)
            // Bottom-right pink bracket
            drawLine(neonPink, Offset(size.width, size.height), Offset(size.width - bracketLen, size.height), strokeWidth = sw)
            drawLine(neonPink, Offset(size.width, size.height), Offset(size.width, size.height - bracketLen), strokeWidth = sw)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (previewMode) 4.dp else 8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = timeText,
                    style = (if (previewMode) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineMedium).copy(
                        fontSize = cyberSp.sp,
                        fontFamily = FontFamily.Monospace,
                        fontFeatureSettings = "tnum"
                    ),
                    color = neonCyan,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                if (!previewMode) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = amPm,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = (cyberSp * 0.34f).coerceIn(10f, 16f).sp,
                            fontFamily = FontFamily.Monospace
                        ),
                        color = neonPink,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }
            if (!previewMode) {
                Text(
                    text = "SYS // $dateHud",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = (cyberSp * 0.34f).coerceIn(10f, 15f).sp,
                        fontFamily = FontFamily.Monospace
                    ),
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AnalogClassicSwissFace(
    now: LocalDateTime,
    previewMode: Boolean,
    transparentBackground: Boolean = false
) {
    val tokens = BoringThemeTokens.surfaces
    val accent = MaterialTheme.colorScheme.primary
    val dateText = now.format(DateTimeFormatter.ofPattern("EEE d"))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(if (previewMode) 6.dp else 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            if (!transparentBackground) {
                drawCircle(
                    color = if (tokens.style == SurfaceStyle.FLUID_EXPRESSIVE) {
                        tokens.cardContainer
                    } else {
                        tokens.badgeContainer.copy(alpha = 0.55f)
                    },
                    radius = radius - 1.dp.toPx(),
                    center = center
                )
            }
            drawCircle(
                color = tokens.cardBorder,
                radius = radius - 1.5.dp.toPx(),
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )

            for (i in 0 until 60) {
                val isHour = i % 5 == 0
                val isQuarter = i % 15 == 0
                if (previewMode && !isHour) continue
                val angleRad = (i * 6.0 - 90.0) * (PI / 180.0)
                val innerR = when {
                    isQuarter -> radius * 0.76f
                    isHour -> radius * 0.82f
                    else -> radius * 0.87f
                }
                val outerR = radius * 0.92f
                drawLine(
                    color = when {
                        isQuarter -> tokens.contentOnOverlay.copy(alpha = 0.85f)
                        isHour -> tokens.mutedOnOverlay.copy(alpha = 0.7f)
                        else -> tokens.mutedOnOverlay.copy(alpha = 0.25f)
                    },
                    start = Offset(
                        center.x + (innerR * cos(angleRad)).toFloat(),
                        center.y + (innerR * sin(angleRad)).toFloat()
                    ),
                    end = Offset(
                        center.x + (outerR * cos(angleRad)).toFloat(),
                        center.y + (outerR * sin(angleRad)).toFloat()
                    ),
                    strokeWidth = if (isQuarter) 2.dp.toPx() else if (isHour) 1.4.dp.toPx() else 0.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            drawStandardHands(
                now = now,
                radius = radius,
                center = center,
                hourColor = tokens.contentOnOverlay,
                minuteColor = tokens.contentOnOverlay,
                secondColor = accent,
                centerCapBg = tokens.cardContainer,
                previewMode = previewMode
            )
        }

        if (!previewMode) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = tokens.badgeContainer.copy(alpha = 0.88f),
                modifier = Modifier.align(Alignment.BottomEnd)
            ) {
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.badgeContent,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun AnalogMinimalDotFace(now: LocalDateTime) {
    val tokens = BoringThemeTokens.surfaces
    val primary = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                color = tokens.cardBorder.copy(alpha = 0.7f),
                radius = radius - 1.dp.toPx(),
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // Four quiet cardinal dots only
            for (q in 0 until 4) {
                val angleRad = (q * 90.0 - 90.0) * (PI / 180.0)
                val dotR = radius * 0.84f
                drawCircle(
                    color = if (q == 0) primary else tokens.contentOnOverlay.copy(alpha = 0.6f),
                    radius = if (q == 0) 2.6.dp.toPx() else 1.8.dp.toPx(),
                    center = Offset(
                        center.x + (dotR * cos(angleRad)).toFloat(),
                        center.y + (dotR * sin(angleRad)).toFloat()
                    )
                )
            }

            val minute = now.minute + now.second / 60f
            val hour = (now.hour % 12) + minute / 60f
            val hourAngle = (hour * 30.0 - 90.0) * (PI / 180.0)
            val minuteAngle = (minute * 6.0 - 90.0) * (PI / 180.0)

            drawLine(
                color = tokens.contentOnOverlay,
                start = center,
                end = Offset(
                    center.x + (radius * 0.46f * cos(hourAngle)).toFloat(),
                    center.y + (radius * 0.46f * sin(hourAngle)).toFloat()
                ),
                strokeWidth = 3.6.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = primary,
                start = center,
                end = Offset(
                    center.x + (radius * 0.72f * cos(minuteAngle)).toFloat(),
                    center.y + (radius * 0.72f * sin(minuteAngle)).toFloat()
                ),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(color = tokens.contentOnOverlay, radius = 3.dp.toPx(), center = center)
        }
    }
}

@Composable
private fun AnalogBauhausFace(now: LocalDateTime, previewMode: Boolean) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = Color(0xFFFFB300)
    val popRed = Color(0xFFFF5252)
    val ink = MaterialTheme.colorScheme.onSurface

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(if (previewMode) 5.dp else 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Playful Bauhaus quadrant color blocks
            drawArc(
                color = primary.copy(alpha = 0.22f),
                startAngle = -90f,
                sweepAngle = 90f,
                useCenter = true,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f)
            )
            drawArc(
                color = secondary.copy(alpha = 0.22f),
                startAngle = 90f,
                sweepAngle = 90f,
                useCenter = true,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f)
            )

            // 12 o'clock triangle, 3 & 9 squares, 6 circle
            val markerR = radius * 0.78f
            val tri = Path().apply {
                val ty = center.y - markerR
                val s = 4.dp.toPx()
                moveTo(center.x, ty - s)
                lineTo(center.x - s, ty + s)
                lineTo(center.x + s, ty + s)
                close()
            }
            drawPath(tri, color = popRed)

            val sq = 5.dp.toPx()
            drawRect(primary, Offset(center.x + markerR - sq / 2f, center.y - sq / 2f), Size(sq, sq))
            drawRect(primary, Offset(center.x - markerR - sq / 2f, center.y - sq / 2f), Size(sq, sq))
            drawCircle(secondary, radius = 3.dp.toPx(), center = Offset(center.x, center.y + markerR))

            drawStandardHands(
                now = now,
                radius = radius,
                center = center,
                hourColor = ink,
                minuteColor = primary,
                secondColor = popRed,
                centerCapBg = secondary,
                previewMode = previewMode
            )
        }
    }
}

@Composable
private fun AnalogRetroSunburstFace(now: LocalDateTime) {
    val gold = Color(0xFFFFD54F)
    val amber = Color(0xFFFFA000)
    val cream = Color(0xFFFFF8E1)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Radial 70s starburst rays
            for (i in 0 until 24) {
                val angle = (i * 15.0) * (PI / 180.0)
                val inner = radius * 0.25f
                val outer = if (i % 2 == 0) radius * 0.94f else radius * 0.74f
                drawLine(
                    color = if (i % 2 == 0) gold.copy(alpha = 0.55f) else amber.copy(alpha = 0.35f),
                    start = Offset(center.x + (inner * cos(angle)).toFloat(), center.y + (inner * sin(angle)).toFloat()),
                    end = Offset(center.x + (outer * cos(angle)).toFloat(), center.y + (outer * sin(angle)).toFloat()),
                    strokeWidth = if (i % 2 == 0) 2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            drawCircle(
                color = gold,
                radius = radius - 1.dp.toPx(),
                center = center,
                style = Stroke(width = 1.6.dp.toPx())
            )

            drawStandardHands(
                now = now,
                radius = radius,
                center = center,
                hourColor = gold,
                minuteColor = cream,
                secondColor = Color(0xFFFF7043),
                centerCapBg = Color(0xFF3E2723),
                previewMode = false
            )
        }
    }
}

@Composable
private fun AnalogAeroChronoFace(now: LocalDateTime, previewMode: Boolean) {
    val teal = Color(0xFF56C596)
    val dialRing = Color(0xFF7BE495).copy(alpha = 0.4f)
    val handWhite = Color(0xFFF1F7FA)
    val dayNumber = now.format(DateTimeFormatter.ofPattern("dd"))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(if (previewMode) 5.dp else 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                color = dialRing,
                radius = radius * 0.94f,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
            // Technical inner reticle lines
            drawLine(
                color = teal.copy(alpha = 0.16f),
                start = Offset(center.x - radius * 0.5f, center.y),
                end = Offset(center.x + radius * 0.5f, center.y),
                strokeWidth = 0.8.dp.toPx()
            )
            drawLine(
                color = teal.copy(alpha = 0.16f),
                start = Offset(center.x, center.y - radius * 0.5f),
                end = Offset(center.x, center.y + radius * 0.5f),
                strokeWidth = 0.8.dp.toPx()
            )

            for (i in 0 until 12) {
                val angleRad = (i * 30.0 - 90.0) * (PI / 180.0)
                val innerR = if (i % 3 == 0) radius * 0.72f else radius * 0.80f
                val outerR = radius * 0.90f
                drawLine(
                    color = if (i == 0) teal else handWhite.copy(alpha = 0.85f),
                    start = Offset(center.x + (innerR * cos(angleRad)).toFloat(), center.y + (innerR * sin(angleRad)).toFloat()),
                    end = Offset(center.x + (outerR * cos(angleRad)).toFloat(), center.y + (outerR * sin(angleRad)).toFloat()),
                    strokeWidth = if (i % 3 == 0) 2.2.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            drawStandardHands(
                now = now,
                radius = radius,
                center = center,
                hourColor = handWhite,
                minuteColor = teal,
                secondColor = Color(0xFFFFB74D),
                centerCapBg = Color(0xFF101820),
                previewMode = previewMode
            )
        }

        if (!previewMode) {
            Surface(
                shape = RoundedCornerShape(5.dp),
                color = Color(0xFF1B2B38),
                border = BorderStroke(0.8.dp, teal.copy(alpha = 0.7f)),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = (-10).dp)
            ) {
                Text(
                    text = dayNumber,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontFeatureSettings = "tnum"
                    ),
                    color = teal,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
    }
}

private fun DrawScope.drawStandardHands(
    now: LocalDateTime,
    radius: Float,
    center: Offset,
    hourColor: Color,
    minuteColor: Color,
    secondColor: Color,
    centerCapBg: Color,
    previewMode: Boolean
) {
    val minute = now.minute + now.second / 60f
    val hour = (now.hour % 12) + minute / 60f
    val hourAngle = (hour * 30.0 - 90.0) * (PI / 180.0)
    val minuteAngle = (minute * 6.0 - 90.0) * (PI / 180.0)
    val secondAngle = (now.second * 6.0 - 90.0) * (PI / 180.0)

    drawLine(
        color = hourColor,
        start = center,
        end = Offset(
            center.x + (radius * 0.48f * cos(hourAngle)).toFloat(),
            center.y + (radius * 0.48f * sin(hourAngle)).toFloat()
        ),
        strokeWidth = if (previewMode) 2.2.dp.toPx() else 3.2.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = minuteColor,
        start = center,
        end = Offset(
            center.x + (radius * 0.72f * cos(minuteAngle)).toFloat(),
            center.y + (radius * 0.72f * sin(minuteAngle)).toFloat()
        ),
        strokeWidth = if (previewMode) 1.5.dp.toPx() else 2.2.dp.toPx(),
        cap = StrokeCap.Round
    )
    if (!previewMode) {
        drawLine(
            color = secondColor,
            start = Offset(
                center.x - (radius * 0.16f * cos(secondAngle)).toFloat(),
                center.y - (radius * 0.16f * sin(secondAngle)).toFloat()
            ),
            end = Offset(
                center.x + (radius * 0.78f * cos(secondAngle)).toFloat(),
                center.y + (radius * 0.78f * sin(secondAngle)).toFloat()
            ),
            strokeWidth = 1.2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
    drawCircle(color = secondColor, radius = if (previewMode) 2.5.dp.toPx() else 3.5.dp.toPx(), center = center)
    drawCircle(color = centerCapBg, radius = if (previewMode) 1.dp.toPx() else 1.3.dp.toPx(), center = center)
}

/** Iconic Nothing-inspired digital dot-matrix clock with red pulse colon & technical date line. */
@Composable
private fun DigitalNDotMatrixFace(
    now: LocalDateTime,
    use24Hour: Boolean,
    previewMode: Boolean
) {
    val tokens = BoringThemeTokens.surfaces
    val displayFont = com.susobhandash.boringlauncher.ui.theme.DotoFontFamily
    val monoFont = com.susobhandash.boringlauncher.ui.theme.SpaceMonoFontFamily
    val nothingRed = Color(0xFFD71921)
    val ink = tokens.contentOnOverlay
    val muted = tokens.mutedOnOverlay
    val hourStr = now.format(DateTimeFormatter.ofPattern(if (use24Hour) "HH" else "hh"))
    val minStr = now.format(DateTimeFormatter.ofPattern("mm"))
    val dateStr = now.format(DateTimeFormatter.ofPattern("EEE · dd MMM")).uppercase()
    val period = if (use24Hour) "24H" else now.format(DateTimeFormatter.ofPattern("a")).uppercase()
    val showRedColon = (now.second % 2 == 0) || previewMode

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (previewMode) 8.dp else 14.dp, vertical = if (previewMode) 6.dp else 10.dp)
    ) {
        val wide = maxWidth >= maxHeight * 1.45f
        val digitSp = if (wide) {
            min(maxHeight.value * 0.56f, maxWidth.value * 0.24f).coerceIn(22f, 76f).sp
        } else {
            min(maxHeight.value * 0.34f, maxWidth.value * 0.42f).coerceIn(20f, 64f).sp
        }
        val metaSp = (digitSp.value * 0.21f).coerceIn(8f, 12f).sp

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = if (wide) Alignment.Start else Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(if (previewMode) 5.dp else 6.dp)
                        .clip(CircleShape)
                        .background(nothingRed)
                )
                Text(
                    text = dateStr,
                    color = muted,
                    fontFamily = monoFont,
                    fontSize = metaSp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.2.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (wide) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = hourStr,
                        color = ink,
                        fontFamily = displayFont,
                        fontSize = digitSp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy((digitSp.value * 0.14f).dp),
                        modifier = Modifier.padding(horizontal = 3.dp)
                    ) {
                        Box(
                            Modifier
                                .size((digitSp.value * 0.12f).coerceAtLeast(3.5f).dp)
                                .clip(CircleShape)
                                .background(if (showRedColon) nothingRed else muted.copy(alpha = 0.28f))
                        )
                        Box(
                            Modifier
                                .size((digitSp.value * 0.12f).coerceAtLeast(3.5f).dp)
                                .clip(CircleShape)
                                .background(if (showRedColon) nothingRed else muted.copy(alpha = 0.28f))
                        )
                    }
                    Text(
                        text = minStr,
                        color = ink,
                        fontFamily = displayFont,
                        fontSize = digitSp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = period,
                        color = muted,
                        fontFamily = monoFont,
                        fontSize = metaSp,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                        modifier = Modifier.padding(top = (digitSp.value * 0.28f).dp)
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy((-6).dp)
                ) {
                    Text(
                        text = hourStr,
                        color = ink,
                        fontFamily = displayFont,
                        fontSize = digitSp,
                        lineHeight = digitSp * 0.94f,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = minStr,
                        color = if (previewMode) ink else ink.copy(alpha = 0.92f),
                        fontFamily = displayFont,
                        fontSize = digitSp,
                        lineHeight = digitSp * 0.94f,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            if (!wide) {
                Text(
                    text = period,
                    color = muted,
                    fontFamily = monoFont,
                    fontSize = metaSp,
                    letterSpacing = 1.4.sp,
                    maxLines = 1
                )
            }
        }
    }
}

/** Iconic Nothing-inspired precision dot-matrix analog dial with red sweep second hand. */
@Composable
private fun AnalogNDotGlyphDialFace(
    now: LocalDateTime,
    previewMode: Boolean
) {
    val tokens = BoringThemeTokens.surfaces
    val ink = tokens.contentOnOverlay
    val muted = tokens.mutedOnOverlay
    val nothingRed = Color(0xFFD71921)
    val hour = (now.hour % 12) + now.minute / 60f
    val minute = now.minute + now.second / 60f
    val second = now.second.toFloat()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(if (previewMode) 6.dp else 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = (min(size.width, size.height) / 2f) * 0.94f
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                color = ink.copy(alpha = 0.24f),
                radius = radius,
                center = center,
                style = Stroke(width = (radius * 0.024f).coerceAtLeast(1.1f))
            )

            val ringRadius = radius * 0.85f
            for (i in 0 until 60) {
                val angle = ((i * 6f) - 90f) * (PI / 180.0)
                val isHour = i % 5 == 0
                val isCardinal = i % 15 == 0
                val pos = Offset(
                    center.x + (cos(angle) * ringRadius).toFloat(),
                    center.y + (sin(angle) * ringRadius).toFloat()
                )
                drawCircle(
                    color = when {
                        i == 0 -> nothingRed
                        isCardinal -> ink
                        isHour -> ink.copy(alpha = 0.78f)
                        else -> muted.copy(alpha = 0.30f)
                    },
                    radius = when {
                        isCardinal -> radius * 0.048f
                        isHour -> radius * 0.030f
                        else -> radius * 0.015f
                    }.coerceAtLeast(1.2f),
                    center = pos
                )
            }

            drawDialHand(
                center = center,
                angleDeg = hour * 30f - 90f,
                length = radius * 0.46f,
                width = (radius * 0.068f).coerceAtLeast(2.6f),
                color = ink
            )
            drawDialHand(
                center = center,
                angleDeg = minute * 6f - 90f,
                length = radius * 0.68f,
                width = (radius * 0.046f).coerceAtLeast(2f),
                color = ink.copy(alpha = 0.90f)
            )
            val secAngle = (second * 6f - 90f) * (PI / 180.0)
            val secEnd = Offset(
                center.x + (cos(secAngle) * radius * 0.78f).toFloat(),
                center.y + (sin(secAngle) * radius * 0.78f).toFloat()
            )
            val secTail = Offset(
                center.x - (cos(secAngle) * radius * 0.16f).toFloat(),
                center.y - (sin(secAngle) * radius * 0.16f).toFloat()
            )
            drawLine(
                color = nothingRed,
                start = secTail,
                end = secEnd,
                strokeWidth = (radius * 0.025f).coerceAtLeast(1.3f),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = nothingRed,
                radius = (radius * 0.055f).coerceAtLeast(2.8f),
                center = center
            )
            drawCircle(
                color = tokens.cardContainer,
                radius = (radius * 0.022f).coerceAtLeast(1.2f),
                center = center
            )
        }
    }
}

private fun DrawScope.drawDialHand(
    center: Offset,
    angleDeg: Float,
    length: Float,
    width: Float,
    color: Color
) {
    val rad = angleDeg * (PI / 180.0)
    drawLine(
        color = color,
        start = center,
        end = Offset(
            center.x + (cos(rad) * length).toFloat(),
            center.y + (sin(rad) * length).toFloat()
        ),
        strokeWidth = width,
        cap = StrokeCap.Round
    )
}
