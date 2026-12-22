package com.susobhandash.boringlauncher.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.susobhandash.boringlauncher.core.model.DeviceFormFactor
import com.susobhandash.boringlauncher.core.model.GridSpec
import com.susobhandash.boringlauncher.core.model.LayoutProfile
import com.susobhandash.boringlauncher.core.model.LayoutProfileScope

private enum class ProfileFilter(val label: String) {
    ALL("All"),
    PORTRAIT("Portrait"),
    LANDSCAPE("Landscape")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LayoutProfilesSection(
    formFactor: DeviceFormFactor,
    activeScope: LayoutProfileScope,
    activeGrid: GridSpec,
    savedProfiles: List<LayoutProfile>,
    onSaveProfile: (name: String, scope: LayoutProfileScope, overwriteId: String?) -> Unit,
    onApplyProfile: (LayoutProfile) -> Unit,
    onRenameProfile: (id: String, newName: String) -> Unit,
    onDeleteProfile: (id: String) -> Unit
) {
    var filter by remember(activeScope) {
        mutableStateOf(
            if (activeScope == LayoutProfileScope.PHONE_LANDSCAPE || activeScope == LayoutProfileScope.TABLET_LANDSCAPE) {
                ProfileFilter.LANDSCAPE
            } else {
                ProfileFilter.PORTRAIT
            }
        )
    }
    var showCreateDialog by remember { mutableStateOf(false) }
    var draftName by remember { mutableStateOf("") }
    var renamingProfile by remember { mutableStateOf<LayoutProfile?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deletingProfile by remember { mutableStateOf<LayoutProfile?>(null) }

    val matchingProfiles = remember(savedProfiles, filter, formFactor) {
        savedProfiles.filter { p ->
            val deviceMatches = if (formFactor.isTablet) {
                p.scope == LayoutProfileScope.TABLET_PORTRAIT || p.scope == LayoutProfileScope.TABLET_LANDSCAPE
            } else {
                p.scope == LayoutProfileScope.PHONE_PORTRAIT || p.scope == LayoutProfileScope.PHONE_LANDSCAPE
            }
            if (!deviceMatches) return@filter false
            when (filter) {
                ProfileFilter.ALL -> true
                ProfileFilter.PORTRAIT -> p.scope == LayoutProfileScope.PHONE_PORTRAIT || p.scope == LayoutProfileScope.TABLET_PORTRAIT
                ProfileFilter.LANDSCAPE -> p.scope == LayoutProfileScope.PHONE_LANDSCAPE || p.scope == LayoutProfileScope.TABLET_LANDSCAPE
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Current orientation: ${activeScope.displayName} (${activeGrid.columns}×${activeGrid.rows}, ${activeGrid.pageCount}p)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "Profiles save grid size, theme, icon size/shape, fonts, dock style, folders, shortcuts, and built-in widgets. Third-party widgets are skipped if they cannot be re-bound reliably.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Button(
            onClick = {
                draftName = "${activeScope.shortLabel} ${matchingProfiles.size + 1}"
                showCreateDialog = true
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save current as ${activeScope.shortLabel} profile")
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProfileFilter.entries.forEach { entry ->
                FilterChip(
                    selected = filter == entry,
                    onClick = { filter = entry },
                    label = { Text(entry.label) }
                )
            }
        }

        if (matchingProfiles.isEmpty()) {
            Text(
                text = "No saved profiles in this view yet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        } else {
            matchingProfiles.forEach { profile ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = buildString {
                                        append("${profile.scope.shortLabel} · ${profile.grid.columns}×${profile.grid.rows} · ${profile.style.surfaceStyle.displayName}")
                                        if (profile.skippedAppWidgetsCount > 0) {
                                            append(" · ${profile.skippedAppWidgetsCount} 3rd-party skipped")
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = { onApplyProfile(profile) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("Apply")
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { onSaveProfile(profile.name, profile.scope, profile.id) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                            ) {
                                Text("Update")
                            }
                            TextButton(
                                onClick = {
                                    renamingProfile = profile
                                    renameText = profile.name
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("Rename")
                            }
                            TextButton(
                                onClick = { deletingProfile = profile },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("Delete", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Save ${activeScope.displayName} Profile") },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    label = { Text("Profile name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveProfile(draftName.trim(), activeScope, null)
                        showCreateDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }

    val toRename = renamingProfile
    if (toRename != null) {
        AlertDialog(
            onDismissRequest = { renamingProfile = null },
            title = { Text("Rename Profile") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Profile name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameProfile(toRename.id, renameText.trim())
                        renamingProfile = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renamingProfile = null }) { Text("Cancel") }
            }
        )
    }

    val toDelete = deletingProfile
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { deletingProfile = null },
            title = { Text("Delete Profile?") },
            text = { Text("Delete \"${toDelete.name}\"? Your active home screen won't be changed.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProfile(toDelete.id)
                        deletingProfile = null
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingProfile = null }) { Text("Cancel") }
            }
        )
    }
}
