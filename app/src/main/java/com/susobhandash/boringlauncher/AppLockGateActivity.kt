package com.susobhandash.boringlauncher

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.susobhandash.boringlauncher.data.preferences.LauncherPreferences
import com.susobhandash.boringlauncher.system.AppLockMonitorService
import com.susobhandash.boringlauncher.ui.components.AppLockPinUnlockDialog
import com.susobhandash.boringlauncher.ui.components.UnlockGrantMode
import com.susobhandash.boringlauncher.ui.theme.BoringTheme

/**
 * Translucent PIN gate displayed when a Focus-limited app is launched from outside
 * BoringLauncher (e.g. Recents or Notifications) or exhausts its daily limit while open.
 */
class AppLockGateActivity : ComponentActivity() {

    private var activePackage by mutableStateOf("")
    private var activeUsedMs by mutableLongStateOf(0L)
    private var activeLimitMs by mutableLongStateOf(0L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (!applyGateIntent(intent)) {
            finish()
            return
        }

        val app = application as BoringApplication
        val appLockManager = app.appLockManager

        setContent {
            val preferences by app.preferencesRepository.preferences.collectAsStateWithLifecycle(
                initialValue = LauncherPreferences()
            )
            val targetPackage = activePackage
            val usedMs = activeUsedMs
            val limitMs = activeLimitMs
            val appLabel = remember(targetPackage) {
                runCatching {
                    val info = packageManager.getApplicationInfo(
                        targetPackage,
                        PackageManager.ApplicationInfoFlags.of(0)
                    )
                    packageManager.getApplicationLabel(info).toString().trim()
                }.getOrNull()?.takeIf { it.isNotEmpty() } ?: targetPackage
            }

            BackHandler(enabled = true) {
                navigateToHomeAndFinish()
            }

            BoringTheme(
                surfaceStyle = preferences.surfaceStyle,
                reducedEffects = preferences.reducedEffects,
                neonPrimaryArgb = preferences.neonPrimaryArgb
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.56f))
                ) {
                    AppLockPinUnlockDialog(
                        appLabel = appLabel,
                        usedMs = usedMs,
                        limitMs = limitMs,
                        cancelLabel = "Go Home",
                        onVerifyPin = { pin -> appLockManager.verifyPin(pin) },
                        onUnlocked = { mode ->
                            AppLockMonitorService.cancelFallbackLockNotification(this@AppLockGateActivity)
                            when (mode) {
                                UnlockGrantMode.ONCE -> appLockManager.grantSingleVisitBypass(targetPackage)
                                UnlockGrantMode.FIFTEEN_MIN -> appLockManager.grantTimedBypass(targetPackage, 15)
                                UnlockGrantMode.TODAY -> appLockManager.grantTodayBypass(targetPackage)
                            }
                            finish()
                        },
                        onDismiss = { navigateToHomeAndFinish() }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (!applyGateIntent(intent)) {
            finish()
        }
    }

    private fun applyGateIntent(intent: Intent?): Boolean {
        val pkg = intent?.getStringExtra(EXTRA_PACKAGE_NAME)?.trim().orEmpty()
        if (pkg.isEmpty()) return false
        activePackage = pkg
        activeUsedMs = intent?.getLongExtra(EXTRA_USED_MS, 0L) ?: 0L
        activeLimitMs = intent?.getLongExtra(EXTRA_LIMIT_MS, 0L) ?: 0L
        return true
    }

    private fun navigateToHomeAndFinish() {
        AppLockMonitorService.cancelFallbackLockNotification(this)
        val home = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { startActivity(home) }
        finish()
    }

    companion object {
        const val EXTRA_PACKAGE_NAME = "extra_locked_package"
        const val EXTRA_USED_MS = "extra_used_ms"
        const val EXTRA_LIMIT_MS = "extra_limit_ms"
    }
}
