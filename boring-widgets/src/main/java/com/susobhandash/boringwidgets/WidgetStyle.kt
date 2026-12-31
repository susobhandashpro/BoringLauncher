package com.susobhandash.boringwidgets

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.style.TypefaceSpan
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews

internal enum class Look(val title: String, val subtitle: String) {
    Nothing("Nothing", "Industrial OLED & red accents"),
    Minimalist("Minimalist", "Clean matte monochrome"),
    Material("Material", "Flat tonal Material You"),
    Fluid("Fluid Expressive", "Sculptural dynamic color"),
    Frosted("Frosted", "Semi-transparent smoked glass with contrasted text"),
    Neon("Neon", "Deep obsidian & luminous edge");

    companion object {
        fun resolve(name: String?): Look = entries.firstOrNull { it.name == name } ?: Nothing
    }
}

internal enum class ThemePolarity(val title: String) {
    AUTO("System"),
    DARK("Dark"),
    LIGHT("Light");

    companion object {
        fun resolve(name: String?, legacyLight: Boolean): ThemePolarity =
            entries.firstOrNull { it.name == name } ?: if (legacyLight) LIGHT else DARK
    }
}

internal enum class FontPreset(val title: String) {
    NOTHING("Nothing Pair"),
    POPPINS("Poppins"),
    MONTSERRAT("Montserrat"),
    SPACE_GROTESK("Space Grotesk"),
    SPACE_MONO("Space Mono"),
    SYSTEM("System");

    companion object {
        fun resolve(name: String?): FontPreset =
            entries.firstOrNull { it.name == name } ?: NOTHING
    }
}

internal enum class CalendarVariant(val title: String, val shortLabel: String) {
    MONTH_GRID("Month Grid", "Grid"),
    DAY_STRIP("Day Strip", "Strip"),
    MONTH_EVENTS("Month Events", "Agenda");

    companion object {
        fun resolve(name: String?): CalendarVariant =
            entries.firstOrNull { it.name == name } ?: MONTH_GRID
    }
}

internal enum class Face(val title: String) {
    Swiss("Swiss Dial"),
    Dot("Pure Dot"),
    Glyph("Glyph Dial"),
    Bauhaus("Bauhaus Pop"),
    Chrono("Aero Chrono"),
    Rams("Rams Dial"),
    Bloom("Jelly Bloom"),
    Eclipse("Eclipse Dial"),
    Sunburst("Disco Gold"),
    Bold("Bold Dial"),
    Orbit("Orbit Pop"),
    Memphis("Memphis Pop"),
    Cushion("Cushion Chrono"),
    Rings("Chrono Rings"),
    Skeleton("Skeleton Pulse"),
    Radar("Radar Sweep")
}

internal data class Appearance(
    val theme: Look = Look.Nothing,
    val face: Face = Face.Swiss,
    val accent: Int = 0,
    val light: Boolean = false,
    val polarity: ThemePolarity = ThemePolarity.DARK,
    val fontPreset: FontPreset = FontPreset.NOTHING,
    val opacity: Int = 100,
    val seconds: Boolean = true,
    val date: Boolean = true,
    val numbers: Boolean = false,
    val background: Int = 0,
    val digital: Int = 0,
    val content: String = "",
    val nickname: String = "",
    val calendarVariant: CalendarVariant = CalendarVariant.MONTH_GRID
) : java.io.Serializable {
    fun effectiveLight(context: Context): Boolean = when (polarity) {
        ThemePolarity.AUTO -> (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) !=
            Configuration.UI_MODE_NIGHT_YES
        ThemePolarity.DARK -> false
        ThemePolarity.LIGHT -> true
    }

    fun save(prefs: SharedPreferences) {
        prefs.edit()
            .putString("nickname", nickname)
            .putInt("digital", digital)
            .putString("content", content)
            .putString("look", theme.name)
            .putString("face", face.name)
            .putInt("accent", accent)
            .putBoolean("light", polarity == ThemePolarity.LIGHT || light)
            .putString("polarity", polarity.name)
            .putString("font_preset", fontPreset.name)
            .putInt("opacity", opacity)
            .putBoolean("frosted_v10_calibrated", true)
            .putBoolean("frosted_v11_calibrated", true)
            .putBoolean("seconds", seconds)
            .putBoolean("date", date)
            .putBoolean("numbers", numbers)
            .putInt("background", background)
            .putString("cal_variant", calendarVariant.name)
            .apply()
    }

    companion object {
        fun read(prefs: SharedPreferences): Appearance {
            val legacyLight = prefs.getBoolean("light", false)
            val polarity = ThemePolarity.resolve(prefs.getString("polarity", null), legacyLight)
            val faceName = prefs.getString("face", null)
            return Appearance(
                theme = Look.resolve(prefs.getString("look", null)),
                face = Face.entries.find { it.name == faceName } ?: Face.Swiss,
                accent = prefs.getInt("accent", 0),
                light = legacyLight,
                polarity = polarity,
                fontPreset = FontPreset.resolve(prefs.getString("font_preset", null)),
                opacity = prefs.getInt("opacity", 100).coerceIn(0, 100),
                seconds = prefs.getBoolean("seconds", true),
                date = prefs.getBoolean("date", true),
                numbers = prefs.getBoolean("numbers", prefs.getString("face", "") in listOf("Bloom", "Eclipse")),
                background = prefs.getInt("background", 0),
                digital = prefs.getInt("digital", 0),
                content = prefs.getString("content", "").orEmpty(),
                nickname = prefs.getString("nickname", "").orEmpty(),
                calendarVariant = CalendarVariant.resolve(prefs.getString("cal_variant", null))
            )
        }
    }
}

