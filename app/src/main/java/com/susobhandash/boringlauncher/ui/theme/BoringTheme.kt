package com.susobhandash.boringlauncher.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import com.susobhandash.boringlauncher.core.model.FontFamilyPreset
import com.susobhandash.boringlauncher.core.model.IconShapePreset
import com.susobhandash.boringlauncher.core.model.SurfaceStyle
import com.susobhandash.boringlauncher.data.apps.IconRenderConfig

/**
 * Surface styling tokens derived from the user's selected aesthetic preset.
 */
@Immutable
data class BoringSurfaceTokens(
    val style: SurfaceStyle,
    val dockContainer: Color,
    val dockBorder: Color,
    val cardContainer: Color,
    val cardBorder: Color,
    val slotOutline: Color,
    val badgeContainer: Color,
    val contentOnOverlay: Color,
    val mutedOnOverlay: Color
)

/**
 * Active icon shape, scaling, and themed-icon tint configuration across the launcher.
 */
@Immutable
data class BoringVisualTokens(
    val iconShapePreset: IconShapePreset,
    val iconShape: Shape,
    val iconScale: Float,
    val iconPackPackage: String?,
    val drawerIconPackPackage: String?,
    val themedIconsEnabled: Boolean,
    val themedBgColorArgb: Int,
    val themedFgColorArgb: Int,
    val showHomeLabels: Boolean
) {
    fun renderConfigFor(
        customIconPack: String? = null,
        customIconDrawable: String? = null,
        useDrawerIconPack: Boolean = false
    ): IconRenderConfig = IconRenderConfig(
        iconPackPackage = if (useDrawerIconPack) drawerIconPackPackage else iconPackPackage,
        themedIconsEnabled = themedIconsEnabled,
        themedBgColor = themedBgColorArgb,
        themedFgColor = themedFgColorArgb,
        customIconPack = customIconPack,
        customIconDrawable = customIconDrawable
    )
}

private val LocalBoringSurfaceTokens = staticCompositionLocalOf {
    BoringSurfaceTokens(
        style = SurfaceStyle.MINIMALIST,
        dockContainer = Color(0xCC141416),
        dockBorder = Color(0x33FFFFFF),
        cardContainer = Color(0xD91A1A1D),
        cardBorder = Color(0x26FFFFFF),
        slotOutline = Color(0x24FFFFFF),
        badgeContainer = Color(0xB3141416),
        contentOnOverlay = Color(0xFFF4F4F5),
        mutedOnOverlay = Color(0xFFB4B4BC)
    )
}

private val LocalBoringVisualTokens = staticCompositionLocalOf {
    BoringVisualTokens(
        iconShapePreset = IconShapePreset.DEFAULT,
        iconShape = IconShapePreset.DEFAULT.toComposeShape(),
        iconScale = 1.0f,
        iconPackPackage = null,
        drawerIconPackPackage = null,
        themedIconsEnabled = false,
        themedBgColorArgb = Color(0xFFE0E0E4).toArgb(),
        themedFgColorArgb = Color(0xFF1F2024).toArgb(),
        showHomeLabels = true
    )
}

object BoringThemeTokens {
    val surfaces: BoringSurfaceTokens
        @Composable get() = LocalBoringSurfaceTokens.current

    val visuals: BoringVisualTokens
        @Composable get() = LocalBoringVisualTokens.current
}

private val MinimalistLightColors = lightColorScheme(
    primary = Color(0xFF1F2024),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE4E5EA),
    onPrimaryContainer = Color(0xFF1A1B1F),
    surface = Color(0xFFF8F8FA),
    onSurface = Color(0xFF161618),
    surfaceVariant = Color(0xFFECECEF),
    onSurfaceVariant = Color(0xFF5A5B63),
    outline = Color(0xFFC8C9D0)
)

