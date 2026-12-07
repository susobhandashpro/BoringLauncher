package com.susobhandash.boringlauncher.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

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
fun overlayFilterChipColors(ink: Color): SelectableChipColors {
    val inkIsLight = ink.luminance() > 0.5f
    val inactiveContainer = if (inkIsLight) Color(0x5212161E) else Color(0x88FFFFFF)
    return FilterChipDefaults.filterChipColors(
        containerColor = inactiveContainer,
        labelColor = ink.copy(alpha = 0.94f),
        iconColor = ink.copy(alpha = 0.90f),
        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
        selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer
    )
}

@Composable
fun overlayFilterChipBorder(
    selected: Boolean,
    ink: Color,
    enabled: Boolean = true
): BorderStroke {
    return FilterChipDefaults.filterChipBorder(
        enabled = enabled,
        selected = selected,
        borderColor = ink.copy(alpha = 0.42f),
        selectedBorderColor = Color.Transparent,
        borderWidth = 1.dp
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
