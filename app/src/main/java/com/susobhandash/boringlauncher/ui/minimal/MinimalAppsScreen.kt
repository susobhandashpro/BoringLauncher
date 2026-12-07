package com.susobhandash.boringlauncher.ui.minimal

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.susobhandash.boringlauncher.core.model.AppCategoryMapper
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.data.apps.InstalledAppsRepository
import com.susobhandash.boringlauncher.data.db.AppOverrideEntity
import com.susobhandash.boringlauncher.data.notifications.ActiveNotificationItem
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MinimalAppsScreen(
    apps: List<InstalledApp>,
    overrides: Map<String, AppOverrideEntity>,
    appsRepository: InstalledAppsRepository,
    notifications: List<ActiveNotificationItem>,
    hasNotificationAccess: Boolean,
    listenerConnected: Boolean,
    bottomContentPadding: Dp,
    onRequestNotificationAccess: () -> Unit,
    onOpenNotification: (ActiveNotificationItem) -> Unit,
    onRequestDefaultHome: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = MinimalTokens.palette
    val haptics = rememberBoringHaptics()
    val keyboard = LocalSoftwareKeyboardController.current
    val appListState = rememberLazyListState()
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showHidden by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = searchQuery.isNotEmpty() || showHidden) {
        if (searchQuery.isNotEmpty()) {
            searchQuery = ""
            keyboard?.hide()
        } else if (showHidden) {
            showHidden = false
        }
    }

    val hasPrivateSpace by appsRepository.hasPrivateSpace.collectAsStateWithLifecycle()
    val isPrivateSpaceLocked by appsRepository.isPrivateSpaceLocked.collectAsStateWithLifecycle()
    val requiresDefaultHomeForPrivateSpace by appsRepository.requiresDefaultHomeForPrivateSpace.collectAsStateWithLifecycle()

    val visibleApps = remember(apps, overrides) {
        apps.filter { overrides[it.appKey]?.isHidden != true }
    }
    val regularVisibleApps = remember(visibleApps) {
        visibleApps.filter { !it.isPrivateProfile }
    }
    val privateVisibleApps = remember(visibleApps) {
        visibleApps.filter { it.isPrivateProfile }
    }
    val hiddenApps = remember(apps, overrides) {
        apps.filter { overrides[it.appKey]?.isHidden == true }
    }

    val displayApps = remember(regularVisibleApps, overrides, searchQuery) {
        val q = searchQuery.trim()
        val list = if (q.isEmpty()) {
            regularVisibleApps
        } else {
            regularVisibleApps.filter { app ->
                val resolved = overrides[app.appKey]?.customLabel ?: app.label
                resolved.contains(q, ignoreCase = true)
            }
        }
        list.sortedWith(
            compareBy(String.CASE_INSENSITIVE_ORDER) {
                overrides[it.appKey]?.customLabel ?: it.label
            }
        )
    }

    val letterSections = remember(displayApps, overrides) {
        if (searchQuery.isNotBlank()) {
            emptyList()
        } else {
            val labeled = displayApps.map { app ->
                val resolved = overrides[app.appKey]?.customLabel ?: app.label
                app.copy(label = resolved)
            }
            AppCategoryMapper.groupAlphabetically(labeled)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        val wide = maxWidth >= 700.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (wide) 980.dp else 560.dp)
            ) {
                Spacer(Modifier.height(14.dp))

                MinimalNotificationStackSection(
                    notifications = notifications,
                    hasAccess = hasNotificationAccess,
                    listenerConnected = listenerConnected,
                    onRequestAccess = onRequestNotificationAccess,
                    onOpenNotification = onOpenNotification
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = p.border,
                    thickness = 1.dp
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    placeholder = { Text("Search apps", color = p.inkMuted) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = p.inkMuted
                        )
                    },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = {
                                searchQuery = ""
                                keyboard?.hide()
                            }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear search",
                                    tint = p.inkMuted
                                )
                            }
                        }
                    } else null,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = p.surface,
                        unfocusedContainerColor = p.surface,
                        focusedTextColor = p.ink,
                        unfocusedTextColor = p.ink,
                        focusedBorderColor = p.accent,
                        unfocusedBorderColor = p.border,
                        cursorColor = p.accent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(10.dp))

                if (showHidden) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Hidden Apps (${hiddenApps.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = p.ink,
                            fontWeight = FontWeight.SemiBold
                        )
                        MinimalPillButton(
                            label = "Back to Apps",
                            onClick = {
                                haptics.tap()
                                showHidden = false
                            }
                        )
                    }
                }

                val sectionLetterByIndex = remember(letterSections) {
                    buildList<Char> {
                        letterSections.forEach { section ->
                            add(section.letter)
                            repeat(section.apps.size) { add(section.letter) }
                        }
                    }
                }
                LaunchedEffect(appListState, sectionLetterByIndex, showHidden, searchQuery) {
                    if (showHidden || searchQuery.isNotBlank() || sectionLetterByIndex.isEmpty()) {
                        return@LaunchedEffect
                    }
                    var lastLetter: Char? = null
                    snapshotFlow {
                        sectionLetterByIndex.getOrNull(appListState.firstVisibleItemIndex) to
                            appListState.isScrollInProgress
                    }.collect { (letter, scrolling) ->
                        if (!scrolling) {
                            lastLetter = letter
                        } else if (letter != null && letter != lastLetter) {
                            if (lastLetter != null) {
                                haptics.dragTick()
                            }
                            lastLetter = letter
                        }
                    }
                }

                LazyColumn(
                    state = appListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = bottomContentPadding),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (showHidden) {
                        if (hiddenApps.isEmpty()) {
                            item(key = "no_hidden") {
                                Text(
                                    text = "No hidden apps. Long-press any app to hide it.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = p.inkMuted,
                                    modifier = Modifier.padding(vertical = 20.dp)
                                )
                            }
                        } else {
                            items(hiddenApps, key = { "hidden:${it.appKey}" }) { app ->
                                val label = overrides[app.appKey]?.customLabel ?: app.label
                                MinimalAppNameRow(
                                    label = label,
                                    onClick = {
                                        haptics.tap()
                                        onLaunchApp(app)
                                    },
                                    onLongClick = {
                                        haptics.longPress()
                                        onLongPressApp(app)
                                    }
                                )
                            }
                        }
                    } else if (searchQuery.isNotBlank()) {
                        if (displayApps.isEmpty()) {
                            item(key = "no_search_results") {
                                Text(
                                    text = "No matching apps",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = p.inkMuted,
                                    modifier = Modifier.padding(vertical = 24.dp)
                                )
                            }
                        } else {
                            items(displayApps, key = { it.appKey }) { app ->
                                val label = overrides[app.appKey]?.customLabel ?: app.label
                                MinimalAppNameRow(
                                    label = label,
                                    onClick = {
                                        keyboard?.hide()
                                        haptics.tap()
                                        onLaunchApp(app)
                                    },
                                    onLongClick = {
                                        keyboard?.hide()
                                        haptics.longPress()
                                        onLongPressApp(app)
                                    }
                                )
                            }
                        }
                    } else {
                        letterSections.forEach { section ->
                            item(key = "letter_${section.letter}") {
                                Text(
                                    text = section.letter.toString(),
                                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.4.sp),
                                    color = p.accent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 14.dp, bottom = 4.dp, start = 4.dp)
                                )
                            }
                            items(section.apps, key = { it.appKey }) { labeledApp ->
                                val original = apps.firstOrNull { it.appKey == labeledApp.appKey } ?: labeledApp
                                MinimalAppNameRow(
                                    label = labeledApp.label,
                                    onClick = {
                                        haptics.tap()
                                        onLaunchApp(original)
                                    },
                                    onLongClick = {
                                        haptics.longPress()
                                        onLongPressApp(original)
                                    }
                                )
                            }
                        }

                        if (hasPrivateSpace || privateVisibleApps.isNotEmpty() || requiresDefaultHomeForPrivateSpace) {
                            item(key = "minimal_private_space") {
                                Spacer(Modifier.height(14.dp))
                                MinimalPrivateSpacePanel(
                                    apps = privateVisibleApps,
                                    overrides = overrides,
                                    isLocked = isPrivateSpaceLocked,
                                    requiresDefaultHome = requiresDefaultHomeForPrivateSpace,
                                    onToggleLock = {
                                        haptics.confirm()
                                        appsRepository.togglePrivateSpaceLock()
                                    },
                                    onRequestDefaultHome = onRequestDefaultHome,
                                    onLaunchApp = onLaunchApp,
                                    onLongPressApp = onLongPressApp
                                )
                            }
                        }

                        if (hiddenApps.isNotEmpty()) {
                            item(key = "hidden_footer") {
                                Spacer(Modifier.height(12.dp))
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = p.surface,
                                    border = BorderStroke(1.dp, p.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            haptics.tap()
                                            showHidden = true
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.VisibilityOff,
                                            contentDescription = null,
                                            tint = p.inkMuted,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Text(
                                            text = "Hidden apps (${hiddenApps.size})",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = p.inkMuted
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MinimalAppNameRow(
    label: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val p = MinimalTokens.palette
    val interaction = remember { MutableInteractionSource() }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .minimalPressScale(interaction, pressedScale = 0.985f)
                .clip(RoundedCornerShape(12.dp))
                .combinedClickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(horizontal = 6.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(p.inkMuted.copy(alpha = 0.7f))
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = p.ink,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        HorizontalDivider(
            color = p.border.copy(alpha = 0.45f),
            thickness = 0.6.dp,
            modifier = Modifier.padding(start = 22.dp)
        )
    }
}

@Composable
private fun MinimalPrivateSpacePanel(
    apps: List<InstalledApp>,
    overrides: Map<String, AppOverrideEntity>,
    isLocked: Boolean,
    requiresDefaultHome: Boolean,
    onToggleLock: () -> Unit,
    onRequestDefaultHome: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit
) {
    val p = MinimalTokens.palette
    MinimalPanel(cornerRadius = 20.dp, contentPadding = 14.dp) {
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
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = p.accent,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "Private Space",
                        style = MaterialTheme.typography.titleSmall,
                        color = p.ink,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = when {
                            requiresDefaultHome -> "Set BoringLauncher as Default Home to access"
                            isLocked -> "Locked"
                            else -> "${apps.size} app${if (apps.size == 1) "" else "s"}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = p.inkMuted
                    )
                }
            }
            if (requiresDefaultHome) {
                MinimalPillButton(
                    label = "Set Default",
                    accent = true,
                    onClick = onRequestDefaultHome
                )
            } else {
                MinimalPillButton(
                    label = if (isLocked) "Unlock" else "Lock",
                    strong = isLocked,
                    onClick = onToggleLock
                )
            }
        }

        if (!requiresDefaultHome && !isLocked && apps.isNotEmpty()) {
            HorizontalDivider(color = p.border, thickness = 1.dp)
            apps.forEach { app ->
                val label = overrides[app.appKey]?.customLabel ?: app.label
                MinimalAppNameRow(
                    label = label,
                    onClick = { onLaunchApp(app) },
                    onLongClick = { onLongPressApp(app) }
                )
            }
        }
    }
}