internal object WidgetThemeDefaults {
    private const val PREFS_NAME = "widget_theme_defaults"
    private const val KEY_CALIBRATED_V10 = "frosted_v10_calibrated"
    private const val KEY_CALIBRATED_V11 = "frosted_v11_calibrated"

    internal fun calibrateLegacyFrostedIfNeeded(prefs: SharedPreferences) {
        if (prefs.getBoolean(KEY_CALIBRATED_V11, false)) return
        val look = Look.resolve(prefs.getString("look", null))
        val opacity = prefs.getInt("opacity", 100)
        val edit = prefs.edit()
            .putBoolean(KEY_CALIBRATED_V10, true)
            .putBoolean(KEY_CALIBRATED_V11, true)
        if (look == Look.Frosted && (
                opacity == WidgetSurfaceRenderer.LEGACY_AUTO_FROSTED_OPACITY ||
                    opacity == WidgetSurfaceRenderer.LEGACY_V10_FROSTED_OPACITY
                )
        ) {
            edit.putInt("opacity", WidgetSurfaceRenderer.DEFAULT_FROSTED_OPACITY)
        }
        edit.apply()
    }

    fun read(context: Context): Appearance {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains("look")) {
            return Appearance(
                theme = Look.Nothing,
                polarity = ThemePolarity.AUTO,
                fontPreset = FontPreset.NOTHING
            )
        }
        calibrateLegacyFrostedIfNeeded(prefs)
        return Appearance.read(prefs)
    }

    fun save(context: Context, template: Appearance) {
        template.copy(face = Face.Swiss, digital = 0, content = "", nickname = "")
            .save(context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE))
    }

    fun readOrSeed(context: Context, prefs: SharedPreferences): Appearance {
        if (prefs.contains("look") || prefs.contains("opacity") || prefs.contains("light") || prefs.contains("face")) {
            if (context !is PreviewContext) calibrateLegacyFrostedIfNeeded(prefs)
            return Appearance.read(prefs)
        }
        val base = read(context)
        return base.copy(
            light = base.effectiveLight(context),
            seconds = true,
            date = true,
            numbers = false
        )
    }
}

// Draft context is confined to the preview. Home always reads the last saved appearance.
internal class PreviewContext(base: Context, val draft: Appearance, val size: SizeF) : ContextWrapper(base)

internal fun LabProvider.widgetStyle(context: Context, id: Int): WidgetStyle {
    val spec = (context as? PreviewContext)?.draft ?: WidgetThemeDefaults.readOrSeed(context, prefs(context, id))
    val options = if (id > 0) AppWidgetManager.getInstance(context).getAppWidgetOptions(id) else null
    return WidgetStyle(context, spec, options)
}

// Hosts without an exact list generally publish portrait and landscape bounds.
internal fun Bundle.legacySizes(): List<SizeF> {
    val w = getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
    val h = getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
    val maxW = getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH)
    val maxH = getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
    val portrait = SizeF((if (w > 0) w else maxW).toFloat(), (if (maxH > 0) maxH else h).toFloat())
    val landscape = SizeF((if (maxW > 0) maxW else w).toFloat(), (if (h > 0) h else maxH).toFloat())
    return listOf(portrait, landscape).filter { it.width > 0 && it.height > 0 }.distinct()
}

internal fun Bundle.exactSizes() =
    getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF::class.java)
        .orEmpty().filter { it.width > 0 && it.height > 0 }.distinct().take(16)

