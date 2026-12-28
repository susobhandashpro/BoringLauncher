package com.susobhandash.utilities.capsule

import android.animation.ValueAnimator
import android.media.session.PlaybackState
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.*

private val IslandBlack = Color(0xFF000000)
private val IslandInk = Color(0xFFF7F8FA)
private val IslandSecondary = Color(0xFF9EA5B2)
private val IslandBorder = Color(0x24FFFFFF)

@Composable
internal fun CapsuleContent(
    scene: CapsuleScene,
    onTapCompact: () -> Unit,
    onTapCompanion: (String) -> Unit,
    onCompactSwipe: (Int) -> Unit,
    onCollapse: () -> Unit,
    onPage: (String) -> Unit,
    onOpen: () -> Unit,
    onMedia: (Int) -> Unit,
    onSeek: (ActivityCard, Long) -> Unit,
    onAction: (CapsuleAction) -> Unit,
    onDismissNotice: (String) -> Unit = {},
    onEngage: () -> Unit,
    onProgress: (Float) -> Unit,
    onSettled: (PillMode) -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: (Float, Boolean) -> Unit
) {
    val g = scene.geometry
    val density = LocalDensity.current
    val a = scene.appearance

    val motionEnabled = !scene.reduced && ValueAnimator.areAnimatorsEnabled()

    // Unified 0..1 progress:
    // expandAnim: 0 = collapsed (circle/compact/peek), 1 = almost-full-width expanded card
    // barWidthAnim: smoothly tracks target horizontal collapsed width (circleSize <-> compactWidth <-> peekWidth)
    val expandAnim = remember { Animatable(0f) }
    val widthFactor = remember { Animatable(0f) } // 0 = circle, 1 = compact pill, 2 = peek
    val latestSettled by rememberUpdatedState(onSettled)

    LaunchedEffect(scene.mode, scene.drag, motionEnabled) {
        val localScale = object : MotionDurationScale { override val scaleFactor = 1f }
        if (scene.drag != null) {
            expandAnim.snapTo(scene.drag.coerceIn(0f, 1f))
            return@LaunchedEffect
        }
        val targetW = when (scene.mode) {
            PillMode.CIRCLE -> 0f
            PillMode.COMPACT_PILL -> 1f
            PillMode.PEEK -> 2f
            PillMode.EXPANDED -> widthFactor.value
        }
        when (scene.mode) {
            PillMode.EXPANDED -> {
                if (!motionEnabled) {
                    expandAnim.snapTo(1f)
                } else {
                    withContext(localScale) {
                        expandAnim.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(dampingRatio = 0.82f, stiffness = 400f)
                        )
                    }
                }
                latestSettled(PillMode.EXPANDED)
            }
            PillMode.PEEK, PillMode.COMPACT_PILL, PillMode.CIRCLE -> {
                if (!motionEnabled) {
                    expandAnim.snapTo(0f)
                    widthFactor.snapTo(targetW)
                } else {
                    withContext(localScale) {
                        if (expandAnim.value > 0.005f) {
                            expandAnim.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(290, easing = CubicBezierEasing(0.32f, 0f, 0.22f, 1f))
                            )
                        }
                        if (abs(widthFactor.value - targetW) > 0.005f) {
                            val expandingHoriz = targetW > widthFactor.value
                            widthFactor.animateTo(
                                targetValue = targetW,
                                animationSpec = if (expandingHoriz) {
                                    spring(dampingRatio = 0.78f, stiffness = 430f)
                                } else {
                                    tween(280, easing = CubicBezierEasing(0.32f, 0f, 0.22f, 1f))
                                }
                            )
                        }
                    }
                }
                latestSettled(scene.mode)
            }
        }
    }

    val pExpand = expandAnim.value.coerceIn(0f, 1f)
    val wf = widthFactor.value.coerceIn(0f, 2f)
    SideEffect { onProgress(pExpand) }

    val timed = if (scene.expanded) scene.card else scene.ongoingCard
    val ticking = timed != null && (timed.timerStart != null || timed.timerEnd != null ||
        timed.clockMetric?.let { it.pausedMs == null } == true)
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(timed?.id, ticking) {
        now = System.currentTimeMillis()
        while (ticking) {
            delay(1000 - now % 1000)
            now = System.currentTimeMillis()
        }
    }


    // Exact screen-to-window coordinates anchored to physical camera cutout (zero jump across window resizes).
    val circleSize = g.circleSize.coerceAtLeast(1f)
    val pillH = g.cameraHeight + with(density) { 8.dp.toPx() }
    val compactW = g.compactWidth.toFloat().coerceAtLeast(circleSize)
    val peekW = g.peekWidth.toFloat().coerceAtLeast(compactW)

    val collapsedW = if (wf <= 1f) {
        lerp(circleSize, compactW, wf)
    } else {
        lerp(compactW, peekW, wf - 1f)
    }
    val collapsedH = lerp(circleSize, pillH, wf.coerceIn(0f, 1f))
    val collapsedLeft = g.circleCenterX - collapsedW / 2f - g.hostLeft
    val collapsedTop = g.circleCenterY - collapsedH / 2f - g.hostTop

    val panelW = g.panelWidth.toFloat().coerceAtLeast(circleSize)
    val panelH = g.panelHeight.toFloat().coerceAtLeast(circleSize)
    val panelLeft = (g.panelLeft - g.hostLeft).toFloat()
    val panelTop = (g.panelTop - g.hostTop).toFloat()

    val pillLeftPx = lerp(collapsedLeft, panelLeft, pExpand)
    val pillTopPx = lerp(collapsedTop, panelTop, pExpand)
    val pillWidthPx = lerp(collapsedW, panelW, pExpand)
    val pillHeightPx = lerp(collapsedH, panelH, pExpand)

    val cornerPx = lerp(pillHeightPx / 2f, g.panelCornerPx, pExpand)
        .coerceAtMost(minOf(pillWidthPx, pillHeightPx) / 2f)

    val useTheme = scene.expandedStyle == PillExpandedStyle.THEME
    val expandedBg = if (useTheme) a.container.copy(alpha = 1f) else IslandBlack
    val expandedBorder = if (useTheme) a.border else IslandBorder
    val expandedInk = if (useTheme) a.ink else IslandInk
    val expandedSecondary = if (useTheme) a.secondary else IslandSecondary

    val bgColor = lerp(IslandBlack, expandedBg, pExpand)
    val borderColor = lerp(Color(0x24FFFFFF), expandedBorder, pExpand)
    val rim = Brush.verticalGradient(listOf(
        lerp(borderColor, Color.White.copy(alpha = 0.32f), 0.40f),
        borderColor, borderColor.copy(alpha = borderColor.alpha * 0.55f)
    ))
    val borderStroke = with(density) { (0.6f).dp }
    val shape = RoundedCornerShape(with(density) { cornerPx.toDp() })

    val pillWidthDp = with(density) { pillWidthPx.toDp() }
    val pillHeightDp = with(density) { pillHeightPx.toDp() }
    val pillOffsetX = pillLeftPx.roundToInt()
    val pillOffsetY = pillTopPx.roundToInt()

    val isExpandedInteractive = scene.expanded || pExpand > 0.35f
    val movingArt = if (pExpand > 0f && pExpand < 1f && wf >= 0.99f &&
        scene.card.media && scene.ongoingCard?.media == true && motionEnabled) {
        scene.card.artwork ?: scene.card.icon
    } else null
    val dragModifier = if (isExpandedInteractive) {
        Modifier
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val e = awaitPointerEvent(PointerEventPass.Initial)
                        if (e.changes.any { it.changedToDownIgnoreConsumed() }) onEngage()
                    }
                }
            }
            .pointerInput(Unit) {
                val tracker = VelocityTracker()
                detectVerticalDragGestures(
                    onDragStart = {
                        tracker.resetTracking()
                        onDragStart()
                    },
                    onDragCancel = { onDragEnd(0f, true) },
                    onDragEnd = {
                        val vel = tracker.calculateVelocity()
                        onDragEnd(vel.y, false)
                    }
                ) { change, amount ->
                    tracker.addPosition(change.uptimeMillis, change.position)
                    change.consume()
                    onDrag(amount)
                }
            }
    } else {
        Modifier
    }

    MaterialTheme(typography = a.typography) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Optional subtle activity ring ONLY on idle circle state (never clashes with persistent pill).
            val ringCard = scene.ongoingCard
            val ringAlpha = (1f - wf * 1.4f).coerceIn(0f, 1f) * (1f - pExpand * 2.5f).coerceIn(0f, 1f)
            if (scene.showActivityRing && ringCard != null && ringAlpha > 0.02f) {
                ActivityRingOverlay(
                    card = ringCard,
                    centerX = g.circleCenterX - g.hostLeft,
                    centerY = g.circleCenterY - g.hostTop,
                    diameter = circleSize + with(density) { 3.5.dp.toPx() },
                    alpha = ringAlpha,
                    accent = resolveAccent(ringCard, a),
                    reduced = scene.reduced
                )
            }

            if (g.satelliteSide != 0 && g.hostWidth > g.compactWidth) {
                CompanionIsland(scene, motionEnabled, pExpand, onTapCompanion)
            }

            // Single unified morphing pill surface anchored around the physical camera cutout.
            Box(
                modifier = Modifier
                    .offset { IntOffset(pillOffsetX, pillOffsetY) }
                    .size(pillWidthDp, pillHeightDp)
                    .then(dragModifier)
                    .clip(shape)
                    .background(bgColor)
                    .border(borderStroke, rim, shape)
                    .then(
                        if (!isExpandedInteractive) {
                            Modifier.then(
                                if (scene.mode == PillMode.COMPACT_PILL && scene.companions.isNotEmpty()) {
                                    Modifier.pointerInput(Unit) {
                                        var distance = 0f
                                        detectHorizontalDragGestures(
                                            onDragStart = { distance = 0f },
                                            onDragEnd = {
                                                if (abs(distance) >= 20.dp.toPx()) {
                                                    onCompactSwipe(if (distance < 0) 1 else -1)
                                                }
                                            }
                                        ) { change, dx ->
                                            change.consume()
                                            distance += dx
                                        }
                                    }
                                } else Modifier
                            ).clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onTapCompact
                            )
                        } else {
                            Modifier
                        }
                    )
            ) {
                // Prepared Frosted backdrop inside Active Theme mode.
                if (useTheme && a.frosted && a.backdrop != null && pExpand > 0.02f) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = pExpand }
                    ) {
                        val image = a.backdrop
                        val sx = ((pillLeftPx + g.hostLeft) / g.screenWidth * image.width)
                            .roundToInt().coerceIn(0, image.width - 1)
                        val sy = ((pillTopPx + g.hostTop) / g.screenHeight * image.height)
                            .roundToInt().coerceIn(0, image.height - 1)
                        val sw = (size.width / g.screenWidth * image.width)
                            .roundToInt().coerceIn(1, image.width - sx)
                        val sh = (size.height / g.screenHeight * image.height)
                            .roundToInt().coerceIn(1, image.height - sy)
                        drawImage(
                            image = image,
                            srcOffset = IntOffset(sx, sy),
                            srcSize = IntSize(sw, sh),
                            dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1))
                        )
                    }
                }

                // 1) Compact horizontal pill content (persistent for ongoing activities + brief 2s peeks).
                val pillContentAlpha = ((wf - 0.32f) / 0.68f).coerceIn(0f, 1f) * (1f - pExpand * 2.8f).coerceIn(0f, 1f)
                if (pillContentAlpha > 0.01f) {
                    val displayedCompact = if (scene.previewing) scene.card else scene.ongoingCard ?: scene.card
                    AnimatedContent(
                        targetState = displayedCompact,
                        contentKey = { it.id },
                        transitionSpec = {
                            if (motionEnabled) (slideInVertically(tween(210)) { it / 3 } + fadeIn(tween(155)))
                                .togetherWith(slideOutVertically(tween(180)) { -it / 3 } + fadeOut(tween(105)))
                            else EnterTransition.None.togetherWith(ExitTransition.None)
                        },
                        label = "Compact activity"
                    ) { item ->
                        CompactPillRow(
                            card = item,
                            cameraWidth = with(density) { g.cameraWidth.toDp() },
                            accent = resolveAccent(item, a),
                            typography = a.typography,
                            reduced = scene.reduced,
                            now = now,
                            alpha = pillContentAlpha,
                            movingArt = movingArt != null,
                            isPeek = scene.previewing
                        )
                    }
                }

                // 2) Almost-full-width, compact, Honor/Dynamic-Island EXPANDED content (NO wasted forehead, NO arrows, NO dots!).
                val bodyAlpha = ((pExpand - 0.28f) / 0.72f).coerceIn(0f, 1f)
                if (bodyAlpha > 0.01f) {
                    val cameraClearTopDp = with(density) { g.cameraClearTop.toDp() }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = bodyAlpha
                            }
                    ) {
                        // Three slots give circular paging without composing the entire notification list.
                        // Recenter on the committed id, keeping the outer surface fixed.
                        key(scene.card.id, scene.pages.size > 1) {
                            val multiple = scene.pages.size > 1
                            val center = if (multiple) 1 else 0
                            val pager = rememberPagerState(initialPage = center) { if (multiple) 3 else 1 }
                            val neighbours = remember(scene.pages.map { it.id }) {
                                val ids = scene.pages.map { it.id }
                                val i = ids.indexOf(scene.card.id).coerceAtLeast(0)
                                if (multiple) listOf(ids[(i + ids.size - 1) % ids.size], scene.card.id, ids[(i + 1) % ids.size])
                                else listOf(scene.card.id)
                            }
                            LaunchedEffect(pager.settledPage) {
                                if (pager.settledPage != center) onPage(neighbours[pager.settledPage])
                            }
                            HorizontalPager(
                                state = pager,
                                modifier = Modifier.fillMaxSize(),
                                userScrollEnabled = scene.expanded && multiple,
                                flingBehavior = PagerDefaults.flingBehavior(
                                    state = pager,
                                    snapPositionalThreshold = 0.30f,
                                    snapAnimationSpec = if (motionEnabled) spring(
                                        dampingRatio = 0.94f, stiffness = 520f
                                    ) else snap()
                                )
                            ) { page ->
                                val displayed = scene.pages.firstOrNull { it.id == neighbours[page] } ?: scene.card
                                CompositionLocalProvider(LocalContentColor provides expandedInk) {
                                    ExpandedCardBody(
                                        card = displayed,
                                        artInMotion = movingArt != null,
                                        scene = scene,
                                        cameraClearTop = cameraClearTopDp,
                                        ink = expandedInk,
                                        secondary = expandedSecondary,
                                        accent = resolveAccent(displayed, a),
                                        now = now,
                                        onOpen = onOpen,
                                        onMedia = onMedia,
                                        onSeek = onSeek,
                                        onAction = onAction,
                                        onDismissNotice = onDismissNotice
                                    )
                                }
                            }
                        }

                        // Keep the physical lens black in light themes too, independent of page motion.
                        if (scene.card.media && useTheme) {
                            Canvas(Modifier.fillMaxSize()) {
                                val lens = Offset(g.circleCenterX - g.panelLeft, g.circleCenterY - g.panelTop)
                                val radius = maxOf(g.cameraWidth, g.cameraHeight) / 2f + 1.dp.toPx()
                                drawCircle(IslandBlack, radius, lens)
                            }
                        }

                        // Subtle slim grab indicator at the very bottom (like Honor/Vivo) — zero vertical bloat.
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 5.dp)
                                .size(width = 34.dp, height = 3.dp)
                                .clip(CircleShape)
                                .background(expandedInk.copy(alpha = 0.24f))
                        )
                    }
                }
                // Carry the same cover between the compact slot and the expanded player.
                if (movingArt != null) {
                    val side = (20f + 66f * pExpand).dp
                    val inset = (9f + 5f * pExpand).dp
                    val radius = (6f + 12f * pExpand).dp
                    Image(
                        movingArt.asImageBitmap(), null,
                        Modifier.align(Alignment.CenterStart).offset(x = inset, y = (-1.5f * pExpand).dp)
                            .size(side).clip(RoundedCornerShape(radius)),
                        contentScale = ContentScale.Crop
                    )
                }
            }
        }
    }
}

