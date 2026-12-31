package com.susobhandash.utilities.buddy.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.susobhandash.utilities.buddy.BuddyExternalSignal
import com.susobhandash.utilities.buddy.BuddyRuntime
import com.susobhandash.utilities.buddy.engine.BuddyPersonalityEngine
import com.susobhandash.utilities.buddy.model.BuddyActionState
import com.susobhandash.utilities.buddy.model.BuddyCoverRect
import com.susobhandash.utilities.buddy.model.BuddyGesture
import com.susobhandash.utilities.buddy.model.BuddyOccasion
import com.susobhandash.utilities.buddy.model.BuddyPlayfieldSnapshot
import com.susobhandash.utilities.buddy.model.BuddySubPose
import com.susobhandash.utilities.buddy.model.BuddyThemeSpec
import com.susobhandash.utilities.buddy.sensors.rememberBuddyShakeEffect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.hypot

/**
 * Shared hoisted state for the Phase B free-roam Home overlay so the behind-widgets layer
 * inside `HomeGridPage` and the front layer above `HorizontalPager` share one live Buddy instance.
 */
@Stable
class BuddyHomeRoamState internal constructor(
    initialSnapshot: BuddyPlayfieldSnapshot
) {
    var snapshot by mutableStateOf(initialSnapshot)
        internal set
    var animClockSec by mutableFloatStateOf(0f)
        internal set
    var spriteDp by mutableStateOf(BuddyPersonalityEngine.BASE_SPRITE_DP.dp)
        internal set
    var occasion by mutableStateOf(BuddyOccasion.NONE)
        internal set
    var visible by mutableStateOf(false)
        internal set

    internal var containerWidthPx by mutableFloatStateOf(0f)
    internal var containerHeightPx by mutableFloatStateOf(0f)
    internal var spritePx by mutableFloatStateOf(0f)
    internal var coverRects by mutableStateOf<List<BuddyCoverRect>>(emptyList())
    internal var lastTapReleasedAtMs = 0L

    fun updatePageGeometry(
        widthPx: Float,
        heightPx: Float,
        minDimDp: Float,
        sizeScale: Float,
        coverRects: List<BuddyCoverRect>,
        densityPxPerDp: Float
    ) {
        containerWidthPx = widthPx
        containerHeightPx = heightPx
        val resolvedDp = BuddyPersonalityEngine.resolveUnifiedSpriteDp(sizeScale, minDimDp)
        spriteDp = resolvedDp.dp
        spritePx = resolvedDp * densityPxPerDp
        this.coverRects = coverRects
    }
}