internal class WidgetStyle(val hostContext: Context, val spec: Appearance, options: Bundle? = null) {
    val legacy = options?.takeIf { it.exactSizes().isEmpty() }?.legacySizes().orEmpty()
    private val exact = options?.exactSizes().orEmpty()
    private val preview = (hostContext as? PreviewContext)?.size
    val targetWidthDp: Float = preview?.width ?: exact.firstOrNull()?.width ?: legacy.firstOrNull()?.width ?: 276f
    val targetHeightDp: Float = preview?.height ?: exact.firstOrNull()?.height ?: legacy.firstOrNull()?.height ?: 168f

    val volume get() = NothingVolume(this)
    val controls get() = NothingGrid(this)
    val clock get() = SwissClock(this)
    val player get() = NothingPlayer(this)
    val theme = spec.theme
    val frosted = theme == Look.Frosted
    // Frosted intentionally uses one unified high-contrast smoky glass style independent of light/dark mode.
    val isLight = if (frosted) false else if (spec.background == 0) spec.effectiveLight(hostContext) else spec.light
    val material = theme == Look.Material || theme == Look.Fluid
    val minimal = theme == Look.Minimalist
    val fluid = theme == Look.Fluid
    val neon = theme == Look.Neon

    val ink: Int = when {
        frosted && isLight -> 0xFF141822.toInt()
        frosted -> 0xFFFDFEFF.toInt()
        isLight -> if (theme == Look.Nothing) 0xFF0E0E10.toInt() else 0xFF161618.toInt()
        theme == Look.Neon -> 0xFFF2FBFF.toInt()
        else -> 0xFFF5F5F7.toInt()
    }

    val secondary: Int = when {
        frosted -> 0xFFE4ECF7.toInt()
        theme == Look.Neon -> 0xFFA7BCCF.toInt()
        isLight -> if (theme == Look.Nothing) 0xFF52525A.toInt() else 0xFF5A5B63.toInt()
        else -> 0xFFA6A6B0.toInt()
    }

    val accent: Int = when {
        spec.accent != 0 && isLight && theme != Look.Neon ->
            Color.rgb(Color.red(spec.accent) / 2, Color.green(spec.accent) / 2, Color.blue(spec.accent) / 2)
        spec.accent != 0 -> spec.accent
        theme == Look.Neon -> 0xFF00E5FF.toInt()
        theme == Look.Fluid -> hostContext.getColor(
            if (isLight) android.R.color.system_accent1_600 else android.R.color.system_accent1_200
        )
        theme == Look.Material -> hostContext.getColor(
            if (isLight) android.R.color.system_accent1_700 else android.R.color.system_accent1_200
        )
        theme == Look.Frosted -> 0xFFAECBF8.toInt()
        minimal -> if (isLight) 0xFF1F2024.toInt() else 0xFFEAEAEE.toInt()
        else -> 0xFFD71921.toInt()
    }

    val surface: Int = when {
        theme == Look.Frosted && spec.background != 0 -> spec.background
        theme == Look.Frosted -> 0xFF0C1119.toInt()
        spec.background != 0 -> spec.background
        theme == Look.Neon -> if (isLight) 0xFF0D1622.toInt() else 0xFF0A121D.toInt()
        theme == Look.Fluid -> hostContext.getColor(
            if (isLight) android.R.color.system_accent2_100 else android.R.color.system_accent2_800
        )
        theme == Look.Material -> hostContext.getColor(
            if (isLight) android.R.color.system_accent2_50 else android.R.color.system_accent2_900
        )
        theme == Look.Nothing -> if (isLight) 0xFFF6F5F0.toInt() else 0xFF0A0A0D.toInt()
        isLight -> 0xFFF8F8FA.toInt()
        else -> 0xFF18181B.toInt()
    }

    val borderColor: Int = when (theme) {
        Look.Nothing -> if (isLight) 0x38000000 else 0x47FFFFFF
        Look.Minimalist -> if (isLight) 0x24000000 else 0x28FFFFFF
        Look.Material -> if (isLight) 0x26000000 else 0x2EFFFFFF
        Look.Fluid -> (accent and 0x00FFFFFF) or 0x66000000
        Look.Frosted -> 0x52FFFFFF
        Look.Neon -> (accent and 0x00FFFFFF) or 0xCC000000.toInt()
    }

    val badgeContainer: Int = when {
        frosted -> 0x660B1018
        theme == Look.Fluid -> hostContext.getColor(
            if (isLight) android.R.color.system_accent3_200 else android.R.color.system_accent3_700
        )
        theme == Look.Material -> hostContext.getColor(
            if (isLight) android.R.color.system_accent2_200 else android.R.color.system_accent2_700
        )
        theme == Look.Neon -> (accent and 0x00FFFFFF) or 0x33000000
        theme == Look.Nothing -> if (isLight) 0xFFE3E1DA.toInt() else 0xFF1C1C21.toInt()
        isLight -> 0xFFEAEAEF.toInt()
        else -> 0xFF26262C.toInt()
    }

