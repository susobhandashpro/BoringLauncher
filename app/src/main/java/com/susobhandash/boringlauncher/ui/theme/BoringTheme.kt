package com.susobhandash.boringlauncher.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.susobhandash.boringlauncher.R
import com.susobhandash.boringlauncher.core.model.FontFamilyPreset
import com.susobhandash.boringlauncher.core.model.FrostedBackdropMetrics
import com.susobhandash.boringlauncher.core.model.FrostedContrastSolver
import com.susobhandash.boringlauncher.core.model.FrostedGlassPolarity
import com.susobhandash.boringlauncher.core.model.FrostedSurfacePlan
import com.susobhandash.boringlauncher.core.model.IconShapePreset
import com.susobhandash.boringlauncher.core.model.NeonAccentPreset
import com.susobhandash.boringlauncher.core.model.SurfaceStyle
import com.susobhandash.boringlauncher.data.apps.IconRenderConfig
import com.susobhandash.boringlauncher.data.icons.BuiltinThemeIconStyle
import kotlin.math.roundToInt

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
    val badgeContent: Color,
    val contentOnOverlay: Color,
    val mutedOnOverlay: Color,
    val dockContent: Color = contentOnOverlay
)

/**
 * Active icon shape, scaling, and themed-icon tint configuration across the launcher.
 */
@Immutable
data class BoringVisualTokens(
    val iconShapePreset: IconShapePreset,
    val iconShape: Shape,
    val iconScale: Float,
    val drawerIconScale: Float,
    val iconPackPackage: String?,
    val drawerIconPackPackage: String?,
    val themedIconsEnabled: Boolean,
    val themeIconStyle: BuiltinThemeIconStyle = BuiltinThemeIconStyle.STANDARD,
    val themedBgColorArgb: Int,
    val themedFgColorArgb: Int,
    val themedAccentColorArgb: Int = 0,
    val showHomeLabels: Boolean
) {
    fun renderConfigFor(
        customIconPack: String? = null,
        customIconDrawable: String? = null,
        useDrawerIconPack: Boolean = false
    ): IconRenderConfig = IconRenderConfig(
        iconPackPackage = if (useDrawerIconPack) drawerIconPackPackage else iconPackPackage,
        themedIconsEnabled = themedIconsEnabled,
        themeIconStyle = themeIconStyle,
        themedBgColor = themedBgColorArgb,
        themedFgColor = themedFgColorArgb,
        themedAccentColor = themedAccentColorArgb,
        customIconPack = customIconPack,
        customIconDrawable = customIconDrawable,
        iconShapePreset = iconShapePreset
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
        badgeContent = Color(0xFFF4F4F5),
        contentOnOverlay = Color(0xFFF4F4F5),
        mutedOnOverlay = Color(0xFFB4B4BC)
    )
}

private val LocalBoringVisualTokens = staticCompositionLocalOf {
    BoringVisualTokens(
        iconShapePreset = IconShapePreset.DEFAULT,
        iconShape = IconShapePreset.DEFAULT.toComposeShape(),
        iconScale = 1.0f,
        drawerIconScale = 1.0f,
        iconPackPackage = null,
        drawerIconPackPackage = null,
        themedIconsEnabled = false,
        themedBgColorArgb = Color(0xFFE0E0E4).toArgb(),
        themedFgColorArgb = Color(0xFF1F2024).toArgb(),
        showHomeLabels = true
    )
}

private val LocalReducedEffects = staticCompositionLocalOf { false }
private val LocalCompactDrawerLabels = staticCompositionLocalOf { false }
private val LocalDisplayFontFamily = staticCompositionLocalOf<FontFamily> { FontFamily.Default }
private val LocalMonoFontFamily = staticCompositionLocalOf<FontFamily> { FontFamily.Monospace }

private val LocalFrostedBackdrop = staticCompositionLocalOf<ImageBitmap?> { null }
private val LocalWallpaperAmbientColors = staticCompositionLocalOf<List<Color>> { emptyList() }
private val LocalWallpaperDynamicContainers = staticCompositionLocalOf<List<Color>> { emptyList() }
private val LocalAdaptiveSmokedFrost = staticCompositionLocalOf { false }
private val LocalWallpaperScrimAlpha = staticCompositionLocalOf { 0f }
private val LocalIsDarkTheme = staticCompositionLocalOf { false }
private val LocalGlobalBackdropMetrics = staticCompositionLocalOf<FrostedBackdropMetrics?> { null }
private val LocalFrostedGlobalPlan = staticCompositionLocalOf {
    FrostedSurfacePlan(polarity = FrostedGlassPolarity.DARK_GLASS)
}