@Composable
fun rememberBuddyHomeRoamState(
    overlayAllowed: Boolean,
    reducedEffects: Boolean,
    onFeedbackHaptic: (strong: Boolean) -> Unit
): BuddyHomeRoamState {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    BuddyRuntime.ensureLoaded(context)
    val prefs by BuddyRuntime.preferences.collectAsState()
    val policy by BuddyRuntime.policy.collectAsState()
    val externalSignal by BuddyRuntime.signal.collectAsState()

    var lifecycleResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            lifecycleResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val state = remember {
        val now = System.currentTimeMillis()
        BuddyHomeRoamState(
            BuddyPlayfieldSnapshot(
                stateStartedAtMs = now,
                lastInteractionAtMs = now,
                coffeeTotalCount = externalSignal.coffeeTotalCount
            )
        )
    }

    val active = overlayAllowed && prefs.enabled && prefs.homeOverlayEnabled && policy.regularModeActive && lifecycleResumed
    val effectiveReduced = reducedEffects || policy.reducedEffects
    state.visible = active
    state.occasion = remember(prefs, state.snapshot.stepCounter) {
        BuddyPersonalityEngine.resolveActiveOccasion(prefs, LocalDate.now())
    }

    var lastHandledSeq by remember {
        val ageMs = System.currentTimeMillis() - externalSignal.timestampMs
        val replayInitial = when (externalSignal.type) {
            BuddyExternalSignal.SignalType.COFFEE_INCREMENTED,
            BuddyExternalSignal.SignalType.COFFEE_DECREMENTED -> ageMs < 4_500L
            BuddyExternalSignal.SignalType.FORCE_PEEK -> ageMs < 6_000L
            else -> false
        }
        mutableLongStateOf(if (replayInitial) externalSignal.seq - 1L else externalSignal.seq)
    }
    LaunchedEffect(externalSignal.seq) {
        if (externalSignal.seq != lastHandledSeq) {
            lastHandledSeq = externalSignal.seq
            if (externalSignal.type == BuddyExternalSignal.SignalType.FORCE_PEEK &&
                (state.containerWidthPx <= 0f || state.containerHeightPx <= 0f || state.spritePx <= 0f)
            ) {
                snapshotFlow {
                    state.containerWidthPx > 0f && state.containerHeightPx > 0f && state.spritePx > 0f
                }.first { it }
            }
            val now = System.currentTimeMillis()
            state.snapshot = when (externalSignal.type) {
                BuddyExternalSignal.SignalType.COFFEE_INCREMENTED -> {
                    onFeedbackHaptic(true)
                    BuddyPersonalityEngine.onCoffeeChanged(state.snapshot, externalSignal.coffeeTotalCount, true, now)
                }
                BuddyExternalSignal.SignalType.COFFEE_DECREMENTED -> {
                    onFeedbackHaptic(false)
                    BuddyPersonalityEngine.onCoffeeChanged(state.snapshot, externalSignal.coffeeTotalCount, false, now)
                }
                BuddyExternalSignal.SignalType.APP_LAUNCHED -> {
                    BuddyPersonalityEngine.onAppLaunched(state.snapshot, prefs, now)
                }
                BuddyExternalSignal.SignalType.FORCE_PEEK -> {
                    onFeedbackHaptic(true)
                    BuddyPersonalityEngine.onForceHideAndPeek(
                        current = state.snapshot,
                        coverRects = state.coverRects,
                        containerWidthPx = state.containerWidthPx,
                        containerHeightPx = state.containerHeightPx,
                        spritePx = state.spritePx,
                        nowMs = now
                    )
                }
                BuddyExternalSignal.SignalType.NONE -> state.snapshot
            }
        }
    }

    rememberBuddyShakeEffect(enabled = active && prefs.shakeEnabled) {
        onFeedbackHaptic(true)
        state.snapshot = BuddyPersonalityEngine.reduceGesture(
            state.snapshot,
            BuddyGesture.Shake(System.currentTimeMillis())
        )
    }

    LaunchedEffect(active, prefs.animationFrequency, prefs.behaviorMode, effectiveReduced) {
        if (!active) return@LaunchedEffect
        var lastFrameNs = 0L
        var accumStepSec = 0f
        while (isActive) {
            withFrameNanos { frameNs ->
                if (lastFrameNs == 0L) {
                    lastFrameNs = frameNs
                    return@withFrameNanos
                }
                val dt = ((frameNs - lastFrameNs) / 1_000_000_000f).coerceIn(0f, 0.08f)
                lastFrameNs = frameNs
                if (!effectiveReduced) {
                    state.animClockSec += dt
                }
                accumStepSec += dt
                val minStep = if (effectiveReduced) 0.35f else 0.016f
                if (accumStepSec >= minStep) {
                    state.snapshot = BuddyPersonalityEngine.stepSimulation(
                        current = state.snapshot,
                        prefs = prefs,
                        nowMs = System.currentTimeMillis(),
                        deltaSec = accumStepSec,
                        localDateTime = LocalDateTime.now(),
                        coverRects = state.coverRects,
                        containerWidthPx = state.containerWidthPx,
                        containerHeightPx = state.containerHeightPx,
                        spritePx = state.spritePx
                    )
                    accumStepSec = 0f
                }
            }
        }
    }

    return state
}

