package com.susobhandash.boringlauncher.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.susobhandash.boringlauncher.core.model.GridSpec
import com.susobhandash.boringlauncher.data.db.HomePlacementEntity
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

/**
 * Wraps a placed Home/Dock item so:
 * - Fast taps pass cleanly to child buttons/icons
 * - Holding without dragging triggers [onLongPress]
 * - Holding and dragging picks up the item for live drag-and-drop
 */
@Composable
fun DraggablePlacementBox(
    enabled: Boolean,
    placementKey: Any,
    onHoldArmed: (Boolean) -> Unit = {},
    onHoldStart: () -> Unit = {},
    onHoldEndWithoutDrag: () -> Unit = {},
    onLongPress: () -> Unit = {},
    onDragStart: (windowPos: Offset) -> Unit,
    onDragMove: (windowPos: Offset) -> Unit,
    onDragEnd: (windowPos: Offset) -> Unit,
    onDragCancel: () -> Unit = {},
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val haptic = rememberBoringHaptics()
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val latestHoldArmed by rememberUpdatedState(onHoldArmed)
    val latestHoldStart by rememberUpdatedState(onHoldStart)
    val latestHoldEndWithoutDrag by rememberUpdatedState(onHoldEndWithoutDrag)
    val latestLongPress by rememberUpdatedState(onLongPress)
    val latestDragStart by rememberUpdatedState(onDragStart)
    val latestDragMove by rememberUpdatedState(onDragMove)
    val latestDragEnd by rememberUpdatedState(onDragEnd)
    val latestDragCancel by rememberUpdatedState(onDragCancel)

    Box(
        modifier = modifier
            .onGloballyPositioned { coords = it }
            .pointerInput(enabled, placementKey) {
                if (!enabled) return@pointerInput
                val touchSlop = viewConfiguration.touchSlop
                val dragStartSlop = (touchSlop * 0.85f).coerceAtLeast(10f)
                val longPressTimeout = viewConfiguration.longPressTimeoutMillis

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val downPos = down.position
                    val pointerId = down.id
                    var abortedBeforeLongPress = false

                    val timedOut = withTimeoutOrNull(longPressTimeout) {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) {
                                abortedBeforeLongPress = true
                                break
                            }
                            if ((change.position - downPos).getDistance() > touchSlop) {
                                abortedBeforeLongPress = true
                                break
                            }
                        }
                        false
                    } ?: true

                    if (abortedBeforeLongPress || !timedOut) return@awaitEachGesture

                    haptic.longPress()
                    latestHoldArmed(true)
                    latestHoldStart()
                    var dragging = false
                    var completed = false
                    var lastPos = downPos
                    var lastWinPos = coords?.takeIf { it.isAttached }?.localToWindow(downPos) ?: downPos

                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == pointerId }
                            if (change == null) {
                                if (dragging) latestDragCancel() else latestHoldEndWithoutDrag()
                                completed = true
                                break
                            }

                            lastPos = change.position
                            val resolvedWin = coords?.takeIf { it.isAttached }?.localToWindow(lastPos)
                            if (resolvedWin != null) {
                                lastWinPos = resolvedWin
                            }

                            // Consume ALL events after long-press fires so HorizontalPager and child
                            // clickables/AndroidViews never steal the drag or fire an accidental click on lift.
                            change.consume()

                            if (!change.pressed) {
                                completed = true
                                if (dragging) {
                                    latestDragEnd(lastWinPos)
                                } else {
                                    latestHoldEndWithoutDrag()
                                    latestLongPress()
                                }
                                break
                            }

                            if (!dragging && (change.position - downPos).getDistance() > dragStartSlop) {
                                dragging = true
                                latestDragStart(lastWinPos)
                            } else if (dragging) {
                                latestDragMove(lastWinPos)
                            }
                        }
                    } finally {
                        if (!completed) {
                            if (dragging) latestDragCancel() else latestHoldEndWithoutDrag()
                        }
                        latestHoldArmed(false)
                    }
                }
            }
    ) {
        content()
    }
}

/**
 * Overlay frame with draggable Top, Bottom, Left, and Right edge handles
 * for live cell-snapping resizing of folders and widgets on the home grid.
 */
