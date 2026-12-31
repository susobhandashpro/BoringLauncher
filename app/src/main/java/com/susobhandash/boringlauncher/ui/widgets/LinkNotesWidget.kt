package com.susobhandash.boringlauncher.ui.widgets

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.susobhandash.boringlauncher.core.model.LinkNoteItem
import com.susobhandash.boringlauncher.core.model.LinkNotesCodec
import com.susobhandash.boringlauncher.core.model.SurfaceStyle
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.ui.theme.FrostedGlassBackdropLayer
import com.susobhandash.boringlauncher.ui.theme.ProvideFrostedSurfaceContrast
import com.susobhandash.boringlauncher.ui.theme.ThemedActionPill
import com.susobhandash.boringlauncher.ui.theme.ThemedLauncherDialog
import com.susobhandash.boringlauncher.ui.theme.neonGlowBorder
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics
import com.susobhandash.boringlauncher.ui.theme.rememberFrostedLayerState
import com.susobhandash.boringlauncher.ui.theme.rememberResolvedSurfaceTokensAndBrushes
import com.susobhandash.boringlauncher.ui.theme.tactilePressScale

private fun copyToClipboard(context: Context, label: String, text: String) {
    context.getSystemService(ClipboardManager::class.java)
        ?.setPrimaryClip(ClipData.newPlainText(label, text))
}

/**
 * Built-in Link Notes widget capturing browser shares & dropped shortcuts as visitable,
 * copy-pasteable text notes for manual backup.
 */