object BoringThemeTokens {
    val reducedEffects: Boolean
        @Composable get() = LocalReducedEffects.current
    val compactDrawerLabels: Boolean
        @Composable get() = LocalCompactDrawerLabels.current
    val displayFontFamily: FontFamily
        @Composable get() = LocalDisplayFontFamily.current
    val monoFontFamily: FontFamily
        @Composable get() = LocalMonoFontFamily.current

    val surfaces: BoringSurfaceTokens
        @Composable get() = LocalBoringSurfaceTokens.current

    val visuals: BoringVisualTokens
        @Composable get() = LocalBoringVisualTokens.current

    val frostedBackdrop: ImageBitmap?
        @Composable get() = LocalFrostedBackdrop.current

    val wallpaperAmbientColors: List<Color>
        @Composable get() = LocalWallpaperAmbientColors.current

    val wallpaperDynamicContainers: List<Color>
        @Composable get() = LocalWallpaperDynamicContainers.current

    val adaptiveSmokedFrost: Boolean
        @Composable get() = LocalAdaptiveSmokedFrost.current

    val wallpaperScrimAlpha: Float
        @Composable get() = LocalWallpaperScrimAlpha.current

    val isDarkTheme: Boolean
        @Composable get() = LocalIsDarkTheme.current

    val globalBackdropMetrics: FrostedBackdropMetrics?
        @Composable get() = LocalGlobalBackdropMetrics.current

    val frostedGlobalPlan: FrostedSurfacePlan
        @Composable get() = LocalFrostedGlobalPlan.current
}

/**
 * Resolves coherent light/dark glass ink, border, and inner badge tokens for [SurfaceStyle.FROSTED].
 */
fun frostedSurfaceTokens(polarity: FrostedGlassPolarity): BoringSurfaceTokens = when (polarity) {
    FrostedGlassPolarity.LIGHT_GLASS -> BoringSurfaceTokens(
        style = SurfaceStyle.FROSTED,
        dockContainer = Color(0x1AF2F5FC),
        dockBorder = Color(0x33141822),
        cardContainer = Color(0x1AF3F6FD),
        cardBorder = Color(0x30141822),
        slotOutline = Color(0x38141822),
        badgeContainer = Color(0x30F8FAFF),
        badgeContent = Color(0xFF141822),
        contentOnOverlay = Color(0xFF141822),
        mutedOnOverlay = Color(0xFF20252B)
    )

    FrostedGlassPolarity.DARK_GLASS -> BoringSurfaceTokens(
        style = SurfaceStyle.FROSTED,
        dockContainer = Color(0x661E2634),
        dockBorder = Color(0x4DFFFFFF),
        cardContainer = Color(0x5218202C),
        cardBorder = Color(0x3DFFFFFF),
        slotOutline = Color(0x4DFFFFFF),
        badgeContainer = Color(0x99252D3B),
        badgeContent = Color(0xFFFDFEFF),
        contentOnOverlay = Color(0xFFFDFEFF),
        mutedOnOverlay = Color(0xFFD5DFEE)
    )
}

/**
 * Light-contrast accent color scheme applied strictly inside light-glass Frosted overlays
 * so accent bars, clock numerals, bars, and selected chips never wash out against bright pearl glass.
 */
fun frostedLightAccentColors(): ColorScheme = lightColorScheme(
    primary = Color(0xFF1F2024),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE4E5EA),
    onPrimaryContainer = Color(0xFF1A1B1F),
    secondary = Color(0xFF20252B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCE4F4),
    onSecondaryContainer = Color(0xFF141822),
    tertiary = Color(0xFF20252B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE3E8F2),
    onTertiaryContainer = Color(0xFF141822),
    surface = Color(0xFFF8FAFF),
    onSurface = Color(0xFF141822),
    surfaceVariant = Color(0xFFECEEF4),
    onSurfaceVariant = Color(0xFF20252B),
    surfaceContainerHigh = Color(0xFFE7ECF6),
    outline = Color(0xFF7B8494),
    outlineVariant = Color(0xFFC8CEDB),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B)
)

/**
 * Samples relative luminance metrics across an Android [ImageBitmap] (full image or [cropMetrics] `[x, y, w, h]`),
 * falling back to [ambientColors] when no backdrop bitmap is available.
 */
