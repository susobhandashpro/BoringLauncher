package com.susobhandash.boringlauncher

import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.susobhandash.boringlauncher.core.model.DeviceFormFactor
import com.susobhandash.boringlauncher.core.model.DrawerViewMode
import com.susobhandash.boringlauncher.core.model.FontFamilyPreset
import com.susobhandash.boringlauncher.core.model.GridSpec
import com.susobhandash.boringlauncher.core.model.LauncherMode
import com.susobhandash.boringlauncher.core.model.SmartAutoRuleEvaluator
import com.susobhandash.boringlauncher.data.notifications.ShelfNotificationTracker
import com.susobhandash.boringlauncher.data.preferences.CustomFontStorage
import com.susobhandash.boringlauncher.data.preferences.LauncherPreferences
import com.susobhandash.boringlauncher.data.widgets.WidgetProviderEntry
import com.susobhandash.boringlauncher.system.AppLockMonitorService
import com.susobhandash.boringlauncher.system.LauncherSystemActions
import com.susobhandash.boringlauncher.ui.home.HomeShellScreen
import com.susobhandash.boringlauncher.ui.minimal.MinimalShell
import com.susobhandash.boringlauncher.ui.minimal.MinimalTheme
import com.susobhandash.boringlauncher.ui.theme.BoringTheme
import java.text.SimpleDateFormat
import java.time.LocalDateTime
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class PendingWidgetRequest(
    val appWidgetId: Int,
    val entry: WidgetProviderEntry,
    val formFactor: DeviceFormFactor,
    val grid: GridSpec,
    val preferredPage: Int,
    val targetShelf: Boolean = false,
    val targetStackPlacementId: Long? = null
)

/**
 * Primary launcher home activity hosting BoringLauncher's adaptive phone/tablet shell.
 */
class MainActivity : ComponentActivity() {

    private val settingsEntryRequested = mutableStateOf(false)
    private val resumeCheckTrigger = mutableIntStateOf(0)
    private var pendingWidgetBind: PendingWidgetRequest? = null
    private var pendingWidgetConfigure: PendingWidgetRequest? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        settingsEntryRequested.value = intent?.component?.className?.endsWith(".LauncherSettings") == true

        val app = application as BoringApplication
        val preferencesRepository = app.preferencesRepository
        val appsRepository = app.installedAppsRepository
        val workspaceRepository = app.workspaceRepository
        val widgetHost = app.widgetHost
        val torchController = app.torchController
        val wallpaperEngine = app.wallpaperEngine
        val usageStatsRepository = app.usageStatsRepository
        val minimalSoundController = app.minimalSoundController
        val mediaPlaybackController = app.mediaPlaybackController
        val backupManager = app.backupManager
        val roleManager = getSystemService(RoleManager::class.java)
        val batteryManager = getSystemService(BatteryManager::class.java)

        handleApplyThemeIntent(intent)
        requestHighRefreshRate()