private val MinimalistDarkColors = darkColorScheme(
    primary = Color(0xFFEAEAEE),
    onPrimary = Color(0xFF141416),
    primaryContainer = Color(0xFF2B2C32),
    onPrimaryContainer = Color(0xFFECECEE),
    surface = Color(0xFF141416),
    onSurface = Color(0xFFF4F4F6),
    surfaceVariant = Color(0xFF222226),
    onSurfaceVariant = Color(0xFFA7A8B0),
    outline = Color(0xFF3E3F47)
)

/**
 * Applies the selected launcher aesthetic, typography preset/scale, and icon customization tokens.
 */
@Composable
fun BoringTheme(
    surfaceStyle: SurfaceStyle = SurfaceStyle.MINIMALIST,
    iconShapePreset: IconShapePreset = IconShapePreset.DEFAULT,
    iconScale: Float = 1.0f,
    iconPackPackage: String? = null,
    useSeparateDrawerIconPack: Boolean = false,
    drawerIconPackPackage: String? = null,
    themedIconsEnabled: Boolean = false,
    fontPreset: FontFamilyPreset = FontFamilyPreset.SYSTEM,
    customFontFamily: FontFamily? = null,
    fontScale: Float = 1.0f,
    showHomeLabels: Boolean = true,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when (surfaceStyle) {
        SurfaceStyle.MATERIAL, SurfaceStyle.FLUID_EXPRESSIVE -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        SurfaceStyle.MINIMALIST, SurfaceStyle.FROSTED -> {
            if (darkTheme) MinimalistDarkColors else MinimalistLightColors
        }
    }

    val surfaceTokens = when (surfaceStyle) {
        SurfaceStyle.MINIMALIST -> if (darkTheme) {
            BoringSurfaceTokens(
                style = surfaceStyle,
                dockContainer = Color(0xCC121214),
                dockBorder = Color(0x2EFFFFFF),
                cardContainer = Color(0xE018181B),
                cardBorder = Color(0x24FFFFFF),
                slotOutline = Color(0x24FFFFFF),
                badgeContainer = Color(0xBD121214),
                contentOnOverlay = Color(0xFFF5F5F7),
                mutedOnOverlay = Color(0xFFB5B6BE)
            )
        } else {
            BoringSurfaceTokens(
                style = surfaceStyle,
                dockContainer = Color(0xD9F6F6F8),
                dockBorder = Color(0x26000000),
                cardContainer = Color(0xEBF8F8FA),
                cardBorder = Color(0x1F000000),
                slotOutline = Color(0x2EFFFFFF),
                badgeContainer = Color(0xCCF4F4F6),
                contentOnOverlay = Color(0xFF161618),
                mutedOnOverlay = Color(0xFF5A5B63)
            )
        }

        // Material stays authentically flat and tonal
        SurfaceStyle.MATERIAL -> BoringSurfaceTokens(
            style = surfaceStyle,
            dockContainer = colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
            dockBorder = colorScheme.outlineVariant.copy(alpha = 0.55f),
            cardContainer = colorScheme.surfaceContainer.copy(alpha = 0.96f),
            cardBorder = colorScheme.outlineVariant.copy(alpha = 0.50f),
            slotOutline = colorScheme.onSurface.copy(alpha = 0.16f),
            badgeContainer = colorScheme.secondaryContainer,
            contentOnOverlay = colorScheme.onSurface,
            mutedOnOverlay = colorScheme.onSurfaceVariant
        )

        // Fluid Expressive pairs vibrant tonal containers with luminous primary/tertiary rims
        SurfaceStyle.FLUID_EXPRESSIVE -> BoringSurfaceTokens(
            style = surfaceStyle,
            dockContainer = colorScheme.surfaceContainerLow.copy(alpha = 0.92f),
            dockBorder = colorScheme.primary.copy(alpha = 0.44f),
            cardContainer = colorScheme.surfaceContainer.copy(alpha = 0.93f),
            cardBorder = colorScheme.primary.copy(alpha = 0.34f),
            slotOutline = colorScheme.primary.copy(alpha = 0.28f),
            badgeContainer = colorScheme.secondaryContainer.copy(alpha = 0.92f),
            contentOnOverlay = colorScheme.onSurface,
            mutedOnOverlay = colorScheme.onSurfaceVariant
        )

        // True milky cool-slate/pearl frost (avoids dark charcoal black-tint muddiness)
        SurfaceStyle.FROSTED -> if (darkTheme) {
            BoringSurfaceTokens(
                style = surfaceStyle,
                dockContainer = Color(0x8E3B4456),
                dockBorder = Color(0x88FFFFFF),
                cardContainer = Color(0x9C353E4F),
                cardBorder = Color(0x75FFFFFF),
                slotOutline = Color(0x4DFFFFFF),
                badgeContainer = Color(0x82475267),
                contentOnOverlay = Color(0xFFF7FAFF),
                mutedOnOverlay = Color(0xFFD6E0F0)
            )
        } else {
            BoringSurfaceTokens(
                style = surfaceStyle,
                dockContainer = Color(0xA6F2F6FC),
                dockBorder = Color(0xCCFFFFFF),
                cardContainer = Color(0xB8F5F8FE),
                cardBorder = Color(0xB8FFFFFF),
                slotOutline = Color(0x66FFFFFF),
                badgeContainer = Color(0x96E9EFF8),
                contentOnOverlay = Color(0xFF151923),
                mutedOnOverlay = Color(0xFF424B5C)
            )
        }
    }

    val dynamicPalette = remember(context, darkTheme) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }

    val visualTokens = BoringVisualTokens(
        iconShapePreset = iconShapePreset,
        iconShape = iconShapePreset.toComposeShape(),
        iconScale = iconScale,
        iconPackPackage = iconPackPackage,
        drawerIconPackPackage = if (useSeparateDrawerIconPack) drawerIconPackPackage else iconPackPackage,
        themedIconsEnabled = themedIconsEnabled,
        themedBgColorArgb = dynamicPalette.primaryContainer.toArgb(),
        themedFgColorArgb = dynamicPalette.onPrimaryContainer.toArgb(),
        showHomeLabels = showHomeLabels
    )

    val resolvedFontFamily = when (fontPreset) {
        FontFamilyPreset.SYSTEM -> FontFamily.Default
        FontFamilyPreset.SANS_CLEAN -> FontFamily.SansSerif
        FontFamilyPreset.SERIF_EDITORIAL -> FontFamily.Serif
        FontFamilyPreset.MONOSPACE_TECH -> FontFamily.Monospace
        FontFamilyPreset.CUSTOM -> customFontFamily ?: FontFamily.Default
    }

    val scaledTypography = remember(resolvedFontFamily, fontScale) {
        buildScaledTypography(resolvedFontFamily, fontScale)
    }

    CompositionLocalProvider(
        LocalBoringSurfaceTokens provides surfaceTokens,
        LocalBoringVisualTokens provides visualTokens
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = scaledTypography,
            content = content
        )
    }
}

private fun buildScaledTypography(fontFamily: FontFamily, scale: Float): Typography {
    val base = Typography()
    fun TextStyle.applyScale(): TextStyle = copy(
        fontFamily = fontFamily,
        fontSize = fontSize * scale,
        lineHeight = lineHeight * scale
    )
    return Typography(
        displayLarge = base.displayLarge.applyScale(),
        displayMedium = base.displayMedium.applyScale(),
        displaySmall = base.displaySmall.applyScale(),
        headlineLarge = base.headlineLarge.applyScale(),
        headlineMedium = base.headlineMedium.applyScale(),
        headlineSmall = base.headlineSmall.applyScale(),
        titleLarge = base.titleLarge.applyScale(),
        titleMedium = base.titleMedium.applyScale(),
        titleSmall = base.titleSmall.applyScale(),
        bodyLarge = base.bodyLarge.applyScale(),
        bodyMedium = base.bodyMedium.applyScale(),
        bodySmall = base.bodySmall.applyScale(),
        labelLarge = base.labelLarge.applyScale(),
        labelMedium = base.labelMedium.applyScale(),
        labelSmall = base.labelSmall.applyScale()
    )
}
