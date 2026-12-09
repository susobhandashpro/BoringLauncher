package com.susobhandash.boringlauncher.ui.minimal

import android.app.Activity
import android.os.SystemClock
import android.view.WindowManager
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.susobhandash.boringlauncher.core.model.AppShortcutItem
import com.susobhandash.boringlauncher.core.model.AppTimeLimitRule
import com.susobhandash.boringlauncher.core.model.DailyChecklistItem
import com.susobhandash.boringlauncher.core.model.FocusSessionState
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.core.model.MinimalAppearance
import com.susobhandash.boringlauncher.core.model.MinimalCalendarHelper
import com.susobhandash.boringlauncher.core.model.MinimalDestination
import com.susobhandash.boringlauncher.core.model.MinimalRingerMode
import com.susobhandash.boringlauncher.core.model.StopwatchState
import com.susobhandash.boringlauncher.core.model.VolumeStreamTarget
import com.susobhandash.boringlauncher.data.apps.InstalledAppsRepository
import com.susobhandash.boringlauncher.data.notifications.ActiveNotificationItem
import com.susobhandash.boringlauncher.data.notifications.ShelfNotificationTracker
import com.susobhandash.boringlauncher.data.preferences.LauncherPreferences
import com.susobhandash.boringlauncher.data.usage.AppLockManager
import com.susobhandash.boringlauncher.data.usage.UsageStatsRepository
import com.susobhandash.boringlauncher.data.usage.UsageSummaryState
import com.susobhandash.boringlauncher.data.workspace.LauncherWorkspaceRepository
import com.susobhandash.boringlauncher.system.LauncherSystemActions
import com.susobhandash.boringlauncher.system.MinimalSoundController
import com.susobhandash.boringlauncher.system.MinimalSystemActions
import com.susobhandash.boringlauncher.system.TorchController
import com.susobhandash.boringlauncher.ui.components.AppActionSheet
import com.susobhandash.boringlauncher.ui.shelf.SHELF_NOTE_PLACEMENT_ID
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.ZoneId

