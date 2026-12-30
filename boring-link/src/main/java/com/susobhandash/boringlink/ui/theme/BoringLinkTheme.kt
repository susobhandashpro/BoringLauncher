package com.susobhandash.boringlink.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val BoringAccent = Color(0xFFFF6B35)

private val DarkScheme = darkColorScheme(
    primary = BoringAccent,
    onPrimary = Color(0xFF1A0B04),
    primaryContainer = Color(0xFF3E1C0E),
    onPrimaryContainer = Color(0xFFFFDBCC),
    secondary = Color(0xFFE5DFD5),
    onSecondary = Color(0xFF19191C),
    secondaryContainer = Color(0xFF27272C),
    onSecondaryContainer = Color(0xFFECE7DF),
    background = Color(0xFF0E0E11),
    onBackground = Color(0xFFF5F2EA),
    surface = Color(0xFF0E0E11),
    onSurface = Color(0xFFF5F2EA),
    surfaceContainer = Color(0xFF17171B),
    surfaceContainerHigh = Color(0xFF1F1F24),
    onSurfaceVariant = Color(0xFFA7A4A0),
    outline = Color(0xFF383840)
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFFD94F1E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE1D4),
    onPrimaryContainer = Color(0xFF3A1203),
    secondary = Color(0xFF2A2A30),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE9E5DC),
    onSecondaryContainer = Color(0xFF1D1D20),
    background = Color(0xFFF5F2EA),
    onBackground = Color(0xFF17171A),
    surface = Color(0xFFF5F2EA),
    onSurface = Color(0xFF17171A),
    surfaceContainer = Color(0xFFECE8DE),
    surfaceContainerHigh = Color(0xFFE2DDD1),
    onSurfaceVariant = Color(0xFF5D5B56),
    outline = Color(0xFFC8C2B6)
)

@Composable
fun BoringLinkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        content = content
    )
}