    val rowContainer: Int = when {
        frosted -> 0x420A0F17
        theme == Look.Fluid -> hostContext.getColor(
            if (isLight) android.R.color.system_accent1_50 else android.R.color.system_accent2_700
        )
        theme == Look.Material -> if (isLight) 0x16000000 else 0x1EFFFFFF
        theme == Look.Neon -> (accent and 0x00FFFFFF) or 0x1E000000
        theme == Look.Nothing -> if (isLight) 0xFFECEAE4.toInt() else 0xFF141418.toInt()
        isLight -> 0x14000000
        else -> 0x1FFFFFFF
    }

    fun systemClockFontFamily(): String = when (spec.fontPreset) {
        FontPreset.NOTHING, FontPreset.SPACE_MONO -> "monospace"
        FontPreset.MONTSERRAT -> "sans-serif-black"
        FontPreset.SPACE_GROTESK -> "sans-serif-condensed-medium"
        FontPreset.POPPINS -> "sans-serif-medium"
        FontPreset.SYSTEM -> "sans-serif"
    }

    fun type(text: String): CharSequence {
        val family = when (spec.fontPreset) {
            FontPreset.NOTHING, FontPreset.SPACE_MONO -> "monospace"
            FontPreset.MONTSERRAT -> "sans-serif-black"
            FontPreset.SPACE_GROTESK -> "sans-serif-condensed-medium"
            FontPreset.POPPINS -> "sans-serif-medium"
            FontPreset.SYSTEM -> if (minimal) "sans-serif-light" else "sans-serif"
        }
        return SpannableString(text).apply {
            setSpan(TypefaceSpan(family), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    fun setFontText(
        rv: RemoteViews,
        imgViewId: Int,
        text: String,
        role: FontRole = FontRole.BODY,
        color: Int = ink,
        sizeSp: Float = 14f,
        maxWidthDp: Int = 240,
        maxLines: Int = 1,
        italic: Boolean = false,
        strike: Boolean = false,
        align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
        bold: Boolean = role == FontRole.DISPLAY,
        fillWidth: Boolean = false,
        contentDescription: String? = text
    ) {
        val bmp = WidgetFontEngine.renderTextBitmap(
            context = hostContext,
            text = text,
            preset = spec.fontPreset,
            role = role,
            color = color,
            sizeSp = sizeSp,
            maxWidthDp = maxWidthDp,
            maxLines = maxLines,
            italic = italic,
            strike = strike,
            align = align,
            bold = bold,
            fillWidth = fillWidth
        )
        rv.setImageViewBitmap(imgViewId, bmp)
        if (contentDescription != null) {
            rv.setContentDescription(imgViewId, contentDescription)
        }
    }

    fun paint(
        rv: RemoteViews,
        id: Int = R.id.skin,
        color: Int = surface,
        widthDp: Float = targetWidthDp,
        heightDp: Float = targetHeightDp
    ) {
        if (spec.opacity == 0 && !neon) {
            rv.setViewVisibility(id, View.GONE)
            if (id == R.id.skin) rv.setViewVisibility(R.id.skin_border, View.GONE)
            return
        }
        val surfaceBitmap = WidgetSurfaceRenderer.renderCardSurface(
            context = hostContext,
            style = this,
            surfaceColor = color,
            widthDp = widthDp,
            heightDp = heightDp
        )
        rv.setViewVisibility(id, View.VISIBLE)
        rv.setColorStateList(id, "setImageTintList", null)
        rv.setImageViewBitmap(id, surfaceBitmap)
        if (id == R.id.skin) {
            rv.setViewVisibility(R.id.skin_border, View.GONE)
        }
    }

    fun variants(items: Map<SizeF, RemoteViews>): RemoteViews {
        fun fit(size: SizeF) = items.filterKeys { it.width <= size.width && it.height <= size.height }
            .minByOrNull {
                val dx = size.width - it.key.width
                val dy = size.height - it.key.height
                dx * dx + dy * dy
            }?.value ?: items.values.first()
        if (preview != null) return fit(preview)
        if (legacy.isNotEmpty()) {
            val portrait = fit(legacy.first())
            val landscape = fit(legacy.last())
            return if (landscape === portrait) portrait else RemoteViews(landscape, portrait)
        }
        return if (items.size == 1) items.values.first() else RemoteViews(items)
    }
}

internal fun RemoteViews.tint(id: Int, color: Int) =
    setColorStateList(id, "setImageTintList", ColorStateList.valueOf(color))

internal fun RemoteViews.bgTint(id: Int, color: Int) =
    setColorStateList(id, "setBackgroundTintList", ColorStateList.valueOf(color))
