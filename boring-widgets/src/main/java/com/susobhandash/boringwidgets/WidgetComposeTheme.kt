package com.susobhandash.boringwidgets

import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

internal val DotoDisplayFont = FontFamily(
    Font(
        resId = R.font.doto_variable,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(600),
            FontVariation.Setting("ROND", 100f)
        )
    ),
    Font(
        resId = R.font.doto_variable,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(700),
            FontVariation.Setting("ROND", 100f)
        )
    ),
    Font(
        resId = R.font.doto_variable,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(800),
            FontVariation.Setting("ROND", 100f)
        )
    ),
    Font(
        resId = R.font.doto_variable,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(900),
            FontVariation.Setting("ROND", 100f)
        )
    ),
    Font(
        resId = R.font.doto_variable,
        weight = FontWeight.Black,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(900),
            FontVariation.Setting("ROND", 100f)
        )
    )
)

internal val SpaceGroteskFont = FontFamily(
    Font(
        resId = R.font.space_grotesk_variable,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.space_grotesk_variable,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.space_grotesk_variable,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        resId = R.font.space_grotesk_variable,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    )
)

internal val SpaceMonoFont = FontFamily(
    Font(R.font.space_mono_regular, FontWeight.Normal),
    Font(R.font.space_mono_regular, FontWeight.Medium),
    Font(R.font.space_mono_bold, FontWeight.SemiBold),
    Font(R.font.space_mono_bold, FontWeight.Bold)
)

internal val PoppinsFont = FontFamily(
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
    Font(R.font.poppins_semibold, FontWeight.SemiBold),
    Font(R.font.poppins_bold, FontWeight.Bold)
)

internal val MontserratFont = FontFamily(
    Font(
        resId = R.font.montserrat_variable,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.montserrat_variable,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.montserrat_variable,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        resId = R.font.montserrat_variable,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    )
)

internal fun fontFamilyForPreset(preset: FontPreset): FontFamily = when (preset) {
    FontPreset.NOTHING -> DotoDisplayFont
    FontPreset.POPPINS -> PoppinsFont
    FontPreset.MONTSERRAT -> MontserratFont
    FontPreset.SPACE_GROTESK -> SpaceGroteskFont
    FontPreset.SPACE_MONO -> SpaceMonoFont
    FontPreset.SYSTEM -> FontFamily.Default
}

@Immutable
internal data class BoringWidgetUiTokens(
    val look: Look,
    val isDark: Boolean,
    val cardBorder: Color,
    val badgeContainer: Color,
    val badgeContent: Color
)

internal val LocalWidgetUiTokens = staticCompositionLocalOf {
    BoringWidgetUiTokens(
        look = Look.Nothing,
        isDark = true,
        cardBorder = Color(0x47FFFFFF),
        badgeContainer = Color(0xFF1C1C21),
        badgeContent = Color(0xFFF5F5F7)
    )
}

private val MinimalistLightColors = lightColorScheme(
    primary = Color(0xFF1F2024),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4E5EA),
    onPrimaryContainer = Color(0xFF1A1B1F),
    secondary = Color(0xFF1F2024),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8E8ED),
    onSecondaryContainer = Color(0xFF161618),
    background = Color(0xFFF3F3F6),
    onBackground = Color(0xFF161618),
    surface = Color(0xFFF8F8FA),
    onSurface = Color(0xFF161618),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4F4F7),
    surfaceContainer = Color(0xFFEEEEF2),
    surfaceContainerHigh = Color(0xFFE6E6EC),
    surfaceContainerHighest = Color(0xFFDCDCE4),
    surfaceVariant = Color(0xFFECECEF),
    onSurfaceVariant = Color(0xFF5A5B63),
    outline = Color(0xFFC8C9D0),
    outlineVariant = Color(0xFFD8D9DF)
)

