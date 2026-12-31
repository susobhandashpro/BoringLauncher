package com.susobhandash.boringlauncher.ui.settings

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics
import com.susobhandash.boringlauncher.ui.widgets.BuddySizeControl
import com.susobhandash.utilities.buddy.BuddyRuntime
import com.susobhandash.utilities.buddy.engine.BuddyPersonalityEngine
import com.susobhandash.utilities.buddy.model.BuddyAnimationFrequency
import com.susobhandash.utilities.buddy.model.BuddyBehaviorMode
import com.susobhandash.utilities.buddy.model.BuddyOccasion

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BuddySettingsSection(
    onAddWidget: () -> Unit = {},
    onCloseSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val haptics = rememberBoringHaptics()
    val tokens = BoringThemeTokens.surfaces

    BuddyRuntime.ensureLoaded(context)
    val prefs by BuddyRuntime.preferences.collectAsState()

    var birthdayDraft by remember(prefs.birthdayMonthDay) { mutableStateOf(prefs.birthdayMonthDay) }
    var anniversaryDraft by remember(prefs.anniversaryMonthDay) { mutableStateOf(prefs.anniversaryMonthDay) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Master toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text("Enable Buddy companion", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                Text(
                    "Animated office intern teddy in shades & Vixeny hoodie. Only ticks while Home is visible in Regular mode.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = prefs.enabled,
                onCheckedChange = { enabled ->
                    haptics.tap()
                    BuddyRuntime.updatePreferences(context) { it.copy(enabled = enabled) }
                }
            )
        }

        // Phase B Home roaming overlay toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text("Home screen roaming overlay", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                Text(
                    "Let Buddy wander & sneak behind Home widgets (Hide & Peek / Mischief mode) while keeping icons and widgets clickable.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = prefs.homeOverlayEnabled,
                enabled = prefs.enabled,
                onCheckedChange = { enabled ->
                    haptics.tap()
                    BuddyRuntime.updatePreferences(context) { it.copy(homeOverlayEnabled = enabled) }
                }
            )
        }

        OutlinedButton(
            onClick = {
                haptics.confirm()
                BuddyRuntime.triggerHideAndPeekNow(context, enableRoamOverlay = true)
                onCloseSettings()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Sneak Behind a Widget Now")
        }

        Button(
            onClick = {
                haptics.tap()
                onAddWidget()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Add Buddy Playground Widget")
        }

        HorizontalDivider()

        BuddySizeControl(
            sizeScale = prefs.sizeScale,
            onSizeScaleChange = { nextScale ->
                BuddyRuntime.updatePreferences(context) { it.copy(sizeScale = nextScale) }
            }
        )

        HorizontalDivider()

        // Behavior Mode
        Text("Personality Mode", style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            BuddyBehaviorMode.entries.forEach { mode ->
                FilterChip(
                    selected = prefs.behaviorMode == mode,
                    onClick = {
                        haptics.tap()
                        BuddyRuntime.updatePreferences(context) { it.copy(behaviorMode = mode) }
                    },
                    label = { Text(mode.displayName) }
                )
            }
        }
        Text(
            text = prefs.behaviorMode.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Animation Frequency
        Text("Animation Frequency & Battery", style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            BuddyAnimationFrequency.entries.forEach { freq ->
                FilterChip(
                    selected = prefs.animationFrequency == freq,
                    onClick = {
                        haptics.tap()
                        BuddyRuntime.updatePreferences(context) { it.copy(animationFrequency = freq) }
                    },
                    label = { Text(freq.displayName) }
                )
            }
        }
        Text(
            text = "${prefs.animationFrequency.description}. Automatically sleeps when idle and pauses when screen is off or left.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Opt-in Shake Sensor
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text("Shake phone to startle Buddy (opt-in)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                Text(
                    "Off by default. Uses the accelerometer only while Home is visible.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = prefs.shakeEnabled,
                enabled = prefs.enabled,
                onCheckedChange = { shake ->
                    haptics.tap()
                    BuddyRuntime.updatePreferences(context) { it.copy(shakeEnabled = shake) }
                }
            )
        }

        HorizontalDivider()

        // Offline Special Occasions
        Text("Offline Special Occasions", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text("Rainy-day coffee mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                Text(
                    "Manual rainy-day cozy coffee mood (100% offline, zero location or weather access).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = prefs.rainyDayManual,
                onCheckedChange = { manual ->
                    haptics.tap()
                    BuddyRuntime.updatePreferences(context) { it.copy(rainyDayManual = manual) }
                }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text("Seasonal & occasional rainy surprise", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                Text(
                    "Randomly sprinkles offline rainy coffee days during monsoon season and rare cozy days.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = prefs.rainyDaySeasonalSurprise,
                onCheckedChange = { seasonal ->
                    haptics.tap()
                    BuddyRuntime.updatePreferences(context) { it.copy(rainyDaySeasonalSurprise = seasonal) }
                }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = birthdayDraft,
                onValueChange = { birthdayDraft = it.take(5) },
                label = { Text("Birthday (MM-DD)") },
                placeholder = { Text("07-14") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedTextField(
                value = anniversaryDraft,
                onValueChange = { anniversaryDraft = it.take(5) },
                label = { Text("Vixeny Day (MM-DD)") },
                placeholder = { Text("04-09") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedButton(
            onClick = {
                haptics.tap()
                val cleanB = BuddyPersonalityEngine.normalizeMonthDay(birthdayDraft)
                val cleanA = BuddyPersonalityEngine.normalizeMonthDay(anniversaryDraft)
                birthdayDraft = cleanB
                anniversaryDraft = cleanA
                BuddyRuntime.updatePreferences(context) {
                    it.copy(birthdayMonthDay = cleanB, anniversaryMonthDay = cleanA)
                }
                Toast.makeText(context, "Saved Buddy occasion dates", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save Special Dates")
        }

        Text("Live Occasion Preview", style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val activePreview = prefs.previewOccasion ?: BuddyOccasion.NONE
            BuddyOccasion.entries.forEach { occ ->
                FilterChip(
                    selected = activePreview == occ,
                    onClick = {
                        haptics.tap()
                        BuddyRuntime.previewOccasion(context, occ)
                    },
                    label = { Text(occ.displayName) }
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, tokens.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Interactions", style = MaterialTheme.typography.labelLarge)
                Text(
                    "Tap head: Nose boop · Double-tap: Dance · Drag Buddy slowly: Pick up · Flick Buddy: Dash · Tap sleeping Buddy: Grumpy wake!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
