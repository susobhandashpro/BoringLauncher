package com.susobhandash.boringlauncher.ui.widgets

import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.susobhandash.boringlauncher.data.widgets.LauncherWidgetHost
import com.susobhandash.boringlauncher.ui.home.DraggablePlacementBox
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens

/**
 * Hosts a bound 3rd-party or system Android widget inside Compose, syncing dp size
 * and forwarding long-press / drag gestures cleanly via Compose PointerEventPass.Initial.
 */
@Composable
fun HostedAppWidgetCard(
    appWidgetId: Int,
    widgetHost: LauncherWidgetHost,
    inMoveMode: Boolean,
    isMoveSource: Boolean,
    dragAndMenuEnabled: Boolean,
    transparentBackground: Boolean = false,
    useThemedBackground: Boolean = false,
    onHoldArmed: (Boolean) -> Unit = {},
    onHoldStart: () -> Unit = {},
    onHoldEndWithoutDrag: () -> Unit = {},
    onMoveSelect: () -> Unit,
    onLongPress: () -> Unit = {},
    onDragStart: (rawX: Float, rawY: Float) -> Unit,
    onDragMove: (rawX: Float, rawY: Float) -> Unit,
    onDragEnd: (rawX: Float, rawY: Float) -> Unit,
    onDragCancel: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = BoringThemeTokens.surfaces
    val providerInfo = remember(appWidgetId) { widgetHost.getAppWidgetInfo(appWidgetId) }

    val shape = RoundedCornerShape(22.dp)
    if (providerInfo == null) {
        Surface(
            shape = shape,
            color = tokens.cardContainer,
            border = BorderStroke(
                width = if (isMoveSource) 2.dp else 1.dp,
                color = if (isMoveSource) MaterialTheme.colorScheme.primary else tokens.cardBorder
            ),
            modifier = modifier
                .clip(shape)
                .clickable(onClick = if (inMoveMode) onMoveSelect else onLongPress)
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Widget unavailable",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedOnOverlay
                )
            }
        }
        return
    }

    val hostView = remember(appWidgetId, providerInfo, transparentBackground) {
        widgetHost.createHostView(context, appWidgetId, providerInfo)
    }

    val widgetContent: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit = {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val widthDp = maxWidth.value
            val heightDp = maxHeight.value

            LaunchedEffect(hostView, widthDp, heightDp, dragAndMenuEnabled, transparentBackground) {
                hostView.dragAndMenuEnabled = dragAndMenuEnabled
                hostView.onWidgetLongPress = onLongPress
                hostView.onWidgetDragStart = onDragStart
                hostView.onWidgetDragMove = onDragMove
                hostView.onWidgetDragEnd = onDragEnd
                widgetHost.updateWidgetSize(hostView, widthDp, heightDp)
                if (transparentBackground) {
                    hostView.post { clearWidgetContainerBackgrounds(hostView, depth = 0) }
                }
            }

            DraggablePlacementBox(
                enabled = dragAndMenuEnabled && !inMoveMode,
                placementKey = appWidgetId,
                onHoldArmed = { armed ->
                    hostView.suppressChildClicks = armed
                    onHoldArmed(armed)
                },
                onHoldStart = onHoldStart,
                onHoldEndWithoutDrag = onHoldEndWithoutDrag,
                onLongPress = onLongPress,
                onDragStart = { pos -> onDragStart(pos.x, pos.y) },
                onDragMove = { pos -> onDragMove(pos.x, pos.y) },
                onDragEnd = { pos -> onDragEnd(pos.x, pos.y) },
                onDragCancel = onDragCancel,
                modifier = Modifier.fillMaxSize()
            ) {
                key(appWidgetId, providerInfo, transparentBackground) {
                    AndroidView(
                        factory = { hostView },
                        update = { view ->
                            view.dragAndMenuEnabled = dragAndMenuEnabled
                            view.onWidgetLongPress = onLongPress
                            view.onWidgetDragStart = onDragStart
                            view.onWidgetDragMove = onDragMove
                            view.onWidgetDragEnd = onDragEnd
                            view.setPadding(0, 0, 0, 0)
                            widgetHost.updateWidgetSize(view, widthDp, heightDp)
                            if (transparentBackground) {
                                view.post { clearWidgetContainerBackgrounds(view, depth = 0) }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            if (inMoveMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(onClick = onMoveSelect)
                )
            }
        }
    }

    if (transparentBackground && useThemedBackground) {
        ThemeWidgetSurface(
            transparentBackground = false,
            isMoveSource = isMoveSource,
            shape = shape,
            modifier = modifier,
            content = widgetContent
        )
    } else {
        Box(
            modifier = modifier
                .clip(shape)
                .then(
                    if (isMoveSource) {
                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
                    } else {
                        Modifier
                    }
                ),
            content = widgetContent
        )
    }
}

private fun clearWidgetContainerBackgrounds(view: View, depth: Int) {
    view.background = null
    if (depth >= 2) return
    if (view is ViewGroup) {
        for (i in 0 until view.childCount) {
            val child = view.getChildAt(i)
            if (child is ViewGroup) {
                clearWidgetContainerBackgrounds(child, depth + 1)
            }
        }
    }
}