@Composable
fun MinimalShell(
    preferences: LauncherPreferences,
    appsRepository: InstalledAppsRepository,
    workspaceRepository: LauncherWorkspaceRepository,
    torchController: TorchController,
    usageStatsRepository: UsageStatsRepository,
    soundController: MinimalSoundController,
    appLockManager: AppLockManager,
    resumeTick: Int,
    onSelectAppearance: (MinimalAppearance) -> Unit,
    onSelectScreen: (MinimalDestination) -> Unit,
    onSetEssentialsCapacity: (Int) -> Unit,
    onSetEssentialSlot: (Int, String?) -> Unit,
    onSetCalculatorApp: (String?) -> Unit,
    onSelectVolumeStream: (VolumeStreamTarget) -> Unit,
    onUpdateStopwatch: (StopwatchState) -> Unit,
    onUpdateFocus: (FocusSessionState) -> Unit,
    onUpdateChecklist: (List<DailyChecklistItem>) -> Unit,
    onUpsertAppLimit: (String, Int) -> Unit,
    onRemoveAppLimit: (String) -> Unit,
    onVerifyAppLockPin: suspend (String) -> Boolean,
    onLaunchApp: (InstalledApp) -> Unit,
    onLaunchAppShortcut: (AppShortcutItem) -> Unit,
    onOpenNotification: (ActiveNotificationItem) -> Unit,
    onReturnToRegularLauncher: () -> Unit,
    onRequestDeviceAdmin: () -> Unit = {},
    onRequestDefaultHome: () -> Unit
) {
    val context = LocalContext.current
    val hostView = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val p = MinimalTokens.palette
    val haptics = rememberBoringHaptics()
    val snackbarHostState = remember { SnackbarHostState() }

    val minimal = preferences.minimal
    val bootCount = remember { MinimalSystemActions.currentBootCount(context) }

    val apps by appsRepository.apps.collectAsStateWithLifecycle()
    val appsByKey = remember(apps) { apps.associateBy { it.appKey } }
    val categories by workspaceRepository.observeCategories().collectAsStateWithLifecycle(initialValue = emptyList())
    val foldersMap by workspaceRepository.observeFoldersMap().collectAsStateWithLifecycle(initialValue = emptyMap())
    val overrides by workspaceRepository.observeOverridesMap().collectAsStateWithLifecycle(initialValue = emptyMap())
    val scribbleNotes by workspaceRepository.observeScribbleNotesMap().collectAsStateWithLifecycle(initialValue = emptyMap())
    val isTorchOn by torchController.isTorchOn.collectAsStateWithLifecycle()
    val soundSnapshot by soundController.snapshot.collectAsStateWithLifecycle()
    val activeNotifications by ShelfNotificationTracker.activeNotifications.collectAsStateWithLifecycle()
    val listenerConnected by ShelfNotificationTracker.listenerConnected.collectAsStateWithLifecycle()
    val bypassRevision by appLockManager.bypassRevision.collectAsStateWithLifecycle()

    var hasNotificationAccess by remember {
        mutableStateOf(ShelfNotificationTracker.isPermissionGranted(context))
    }
    var usageState by remember { mutableStateOf<UsageSummaryState>(UsageSummaryState.PermissionRequired) }
    var focusNotificationsRevealed by remember { mutableStateOf(false) }
    var selectedActionApp by remember { mutableStateOf<InstalledApp?>(null) }

    // Ensure regular window blur effects are cleared in Minimal Mode.
    LaunchedEffect(hostView) {
        val window = (context as? Activity)?.window ?: return@LaunchedEffect
        runCatching {
            window.clearFlags(
                WindowManager.LayoutParams.FLAG_BLUR_BEHIND or
                    WindowManager.LayoutParams.FLAG_DIM_BEHIND
            )
            val attrs = window.attributes
            attrs.blurBehindRadius = 0
            attrs.dimAmount = 0f
            window.attributes = attrs
            window.setBackgroundBlurRadius(0)
        }
    }

    // Observe hardware volume / ringer profile broadcasts only while Minimal Mode is mounted.
    DisposableEffect(soundController) {
        soundController.startObserving()
        onDispose { soundController.stopObserving() }
    }

    // Re-conceal Focus notifications whenever leaving/backgrounding the launcher or locking device.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                focusNotificationsRevealed = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Re-conceal whenever Focus starts or ends.
    LaunchedEffect(minimal.focus.isActive, minimal.focus.startedElapsedRealtimeMs) {
        focusNotificationsRevealed = false
    }

    // Focus monotonic + reboot-aware timer ticker & expiry handler + 2s celebration burst.
    var focusRemainingMs by remember { mutableLongStateOf(0L) }
    var focusCompletionSummary by remember { mutableStateOf<FocusCompletionSummary?>(null) }

    LaunchedEffect(focusCompletionSummary) {
        if (focusCompletionSummary != null) {
            delay(2000L)
            focusCompletionSummary = null
        }
    }

    LaunchedEffect(minimal.focus, bootCount, resumeTick) {
        val wasActive = minimal.focus.isActive
        val reconciled = minimal.focus.reconcile(
            nowElapsedRealtimeMs = SystemClock.elapsedRealtime(),
            nowWallClockMs = System.currentTimeMillis(),
            currentBootCount = bootCount
        )
        if (reconciled != minimal.focus) {
            onUpdateFocus(reconciled)
        }
        if (!reconciled.isActive) {
            val endedRecently = wasActive &&
                minimal.focus.endWallClockMs > 0L &&
                (System.currentTimeMillis() - minimal.focus.endWallClockMs) in 0L..120_000L
            focusRemainingMs = 0L
            if (endedRecently && focusCompletionSummary == null) {
                val plannedMinutes = (minimal.focus.durationMs / 60_000L).toInt().coerceAtLeast(1)
                val focusedSeconds = (minimal.focus.durationMs / 1000L).toInt().coerceAtLeast(1)
                focusNotificationsRevealed = false
                focusCompletionSummary = FocusCompletionSummary(
                    plannedMinutes = plannedMinutes,
                    focusedSeconds = focusedSeconds,
                    finishedFullSession = true
                )
            }
            return@LaunchedEffect
        }
        while (true) {
            val rem = reconciled.remainingMs(
                nowElapsedRealtimeMs = SystemClock.elapsedRealtime(),
                nowWallClockMs = System.currentTimeMillis(),
                currentBootCount = bootCount
            )
            focusRemainingMs = rem
            if (rem <= 0L) {
                val plannedMinutes = (reconciled.durationMs / 60_000L).toInt().coerceAtLeast(1)
                val focusedSeconds = (reconciled.durationMs / 1000L).toInt().coerceAtLeast(1)
                focusNotificationsRevealed = false
                focusCompletionSummary = FocusCompletionSummary(
                    plannedMinutes = plannedMinutes,
                    focusedSeconds = focusedSeconds,
                    finishedFullSession = true
                )
                onUpdateFocus(FocusSessionState())
                break
            }
            delay(500L)
        }
    }

    val isFocusActive = minimal.focus.isActive && focusRemainingMs > 0L
    val keepFocusLock = isFocusActive || focusCompletionSummary != null
    val currentDestination = if (keepFocusLock) MinimalDestination.FOCUS else minimal.activeScreen

    // Hide the system status bar in immersive transient mode during active Focus to add shade pull-down friction.
    LaunchedEffect(isFocusActive, resumeTick, hostView) {
        val window = (context as? Activity)?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, hostView)
        if (isFocusActive) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.show(WindowInsetsCompat.Type.statusBars())
        }
    }
    DisposableEffect(hostView) {
        onDispose {
            val window = (context as? Activity)?.window ?: return@onDispose
            WindowCompat.getInsetsController(window, hostView)
                .show(WindowInsetsCompat.Type.statusBars())
        }
    }

    // Refresh permissions, notifications, sound, and usage on entry/resume or destination switch.
    LaunchedEffect(resumeTick, currentDestination, apps.size) {
        soundController.refresh(clearMessage = false)
        hasNotificationAccess = ShelfNotificationTracker.isPermissionGranted(context)
        ShelfNotificationTracker.refreshSnapshotIfConnected(context)
        if (currentDestination == MinimalDestination.FOCUS) {
            val hasOtherProfiles = apps.any { it.userSerial != 0L }
            usageState = usageStatsRepository.loadTodayUsage(hasOtherProfiles)
        }
    }

    // While Focus is active (or finishing), Back never navigates back to screens 1-3 or exits Focus.
    BackHandler(enabled = true) {
        if (keepFocusLock) {
            if (focusNotificationsRevealed) {
                focusNotificationsRevealed = false
            }
        } else if (currentDestination != MinimalDestination.CLOCK_SOUND) {
            onSelectScreen(MinimalDestination.CLOCK_SOUND)
        }
    }

    val bottomDockPadding = 92.dp
    val reducedMotion = MinimalTokens.reducedMotion

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(p.background)
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
    ) {
        AnimatedContent(
            targetState = currentDestination,
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    fadeIn(tween(150)) togetherWith fadeOut(tween(120))
                }
            },
            label = "minimalDestinationContent",
            modifier = Modifier.fillMaxSize()
        ) { dest ->
            when (dest) {
                MinimalDestination.CLOCK_SOUND -> MinimalClockSoundScreen(
                    selectedStream = minimal.volumeStream,
                    soundSnapshot = soundSnapshot,
                    bottomContentPadding = bottomDockPadding,
                    onSelectStream = onSelectVolumeStream,
                    onSetStreamVolume = { stream, level ->
                        soundController.setStreamVolume(stream, level)
                    },
                    onAdjustStreamBy = { stream, delta ->
                        soundController.adjustStreamBy(stream, delta)
                    },
                    onSelectRingerMode = { mode ->
                        soundController.setRingerMode(mode)
                    },
                    onOpenPolicyAccess = {
                        soundController.openPolicyAccessSettings()
                    },
                    onOpenSystemClock = {
                        if (!MinimalSystemActions.openSystemClock(context)) {
                            scope.launch { snackbarHostState.showSnackbar("No Clock app available") }
                        }
                    },
                    onOpenCalendarDate = { date ->
                        val epochMs = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        if (!MinimalSystemActions.openSystemCalendar(context, epochMs)) {
                            scope.launch { snackbarHostState.showSnackbar("No Calendar app available") }
                        }
                    }
                )

                MinimalDestination.ESSENTIALS -> MinimalEssentialsScreen(
                    minimalPrefs = minimal,
                    apps = apps,
                    appsByKey = appsByKey,
                    overrides = overrides,
                    appsRepository = appsRepository,
                    isTorchOn = isTorchOn,
                    torchAvailable = torchController.isAvailable,
                    scratchpadText = scribbleNotes[SHELF_NOTE_PLACEMENT_ID]?.content.orEmpty(),
                    scratchpadUpdatedAtMs = scribbleNotes[SHELF_NOTE_PLACEMENT_ID]?.updatedAtEpochMs ?: 0L,
                    bottomContentPadding = bottomDockPadding,
                    onSetEssentialsCapacity = onSetEssentialsCapacity,
                    onSetEssentialSlot = onSetEssentialSlot,
                    onUpdateStopwatch = onUpdateStopwatch,
                    onToggleTorch = {
                        if (!torchController.toggle()) {
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (torchController.isAvailable) "Flashlight is busy"
                                    else "No flashlight available on this device"
                                )
                            }
                        }
                    },
                    onOpenSettings = {
                        if (!MinimalSystemActions.openAndroidSettings(context)) {
                            scope.launch { snackbarHostState.showSnackbar("Could not open system Settings") }
                        }
                    },
                    onLaunchCalculator = {
                        MinimalSystemActions.openCalculator(
                            context = context,
                            preferredAppKey = minimal.calculatorAppKey,
                            apps = apps,
                            appsRepository = appsRepository,
                            onLaunchApp = onLaunchApp
                        )
                    },
                    onSetCalculatorApp = onSetCalculatorApp,
                    onLockScreen = {
                        if (!LauncherSystemActions.lockScreen(context)) {
                            scope.launch {
                                val result = snackbarHostState.showSnackbar(
                                    message = "Enable Device Admin to lock the screen",
                                    actionLabel = "Enable",
                                    withDismissAction = true
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    onRequestDeviceAdmin()
                                }
                            }
                        }
                    },
                    onSaveScratchpad = { updatedText ->
                        scope.launch {
                            workspaceRepository.saveScribbleNote(SHELF_NOTE_PLACEMENT_ID, updatedText)
                        }
                    },
                    onUpdateChecklist = onUpdateChecklist,
                    onLaunchApp = onLaunchApp,
                    onOpenAppInfo = { app -> appsRepository.openAppInfo(app) }
                )

                MinimalDestination.APPS -> MinimalAppsScreen(
                    apps = apps,
                    overrides = overrides,
                    appsRepository = appsRepository,
                    notifications = activeNotifications,
                    hasNotificationAccess = hasNotificationAccess,
                    listenerConnected = listenerConnected,
                    bottomContentPadding = bottomDockPadding,
                    onRequestNotificationAccess = {
                        MinimalSystemActions.openNotificationAccessSettings(context)
                    },
                    onOpenNotification = onOpenNotification,
                    onRequestDefaultHome = onRequestDefaultHome,
                    onLaunchApp = onLaunchApp,
                    onLongPressApp = { app -> selectedActionApp = app }
                )

                MinimalDestination.FOCUS -> MinimalFocusScreen(
                    appearance = minimal.appearance,
                    usageState = usageState,
                    focusState = minimal.focus,
                    focusRemainingMs = focusRemainingMs,
                    focusCompletionSummary = focusCompletionSummary,
                    notificationsRevealed = focusNotificationsRevealed,
                    notifications = activeNotifications,
                    hasNotificationAccess = hasNotificationAccess,
                    listenerConnected = listenerConnected,
                    bottomContentPadding = bottomDockPadding,
                    onSelectAppearance = onSelectAppearance,
                    onRefreshUsage = {
                        scope.launch {
                            val hasOtherProfiles = apps.any { it.userSerial != 0L }
                            usageState = usageStatsRepository.loadTodayUsage(hasOtherProfiles)
                        }
                    },
                    onRequestUsageAccess = {
                        usageStatsRepository.openUsageAccessSettings()
                    },
                    onStartFocus = { minutes ->
                        val next = FocusSessionState.start(
                            durationMinutes = minutes,
                            nowElapsedRealtimeMs = SystemClock.elapsedRealtime(),
                            nowWallClockMs = System.currentTimeMillis(),
                            currentBootCount = bootCount
                        )
                        focusCompletionSummary = null
                        focusRemainingMs = next.durationMs
                        focusNotificationsRevealed = false
                        onUpdateFocus(next)
                    },
                    onEndFocus = {
                        val active = minimal.focus
                        val remaining = focusRemainingMs.coerceAtLeast(0L)
                        val elapsedSec = ((active.durationMs - remaining) / 1000L).toInt().coerceAtLeast(0)
                        val plannedMin = (active.durationMs / 60_000L).toInt().coerceAtLeast(1)
                        focusNotificationsRevealed = false
                        focusRemainingMs = 0L
                        focusCompletionSummary = FocusCompletionSummary(
                            plannedMinutes = plannedMin,
                            focusedSeconds = elapsedSec,
                            finishedFullSession = remaining <= 1000L
                        )
                        onUpdateFocus(FocusSessionState())
                    },
                    onRevealNotifications = { focusNotificationsRevealed = true },
                    onConcealNotifications = { focusNotificationsRevealed = false },
                    onRequestNotificationAccess = {
                        MinimalSystemActions.openNotificationAccessSettings(context)
                    },
                    onOpenNotification = onOpenNotification,
                    onReturnToRegularLauncher = {
                        focusCompletionSummary = null
                        focusNotificationsRevealed = false
                        onReturnToRegularLauncher()
                    },
                    hasAppLockPin = preferences.hasAppLockPin,
                    appTimeLimits = minimal.appTimeLimits,
                    apps = apps,
                    appsByKey = appsByKey,
                    overrides = overrides,
                    appsRepository = appsRepository,
                    isAppUnlockedWithBypass = { pkg ->
                        bypassRevision >= 0 && appLockManager.hasActiveBypass(pkg)
                    },
                    onUpsertAppLimit = onUpsertAppLimit,
                    onRemoveAppLimit = onRemoveAppLimit,
                    onRevokeAppBypass = { pkg -> appLockManager.revokeBypass(pkg) },
                    onVerifyPin = onVerifyAppLockPin,
                    activeAutoRuleName = preferences.autoMinimalEnteredRuleId?.let { enteredId ->
                        preferences.autoMinimalRules.firstOrNull { it.id == enteredId }?.name
                    }
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 86.dp)
        )

        // Compact pill dock (or non-tappable 'Focusing' status pill during Focus / 2s completion, per MM-01 / MM-06)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 14.dp)
        ) {
            if (keepFocusLock) {
                FocusingStatusPill(
                    remainingMs = focusRemainingMs,
                    completed = focusCompletionSummary != null
                )
            } else {
                MinimalBottomDock(
                    activeDestination = currentDestination,
                    onSelect = { dest ->
                        haptics.tap()
                        onSelectScreen(dest)
                    }
                )
            }
        }
    }

    selectedActionApp?.let { target ->
        val override = overrides[target.appKey]
        AppActionSheet(
            app = target,
            placement = null,
            categories = categories,
            folders = foldersMap.values.toList(),
            override = override,
            appsRepository = appsRepository,
            onDismiss = { selectedActionApp = null },
            onLaunchShortcut = onLaunchAppShortcut,
            onAssignCategory = { categoryId ->
                scope.launch { workspaceRepository.assignAppCategory(target.appKey, categoryId) }
            },
            onCustomizeAppearance = { pack, drawable, label ->
                scope.launch {
                    workspaceRepository.setAppCustomPresentation(
                        appKey = target.appKey,
                        customIconPack = pack,
                        customIconDrawable = drawable,
                        customLabel = label
                    )
                }
            },
            onToggleHidden = {
                scope.launch {
                    workspaceRepository.setAppHidden(
                        appKey = target.appKey,
                        hidden = override?.isHidden != true
                    )
                }
            },
            onOpenAppInfo = { appsRepository.openAppInfo(target) },
            onUninstall = { appsRepository.requestUninstall(target) }
        )
    }
}

