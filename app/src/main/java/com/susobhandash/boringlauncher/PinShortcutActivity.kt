package com.susobhandash.boringlauncher

import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.susobhandash.boringlauncher.core.model.DeviceProfileDefaults
import com.susobhandash.boringlauncher.data.preferences.LauncherPreferences
import com.susobhandash.boringlauncher.ui.theme.BoringTheme
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Handles system Pin Shortcut confirmation requests (e.g., Chrome/Firefox "Add to Home screen").
 * Uses isolated taskAffinity + singleTop without `noHistory` and a brief backdrop-click guard
 * so closing browser sheets/IME transitions never auto-dismiss the first confirmation dialog.
 */
class PinShortcutActivity : ComponentActivity() {

    private var currentPinIntent by mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        currentPinIntent = intent

        val launcherApps = getSystemService(LauncherApps::class.java)
        val initialRequest = resolveValidRequest(launcherApps, intent)
        if (initialRequest == null) {
            finish()
            return
        }

        val app = application as BoringApplication
        val appsRepository = app.installedAppsRepository
        val workspaceRepository = app.workspaceRepository

        setContent {
            val activeIntent = currentPinIntent ?: intent
            val pinRequest = remember(activeIntent) {
                resolveValidRequest(launcherApps, activeIntent)
            }
            val shortcutInfo = pinRequest?.shortcutInfo
            if (pinRequest == null || shortcutInfo == null) {
                finish()
                return@setContent
            }

            val openedAtMs = remember(pinRequest) { SystemClock.elapsedRealtime() }
            val userSerial = remember(shortcutInfo) {
                appsRepository.getUserSerial(shortcutInfo.userHandle)
            }
            val initialLabel = remember(shortcutInfo) {
                shortcutInfo.shortLabel?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                    ?: shortcutInfo.longLabel?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                    ?: shortcutInfo.`package`
            }
            val extractedUrl = remember(pinRequest, shortcutInfo) {
                appsRepository.extractShortcutUrl(shortcutInfo, pinRequest.extras)
            }
            val rawDrawable = remember(shortcutInfo) {
                runCatching {
                    val dpi = resources.displayMetrics.densityDpi
                    launcherApps?.getShortcutIconDrawable(shortcutInfo, dpi)
                        ?: launcherApps?.getShortcutBadgedIconDrawable(shortcutInfo, dpi)
                }.getOrNull()
            }
            val hostAppLabel = remember(shortcutInfo) {
                runCatching {
                    val info = packageManager.getApplicationInfo(
                        shortcutInfo.`package`,
                        PackageManager.ApplicationInfoFlags.of(0)
                    )
                    packageManager.getApplicationLabel(info).toString().trim()
                }.getOrNull()?.takeIf { it.isNotEmpty() } ?: shortcutInfo.`package`
            }

            val preferences by app.preferencesRepository.preferences.collectAsStateWithLifecycle(
                initialValue = LauncherPreferences()
            )
            val previewBitmap = remember(preferences.iconShape, rawDrawable) {
                rawDrawable?.let { drawable ->
                    if (preferences.iconShape != com.susobhandash.boringlauncher.core.model.IconShapePreset.DEFAULT) {
                        appsRepository.iconPackManager.renderShapeReadyIconBitmap(drawable, 192, normalizeLegacy = true)
                    } else {
                        appsRepository.iconPackManager.drawableToBitmap(drawable, 192)
                    }.asImageBitmap()
                }
            }
            var labelDraft by remember(shortcutInfo) { mutableStateOf(initialLabel) }
            var alsoSaveToLinkNotes by remember(shortcutInfo) { mutableStateOf(false) }
            var saving by remember(shortcutInfo) { mutableStateOf(false) }

            BackHandler(enabled = !saving) {
                finish()
            }

            BoringTheme(
                surfaceStyle = preferences.surfaceStyle,
                reducedEffects = preferences.reducedEffects,
                neonPrimaryArgb = preferences.neonPrimaryArgb,
                iconShapePreset = preferences.iconShape
            ) {
                val visuals = BoringThemeTokens.visuals
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.48f))
                        .imePadding()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                if (!saving && SystemClock.elapsedRealtime() - openedAtMs >= 450L) {
                                    finish()
                                }
                            }
                        )
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        tonalElevation = 8.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 400.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "Add to Home Screen",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    shape = visuals.iconShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.size(52.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (previewBitmap != null) {
                                            Image(
                                                bitmap = previewBitmap,
                                                contentDescription = initialLabel,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize().clip(visuals.iconShape)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = initialLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Shortcut from $hostAppLabel",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!extractedUrl.isNullOrBlank()) {
                                        Text(
                                            text = extractedUrl,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = labelDraft,
                                onValueChange = { labelDraft = it },
                                singleLine = true,
                                label = { Text("Label") },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = !saving) {
                                        alsoSaveToLinkNotes = !alsoSaveToLinkNotes
                                    }
                                    .padding(vertical = 2.dp)
                            ) {
                                Checkbox(
                                    checked = alsoSaveToLinkNotes,
                                    onCheckedChange = if (saving) null else { checked ->
                                        alsoSaveToLinkNotes = checked
                                    }
                                )
                                Text(
                                    text = "Also save copy to Link Notes widget",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                OutlinedButton(
                                    enabled = !saving,
                                    onClick = { finish() }
                                ) {
                                    Text("Cancel")
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Button(
                                    enabled = !saving && labelDraft.isNotBlank(),
                                    onClick = {
                                        saving = true
                                        val finalLabel = labelDraft.trim().ifEmpty { initialLabel }
                                        lifecycleScope.launch {
                                            val latestPrefs = app.preferencesRepository.preferences.first()
                                            val formFactor = DeviceProfileDefaults.resolveFormFactor(
                                                resources.configuration.smallestScreenWidthDp
                                            )
                                            val grid = latestPrefs.gridFor(formFactor)
                                            appsRepository.cachePinnedShortcutIcon(shortcutInfo, userSerial)
                                            if (!extractedUrl.isNullOrBlank()) {
                                                appsRepository.rememberPinnedShortcutUrl(
                                                    packageName = shortcutInfo.`package`,
                                                    shortcutId = shortcutInfo.id,
                                                    userSerial = userSerial,
                                                    url = extractedUrl
                                                )
                                            }
                                            val placed = workspaceRepository.addPinnedShortcutToHome(
                                                packageName = shortcutInfo.`package`,
                                                shortcutId = shortcutInfo.id,
                                                userSerial = userSerial,
                                                label = finalLabel,
                                                formFactor = formFactor,
                                                grid = grid,
                                                preferredPage = 0
                                            )
                                            if (placed) {
                                                if (alsoSaveToLinkNotes) {
                                                    workspaceRepository.saveLinkNote(
                                                        title = finalLabel,
                                                        url = extractedUrl,
                                                        packageName = shortcutInfo.`package`,
                                                        shortcutId = shortcutInfo.id,
                                                        userSerial = userSerial,
                                                        sourceLabel = hostAppLabel
                                                    )
                                                }
                                                runCatching { pinRequest.accept() }
                                                Toast.makeText(
                                                    this@PinShortcutActivity,
                                                    "Added \"$finalLabel\" to Home",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                finish()
                                            } else {
                                                saving = false
                                                Toast.makeText(
                                                    this@PinShortcutActivity,
                                                    "Home grid is full — free a slot or add a page",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        }
                                    }
                                ) {
                                    Text(if (saving) "Adding…" else "Add to Home")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val launcherApps = getSystemService(LauncherApps::class.java)
        if (resolveValidRequest(launcherApps, intent) != null) {
            currentPinIntent = intent
        }
    }

    private fun resolveValidRequest(
        launcherApps: LauncherApps?,
        sourceIntent: Intent?
    ): LauncherApps.PinItemRequest? {
        if (sourceIntent == null) return null
        val pinRequest = runCatching { launcherApps?.getPinItemRequest(sourceIntent) }.getOrNull()
        val shortcutInfo = pinRequest?.shortcutInfo
        return if (
            pinRequest != null &&
            pinRequest.isValid &&
            pinRequest.requestType == LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT &&
            shortcutInfo != null
        ) {
            pinRequest
        } else {
            null
        }
    }
}
