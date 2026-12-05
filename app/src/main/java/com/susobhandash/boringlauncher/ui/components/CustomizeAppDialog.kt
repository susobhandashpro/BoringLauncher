package com.susobhandash.boringlauncher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.data.icons.IconPackInfo
import com.susobhandash.boringlauncher.data.icons.IconPackManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Dialog allowing per-app label editing and per-app icon overrides from installed icon packs.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizeAppDialog(
    app: InstalledApp,
    currentLabel: String?,
    currentPack: String?,
    currentDrawable: String?,
    iconPackManager: IconPackManager,
    onSave: (customIconPack: String?, customIconDrawable: String?, customLabel: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var labelDraft by remember(currentLabel) { mutableStateOf(currentLabel.orEmpty()) }
    var selectedPack by remember(currentPack) { mutableStateOf(currentPack) }
    var selectedDrawable by remember(currentDrawable) { mutableStateOf(currentDrawable) }
    var filterQuery by remember { mutableStateOf("") }

    val packs by produceState<List<IconPackInfo>>(initialValue = emptyList()) {
        value = withContext(Dispatchers.IO) { iconPackManager.discoverIconPacks() }
    }

    LaunchedEffect(packs, selectedPack) {
        if (selectedPack == null && packs.isNotEmpty() && currentDrawable != null) {
            selectedPack = packs.first().packageName
        }
    }

    val packDrawables by produceState<List<String>>(initialValue = emptyList(), key1 = selectedPack) {
        val pkg = selectedPack
        value = if (pkg.isNullOrBlank()) {
            emptyList()
        } else {
            withContext(Dispatchers.IO) { iconPackManager.getMapping(pkg).orderedDrawables }
        }
    }

    val filteredDrawables = remember(packDrawables, filterQuery) {
        val q = filterQuery.trim().lowercase()
        val list = if (q.isEmpty()) packDrawables else packDrawables.filter { it.lowercase().contains(q) }
        list.take(120)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Customize ${app.label}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = labelDraft,
                    onValueChange = { labelDraft = it },
                    singleLine = true,
                    label = { Text("Custom label (blank = default)") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (packs.isEmpty()) {
                    Text(
                        text = "No 3rd-party icon packs detected. Install an icon pack app to pick custom icons.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "Custom Icon Pack Override",
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = selectedDrawable == null,
                            onClick = {
                                selectedPack = null
                                selectedDrawable = null
                            },
                            label = { Text("Use Default") }
                        )
                        packs.forEach { pack ->
                            FilterChip(
                                selected = selectedPack == pack.packageName,
                                onClick = { selectedPack = pack.packageName },
                                label = { Text(pack.label, maxLines = 1) }
                            )
                        }
                    }

                    if (!selectedPack.isNullOrBlank()) {
                        OutlinedTextField(
                            value = filterQuery,
                            onValueChange = { filterQuery = it },
                            singleLine = true,
                            label = { Text("Filter pack icons") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredDrawables, key = { it }) { drawableName ->
                                val bmp by produceState<ImageBitmap?>(
                                    initialValue = null,
                                    key1 = selectedPack,
                                    key2 = drawableName
                                ) {
                                    value = withContext(Dispatchers.Default) {
                                        val drawable = iconPackManager.loadPackDrawable(
                                            selectedPack!!,
                                            drawableName
                                        ) ?: return@withContext null
                                        iconPackManager.drawableToBitmap(drawable, 128).asImageBitmap()
                                    }
                                }
                                val isPicked = selectedDrawable == drawableName
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isPicked) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    },
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { selectedDrawable = drawableName }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp!!,
                                                contentDescription = drawableName,
                                                modifier = Modifier.size(40.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val packOut = if (selectedDrawable != null) selectedPack else null
                    onSave(packOut, selectedDrawable, labelDraft.trim().ifEmpty { null })
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            Row {
                TextButton(
                    onClick = { onSave(null, null, null) }
                ) {
                    Text("Reset")
                }
                Spacer(modifier = Modifier.size(4.dp))
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}