fun sampleFrostedBackdropMetrics(
    backdrop: ImageBitmap?,
    ambientColors: List<Color>,
    cropMetrics: IntArray? = null,
    gridSteps: Int = 8
): FrostedBackdropMetrics? {
    val androidBmp = backdrop?.let { runCatching { it.asAndroidBitmap() }.getOrNull() }
    if (androidBmp != null) {
        val srcX = cropMetrics?.getOrNull(0) ?: 0
        val srcY = cropMetrics?.getOrNull(1) ?: 0
        val srcW = (cropMetrics?.getOrNull(2) ?: androidBmp.width).coerceAtLeast(1)
        val srcH = (cropMetrics?.getOrNull(3) ?: androidBmp.height).coerceAtLeast(1)
        val maxX = (androidBmp.width - 1).coerceAtLeast(0)
        val maxY = (androidBmp.height - 1).coerceAtLeast(0)
        val n = gridSteps.coerceIn(2, 12)
        val samples = ArrayList<Int>(n * n)
        for (gy in 0 until n) {
            val py = (srcY + ((gy + 0.5f) / n) * srcH).roundToInt().coerceIn(0, maxY)
            for (gx in 0 until n) {
                val px = (srcX + ((gx + 0.5f) / n) * srcW).roundToInt().coerceIn(0, maxX)
                samples += androidBmp.getPixel(px, py)
            }
        }
        return FrostedContrastSolver.computeMetricsFromArgb(samples)
    }
    return FrostedContrastSolver.computeMetricsFromArgb(ambientColors.map { it.toArgb() })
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
    reducedEffects: Boolean = false,
    compactDrawerLabels: Boolean = false,
    neonPrimaryArgb: Long = NeonAccentPreset.ELECTRIC_CYAN.primaryArgb,
    frostedBackdrop: ImageBitmap? = null,
    frostedLightMaterial: ImageBitmap? = null,
    frostedDarkMaterial: ImageBitmap? = null,
    frostedMaterialScrimAlpha: Float = 0f,
    wallpaperAmbientColors: List<Color> = emptyList(),
    adaptiveSmokedFrost: Boolean = false,
    wallpaperScrimAlpha: Float = 0f,
    iconShapePreset: IconShapePreset = IconShapePreset.DEFAULT,
    iconScale: Float = 1.0f,
    drawerIconScale: Float = iconScale,
    iconPackPackage: String? = null,
    useSeparateDrawerIconPack: Boolean = false,
    drawerIconPackPackage: String? = null,
    themedIconsEnabled: Boolean = false,
    matchIconsToTheme: Boolean = true,
    fontPreset: FontFamilyPreset = FontFamilyPreset.SYSTEM,
    customFontFamily: FontFamily? = null,
    fontScale: Float = 1.0f,
    showHomeLabels: Boolean = true,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemReducedMotion = rememberSystemReducedMotion()
    val quietEffects = reducedEffects || systemReducedMotion
    val sourceMetrics = remember(frostedBackdrop, wallpaperAmbientColors) {
        sampleFrostedBackdropMetrics(frostedBackdrop, wallpaperAmbientColors, gridSteps = 12)
    }
    // Remember the family across wallpaper revisions; a local bounds change cannot select new ink.
    val polarityMemory = remember(darkTheme) {
        arrayOf(if (darkTheme) FrostedGlassPolarity.DARK_GLASS else FrostedGlassPolarity.LIGHT_GLASS)
    }
    val analysisScrim = if (frostedLightMaterial != null && frostedDarkMaterial != null) {
        frostedMaterialScrimAlpha
    } else wallpaperScrimAlpha
    val wallpaperPolarity = remember(sourceMetrics, analysisScrim, darkTheme) {
        FrostedContrastSolver.resolveWallpaperPolarity(sourceMetrics, polarityMemory[0], analysisScrim)
            .also { polarityMemory[0] = it }
    }
    // Tone mapping already creates the material; don't apply Home Readability Dim twice to it.
    val materialBackdrop = when (wallpaperPolarity) {
        FrostedGlassPolarity.LIGHT_GLASS -> frostedLightMaterial
        FrostedGlassPolarity.DARK_GLASS -> frostedDarkMaterial
    }
    val renderBackdrop = materialBackdrop ?: frostedBackdrop
    val materialScrim = if (materialBackdrop != null) 0f else wallpaperScrimAlpha
    val globalBackdropMetrics = remember(renderBackdrop, wallpaperAmbientColors) {
        sampleFrostedBackdropMetrics(renderBackdrop, wallpaperAmbientColors, gridSteps = 12)
    }
    val frostedGlobalPlan = remember(
        wallpaperPolarity, adaptiveSmokedFrost, materialScrim, quietEffects, globalBackdropMetrics
    ) {
        FrostedContrastSolver.resolveSurfacePlan(
            darkTheme = darkTheme,
            adaptiveSmokedFrost = adaptiveSmokedFrost,
            wallpaperScrimAlpha = materialScrim,
            reducedEffects = quietEffects,
            localMetrics = null,
            globalMetrics = globalBackdropMetrics,
            wallpaperPolarity = wallpaperPolarity
        )
    }
    val neonPalette = remember(neonPrimaryArgb) {
        deriveNeonPalette(Color(neonPrimaryArgb.toInt()))
    }
    val colorScheme = when (surfaceStyle) {
        SurfaceStyle.MATERIAL -> {
            val dynamic = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            val neutral = if (darkTheme) MinimalistDarkColors else MinimalistLightColors
            dynamic.copy(surface = neutral.surface, onSurface = neutral.onSurface,
                surfaceContainerLowest = neutral.surface, surfaceContainerLow = neutral.surface,
                surfaceContainer = neutral.surfaceVariant, surfaceContainerHigh = neutral.surfaceVariant,
                surfaceContainerHighest = neutral.surfaceVariant, onSurfaceVariant = neutral.onSurfaceVariant)
        }
        SurfaceStyle.FLUID_EXPRESSIVE -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        SurfaceStyle.MINIMALIST, SurfaceStyle.FROSTED -> {
            if (darkTheme) MinimalistDarkColors else MinimalistLightColors
        }
        SurfaceStyle.NEON -> neonPalette.colorScheme
        SurfaceStyle.NOTHING -> if (darkTheme) {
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
                badgeContent = Color(0xFFF5F5F7),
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
                badgeContent = Color(0xFF161618),
                contentOnOverlay = Color(0xFF161618),
                mutedOnOverlay = Color(0xFF5A5B63)
            )
        }

        // Material stays authentically flat, neutral-tonal, and restrained
        SurfaceStyle.MATERIAL -> BoringSurfaceTokens(
            style = surfaceStyle,
            dockContainer = colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
            dockBorder = colorScheme.outlineVariant.copy(alpha = 0.48f),
            cardContainer = colorScheme.surfaceContainer.copy(alpha = 0.96f),
            cardBorder = colorScheme.outlineVariant.copy(alpha = 0.45f),
            slotOutline = colorScheme.onSurface.copy(alpha = 0.14f),
            badgeContainer = colorScheme.secondaryContainer,
            badgeContent = colorScheme.onSecondaryContainer,
            contentOnOverlay = colorScheme.onSurface,
            mutedOnOverlay = colorScheme.onSurfaceVariant
        )

        // Fluid Expressive uses high-chroma M3 Expressive color-blocking & luminance-safe ink pairs
        SurfaceStyle.FLUID_EXPRESSIVE -> {
            val expressiveDock = lerp(
                colorScheme.primaryContainer,
                colorScheme.secondaryContainer,
                0.20f
            ).copy(alpha = 0.94f)
            val dockTop = lerp(expressiveDock, colorScheme.primaryContainer, 0.48f)
            val dockBottom = lerp(expressiveDock, colorScheme.tertiaryContainer, 0.36f)
            val dockInk = contrastSafeInkForGradient(
                backgrounds = listOf(expressiveDock, dockTop, dockBottom),
                preferred = colorScheme.onPrimaryContainer,
                fallback = colorScheme.onSurface
            )
            val expressiveCard = lerp(
                colorScheme.surfaceContainerHigh,
                colorScheme.primaryContainer,
                0.12f
            ).copy(alpha = 0.94f)
            val cardInk = contrastSafeInk(expressiveCard, colorScheme.onSurface, colorScheme.onPrimaryContainer)
            val badgeBg = colorScheme.tertiaryContainer.copy(alpha = 0.96f)
            val badgeInk = contrastSafeInk(badgeBg, colorScheme.onTertiaryContainer, colorScheme.onSurface)
            BoringSurfaceTokens(
                style = surfaceStyle,
                dockContainer = expressiveDock,
                dockBorder = lerp(colorScheme.primary, colorScheme.tertiary, 0.35f).copy(alpha = 0.36f),
                cardContainer = expressiveCard,
                cardBorder = lerp(colorScheme.tertiary, colorScheme.primary, 0.45f).copy(alpha = 0.24f),
                slotOutline = colorScheme.primary.copy(alpha = 0.42f),
                badgeContainer = badgeBg,
                badgeContent = badgeInk,
                contentOnOverlay = cardInk,
                mutedOnOverlay = cardInk.copy(alpha = 0.78f),
                dockContent = dockInk
            )
        }

        // Adaptive Frosted glass: Option B flips bright-backdrop glass to dark ink cleanly while preserving
        // smoked dark glass when wallpaper is dark, dimmed, or Adaptive Smoked Frost is enabled.
        SurfaceStyle.FROSTED -> frostedSurfaceTokens(frostedGlobalPlan.polarity)

        // Deep OLED obsidian glass with user-chosen neon primary & derived secondary highlights
        SurfaceStyle.NEON -> neonPalette.surfaceTokens

        // Nothing-inspired industrial monochrome: true OLED void/chalk, crisp hairlines & dot-matrix
        SurfaceStyle.NOTHING -> if (darkTheme) {
            BoringSurfaceTokens(
                style = surfaceStyle,
                dockContainer = Color(0xF008080A),
                dockBorder = Color(0x47FFFFFF),
                cardContainer = Color(0xF20B0B0D),
                cardBorder = Color(0x42FFFFFF),
                slotOutline = Color(0x3DFFFFFF),
                badgeContainer = Color(0xFF1B1B1F),
                badgeContent = Color(0xFFF5F5F5),
                contentOnOverlay = Color(0xFFF5F5F5),
                mutedOnOverlay = Color(0xFFA2A2AA)
            )
        } else {
            BoringSurfaceTokens(
                style = surfaceStyle,
                dockContainer = Color(0xF4F5F4EF),
                dockBorder = Color(0x3A000000),
                cardContainer = Color(0xF5F6F5F0),
                cardBorder = Color(0x33000000),
                slotOutline = Color(0x30000000),
                badgeContainer = Color(0xFFE3E1DA),
                badgeContent = Color(0xFF0E0E10),
                contentOnOverlay = Color(0xFF0E0E10),
                mutedOnOverlay = Color(0xFF55555D)
            )
        }
    }

    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val dynamicLightPalette = remember(context, configuration, wallpaperAmbientColors, frostedBackdrop) {
        dynamicLightColorScheme(context)
    }
    val dynamicPalette = remember(context, configuration, darkTheme, wallpaperAmbientColors, frostedBackdrop, dynamicLightPalette) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightPalette
    }
    val dynamicContainers = remember(dynamicLightPalette, dynamicPalette) {
        listOf(
            dynamicLightPalette.primaryContainer,
            dynamicLightPalette.tertiaryContainer,
            dynamicLightPalette.secondaryContainer,
            dynamicPalette.primary
        )
    }

    val resolvedThemeIconStyle = if (matchIconsToTheme) {
        when (surfaceStyle) {
            SurfaceStyle.NOTHING -> BuiltinThemeIconStyle.DOT_MATRIX
            SurfaceStyle.NEON -> BuiltinThemeIconStyle.NEON_OUTLINE
            SurfaceStyle.FROSTED -> BuiltinThemeIconStyle.GLASS
            SurfaceStyle.MINIMALIST -> BuiltinThemeIconStyle.MONOCHROME
            SurfaceStyle.FLUID_EXPRESSIVE -> BuiltinThemeIconStyle.EXPRESSIVE_DUOTONE
            SurfaceStyle.MATERIAL -> BuiltinThemeIconStyle.MATERIAL_TONAL
        }
    } else {
        BuiltinThemeIconStyle.STANDARD
    }
    val (resolvedIconBg, resolvedIconFg, resolvedIconAccent) = if (matchIconsToTheme) {
        when (surfaceStyle) {
            SurfaceStyle.NOTHING -> Triple(
                if (darkTheme) Color(0xFF0D0D0F) else Color(0xFFECEBE6),
                if (darkTheme) Color(0xFFF5F5F5) else Color(0xFF101012),
                Color(0xFFD71921)
            )
            SurfaceStyle.NEON -> Triple(
                Color(0xFF060A10),
                colorScheme.primary,
                colorScheme.secondary
            )
            SurfaceStyle.FROSTED -> {
                val lightGlass = surfaceTokens.contentOnOverlay.luminance() < 0.5f
                Triple(
                    if (lightGlass) Color(0xFFEAF0F8) else Color(0xFF202A38),
                    if (lightGlass) Color(0xFF141822) else Color(0xFFF5F8FF),
                    Color.Transparent
                )
            }
            SurfaceStyle.MINIMALIST -> Triple(
                if (darkTheme) Color(0xFF111113) else Color(0xFFF7F7F8),
                if (darkTheme) Color(0xFFF5F5F7) else Color(0xFF141416),
                Color.Transparent
            )
            SurfaceStyle.MATERIAL -> Triple(
                colorScheme.primaryContainer,
                colorScheme.onPrimaryContainer,
                Color.Transparent
            )
            SurfaceStyle.FLUID_EXPRESSIVE -> Triple(
                colorScheme.primaryContainer,
                colorScheme.onPrimaryContainer,
                colorScheme.tertiary
            )
        }
    } else {
        Triple(dynamicPalette.primaryContainer, dynamicPalette.onPrimaryContainer, Color.Transparent)
    }

    val visualTokens = BoringVisualTokens(
        iconShapePreset = iconShapePreset,
        iconShape = iconShapePreset.toComposeShape(),
        iconScale = iconScale,
        drawerIconScale = drawerIconScale,
        iconPackPackage = iconPackPackage,
        drawerIconPackPackage = if (useSeparateDrawerIconPack) drawerIconPackPackage else iconPackPackage,
        themedIconsEnabled = themedIconsEnabled || matchIconsToTheme,
        themeIconStyle = resolvedThemeIconStyle,
        themedBgColorArgb = resolvedIconBg.toArgb(),
        themedFgColorArgb = resolvedIconFg.toArgb(),
        themedAccentColorArgb = if (resolvedIconAccent == Color.Transparent) 0 else resolvedIconAccent.toArgb(),
        showHomeLabels = showHomeLabels
    )

    val isNothingAutoFont = surfaceStyle == SurfaceStyle.NOTHING && fontPreset == FontFamilyPreset.SYSTEM
    val isDotMatrixPreset = fontPreset == FontFamilyPreset.DOT_MATRIX
    val resolvedDisplayFont = when {
        isNothingAutoFont || isDotMatrixPreset -> DotoFontFamily
        else -> presetFontFamily(fontPreset, customFontFamily)
    }
    val resolvedBodyFont = when {
        isNothingAutoFont || isDotMatrixPreset -> SpaceGroteskFontFamily
        else -> presetFontFamily(fontPreset, customFontFamily)
    }
    val resolvedMonoFont = when {
        isNothingAutoFont || isDotMatrixPreset -> SpaceMonoFontFamily
        else -> FontFamily.Monospace
    }

    val scaledTypography = remember(resolvedDisplayFont, resolvedBodyFont, resolvedMonoFont, isNothingAutoFont, isDotMatrixPreset, fontScale) {
        if (isNothingAutoFont || isDotMatrixPreset) {
            buildNothingPairedTypography(
                displayFont = resolvedDisplayFont,
                bodyFont = resolvedBodyFont,
                monoFont = resolvedMonoFont,
                scale = fontScale,
                dotTitles = isDotMatrixPreset
            )
        } else {
            buildScaledTypography(resolvedBodyFont, fontScale)
        }
    }

    CompositionLocalProvider(
        LocalBoringSurfaceTokens provides surfaceTokens,
        LocalReducedEffects provides quietEffects,
        LocalCompactDrawerLabels provides compactDrawerLabels,
        LocalDisplayFontFamily provides resolvedDisplayFont,
        LocalMonoFontFamily provides resolvedMonoFont,
        LocalBoringVisualTokens provides visualTokens,
        LocalFrostedBackdrop provides renderBackdrop,
        LocalWallpaperAmbientColors provides wallpaperAmbientColors,
        LocalWallpaperDynamicContainers provides dynamicContainers,
        LocalAdaptiveSmokedFrost provides adaptiveSmokedFrost,
        LocalWallpaperScrimAlpha provides materialScrim.coerceIn(0f, 1f),
        LocalIsDarkTheme provides darkTheme,
        LocalGlobalBackdropMetrics provides globalBackdropMetrics,
        LocalFrostedGlobalPlan provides frostedGlobalPlan
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = scaledTypography,
            content = content
        )
    }
}

