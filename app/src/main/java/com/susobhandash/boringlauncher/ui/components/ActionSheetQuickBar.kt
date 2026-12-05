package com.susobhandash.boringlauncher.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.susobhandash.boringlauncher.ui.theme.rememberExpressivePressShape
import com.susobhandash.boringlauncher.ui.theme.tactilePressScale
import kotlinx.coroutines.delay

data class QuickBarAction(
    val icon: ImageVector,
    val label: String,
    val enabled: Boolean = true,
    val destructive: Boolean = false,
    val onClick: () -> Unit
)

/**
 * Fixed-position top 4-action bar shared across App, Folder, and Widget sheets
 * so positioning/resize/edit/remove actions stay consistent for muscle memory.
 */
@Composable
fun ActionSheetQuickBar(
    actions: List<QuickBarAction>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        actions.forEachIndexed { index, action ->
            val containerColor = when {
                !action.enabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
                action.destructive -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            }
            val contentColor = when {
                !action.enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f)
                action.destructive -> MaterialTheme.colorScheme.onErrorContainer
                else -> MaterialTheme.colorScheme.onSurface
            }

            val interactionSource = remember { MutableInteractionSource() }
            val tileShape = rememberExpressivePressShape(
                interactionSource = interactionSource,
                restingCorner = 16.dp,
                pressedCorner = 10.dp
            )
            val enterProgress = remember { Animatable(0f) }
            LaunchedEffect(Unit) {
                delay(index * 28L)
                enterProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }

            Surface(
                shape = tileShape,
                color = containerColor,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer {
                        val s = 0.86f + 0.14f * enterProgress.value
                        scaleX = s
                        scaleY = s
                        alpha = enterProgress.value.coerceIn(0f, 1f)
                    }
                    .tactilePressScale(interactionSource, pressedScale = 0.94f)
                    .clip(tileShape)
                    .clickable(
                        enabled = action.enabled,
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = action.onClick
                    )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 11.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = action.icon,
                        contentDescription = action.label,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = action.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