/**
 * Draws either the behind-widgets peeking layer (inside `HomeGridPage` before widgets/icons)
 * or the front interactive layer (above `HorizontalPager`) backed by [roamState].
 */
@Composable
fun BuddyRoamLayer(
    roamState: BuddyHomeRoamState,
    themeSpec: BuddyThemeSpec,
    isBehindWidgetsLayer: Boolean,
    onFeedbackHaptic: (strong: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!roamState.visible) return
    val shouldDrawHere = if (isBehindWidgetsLayer) {
        roamState.snapshot.isBehindWidgets
    } else {
        !roamState.snapshot.isBehindWidgets
    }
    if (!shouldDrawHere) return

    val wPx = roamState.containerWidthPx
    val hPx = roamState.containerHeightPx
    if (wPx <= 0f || hPx <= 0f) return

    val spriteOffset = computeSpriteOffsetPx(
        containerWidthPx = wPx,
        containerHeightPx = hPx,
        spritePx = roamState.spritePx,
        normX = roamState.snapshot.normX,
        normY = roamState.snapshot.normY
    )

    Box(modifier = modifier.fillMaxSize()) {
        BuddyInteractiveSpriteBox(
            snapshot = roamState.snapshot,
            occasion = roamState.occasion,
            animClockSec = roamState.animClockSec,
            themeSpec = themeSpec,
            spriteDp = roamState.spriteDp,
            spritePx = roamState.spritePx,
            containerWidthPx = wPx,
            containerHeightPx = hPx,
            spriteOffset = spriteOffset,
            inMoveMode = false,
            longPressPickupAllowed = true,
            lastTapReleasedAtMs = roamState.lastTapReleasedAtMs,
            onUpdateLastTapReleasedAtMs = { roamState.lastTapReleasedAtMs = it },
            onMoveSelect = {},
            onGesture = { gesture, strongHaptic ->
                onFeedbackHaptic(strongHaptic)
                roamState.snapshot = BuddyPersonalityEngine.reduceGesture(roamState.snapshot, gesture)
            }
        )
    }
}

/**
 * Interactive **Buddy Playground** surface used inside the `BUDDY_PLAYGROUND` Home/Stack/Shelf widget.
 */
