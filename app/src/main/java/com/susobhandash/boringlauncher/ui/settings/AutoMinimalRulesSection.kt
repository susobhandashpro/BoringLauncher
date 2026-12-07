package com.susobhandash.boringlauncher.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.susobhandash.boringlauncher.core.model.AutoMinimalRule
import com.susobhandash.boringlauncher.core.model.AutoRuleTriggerType
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics
import java.time.DayOfWeek
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutoMinimalRulesContent(
    enabled: Boolean,
    rules: List<AutoMinimalRule>,
    activeRuleId: String?,
    onToggleEnabled: (Boolean) -> Unit,
    onUpdateRules: (List<AutoMinimalRule>) -> Unit
) {
    val haptics = rememberBoringHaptics()
    var editingRule by remember { mutableStateOf<AutoMinimalRule?>(null) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable {
                haptics.tap()
                onToggleEnabled(!enabled)
            }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Auto-Switch Minimal Mode",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "Runs strictly on-device via schedules and charging state",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = enabled,
            onCheckedChange = {
                haptics.tap()
                onToggleEnabled(it)
            }
        )
    }

    HorizontalDivider()

    Text(
        text = "Quick Presets",
        style = MaterialTheme.typography.labelLarge
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AutoMinimalRule.defaultPresets().forEach { preset ->
            val alreadyAdded = rules.any { it.id == preset.id }
            FilterChip(
                selected = alreadyAdded,
                onClick = {
                    haptics.tap()
                    if (alreadyAdded) {
                        onUpdateRules(rules.filterNot { it.id == preset.id })
                    } else {
                        onUpdateRules(rules + preset)
                        if (!enabled) onToggleEnabled(true)
                    }
                },
                label = { Text(if (alreadyAdded) "✓ ${preset.name}" else "+ ${preset.name}") }
            )
        }
    }

    if (rules.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rules.forEach { rule ->
                val isCurrentlyMatching = rule.id == activeRuleId
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isCurrentlyMatching) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isCurrentlyMatching) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rule.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = rule.formatScheduleSummary(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (rule.exitOnEnd) "Returns to Regular when window ends" else "Stays Minimal after window",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(
                                checked = rule.enabled,
                                onCheckedChange = { checked ->
                                    haptics.tap()
                                    onUpdateRules(
                                        rules.map { if (it.id == rule.id) it.copy(enabled = checked) else it }
                                    )
                                }
                            )
                            IconButton(
                                onClick = { editingRule = rule },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Outlined.Edit, "Edit rule", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    onUpdateRules(rules.filterNot { it.id == rule.id })
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, "Delete rule", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    OutlinedButton(
        onClick = {
            editingRule = AutoMinimalRule(
                id = "custom_${UUID.randomUUID().toString().take(8)}",
                name = "Focus Schedule",
                enabled = true,
                triggerType = AutoRuleTriggerType.TIME_WINDOW,
                startMinuteOfDay = 21 * 60,
                endMinuteOfDay = 7 * 60,
                daysOfWeekMask = AutoMinimalRule.ALL_DAYS_MASK,
                exitOnEnd = true
            )
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Add Custom Rule")
    }

    editingRule?.let { draftTarget ->
        AutoRuleEditorDialog(
            initialRule = draftTarget,
            onSave = { saved ->
                val exists = rules.any { it.id == saved.id }
                val updated = if (exists) {
                    rules.map { if (it.id == saved.id) saved else it }
                } else {
                    rules + saved
                }
                onUpdateRules(updated)
                if (!enabled) onToggleEnabled(true)
                editingRule = null
            },
            onDismiss = { editingRule = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AutoRuleEditorDialog(
    initialRule: AutoMinimalRule,
    onSave: (AutoMinimalRule) -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = rememberBoringHaptics()
    var name by remember(initialRule) { mutableStateOf(initialRule.name) }
    var triggerType by remember(initialRule) { mutableStateOf(initialRule.triggerType) }
    var startMinute by remember(initialRule) { mutableIntStateOf(initialRule.startMinuteOfDay) }
    var endMinute by remember(initialRule) { mutableIntStateOf(initialRule.endMinuteOfDay) }
    var daysMask by remember(initialRule) { mutableIntStateOf(initialRule.daysOfWeekMask) }
    var exitOnEnd by remember(initialRule) { mutableStateOf(initialRule.exitOnEnd) }

    fun wrapMinutes(value: Int): Int {
        val m = value % 1440
        return if (m < 0) m + 1440 else m
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Auto-Minimal Rule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 32) name = it },
                    label = { Text("Rule Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Trigger Type", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AutoRuleTriggerType.entries.forEach { candidate ->
                        FilterChip(
                            selected = triggerType == candidate,
                            onClick = {
                                haptics.segmentTick()
                                triggerType = candidate
                            },
                            label = { Text(candidate.displayName) }
                        )
                    }
                }

                if (triggerType == AutoRuleTriggerType.CHARGING_WINDOW) {
                    FilterChip(
                        selected = startMinute == endMinute,
                        onClick = {
                            haptics.tap()
                            if (startMinute == endMinute) {
                                startMinute = 22 * 60
                                endMinute = 7 * 60
                            } else {
                                startMinute = 0
                                endMinute = 0
                            }
                        },
                        label = { Text("Anytime while charging") }
                    )
                }

                if (triggerType == AutoRuleTriggerType.TIME_WINDOW || startMinute != endMinute) {
                    TimeMinuteStepper(
                        label = "Start Time",
                        minuteOfDay = startMinute,
                        onAdjust = { delta -> startMinute = wrapMinutes(startMinute + delta) }
                    )
                    TimeMinuteStepper(
                        label = "End Time",
                        minuteOfDay = endMinute,
                        onAdjust = { delta -> endMinute = wrapMinutes(endMinute + delta) }
                    )
                }

                Text("Days", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DayOfWeek.entries.forEach { day ->
                        val bit = 1 shl (day.value - 1)
                        val selected = (daysMask and bit) != 0
                        FilterChip(
                            selected = selected,
                            onClick = {
                                haptics.tap()
                                daysMask = if (selected) {
                                    val next = daysMask and bit.inv()
                                    if (next == 0) daysMask else next
                                } else {
                                    daysMask or bit
                                }
                            },
                            label = { Text(AutoMinimalRule.dayShortLabel(day)) }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.tap()
                            exitOnEnd = !exitOnEnd
                        }
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Return to Regular when window ends",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = exitOnEnd,
                        onCheckedChange = {
                            haptics.tap()
                            exitOnEnd = it
                        }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initialRule.copy(
                            name = name.trim().ifEmpty { "Auto Rule" },
                            triggerType = triggerType,
                            startMinuteOfDay = startMinute,
                            endMinuteOfDay = endMinute,
                            daysOfWeekMask = if (daysMask == 0) AutoMinimalRule.ALL_DAYS_MASK else daysMask,
                            exitOnEnd = exitOnEnd
                        )
                    )
                }
            ) {
                Text("Save Rule")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun TimeMinuteStepper(
    label: String,
    minuteOfDay: Int,
    onAdjust: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$label: ${AutoMinimalRule.formatMinuteOfDay(minuteOfDay)}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onAdjust(-15) }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Outlined.Remove, "Decrease 15m", modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(4.dp))
            IconButton(onClick = { onAdjust(15) }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Outlined.Add, "Increase 15m", modifier = Modifier.size(18.dp))
            }
        }
    }
}