@Composable
fun EdgeResizeOverlay(
    placement: HomePlacementEntity,
    grid: GridSpec,
    cellStepWidthPx: Float,
    cellStepHeightPx: Float,
    minCols: Int = 1,
    maxCols: Int = grid.columns,
    minRows: Int = 1,
    maxRows: Int = grid.rows,
    onResizeBounds: (newCol: Int, newRow: Int, newSpanCols: Int, newSpanRows: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = rememberBoringHaptics()
    val currentPlacement by rememberUpdatedState(placement)
    val latestResize by rememberUpdatedState(onResizeBounds)
    val borderColor = MaterialTheme.colorScheme.primary
    val safeMinCols = minCols.coerceIn(1, grid.columns)
    val safeMaxCols = maxCols.coerceIn(safeMinCols, grid.columns)
    val safeMinRows = minRows.coerceIn(1, grid.rows)
    val safeMaxRows = maxRows.coerceIn(safeMinRows, grid.rows)
    val canResizeHoriz = safeMaxCols > safeMinCols || placement.spanCols !in safeMinCols..safeMaxCols
    val canResizeVert = safeMaxRows > safeMinRows || placement.spanRows !in safeMinRows..safeMaxRows
    val enterScale = remember(placement.id) { Animatable(0.92f) }
    LaunchedEffect(placement.id) {
        enterScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = enterScale.value
                scaleY = enterScale.value
            }
            .border(2.dp, borderColor, RoundedCornerShape(22.dp))
    ) {
        if (canResizeHoriz) {
            // Right edge handle
            EdgeDragHandle(
                isHorizontal = false,
                modifier = Modifier.align(Alignment.CenterEnd),
                stepPx = cellStepWidthPx,
                onStep = { stepDelta ->
                    val p = currentPlacement
                    val maxAllowedCols = minOf(safeMaxCols, grid.columns - p.column).coerceAtLeast(1)
                    val minAllowedCols = minOf(safeMinCols, maxAllowedCols)
                    val nextCols = (p.spanCols + stepDelta).coerceIn(minAllowedCols, maxAllowedCols)
                    if (nextCols != p.spanCols) {
                        haptic.dragTick()
                        latestResize(p.column, p.row, nextCols, p.spanRows)
                    }
                }
            )

            // Left edge handle
            EdgeDragHandle(
                isHorizontal = false,
                modifier = Modifier.align(Alignment.CenterStart),
                stepPx = cellStepWidthPx,
                onStep = { stepDelta ->
                    val p = currentPlacement
                    val rightEdge = p.column + p.spanCols
                    val minColAllowed = (rightEdge - safeMaxCols).coerceAtLeast(0)
                    val maxColAllowed = (rightEdge - safeMinCols).coerceIn(minColAllowed, (rightEdge - 1).coerceAtLeast(0))
                    val nextCol = (p.column + stepDelta).coerceIn(minColAllowed, maxColAllowed)
                    val nextCols = rightEdge - nextCol
                    if (nextCol != p.column || nextCols != p.spanCols) {
                        haptic.dragTick()
                        latestResize(nextCol, p.row, nextCols, p.spanRows)
                    }
                }
            )
        }

        if (canResizeVert) {
            // Bottom edge handle
            EdgeDragHandle(
                isHorizontal = true,
                modifier = Modifier.align(Alignment.BottomCenter),
                stepPx = cellStepHeightPx,
                onStep = { stepDelta ->
                    val p = currentPlacement
                    val maxAllowedRows = minOf(safeMaxRows, grid.rows - p.row).coerceAtLeast(1)
                    val minAllowedRows = minOf(safeMinRows, maxAllowedRows)
                    val nextRows = (p.spanRows + stepDelta).coerceIn(minAllowedRows, maxAllowedRows)
                    if (nextRows != p.spanRows) {
                        haptic.dragTick()
                        latestResize(p.column, p.row, p.spanCols, nextRows)
                    }
                }
            )

            // Top edge handle
            EdgeDragHandle(
                isHorizontal = true,
                modifier = Modifier.align(Alignment.TopCenter),
                stepPx = cellStepHeightPx,
                onStep = { stepDelta ->
                    val p = currentPlacement
                    val bottomEdge = p.row + p.spanRows
                    val minRowAllowed = (bottomEdge - safeMaxRows).coerceAtLeast(0)
                    val maxRowAllowed = (bottomEdge - safeMinRows).coerceIn(minRowAllowed, (bottomEdge - 1).coerceAtLeast(0))
                    val nextRow = (p.row + stepDelta).coerceIn(minRowAllowed, maxRowAllowed)
                    val nextRows = bottomEdge - nextRow
                    if (nextRow != p.row || nextRows != p.spanRows) {
                        haptic.dragTick()
                        latestResize(p.column, nextRow, p.spanCols, nextRows)
                    }
                }
            )
        }
    }
}