@Composable
private fun CompanionIsland(
    scene: CapsuleScene,
    motion: Boolean,
    expansion: Float,
    onTap: (String) -> Unit
) {
    val g = scene.geometry
    val active = scene.mode == PillMode.COMPACT_PILL && scene.companions.isNotEmpty()
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val ids = scene.companions.map { it.id }
    var slot by remember(ids) { mutableIntStateOf(0) }
    LaunchedEffect(ids, active, pressed, motion) {
        if (active && ids.size > 1 && !pressed && motion) {
            while (true) {
                delay(3500)
                slot = (slot + 1) % ids.size
            }
        }
    }
    val current = scene.companions.getOrNull(slot)
    var previous by remember { mutableStateOf<ActivityCard?>(null) }
    SideEffect { if (current != null) previous = current }
    val card = current ?: previous ?: return
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(active, motion) {
        val target = if (active) 1f else 0f
        if (motion) reveal.animateTo(target, tween(if (active) 235 else 175, easing = FastOutSlowInEasing))
        else reveal.snapTo(target)
    }
    val fraction = reveal.value * (1f - expansion).coerceIn(0f, 1f)
    if (fraction <= 0f) return
    val diameter = with(LocalDensity.current) { g.compactHeight.toDp() }
    // Host bounds change immediately on expansion. Stay anchored to the lens throughout.
    val gap = with(LocalDensity.current) { 5.dp.roundToPx() }
    val x = g.compactLeft - g.hostLeft + if (g.satelliteSide > 0) {
        g.compactWidth + gap
    } else {
        -g.compactHeight - gap
    }
    Box(
        Modifier.offset { IntOffset(x, g.compactTop - g.hostTop) }
            .size(diameter)
            .graphicsLayer {
                alpha = fraction
                translationX = -g.satelliteSide * size.width * 0.85f * (1f - fraction)
                scaleX = 0.72f + 0.28f * fraction
                scaleY = scaleX
            }
            .clip(CircleShape)
            .background(IslandBlack)
            .border(0.6.dp, Color(0x1CFFFFFF), CircleShape)
            .clickable(
                enabled = active && expansion < 0.1f,
                interactionSource = interactions,
                indication = null,
                onClickLabel = "Expand ${card.label}"
            ) { onTap(card.id) },
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = card,
            contentKey = { it.id },
            transitionSpec = {
                if (motion) (slideInVertically(tween(250)) { it } + fadeIn(tween(200)))
                    .togetherWith(slideOutVertically(tween(250)) { -it } + fadeOut(tween(175)))
                else EnterTransition.None.togetherWith(ExitTransition.None)
            },
            label = "Secondary activity"
        ) { item ->
            val accent = resolveAccent(item, scene.appearance)
            if (item.kind == "timer") {
                val countdown = item.clockMetric?.countdown ?: (item.timerEnd != null)
                Icon(
                    if (countdown) Icons.Rounded.HourglassEmpty else Icons.Rounded.Timer,
                    item.label, Modifier.size(22.dp), tint = Color(0xFFFFB56B)
                )
            } else {
                SourceImage(item, 24.dp, accent, preferArtwork = item.media, circle = !item.media)
            }
        }
    }
}

