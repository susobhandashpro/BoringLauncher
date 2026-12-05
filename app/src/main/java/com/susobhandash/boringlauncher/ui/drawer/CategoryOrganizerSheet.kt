package com.susobhandash.boringlauncher.ui.drawer

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.data.apps.InstalledAppsRepository
import com.susobhandash.boringlauncher.data.db.AppCategoryEntity
import com.susobhandash.boringlauncher.data.db.AppOverrideEntity
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens

private enum class OrganizerFilter(val label: String) {
    ALL("All"),
    UNCATEGORIZED("Uncategorized"),
    IN_SELECTED("In Category")
}

/**
 * Fast multi-select batch category organizer so users can assign dozens of apps
 * across categories in one pass instead of opening menus per app.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryOrganizerSheet(
    apps: List<InstalledApp>,
    categories: List<AppCategoryEntity>,
    overrides: Map<String, AppOverrideEntity>,
    appsRepository: InstalledAppsRepository,
    initialCategoryId: Long?,
    onCreateCategory: (String) -> Unit,
    onApplyBatch: (Map<String, Long?>) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = BoringThemeTokens.surfaces
    val visuals = BoringThemeTokens.visuals
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedCategoryId by remember(categories) {
        mutableStateOf(
            initialCategoryId?.takeIf { id -> categories.any { it.id == id } }
                ?: categories.firstOrNull()?.id
        )
    }

    LaunchedEffect(categories) {
        if (selectedCategoryId == null || categories.none { it.id == selectedCategoryId }) {
            selectedCategoryId = categories.firstOrNull()?.id
        }
    }

    val draftAssignments = remember(apps, overrides) {
        mutableStateMapOf<String, Long?>().apply {
            apps.forEach { app ->
                this[app.appKey] = overrides[app.appKey]?.categoryId
            }
        }
    }

    var filterMode by remember { mutableStateOf(OrganizerFilter.ALL) }
    var filterQuery by remember { mutableStateOf("") }
    var showInlineNewCategory by remember { mutableStateOf(false) }

    val changedEntries = remember(draftAssignments.toMap(), overrides) {
        draftAssignments.filter { (appKey, draftCatId) ->
            overrides[appKey]?.categoryId != draftCatId
        }
    }

    val categoryNamesById = remember(categories) {
        categories.associate { it.id to it.name }
    }

    val filteredApps = remember(
        apps,
        overrides,
        draftAssignments.toMap(),
        selectedCategoryId,
        filterMode,
        filterQuery
    ) {
        val trimmedQuery = filterQuery.trim()
        apps
            .asSequence()
            .filter { app ->
                val resolvedName = overrides[app.appKey]?.customLabel ?: app.label
                trimmedQuery.isEmpty() || resolvedName.contains(trimmedQuery, ignoreCase = true)
            }
            .filter { app ->
                val assigned = draftAssignments[app.appKey]
                when (filterMode) {
                    OrganizerFilter.ALL -> true
                    OrganizerFilter.UNCATEGORIZED -> assigned == null
                    OrganizerFilter.IN_SELECTED -> assigned != null && assigned == selectedCategoryId
                }
            }
            .sortedWith(
                compareByDescending<InstalledApp> { app ->
                    selectedCategoryId != null && draftAssignments[app.appKey] == selectedCategoryId
                }.thenBy(String.CASE_INSENSITIVE_ORDER) { app ->
                    overrides[app.appKey]?.customLabel ?: app.label
                }
            )
            .toList()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Organize Categories",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Pick a category, then tap apps to assign or remove",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Button(
                        enabled = changedEntries.isNotEmpty(),
                        onClick = {
                            onApplyBatch(changedEntries)
                            onDismiss()
                        }
                    ) {
                        Text(
                            if (changedEntries.isEmpty()) "Done" else "Save (${changedEntries.size})"
                        )
                    }
                }
            }

            // Target category selector pills with live draft counts
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(categories, key = { it.id }) { category ->
                    val count = draftAssignments.values.count { it == category.id }
                    val selected = category.id == selectedCategoryId
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else tokens.cardBorder
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { selectedCategoryId = category.id }
                    ) {
                        Text(
                            text = "${category.name} ($count)",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                        )
                    }
                }

                item(key = "new_category_inline") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showInlineNewCategory = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "New category",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "New",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Filter bar + quick label filter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OrganizerFilter.entries.forEach { filter ->
                    val uncategorizedCount = if (filter == OrganizerFilter.UNCATEGORIZED) {
                        apps.count { draftAssignments[it.appKey] == null }
                    } else null
                    val label = if (uncategorizedCount != null) {
                        "${filter.label} ($uncategorizedCount)"
                    } else {
                        filter.label
                    }
                    FilterChip(
                        selected = filterMode == filter,
                        onClick = { filterMode = filter },
                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }

            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                singleLine = true,
                placeholder = { Text("Filter apps by name") },
                trailingIcon = if (filterQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { filterQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear filter")
                        }
                    }
                } else null,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filteredApps, key = { it.appKey }) { app ->
                    val override = overrides[app.appKey]
                    val resolvedLabel = override?.customLabel ?: app.label
                    val assignedId = draftAssignments[app.appKey]
                    val inSelected = selectedCategoryId != null && assignedId == selectedCategoryId
                    val assignedName = assignedId?.let { categoryNamesById[it] }

                    val renderConfig = visuals.renderConfigFor(
                        customIconPack = override?.customIconPack,
                        customIconDrawable = override?.customIconDrawable,
                        useDrawerIconPack = true
                    )
                    val iconBitmap by produceState<ImageBitmap?>(
                        initialValue = null,
                        key1 = app.appKey,
                        key2 = renderConfig
                    ) {
                        value = appsRepository.getAppIcon(app.appKey, renderConfig)
                    }

                    val rowBg by animateColorAsState(
                        targetValue = if (inSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        animationSpec = tween(180),
                        label = "orgRowBg"
                    )
                    val checkScale by animateFloatAsState(
                        targetValue = if (inSelected) 1f else 0.72f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "orgCheckScale"
                    )

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = rowBg,
                        border = BorderStroke(
                            width = if (inSelected) 1.2.dp else 0.8.dp,
                            color = if (inSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(enabled = selectedCategoryId != null) {
                                val targetId = selectedCategoryId ?: return@clickable
                                draftAssignments[app.appKey] = if (inSelected) null else targetId
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(visuals.iconShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                if (iconBitmap != null) {
                                    Image(
                                        bitmap = iconBitmap!!,
                                        contentDescription = resolvedLabel,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        text = resolvedLabel.take(1).uppercase(),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = resolvedLabel,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (inSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when {
                                        inSelected -> "Assigned here • Tap to unassign"
                                        assignedName != null -> "Currently in $assignedName • Tap to move"
                                        else -> "Uncategorized • Tap to add"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (inSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .graphicsLayer {
                                        scaleX = if (inSelected) checkScale else 1f
                                        scaleY = if (inSelected) checkScale else 1f
                                    }
                                    .clip(CircleShape)
                                    .background(
                                        if (inSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            Color.Transparent
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (inSelected) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.Transparent,
                                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier.size(22.dp)
                                    ) {}
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showInlineNewCategory) {
        CategoryNameDialog(
            title = "New Category",
            initialName = "",
            confirmLabel = "Create",
            onConfirm = { name ->
                onCreateCategory(name)
                showInlineNewCategory = false
            },
            onDismiss = { showInlineNewCategory = false }
        )
    }
}
