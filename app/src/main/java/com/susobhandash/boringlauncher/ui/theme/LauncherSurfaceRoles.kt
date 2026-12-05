package com.susobhandash.boringlauncher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Three shared roles: glass panels (surface brushes), quiet controls, selected controls.
 * Ink belongs to its container; inactive is not disabled. Typography has no drop shadow.
 */
@Immutable
data class LauncherControlColors(
    val inactive: Color, val onInactive: Color, val secondary: Color, val border: Color,
    val selected: Color, val onSelected: Color, val field: Color
)

@Composable
fun launcherControlColors(): LauncherControlColors {
    val scheme = MaterialTheme.colorScheme
    return LauncherControlColors(
        inactive = scheme.surfaceContainerHigh.copy(alpha = 0.72f),
        onInactive = scheme.onSurface,
        secondary = scheme.onSurfaceVariant,
        border = scheme.outlineVariant.copy(alpha = 0.65f),
        selected = scheme.primary,
        onSelected = scheme.onPrimary,
        field = scheme.surfaceContainerHigh.copy(alpha = 0.94f)
    )
}

@Composable
fun launcherTextFieldColors(): TextFieldColors {
    val c = launcherControlColors()
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = c.field, unfocusedContainerColor = c.field,
        focusedTextColor = c.onInactive, unfocusedTextColor = c.onInactive,
        focusedPlaceholderColor = c.secondary, unfocusedPlaceholderColor = c.secondary,
        focusedLeadingIconColor = c.secondary, unfocusedLeadingIconColor = c.secondary,
        focusedTrailingIconColor = c.secondary, unfocusedTrailingIconColor = c.secondary,
        focusedLabelColor = c.onInactive, unfocusedLabelColor = c.secondary,
        focusedBorderColor = c.selected, unfocusedBorderColor = c.border,
        cursorColor = c.selected
    )
}