@Composable
private fun MinimalBottomDock(
    activeDestination: MinimalDestination,
    onSelect: (MinimalDestination) -> Unit
) {
    val p = MinimalTokens.palette
    val items = listOf(
        MinimalDestination.CLOCK_SOUND to Icons.Outlined.Schedule,
        MinimalDestination.ESSENTIALS to Icons.Outlined.GridView,
        MinimalDestination.APPS to Icons.AutoMirrored.Outlined.FormatListBulleted,
        MinimalDestination.FOCUS to Icons.Outlined.CenterFocusStrong
    )

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = p.surface,
        border = BorderStroke(1.dp, p.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { (destination, icon) ->
                val isSelected = destination == activeDestination
                val interaction = remember { MutableInteractionSource() }
                val bg by animateColorAsState(
                    targetValue = if (isSelected) p.surfaceSelected else Color.Transparent,
                    animationSpec = tween(if (MinimalTokens.reducedMotion) 0 else 150),
                    label = "minDockTabBg"
                )
                val tint = if (isSelected) p.onSurfaceSelected else p.inkMuted

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = bg,
                    modifier = Modifier
                        .size(width = 58.dp, height = 48.dp)
                        .minimalPressScale(interaction, pressedScale = 0.92f)
                        .clip(RoundedCornerShape(999.dp))
                        .semantics {
                            role = Role.Tab
                            selected = isSelected
                            contentDescription = destination.label
                        }
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = { onSelect(destination) }
                        )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusingStatusPill(
    remainingMs: Long,
    completed: Boolean = false
) {
    val p = MinimalTokens.palette
    val formatted = MinimalCalendarHelper.formatCountdown(remainingMs)
    val label = if (completed) "Focus Complete" else "Focusing · $formatted"
    val description = if (completed) "Focus session completed" else "Focusing mode active, $formatted remaining"
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = p.surface,
        border = BorderStroke(1.dp, p.border),
        modifier = Modifier
            .height(48.dp)
            .semantics {
                contentDescription = description
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp),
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
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = p.ink,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