@Composable
fun LinkNotesWidgetCard(
    items: List<LinkNoteItem>,
    isMoveSource: Boolean,
    isDropTarget: Boolean = false,
    transparentBackground: Boolean = false,
    onOpenItem: (LinkNoteItem) -> Unit,
    onOpenManager: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = rememberBoringHaptics()
    val frostedState = if (!transparentBackground) rememberFrostedLayerState() else null
    val (tokens, brushes) = rememberResolvedSurfaceTokensAndBrushes(frostedState)
    val interactionSource = remember { MutableInteractionSource() }
    val isFrosted = tokens.style == SurfaceStyle.FROSTED
    val shape = RoundedCornerShape(24.dp)

    BoxWithConstraints(
        modifier = modifier
            .tactilePressScale(interactionSource, pressedScale = 0.97f)
            .neonGlowBorder(shape, glowRadius = 12.dp, strokeWidth = 1.4.dp, enabled = !transparentBackground)
            .clip(shape)
    ) {
        val minDim = minOf(maxWidth.value, maxHeight.value)
        val scaledPadding = (minDim * 0.075f).coerceIn(10f, 16f).dp
        val maxVisibleRows = if (maxHeight.value < 150f) 2 else if (maxHeight.value < 220f) 3 else 5

        if (frostedState != null) {
            FrostedGlassBackdropLayer(
                modifier = Modifier.matchParentSize(),
                panel = true,
                state = frostedState
            )
        }

        val cardBody: @Composable () -> Unit = {
            val innerTokens = BoringThemeTokens.surfaces
            val (ink, mutedInk) = resolveWidgetOverlayInk(innerTokens, transparentBackground)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (transparentBackground) {
                            Modifier.background(Color.Transparent)
                        } else {
                            Modifier.background(brushes.cardFill)
                        }
                    )
                    .then(
                        when {
                            isDropTarget -> Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, shape)
                            isMoveSource -> Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
                            transparentBackground -> Modifier
                            else -> Modifier.border(if (isFrosted) 0.85.dp else 1.dp, brushes.cardBorder, shape)
                        }
                    )
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onOpenManager
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(scaledPadding),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Text(
                                text = if (items.isEmpty()) "Link Notes" else "Link Notes (${items.size})",
                                style = MaterialTheme.typography.labelMedium
                                    .withOptionalWallpaperShadow(transparentBackground, ink),
                                color = ink,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (items.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        haptics.tap()
                                        val exportText = LinkNotesCodec.formatForManualBackupText(items)
                                        copyToClipboard(context, "Link notes", exportText)
                                        Toast.makeText(
                                            context,
                                            "Copied ${items.size} link note(s) as text",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = "Copy all links as text",
                                        tint = mutedInk,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    haptics.tap()
                                    onOpenManager()
                                },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Bookmarks,
                                    contentDescription = "Manage link notes",
                                    tint = mutedInk,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    if (isDropTarget) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Drop to save link",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    } else if (items.isEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Drop a browser shortcut here or Share → Save Link to BoringLauncher.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp)
                                    .withOptionalWallpaperShadow(transparentBackground, ink),
                                color = mutedInk,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            items.take(maxVisibleRows).forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(innerTokens.cardContainer.copy(alpha = if (transparentBackground) 0.25f else 0.45f))
                                        .clickable {
                                            haptics.tap()
                                            onOpenItem(item)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.labelMedium
                                                .withOptionalWallpaperShadow(transparentBackground, ink),
                                            color = ink,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.url ?: "Shortcut · ${item.sourceLabel ?: item.packageName ?: "Saved"}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                                                .withOptionalWallpaperShadow(transparentBackground, ink),
                                            color = if (item.hasDirectUrl) MaterialTheme.colorScheme.primary else mutedInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                        contentDescription = "Open ${item.title}",
                                        tint = mutedInk,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            if (items.size > maxVisibleRows) {
                                Text(
                                    text = "+${items.size - maxVisibleRows} more · tap to view & copy all",
                                    style = MaterialTheme.typography.labelSmall
                                        .withOptionalWallpaperShadow(transparentBackground, ink),
                                    color = mutedInk,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        if (frostedState != null) {
            ProvideFrostedSurfaceContrast(frostedState.plan, content = cardBody)
        } else {
            cardBody()
        }
    }
}

/**
 * Full manager dialog for viewing, visiting, adding/editing, copying as plain text,
 * exporting, and deleting saved Link Notes.
 */
@Composable
fun LinkNotesManagerDialog(
    items: List<LinkNoteItem>,
    onOpenItem: (LinkNoteItem) -> Unit,
    onAddOrUpdateLink: (existingId: String?, title: String, url: String?, note: String?) -> Unit,
    onDeleteLink: (String) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = rememberBoringHaptics()

    var editingItem by remember { mutableStateOf<LinkNoteItem?>(null) }
    var showAddForm by remember { mutableStateOf(false) }

    ThemedLauncherDialog(
        title = "Link Notes",
        subtitle = "${items.size} saved · Stored offline & included in JSON backup",
        onDismiss = onDismiss
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    haptics.tap()
                    editingItem = null
                    showAddForm = true
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add")
            }
            OutlinedButton(
                enabled = items.isNotEmpty(),
                onClick = {
                    haptics.tap()
                    val text = LinkNotesCodec.formatForManualBackupText(items)
                    copyToClipboard(context, "Link notes", text)
                    Toast.makeText(context, "Copied all links as text", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Copy All")
            }
            OutlinedButton(
                enabled = items.isNotEmpty(),
                onClick = {
                    haptics.tap()
                    val text = LinkNotesCodec.formatForManualBackupText(items)
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "BoringLauncher Link Notes Backup")
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(sendIntent, "Export Link Notes as Text"))
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Export")
            }
        }

        if (items.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No links saved yet.\n\n• Drag a pinned browser shortcut onto this widget\n• Or tap Share → Save Link to BoringLauncher in your browser\n• Or tap Add above to paste a URL",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                haptics.tap()
                                onOpenItem(item)
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.url
                                        ?: "Pinned shortcut (${item.sourceLabel ?: item.packageName ?: "app"}) — tap Edit to attach URL",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (item.hasDirectUrl) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!item.note.isNullOrBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = item.note,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    haptics.tap()
                                    val copyText = item.url ?: LinkNotesCodec.formatForManualBackupText(listOf(item))
                                    copyToClipboard(context, "Link note", copyText)
                                    Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Outlined.ContentCopy, "Copy link", modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = {
                                    haptics.tap()
                                    editingItem = item
                                    showAddForm = true
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Outlined.Edit, "Edit link", modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = {
                                    haptics.tap()
                                    onDeleteLink(item.id)
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    "Delete link",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (items.isNotEmpty()) {
                ThemedActionPill(
                    label = "Clear All",
                    destructive = true,
                    onClick = {
                        haptics.tap()
                        onClearAll()
                    }
                )
            } else {
                Spacer(Modifier.width(1.dp))
            }
            ThemedActionPill(
                label = "Close",
                primary = true,
                onClick = onDismiss
            )
        }
    }

    if (showAddForm) {
        LinkNoteEditDialog(
            initial = editingItem,
            onSave = { title, url, note ->
                onAddOrUpdateLink(editingItem?.id, title, url, note)
                showAddForm = false
                editingItem = null
            },
            onDismiss = {
                showAddForm = false
                editingItem = null
            }
        )
    }
}

@Composable
private fun LinkNoteEditDialog(
    initial: LinkNoteItem?,
    onSave: (title: String, url: String?, note: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var url by remember(initial) { mutableStateOf(initial?.url.orEmpty()) }
    var note by remember(initial) { mutableStateOf(initial?.note.orEmpty()) }

    ThemedLauncherDialog(
        title = if (initial == null) "Add Link Note" else "Edit Link Note",
        onDismiss = onDismiss
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            singleLine = true,
            label = { Text("Title") },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            singleLine = true,
            label = { Text("URL (https://...)") },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            minLines = 1,
            maxLines = 3,
            label = { Text("Note (optional)") },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            ThemedActionPill(
                label = "Cancel",
                onClick = onDismiss
            )
            Spacer(Modifier.width(8.dp))
            ThemedActionPill(
                label = "Save",
                primary = true,
                enabled = title.isNotBlank() || url.isNotBlank(),
                onClick = {
                    onSave(
                        title.ifBlank { url },
                        url.ifBlank { null },
                        note.ifBlank { null }
                    )
                }
            )
        }
    }
}
