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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.AddToHomeScreen
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WebAsset
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.susobhandash.boringlauncher.core.model.AppShortcutItem
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.data.apps.InstalledAppsRepository
import com.susobhandash.boringlauncher.data.db.AppCategoryEntity
import com.susobhandash.boringlauncher.data.db.AppOverrideEntity
import com.susobhandash.boringlauncher.data.db.FolderEntity
import com.susobhandash.boringlauncher.data.db.HomePlacementEntity
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens

/**
 * Long-press context sheet for an app.
 * Fixed top quick-action bar keeps Move / Folder / Customize / Remove in consistent positions;
 * variable options (categories, app info, uninstall, dynamic shortcuts) appear below.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppActionSheet(
    app: InstalledApp,
    placement: HomePlacementEntity?,
    categories: List<AppCategoryEntity>,
    folders: List<FolderEntity>,
    override: AppOverrideEntity?,
    appsRepository: InstalledAppsRepository,
    onDismiss: () -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onAddToHome: (() -> Unit)? = null,
    onAddToDock: (() -> Unit)? = null,
    onAddToFolder: ((FolderEntity) -> Unit)? = null,
    onCreateFolderFromApp: (() -> Unit)? = null,
    onStartMove: (() -> Unit)? = null,
    onRemovePlacement: (() -> Unit)? = null,
    onAssignCategory: (Long?) -> Unit,
    onCustomizeAppearance: (customIconPack: String?, customIconDrawable: String?, customLabel: String?) -> Unit,
    onToggleHidden: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    val visuals = BoringThemeTokens.visuals
    val renderConfig = visuals.renderConfigFor(override?.customIconPack, override?.customIconDrawable)
    val iconBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = app.appKey,
        key2 = renderConfig
    ) {
        value = appsRepository.getAppIcon(app.appKey, renderConfig)
    }
    val shortcuts by produceState<List<AppShortcutItem>>(initialValue = emptyList(), key1 = app.appKey) {
        value = appsRepository.loadShortcuts(app)
    }
    var showCategoryPicker by remember { mutableStateOf(false) }
    var showFolderPicker by remember { mutableStateOf(false) }
    var showCustomizeDialog by remember { mutableStateOf(false) }
    val assignedCategoryId = override?.categoryId
    val isHidden = override?.isHidden == true

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(visuals.iconShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (iconBitmap != null) {
                        Image(
                            bitmap = iconBitmap!!,
                            contentDescription = override?.customLabel ?: app.label,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = override?.customLabel ?: app.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Fixed top quick-action bar for muscle memory
            val quickActions = if (placement != null) {
                listOf(
                    QuickBarAction(
                        icon = Icons.Outlined.OpenWith,
                        label = "Move",
                        enabled = onStartMove != null,
                        onClick = {
                            onStartMove?.invoke()
                            onDismiss()
                        }
                    ),
                    QuickBarAction(
                        icon = Icons.Outlined.CreateNewFolder,
                        label = "Folder",
                        enabled = onCreateFolderFromApp != null,
                        onClick = {
                            onCreateFolderFromApp?.invoke()
                            onDismiss()
                        }
                    ),
                    QuickBarAction(
                        icon = Icons.Outlined.Edit,
                        label = "Customize",
                        onClick = { showCustomizeDialog = true }
                    ),
                    QuickBarAction(
                        icon = Icons.Outlined.RemoveCircleOutline,
                        label = "Remove",
                        enabled = onRemovePlacement != null,
                        destructive = true,
                        onClick = {
                            onRemovePlacement?.invoke()
                            onDismiss()
                        }
                    )
                )
            } else {
                listOf(
                    QuickBarAction(
                        icon = Icons.AutoMirrored.Outlined.AddToHomeScreen,
                        label = "Home",
                        enabled = onAddToHome != null,
                        onClick = {
                            onAddToHome?.invoke()
                            onDismiss()
                        }
                    ),
                    QuickBarAction(
                        icon = Icons.Outlined.WebAsset,
                        label = "Dock",
                        enabled = onAddToDock != null,
                        onClick = {
                            onAddToDock?.invoke()
                            onDismiss()
                        }
                    ),
                    QuickBarAction(
                        icon = Icons.Outlined.Edit,
                        label = "Customize",
                        onClick = { showCustomizeDialog = true }
                    ),
                    QuickBarAction(
                        icon = if (isHidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                        label = if (isHidden) "Unhide" else "Hide",
                        onClick = {
                            onToggleHidden()
                            onDismiss()
                        }
                    )
                )
            }
            ActionSheetQuickBar(actions = quickActions)

            HorizontalDivider()

            // Secondary / variable options below the fixed bar
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (placement == null && onAddToFolder != null && folders.isNotEmpty()) {
                    ActionRow(
                        icon = Icons.Outlined.FolderOpen,
                        label = "Add to Folder",
                        onClick = { showFolderPicker = !showFolderPicker }
                    )
                    if (showFolderPicker) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            folders.forEach { folder ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        onAddToFolder(folder)
                                        onDismiss()
                                    },
                                    label = { Text(folder.title) }
                                )
                            }
                        }
                    }
                }

                val currentCategoryName = categories.firstOrNull { it.id == assignedCategoryId }?.name
                    ?: "Uncategorized"
                ActionRow(
                    icon = Icons.Outlined.Category,
                    label = "Category: $currentCategoryName",
                    onClick = { showCategoryPicker = !showCategoryPicker }
                )

                if (showCategoryPicker) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        categories.forEach { category ->
                            FilterChip(
                                selected = category.id == assignedCategoryId,
                                onClick = {
                                    onAssignCategory(category.id)
                                    showCategoryPicker = false
                                },
                                label = { Text(category.name) }
                            )
                        }
                        FilterChip(
                            selected = assignedCategoryId == null,
                            onClick = {
                                onAssignCategory(null)
                                showCategoryPicker = false
                            },
                            label = { Text("Uncategorized") }
                        )
                    }
                }

                if (placement != null) {
                    ActionRow(
                        icon = if (isHidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                        label = if (isHidden) "Unhide in Drawer" else "Hide from Drawer",
                        onClick = {
                            onToggleHidden()
                            onDismiss()
                        }
                    )
                }

                ActionRow(
                    icon = Icons.Outlined.Info,
                    label = "App Info",
                    onClick = {
                        onOpenAppInfo()
                        onDismiss()
                    }
                )

                if (!app.isSystemApp) {
                    ActionRow(
                        icon = Icons.Outlined.DeleteOutline,
                        label = "Uninstall",
                        tint = MaterialTheme.colorScheme.error,
                        onClick = {
                            onUninstall()
                            onDismiss()
                        }
                    )
                }
            }

            if (shortcuts.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = "App Shortcuts",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    shortcuts.forEach { shortcut ->
                        val shortcutIcon = remember(shortcut.id, shortcut.icon) {
                            shortcut.icon?.toBitmap(width = 72, height = 72)?.asImageBitmap()
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onLaunchShortcut(shortcut)
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (shortcutIcon != null) {
                                    Image(
                                        bitmap = shortcutIcon,
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = shortcut.longLabel ?: shortcut.shortLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showCustomizeDialog) {
        CustomizeAppDialog(
            app = app,
            currentLabel = override?.customLabel,
            currentPack = override?.customIconPack,
            currentDrawable = override?.customIconDrawable,
            iconPackManager = appsRepository.iconPackManager,
            onSave = { pack, drawable, label ->
                onCustomizeAppearance(pack, drawable, label)
                showCustomizeDialog = false
            },
            onDismiss = { showCustomizeDialog = false }
        )
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = tint
            )
        }
    }
}
