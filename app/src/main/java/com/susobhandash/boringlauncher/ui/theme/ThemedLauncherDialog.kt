package com.susobhandash.boringlauncher.ui.theme

import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.susobhandash.boringlauncher.core.model.SurfaceStyle
import kotlin.math.roundToInt

/**
 * Shared themed modal dialog styled cleanly according to the user's active SurfaceStyle
 * (Minimalist, flat Material, Fluid Expressive spring, or Milky Frosted glass).
 */
@Composable
fun ThemedLauncherDialog(
    title: String,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = BoringThemeTokens.surfaces
    val brushes = rememberSurfaceBrushes(tokens)
    val isFlatMaterial = tokens.style == SurfaceStyle.MATERIAL
    val isExpressive = tokens.style == SurfaceStyle.FLUID_EXPRESSIVE
    val cornerDp = if (isFlatMaterial) 22.dp else 28.dp
    val dialogShape = RoundedCornerShape(cornerDp)

    val enterScale = remember { Animatable(if (isFlatMaterial) 0.96f else 0.88f) }
    LaunchedEffect(Unit) {
        enterScale.animateTo(
            targetValue = 1f,
            animationSpec = if (isFlatMaterial) {
                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
            } else {
                spring(
                    dampingRatio = if (isExpressive) Spring.DampingRatioLowBouncy else Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        val blurPx = with(LocalDensity.current) { 22.dp.toPx().roundToInt() }
        LaunchedEffect(dialogWindow, tokens.style) {
            runCatching {
                dialogWindow?.let { win ->
                    if (tokens.style == SurfaceStyle.FROSTED) {
                        win.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                        win.attributes = win.attributes.apply { blurBehindRadius = blurPx }
                    } else {
                        win.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (tokens.style == SurfaceStyle.FROSTED) {
                        Color(0x281B2434)
                    } else {
                        Color.Black.copy(alpha = 0.45f)
                    }
                )
                .imePadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 22.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = dialogShape,
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .graphicsLayer {
                        scaleX = enterScale.value
                        scaleY = enterScale.value
                    }
                    .clip(dialogShape)
                    .background(brushes.cardFill)
                    .border(1.dp, brushes.cardBorder, dialogShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                ProvideFrostedSurfaceContrast(BoringThemeTokens.frostedGlobalPlan) {
                    val dialogTokens = BoringThemeTokens.surfaces
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                color = dialogTokens.contentOnOverlay,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = dialogTokens.mutedOnOverlay
                                )
                            }
                        }

                        content()
                    }
                }
            }
        }
    }
}

@Composable
fun ThemedActionPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = false,
    destructive: Boolean = false,
    outlinedConfirm: Boolean = false
) {
    val tokens = BoringThemeTokens.surfaces
    val interactionSource = remember { MutableInteractionSource() }
    val shape = rememberExpressivePressShape(
        interactionSource = interactionSource,
        restingCorner = 16.dp,
        pressedCorner = 10.dp
    )

    val controls = launcherControlColors()
    val containerColor = when {
        !enabled -> controls.inactive
        destructive -> MaterialTheme.colorScheme.errorContainer
        primary -> MaterialTheme.colorScheme.primary
        outlinedConfirm -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        else -> controls.inactive
    }
    val contentColor = when {
        !enabled -> controls.onInactive.copy(alpha = 0.38f)
        destructive -> MaterialTheme.colorScheme.onErrorContainer
        primary -> MaterialTheme.colorScheme.onPrimary
        outlinedConfirm -> controls.onInactive
        else -> controls.onInactive
    }
    val borderStroke = when {
        primary || destructive -> null
        outlinedConfirm -> BorderStroke(
            width = 1.2.dp,
            color = if (enabled) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
            } else {
                controls.border.copy(alpha = 0.45f)
            }
        )
        else -> BorderStroke(1.dp, controls.border)
    }

    Surface(
        shape = shape,
        color = containerColor,
        border = borderStroke,
        modifier = modifier
            .tactilePressScale(interactionSource, pressedScale = 0.94f)
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                fontWeight = if (primary || destructive || outlinedConfirm) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}