private val MinimalistDarkColors = darkColorScheme(
    primary = Color(0xFFEAEAEE),
    onPrimary = Color(0xFF141416),
    primaryContainer = Color(0xFF2B2C32),
    onPrimaryContainer = Color(0xFFECECEE),
    secondary = Color(0xFFEAEAEE),
    onSecondary = Color(0xFF141416),
    secondaryContainer = Color(0xFF26272C),
    onSecondaryContainer = Color(0xFFF4F4F6),
    background = Color(0xFF0E0E10),
    onBackground = Color(0xFFF4F4F6),
    surface = Color(0xFF141416),
    onSurface = Color(0xFFF4F4F6),
    surfaceContainerLowest = Color(0xFF0B0B0D),
    surfaceContainerLow = Color(0xFF18181B),
    surfaceContainer = Color(0xFF1D1D21),
    surfaceContainerHigh = Color(0xFF25252A),
    surfaceContainerHighest = Color(0xFF2E2E35),
    surfaceVariant = Color(0xFF222226),
    onSurfaceVariant = Color(0xFFA7A8B0),
    outline = Color(0xFF45464E),
    outlineVariant = Color(0xFF2C2D34)
)

private fun deriveNeonColors(primaryColor: Color): ColorScheme {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(primaryColor.toArgb(), hsv)
    val hue = hsv[0]
    val secondaryColor = Color(
        android.graphics.Color.HSVToColor(
            floatArrayOf((hue + 40f) % 360f, (hsv[1] * 0.88f).coerceIn(0.65f, 1f), 1f)
        )
    )
    val tertiaryColor = Color(
        android.graphics.Color.HSVToColor(
            floatArrayOf((hue + 155f) % 360f, (hsv[1] * 0.85f).coerceIn(0.60f, 1f), 0.96f)
        )
    )
    val obsidianBg = lerp(Color(0xFF05080D), primaryColor, 0.04f)
    val cardBase = lerp(Color(0xFF0A121D), primaryColor, 0.08f)
    val surfaceHigh = lerp(Color(0xFF101B2B), primaryColor, 0.14f)
    val containerTint = lerp(Color(0xFF0B1826), primaryColor, 0.24f)
    val onPrimaryInk = if (primaryColor.luminance() > 0.46f) Color(0xFF071018) else Color(0xFFF4FBFF)
    return darkColorScheme(
        primary = primaryColor,
        onPrimary = onPrimaryInk,
        primaryContainer = containerTint,
        onPrimaryContainer = Color(0xFFF2FBFF),
        secondary = secondaryColor,
        onSecondary = if (secondaryColor.luminance() > 0.46f) Color(0xFF071018) else Color(0xFFF4FBFF),
        secondaryContainer = lerp(Color(0xFF0E1A28), secondaryColor, 0.22f),
        onSecondaryContainer = Color(0xFFF2FBFF),
        tertiary = tertiaryColor,
        onTertiary = if (tertiaryColor.luminance() > 0.46f) Color(0xFF071018) else Color(0xFFF4FBFF),
        background = obsidianBg,
        onBackground = Color(0xFFF2FBFF),
        surface = obsidianBg,
        onSurface = Color(0xFFF2FBFF),
        surfaceContainerLowest = Color(0xFF04070C),
        surfaceContainerLow = lerp(Color(0xFF070C14), primaryColor, 0.05f),
        surfaceContainer = cardBase,
        surfaceContainerHigh = surfaceHigh,
        surfaceContainerHighest = lerp(Color(0xFF152438), primaryColor, 0.18f),
        surfaceVariant = surfaceHigh,
        onSurfaceVariant = lerp(Color(0xFF9FB4C8), primaryColor, 0.22f),
        outline = primaryColor.copy(alpha = 0.65f),
        outlineVariant = primaryColor.copy(alpha = 0.34f)
    )
}

