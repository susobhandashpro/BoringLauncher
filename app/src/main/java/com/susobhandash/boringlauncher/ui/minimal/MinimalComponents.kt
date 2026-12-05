package com.susobhandash.boringlauncher.ui.minimal

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.data.apps.IconRenderConfig
import com.susobhandash.boringlauncher.data.apps.InstalledAppsRepository
import com.susobhandash.boringlauncher.data.db.AppOverrideEntity
import com.susobhandash.boringlauncher.data.notifications.ActiveNotificationItem
import com.susobhandash.boringlauncher.data.notifications.AppNotificationGroup
import com.susobhandash.boringlauncher.data.notifications.NotificationStackHelper
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Shared active notification stack for both Apps & Notifications (MM-04) and revealed Focus (MM-06).
 */
@Composable
fun MinimalNotificationStackSection(
    notifications: List<ActiveNotificationItem>,
    hasAccess: Boolean,
    listenerConnected: Boolean,
    onRequestAccess: () -> Unit,
    onOpenNotification: (ActiveNotificationItem) -> Unit,
    modifier: Modifier = Modifier,
    maxStackHeightDp: Int = 260
) {
    val p = MinimalTokens.palette
    val groups = remember(notifications) { NotificationStackHelper.groupByApp(notifications) }
    val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!hasAccess) {
            MinimalPanel(contentPadding = 14.dp, cornerRadius = 20.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = null,
                            tint = p.inkMuted,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Notification Access off",
                                style = MaterialTheme.typography.titleSmall,
                                color = p.ink,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Optional access to display active notifications here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.inkMuted
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    MinimalPillButton(
                        label = "Enable",
                        accent = true,
                        onClick = onRequestAccess
                    )
                }
            }
        } else if (!listenerConnected && groups.isEmpty()) {
            MinimalPanel(contentPadding = 14.dp, cornerRadius = 20.dp) {
                Text(
                    text = "Reconnecting notification listener...",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.inkMuted
                )
            }
        } else if (groups.isEmpty()) {
            MinimalPanel(contentPadding = 14.dp, cornerRadius = 20.dp) {
                Text(
                    text = "All clear — no active notifications",
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.inkMuted
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxStackHeightDp.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(groups, key = { it.groupId }) { group ->
                    NotificationGroupCard(
                        group = group,
                        expanded = expandedGroups[group.groupId] == true,
                        onToggleExpand = {
                            expandedGroups[group.groupId] = !(expandedGroups[group.groupId] == true)
                        },
                        onOpenNotification = onOpenNotification
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationGroupCard(
    group: AppNotificationGroup,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenNotification: (ActiveNotificationItem) -> Unit
) {
    val p = MinimalTokens.palette
    val shape = RoundedCornerShape(20.dp)
    val interaction = remember { MutableInteractionSource() }

    Surface(
        shape = shape,
        color = p.surface,
        border = BorderStroke(1.dp, p.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onToggleExpand
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(p.accent)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = group.appName,
                                style = MaterialTheme.typography.titleSmall,
                                color = p.ink,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                shape = CircleShape,
                                color = p.surfaceElevated
                            ) {
                                Text(
                                    text = group.count.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.ink,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (!expanded && group.latestHeadline.isNotBlank()) {
                            Text(
                                text = group.latestHeadline,
                                style = MaterialTheme.typography.bodySmall,
                                color = p.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Collapse ${group.appName}" else "Expand ${group.appName}",
                    tint = p.inkMuted,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = p.border, thickness = 1.dp)
                    group.notifications.forEachIndexed { idx, item ->
                        val itemInteraction = remember { MutableInteractionSource() }
                        val timeText = remember(item.postTimeMs) {
                            Instant.ofEpochMilli(item.postTimeMs)
                                .atZone(ZoneId.systemDefault())
                                .format(DateTimeFormatter.ofPattern("HH:mm"))
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable(
                                    interactionSource = itemInteraction,
                                    indication = null,
                                    onClick = { onOpenNotification(item) }
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = p.ink,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (item.isOngoing) "Ongoing · $timeText" else timeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.inkMuted
                                )
                            }
                            if (item.text.isNotBlank()) {
                                Text(
                                    text = item.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.inkMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (idx < group.notifications.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                color = p.border.copy(alpha = 0.6f),
                                thickness = 0.75.dp
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean matte search-and-pick app dialog used for Essentials slot selection and Calculator fallback.
 */
@Composable
fun MinimalAppPickerDialog(
    title: String,
    subtitle: String? = null,
    apps: List<InstalledApp>,
    overrides: Map<String, AppOverrideEntity>,
    appsRepository: InstalledAppsRepository,
    onSelectApp: (InstalledApp) -> Unit,
    onDismiss: () -> Unit
) {
    val p = MinimalTokens.palette
    var query by remember { mutableStateOf("") }
    val monochromeFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }

    val filtered = remember(apps, overrides, query) {
        val trimmed = query.trim()
        apps
            .asSequence()
            .filter { !it.isPrivateProfile && overrides[it.appKey]?.isHidden != true }
            .filter { app ->
                val label = overrides[app.appKey]?.customLabel ?: app.label
                trimmed.isEmpty() || label.contains(trimmed, ignoreCase = true)
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { overrides[it.appKey]?.customLabel ?: it.label })
            .toList()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = p.surface,
                border = BorderStroke(1.dp, p.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = p.ink,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = p.inkMuted
                        )
                    }

                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        placeholder = { Text("Search apps", color = p.inkMuted) },
                        leadingIcon = { Icon(Icons.Outlined.Search, null, tint = p.inkMuted) },
                        trailingIcon = if (query.isNotEmpty()) {
                            {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Outlined.Close, "Clear search", tint = p.inkMuted)
                                }
                            }
                        } else null,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = p.surfaceElevated,
                            unfocusedContainerColor = p.surfaceElevated,
                            focusedTextColor = p.ink,
                            unfocusedTextColor = p.ink,
                            focusedBorderColor = p.accent,
                            unfocusedBorderColor = p.border,
                            cursorColor = p.accent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filtered, key = { it.appKey }) { app ->
                            val label = overrides[app.appKey]?.customLabel ?: app.label
                            val iconBitmap by produceState<ImageBitmap?>(
                                initialValue = null,
                                key1 = app.appKey
                            ) {
                                value = appsRepository.getAppIcon(app.appKey, IconRenderConfig())
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = p.surfaceElevated.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectApp(app) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    if (iconBitmap != null) {
                                        Image(
                                            bitmap = iconBitmap!!,
                                            contentDescription = null,
                                            colorFilter = monochromeFilter,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(p.border),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label.take(1).uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = p.ink
                                            )
                                        }
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = p.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        MinimalPillButton(
                            label = "Cancel",
                            onClick = onDismiss
                        )
                    }
                }
            }
        }
    }
}