/**
 * Provides localized Frosted glass surface tokens (and light-contrast Material 3 accent colors
 * when [plan] resolves to [FrostedGlassPolarity.LIGHT_GLASS]) inside a card, widget, folder, dock, or popup.
 * Preserves outer Dark Mode system sheets/dialogs cleanly.
 */
@Composable
fun ProvideFrostedSurfaceContrast(
    plan: FrostedSurfacePlan,
    content: @Composable () -> Unit
) {
    val currentTokens = BoringThemeTokens.surfaces
    if (currentTokens.style != SurfaceStyle.FROSTED) {
        content()
        return
    }
    val nextTokens = remember(plan.polarity) { frostedSurfaceTokens(plan.polarity) }
    val needLightAccents = plan.polarity == FrostedGlassPolarity.LIGHT_GLASS && BoringThemeTokens.isDarkTheme
    CompositionLocalProvider(LocalContentColor provides nextTokens.contentOnOverlay) {
        ProvideSurfaceTokens(
            tokens = nextTokens,
            useLightColorScheme = needLightAccents,
            useDarkColorScheme = plan.polarity == FrostedGlassPolarity.DARK_GLASS && !BoringThemeTokens.isDarkTheme,
            content = content
        )
    }
}

/**
 * Overrides [BoringThemeTokens.surfaces] locally (for example, inside custom-tinted Dock backgrounds).
 */