private fun nothingPairedTypography(displayFont: FontFamily, bodyFont: FontFamily, monoFont: FontFamily): Typography {
    val base = Typography()
    fun TextStyle.role(font: FontFamily, trackingEm: Float? = null, size: Int? = null): TextStyle = copy(
        fontFamily = font,
        fontSize = size?.sp ?: fontSize,
        letterSpacing = if (trackingEm != null) (size?.sp ?: fontSize) * trackingEm else letterSpacing
    )
    return Typography(
        displayLarge = base.displayLarge.role(displayFont, 0.03f),
        displayMedium = base.displayMedium.role(displayFont, 0.03f),
        displaySmall = base.displaySmall.role(displayFont, 0.035f),
        headlineLarge = base.headlineLarge.role(displayFont, 0.03f),
        headlineMedium = base.headlineMedium.role(displayFont, 0.035f),
        headlineSmall = base.headlineSmall.role(displayFont, 0.035f),
        titleLarge = base.titleLarge.role(displayFont, 0.03f),
        titleMedium = base.titleMedium.role(displayFont, 0.03f),
        titleSmall = base.titleSmall.role(displayFont, 0.025f),
        bodyLarge = base.bodyLarge.role(bodyFont),
        bodyMedium = base.bodyMedium.role(bodyFont),
        bodySmall = base.bodySmall.role(bodyFont),
        labelLarge = base.labelLarge.role(displayFont, 0.03f),
        labelMedium = base.labelMedium.role(monoFont, 0.04f),
        labelSmall = base.labelSmall.role(monoFont, 0.04f)
    )
}

private fun uniformTypography(font: FontFamily): Typography {
    val base = Typography()
    fun TextStyle.applyFont() = copy(fontFamily = font)
    return Typography(
        displayLarge = base.displayLarge.applyFont(),
        displayMedium = base.displayMedium.applyFont(),
        displaySmall = base.displaySmall.applyFont(),
        headlineLarge = base.headlineLarge.applyFont(),
        headlineMedium = base.headlineMedium.applyFont(),
        headlineSmall = base.headlineSmall.applyFont(),
        titleLarge = base.titleLarge.applyFont(),
        titleMedium = base.titleMedium.applyFont(),
        titleSmall = base.titleSmall.applyFont(),
        bodyLarge = base.bodyLarge.applyFont(),
        bodyMedium = base.bodyMedium.applyFont(),
        bodySmall = base.bodySmall.applyFont(),
        labelLarge = base.labelLarge.applyFont(),
        labelMedium = base.labelMedium.applyFont(),
        labelSmall = base.labelSmall.applyFont()
    )
}

