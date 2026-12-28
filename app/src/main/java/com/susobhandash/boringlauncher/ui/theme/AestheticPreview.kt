package com.susobhandash.boringlauncher.ui.theme

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.susobhandash.boringlauncher.core.model.SurfaceStyle
import com.susobhandash.boringlauncher.data.preferences.LauncherPreferences

/** Observe the system animation preference without requiring an activity restart. */
@Composable
fun rememberSystemReducedMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    fun readDisabled() = Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    var disabled by remember(resolver) { mutableStateOf(readDisabled()) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { disabled = readDisabled() }
        }
        resolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer)
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return disabled
}

/** Theme-local sample composition: no preference writes until Apply is pressed. */
@Composable
fun AestheticPreview(style: SurfaceStyle, preferences: LauncherPreferences) {
    val backdrop = BoringThemeTokens.frostedBackdrop
    val ambient = BoringThemeTokens.wallpaperAmbientColors
    BoringTheme(
        surfaceStyle = style,
        neonPrimaryArgb = preferences.neonPrimaryArgb,
        reducedEffects = preferences.reducedEffects,
        fontPreset = preferences.fontPreset,
        fontScale = preferences.fontScale,
        frostedBackdrop = backdrop,
        wallpaperAmbientColors = ambient,
        adaptiveSmokedFrost = preferences.adaptiveSmokedFrost,
        wallpaperScrimAlpha = preferences.wallpaperScrimAlpha
    ) {
        val tokens = BoringThemeTokens.surfaces
        val sampleWallpaper = Brush.linearGradient(ambient.takeIf { it.size >= 2 }
            ?: listOf(Color(0xFF27374B), Color(0xFF716875), Color(0xFF47546A)))
        val scrimAlpha = preferences.wallpaperScrimAlpha.coerceIn(0f, 1f)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(2) { pane ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.fillMaxWidth().height(204.dp).clip(RoundedCornerShape(20.dp))
                            .background(sampleWallpaper).border(0.75.dp, tokens.cardBorder, RoundedCornerShape(20.dp))) {
                            if (backdrop != null) Image(backdrop, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                            if (scrimAlpha > 0.005f) {
                                Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = scrimAlpha)))
                            }
                            if (pane == 0) {
                                val clockInk = if (style == SurfaceStyle.FROSTED) tokens.contentOnOverlay else Color.White
                                val dateInk = if (style == SurfaceStyle.FROSTED) tokens.mutedOnOverlay else Color.White.copy(alpha = 0.8f)
                                Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text(
                                            "09:41",
                                            style = MaterialTheme.typography.headlineMedium.withContrastWallpaperShadow(clockInk),
                                            color = clockInk,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            if (style == SurfaceStyle.NOTHING) "● SAT · 28 DEC" else "SATURDAY",
                                            style = MaterialTheme.typography.labelSmall.withContrastWallpaperShadow(clockInk),
                                            color = if (style == SurfaceStyle.NOTHING) Color(0xFFD71921) else dateInk
                                        )
                                    }
                                    Surface(shape = RoundedCornerShape(24.dp), color = tokens.dockContainer, border = androidx.compose.foundation.BorderStroke(0.7.dp, tokens.dockBorder)) {
                                        Row(Modifier.fillMaxWidth().nothingDotMatrix(enabled = style == SurfaceStyle.NOTHING).padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                            listOf(Icons.Outlined.Phone, Icons.Outlined.ChatBubbleOutline, Icons.Outlined.CameraAlt).forEach {
                                                Icon(it, null, tint = tokens.contentOnOverlay, modifier = Modifier.size(20.dp))
                                            }
                                        }
                                    }
                                }
                            } else {
                                ProvideFrostedSurfaceContrast(BoringThemeTokens.frostedGlobalPlan) {
                                    val cardTokens = BoringThemeTokens.surfaces
                                    val brushes = rememberSurfaceBrushes(cardTokens)
                                    Box(
                                        Modifier.fillMaxSize()
                                            .padding(top = 28.dp)
                                            .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                                    ) {
                                        if (style == SurfaceStyle.FROSTED) {
                                            FrostedGlassBackdropLayer(modifier = Modifier.matchParentSize(), panel = true)
                                        }
                                        Column(
                                            Modifier.fillMaxSize()
                                                .background(
                                                    if (style == SurfaceStyle.FROSTED) brushes.cardFill
                                                    else Brush.verticalGradient(listOf(cardTokens.cardContainer, cardTokens.cardContainer))
                                                )
                                                .nothingDotMatrix(enabled = style == SurfaceStyle.NOTHING)
                                                .padding(12.dp)
                                        ) {
                                            Text("Apps", style = MaterialTheme.typography.titleSmall, color = cardTokens.contentOnOverlay)
                                            Spacer(Modifier.height(12.dp))
                                            repeat(2) { row ->
                                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                    listOf(Icons.Outlined.Photo, Icons.Outlined.Event, Icons.Outlined.Settings).forEach { icon ->
                                                        Surface(shape = CircleShape, color = cardTokens.badgeContainer) {
                                                            Icon(icon, null, tint = cardTokens.badgeContent, modifier = Modifier.padding(7.dp).size(18.dp))
                                                        }
                                                    }
                                                }
                                                Spacer(Modifier.height(10.dp))
                                            }
                                            Surface(shape = RoundedCornerShape(16.dp), color = cardTokens.badgeContainer) {
                                                Text("Search apps", style = MaterialTheme.typography.labelSmall, color = cardTokens.badgeContent,
                                                    modifier = Modifier.fillMaxWidth().padding(10.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Text(if (pane == 0) "Home" else "Drawer", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
            Text(style.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