@Composable
private fun FinishGlyph(type: PillFinish, reduced: Boolean) {
    val tint = when (type) {
        PillFinish.TIMER, PillFinish.STOPPED -> Color(0xFFFFB56B)
        PillFinish.CALL -> Color(0xFFFF8078)
        PillFinish.AUDIO -> Color(0xFFA5CBFF)
        else -> Color(0xFF61E9A4)
    }
    val progress = remember(type) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(type, reduced) {
        if (reduced) progress.snapTo(1f)
        else progress.animateTo(1f, tween(840, easing = LinearEasing))
    }
    val p = progress.value
    val pulse = sin(p * PI).toFloat()
    Box(Modifier.size(25.dp).graphicsLayer {
        scaleX = 1f + 0.12f * pulse
        scaleY = scaleX
    }, contentAlignment = Alignment.Center) {
        when (type) {
            PillFinish.TRANSFER, PillFinish.DELIVERY -> {
                if (type == PillFinish.DELIVERY && p < 0.46f) {
                    Icon(Icons.Rounded.LocalShipping, null, Modifier.size(16.dp).graphicsLayer {
                        translationX = (p - 0.32f) * size.width
                        alpha = (1f - p / 0.46f).coerceIn(0f, 1f)
                    }, tint = tint)
                }
                Canvas(Modifier.size(20.dp)) {
                    val sweep = (p * 2f).coerceAtMost(1f)
                    drawArc(tint.copy(alpha = 1f - 0.68f * p), -90f, 360f * sweep, false,
                        style = Stroke(1.7.dp.toPx(), cap = StrokeCap.Round))
                    val a = Offset(size.width * 0.26f, size.height * 0.51f)
                    val b = Offset(size.width * 0.44f, size.height * 0.68f)
                    val c = Offset(size.width * 0.76f, size.height * 0.34f)
                    val first = ((p - 0.42f) / 0.2f).coerceIn(0f, 1f)
                    val second = ((p - 0.62f) / 0.32f).coerceIn(0f, 1f)
                    if (first > 0) drawLine(tint, a, a + (b - a) * first, 2.dp.toPx(), StrokeCap.Round)
                    if (second > 0) drawLine(tint, b, b + (c - b) * second, 2.dp.toPx(), StrokeCap.Round)
                }
            }
            PillFinish.FULL -> ChargingGlyph(reduced, tint)
            else -> Icon(
                when (type) {
                    PillFinish.AUDIO -> Icons.Rounded.Headphones
                    PillFinish.CALL -> Icons.Rounded.CallEnd
                    else -> Icons.Rounded.Timer
                }, null,
                Modifier.size(20.dp).graphicsLayer {
                    rotationZ = when (type) {
                        PillFinish.TIMER -> sin(p * 6f * PI).toFloat() * 14f * (1f - p)
                        PillFinish.CALL -> -32f * (1f - p)
                        else -> 0f
                    }
                    translationY = if (type == PillFinish.AUDIO) -size.height * 0.12f * pulse else 0f
                }, tint = tint
            )
        }
    }
}