@Composable
internal fun BoringWidgetsTheme(
    look: Look = Look.Nothing,
    polarity: ThemePolarity = ThemePolarity.AUTO,
    fontPreset: FontPreset = FontPreset.NOTHING,
    neonAccentArgb: Int = 0,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (polarity) {
        ThemePolarity.AUTO -> systemDark
        ThemePolarity.DARK -> true
        ThemePolarity.LIGHT -> false
    }

    val colorScheme = remember(look, darkTheme, neonAccentArgb, context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) {
        when (look) {
            Look.Nothing -> if (darkTheme) {
                MinimalistDarkColors.copy(
                    primary = Color(0xFFD71921),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFF2B1012),
                    onPrimaryContainer = Color(0xFFFFD8D9),
                    secondary = Color(0xFFF2F2F2),
                    onSecondary = Color(0xFF000000),
                    secondaryContainer = Color(0xFF1A1A1D),
                    onSecondaryContainer = Color(0xFFF5F5F7),
                    tertiary = Color(0xFFD71921),
                    onTertiary = Color.White,
                    background = Color(0xFF000000),
                    surface = Color(0xFF08080A),
                    surfaceVariant = Color(0xFF141417),
                    surfaceContainerLowest = Color(0xFF000000),
                    surfaceContainerLow = Color(0xFF09090B),
                    surfaceContainer = Color(0xFF0E0E11),
                    surfaceContainerHigh = Color(0xFF16161A),
                    surfaceContainerHighest = Color(0xFF202025),
                    onSurface = Color(0xFFF5F5F5),
                    onSurfaceVariant = Color(0xFFA6A6AE),
                    outline = Color(0xFF45454D),
                    outlineVariant = Color(0xFF2B2B31)
                )
            } else {
                MinimalistLightColors.copy(
                    primary = Color(0xFFD71921),
                    onPrimary = Color.White,
                    primaryContainer = Color(0xFFFFE4E5),
                    onPrimaryContainer = Color(0xFF47080B),
                    secondary = Color(0xFF0E0E10),
                    onSecondary = Color.White,
                    secondaryContainer = Color(0xFFE3E2DC),
                    onSecondaryContainer = Color(0xFF0E0E10),
                    tertiary = Color(0xFFD71921),
                    onTertiary = Color.White,
                    background = Color(0xFFECEBE6),
                    surface = Color(0xFFF5F4EF),
                    surfaceVariant = Color(0xFFE4E2DC),
                    surfaceContainerLowest = Color(0xFFFFFFFF),
                    surfaceContainerLow = Color(0xFFF3F2EC),
                    surfaceContainer = Color(0xFFECEAE4),
                    surfaceContainerHigh = Color(0xFFE2E0D9),
                    surfaceContainerHighest = Color(0xFFD6D3CB),
                    onSurface = Color(0xFF0E0E10),
                    onSurfaceVariant = Color(0xFF52525A),
                    outline = Color(0xFF83817B),
                    outlineVariant = Color(0xFFCAC6BD)
                )
            }

            Look.Minimalist -> if (darkTheme) MinimalistDarkColors else MinimalistLightColors

            Look.Material -> {
                val dynamic = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                val neutral = if (darkTheme) MinimalistDarkColors else MinimalistLightColors
                dynamic.copy(
                    surface = neutral.surface,
                    background = neutral.background,
                    onSurface = neutral.onSurface,
                    surfaceContainerLowest = neutral.surfaceContainerLowest,
                    surfaceContainerLow = neutral.surfaceContainerLow,
                    surfaceContainer = neutral.surfaceContainer,
                    surfaceContainerHigh = neutral.surfaceContainerHigh,
                    surfaceContainerHighest = neutral.surfaceContainerHighest,
                    onSurfaceVariant = neutral.onSurfaceVariant,
                    outline = neutral.outline,
                    outlineVariant = neutral.outlineVariant
                )
            }

            Look.Fluid -> if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

            Look.Frosted -> MinimalistDarkColors.copy(
                primary = Color(0xFFAECBF8),
                onPrimary = Color(0xFF101926),
                primaryContainer = Color(0xFF222D3E),
                onPrimaryContainer = Color(0xFFE6EEFF),
                secondary = Color(0xFFE4ECF7),
                onSecondary = Color(0xFF101620),
                secondaryContainer = Color(0xFF1D2533),
                onSecondaryContainer = Color(0xFFFFFFFF),
                background = Color(0xFF0C1119),
                surface = Color(0xFF101620),
                surfaceContainerLow = Color(0xFF141C28),
                surfaceContainer = Color(0xFF18212F),
                surfaceContainerHigh = Color(0xFF202A3A),
                onSurface = Color(0xFFFFFFFF),
                onSurfaceVariant = Color(0xFFE4ECF7),
                outline = Color(0xFF56667D),
                outlineVariant = Color(0xFF333F52)
            )

            Look.Neon -> deriveNeonColors(
                Color(if (neonAccentArgb != 0) neonAccentArgb else 0xFF00E5FF.toInt())
            )
        }
    }

    val uiTokens = remember(look, darkTheme, colorScheme) {
        BoringWidgetUiTokens(
            look = look,
            isDark = darkTheme,
            cardBorder = when (look) {
                Look.Nothing -> if (darkTheme) Color(0x47FFFFFF) else Color(0x38000000)
                Look.Neon -> colorScheme.primary.copy(alpha = 0.72f)
                Look.Frosted -> Color(0x4DFFFFFF)
                Look.Fluid -> colorScheme.primary.copy(alpha = 0.35f)
                else -> colorScheme.outlineVariant
            },
            badgeContainer = colorScheme.secondaryContainer,
            badgeContent = colorScheme.onSecondaryContainer
        )
    }

    val typography = remember(look, fontPreset) {
        when (fontPreset) {
            FontPreset.NOTHING -> nothingPairedTypography(DotoDisplayFont, SpaceGroteskFont, SpaceMonoFont)
            FontPreset.POPPINS -> uniformTypography(PoppinsFont)
            FontPreset.MONTSERRAT -> uniformTypography(MontserratFont)
            FontPreset.SPACE_GROTESK -> uniformTypography(SpaceGroteskFont)
            FontPreset.SPACE_MONO -> uniformTypography(SpaceMonoFont)
            FontPreset.SYSTEM -> Typography()
        }
    }

    CompositionLocalProvider(LocalWidgetUiTokens provides uiTokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