@Composable
fun BuddyPlayfieldSurface(
    themeSpec: BuddyThemeSpec,
    modifier: Modifier = Modifier,
    inMoveMode: Boolean = false,
    onMoveSelect: () -> Unit = {},
    onFeedbackHaptic: (strong: Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current

    BuddyRuntime.ensureLoaded(context)
    val preferences by BuddyRuntime.preferences.collectAsState()
    val policy by BuddyRuntime.policy.collectAsState()
    val externalSignal by BuddyRuntime.signal.collectAsState()

    var lifecycleResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            lifecycleResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val effectiveReduced = themeSpec.reducedEffects || policy.reducedEffects
    val active = preferences.enabled && policy.regularModeActive && lifecycleResumed

    var snapshot by remember {
        val now = System.currentTimeMillis()
        mutableStateOf(
            BuddyPlayfieldSnapshot(
                stateStartedAtMs = now,
                lastInteractionAtMs = now,
                coffeeTotalCount = externalSignal.coffeeTotalCount
            )
        )
    }
    var animClockSec by remember { mutableFloatStateOf(0f) }
    var lastHandledSignalSeq by remember {
        val ageMs = System.currentTimeMillis() - externalSignal.timestampMs
        val replayInitial = when (externalSignal.type) {
            BuddyExternalSignal.SignalType.COFFEE_INCREMENTED,
            BuddyExternalSignal.SignalType.COFFEE_DECREMENTED -> ageMs < 4_500L
            BuddyExternalSignal.SignalType.FORCE_PEEK -> ageMs < 6_000L
            else -> false
        }
        mutableLongStateOf(if (replayInitial) externalSignal.seq - 1L else externalSignal.seq)
    }
    var lastTapReleasedAtMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(externalSignal.seq) {
        if (externalSignal.seq != lastHandledSignalSeq) {
            lastHandledSignalSeq = externalSignal.seq
            val now = System.currentTimeMillis()
            snapshot = when (externalSignal.type) {
                BuddyExternalSignal.SignalType.COFFEE_INCREMENTED -> {
                    onFeedbackHaptic(true)
                    BuddyPersonalityEngine.onCoffeeChanged(snapshot, externalSignal.coffeeTotalCount, true, now)
                }
                BuddyExternalSignal.SignalType.COFFEE_DECREMENTED -> {
                    onFeedbackHaptic(false)
                    BuddyPersonalityEngine.onCoffeeChanged(snapshot, externalSignal.coffeeTotalCount, false, now)
                }
                BuddyExternalSignal.SignalType.APP_LAUNCHED -> {
                    BuddyPersonalityEngine.onAppLaunched(snapshot, preferences, now)
                }
                BuddyExternalSignal.SignalType.FORCE_PEEK -> {
                    onFeedbackHaptic(true)
                    BuddyPersonalityEngine.onForceHideAndPeek(
                        current = snapshot,
                        coverRects = emptyList(),
                        containerWidthPx = 0f,
                        containerHeightPx = 0f,
                        spritePx = 0f,
                        nowMs = now
                    )
                }
                BuddyExternalSignal.SignalType.NONE -> snapshot
            }
        }
    }

    rememberBuddyShakeEffect(enabled = active && preferences.shakeEnabled && !inMoveMode) {
        onFeedbackHaptic(true)
        snapshot = BuddyPersonalityEngine.reduceGesture(
            snapshot,
            BuddyGesture.Shake(System.currentTimeMillis())
        )
    }

    LaunchedEffect(active, preferences.animationFrequency, preferences.behaviorMode, effectiveReduced) {
        if (!active) return@LaunchedEffect
        var lastFrameNs = 0L
        var accumStepSec = 0f
        while (isActive) {
            withFrameNanos { frameNs ->
                if (lastFrameNs == 0L) {
                    lastFrameNs = frameNs
                    return@withFrameNanos
                }
                val dt = ((frameNs - lastFrameNs) / 1_000_000_000f).coerceIn(0f, 0.08f)
                lastFrameNs = frameNs
                if (!effectiveReduced) {
                    animClockSec += dt
                }
                accumStepSec += dt
                val minStep = if (effectiveReduced) 0.35f else 0.016f
                if (accumStepSec >= minStep) {
                    snapshot = BuddyPersonalityEngine.stepSimulation(
                        current = snapshot,
                        prefs = preferences,
                        nowMs = System.currentTimeMillis(),
                        deltaSec = accumStepSec,
                        localDateTime = LocalDateTime.now()
                    )
                    accumStepSec = 0f
                }
            }
        }
    }

    val occasion = remember(preferences, snapshot.stepCounter) {
        BuddyPersonalityEngine.resolveActiveOccasion(preferences, LocalDate.now())
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val boxW = maxWidth
        val boxH = maxHeight
        val boxWPx = with(density) { boxW.toPx() }
        val boxHPx = with(density) { boxH.toPx() }
        val minDimDp = minOf(boxW.value, boxH.value)
        val spriteDp = BuddyPersonalityEngine.resolveUnifiedSpriteDp(preferences.sizeScale, minDimDp).dp
        val spritePx = with(density) { spriteDp.toPx() }

        BuddyOccasionBackdropLayer(
            occasion = occasion,
            animClockSec = animClockSec,
            reducedEffects = effectiveReduced,
            accentColor = themeSpec.accentColor
        )

        val spriteOffset = computeSpriteOffsetPx(
            containerWidthPx = boxWPx,
            containerHeightPx = boxHPx,
            spritePx = spritePx,
            normX = snapshot.normX,
            normY = snapshot.normY
        )

        val backgroundTapModifier = Modifier.pointerInput(inMoveMode, boxWPx, boxHPx, spritePx) {
            detectTapGestures { tapOffset ->
                if (inMoveMode) {
                    onMoveSelect()
                } else {
                    val now = System.currentTimeMillis()
                    val usableW = (boxWPx - spritePx).coerceAtLeast(1f)
                    val usableH = (boxHPx - spritePx).coerceAtLeast(1f)
                    val tx = ((tapOffset.x - spritePx * 0.5f) / usableW)
                        .coerceIn(BuddyPersonalityEngine.MIN_X, BuddyPersonalityEngine.MAX_X)
                    val ty = ((tapOffset.y - spritePx * 0.5f) / usableH)
                        .coerceIn(BuddyPersonalityEngine.MIN_Y, BuddyPersonalityEngine.MAX_Y)
                    if (snapshot.action != BuddyActionState.SLEEP) {
                        onFeedbackHaptic(false)
                        snapshot = snapshot.copy(
                            action = BuddyActionState.WANDER,
                            subPose = BuddySubPose.NONE,
                            targetX = tx,
                            targetY = ty,
                            facingRight = tx >= snapshot.normX,
                            glassesLowered = false,
                            isBehindWidgets = false,
                            speechText = null,
                            stateStartedAtMs = now,
                            stateDurationMs = 4_200L,
                            lastInteractionAtMs = now
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(backgroundTapModifier)
        ) {
            BuddyInteractiveSpriteBox(
                snapshot = snapshot,
                occasion = occasion,
                animClockSec = animClockSec,
                themeSpec = themeSpec,
                spriteDp = spriteDp,
                spritePx = spritePx,
                containerWidthPx = boxWPx,
                containerHeightPx = boxHPx,
                spriteOffset = spriteOffset,
                inMoveMode = inMoveMode,
                longPressPickupAllowed = false,
                lastTapReleasedAtMs = lastTapReleasedAtMs,
                onUpdateLastTapReleasedAtMs = { lastTapReleasedAtMs = it },
                onMoveSelect = onMoveSelect,
                onGesture = { gesture, strongHaptic ->
                    onFeedbackHaptic(strongHaptic)
                    snapshot = BuddyPersonalityEngine.reduceGesture(snapshot, gesture)
                }
            )

            val showCornerCover = snapshot.action == BuddyActionState.MISCHIEF &&
                snapshot.subPose == BuddySubPose.MISCHIEF_HIDE_PEEK
            AnimatedVisibility(
                visible = showCornerCover,
                enter = if (effectiveReduced) fadeIn() else fadeIn() + scaleIn(initialScale = 0.8f),
                exit = if (effectiveReduced) fadeOut() else fadeOut() + scaleOut(targetScale = 0.8f),
                modifier = Modifier.align(
                    if (snapshot.hideCornerRight) Alignment.BottomEnd else Alignment.BottomStart
                )
            ) {
                BuddyInWidgetCornerCover(
                    hideCornerRight = snapshot.hideCornerRight,
                    themeSpec = themeSpec
                )
            }
        }
    }
}

@Composable
private fun BuddyInteractiveSpriteBox(
    snapshot: BuddyPlayfieldSnapshot,
    occasion: BuddyOccasion,
    animClockSec: Float,
    themeSpec: BuddyThemeSpec,
    spriteDp: Dp,
    spritePx: Float,
    containerWidthPx: Float,
    containerHeightPx: Float,
    spriteOffset: androidx.compose.ui.unit.IntOffset,
    inMoveMode: Boolean,
    longPressPickupAllowed: Boolean,
    lastTapReleasedAtMs: Long,
    onUpdateLastTapReleasedAtMs: (Long) -> Unit,
    onMoveSelect: () -> Unit,
    onGesture: (gesture: BuddyGesture, strongHaptic: Boolean) -> Unit
) {
    val gestureModifier = Modifier.pointerInput(
        inMoveMode,
        longPressPickupAllowed,
        containerWidthPx,
        containerHeightPx,
        spritePx
    ) {
        val touchSlop = viewConfiguration.touchSlop
        val doubleTapMs = viewConfiguration.doubleTapTimeoutMillis
        val pickupHoldMs = if (longPressPickupAllowed) viewConfiguration.longPressTimeoutMillis else 220L

        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (inMoveMode) {
                down.consume()
                while (true) {
                    val ev = awaitPointerEvent()
                    val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                    if (!c.pressed) {
                        c.consume()
                        onMoveSelect()
                        break
                    }
                }
                return@awaitEachGesture
            }

            val downUptime = down.uptimeMillis
            var totalDragX = 0f
            var totalDragY = 0f
            var isPickedUp = false
            var isSwiping = false
            var currentNormX = snapshot.normX
            var currentNormY = snapshot.normY

            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                val now = System.currentTimeMillis()
                val heldMs = change.uptimeMillis - downUptime

                if (!change.pressed) {
                    if (isPickedUp) {
                        change.consume()
                        onGesture(BuddyGesture.LongPressEnd(now), false)
                    } else if (isSwiping) {
                        change.consume()
                        val vx = (totalDragX / containerWidthPx.coerceAtLeast(1f)).coerceIn(-1.2f, 1.2f)
                        val vy = (totalDragY / containerHeightPx.coerceAtLeast(1f)).coerceIn(-1.2f, 1.2f)
                        onGesture(BuddyGesture.Swipe(vx, vy, now), false)
                    } else {
                        change.consume()
                        val isDouble = now - lastTapReleasedAtMs <= doubleTapMs
                        if (isDouble) {
                            onUpdateLastTapReleasedAtMs(0L)
                            onGesture(BuddyGesture.DoubleTap(now), true)
                        } else {
                            onUpdateLastTapReleasedAtMs(now)
                            val tappedHead = change.position.y <= spritePx * 0.50f
                            onGesture(
                                if (tappedHead) BuddyGesture.TapHead(now) else BuddyGesture.TapBody(now),
                                false
                            )
                        }
                    }
                    break
                }

                val dx = change.position.x - change.previousPosition.x
                val dy = change.position.y - change.previousPosition.y
                totalDragX += dx
                totalDragY += dy
                val movedDist = hypot(totalDragX, totalDragY)

                if (!isPickedUp && !isSwiping) {
                    if (longPressPickupAllowed && heldMs >= pickupHoldMs && movedDist <= touchSlop * 1.5f) {
                        isPickedUp = true
                        change.consume()
                        onGesture(BuddyGesture.LongPressStart(currentNormX, currentNormY, now), true)
                    } else if (movedDist > touchSlop) {
                        if (heldMs >= pickupHoldMs) {
                            isPickedUp = true
                            onGesture(BuddyGesture.LongPressStart(currentNormX, currentNormY, now), true)
                        } else {
                            isSwiping = true
                        }
                        change.consume()
                    }
                } else if (isPickedUp) {
                    change.consume()
                    val usableW = (containerWidthPx - spritePx).coerceAtLeast(1f)
                    val usableH = (containerHeightPx - spritePx).coerceAtLeast(1f)
                    currentNormX = (currentNormX + dx / usableW).coerceIn(0f, 1f)
                    currentNormY = (currentNormY + dy / usableH).coerceIn(0f, 1f)
                    onGesture(BuddyGesture.LongPressDrag(currentNormX, currentNormY), false)
                } else if (isSwiping) {
                    change.consume()
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .offset { spriteOffset }
            .then(gestureModifier)
    ) {
        TeddyCharacterSprite(
            snapshot = snapshot,
            occasion = occasion,
            animClockSec = animClockSec,
            themeSpec = themeSpec,
            spriteSize = spriteDp
        )
    }
}