@Composable
fun ProvideSurfaceTokens(
    tokens: BoringSurfaceTokens,
    useLightColorScheme: Boolean = false,
    useDarkColorScheme: Boolean = false,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalBoringSurfaceTokens provides tokens) {
        if (useLightColorScheme) {
            val lightAccents = remember { frostedLightAccentColors() }
            MaterialTheme(
                colorScheme = lightAccents,
                typography = MaterialTheme.typography,
                shapes = MaterialTheme.shapes,
                content = content
            )
        } else if (useDarkColorScheme) {
            MaterialTheme(
                colorScheme = MinimalistDarkColors,
                typography = MaterialTheme.typography,
                shapes = MaterialTheme.shapes,
                content = content
            )
        } else {
            content()
        }
    }
}

private data class DerivedNeonPalette(
    val colorScheme: ColorScheme,
    val surfaceTokens: BoringSurfaceTokens
)

private fun contrastSafeInk(background: Color, preferred: Color, fallback: Color): Color {
    return contrastSafeInkForGradient(listOf(background), preferred, fallback)
}

private fun contrastSafeInkForGradient(backgrounds: List<Color>, preferred: Color, fallback: Color): Color {
    val compositedBgs = backgrounds.map { it.compositeOver(Color(0xFF141416)) }
    fun minRatio(ink: Color): Float = compositedBgs.minOf { bg ->
        val a = ink.compositeOver(bg).luminance()
        val b = bg.luminance()
        (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
    }
    return listOf(preferred, fallback, Color(0xFF101116), Color(0xFFFAFAFD))
        .firstOrNull { minRatio(it) >= 4.5f }
        ?: if (minRatio(Color(0xFF101116)) >= minRatio(Color(0xFFFAFAFD))) Color(0xFF101116) else Color(0xFFFAFAFD)
}

private fun contrastInkFor(background: Color): Color =
    if (background.luminance() > 0.46f) Color(0xFF071018) else Color(0xFFF4FBFF)

private fun deriveNeonPalette(primaryColor: Color): DerivedNeonPalette {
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
    val onPrimaryInk = contrastInkFor(primaryColor)
    val onSecondaryInk = contrastInkFor(secondaryColor)

    val scheme = darkColorScheme(
        primary = primaryColor,
        onPrimary = onPrimaryInk,
        primaryContainer = containerTint,
        onPrimaryContainer = Color(0xFFF2FBFF),
        secondary = secondaryColor,
        onSecondary = onSecondaryInk,
        secondaryContainer = lerp(Color(0xFF0E1A28), secondaryColor, 0.22f),
        onSecondaryContainer = Color(0xFFF2FBFF),
        tertiary = tertiaryColor,
        onTertiary = contrastInkFor(tertiaryColor),
        background = obsidianBg,
        onBackground = Color(0xFFF2FBFF),
        surface = obsidianBg,
        onSurface = Color(0xFFF2FBFF),
        surfaceContainer = cardBase,
        surfaceContainerLow = lerp(Color(0xFF070C14), primaryColor, 0.05f),
        surfaceContainerHigh = surfaceHigh,
        surfaceContainerHighest = lerp(Color(0xFF152438), primaryColor, 0.18f),
        surfaceVariant = surfaceHigh,
        onSurfaceVariant = lerp(Color(0xFF9FB4C8), primaryColor, 0.22f),
        outline = primaryColor.copy(alpha = 0.62f),
        outlineVariant = primaryColor.copy(alpha = 0.30f)
    )

    val tokens = BoringSurfaceTokens(
        style = SurfaceStyle.NEON,
        dockContainer = cardBase.copy(alpha = 0.88f),
        dockBorder = primaryColor.copy(alpha = 0.82f),
        cardContainer = cardBase.copy(alpha = 0.86f),
        cardBorder = primaryColor.copy(alpha = 0.70f),
        slotOutline = primaryColor.copy(alpha = 0.36f),
        badgeContainer = containerTint.copy(alpha = 0.92f),
        badgeContent = Color(0xFFF2FBFF),
        contentOnOverlay = Color(0xFFF2FBFF),
        mutedOnOverlay = lerp(Color(0xFFA7BCCF), primaryColor, 0.20f)
    )

    return DerivedNeonPalette(colorScheme = scheme, surfaceTokens = tokens)
}

private val MontserratFontFamily = FontFamily(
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

private val PoppinsFontFamily = FontFamily(
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
    Font(R.font.poppins_semibold, FontWeight.SemiBold),
    Font(R.font.poppins_bold, FontWeight.Bold)
)

/** Open-source dot-matrix variable font (round dots matching Nothing's NDot aesthetic). */
val DotoFontFamily = FontFamily(
    Font(
        resId = R.font.doto_variable,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(500),
            FontVariation.Setting("ROND", 100f)
        )
    ),
    Font(
        resId = R.font.doto_variable,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(600),
            FontVariation.Setting("ROND", 100f)
        )
    ),
    Font(
        resId = R.font.doto_variable,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(700),
            FontVariation.Setting("ROND", 100f)
        )
    ),
    Font(
        resId = R.font.doto_variable,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(800),
            FontVariation.Setting("ROND", 100f)
        )
    )
)