        setContent {
            val preferences by preferencesRepository.preferences.collectAsStateWithLifecycle(
                initialValue = LauncherPreferences()
            )
            val frostedWallpaper by wallpaperEngine.frostedSnapshot.collectAsStateWithLifecycle()
            val frostedBackdrop = frostedWallpaper.backdrop
            val wallpaperAmbientColors = frostedWallpaper.ambientColors
            val scope = rememberCoroutineScope()

            LaunchedEffect(
                preferences.wallpaperEngineEnabled,
                preferences.wallpaperSourceMode,
                preferences.wallpaperFolderUri,
                preferences.wallpaperMuzeiAuthority,
                preferences.wallpaperScheduleMode,
                preferences.wallpaperIntervalHours
            ) {
                wallpaperEngine.syncSchedule(preferences)
            }

            var customFontFamily by remember {
                mutableStateOf(CustomFontStorage.loadCustomFontFamily(this@MainActivity))
            }

            var isDefaultHome by remember {
                mutableStateOf(roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true)
            }
            var isDeviceAdminActive by remember {
                mutableStateOf(LauncherSystemActions.isDeviceAdminActive(this@MainActivity))
            }
            var isAccessibilityEnabled by remember {
                mutableStateOf(LauncherSystemActions.isAccessibilityEnabled(this@MainActivity))
            }
            var hasWriteSecureSettings by remember {
                mutableStateOf(LauncherSystemActions.hasWriteSecureSettings(this@MainActivity))
            }
            var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

            val exportBackupLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/json")
            ) { uri ->
                if (uri != null) {
                    scope.launch {
                        backupManager.exportToUri(uri).onSuccess { report ->
                            Toast.makeText(
                                this@MainActivity,
                                "Backup exported (${report.placementCount} items, ${report.categoryCount} categories)",
                                Toast.LENGTH_LONG
                            ).show()
                        }.onFailure { err ->
                            Toast.makeText(
                                this@MainActivity,
                                err.message ?: "Failed to export backup",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            }

            val importBackupLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    pendingRestoreUri = uri
                }
            }

            fun launchExportBackup() {
                val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                exportBackupLauncher.launch("boring-launcher-backup-$stamp.json")
            }

            fun launchImportBackup() {
                importBackupLauncher.launch(
                    arrayOf("application/json", "text/plain", "application/octet-stream")
                )
            }

            fun confirmRestoreBackup(uri: Uri) {
                pendingRestoreUri = null
                scope.launch {
                    backupManager.importFromUri(uri).onSuccess { report ->
                        customFontFamily = withContext(Dispatchers.IO) {
                            CustomFontStorage.loadCustomFontFamily(this@MainActivity)
                        }
                        appsRepository.refreshApps()
                        val notes = buildList {
                            add("${report.placementCount} items")
                            add("${report.categoryCount} categories")
                            if (report.skippedAppWidgets > 0) {
                                add("${report.skippedAppWidgets} widgets skipped")
                            }
                            if (report.skippedMissingApps > 0) {
                                add("${report.skippedMissingApps} uninstalled apps skipped")
                            }
                        }.joinToString(" · ")
                        Toast.makeText(
                            this@MainActivity,
                            "Backup restored ($notes)",
                            Toast.LENGTH_LONG
                        ).show()
                    }.onFailure { err ->
                        Toast.makeText(
                            this@MainActivity,
                            err.message ?: "Invalid or incompatible backup file",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }

            val triggerValue = resumeCheckTrigger.intValue
            LaunchedEffect(triggerValue) {
                LauncherSystemActions.resumeAccessibilityIfPaused(this@MainActivity)
                isDefaultHome = roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true
                isDeviceAdminActive = LauncherSystemActions.isDeviceAdminActive(this@MainActivity)
                isAccessibilityEnabled = LauncherSystemActions.isAccessibilityEnabled(this@MainActivity)
                hasWriteSecureSettings = LauncherSystemActions.hasWriteSecureSettings(this@MainActivity)
                com.susobhandash.boringlauncher.system.CameraPillTileService.requestTileSync(this@MainActivity)
                mediaPlaybackController.refresh()
                com.susobhandash.utilities.capsule.CapsuleRuntime.start(this@MainActivity)
                scope.launch(Dispatchers.IO) { com.susobhandash.utilities.usage.UsageHistory(applicationContext).collect() }
                ShelfNotificationTracker.refreshSnapshotIfConnected(this@MainActivity)
                appsRepository.refreshApps()
                wallpaperEngine.syncExternalWallpaperIfChanged()
            }

            LaunchedEffect(
                preferences.hasAppLockPin,
                preferences.minimal.appTimeLimits,
                triggerValue
            ) {
                AppLockMonitorService.syncMonitoringState(
                    context = this@MainActivity,
                    preferences = preferences,
                    hasUsageAccess = usageStatsRepository.hasUsageAccess(),
                    canStartForegroundService = lifecycle.currentState.isAtLeast(
                        androidx.lifecycle.Lifecycle.State.STARTED
                    )
                )
            }

            DisposableEffect(mediaPlaybackController) {
                mediaPlaybackController.startObserving()
                onDispose { mediaPlaybackController.stopObserving() }
            }

            // Smart Auto-Rules local observer (time tick + charging state, zero location permissions).
            var isDeviceCharging by remember {
                mutableStateOf(batteryManager?.isCharging == true)
            }
            var chargingSessionId by remember {
                mutableLongStateOf(if (batteryManager?.isCharging == true) 1L else 0L)
            }
            var autoRuleTick by remember { mutableIntStateOf(0) }

            DisposableEffect(Unit) {
                val filter = IntentFilter().apply {
                    addAction(Intent.ACTION_POWER_CONNECTED)
                    addAction(Intent.ACTION_POWER_DISCONNECTED)
                    addAction(Intent.ACTION_TIME_TICK)
                }
                val receiver = object : BroadcastReceiver() {
                    override fun onReceive(ctx: Context?, intent: Intent?) {
                        when (intent?.action) {
                            Intent.ACTION_POWER_CONNECTED -> {
                                isDeviceCharging = true
                                chargingSessionId += 1L
                                autoRuleTick += 1
                            }
                            Intent.ACTION_POWER_DISCONNECTED -> {
                                isDeviceCharging = false
                                autoRuleTick += 1
                            }
                            Intent.ACTION_TIME_TICK -> {
                                isDeviceCharging = batteryManager?.isCharging == true
                                autoRuleTick += 1
                            }
                        }
                    }
                }
                ContextCompat.registerReceiver(
                    this@MainActivity,
                    receiver,
                    filter,
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
                onDispose {
                    runCatching { unregisterReceiver(receiver) }
                }
            }

            LaunchedEffect(preferences.autoMinimalRulesEnabled) {
                if (!preferences.autoMinimalRulesEnabled) return@LaunchedEffect
                while (true) {
                    delay(30_000L)
                    isDeviceCharging = batteryManager?.isCharging == true
                    autoRuleTick += 1
                }
            }

            val currentAutoRuleMatch = remember(
                autoRuleTick,
                triggerValue,
                isDeviceCharging,
                chargingSessionId,
                preferences.autoMinimalRulesEnabled,
                preferences.autoMinimalRules
            ) {
                if (!preferences.autoMinimalRulesEnabled) {
                    null
                } else {
                    SmartAutoRuleEvaluator.findActiveMatch(
                        rules = preferences.autoMinimalRules,
                        now = LocalDateTime.now(),
                        isCharging = isDeviceCharging,
                        chargingSessionId = chargingSessionId
                    )
                }
            }

            LaunchedEffect(
                currentAutoRuleMatch,
                preferences.launcherMode,
                preferences.autoMinimalRulesEnabled,
                preferences.autoMinimalEnteredRuleId,
                preferences.autoMinimalPausedSignature,
                preferences.minimal.focus.isActive
            ) {
                if (!preferences.autoMinimalRulesEnabled) return@LaunchedEffect
                val match = currentAutoRuleMatch
                if (match != null) {
                    if (preferences.launcherMode == LauncherMode.REGULAR &&
                        preferences.autoMinimalPausedSignature != match.windowSignature
                    ) {
                        preferencesRepository.applyAutoMinimalRuleEnter(match.rule.id)
                    }
                } else {
                    if (preferences.autoMinimalPausedSignature != null) {
                        preferencesRepository.clearAutoMinimalPausedSignature()
                    }
                    val enteredId = preferences.autoMinimalEnteredRuleId
                    if (preferences.launcherMode == LauncherMode.MINIMAL &&
                        enteredId != null &&
                        !preferences.minimal.focus.isActive
                    ) {
                        val rule = preferences.autoMinimalRules.firstOrNull { it.id == enteredId }
                        if (rule == null || rule.exitOnEnd) {
                            preferencesRepository.applyAutoMinimalRuleExit()
                        }
                    }
                }
            }

            val roleRequestLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) {
                isDefaultHome = roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true
            }

            val deviceAdminLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) {
                isDeviceAdminActive = LauncherSystemActions.isDeviceAdminActive(this@MainActivity)
            }

            val bindWidgetLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { result ->
                val pending = pendingWidgetBind
                pendingWidgetBind = null
                if (pending != null) {
                    if (result.resultCode == RESULT_OK) {
                        proceedAfterWidgetBind(pending)
                    } else {
                        widgetHost.deleteAppWidgetId(pending.appWidgetId)
                    }
                }
            }

            val fontPickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            CustomFontStorage.importFontFromUri(this@MainActivity, uri)
                        }
                        result.onSuccess { displayName ->
                            customFontFamily = withContext(Dispatchers.IO) {
                                CustomFontStorage.loadCustomFontFamily(this@MainActivity)
                            }
                            preferencesRepository.setFontPreset(
                                preset = FontFamilyPreset.CUSTOM,
                                customFontName = displayName
                            )
                        }.onFailure {
                            Toast.makeText(
                                this@MainActivity,
                                "Please select a valid .ttf or .otf font file",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }

            val wallpaperFolderLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocumentTree()
            ) { treeUri ->
                if (treeUri != null) {
                    runCatching {
                        contentResolver.takePersistableUriPermission(
                            treeUri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                    scope.launch {
                        val folderName = withContext(Dispatchers.IO) {
                            wallpaperEngine.resolveFolderDisplayName(treeUri)
                        }
                        preferencesRepository.setWallpaperFolder(treeUri.toString(), folderName)
                        preferencesRepository.setWallpaperEngineEnabled(true)
                        val outcome = wallpaperEngine.applyNextWallpaper(forceAdvance = true)
                        outcome.onSuccess { msg ->
                            Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            Toast.makeText(
                                this@MainActivity,
                                err.message ?: "Could not apply wallpaper",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }

            val layoutProfileStore = (application as BoringApplication).layoutProfileStore
            val savedProfiles by layoutProfileStore.profiles.collectAsStateWithLifecycle()
            LaunchedEffect(layoutProfileStore) {
                layoutProfileStore.loadIfNeeded()
            }

            val lockManager = (application as BoringApplication).appLockManager
            var pendingPinPrompt by remember { mutableStateOf<PendingPinPrompt?>(null) }

            suspend fun executePendingUnlockAction(action: PendingPinAction) {
                val targetPkg = when (action) {
                    is PendingPinAction.LaunchApp -> action.app.packageName
                    is PendingPinAction.LaunchPinnedShortcut -> action.packageName
                    is PendingPinAction.LaunchAppShortcut -> action.shortcut.packageName
                    is PendingPinAction.LaunchNotification -> action.item.packageName
                }
                val shouldPause = com.susobhandash.boringlauncher.core.model.ScreenLockPlanner
                    .shouldAutoPauseForProtectedApp(
                        packageName = targetPkg,
                        autoPauseEnabled = preferences.accessibilityAutoPauseEnabled,
                        autoPausePackages = preferences.accessibilityAutoPausePackages,
                        hasWriteSecureSettings = LauncherSystemActions.hasWriteSecureSettings(this@MainActivity),
                        isAccessibilityActive = LauncherSystemActions.isAccessibilityEnabled(this@MainActivity),
                        isPillEnabled = com.susobhandash.utilities.capsule.CapsuleRuntime.enabled(this@MainActivity)
                    )
                if (shouldPause && LauncherSystemActions.pauseAccessibilityForProtectedApp(this@MainActivity)) {
                    isAccessibilityEnabled = false
                    var waitedMs = 0L
                    while (waitedMs < 500L && LauncherSystemActions.isAccessibilityEnabled(this@MainActivity)) {
                        kotlinx.coroutines.delay(30L)
                        waitedMs += 30L
                    }
                    if (waitedMs < 120L) {
                        kotlinx.coroutines.delay(120L - waitedMs)
                    }
                }
                when (action) {
                    is PendingPinAction.LaunchApp -> {
                        if (appsRepository.launchApp(action.app)) {
                            com.susobhandash.utilities.buddy.BuddyRuntime.notifyAppLaunched()
                        } else {
                            Toast.makeText(this@MainActivity, "Could not open ${action.app.label}", Toast.LENGTH_SHORT).show()
                        }
                    }
                    is PendingPinAction.LaunchPinnedShortcut -> {
                        if (appsRepository.launchPinnedShortcut(action.packageName, action.shortcutId, action.userSerial)) {
                            com.susobhandash.utilities.buddy.BuddyRuntime.notifyAppLaunched()
                        } else {
                            Toast.makeText(this@MainActivity, "Shortcut unavailable", Toast.LENGTH_SHORT).show()
                        }
                    }
                    is PendingPinAction.LaunchAppShortcut -> {
                        if (appsRepository.launchShortcut(action.shortcut)) {
                            com.susobhandash.utilities.buddy.BuddyRuntime.notifyAppLaunched()
                        } else {
                            Toast.makeText(this@MainActivity, "Shortcut unavailable", Toast.LENGTH_SHORT).show()
                        }
                    }
                    is PendingPinAction.LaunchNotification -> {
                        if (!com.susobhandash.boringlauncher.data.notifications.ShelfNotificationTracker.launchNotification(action.item)) {
                            Toast.makeText(this@MainActivity, "Notification action expired or unavailable", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }

            fun requestGatedLaunch(packageName: String, label: String, action: PendingPinAction) {
                scope.launch {
                    when (val status = lockManager.checkPackageLockState(packageName)) {
                        is com.susobhandash.boringlauncher.data.usage.AppLockStatus.Locked -> {
                            pendingPinPrompt = PendingPinPrompt(
                                packageName = packageName,
                                appLabel = label,
                                usedMs = status.usedMs,
                                limitMs = status.limitMs,
                                action = action
                            )
                        }
                        else -> executePendingUnlockAction(action)
                    }
                }
            }

            if (preferences.launcherMode == LauncherMode.MINIMAL && !settingsEntryRequested.value) {
                MinimalTheme(
                    appearance = preferences.minimal.appearance,
                    reducedEffects = preferences.reducedEffects,
                    fontPreset = preferences.fontPreset,
                    customFontFamily = customFontFamily,
                    fontScale = preferences.fontScale
                ) {
                    MinimalShell(
                        preferences = preferences,
                        appsRepository = appsRepository,
                        workspaceRepository = workspaceRepository,
                        torchController = torchController,
                        usageStatsRepository = usageStatsRepository,
                        soundController = minimalSoundController,
                        appLockManager = lockManager,
                        resumeTick = triggerValue,
                        onSelectAppearance = { appMode ->
                            scope.launch { preferencesRepository.setMinimalAppearance(appMode) }
                        },
                        onSelectScreen = { dest ->
                            scope.launch { preferencesRepository.setMinimalActiveScreen(dest) }
                        },
                        onSetEssentialsCapacity = { cap ->
                            scope.launch { preferencesRepository.setMinimalEssentialsCapacity(cap) }
                        },
                        onSetEssentialSlot = { idx, appKey ->
                            scope.launch { preferencesRepository.setMinimalEssentialSlot(idx, appKey) }
                        },
                        onSetCalculatorApp = { appKey ->
                            scope.launch { preferencesRepository.setMinimalCalculatorAppKey(appKey) }
                        },
                        onSelectVolumeStream = { stream ->
                            scope.launch { preferencesRepository.setMinimalVolumeStream(stream) }
                        },
                        onUpdateStopwatch = { sw ->
                            scope.launch { preferencesRepository.setMinimalStopwatch(sw) }
                        },
                        onUpdateFocus = { focus ->
                            scope.launch { preferencesRepository.setMinimalFocus(focus) }
                        },
                        onUpdateChecklist = { items ->
                            scope.launch { preferencesRepository.setMinimalDailyChecklist(items) }
                        },
                        onUpsertAppLimit = { pkg, mins ->
                            scope.launch { preferencesRepository.upsertMinimalAppTimeLimit(pkg, mins) }
                        },
                        onRemoveAppLimit = { pkg ->
                            scope.launch {
                                preferencesRepository.removeMinimalAppTimeLimit(pkg)
                                lockManager.revokeBypass(pkg)
                            }
                        },
                        onVerifyAppLockPin = { pin -> lockManager.verifyPin(pin) },
                        onLaunchApp = { appItem ->
                            requestGatedLaunch(appItem.packageName, appItem.label, PendingPinAction.LaunchApp(appItem))
                        },
                        onLaunchAppShortcut = { shortcut ->
                            requestGatedLaunch(shortcut.packageName, shortcut.shortLabel, PendingPinAction.LaunchAppShortcut(shortcut))
                        },
                        onOpenNotification = { item ->
                            requestGatedLaunch(item.packageName, item.appName, PendingPinAction.LaunchNotification(item))
                        },
                        onReturnToRegularLauncher = {
                            scope.launch {
                                preferencesRepository.exitMinimalToRegular(
                                    pausedRuleSignature = currentAutoRuleMatch?.windowSignature
                                )
                            }
                        },
                        onRequestDeviceAdmin = {
                            val started = runCatching {
                                deviceAdminLauncher.launch(
                                    LauncherSystemActions.createAddDeviceAdminIntent(this@MainActivity)
                                )
                                true
                            }.getOrDefault(false)
                            if (!started) {
                                LauncherSystemActions.openDeviceAdminSettings(this@MainActivity)
                            }
                        },
                        onRequestDefaultHome = {
                            if (roleManager != null &&
                                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
                            ) {
                                roleRequestLauncher.launch(
                                    roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                                )
                            } else {
                                startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                            }
                        }
                    )

                    pendingRestoreUri?.let { uri ->
                        RestoreBackupConfirmDialog(
                            onConfirm = { confirmRestoreBackup(uri) },
                            onDismiss = { pendingRestoreUri = null }
                        )
                    }

                    pendingPinPrompt?.let { prompt ->
                        com.susobhandash.boringlauncher.ui.components.AppLockPinUnlockDialog(
                            appLabel = prompt.appLabel,
                            usedMs = prompt.usedMs,
                            limitMs = prompt.limitMs,
                            onVerifyPin = { pin -> lockManager.verifyPin(pin) },
                            onUnlocked = { mode ->
                                when (mode) {
                                    com.susobhandash.boringlauncher.ui.components.UnlockGrantMode.ONCE ->
                                        lockManager.grantSingleVisitBypass(prompt.packageName)
                                    com.susobhandash.boringlauncher.ui.components.UnlockGrantMode.FIFTEEN_MIN ->
                                        lockManager.grantTimedBypass(prompt.packageName, 15)
                                    com.susobhandash.boringlauncher.ui.components.UnlockGrantMode.TODAY ->
                                        lockManager.grantTodayBypass(prompt.packageName)
                                }
                                val act = prompt.action
                                pendingPinPrompt = null
                                scope.launch { executePendingUnlockAction(act) }
                            },
                            onDismiss = { pendingPinPrompt = null }
                        )
                    }
                }
            } else {
                BoringTheme(
                    surfaceStyle = preferences.surfaceStyle,
                    reducedEffects = preferences.reducedEffects,
                    compactDrawerLabels = preferences.compactDrawerLabels,
                    neonPrimaryArgb = preferences.neonPrimaryArgb,
                    frostedBackdrop = frostedBackdrop,
                    frostedLightMaterial = frostedWallpaper.lightMaterial,
                    frostedDarkMaterial = frostedWallpaper.darkMaterial,
                    frostedMaterialScrimAlpha = frostedWallpaper.materialScrimAlpha,
                    wallpaperAmbientColors = wallpaperAmbientColors,
                    adaptiveSmokedFrost = preferences.adaptiveSmokedFrost,
                    wallpaperScrimAlpha = preferences.wallpaperScrimAlpha,
                    iconShapePreset = preferences.iconShape,
                    iconScale = preferences.iconScale,
                    drawerIconScale = preferences.drawerIconScale,
                    iconPackPackage = preferences.iconPackPackage,
                    useSeparateDrawerIconPack = preferences.useSeparateDrawerIconPack,
                    drawerIconPackPackage = preferences.drawerIconPackPackage,
                    themedIconsEnabled = preferences.themedIconsEnabled,
                    matchIconsToTheme = preferences.matchIconsToTheme,
                    fontPreset = preferences.fontPreset,
                    customFontFamily = customFontFamily,
                    fontScale = preferences.fontScale,
                    showHomeLabels = preferences.showHomeLabels
                ) {
                    CapsuleAppearanceBridge()
                    HomeShellScreen(
                        openSettingsFromEntry = settingsEntryRequested.value,
                        onSettingsEntryClosed = { settingsEntryRequested.value = false },
                        preferences = preferences,
                        appsRepository = appsRepository,
                        workspaceRepository = workspaceRepository,
                        widgetHost = widgetHost,
                        torchController = torchController,
                        wallpaperEngine = wallpaperEngine,
                        usageStatsRepository = usageStatsRepository,
                        mediaPlaybackController = mediaPlaybackController,
                        resumeTick = triggerValue,
                        isDefaultHome = isDefaultHome,
                        isDeviceAdminActive = isDeviceAdminActive,
                        isAccessibilityEnabled = isAccessibilityEnabled,
                        hasWriteSecureSettings = hasWriteSecureSettings,
                        onSelectSurfaceStyle = { style ->
                            scope.launch { preferencesRepository.setSurfaceStyle(style) }
                        },
                        onSetReducedEffects = { enabled -> scope.launch { preferencesRepository.setReducedEffects(enabled) } },
                        onSetCompactDrawerLabels = { enabled -> scope.launch { preferencesRepository.setCompactDrawerLabels(enabled) } },
                        onSelectNeonPrimary = { argb ->
                            scope.launch { preferencesRepository.setNeonPrimaryArgb(argb) }
                        },
                        onSelectIconPack = { pkg ->
                            scope.launch { preferencesRepository.setIconPackPackage(pkg) }
                        },
                        onSetUseSeparateDrawerIconPack = { enabled ->
                            scope.launch { preferencesRepository.setUseSeparateDrawerIconPack(enabled) }
                        },
                        onSelectDrawerIconPack = { pkg ->
                            scope.launch { preferencesRepository.setDrawerIconPackPackage(pkg) }
                        },
                        onSetThemedIcons = { enabled ->
                            scope.launch { preferencesRepository.setThemedIconsEnabled(enabled) }
                        },
                        onSetMatchIconsToTheme = { enabled ->
                            scope.launch { preferencesRepository.setMatchIconsToTheme(enabled) }
                        },
                        onSelectIconShape = { shape ->
                            scope.launch { preferencesRepository.setIconShape(shape) }
                        },
                        onSetIconScale = { scale ->
                            scope.launch { preferencesRepository.setIconScale(scale) }
                        },
                        onSetDrawerIconScale = { scale ->
                            scope.launch { preferencesRepository.setDrawerIconScale(scale) }
                        },
                        onSelectFontPreset = { preset ->
                            scope.launch { preferencesRepository.setFontPreset(preset) }
                        },
                        onImportCustomFont = {
                            fontPickerLauncher.launch(
                                arrayOf(
                                    "font/ttf",
                                    "font/otf",
                                    "application/x-font-ttf",
                                    "application/x-font-opentype",
                                    "application/octet-stream"
                                )
                            )
                        },
                        onSetFontScale = { scale ->
                            scope.launch { preferencesRepository.setFontScale(scale) }
                        },
                        onSetShowHomeLabels = { show ->
                            scope.launch { preferencesRepository.setShowHomeLabels(show) }
                        },
                        onSetDockEnabled = { enabled ->
                            scope.launch { preferencesRepository.setDockEnabled(enabled) }
                        },
                        onSelectDockStyle = { style ->
                            scope.launch { preferencesRepository.setDockStyle(style) }
                        },
                        onSelectDockBackground = { bg ->
                            scope.launch { preferencesRepository.setDockBackground(bg) }
                        },
                        onSetDockOpacity = { op ->
                            scope.launch { preferencesRepository.setDockOpacity(op) }
                        },
                        onSelectDockCorners = { corners ->
                            scope.launch { preferencesRepository.setDockCorners(corners) }
                        },
                        onSetDockShowLabels = { show ->
                            scope.launch { preferencesRepository.setDockShowLabels(show) }
                        },
                        onSelectDrawerViewMode = { mode ->
                            scope.launch { preferencesRepository.setDrawerViewMode(mode) }
                        },
                        onSelectDrawerFolderPreviewGrid = { grid ->
                            scope.launch { preferencesRepository.setDrawerFolderPreviewGrid(grid) }
                        },
                        onSetFolderPreviewDirectLaunch = { enabled ->
                            scope.launch { preferencesRepository.setFolderPreviewDirectLaunch(enabled) }
                        },
                        onSelectLastDrawerCategory = { categoryId ->
                            scope.launch { preferencesRepository.setLastDrawerCategoryId(categoryId) }
                        },
                        onSetShowDrawerCategoryLabels = { show ->
                            scope.launch { preferencesRepository.setShowDrawerCategoryLabels(show) }
                        },
                        onSetWallpaperEnabled = { enabled ->
                            scope.launch { preferencesRepository.setWallpaperEngineEnabled(enabled) }
                        },
                        onSelectWallpaperSourceMode = { mode ->
                            scope.launch {
                                if (mode == com.susobhandash.boringlauncher.core.model.WallpaperSourceMode.MUZEI_PROVIDER) {
                                    val muzei = wallpaperEngine.discoverMuzeiProviders().firstOrNull()
                                    if (muzei != null) {
                                        preferencesRepository.setWallpaperMuzeiProvider(muzei.authority, muzei.label)
                                    } else {
                                        preferencesRepository.setWallpaperSourceMode(mode)
                                    }
                                } else {
                                    preferencesRepository.setWallpaperSourceMode(mode)
                                }
                            }
                        },
                        onPickWallpaperFolder = {
                            wallpaperFolderLauncher.launch(null)
                        },
                        onSelectMuzeiProvider = { authority, label ->
                            scope.launch {
                                preferencesRepository.setWallpaperMuzeiProvider(authority, label)
                                preferencesRepository.setWallpaperEngineEnabled(true)
                            }
                        },
                        onSelectWallpaperMode = { mode ->
                            scope.launch { preferencesRepository.setWallpaperScheduleMode(mode) }
                        },
                        onSelectWallpaperInterval = { hours ->
                            scope.launch { preferencesRepository.setWallpaperIntervalHours(hours) }
                        },
                        onSelectWallpaperTarget = { target ->
                            scope.launch { preferencesRepository.setWallpaperTarget(target) }
                        },
                        onSelectWallpaperScrim = { alpha ->
                            scope.launch { preferencesRepository.setWallpaperScrimAlpha(alpha) }
                        },
                        onSelectWallpaperBlur = { blurDp ->
                            scope.launch { preferencesRepository.setWallpaperBlurDp(blurDp) }
                        },
                        onSetAdaptiveSmokedFrost = { enabled ->
                            scope.launch { preferencesRepository.setAdaptiveSmokedFrost(enabled) }
                        },
                        onApplyWallpaperNow = {
                            scope.launch {
                                val outcome = wallpaperEngine.applyNextWallpaper(forceAdvance = true)
                                outcome.onSuccess { msg ->
                                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                                }.onFailure { err ->
                                    Toast.makeText(
                                        this@MainActivity,
                                        err.message ?: "No wallpapers found",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        onSetShelfEnabled = { enabled ->
                            scope.launch { preferencesRepository.setShelfEnabled(enabled) }
                        },
                        onToggleShelfCardHidden = { cardId, hidden ->
                            scope.launch { preferencesRepository.setShelfCardHidden(cardId, hidden) }
                        },
                        onUpdateShelfChecklist = { items ->
                            scope.launch { preferencesRepository.setShelfChecklist(items) }
                        },
                        onUpdateGrid = { formFactor, grid ->
                            scope.launch {
                                preferencesRepository.updateGridSpec(formFactor, grid)
                                workspaceRepository.reflowPlacementsForGrid(formFactor, grid)
                            }
                        },
                        onSetDoubleTapToLock = { enabled ->
                            scope.launch { preferencesRepository.setDoubleTapToLock(enabled) }
                        },
                        onSetSwipeDownNotifications = { enabled ->
                            scope.launch { preferencesRepository.setSwipeDownNotifications(enabled) }
                        },
                        onRequestAddAppWidget = { entry, formFactor, grid, preferredPage, targetShelf, targetStackId ->
                            val widgetId = widgetHost.allocateAppWidgetId()
                            val request = PendingWidgetRequest(
                                appWidgetId = widgetId,
                                entry = entry,
                                formFactor = formFactor,
                                grid = grid,
                                preferredPage = preferredPage,
                                targetShelf = targetShelf,
                                targetStackPlacementId = targetStackId
                            )
                            if (widgetHost.tryBindWidget(widgetId, entry.info)) {
                                proceedAfterWidgetBind(request)
                            } else {
                                pendingWidgetBind = request
                                bindWidgetLauncher.launch(widgetHost.createBindIntent(widgetId, entry.info))
                            }
                        },
                        onRequestDeviceAdmin = {
                            val started = runCatching {
                                deviceAdminLauncher.launch(
                                    LauncherSystemActions.createAddDeviceAdminIntent(this@MainActivity)
                                )
                                true
                            }.getOrDefault(false)
                            if (!started) {
                                LauncherSystemActions.openDeviceAdminSettings(this@MainActivity)
                            }
                        },
                        onDeactivateDeviceAdmin = {
                            LauncherSystemActions.deactivateDeviceAdmin(this@MainActivity)
                            isDeviceAdminActive = LauncherSystemActions.isDeviceAdminActive(this@MainActivity)
                        },
                        onOpenAccessibilitySettings = {
                            LauncherSystemActions.openAccessibilitySettings(this@MainActivity)
                        },
                        onRequestDefaultHome = {
                            if (roleManager != null &&
                                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
                            ) {
                                roleRequestLauncher.launch(
                                    roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                                )
                            } else {
                                startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                            }
                        },
                        onOpenHomeSettings = {
                            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                        },
                        onEnterMinimalMode = {
                            scope.launch { preferencesRepository.setLauncherMode(LauncherMode.MINIMAL) }
                        },
                        onSetAutoMinimalEnabled = { enabled ->
                            scope.launch { preferencesRepository.setAutoMinimalRulesEnabled(enabled) }
                        },
                        onUpdateAutoMinimalRules = { rules ->
                            scope.launch { preferencesRepository.setAutoMinimalRules(rules) }
                        },
                        onSetAccessibilityAutoPauseEnabled = { enabled ->
                            scope.launch { preferencesRepository.setAccessibilityAutoPauseEnabled(enabled) }
                        },
                        onSetAccessibilityAutoPausePackages = { packages ->
                            scope.launch { preferencesRepository.setAccessibilityAutoPausePackages(packages) }
                        },
                        savedProfiles = savedProfiles,
                        onSaveLayoutProfile = { name, scopeKey, formFactor, grid, overwriteId ->
                            scope.launch {
                                val saved = layoutProfileStore.captureAndSave(
                                    name = name,
                                    scope = scopeKey,
                                    formFactor = formFactor,
                                    grid = grid,
                                    prefs = preferences,
                                    overwriteId = overwriteId
                                )
                                val note = if (saved.skippedAppWidgetsCount > 0) {
                                    " (${saved.skippedAppWidgetsCount} 3rd-party widget(s) skipped)"
                                } else ""
                                Toast.makeText(
                                    this@MainActivity,
                                    "Saved profile \"${saved.name}\"$note",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        onApplyLayoutProfile = { profile, targetFormFactor ->
                            scope.launch {
                                layoutProfileStore.applyProfile(profile, targetFormFactor)
                                val note = if (profile.skippedAppWidgetsCount > 0) {
                                    " (${profile.skippedAppWidgetsCount} 3rd-party widget(s) not included)"
                                } else ""
                                Toast.makeText(
                                    this@MainActivity,
                                    "Switched to \"${profile.name}\"$note",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        onRenameLayoutProfile = { id, newName ->
                            scope.launch { layoutProfileStore.renameProfile(id, newName) }
                        },
                        onDeleteLayoutProfile = { id ->
                            scope.launch { layoutProfileStore.deleteProfile(id) }
                        },
                        onTabletLandscapeSeeded = {
                            scope.launch { preferencesRepository.setTabletLandscapeSeeded(true) }
                        },
                        onLaunchApp = { appItem ->
                            requestGatedLaunch(appItem.packageName, appItem.label, PendingPinAction.LaunchApp(appItem))
                        },
                        onLaunchPinnedShortcut = { pkg, shortcutId, userSerial ->
                            requestGatedLaunch(pkg, pkg, PendingPinAction.LaunchPinnedShortcut(pkg, shortcutId, userSerial))
                        },
                        onLaunchAppShortcut = { shortcut ->
                            requestGatedLaunch(shortcut.packageName, shortcut.shortLabel, PendingPinAction.LaunchAppShortcut(shortcut))
                        },
                        onVerifyAppLockPin = { pin -> lockManager.verifyPin(pin) },
                        onSetAppLockPin = { newPin -> preferencesRepository.setAppLockPin(newPin) },
                        onClearAppLockPin = { preferencesRepository.clearAppLockPin() },
                        onExportBackup = { launchExportBackup() },
                        onImportBackup = { launchImportBackup() },
                        onSetBoringLinkSyncEnabled = { enabled ->
                            scope.launch { preferencesRepository.setBoringLinkSyncEnabled(enabled) }
                        }
                    )

                    pendingRestoreUri?.let { uri ->
                        RestoreBackupConfirmDialog(
                            onConfirm = { confirmRestoreBackup(uri) },
                            onDismiss = { pendingRestoreUri = null }
                        )
                    }

                    pendingPinPrompt?.let { prompt ->
                        com.susobhandash.boringlauncher.ui.components.AppLockPinUnlockDialog(
                            appLabel = prompt.appLabel,
                            usedMs = prompt.usedMs,
                            limitMs = prompt.limitMs,
                            onVerifyPin = { pin -> lockManager.verifyPin(pin) },
                            onUnlocked = { mode ->
                                when (mode) {
                                    com.susobhandash.boringlauncher.ui.components.UnlockGrantMode.ONCE ->
                                        lockManager.grantSingleVisitBypass(prompt.packageName)
                                    com.susobhandash.boringlauncher.ui.components.UnlockGrantMode.FIFTEEN_MIN ->
                                        lockManager.grantTimedBypass(prompt.packageName, 15)
                                    com.susobhandash.boringlauncher.ui.components.UnlockGrantMode.TODAY ->
                                        lockManager.grantTodayBypass(prompt.packageName)
                                }
                                val act = prompt.action
                                pendingPinPrompt = null
                                scope.launch { executePendingUnlockAction(act) }
                            },
                            onDismiss = { pendingPinPrompt = null }
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        com.susobhandash.utilities.capsule.CapsuleRuntime.launcherVisible.value = true
        (application as BoringApplication).widgetHost.startListening()
    }

    override fun onStop() {
        (application as BoringApplication).widgetHost.stopListening()
        com.susobhandash.utilities.capsule.CapsuleRuntime.launcherVisible.value = false
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        (application as BoringApplication).appLockManager.onLauncherResumed()
        AppLockMonitorService.cancelFallbackLockNotification(this)
        requestHighRefreshRate()
        resumeCheckTrigger.intValue += 1
    }

    private fun requestHighRefreshRate() {
        val activeDisplay = display ?: return
        val currentMode = activeDisplay.mode
        val highestRefreshMode = activeDisplay.supportedModes
            .filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }
            .maxByOrNull { it.refreshRate }
            ?: return

        val attrs = window.attributes
        if (attrs.preferredDisplayModeId != highestRefreshMode.modeId ||
            attrs.preferredRefreshRate != highestRefreshMode.refreshRate
        ) {
            attrs.preferredDisplayModeId = highestRefreshMode.modeId
            attrs.preferredRefreshRate = highestRefreshMode.refreshRate
            window.attributes = attrs
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.component?.className?.endsWith(".LauncherSettings") == true) settingsEntryRequested.value = true
        else if (intent.hasCategory(Intent.CATEGORY_HOME)) settingsEntryRequested.value = false
        handleApplyThemeIntent(intent)
    }

    private fun handleApplyThemeIntent(intent: Intent?) {
        val action = intent?.action ?: return
        if (action !in APPLY_THEME_ACTIONS) return

        val packPackage = intent.getStringExtra("packageName")
            ?: intent.getStringExtra("PACKAGE_NAME")
            ?: intent.getStringExtra("themePackageName")
            ?: intent.getStringExtra("com.anddoes.launcher.THEME_NAME")
            ?: intent.getStringExtra("org.adw.launcher.theme.EXTRA_THEME_NAME")
            ?: intent.getStringExtra(Intent.EXTRA_PACKAGE_NAME)
            ?: return

        if (packPackage.isBlank()) return
        val app = application as BoringApplication
        lifecycleScope.launch {
            app.preferencesRepository.setIconPackPackage(packPackage)
            Toast.makeText(
                this@MainActivity,
                "Applied icon pack: $packPackage",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // AppWidgetHost only exposes startAppWidgetConfigureActivityForResult (no IntentSender factory exists in Android SDK)
    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CONFIGURE_APPWIDGET) {
            val pending = pendingWidgetConfigure
            pendingWidgetConfigure = null
            if (pending != null) {
                if (resultCode == RESULT_OK) {
                    commitAppWidgetPlacement(pending)
                } else {
                    (application as BoringApplication).widgetHost.deleteAppWidgetId(pending.appWidgetId)
                }
            }
        }
    }

    private fun proceedAfterWidgetBind(request: PendingWidgetRequest) {
        val widgetHost = (application as BoringApplication).widgetHost
        if (request.entry.info.configure != null) {
            pendingWidgetConfigure = request
            val started = widgetHost.startConfigureActivity(
                activity = this,
                appWidgetId = request.appWidgetId,
                requestCode = REQUEST_CONFIGURE_APPWIDGET
            )
            if (!started) {
                pendingWidgetConfigure = null
                commitAppWidgetPlacement(request)
            }
        } else {
            commitAppWidgetPlacement(request)
        }
    }

    private fun commitAppWidgetPlacement(request: PendingWidgetRequest) {
        val app = application as BoringApplication
        lifecycleScope.launch {
            val placed = if (request.targetStackPlacementId != null) {
                app.workspaceRepository.addAppWidgetToWidgetStack(
                    stackPlacementId = request.targetStackPlacementId,
                    appWidgetId = request.appWidgetId,
                    providerPackage = request.entry.info.provider.packageName,
                    providerClass = request.entry.info.provider.className
                )
                true
            } else if (request.targetShelf) {
                app.workspaceRepository.addShelfAppWidget(
                    appWidgetId = request.appWidgetId,
                    providerPackage = request.entry.info.provider.packageName,
                    providerClass = request.entry.info.provider.className,
                    preferredSpanCols = request.entry.suggestedCols,
                    preferredSpanRows = request.entry.suggestedRows,
                    formFactor = request.formFactor
                )
            } else {
                app.workspaceRepository.addAppWidget(
                    appWidgetId = request.appWidgetId,
                    providerPackage = request.entry.info.provider.packageName,
                    providerClass = request.entry.info.provider.className,
                    preferredSpanCols = request.entry.suggestedCols,
                    preferredSpanRows = request.entry.suggestedRows,
                    formFactor = request.formFactor,
                    grid = request.grid,
                    preferredPage = request.preferredPage,
                    minSpanCols = request.entry.minCols,
                    minSpanRows = request.entry.minRows
                )
            }
            if (!placed) {
                app.widgetHost.deleteAppWidgetId(request.appWidgetId)
                Toast.makeText(
                    this@MainActivity,
                    "No free space on home grid for widget",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    companion object {
        private const val REQUEST_CONFIGURE_APPWIDGET = 4001
        private val APPLY_THEME_ACTIONS = setOf(
            "org.adw.launcher.SET_THEME",
            "com.novalauncher.APPLY_ICON_THEME",
            "com.anddoes.launcher.SET_THEME",
            "ginlemon.smartlauncher.setGSLTHEME"
        )
    }
}

private sealed interface PendingPinAction {
    data class LaunchApp(val app: com.susobhandash.boringlauncher.core.model.InstalledApp) : PendingPinAction
    data class LaunchPinnedShortcut(
        val packageName: String,
        val shortcutId: String,
        val userSerial: Long
    ) : PendingPinAction
    data class LaunchAppShortcut(val shortcut: com.susobhandash.boringlauncher.core.model.AppShortcutItem) : PendingPinAction
    data class LaunchNotification(val item: com.susobhandash.boringlauncher.data.notifications.ActiveNotificationItem) : PendingPinAction
}

private data class PendingPinPrompt(
    val packageName: String,
    val appLabel: String,
    val usedMs: Long,
    val limitMs: Long,
    val action: PendingPinAction
)

@Composable
private fun RestoreBackupConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Restore Backup?") },
        text = {
            Text(
                "This replaces your current launcher settings, Phone & Tablet workspace layout, dock, folders, drawer categories, app overrides, scribble notes, and Minimal Mode setup with the selected backup."
            )
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("Restore")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
