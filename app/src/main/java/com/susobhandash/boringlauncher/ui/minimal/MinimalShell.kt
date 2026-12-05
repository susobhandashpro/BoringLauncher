package com.susobhandash.boringlauncher.ui.minimal

import android.app.Activity
import android.os.SystemClock
import android.view.WindowManager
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
import com.susobhandash.boringlauncher.core.model.FocusSessionState
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.core.model.MinimalAppearance
import com.susobhandash.boringlauncher.core.model.MinimalCalendarHelper
import com.susobhandash.boringlauncher.core.model.MinimalDestination
import com.susobhandash.boringlauncher.core.model.MinimalRingerMode
import com.susobhandash.boringlauncher.core.model.StopwatchState
import com.susobhandash.boringlauncher.core.model.VolumeStreamTarget
import com.susobhandash.boringlauncher.data.apps.InstalledAppsRepository
import com.susobhandash.boringlauncher.data.notifications.ShelfNotificationTracker
import com.susobhandash.boringlauncher.data.preferences.LauncherPreferences
import com.susobhandash.boringlauncher.data.usage.UsageStatsRepository
import com.susobhandash.boringlauncher.data.usage.UsageSummaryState
import com.susobhandash.boringlauncher.data.workspace.LauncherWorkspaceRepository
import com.susobhandash.boringlauncher.system.MinimalSoundController
import com.susobhandash.boringlauncher.system.MinimalSystemActions
import com.susobhandash.boringlauncher.system.TorchController
import com.susobhandash.boringlauncher.ui.components.AppActionSheet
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
    resumeTick: Int,
    onSelectAppearance: (MinimalAppearance) -> Unit,
    onSelectScreen: (MinimalDestination) -> Unit,
    onSetEssentialsCapacity: (Int) -> Unit,
    onSetEssentialSlot: (Int, String?) -> Unit,
    onSetCalculatorApp: (String?) -> Unit,
    onSelectVolumeStream: (VolumeStreamTarget) -> Unit,
    onUpdateStopwatch: (StopwatchState) -> Unit,
    onUpdateFocus: (FocusSessionState) -> Unit,
    onReturnToRegularLauncher: () -> Unit,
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
    val isTorchOn by torchController.isTorchOn.collectAsStateWithLifecycle()
    val soundSnapshot by soundController.snapshot.collectAsStateWithLifecycle()
    val activeNotifications by ShelfNotificationTracker.activeNotifications.collectAsStateWithLifecycle()
    val listenerConnected by ShelfNotificationTracker.listenerConnected.collectAsStateWithLifecycle()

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

    // Focus monotonic + reboot-aware timer ticker & expiry handler.
    var focusRemainingMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(minimal.focus, bootCount, resumeTick) {
        val reconciled = minimal.focus.reconcile(
            nowElapsedRealtimeMs = SystemClock.elapsedRealtime(),
            nowWallClockMs = System.currentTimeMillis(),
            currentBootCount = bootCount
        )
        if (reconciled != minimal.focus) {
            onUpdateFocus(reconciled)
        }
        if (!reconciled.isActive) {
            focusRemainingMs = 0L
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
                onUpdateFocus(FocusSessionState())
                break
            }
            delay(500L)
        }
    }

    val isFocusActive = minimal.focus.isActive && focusRemainingMs > 0L
    val currentDestination = if (isFocusActive) MinimalDestination.FOCUS else minimal.activeScreen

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

    // While Focus is active, Back never navigates back to screens 1-3 or exits Focus.
    BackHandler(enabled = true) {
        if (isFocusActive) {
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
                            appsRepository = appsRepository
                        )
                    },
                    onSetCalculatorApp = onSetCalculatorApp,
                    onLaunchApp = { app ->
                        if (!appsRepository.launchApp(app)) {
                            scope.launch { snackbarHostState.showSnackbar("Could not open ${app.label}") }
                        }
                    },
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
                    onOpenNotification = { item ->
                        if (!ShelfNotificationTracker.launchNotification(item)) {
                            scope.launch {
                                snackbarHostState.showSnackbar("Notification action expired or unavailable")
                            }
                        }
                    },
                    onRequestDefaultHome = onRequestDefaultHome,
                    onLaunchApp = { app ->
                        if (!appsRepository.launchApp(app)) {
                            scope.launch { snackbarHostState.showSnackbar("Could not open ${app.label}") }
                        }
                    },
                    onLongPressApp = { app -> selectedActionApp = app }
                )

                MinimalDestination.FOCUS -> MinimalFocusScreen(
                    appearance = minimal.appearance,
                    usageState = usageState,
                    focusState = minimal.focus,
                    focusRemainingMs = focusRemainingMs,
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
                        focusRemainingMs = next.durationMs
                        focusNotificationsRevealed = false
                        onUpdateFocus(next)
                    },
                    onEndFocus = {
                        focusNotificationsRevealed = false
                        focusRemainingMs = 0L
                        onUpdateFocus(FocusSessionState())
                    },
                    onRevealNotifications = { focusNotificationsRevealed = true },
                    onConcealNotifications = { focusNotificationsRevealed = false },
                    onRequestNotificationAccess = {
                        MinimalSystemActions.openNotificationAccessSettings(context)
                    },
                    onOpenNotification = { item ->
                        if (!ShelfNotificationTracker.launchNotification(item)) {
                            scope.launch {
                                snackbarHostState.showSnackbar("Notification action expired or unavailable")
                            }
                        }
                    },
                    onReturnToRegularLauncher = {
                        focusNotificationsRevealed = false
                        onReturnToRegularLauncher()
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

        // Compact pill dock (or non-tappable 'Focusing' status pill during Focus, per MM-01 / MM-06)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 14.dp)
        ) {
            if (isFocusActive) {
                FocusingStatusPill(remainingMs = focusRemainingMs)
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
            onLaunchShortcut = { shortcut ->
                appsRepository.launchShortcut(shortcut)
            },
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
private fun FocusingStatusPill(remainingMs: Long) {
    val p = MinimalTokens.palette
    val formatted = MinimalCalendarHelper.formatCountdown(remainingMs)
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = p.surface,
        border = BorderStroke(1.dp, p.border),
        modifier = Modifier
            .height(48.dp)
            .semantics {
                contentDescription = "Focusing mode active, $formatted remaining"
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
                text = "Focusing · $formatted",
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = p.ink,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
