package com.susobhandash.boringlauncher.ui.widgets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.susobhandash.boringlauncher.core.model.GridSpec
import com.susobhandash.boringlauncher.data.db.BuiltinWidgetType
import com.susobhandash.boringlauncher.data.widgets.GridCellMetrics
import com.susobhandash.boringlauncher.data.widgets.LauncherWidgetHost
import com.susobhandash.boringlauncher.data.widgets.WidgetProviderEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Widget picker sheet with live search by widget name or app name
 * and collapsible app-grouped sections for built-in and system/3rd-party widgets.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetPickerSheet(
    activeGrid: GridSpec,
    widgetHost: LauncherWidgetHost,
    cellMetrics: GridCellMetrics? = null,
    includeBuiltins: Boolean = true,
    excludeStackContainer: Boolean = false,
    excludedBuiltinTypes: Set<BuiltinWidgetType> = emptySet(),
    onSelectBuiltinWidget: (BuiltinWidgetType) -> Unit,
    onSelectAppWidget: (WidgetProviderEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val providers by produceState<List<WidgetProviderEntry>>(
        initialValue = emptyList(),
        key1 = activeGrid,
        key2 = cellMetrics
    ) {
        value = withContext(Dispatchers.IO) { widgetHost.loadInstalledProviders(activeGrid, cellMetrics) }
    }

    var searchQuery by remember { mutableStateOf("") }
    var expandedApps by remember { mutableStateOf(setOf<String>()) }
    var expandBuiltin by remember { mutableStateOf(true) }

    val trimmedQuery = searchQuery.trim()
    val isSearching = trimmedQuery.isNotEmpty()

    val filteredBuiltins = remember(trimmedQuery, includeBuiltins, excludeStackContainer, excludedBuiltinTypes) {
        if (!includeBuiltins) {
            emptyList()
        } else {
            val allowed = BuiltinWidgetType.entries.filter { type ->
                (!excludeStackContainer || type != BuiltinWidgetType.WIDGET_STACK) &&
                    type !in excludedBuiltinTypes
            }
            if (trimmedQuery.isEmpty()) {
                allowed
            } else {
                allowed.filter { type ->
                    type.displayName.contains(trimmedQuery, ignoreCase = true) ||
                        type.description.contains(trimmedQuery, ignoreCase = true) ||
                        "BoringLauncher".contains(trimmedQuery, ignoreCase = true)
                }
            }
        }
    }

    val groupedProviders = remember(providers, trimmedQuery) {
        providers
            .groupBy { it.packageName }
            .values
            .mapNotNull { entries ->
                val first = entries.first()
                val matchingWidgets = if (trimmedQuery.isEmpty()) {
                    entries
                } else {
                    val appMatches = first.appLabel.contains(trimmedQuery, ignoreCase = true)
                    entries.filter { entry ->
                        entry.label.contains(trimmedQuery, ignoreCase = true) || appMatches
                    }
                }
                if (matchingWidgets.isEmpty()) null else first to matchingWidgets
            }
            .sortedBy { (first, _) -> first.appLabel.lowercase() }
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
            Column(modifier = Modifier.padding(top = 4.dp)) {
                Text(
                    text = "Add Widget",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Search by widget name or browse grouped by app",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                placeholder = { Text("Search widget name or app...") },
                leadingIcon = {
                    Icon(Icons.Outlined.Search, contentDescription = "Search widgets")
                },
                trailingIcon = if (isSearching) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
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
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filteredBuiltins.isNotEmpty()) {
                    item(key = "builtin_group") {
                        AppWidgetGroupCard(
                            appLabel = "BoringLauncher Suite",
                            widgetCount = filteredBuiltins.size,
                            appIconBitmap = null,
                            expanded = isSearching || expandBuiltin,
                            onToggleExpand = { expandBuiltin = !expandBuiltin }
                        ) {
                            filteredBuiltins.forEach { type ->
                                val icon = when (type) {
                                    BuiltinWidgetType.CLOCK -> Icons.Outlined.AccessTime
                                    BuiltinWidgetType.SEARCH -> Icons.Outlined.Search
                                    BuiltinWidgetType.CONTROL_GRID -> Icons.Outlined.GridView
                                    BuiltinWidgetType.VOLUME_DIAL -> Icons.AutoMirrored.Outlined.VolumeUp
                                    BuiltinWidgetType.RINGER -> Icons.Outlined.Notifications
                                    BuiltinWidgetType.QUICK_ACTIONS -> Icons.Outlined.Bolt
                                    BuiltinWidgetType.SCRIBBLE_PAD -> Icons.Outlined.EditNote
                                    BuiltinWidgetType.LINK_NOTES -> Icons.Outlined.Bookmarks
                                    BuiltinWidgetType.PHOTO_SLIDER -> Icons.Outlined.PhotoLibrary
                                    BuiltinWidgetType.NEXT_WALLPAPER -> Icons.Outlined.Wallpaper
                                    BuiltinWidgetType.MEDIA_PLAYER -> Icons.Outlined.MusicNote
                                    BuiltinWidgetType.USAGE_INSIGHTS -> Icons.Outlined.HourglassBottom
                                    BuiltinWidgetType.SCREEN_TIME -> Icons.Outlined.HourglassBottom
                                    BuiltinWidgetType.WIDGET_STACK -> Icons.Outlined.ViewCarousel
                                    BuiltinWidgetType.TAP_COUNTER -> Icons.Outlined.TouchApp
                                    BuiltinWidgetType.HABIT_TRACKER -> Icons.Outlined.CheckCircle
                                    BuiltinWidgetType.CALENDAR_AGENDA -> Icons.Outlined.CalendarMonth
                                    BuiltinWidgetType.QUICK_CONTACTS -> Icons.Outlined.Contacts
                                    BuiltinWidgetType.DAILY_QUOTE -> Icons.Outlined.FormatQuote
                                    BuiltinWidgetType.COFFEE_TRACKER -> Icons.Outlined.LocalCafe
                                    BuiltinWidgetType.BUDDY_PLAYGROUND -> Icons.Outlined.Pets
                                }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            onSelectBuiltinWidget(type)
                                            onDismiss()
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = type.displayName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = type.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = "${type.defaultSpanCols}×${type.defaultSpanRows}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (groupedProviders.isEmpty() && filteredBuiltins.isEmpty()) {
                    item(key = "no_widgets") {
                        Text(
                            text = if (isSearching) {
                                "No widgets match \"$trimmedQuery\"."
                            } else {
                                "No external widgets found."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    }
                } else {
                    items(groupedProviders, key = { (first, _) -> first.packageName }) { (first, appWidgets) ->
                        val isExpanded = isSearching || (first.packageName in expandedApps)
                        val appIconBitmap = remember(first.packageName, first.appIcon) {
                            first.appIcon?.toBitmap(width = 72, height = 72)?.asImageBitmap()
                        }

                        AppWidgetGroupCard(
                            appLabel = first.appLabel,
                            widgetCount = appWidgets.size,
                            appIconBitmap = appIconBitmap,
                            expanded = isExpanded,
                            onToggleExpand = {
                                expandedApps = if (first.packageName in expandedApps) {
                                    expandedApps - first.packageName
                                } else {
                                    expandedApps + first.packageName
                                }
                            }
                        ) {
                            appWidgets.forEach { entry ->
                                val previewBitmap = remember(entry.info.provider, entry.previewIcon) {
                                    entry.previewIcon?.toBitmap(width = 120, height = 120)?.asImageBitmap()
                                }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            onSelectAppWidget(entry)
                                            onDismiss()
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (previewBitmap != null) {
                                                Image(
                                                    bitmap = previewBitmap,
                                                    contentDescription = entry.label,
                                                    modifier = Modifier.size(34.dp)
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Outlined.Widgets,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = entry.label,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Text(
                                                text = "${entry.suggestedCols}×${entry.suggestedRows}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppWidgetGroupCard(
    appLabel: String,
    widgetCount: Int,
    appIconBitmap: androidx.compose.ui.graphics.ImageBitmap?,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    content: @Composable () -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "widgetGroupChevron"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (appIconBitmap != null) {
                        Image(
                            bitmap = appIconBitmap,
                            contentDescription = appLabel,
                            modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp))
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Widgets,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$widgetCount widget${if (widgetCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Collapse $appLabel" else "Expand $appLabel",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.rotate(chevronRotation)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    content()
                }
            }
        }
    }
}