@Composable
private fun CompactPillRow(
    card: ActivityCard,
    cameraWidth: Dp,
    accent: Color,
    typography: Typography,
    reduced: Boolean,
    now: Long,
    alpha: Float,
    movingArt: Boolean,
    isPeek: Boolean
) {
    val tintColor = card.progressStyle?.primaryColor?.let { Color(it) } ?: accent
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 9.dp)
            .graphicsLayer { this.alpha = alpha },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            when {
                card.finish != null -> FinishGlyph(card.finish, reduced || !ValueAnimator.areAnimatorsEnabled())
                card.burstCount > 1 && isPeek -> Row(
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SourceImage(card, 20.dp, tintColor, circle = true)
                    AnimatedContent(
                        targetState = card.burstCount,
                        transitionSpec = {
                            if (reduced) EnterTransition.None.togetherWith(ExitTransition.None)
                            else (slideInVertically(tween(155)) { it } + fadeIn(tween(140)))
                                .togetherWith(slideOutVertically(tween(155)) { -it } + fadeOut(tween(100)))
                        }, label = "Alert count"
                    ) { count ->
                        Text(
                            if (count > 99) "99+" else count.toString(),
                            Modifier.clip(CircleShape).background(IslandInk.copy(alpha = 0.19f)).padding(horizontal = 5.dp),
                            style = typography.labelSmall, color = IslandInk, fontWeight = FontWeight.Bold, maxLines = 1
                        )
                    }
                }
                card.kind == "battery" -> ChargingGlyph(reduced, tintColor)
                card.liveInfo?.type == LiveType.NAVIGATION -> Icon(
                    card.liveInfo.symbol(), "Navigation", Modifier.size(21.dp), tint = Color(0xFF91C7FF)
                )
                card.kind == "call" -> Icon(Icons.Rounded.Call, card.label, Modifier.size(19.dp), tint = Color(0xFF5ED7A2))
                card.kind == "recording" -> RecordingDot(reduced)
                card.media && movingArt -> Spacer(Modifier.size(20.dp))
                card.kind == "music" -> SourceImage(card, 20.dp, tintColor, preferArtwork = true, circle = false)
                else -> SourceImage(card, 20.dp, tintColor, circle = true)
            }
        }
        Spacer(Modifier.width(cameraWidth + 14.dp))
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterEnd
        ) {
            when (card.kind) {
                "music" -> PlaybackGlyph(card.playing, reduced, tintColor)
                "timer" -> Text(
                    text = timerValue(card, now),
                    style = typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFFFB56B),
                    maxLines = 1
                )
                "call" -> Text(
                    text = if (card.incoming) "Incoming" else if (card.timerStart != null) timerValue(card, now) else "Call",
                    style = typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF5ED7A2),
                    maxLines = 1
                )
                "recording" -> if (card.timerStart != null || card.clockMetric != null) {
                    Text(
                        text = timerValue(card, now),
                        style = typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFFF695A),
                        maxLines = 1
                    )
                } else {
                    PlaybackGlyph(true, reduced, Color(0xFFFF695A))
                }
                "battery" -> Text(
                    text = card.shortText ?: card.title,
                    color = if (tintColor.luminance() < 0.24f) lerp(tintColor, Color.White, 0.56f) else tintColor,
                    style = typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                "camera" -> Text("Camera", color = IslandInk, style = typography.labelSmall, maxLines = 1)
                "order" -> Text(
                    text = card.shortText ?: card.label,
                    color = if (tintColor.luminance() < 0.24f) lerp(tintColor, Color.White, 0.56f) else tintColor,
                    style = typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                else -> if (isPeek) {
                    Text(
                        text = card.shortText ?: card.label,
                        color = IslandInk,
                        style = typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun LiveInfo.symbol() = when (type) {
    LiveType.NAVIGATION -> when (turn) {
        Maneuver.LEFT -> Icons.Rounded.TurnLeft
        Maneuver.RIGHT -> Icons.Rounded.TurnRight
        Maneuver.U_TURN -> Icons.Rounded.UTurnLeft
        Maneuver.STRAIGHT -> Icons.Rounded.Straight
        Maneuver.UNKNOWN -> Icons.Rounded.Navigation
    }
    LiveType.RIDE -> Icons.Rounded.DirectionsCar
    LiveType.DELIVERY -> Icons.Rounded.LocalShipping
    LiveType.TRANSFER -> Icons.Rounded.SwapVert
    LiveType.AUDIO -> Icons.Rounded.Headphones
    LiveType.CHARGE -> Icons.Rounded.BatteryChargingFull
    LiveType.OTHER -> Icons.Rounded.Notifications
}

@Composable
private fun LivePanel(
    card: ActivityCard,
    scene: CapsuleScene,
    cameraClearTop: Dp,
    ink: Color,
    secondary: Color,
    canOpen: Boolean,
    onOpen: () -> Unit,
    onAction: (CapsuleAction) -> Unit
) {
    val info = card.liveInfo ?: LiveInfo(LiveType.OTHER)
    val a = scene.appearance
    val base = when (info.type) {
        LiveType.NAVIGATION, LiveType.AUDIO -> Color(0xFF85BFFF)
        LiveType.DELIVERY, LiveType.CHARGE -> Color(0xFF67E5AB)
        LiveType.RIDE -> Color(0xFFFFC579)
        LiveType.TRANSFER -> Color(0xFFC2ADFF)
        LiveType.OTHER -> a.accent
    }
    val tint = if (ink.luminance() < 0.4f) lerp(base, Color.Black, 0.54f) else base
    val metric = info.metric
    val source = card.label
    val progress = card.progressStyle != null || card.effectiveProgress != null
    val actions = when (info.type) {
        LiveType.TRANSFER -> 2
        LiveType.CHARGE, LiveType.AUDIO -> 0
        else -> 1
    }
    Column(
        Modifier.fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = cameraClearTop, bottom = 15.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = canOpen, onClick = onOpen),
                horizontalArrangement = Arrangement.spacedBy(11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(42.dp).clip(CircleShape).background(tint.copy(alpha = 0.13f)),
                    contentAlignment = Alignment.Center) {
                    Icon(info.symbol(), info.type.label, Modifier.size(26.dp), tint = tint)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (card.icon != null) SourceImage(card, 14.dp, tint, circle = true)
                        Text(source, Modifier.weight(1f, fill = false), color = secondary,
                            style = a.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (!metric.isNullOrBlank() && metric != card.title) {
                            Text(metric, Modifier.widthIn(max = 90.dp), color = tint,
                                style = a.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    val headline = if (card.title == metric && card.detail.isNotBlank()) card.detail else card.title
                    Text(headline.ifBlank { info.type.label }, color = ink, fontWeight = FontWeight.SemiBold,
                        style = a.typography.titleMedium.copy(fontSize = 16.sp, lineHeight = 20.sp),
                        maxLines = if (card.detail.isBlank() || card.detail == headline) 2 else 1,
                        overflow = TextOverflow.Ellipsis)
                    if (card.detail.isNotBlank() && card.detail != headline) {
                        Text(card.detail, color = secondary, style = a.typography.bodySmall.copy(lineHeight = 16.sp),
                            maxLines = if (progress) 1 else 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (actions > 0 && card.actions.isNotEmpty()) {
                RealActions(card, onAction, tint, ink, maxCount = actions)
            } else if (card.largeIcon != null) {
                Image(card.largeIcon.asImageBitmap(), source,
                    Modifier.size(42.dp).clip(RoundedCornerShape(11.dp)).clickable(enabled = canOpen, onClick = onOpen),
                    contentScale = ContentScale.Fit)
            }
        }
        if (progress) ProgressStyleBar(card.progressStyle, card.effectiveProgress, tint,
            ink.copy(alpha = 0.17f), scene.reduced)
    }
}

@Composable
private fun ExpandedCardBody(
    card: ActivityCard,
    artInMotion: Boolean,
    scene: CapsuleScene,
    cameraClearTop: Dp,
    ink: Color,
    secondary: Color,
    accent: Color,
    now: Long,
    onOpen: () -> Unit,
    onMedia: (Int) -> Unit,
    onSeek: (ActivityCard, Long) -> Unit,
    onAction: (CapsuleAction) -> Unit,
    onDismissNotice: (String) -> Unit
) {
    val a = scene.appearance
    val effectiveAccent = card.progressStyle?.primaryColor?.let { Color(it) } ?: accent
    val canOpen = scene.expanded && (card.media || card.action != null || card.id == "stopwatch" || card.pkg.isNotBlank())

    when {
        // 1) HONOR MAGIC CAPSULE MUSIC LAYOUT:
        //    Full-height album art tucked high on the LEFT beside the camera lens — ZERO dead top void!
        card.media -> {
            val reduced = scene.reduced || !ValueAnimator.areAnimatorsEnabled()
            val tint = albumTint(card.artwork, reduced)
            val lightSurface = ink.luminance() < 0.4f
            val highlight = if (lightSurface) lerp(tint, Color.Black, 0.57f) else lerp(tint, Color.White, 0.22f)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val wash = Brush.radialGradient(
                            colors = listOf(tint.copy(alpha = if (lightSurface) 0.17f else 0.29f), Color.Transparent),
                            center = Offset(size.width * 0.19f, size.height * 1.15f),
                            radius = size.width * 0.82f
                        )
                        val mask = Brush.verticalGradient(
                            listOf(Color.Black, Color.Transparent),
                            startY = cameraClearTop.toPx(), endY = size.height
                        )
                        onDrawBehind {
                            drawRect(wash)
                            if (!lightSurface) drawRect(mask)
                        }
                    }
                    .padding(start = 14.dp, end = 14.dp, top = 11.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .graphicsLayer { alpha = if (artInMotion) 0f else 1f }
                        .clip(RoundedCornerShape(18.dp))
                        .background(ink.copy(alpha = 0.08f))
                        .clickable(enabled = canOpen, onClick = onOpen),
                    contentAlignment = Alignment.Center
                ) {
                    Crossfade(
                        targetState = card.artwork ?: card.icon,
                        animationSpec = tween(if (reduced) 0 else 310),
                        label = "Album artwork"
                    ) { art ->
                        if (art != null) {
                            Image(art.asImageBitmap(), card.label, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        } else {
                            Icon(Icons.Rounded.MusicNote, card.label, Modifier.size(34.dp), tint = highlight)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top band aligned strictly beside the camera cutout (zero lens overlap!)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(maxOf(20.dp, cameraClearTop - 20.dp)),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = card.label,
                            style = a.typography.labelSmall,
                            color = secondary.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false).padding(end = 36.dp)
                        )
                        PlaybackGlyph(card.playing, reduced, highlight)
                    }

                    // Track title & artist right beneath the camera line
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = canOpen, onClick = onOpen)
                    ) {
                        Text(
                            text = card.title,
                            style = a.typography.titleMedium.copy(fontSize = 15.5.sp, lineHeight = 19.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (card.detail.isNotBlank()) {
                            Text(
                                text = card.detail,
                                style = a.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 15.sp),
                                color = secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        key(card.mediaToken, card.trackId, card.title, card.mediaDuration) {
                            MusicTimeline(
                                card, highlight, secondary,
                                a.typography.labelSmall.copy(fontSize = 10.5.sp, fontFeatureSettings = "tnum"),
                                reduced, onSeek
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().height(34.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onMedia(-1) },
                                enabled = card.mediaActions and PlaybackState.ACTION_SKIP_TO_PREVIOUS != 0L,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.SkipPrevious,
                                    "Previous track",
                                    Modifier.size(25.dp),
                                    tint = ink.copy(alpha = if (card.mediaActions and PlaybackState.ACTION_SKIP_TO_PREVIOUS != 0L) 0.95f else 0.28f)
                                )
                            }
                            IconButton(
                                onClick = { onMedia(0) },
                                enabled = card.mediaActions and (PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE) != 0L,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(highlight.copy(alpha = 0.19f))
                            ) {
                                AnimatedContent(
                                    targetState = card.playing,
                                    transitionSpec = {
                                        if (reduced) EnterTransition.None.togetherWith(ExitTransition.None)
                                        else (scaleIn(tween(175), initialScale = 0.68f) + fadeIn(tween(135)))
                                            .togetherWith(scaleOut(tween(115), targetScale = 0.7f) + fadeOut(tween(95)))
                                    },
                                    label = "Playback control"
                                ) { playing ->
                                    Icon(
                                        if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        if (playing) "Pause" else "Play",
                                        Modifier.size(23.dp),
                                        tint = highlight
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onMedia(1) },
                                enabled = card.mediaActions and PlaybackState.ACTION_SKIP_TO_NEXT != 0L,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.SkipNext,
                                    "Next track",
                                    Modifier.size(25.dp),
                                    tint = ink.copy(alpha = if (card.mediaActions and PlaybackState.ACTION_SKIP_TO_NEXT != 0L) 0.95f else 0.28f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2) HONOR / VIVO TIMER, STOPWATCH & RECORDER LAYOUT (Image 2 style!):
        //    Live waveform + large tabular clock on left; tonal Play/Pause + white-ringed action button on right!
        card.kind in setOf("timer", "recording", "call") -> {
            val isRec = card.kind == "recording"
            val isCall = card.kind == "call"
            val accentColor = when {
                isRec -> Color(0xFFFF5238)
                isCall -> Color(0xFF5ED7A2)
                else -> Color(0xFFFFB56B)
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 18.dp, end = 16.dp, top = maxOf(10.dp, cameraClearTop - 2.dp), bottom = 14.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = canOpen, onClick = onOpen),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isCall) {
                        SourceImage(card, 34.dp, accentColor, circle = true)
                    } else {
                        RecordingWaveform(scene.reduced || card.clockMetric?.pausedMs != null || (card.id == "stopwatch" && !card.playing), accentColor)
                    }
                    Column {
                        Text(
                            text = if (isCall) card.title.takeUnless { it == "New notification" } ?: "Call" else timerValue(card, now),
                            style = a.typography.headlineSmall.copy(fontSize = if (isCall) 19.sp else 27.sp, lineHeight = 30.sp, fontFeatureSettings = "tnum"),
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Medium,
                            color = ink,
                            maxLines = 1
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (!isCall && card.icon != null) {
                                SourceImage(card, 13.dp, accentColor, circle = true)
                            }
                            val sub = when {
                                isCall && card.incoming -> "Incoming · ${card.label}"
                                isCall && card.timerStart != null -> "${timerValue(card, now)} · ${card.label}"
                                isRec && card.title.isNotBlank() -> card.title
                                else -> card.label
                            }
                            Text(
                                text = sub,
                                style = a.typography.labelSmall,
                                color = secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (card.id == "stopwatch") {
                    CircleTonalAction(
                        icon = if (card.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        desc = if (card.playing) "Pause" else "Resume",
                        container = ink.copy(alpha = 0.16f),
                        tint = ink,
                        onClick = { CapsuleRuntime.stopwatchControl?.invoke(false) }
                    )
                    RingedActionButton(
                        icon = Icons.Rounded.Flag,
                        desc = "Record lap",
                        ringColor = ink.copy(alpha = 0.88f),
                        tint = accentColor,
                        onClick = { CapsuleRuntime.stopwatchControl?.invoke(true) }
                    )
                } else {
                    RealActions(card, onAction, accentColor, ink, ringLast = !isCall)
                }
            }
        }

        card.liveInfo != null || card.progressStyle != null || card.progress != null || card.kind == "order" -> {
            LivePanel(card, scene, cameraClearTop, ink, secondary, canOpen, onOpen, onAction)
        }

        // 4) STANDARD NOTIFICATION / BATTERY / IDLE LAYOUT (uniform height, aligned top heading, full-width truncated body):
        else -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 14.dp, top = maxOf(10.dp, cameraClearTop - 2.dp), bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = canOpen, onClick = onOpen),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SourceImage(card, 34.dp, effectiveAccent, circle = true)
                        Text(
                            text = card.title.ifBlank { card.label },
                            style = a.typography.titleMedium.copy(fontSize = 15.5.sp, lineHeight = 19.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (card.kind == "notification") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (card.actions.isNotEmpty()) RealActions(card, onAction, effectiveAccent, ink, maxCount = 1)
                            CircleTonalAction(
                                icon = Icons.Rounded.Close,
                                desc = "Dismiss notification",
                                container = ink.copy(alpha = 0.14f),
                                tint = ink,
                                onClick = { onDismissNotice(card.id) }
                            )
                        }
                    }
                }
                if (card.detail.isNotBlank()) {
                    Text(
                        text = card.detail,
                        style = a.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 17.sp),
                        color = secondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 44.dp, end = 4.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = canOpen, onClick = onOpen)
                    )
                }
            }
        }
    }
}

@Composable
private fun CircleTonalAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    container: Color,
    tint: Color,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(container)
    ) {
        Icon(icon, desc, Modifier.size(21.dp), tint = tint)
    }
}

@Composable
private fun RingedActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    ringColor: Color,
    tint: Color,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .border(2.dp, ringColor, CircleShape)
    ) {
        Icon(icon, desc, Modifier.size(20.dp), tint = tint)
    }
}

@Composable
private fun RecordingDot(reduced: Boolean) {
    val alpha = if (reduced) 1f else {
        val t = rememberInfiniteTransition(label = "rec dot")
        t.animateFloat(0.45f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "dot alpha").value
    }
    Box(
        Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(Color(0xFFFF5238).copy(alpha = alpha))
            .semantics { contentDescription = "Recording active" }
    )
}

@Composable
private fun RecordingWaveform(reduced: Boolean, accentColor: Color) {
    val phase = if (reduced) 0f else {
        val t = rememberInfiniteTransition(label = "rec wave")
        t.animateFloat(0f, 6.283f, infiniteRepeatable(tween(1300, easing = LinearEasing)), label = "wave phase").value
    }
    Canvas(Modifier.size(44.dp, 30.dp)) {
        val bars = 9
        val step = size.width / bars
        repeat(bars) { i ->
            val env = sin(PI.toFloat() * (i + 0.5f) / bars)
            val amp = 0.25f + 0.72f * abs(sin(phase + i * 0.9f)) * env
            val h = size.height * amp
            val x = (i + 0.5f) * step
            val isCursor = i == bars / 2 + 1
            drawLine(
                color = if (isCursor) accentColor else Color.White.copy(alpha = 0.90f),
                start = Offset(x, (size.height - h) / 2f),
                end = Offset(x, (size.height + h) / 2f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun ActivityRingOverlay(
    card: ActivityCard,
    centerX: Float,
    centerY: Float,
    diameter: Float,
    alpha: Float,
    accent: Color,
    reduced: Boolean
) {
    val ringColor = card.progressStyle?.primaryColor?.let { Color(it) } ?: when (card.kind) {
        "recording" -> Color(0xFFFF5238)
        "battery" -> Color(0xFF5ED7A2)
        "timer" -> Color(0xFFFFB56B)
        "order" -> Color(0xFF5ED7A2)
        else -> accent
    }
    val fraction = card.effectiveProgress
    val animatedSweep by animateFloatAsState(
        targetValue = (fraction ?: 1f).coerceIn(0.08f, 1f),
        animationSpec = tween(if (reduced) 0 else 480, easing = FastOutSlowInEasing),
        label = "ring sweep"
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        val strokePx = 2.dp.toPx()
        val topLeft = Offset(centerX - diameter / 2f, centerY - diameter / 2f)
        val arcSize = Size(diameter, diameter)
        drawArc(
            color = ringColor.copy(alpha = 0.22f * alpha),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
        drawArc(
            color = ringColor.copy(alpha = 0.88f * alpha),
            startAngle = -90f,
            sweepAngle = 360f * animatedSweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ProgressStyleBar(
    progressStyle: CapsuleProgress?,
    fallbackFraction: Float?,
    fallbackAccent: Color,
    trackColor: Color,
    reduced: Boolean
) {
    val indeterminate = progressStyle?.indeterminate == true
    val targetFraction = (progressStyle?.fraction ?: fallbackFraction ?: 0f).coerceIn(0f, 1f)
    val smoothFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(if (reduced) 0 else 480, easing = FastOutSlowInEasing),
        label = "delivery progress"
    )
    val wavePhase = if (!reduced && (indeterminate || smoothFraction > 0.005f)) {
        val transition = rememberInfiniteTransition(label = "live progress wave")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
            label = "live progress phase"
        ).value
    } else 0f
    val trackerBitmap = remember(progressStyle?.trackerIcon) {
        progressStyle?.trackerIcon?.asImageBitmap()
    }
    val startBitmap = remember(progressStyle?.startIcon) {
        progressStyle?.startIcon?.asImageBitmap()
    }
    val endBitmap = remember(progressStyle?.endIcon) {
        progressStyle?.endIcon?.asImageBitmap()
    }

    if (indeterminate && reduced) {
        Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(trackColor))
        return
    }
    if (indeterminate) {
        LinearWavyProgressIndicator(
            modifier = Modifier.fillMaxWidth().height(10.dp),
            color = fallbackAccent,
            trackColor = trackColor,
            wavelength = 22.dp,
            waveSpeed = 14.dp
        )
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (startBitmap != null) {
            Image(bitmap = startBitmap, contentDescription = null, modifier = Modifier.size(16.dp), contentScale = ContentScale.Fit)
        }
        BoxWithConstraints(
            modifier = Modifier.weight(1f).height(20.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val segments = progressStyle?.segments.orEmpty()
            val totalLen = segments.sumOf { it.length }.takeIf { it > 0 } ?: progressStyle?.max ?: 0

            Canvas(modifier = Modifier.fillMaxWidth().height(12.dp).align(Alignment.Center)) {
                val centerY = size.height / 2f
                val strokePx = 3.8.dp.toPx()
                val wavelengthPx = 20.dp.toPx().coerceAtLeast(8f)
                val ampPx = if (reduced || smoothFraction <= 0.005f) 0f else 2.4.dp.toPx()
                val progressX = (size.width * smoothFraction).coerceIn(0f, size.width)
                val gapPx = if (progressX > 0f && progressX < size.width) 4.dp.toPx() else 0f

                fun waveY(x: Float): Float {
                    if (ampPx <= 0f) return centerY
                    val theta = (x / wavelengthPx) * (2f * PI.toFloat()) - wavePhase
                    return centerY + sin(theta) * ampPx
                }

                fun drawWaveSlice(startX: Float, endX: Float, color: Color) {
                    if (endX <= startX + 0.5f) return
                    val path = Path()
                    val stepPx = 2.dp.toPx().coerceIn(2f, 6f)
                    path.moveTo(startX, waveY(startX))
                    var x = startX + stepPx
                    while (x < endX) {
                        path.lineTo(x, waveY(x))
                        x += stepPx
                    }
                    path.lineTo(endX, waveY(endX))
                    drawPath(
                        path = path,
                        color = color,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                val trackStart = (progressX + gapPx).coerceAtMost(size.width)
                if (trackStart < size.width - 0.5f) {
                    drawLine(
                        color = trackColor,
                        start = Offset(trackStart, centerY),
                        end = Offset(size.width, centerY),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                }

                if (segments.isNotEmpty() && totalLen > 0) {
                    var cursor = 0f
                    segments.forEach { seg ->
                        val segW = size.width * (seg.length.toFloat() / totalLen.toFloat())
                        val segEnd = cursor + segW
                        val segColor = if (seg.color != 0) Color(seg.color) else fallbackAccent
                        val filledRight = minOf(segEnd, progressX)
                        drawWaveSlice(cursor, filledRight, segColor)
                        cursor = segEnd
                    }
                } else {
                    drawWaveSlice(0f, progressX, fallbackAccent)
                }

                if (totalLen > 0) {
                    progressStyle?.points.orEmpty().forEach { pt ->
                        val px = (pt.position.toFloat() / totalLen.toFloat()).coerceIn(0f, 1f) * size.width
                        val py = if (px <= progressX) waveY(px) else centerY
                        val dotColor = if (pt.color != 0) Color(pt.color) else fallbackAccent
                        drawCircle(color = dotColor, radius = strokePx * 0.9f, center = Offset(px, py))
                    }
                }
            }

            val trackerSize = 20.dp
            val trackerSizePx = with(density) { trackerSize.toPx() }
            val trackerOffsetX = (widthPx * smoothFraction - trackerSizePx / 2f)
                .coerceIn(0f, (widthPx - trackerSizePx).coerceAtLeast(0f))
            if (trackerBitmap != null) {
                Image(
                    bitmap = trackerBitmap,
                    contentDescription = null,
                    modifier = Modifier.offset { IntOffset(trackerOffsetX.roundToInt(), 0) }.size(trackerSize).align(Alignment.CenterStart),
                    contentScale = ContentScale.Fit
                )
            } else {
                val dotSize = 10.dp
                val dotPx = with(density) { dotSize.toPx() }
                val dotOffsetX = (widthPx * smoothFraction - dotPx / 2f)
                    .coerceIn(0f, (widthPx - dotPx).coerceAtLeast(0f))
                Box(
                    modifier = Modifier
                        .offset { IntOffset(dotOffsetX.roundToInt(), 0) }
                        .size(dotSize)
                        .clip(CircleShape)
                        .background(fallbackAccent)
                        .align(Alignment.CenterStart)
                )
            }
        }
        if (endBitmap != null) {
            Image(bitmap = endBitmap, contentDescription = null, modifier = Modifier.size(16.dp), contentScale = ContentScale.Fit)
        }
    }
}

@Composable
private fun RealActions(
    card: ActivityCard,
    onAction: (CapsuleAction) -> Unit,
    accent: Color,
    ink: Color,
    maxCount: Int = 2,
    ringLast: Boolean = false
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val visible = card.actions.take(maxCount)
        visible.forEachIndexed { idx, action ->
            val isStop = action.title.contains("stop", true) || action.title.contains("cancel", true)
            val callIcon = when {
                card.kind != "call" -> null
                action.title.contains("answer", true) || action.title.contains("accept", true) -> Icons.Rounded.Call
                action.title.contains("decline", true) || action.title.contains("hang up", true) ||
                    action.title.contains("end call", true) -> Icons.Rounded.CallEnd
                action.title.contains("unmute", true) -> Icons.Rounded.Mic
                action.title.contains("mute", true) -> Icons.Rounded.MicOff
                else -> null
            }
            val ringed = ringLast && idx == visible.lastIndex && visible.size >= 2
            IconButton(
                onClick = { onAction(action) },
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .then(
                        if (ringed) Modifier.border(2.dp, ink.copy(alpha = 0.90f), CircleShape)
                        else Modifier.background(ink.copy(alpha = 0.16f))
                    )
            ) {
                if (callIcon != null) {
                    Icon(callIcon, action.title, Modifier.size(21.dp), tint = when (callIcon) {
                        Icons.Rounded.Call -> Color(0xFF4BC880)
                        Icons.Rounded.CallEnd -> Color(0xFFFF635F)
                        else -> ink
                    })
                } else if (ringed && isStop) {
                    Icon(Icons.Rounded.Stop, action.title, Modifier.size(21.dp), tint = accent)
                } else if (action.icon != null) {
                    Image(
                        action.icon.asImageBitmap(),
                        action.title,
                        Modifier.size(21.dp),
                        colorFilter = ColorFilter.tint(if (ringed) accent else ink)
                    )
                } else {
                    Icon(
                        when {
                            action.title.contains("pause", true) -> Icons.Rounded.Pause
                            action.title.contains("play", true) || action.title.contains("resume", true) -> Icons.Rounded.PlayArrow
                            isStop -> Icons.Rounded.Stop
                            action.title.contains("lap", true) -> Icons.Rounded.Flag
                            else -> Icons.Rounded.MoreHoriz
                        },
                        action.title,
                        Modifier.size(21.dp),
                        tint = if (ringed) accent else ink
                    )
                }
            }
        }
    }
}

@Composable
private fun SourceImage(
    card: ActivityCard,
    size: Dp,
    accent: Color,
    preferArtwork: Boolean = false,
    circle: Boolean = false
) {
    val bitmap = if (preferArtwork) card.artwork ?: card.icon else card.icon
    val clipShape = if (circle) CircleShape else RoundedCornerShape(if (preferArtwork) 6.dp else 7.dp)
    Box(
        Modifier
            .size(size)
            .clip(clipShape)
            .background(accent.copy(alpha = if (preferArtwork) 0.16f else 0f)),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(bitmap.asImageBitmap(), card.label, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Icon(
                when (card.kind) {
                    "music" -> Icons.Rounded.MusicNote
                    "battery" -> Icons.Rounded.BatteryChargingFull
                    "timer" -> Icons.Rounded.Timer
                    "order" -> Icons.Rounded.LocalShipping
                    "call" -> Icons.Rounded.Call
                    "camera" -> Icons.Rounded.CameraAlt
                    "recording" -> Icons.Rounded.Mic
                    "idle" -> Icons.Rounded.Apps
                    else -> Icons.Rounded.Notifications
                },
                card.label,
                Modifier.size(if (preferArtwork) size * 0.65f else size * 0.85f),
                tint = accent
            )
        }
    }
}

@Composable
private fun ChargingGlyph(reduced: Boolean, colour: Color) {
    val fill = remember { Animatable(0f) }
    LaunchedEffect(reduced) {
        if (reduced) fill.snapTo(1f) else fill.animateTo(1f, tween(850, easing = FastOutSlowInEasing))
    }
    Box(
        Modifier
            .size(20.dp, 12.dp)
            .clip(RoundedCornerShape(3.5.dp))
            .background(colour.copy(alpha = 0.24f))
            .semantics { contentDescription = "Charging" },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(fill.value).background(colour))
        Icon(Icons.Rounded.Bolt, null, Modifier.align(Alignment.Center).size(11.dp), tint = Color(0xFF13271B))
    }
}

@Composable
private fun PlaybackGlyph(playing: Boolean, reduced: Boolean, colour: Color) {
    if (reduced || !ValueAnimator.areAnimatorsEnabled()) {
        Icon(if (playing) Icons.Rounded.GraphicEq else Icons.Rounded.Pause, if (playing) "Playing" else "Paused", Modifier.size(17.dp), tint = colour)
        return
    }
    val energy by animateFloatAsState(if (playing) 1f else 0f, tween(260), label = "Waveform energy")
    val phase = if (playing || energy > 0f) {
        rememberInfiniteTransition(label = "playing indicator").animateFloat(
            0f, 6.283f, infiniteRepeatable(tween(1500, easing = LinearEasing)), label = "playback activity"
        )
    } else null
    Canvas(Modifier.size(18.dp, 13.dp).semantics { contentDescription = if (playing) "Playing" else "Paused" }) {
        repeat(4) { i ->
            val h = size.height * (0.22f + energy * (0.06f + 0.68f * abs(sin((phase?.value ?: 0f) + i * 1.1f))))
            val x = (i + 0.5f) * size.width / 4
            drawLine(colour, Offset(x, (size.height - h) / 2), Offset(x, (size.height + h) / 2), strokeWidth = size.width / 9.5f, cap = StrokeCap.Round)
        }
    }
}

private fun resolveAccent(card: ActivityCard, a: CapsuleAppearance) = when (card.kind) {
    "battery" -> Color(0xFF5ED7A2)
    "timer" -> Color(0xFFFFB56B)
    "order" -> Color(0xFF5ED7A2)
    "recording" -> Color(0xFFFF5238)
    else -> a.accent
}

private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
internal fun clock(ms: Long): String { val s = (ms / 1000).coerceAtLeast(0); return "%d:%02d".format(s / 60, s % 60) }
private fun timerValue(card: ActivityCard, now: Long) = when {
    card.clockMetric != null -> clock(card.clockMetric.valueMs())
    card.timerEnd != null -> clock(card.timerEnd - now)
    card.timerStart != null -> clock(now - card.timerStart)
    else -> card.title
}
