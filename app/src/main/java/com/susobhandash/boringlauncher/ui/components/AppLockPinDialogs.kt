package com.susobhandash.boringlauncher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.susobhandash.boringlauncher.core.model.MinimalCalendarHelper
import com.susobhandash.boringlauncher.core.model.PinHashHelper
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics
import kotlinx.coroutines.launch

enum class UnlockGrantMode(val label: String) {
    ONCE("This visit"),
    FIFTEEN_MIN("15 min"),
    TODAY("Today")
}

enum class PinManageMode {
    SET,
    CHANGE,
    REMOVE
}

/**
 * Shared PIN unlock dialog shown whenever a Focus-limited app has reached its daily allowance.
 */
@Composable
fun AppLockPinUnlockDialog(
    appLabel: String,
    subtitle: String? = null,
    usedMs: Long = 0L,
    limitMs: Long = 0L,
    cancelLabel: String = "Cancel",
    showGrantChoices: Boolean = true,
    onVerifyPin: suspend (String) -> Boolean,
    onUnlocked: (UnlockGrantMode) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val haptics = rememberBoringHaptics()
    val focusRequester = remember { FocusRequester() }
    var pinInput by remember { mutableStateOf("") }
    var grantMode by remember { mutableStateOf(UnlockGrantMode.ONCE) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var verifying by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    fun submit() {
        if (verifying || !PinHashHelper.isValidPinFormat(pinInput)) return
        verifying = true
        errorText = null
        scope.launch {
            val ok = onVerifyPin(pinInput)
            verifying = false
            if (ok) {
                haptics.confirm()
                onUnlocked(grantMode)
            } else {
                haptics.longPress()
                pinInput = ""
                errorText = "Incorrect PIN. Try again."
            }
        }
    }

    val resolvedSubtitle = subtitle ?: if (limitMs > 0L) {
        "Daily limit reached (${MinimalCalendarHelper.formatUsageDuration(usedMs)} / ${MinimalCalendarHelper.formatUsageDuration(limitMs)}). Enter your Launcher PIN."
    } else {
        "Enter your Launcher App Lock PIN."
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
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
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$appLabel Locked",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = resolvedSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { raw ->
                            if (raw.length <= 8 && raw.all { it in '0'..'9' }) {
                                pinInput = raw
                                errorText = null
                            }
                        },
                        singleLine = true,
                        label = { Text("Launcher PIN (4–8 digits)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submit() }),
                        isError = errorText != null,
                        supportingText = errorText?.let { err -> { Text(err) } },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )

                    if (showGrantChoices) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Allow for",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                UnlockGrantMode.entries.forEach { option ->
                                    val selected = grantMode == option
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            }
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                haptics.tap()
                                                grantMode = option
                                            }
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = option.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
                    ) {
                        OutlinedButton(onClick = onDismiss) {
                            Text(cancelLabel)
                        }
                        Button(
                            enabled = !verifying && PinHashHelper.isValidPinFormat(pinInput),
                            onClick = { submit() }
                        ) {
                            Text(if (verifying) "Checking…" else "Unlock")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Dialog in Launcher Settings to set, change, or remove the shared App Lock PIN.
 */
@Composable
fun ManageAppLockPinDialog(
    mode: PinManageMode,
    onVerifyCurrentPin: suspend (String) -> Boolean,
    onSaveNewPin: suspend (String) -> Boolean,
    onRemovePin: suspend () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val haptics = rememberBoringHaptics()
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    val title = when (mode) {
        PinManageMode.SET -> "Set Launcher App PIN"
        PinManageMode.CHANGE -> "Change Launcher App PIN"
        PinManageMode.REMOVE -> "Remove Launcher App PIN"
    }

    val canSubmit = when (mode) {
        PinManageMode.SET -> PinHashHelper.isValidPinFormat(newPin) && newPin == confirmPin
        PinManageMode.CHANGE -> PinHashHelper.isValidPinFormat(currentPin) &&
            PinHashHelper.isValidPinFormat(newPin) && newPin == confirmPin
        PinManageMode.REMOVE -> PinHashHelper.isValidPinFormat(currentPin)
    }

    fun submit() {
        if (busy || !canSubmit) return
        busy = true
        errorText = null
        scope.launch {
            if (mode == PinManageMode.CHANGE || mode == PinManageMode.REMOVE) {
                val ok = onVerifyCurrentPin(currentPin)
                if (!ok) {
                    busy = false
                    haptics.longPress()
                    errorText = "Current PIN is incorrect."
                    return@launch
                }
            }
            when (mode) {
                PinManageMode.SET, PinManageMode.CHANGE -> {
                    val saved = onSaveNewPin(newPin)
                    busy = false
                    if (saved) {
                        haptics.confirm()
                        onDismiss()
                    } else {
                        errorText = "PIN must be 4–8 digits."
                    }
                }
                PinManageMode.REMOVE -> {
                    onRemovePin()
                    busy = false
                    haptics.confirm()
                    onDismiss()
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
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
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Applies to all Focus-limited apps. Separate from your phone lock screen PIN.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (mode == PinManageMode.CHANGE || mode == PinManageMode.REMOVE) {
                        OutlinedTextField(
                            value = currentPin,
                            onValueChange = { raw ->
                                if (raw.length <= 8 && raw.all { it in '0'..'9' }) {
                                    currentPin = raw
                                    errorText = null
                                }
                            },
                            singleLine = true,
                            label = { Text("Current PIN") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.NumberPassword,
                                imeAction = if (mode == PinManageMode.REMOVE) ImeAction.Done else ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { if (mode == PinManageMode.REMOVE) submit() }
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (mode == PinManageMode.SET || mode == PinManageMode.CHANGE) {
                        OutlinedTextField(
                            value = newPin,
                            onValueChange = { raw ->
                                if (raw.length <= 8 && raw.all { it in '0'..'9' }) {
                                    newPin = raw
                                    errorText = null
                                }
                            },
                            singleLine = true,
                            label = { Text("New PIN (4–8 digits)") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.NumberPassword,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = confirmPin,
                            onValueChange = { raw ->
                                if (raw.length <= 8 && raw.all { it in '0'..'9' }) {
                                    confirmPin = raw
                                    errorText = null
                                }
                            },
                            singleLine = true,
                            label = { Text("Confirm PIN") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.NumberPassword,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { submit() }),
                            isError = confirmPin.isNotEmpty() && newPin != confirmPin,
                            supportingText = if (confirmPin.isNotEmpty() && newPin != confirmPin) {
                                { Text("PINs do not match") }
                            } else null,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (errorText != null) {
                        Text(
                            text = errorText.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
                    ) {
                        OutlinedButton(onClick = onDismiss) {
                            Text("Cancel")
                        }
                        Button(
                            enabled = !busy && canSubmit,
                            colors = if (mode == PinManageMode.REMOVE) {
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                )
                            } else {
                                ButtonDefaults.buttonColors()
                            },
                            onClick = { submit() }
                        ) {
                            Text(
                                when (mode) {
                                    PinManageMode.REMOVE -> "Remove PIN"
                                    else -> "Save PIN"
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
