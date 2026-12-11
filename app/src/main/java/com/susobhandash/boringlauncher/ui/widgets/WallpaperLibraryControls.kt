package com.susobhandash.boringlauncher.ui.widgets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.susobhandash.boringlauncher.core.model.SurfaceStyle
import com.susobhandash.boringlauncher.data.wallpaper.SavedWallpaper
import com.susobhandash.boringlauncher.data.wallpaper.WallpaperEngine
import com.susobhandash.boringlauncher.data.wallpaper.WallpaperLibrary
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.ui.theme.ThemedActionPill
import com.susobhandash.boringlauncher.ui.theme.ThemedLauncherDialog
import com.susobhandash.boringlauncher.ui.theme.launcherControlColors
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics
import kotlinx.coroutines.launch

/** Shared widget menu and settings library; no provider grant is required to restore private copies. */
@Composable
fun WallpaperLibraryControls(
    engine: WallpaperEngine,
    compact: Boolean = false,
    isBusy: Boolean = false,
    busyIndicatorInk: Color? = null
) {
    val state by engine.library.state.collectAsStateWithLifecycle()
    val libraryProblem by engine.library.problem.collectAsStateWithLifecycle()
    val action by engine.widgetAction.collectAsStateWithLifecycle()
    val busy = isBusy || action.busy
    val scope = rememberCoroutineScope()
    val haptics = rememberBoringHaptics()
    var menu by remember { mutableStateOf(false) }
    var chooser by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    val previousEntry = remember(state.entries, state.previousId) {
        state.entries.firstOrNull { it.id == state.previousId }
    }
    val currentEntry = remember(state.entries, state.currentId) {
        state.entries.firstOrNull { it.id == state.currentId }
    }

    fun restore(id: String? = null) {
        scope.launch {
            val result = engine.performWidgetAction {
                if (id == null) engine.applyPreviousWallpaper() else engine.applySavedWallpaper(id)
            }
            result.onFailure { error = it.message ?: "Could not apply saved wallpaper"; haptics.reject() }
                .onSuccess {
                    message = it
                    if (it.contains("History unavailable:")) { error = it; haptics.reject() } else haptics.confirm()
                }
        }
    }

    fun favourite(id: String? = null) {
        scope.launch {
            runCatching { engine.library.toggleFavourite(id) }
                .onFailure { error = it.message; haptics.reject() }
                .onSuccess { message = "Favourites updated"; haptics.tick() }
        }
    }

    if (compact) {
        val controls = launcherControlColors()
        val isFlat = BoringThemeTokens.surfaces.style == SurfaceStyle.MATERIAL
        Box(contentAlignment = Alignment.Center) {
            if (busy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = busyIndicatorInk ?: LocalContentColor.current,
                    strokeWidth = 2.dp
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 34.dp, height = 44.dp)
                        .clip(CircleShape)
                        .clickable { menu = true; haptics.tap() }
                ) {
                    Icon(Icons.Outlined.MoreHoriz, "Wallpaper actions")
                }
            }
            DropdownMenu(
                expanded = menu,
                onDismissRequest = { menu = false },
                shape = RoundedCornerShape(if (isFlat) 16.dp else 22.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.985f),
                border = BorderStroke(1.dp, controls.border)
            ) {
                val prevThumb by produceState<ImageBitmap?>(initialValue = null, key1 = previousEntry?.id) {
                    value = previousEntry?.let { engine.library.decodeThumbnail(it.id, maxDimPx = 120) }
                }
                DropdownMenuItem(
                    text = {
                        Column {
                            Text("Previous wallpaper", fontWeight = FontWeight.Medium)
                            if (previousEntry != null) {
                                Text(
                                    text = previousEntry.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    leadingIcon = {
                        if (prevThumb != null) {
                            Image(
                                bitmap = prevThumb!!,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(width = 24.dp, height = 34.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                        } else {
                            Icon(Icons.Outlined.History, contentDescription = null)
                        }
                    },
                    enabled = state.previousId != null && !busy,
                    onClick = { menu = false; restore() }
                )
                DropdownMenuItem(
                    text = { Text(if (state.currentFavourite) "Remove favourite" else "Favourite current") },
                    leadingIcon = {
                        Icon(
                            imageVector = if (state.currentFavourite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = null
                        )
                    },
                    enabled = state.currentId != null && !busy,
                    onClick = { menu = false; favourite() }
                )
                DropdownMenuItem(
                    text = { Text("Favourites (${state.favourites.size})") },
                    leadingIcon = { Icon(Icons.Outlined.CollectionsBookmark, contentDescription = null) },
                    onClick = { menu = false; chooser = true }
                )
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Saved wallpapers", style = MaterialTheme.typography.titleSmall)
            if (currentEntry != null || previousEntry != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    currentEntry?.let { cur ->
                        SavedSlotPreviewCard(
                            engine = engine,
                            entry = cur,
                            badge = "Current",
                            enabled = false,
                            onClick = {},
                            modifier = Modifier.weight(1f)
                        )
                    }
                    previousEntry?.let { prev ->
                        SavedSlotPreviewCard(
                            engine = engine,
                            entry = prev,
                            badge = "Previous",
                            enabled = !busy,
                            onClick = { restore() },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (currentEntry == null || previousEntry == null) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { restore() }, enabled = !busy && state.previousId != null) {
                    Text("Previous")
                }
                OutlinedButton(onClick = { chooser = true }, enabled = !busy) {
                    Text("Favourites (${state.favourites.size})")
                }
            }
            TextButton(onClick = { favourite() }, enabled = !busy && state.currentId != null) {
                Text(if (state.currentFavourite) "Remove current favourite" else "Favourite current wallpaper")
            }
            Text(
                text = "Up to 24 favourites plus current/previous, within 64 MB. Private device-local copies; excluded from JSON backup. Applies to your selected Home/Lock target without changing rotation source.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            (libraryProblem ?: message)?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
        }
    }

    if (chooser) {
        val tokens = BoringThemeTokens.surfaces
        ThemedLauncherDialog(
            title = "Favourite wallpapers",
            subtitle = if (state.favourites.isEmpty()) null else "${state.favourites.size} of ${WallpaperLibrary.MAX_FAVOURITES} saved • Tap to apply",
            onDismiss = { chooser = false }
        ) {
            if (libraryProblem != null) {
                Text(
                    text = libraryProblem!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            } else if (state.favourites.isEmpty()) {
                Text(
                    text = "Apply a wallpaper with the launcher, then choose Favourite current.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.mutedOnOverlay
                )
            } else {
                val rows = remember(state.favourites) { state.favourites.chunked(2) }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rows.forEach { rowEntries ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowEntries.forEach { entry ->
                                FavouriteWallpaperPreviewCard(
                                    engine = engine,
                                    entry = entry,
                                    isCurrent = entry.id == state.currentId,
                                    isPrevious = entry.id == state.previousId,
                                    enabled = !busy,
                                    onApply = {
                                        chooser = false
                                        restore(entry.id)
                                    },
                                    onRemove = { favourite(entry.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowEntries.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                ThemedActionPill(
                    label = "Close",
                    onClick = { chooser = false }
                )
            }
        }
    }

    error?.let { description ->
        ThemedLauncherDialog(
            title = "Wallpaper unavailable",
            onDismiss = { error = null }
        ) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = BoringThemeTokens.surfaces.contentOnOverlay
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                ThemedActionPill(
                    label = "OK",
                    primary = true,
                    onClick = { error = null }
                )
            }
        }
    }
}

@Composable
private fun SavedSlotPreviewCard(
    engine: WallpaperEngine,
    entry: SavedWallpaper,
    badge: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val thumb by produceState<ImageBitmap?>(initialValue = null, key1 = entry.id) {
        value = engine.library.decodeThumbnail(entry.id, maxDimPx = 180)
    }
    val shape = RoundedCornerShape(14.dp)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 36.dp, height = 50.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                if (thumb != null) {
                    Image(
                        bitmap = thumb!!,
                        contentDescription = entry.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Wallpaper,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FavouriteWallpaperPreviewCard(
    engine: WallpaperEngine,
    entry: SavedWallpaper,
    isCurrent: Boolean,
    isPrevious: Boolean,
    enabled: Boolean,
    onApply: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = BoringThemeTokens.surfaces
    val isFlat = tokens.style == SurfaceStyle.MATERIAL
    val cardShape = RoundedCornerShape(if (isFlat) 14.dp else 18.dp)
    val thumb by produceState<ImageBitmap?>(initialValue = null, key1 = entry.id) {
        value = engine.library.decodeThumbnail(entry.id, maxDimPx = 360)
    }

    Box(
        modifier = modifier
            .aspectRatio(0.66f)
            .clip(cardShape)
            .background(tokens.badgeContainer)
            .border(
                width = if (isCurrent) 2.dp else 1.dp,
                color = if (isCurrent) MaterialTheme.colorScheme.primary else tokens.cardBorder,
                shape = cardShape
            )
            .clickable(enabled = enabled, onClick = onApply)
    ) {
        if (thumb != null) {
            Image(
                bitmap = thumb!!,
                contentDescription = entry.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Wallpaper,
                    contentDescription = null,
                    tint = tokens.mutedOnOverlay,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        val statusLabel = when {
            isCurrent -> "Current"
            isPrevious -> "Previous"
            else -> null
        }
        if (statusLabel != null) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isCurrent) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.62f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isCurrent) MaterialTheme.colorScheme.onPrimary else Color.White,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(42.dp)
                .clickable(enabled = enabled, onClick = onRemove),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.56f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Remove ${entry.title}",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.78f)
                        )
                    )
                )
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
