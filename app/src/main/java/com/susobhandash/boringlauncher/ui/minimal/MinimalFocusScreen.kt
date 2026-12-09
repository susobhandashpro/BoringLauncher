package com.susobhandash.boringlauncher.ui.minimal

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.susobhandash.boringlauncher.core.model.AppTimeLimitRule
import com.susobhandash.boringlauncher.core.model.FocusSessionState
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.core.model.MinimalAppearance
import com.susobhandash.boringlauncher.core.model.MinimalCalendarHelper
import com.susobhandash.boringlauncher.data.apps.InstalledAppsRepository
import com.susobhandash.boringlauncher.data.db.AppOverrideEntity
import com.susobhandash.boringlauncher.data.notifications.ActiveNotificationItem
import com.susobhandash.boringlauncher.data.usage.UsageSummaryState
import com.susobhandash.boringlauncher.system.LauncherSystemActions
import com.susobhandash.boringlauncher.ui.components.AppLockPinUnlockDialog
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Brief celebratory summary displayed inside the Focus panel for 2 seconds when Focus ends.
 */
data class FocusCompletionSummary(
    val plannedMinutes: Int,
    val focusedSeconds: Int,
    val finishedFullSession: Boolean
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MinimalFocusScreen(
    appearance: MinimalAppearance,
    usageState: UsageSummaryState,
    focusState: FocusSessionState,
    focusRemainingMs: Long,
    focusCompletionSummary: FocusCompletionSummary?,
    notificationsRevealed: Boolean,
    notifications: List<ActiveNotificationItem>,
    hasNotificationAccess: Boolean,
    listenerConnected: Boolean,
    bottomContentPadding: Dp,
    onSelectAppearance: (MinimalAppearance) -> Unit,
    onRefreshUsage: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    onStartFocus: (Int) -> Unit,
    onEndFocus: () -> Unit,
    onRevealNotifications: () -> Unit,
    onConcealNotifications: () -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onOpenNotification: (ActiveNotificationItem) -> Unit,
    onReturnToRegularLauncher: () -> Unit,
    hasAppLockPin: Boolean,
    appTimeLimits: List<AppTimeLimitRule>,
    apps: List<InstalledApp>,
    appsByKey: Map<String, InstalledApp>,
    overrides: Map<String, AppOverrideEntity>,
    appsRepository: InstalledAppsRepository,
    isAppUnlockedWithBypass: (String) -> Boolean,
    onUpsertAppLimit: (String, Int) -> Unit,
    onRemoveAppLimit: (String) -> Unit,
    onRevokeAppBypass: (String) -> Unit,
    onVerifyPin: suspend (String) -> Boolean,
    activeAutoRuleName: String? = null,
    modifier: Modifier = Modifier
) {
    val p = MinimalTokens.palette
    val haptics = rememberBoringHaptics()
    var selectedMinutes by remember { mutableIntStateOf(25) }
    var showCustomDurationDialog by remember { mutableStateOf(false) }
    var showAllUsageApps by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wide = maxWidth >= 700.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = bottomContentPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = if (wide) 980.dp else 560.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Direct Light / Dark appearance switcher
                MinimalPanel(cornerRadius = 22.dp, contentPadding = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Appearance",
                                style = MaterialTheme.typography.titleSmall,
                                color = p.ink,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Minimal Mode palette",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.inkMuted
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        MinimalSegmentedToggle(
                            options = listOf(
                                MinimalAppearance.LIGHT to "Light",
                                MinimalAppearance.DARK to "Dark"
                            ),
                            selected = appearance,
                            onSelect = {
                                haptics.tap()
                                onSelectAppearance(it)
                            },
                            modifier = Modifier.width(172.dp)
                        )
                    }
                }

                val usageBlock: @Composable () -> Unit = {
                    // Digital Wellbeing-inspired Today's Usage panel
                    MinimalPanel(cornerRadius = 24.dp, contentPadding = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Today's Usage",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = p.ink,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (usageState is UsageSummaryState.Ready) {
                                    Text(
                                        text = usageState.scopeNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = p.inkMuted
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    haptics.tap()
                                    onRefreshUsage()
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Refresh usage",
                                    tint = p.inkMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        when (usageState) {
                            UsageSummaryState.PermissionRequired -> {
                                Text(
                                    text = "Usage Access is optional and processed strictly on your device to summarize today's app time.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.inkMuted
                                )
                                MinimalPillButton(
                                    label = "Grant Usage Access",
                                    accent = true,
                                    onClick = onRequestUsageAccess,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            is UsageSummaryState.Unavailable -> {
                                Text(
                                    text = usageState.reason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.inkMuted
                                )
                            }
                            is UsageSummaryState.Ready -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Text(
                                        text = MinimalCalendarHelper.formatUsageDuration(usageState.totalForegroundMs),
                                        style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
                                        color = p.ink,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${usageState.entries.size} app${if (usageState.entries.size == 1) "" else "s"} today",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = p.inkMuted,
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    )
                                }

                                if (usageState.entries.isEmpty()) {
                                    Text(
                                        text = "No foreground app activity recorded yet today.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = p.inkMuted
                                    )
                                } else {
                                    val maxEntryMs = usageState.entries.first().foregroundMs.coerceAtLeast(1L)
                                    val visibleList = if (showAllUsageApps) {
                                        usageState.entries
                                    } else {
                                        usageState.entries.take(5)
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        visibleList.forEachIndexed { idx, entry ->
                                            val ratio = (entry.foregroundMs.toFloat() / maxEntryMs.toFloat()).coerceIn(0.06f, 1f)
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = entry.appLabel,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = p.ink,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        text = MinimalCalendarHelper.formatUsageDuration(entry.foregroundMs),
                                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                                        color = p.inkMuted,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(6.dp)
                                                        .clip(CircleShape)
                                                        .background(p.surfaceElevated)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth(ratio)
                                                            .height(6.dp)
                                                            .clip(CircleShape)
                                                            .background(if (idx == 0) p.accent else p.surfaceSelected)
                                                    )
                                                }
                                            }
                                        }
                                        if (usageState.entries.size > 5) {
                                            MinimalPillButton(
                                                label = if (showAllUsageApps) "Show Top 5" else "Show All (${usageState.entries.size})",
                                                onClick = { showAllUsageApps = !showAllUsageApps },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val focusBlock: @Composable () -> Unit = {
                    // Timed Focus panel (supports pre-Focus, active countdown, and 2s celebration burst)
                    if (focusCompletionSummary != null) {
                        FocusCompletedCelebrationPanel(summary = focusCompletionSummary)
                    } else {
                        MinimalPanel(cornerRadius = 24.dp, contentPadding = 16.dp) {
                            if (!focusState.isActive) {
                                Text(
                                    text = "Focus",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = p.ink,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Hides the other launcher screens and conceals notifications until the timer finishes or you end Focus.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.inkMuted
                                )

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val presets = listOf(15, 25, 45, 60)
                                    presets.forEach { mins ->
                                        val selected = selectedMinutes == mins
                                        FocusDurationChip(
                                            label = "${mins}m",
                                            selected = selected,
                                            onClick = {
                                                haptics.tap()
                                                selectedMinutes = mins
                                            }
                                        )
                                    }
                                    val isCustom = selectedMinutes !in presets
                                    FocusDurationChip(
                                        label = if (isCustom) "${selectedMinutes}m" else "Custom",
                                        selected = isCustom,
                                        onClick = {
                                            haptics.tap()
                                            showCustomDurationDialog = true
                                        }
                                    )
                                }

                                MinimalPillButton(
                                    label = "Start ${selectedMinutes}m Focus",
                                    accent = true,
                                    onClick = {
                                        haptics.confirm()
                                        onStartFocus(selectedMinutes)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                val totalDuration = focusState.durationMs.coerceAtLeast(1L)
                                val progress = (focusRemainingMs.toFloat() / totalDuration.toFloat()).coerceIn(0f, 1f)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(p.accent)
                                        )
                                        Text(
                                            text = "Focus Active",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = p.ink,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Text(
                                        text = "Calls alert normally",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = p.inkMuted
                                    )
                                }

                                Text(
                                    text = MinimalCalendarHelper.formatCountdown(focusRemainingMs),
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontSize = 44.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = p.ink,
                                    fontWeight = FontWeight.Bold
                                )

                                val reducedMotion = MinimalTokens.reducedMotion
                                LinearWavyProgressIndicator(
                                    progress = { progress },
                                    color = p.accent,
                                    trackColor = p.surfaceElevated,
                                    amplitude = { currentProgress ->
                                        if (reducedMotion || currentProgress <= 0f) 0f else 0.7f
                                    },
                                    wavelength = 28.dp,
                                    waveSpeed = if (reducedMotion) 0.dp else 14.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(14.dp)
                                )

                                MinimalPillButton(
                                    label = "End Focus",
                                    strong = true,
                                    onClick = {
                                        haptics.confirm()
                                        onEndFocus()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                val concealedNotificationsBlock: @Composable () -> Unit = {
                    // Borderless concealed & swipeable notification stack during Focus (MM-06 + Obs 4)
                    if (focusState.isActive) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (notificationsRevealed) {
                                            Icons.Outlined.Visibility
                                        } else {
                                            Icons.Outlined.VisibilityOff
                                        },
                                        contentDescription = null,
                                        tint = p.inkMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (notificationsRevealed) "Notifications" else "Notifications Concealed",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = p.ink,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (notificationsRevealed) {
                                    MinimalPillButton(
                                        label = "Conceal",
                                        onClick = {
                                            haptics.tap()
                                            onConcealNotifications()
                                        }
                                    )
                                }
                            }

                            if (!notificationsRevealed) {
                                // Never compose real notification strings or semantics while concealed.
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(p.surfaceElevated.copy(alpha = 0.72f))
                                        .padding(14.dp)
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (MinimalTokens.reducedMotion) Modifier else Modifier.blur(8.dp)
                                            )
                                            .clearAndSetSemantics {
                                                contentDescription = "Notifications concealed during Focus"
                                            }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.55f)
                                                .height(12.dp)
                                                .clip(CircleShape)
                                                .background(p.border)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.85f)
                                                .height(10.dp)
                                                .clip(CircleShape)
                                                .background(p.border.copy(alpha = 0.75f))
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.68f)
                                                .height(10.dp)
                                                .clip(CircleShape)
                                                .background(p.border.copy(alpha = 0.6f))
                                        )
                                    }
                                }
                                MinimalPillButton(
                                    label = "Reveal Notifications",
                                    onClick = {
                                        haptics.tap()
                                        onRevealNotifications()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .semantics {
                                            contentDescription = "Reveal Notifications"
                                        }
                                )
                            } else {
                                MinimalNotificationStackSection(
                                    notifications = notifications,
                                    hasAccess = hasNotificationAccess,
                                    listenerConnected = listenerConnected,
                                    onRequestAccess = onRequestNotificationAccess,
                                    onOpenNotification = onOpenNotification
                                )
                            }

                            HorizontalDivider(
                                color = p.border,
                                thickness = 1.dp,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }

                var showAddLimitPicker by remember { mutableStateOf(false) }
                var editingLimitPackage by remember { mutableStateOf<Pair<String, String>?>(null) }
                var pendingUnlockForLimitEdit by remember { mutableStateOf<Pair<String, String>?>(null) }
                var pendingUnlockForLimitRemove by remember { mutableStateOf<Pair<String, String>?>(null) }

                val appLimitsBlock: @Composable () -> Unit = {
                    val usageMap = when (usageState) {
                        is UsageSummaryState.Ready -> usageState.entries.associate { it.packageName to it.foregroundMs }
                        else -> emptyMap()
                    }
                    MinimalAppTimeLimitsCard(
                        hasAppLockPin = hasAppLockPin,
                        usageAccessGranted = usageState !is UsageSummaryState.PermissionRequired,
                        limits = appTimeLimits,
                        usageMap = usageMap,
                        apps = apps,
                        appsByKey = appsByKey,
                        overrides = overrides,
                        isAppUnlockedWithBypass = isAppUnlockedWithBypass,
                        onRequestUsageAccess = onRequestUsageAccess,
                        onRevokeBypass = onRevokeAppBypass,
                        onAddLimitClick = { showAddLimitPicker = true },
                        onEditLimitClick = { pkg, label, isLockedNow ->
                            if (isLockedNow && hasAppLockPin) {
                                pendingUnlockForLimitEdit = pkg to label
                            } else {
                                editingLimitPackage = pkg to label
                            }
                        },
                        onRemoveLimitClick = { pkg, label, isLockedNow ->
                            if (isLockedNow && hasAppLockPin) {
                                pendingUnlockForLimitRemove = pkg to label
                            } else {
                                onRemoveAppLimit(pkg)
                            }
                        }
                    )
                }

                // When Focus is active (or during the 2s completion burst), keep Focus panel first;
                // otherwise keep Usage above Focus as specified in MM-05.
                if (focusState.isActive || focusCompletionSummary != null) {
                    focusBlock()
                    concealedNotificationsBlock()
                    usageBlock()
                    appLimitsBlock()
                } else {
                    usageBlock()
                    appLimitsBlock()
                    focusBlock()
                }

                if (showAddLimitPicker) {
                    MinimalAppPickerDialog(
                        title = "Limit App Usage",
                        subtitle = "Choose an app to give a daily time allowance in Focus.",
                        apps = apps,
                        overrides = overrides,
                        appsRepository = appsRepository,
                        onSelectApp = { picked ->
                            showAddLimitPicker = false
                            val displayLabel = overrides[picked.appKey]?.customLabel ?: picked.label
                            val currentlyLocked = hasAppLockPin && when (usageState) {
                                is UsageSummaryState.Ready -> {
                                    val rule = appTimeLimits.firstOrNull { it.packageName == picked.packageName }
                                    val used = usageState.entries.firstOrNull { it.packageName == picked.packageName }?.foregroundMs ?: 0L
                                    rule != null && used >= rule.dailyLimitMinutes * 60_000L && !isAppUnlockedWithBypass(picked.packageName)
                                }
                                else -> false
                            }
                            if (currentlyLocked) {
                                pendingUnlockForLimitEdit = picked.packageName to displayLabel
                            } else {
                                editingLimitPackage = picked.packageName to displayLabel
                            }
                        },
                        onDismiss = { showAddLimitPicker = false }
                    )
                }

                editingLimitPackage?.let { (pkg, label) ->
                    val existingMinutes = appTimeLimits.firstOrNull { it.packageName == pkg }?.dailyLimitMinutes
                    AppLimitMinutesDialog(
                        appLabel = label,
                        initialMinutes = existingMinutes ?: 30,
                        hasExistingRule = existingMinutes != null,
                        onSave = { mins ->
                            onUpsertAppLimit(pkg, mins)
                            editingLimitPackage = null
                        },
                        onRemove = {
                            onRemoveAppLimit(pkg)
                            editingLimitPackage = null
                        },
                        onDismiss = { editingLimitPackage = null }
                    )
                }

                pendingUnlockForLimitEdit?.let { (pkg, label) ->
                    AppLockPinUnlockDialog(
                        appLabel = label,
                        subtitle = "Enter your Launcher App PIN to change or extend today's limit.",
                        showGrantChoices = false,
                        onVerifyPin = onVerifyPin,
                        onUnlocked = {
                            pendingUnlockForLimitEdit = null
                            editingLimitPackage = pkg to label
                        },
                        onDismiss = { pendingUnlockForLimitEdit = null }
                    )
                }

                pendingUnlockForLimitRemove?.let { (pkg, label) ->
                    AppLockPinUnlockDialog(
                        appLabel = label,
                        subtitle = "Enter your Launcher App PIN to remove this active limit.",
                        showGrantChoices = false,
                        onVerifyPin = onVerifyPin,
                        onUnlocked = {
                            pendingUnlockForLimitRemove = null
                            onRemoveAppLimit(pkg)
                        },
                        onDismiss = { pendingUnlockForLimitRemove = null }
                    )
                }

                // 5. Return to Regular Launcher (always reachable, including during Focus)
                MinimalPanel(cornerRadius = 22.dp, contentPadding = 16.dp) {
                    Text(
                        text = "Regular Launcher",
                        style = MaterialTheme.typography.titleSmall,
                        color = p.ink,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (activeAutoRuleName != null) {
                            "Triggered by Auto-Rule \"$activeAutoRuleName\". Exiting pauses this rule until the next window."
                        } else {
                            "Restores your regular aesthetic, home pages, dock, folders, and categories. System volume and sound profile stay unchanged."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = p.inkMuted
                    )
                    MinimalPillButton(
                        label = "Return to Regular Launcher",
                        onClick = {
                            haptics.confirm()
                            onReturnToRegularLauncher()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

            }
        }
    }

    if (showCustomDurationDialog) {
        CustomFocusMinutesDialog(
            initialMinutes = selectedMinutes,
            onConfirm = { mins ->
                selectedMinutes = mins
                showCustomDurationDialog = false
            },
            onDismiss = { showCustomDurationDialog = false }
        )
    }
}

@Composable
private fun FocusDurationChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val p = MinimalTokens.palette
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(14.dp)
    Surface(
        shape = shape,
        color = if (selected) p.surfaceSelected else p.surfaceElevated,
        border = BorderStroke(1.dp, if (selected) p.surfaceSelected else p.border),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .minimalPressScale(interaction)
            .clip(shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = if (selected) p.onSurfaceSelected else p.ink,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun CustomFocusMinutesDialog(
    initialMinutes: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val p = MinimalTokens.palette
    var input by remember { mutableStateOf(initialMinutes.toString()) }
    val parsed = input.toIntOrNull()?.takeIf { it in 1..240 }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = p.surface,
                border = BorderStroke(1.dp, p.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Custom Focus Duration",
                        style = MaterialTheme.typography.titleMedium,
                        color = p.ink,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = input,
                        onValueChange = { raw ->
                            if (raw.length <= 3 && raw.all { it.isDigit() }) {
                                input = raw
                            }
                        },
                        singleLine = true,
                        label = { Text("Minutes (1–240)", color = p.inkMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                    ) {
                        MinimalPillButton(
                            label = "Cancel",
                            onClick = onDismiss
                        )
                        MinimalPillButton(
                            label = "Set",
                            accent = true,
                            enabled = parsed != null,
                            onClick = { if (parsed != null) onConfirm(parsed) }
                        )
                    }
                }
            }
        }
    }
}

private data class ConfettiPiece(
    val originRatioX: Float,
    val angleRad: Float,
    val speedFactor: Float,
    val widthDp: Float,
    val heightDp: Float,
    val rotationDeg: Float,
    val spinDeg: Float,
    val isCircle: Boolean,
    val colorSlot: Int
)

@Composable
private fun FocusCompletedCelebrationPanel(
    summary: FocusCompletionSummary
) {
    val p = MinimalTokens.palette
    val reducedMotion = MinimalTokens.reducedMotion
    val progress = remember(summary) { Animatable(if (reducedMotion) 0.35f else 0f) }

    LaunchedEffect(summary, reducedMotion) {
        if (reducedMotion) {
            progress.snapTo(0.35f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 2000, easing = LinearEasing)
            )
        }
    }

    val pieces = remember {
        val rng = Random(2026)
        List(28) { idx ->
            val angle = (-150f + rng.nextFloat() * 120f) * (Math.PI.toFloat() / 180f)
            ConfettiPiece(
                originRatioX = 0.22f + rng.nextFloat() * 0.56f,
                angleRad = angle,
                speedFactor = 0.45f + rng.nextFloat() * 0.75f,
                widthDp = 4f + rng.nextFloat() * 5f,
                heightDp = 4f + rng.nextFloat() * 4f,
                rotationDeg = rng.nextFloat() * 360f,
                spinDeg = -220f + rng.nextFloat() * 440f,
                isCircle = idx % 3 == 0,
                colorSlot = idx % 5
            )
        }
    }

    val colors = remember(p) {
        listOf(
            p.accent,
            Color(0xFFF5B700),
            Color(0xFF3EB489),
            p.ink,
            Color(0xFFFF8A65)
        )
    }

    val subtitle = when {
        summary.finishedFullSession -> "${summary.plannedMinutes}m session finished · nice work"
        summary.focusedSeconds >= 60 -> "${summary.focusedSeconds / 60}m focused · session wrapped up"
        else -> "Session wrapped up cleanly"
    }

    MinimalPanel(cornerRadius = 24.dp, contentPadding = 0.dp) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val t = progress.value.coerceIn(0f, 1f)
                val alpha = when {
                    reducedMotion -> 0.55f
                    t < 0.72f -> 0.92f
                    else -> (((1f - t) / 0.28f).coerceIn(0f, 1f)) * 0.92f
                }
                val startY = size.height * 0.34f
                val maxTravelX = size.width * 0.42f
                val gravityDrop = size.height * 0.52f

                pieces.forEach { piece ->
                    val originX = size.width * piece.originRatioX
                    val distance = t * piece.speedFactor * maxTravelX
                    val x = originX + cos(piece.angleRad) * distance
                    val y = startY + sin(piece.angleRad) * distance * 0.65f + (t * t) * gravityDrop * (0.7f + piece.speedFactor * 0.4f)
                    if (x < -20f || x > size.width + 20f || y < -20f || y > size.height + 20f) {
                        return@forEach
                    }
                    val color = colors[piece.colorSlot].copy(alpha = alpha)
                    val w = piece.widthDp.dp.toPx()
                    val h = piece.heightDp.dp.toPx()
                    if (piece.isCircle) {
                        drawCircle(
                            color = color,
                            radius = w * 0.5f,
                            center = Offset(x, y)
                        )
                    } else {
                        val deg = piece.rotationDeg + piece.spinDeg * t
                        rotate(degrees = deg, pivot = Offset(x, y)) {
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(x - w / 2f, y - h / 2f),
                                size = Size(w, h),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(p.accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = p.accent,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Text(
                    text = "Focus Complete",
                    style = MaterialTheme.typography.titleLarge,
                    color = p.ink,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.inkMuted
                )
            }
        }
    }
}

@Composable
private fun MinimalAppTimeLimitsCard(
    hasAppLockPin: Boolean,
    usageAccessGranted: Boolean,
    limits: List<com.susobhandash.boringlauncher.core.model.AppTimeLimitRule>,
    usageMap: Map<String, Long>,
    apps: List<com.susobhandash.boringlauncher.core.model.InstalledApp>,
    appsByKey: Map<String, com.susobhandash.boringlauncher.core.model.InstalledApp>,
    overrides: Map<String, com.susobhandash.boringlauncher.data.db.AppOverrideEntity>,
    isAppUnlockedWithBypass: (String) -> Boolean,
    onRequestUsageAccess: () -> Unit,
    onRevokeBypass: (String) -> Unit,
    onAddLimitClick: () -> Unit,
    onEditLimitClick: (packageName: String, label: String, isLockedNow: Boolean) -> Unit,
    onRemoveLimitClick: (packageName: String, label: String, isLockedNow: Boolean) -> Unit
) {
    val p = MinimalTokens.palette
    val haptics = rememberBoringHaptics()
    val context = androidx.compose.ui.platform.LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var canDrawOverlays by remember {
        mutableStateOf(LauncherSystemActions.canDrawOverlays(context))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canDrawOverlays = LauncherSystemActions.canDrawOverlays(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    MinimalPanel(cornerRadius = 24.dp, contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "App Time Limits",
                    style = MaterialTheme.typography.titleMedium,
                    color = p.ink,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Lock apps behind your Launcher PIN once they hit their daily limit",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.inkMuted
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            MinimalPillButton(
                label = "+ Limit",
                strong = true,
                onClick = {
                    haptics.tap()
                    onAddLimitClick()
                }
            )
        }

        if (!usageAccessGranted) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = p.surfaceElevated,
                border = BorderStroke(1.dp, p.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onRequestUsageAccess)
            ) {
                Text(
                    text = "Usage Access is needed to measure daily app time. Tap to enable.",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.ink,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else if (hasAppLockPin && limits.isNotEmpty() && !canDrawOverlays) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = p.surfaceElevated,
                border = BorderStroke(1.dp, p.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { LauncherSystemActions.openOverlayPermissionSettings(context) }
            ) {
                Text(
                    text = "Allow 'Display over other apps' so limits lock automatically outside the launcher (via Usage Access, no Accessibility needed). Tap to enable.",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.ink,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (!hasAppLockPin) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = p.surfaceElevated,
                border = BorderStroke(1.dp, p.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Set a Launcher App Lock PIN in Regular Settings → App Lock PIN before reached apps will lock.",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.inkMuted,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (limits.isEmpty()) {
            Text(
                text = "No daily app limits configured yet.",
                style = MaterialTheme.typography.bodySmall,
                color = p.inkMuted
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                limits.forEach { rule ->
                    val matchingApp = apps.firstOrNull { !it.isPrivateProfile && it.packageName == rule.packageName }
                        ?: apps.firstOrNull { it.packageName == rule.packageName }
                    val label = matchingApp?.let { app ->
                        overrides[app.appKey]?.customLabel ?: app.label
                    } ?: runCatching {
                        val info = context.packageManager.getApplicationInfo(rule.packageName, 0)
                        context.packageManager.getApplicationLabel(info).toString()
                    }.getOrDefault(rule.packageName)

                    val usedMs = usageMap[rule.packageName] ?: 0L
                    val limitMs = rule.dailyLimitMinutes.coerceAtLeast(1) * 60_000L
                    val ratio = (usedMs.toFloat() / limitMs.toFloat()).coerceIn(0f, 1f)
                    val reached = usedMs >= limitMs
                    val bypassed = isAppUnlockedWithBypass(rule.packageName)
                    val statusText = when {
                        reached && hasAppLockPin && bypassed -> "PIN unlocked · ${MinimalCalendarHelper.formatUsageDuration(usedMs)} / ${rule.dailyLimitMinutes}m"
                        reached && hasAppLockPin -> "Locked · ${MinimalCalendarHelper.formatUsageDuration(usedMs)} / ${rule.dailyLimitMinutes}m"
                        reached -> "Limit reached · ${rule.dailyLimitMinutes}m / day (no PIN set)"
                        else -> "${MinimalCalendarHelper.formatUsageDuration(usedMs)} of ${rule.dailyLimitMinutes}m today"
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = p.surfaceElevated,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (reached && hasAppLockPin && !bypassed) p.accent else p.border
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                haptics.tap()
                                onEditLimitClick(rule.packageName, label, reached && !bypassed)
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (reached && hasAppLockPin) {
                                        Icon(
                                            imageVector = if (bypassed) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                                            contentDescription = if (bypassed) "Unlocked" else "Locked",
                                            tint = if (bypassed) p.inkMuted else p.accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = p.ink,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (reached && hasAppLockPin && bypassed) {
                                        MinimalPillButton(
                                            label = "Relock",
                                            onClick = {
                                                haptics.tap()
                                                onRevokeBypass(rule.packageName)
                                            }
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Remove limit",
                                        tint = p.inkMuted,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clickable {
                                                haptics.tap()
                                                onRemoveLimitClick(rule.packageName, label, reached && !bypassed)
                                            }
                                    )
                                }
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (reached && hasAppLockPin && !bypassed) p.accent else p.inkMuted
                            )
                            androidx.compose.material3.LinearProgressIndicator(
                                progress = { ratio },
                                color = if (reached && hasAppLockPin && !bypassed) p.accent else p.ink,
                                trackColor = p.border,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppLimitMinutesDialog(
    appLabel: String,
    initialMinutes: Int,
    hasExistingRule: Boolean,
    onSave: (Int) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = MinimalTokens.palette
    val haptics = rememberBoringHaptics()
    var minutesInput by remember(initialMinutes) {
        mutableStateOf(initialMinutes.coerceIn(1, 720).toString())
    }
    val parsedMinutes = minutesInput.toIntOrNull()?.takeIf { it in 1..720 }
    val presets = listOf(5, 15, 30, 45, 60, 120)

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = p.surface,
                border = BorderStroke(1.dp, p.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 400.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = appLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = p.ink,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Choose a daily allowance in minutes (1–720).",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.inkMuted
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { preset ->
                            val selected = parsedMinutes == preset
                            MinimalPillButton(
                                label = if (preset >= 60) "${preset / 60}h" else "${preset}m",
                                strong = selected,
                                onClick = {
                                    haptics.tap()
                                    minutesInput = preset.toString()
                                }
                            )
                        }
                    }
                    androidx.compose.material3.OutlinedTextField(
                        value = minutesInput,
                        onValueChange = { raw ->
                            if (raw.length <= 3 && raw.all { it in '0'..'9' }) {
                                minutesInput = raw
                            }
                        },
                        singleLine = true,
                        label = { Text("Minutes per day") },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (hasExistingRule) {
                            MinimalPillButton(
                                label = "Remove",
                                destructive = true,
                                onClick = {
                                    haptics.tick()
                                    onRemove()
                                }
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        MinimalPillButton(
                            label = "Cancel",
                            onClick = {
                                haptics.tap()
                                onDismiss()
                            }
                        )
                        MinimalPillButton(
                            label = "Save",
                            strong = true,
                            enabled = parsedMinutes != null,
                            onClick = {
                                parsedMinutes?.let {
                                    haptics.confirm()
                                    onSave(it)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
