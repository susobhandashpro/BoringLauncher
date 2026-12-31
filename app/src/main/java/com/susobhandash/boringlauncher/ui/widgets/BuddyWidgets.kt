package com.susobhandash.boringlauncher.ui.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics
import com.susobhandash.utilities.buddy.engine.BuddyPersonalityEngine
import com.susobhandash.utilities.buddy.model.BuddyThemeSpec
import com.susobhandash.utilities.buddy.ui.BuddyPlayfieldSurface
import kotlin.math.abs
import kotlin.math.roundToInt

data class BuddyPlaygroundConfig(
    val transparentBackground: Boolean = false
) {
    fun toJson(): String = FlatWidgetJson.encode(transparentBackground, "v1")

    companion object {
        fun parse(raw: String?): BuddyPlaygroundConfig =
            BuddyPlaygroundConfig(transparentBackground = FlatWidgetJson.readTransparentBg(raw))
    }
}

@Composable
fun rememberBuddyThemeSpec(): BuddyThemeSpec {
    val tokens = BoringThemeTokens.surfaces
    val reducedEffects = BoringThemeTokens.reducedEffects
    val accent = MaterialTheme.colorScheme.primary
    val isDark = tokens.cardContainer.luminance() < 0.45f
    return BuddyThemeSpec(
        contentColor = tokens.contentOnOverlay,
        mutedContentColor = tokens.mutedOnOverlay,
        accentColor = accent,
        badgeContainerColor = tokens.badgeContainer,
        badgeContentColor = tokens.badgeContent,
        isDarkSurface = isDark,
        reducedEffects = reducedEffects
    )
}

/**
 * Built-in interactive **Buddy Playground** Home/Stack widget matching BoringLauncher surfaces.
 */
@Composable
fun BuddyPlaygroundWidgetCard(
    config: BuddyPlaygroundConfig,
    isMoveSource: Boolean,
    modifier: Modifier = Modifier,
    inMoveMode: Boolean = false,
    onMoveSelect: () -> Unit = {}
) {
    val haptics = rememberBoringHaptics()
    ThemeWidgetSurface(
        transparentBackground = config.transparentBackground,
        isMoveSource = isMoveSource,
        modifier = modifier
    ) {
        val spec = rememberBuddyThemeSpec()
        BuddyPlayfieldSurface(
            themeSpec = spec,
            inMoveMode = inMoveMode,
            onMoveSelect = onMoveSelect,
            onFeedbackHaptic = { strong -> if (strong) haptics.confirm() else haptics.tap() },
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp)
        )
    }
}

/**
 * Shared Buddy size control synchronized across both `BUDDY_PLAYGROUND` widget and Home free-roam.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BuddySizeControl(
    sizeScale: Float,
    onSizeScaleChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberBoringHaptics()
    val percent = (BuddyPersonalityEngine.clampSizeScale(sizeScale) * 100f).roundToInt()
    val minPct = (BuddyPersonalityEngine.MIN_SIZE_SCALE * 100f).roundToInt()
    val maxPct = (BuddyPersonalityEngine.MAX_SIZE_SCALE * 100f).roundToInt()
    val approxDp = (BuddyPersonalityEngine.BASE_SPRITE_DP * sizeScale).roundToInt()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Buddy Size ($approxDp dp)",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Applies identically to the widget and free-roam overlay",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        val nextPct = (percent - 5).coerceAtLeast(minPct)
                        if (nextPct == minPct) haptics.confirm() else haptics.tick()
                        onSizeScaleChange(nextPct / 100f)
                    },
                    enabled = percent > minPct
                ) {
                    Icon(Icons.Outlined.Remove, contentDescription = "Decrease Buddy size")
                }
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(
                    onClick = {
                        val nextPct = (percent + 5).coerceAtMost(maxPct)
                        if (nextPct == maxPct) haptics.confirm() else haptics.tick()
                        onSizeScaleChange(nextPct / 100f)
                    },
                    enabled = percent < maxPct
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Increase Buddy size")
                }
            }
        }

        val presets = listOf(0.80f to "80%", 1.00f to "100%", 1.25f to "125%", 1.50f to "150%")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            presets.forEach { (presetScale, label) ->
                FilterChip(
                    selected = abs(sizeScale - presetScale) < 0.03f,
                    onClick = {
                        haptics.tap()
                        onSizeScaleChange(presetScale)
                    },
                    label = { Text(label) }
                )
            }
        }
    }
}
