package com.susobhandash.boringlauncher.ui.drawer

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.susobhandash.boringlauncher.ui.theme.ThemedActionPill
import com.susobhandash.boringlauncher.ui.theme.rememberExpressivePressShape
import com.susobhandash.boringlauncher.ui.theme.rememberSurfaceBrushes
import com.susobhandash.boringlauncher.ui.theme.tactilePressScale

private enum class OrganizerFilter(val label: String) {
    ALL("All"),
    UNCATEGORIZED("Uncategorized"),
    IN_SELECTED("In Category")
}

/**
 * Fast multi-select batch category organizer styled cleanly to the active launcher aesthetic
 * (Minimalist, Material, Fluid Expressive, or Milky Frosted).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryOrganizerSheet(
    apps: List<InstalledApp>,
    categories: List<AppCategoryEntity>,
    overrides: Map<String, AppOverrideEntity>,
    appsRepository: InstalledAppsRepository,
    initialCategoryId: Long?,
    onCreateCategory: (String, String?) -> Unit,
    onApplyBatch: (Map<String, Long?>) -> Unit,
    onDismiss: () -> Unit,
    onUpdateCategory: ((Long, String, String?) -> Unit)? = null,
    onDeleteCategory: ((Long) -> Unit)? = null
) {
    val tokens = BoringThemeTokens.surfaces
    val visuals = BoringThemeTokens.visuals
    val brushes = rememberSurfaceBrushes(tokens)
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
    var editingCategory by remember { mutableStateOf<AppCategoryEntity?>(null) }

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

    val sheetShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null,
        shape = sheetShape
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .clip(sheetShape)
                .background(brushes.cardFill)
                .border(1.dp, brushes.cardBorder, sheetShape)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .width(42.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(tokens.mutedOnOverlay.copy(alpha = 0.45f))
                        .align(Alignment.CenterHorizontally)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Organize Categories",
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.contentOnOverlay,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemedActionPill(
                            label = "Cancel",
                            onClick = onDismiss
                        )
                        ThemedActionPill(
                            label = if (changedEntries.isEmpty()) "Done" else "Save (${changedEntries.size})",
                            primary = true,
                            enabled = changedEntries.isNotEmpty(),
                            onClick = {
                                onApplyBatch(changedEntries)
                                onDismiss()
                            }
                        )
                    }
                }

                // Target category selector pills with live draft counts + New/Edit actions
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(categories, key = { it.id }) { category ->
                        val count = draftAssignments.values.count { it == category.id }
                        val selected = category.id == selectedCategoryId
                        val interaction = remember { MutableInteractionSource() }
                        val pillShape = rememberExpressivePressShape(
                            interactionSource = interaction,
                            restingCorner = 16.dp,
                            pressedCorner = 10.dp
                        )
                        val pillBg by animateColorAsState(
                            targetValue = if (selected) MaterialTheme.colorScheme.primary else tokens.badgeContainer,
                            animationSpec = tween(180),
                            label = "orgCatPillBg"
                        )
                        Surface(
                            shape = pillShape,
                            color = pillBg,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else tokens.cardBorder
                            ),
                            modifier = Modifier
                                .tactilePressScale(interaction, pressedScale = 0.93f)
                                .clip(pillShape)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    onClick = { selectedCategoryId = category.id }
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = CategoryGlyphs.resolve(category.iconKey, category.systemKey, category.name),
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else tokens.contentOnOverlay,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "${category.name} ($count)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        tokens.contentOnOverlay
                                    },
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                )
                            }
                        }
                    }

                    if (selectedCategory != null && (onUpdateCategory != null || onDeleteCategory != null)) {
                        item(key = "edit_selected_category") {
                            val editInteraction = remember { MutableInteractionSource() }
                            val editShape = rememberExpressivePressShape(
                                interactionSource = editInteraction,
                                restingCorner = 16.dp,
                                pressedCorner = 10.dp
                            )
                            Surface(
                                shape = editShape,
                                color = tokens.badgeContainer,
                                border = BorderStroke(1.dp, tokens.cardBorder),
                                modifier = Modifier
                                    .tactilePressScale(editInteraction, pressedScale = 0.92f)
                                    .clip(editShape)
                                    .clickable(
                                        interactionSource = editInteraction,
                                        indication = null,
                                        onClick = { editingCategory = selectedCategory }
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Edit category",
                                        tint = tokens.contentOnOverlay,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Edit",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = tokens.contentOnOverlay,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    item(key = "new_category_inline") {
                        val newInteraction = remember { MutableInteractionSource() }
                        val newShape = rememberExpressivePressShape(
                            interactionSource = newInteraction,
                            restingCorner = 16.dp,
                            pressedCorner = 10.dp
                        )
                        Surface(
                            shape = newShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .tactilePressScale(newInteraction, pressedScale = 0.92f)
                                .clip(newShape)
                                .clickable(
                                    interactionSource = newInteraction,
                                    indication = null,
                                    onClick = { showInlineNewCategory = true }
                                )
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

                // Filter pills matching active design tokens
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(OrganizerFilter.entries, key = { it.name }) { filter ->
                        val selected = filterMode == filter
                        val uncategorizedCount = if (filter == OrganizerFilter.UNCATEGORIZED) {
                            apps.count { draftAssignments[it.appKey] == null }
                        } else null
                        val label = if (uncategorizedCount != null) {
                            "${filter.label} ($uncategorizedCount)"
                        } else {
                            filter.label
                        }
                        val filterInteraction = remember { MutableInteractionSource() }
                        val filterShape = rememberExpressivePressShape(
                            interactionSource = filterInteraction,
                            restingCorner = 14.dp,
                            pressedCorner = 9.dp
                        )
                        val filterBg by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                            } else {
                                tokens.badgeContainer.copy(alpha = 0.72f)
                            },
                            animationSpec = tween(160),
                            label = "orgFilterBg"
                        )

                        Surface(
                            shape = filterShape,
                            color = filterBg,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else tokens.cardBorder
                            ),
                            modifier = Modifier
                                .tactilePressScale(filterInteraction, pressedScale = 0.94f)
                                .clip(filterShape)
                                .clickable(
                                    interactionSource = filterInteraction,
                                    indication = null,
                                    onClick = { filterMode = filter }
                                )
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    tokens.contentOnOverlay
                                },
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "Filter apps by name",
                            color = tokens.mutedOnOverlay
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = tokens.mutedOnOverlay
                        )
                    },
                    trailingIcon = if (filterQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { filterQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear filter",
                                    tint = tokens.mutedOnOverlay
                                )
                            }
                        }
                    } else null,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = tokens.contentOnOverlay,
                        unfocusedTextColor = tokens.contentOnOverlay,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = tokens.cardBorder,
                        focusedContainerColor = tokens.badgeContainer.copy(alpha = 0.55f),
                        unfocusedContainerColor = tokens.badgeContainer.copy(alpha = 0.42f),
                        cursorColor = MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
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

                        val rowInteraction = remember { MutableInteractionSource() }
                        val rowShape = rememberExpressivePressShape(
                            interactionSource = rowInteraction,
                            restingCorner = 18.dp,
                            pressedCorner = 12.dp
                        )
                        val rowBg by animateColorAsState(
                            targetValue = if (inSelected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            } else {
                                tokens.badgeContainer.copy(alpha = 0.65f)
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
                            shape = rowShape,
                            color = rowBg,
                            border = BorderStroke(
                                width = if (inSelected) 1.2.dp else 0.9.dp,
                                color = if (inSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    tokens.cardBorder
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .tactilePressScale(rowInteraction, pressedScale = 0.97f)
                                .clip(rowShape)
                                .clickable(
                                    enabled = selectedCategoryId != null,
                                    interactionSource = rowInteraction,
                                    indication = null
                                ) {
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
                                        .background(tokens.badgeContainer),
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
                                            color = tokens.contentOnOverlay,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = resolvedLabel,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = tokens.contentOnOverlay,
                                        fontWeight = if (inSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = when {
                                            inSelected -> "Assigned"
                                            assignedName != null -> "In $assignedName"
                                            else -> "Uncategorized"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (inSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            tokens.mutedOnOverlay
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
                                            border = BorderStroke(1.5.dp, tokens.mutedOnOverlay.copy(alpha = 0.55f)),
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
    }

    if (showInlineNewCategory) {
        CategoryNameDialog(
            title = "New Category",
            initialName = "",
            initialIconKey = null,
            confirmLabel = "Create",
            onConfirm = { name, iconKey ->
                onCreateCategory(name, iconKey)
                showInlineNewCategory = false
            },
            onDismiss = { showInlineNewCategory = false }
        )
    }

    editingCategory?.let { category ->
        CategoryNameDialog(
            title = "Edit Category",
            initialName = category.name,
            initialIconKey = category.iconKey,
            confirmLabel = "Save",
            onConfirm = { newName, iconKey ->
                onUpdateCategory?.invoke(category.id, newName, iconKey)
                editingCategory = null
            },
            onDelete = if (onDeleteCategory != null) {
                {
                    onDeleteCategory(category.id)
                    editingCategory = null
                }
            } else null,
            onDismiss = { editingCategory = null }
        )
    }
}