@Composable
private fun EdgeDragHandle(
    isHorizontal: Boolean,
    stepPx: Float,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var accumulated by remember { mutableFloatStateOf(0f) }
    val handleSizeW: Dp = if (isHorizontal) 44.dp else 28.dp
    val handleSizeH: Dp = if (isHorizontal) 28.dp else 44.dp
    val pillW: Dp = if (isHorizontal) 24.dp else 6.dp
    val pillH: Dp = if (isHorizontal) 6.dp else 24.dp

    Box(
        modifier = modifier
            .size(width = handleSizeW, height = handleSizeH)
            .pointerInput(stepPx) {
                detectDragGestures(
                    onDragStart = { accumulated = 0f },
                    onDragEnd = { accumulated = 0f },
                    onDragCancel = { accumulated = 0f },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        if (stepPx <= 1f) return@detectDragGestures
                        val delta = if (isHorizontal) dragAmount.y else dragAmount.x
                        accumulated += delta
                        val steps = (accumulated / (stepPx * 0.75f)).roundToInt()
                        if (steps != 0) {
                            accumulated -= steps * (stepPx * 0.75f)
                            onStep(steps)
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onPrimary),
            modifier = Modifier
                .width(pillW)
                .height(pillH)
                .clip(CircleShape)
        ) {}
    }
}

sealed interface DragDropTarget {
    data class HomeCell(
        val pageIndex: Int,
        val column: Int,
        val row: Int,
        val spanCols: Int = 1,
        val spanRows: Int = 1
    ) : DragDropTarget
    data class DockSlot(val slot: Int) : DragDropTarget
}

/**
 * Resolves window coordinates during a drag operation to either a Home grid cell (snapped with full multi-cell span)
 * or a Dock slot.
 */
object DropTargetSolver {

    fun resolveTarget(
        windowPos: Offset,
        homeGridBounds: Rect?,
        dockBounds: Rect?,
        grid: GridSpec,
        currentPage: Int,
        allowDock: Boolean,
        spanCols: Int = 1,
        spanRows: Int = 1,
        grabColOffset: Int = 0,
        grabRowOffset: Int = 0
    ): DragDropTarget? {
        val safeSpanCols = spanCols.coerceIn(1, grid.columns)
        val safeSpanRows = spanRows.coerceIn(1, grid.rows)

        if (allowDock && safeSpanCols == 1 && safeSpanRows == 1 &&
            dockBounds != null && dockBounds.contains(windowPos)
        ) {
            val relX = ((windowPos.x - dockBounds.left) / dockBounds.width.coerceAtLeast(1f))
                .coerceIn(0f, 0.999f)
            val slot = (relX * grid.dockCapacity).toInt().coerceIn(0, grid.dockCapacity - 1)
            return DragDropTarget.DockSlot(slot)
        }

        val softMarginPx = 64f
        if (homeGridBounds != null &&
            windowPos.x in (homeGridBounds.left - softMarginPx)..(homeGridBounds.right + softMarginPx) &&
            windowPos.y in (homeGridBounds.top - softMarginPx)..(homeGridBounds.bottom + softMarginPx)
        ) {
            val relX = ((windowPos.x - homeGridBounds.left) / homeGridBounds.width.coerceAtLeast(1f))
                .coerceIn(0f, 0.999f)
            val relY = ((windowPos.y - homeGridBounds.top) / homeGridBounds.height.coerceAtLeast(1f))
                .coerceIn(0f, 0.999f)
            val pointerCol = (relX * grid.columns).toInt().coerceIn(0, grid.columns - 1)
            val pointerRow = (relY * grid.rows).toInt().coerceIn(0, grid.rows - 1)
            val maxAnchorCol = (grid.columns - safeSpanCols).coerceAtLeast(0)
            val maxAnchorRow = (grid.rows - safeSpanRows).coerceAtLeast(0)
            val anchorCol = (pointerCol - grabColOffset.coerceIn(0, safeSpanCols - 1)).coerceIn(0, maxAnchorCol)
            val anchorRow = (pointerRow - grabRowOffset.coerceIn(0, safeSpanRows - 1)).coerceIn(0, maxAnchorRow)
            return DragDropTarget.HomeCell(
                pageIndex = currentPage,
                column = anchorCol,
                row = anchorRow,
                spanCols = safeSpanCols,
                spanRows = safeSpanRows
            )
        }

        return null
    }
}