/** Geometric neo-grotesque pairing for Nothing body copy & crisp industrial UI. */
val SpaceGroteskFontFamily = FontFamily(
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

/** Crisp technical monospace pairing for Nothing metadata, dates, badges & tabular counters. */
val SpaceMonoFontFamily = FontFamily(
    Font(R.font.space_mono_regular, FontWeight.Normal),
    Font(R.font.space_mono_regular, FontWeight.Medium),
    Font(R.font.space_mono_bold, FontWeight.SemiBold),
    Font(R.font.space_mono_bold, FontWeight.Bold)
)

fun presetFontFamily(
    preset: FontFamilyPreset,
    customFontFamily: FontFamily? = null
): FontFamily = when (preset) {
    FontFamilyPreset.SYSTEM -> FontFamily.Default
    FontFamilyPreset.MONTSERRAT -> MontserratFontFamily
    FontFamilyPreset.POPPINS -> PoppinsFontFamily
    FontFamilyPreset.DOT_MATRIX -> DotoFontFamily
    FontFamilyPreset.SPACE_GROTESK -> SpaceGroteskFontFamily
    FontFamilyPreset.SPACE_MONO -> SpaceMonoFontFamily
    FontFamilyPreset.SANS_CLEAN -> FontFamily.SansSerif
    FontFamilyPreset.SERIF_EDITORIAL -> FontFamily.Serif
    FontFamilyPreset.MONOSPACE_TECH -> FontFamily.Monospace
    FontFamilyPreset.CUSTOM -> customFontFamily ?: FontFamily.Default
}

private fun buildNothingPairedTypography(
    displayFont: FontFamily,
    bodyFont: FontFamily,
    monoFont: FontFamily,
    scale: Float,
    dotTitles: Boolean
): Typography {
    val base = Typography()
    fun TextStyle.role(font: FontFamily, trackingEm: Float? = null): TextStyle = copy(
        fontFamily = font,
        fontSize = fontSize * scale,
        lineHeight = lineHeight * scale,
        letterSpacing = if (trackingEm != null) fontSize * scale * trackingEm else letterSpacing,
        shadow = null
    )
    return Typography(
        displayLarge = base.displayLarge.role(displayFont, 0.02f),
        displayMedium = base.displayMedium.role(displayFont, 0.02f),
        displaySmall = base.displaySmall.role(displayFont, 0.025f),
        headlineLarge = base.headlineLarge.role(displayFont, 0.02f),
        headlineMedium = base.headlineMedium.role(displayFont, 0.025f),
        headlineSmall = base.headlineSmall.role(displayFont, 0.03f),
        titleLarge = base.titleLarge.role(displayFont, 0.03f),
        titleMedium = base.titleMedium.role(if (dotTitles) displayFont else bodyFont, if (dotTitles) 0.02f else 0.0f),
        titleSmall = base.titleSmall.role(bodyFont, 0.01f),
        bodyLarge = base.bodyLarge.role(bodyFont),
        bodyMedium = base.bodyMedium.role(bodyFont),
        bodySmall = base.bodySmall.role(bodyFont),
        labelLarge = base.labelLarge.role(monoFont, 0.04f),
        labelMedium = base.labelMedium.role(monoFont, 0.05f),
        labelSmall = base.labelSmall.role(monoFont, 0.04f)
    )
}

private fun buildScaledTypography(fontFamily: FontFamily, scale: Float): Typography {
    val base = Typography()
    fun TextStyle.applyScale(): TextStyle = copy(
        fontFamily = fontFamily,
        fontSize = fontSize * scale,
        lineHeight = lineHeight * scale,
        shadow = null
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
