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
import androidx.compose.foundation.gestures.detectDragGestures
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
    onCollapse: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpen: () -> Unit,
    onMedia: (Int) -> Unit,
    onAction: (CapsuleAction) -> Unit,
    onDismissNotice: (String) -> Unit = {},
    onEngage: () -> Unit,
    onProgress: (Float) -> Unit,
    onSettled: (PillMode) -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float, Float) -> Unit,
    onDragEnd: (Float, Float, Boolean) -> Unit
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

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(scene.card.id, scene.ongoingCard?.id) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }

    val cardCache = remember { LinkedHashMap<String, ActivityCard>() }
    SideEffect {
        cardCache[scene.card.id] = scene.card
        if (cardCache.size > 8) cardCache.remove(cardCache.keys.first())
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
    val borderColor = lerp(Color(0x1CFFFFFF), expandedBorder, pExpand)
    val borderStroke = with(density) { (0.6f).dp }
    val shape = RoundedCornerShape(with(density) { cornerPx.toDp() })

    val pillWidthDp = with(density) { pillWidthPx.toDp() }
    val pillHeightDp = with(density) { pillHeightPx.toDp() }
    val pillOffsetX = pillLeftPx.roundToInt()
    val pillOffsetY = pillTopPx.roundToInt()

    val isExpandedInteractive = scene.expanded || pExpand > 0.35f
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
                detectDragGestures(
                    onDragStart = {
                        tracker.resetTracking()
                        onDragStart()
                    },
                    onDragCancel = { onDragEnd(0f, 0f, true) },
                    onDragEnd = {
                        val vel = tracker.calculateVelocity()
                        onDragEnd(vel.x, vel.y, false)
                    }
                ) { change, amount ->
                    tracker.addPosition(change.uptimeMillis, change.position)
                    change.consume()
                    onDrag(amount.x, amount.y)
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

            // Single unified morphing pill surface anchored around the physical camera cutout.
            Box(
                modifier = Modifier
                    .offset { IntOffset(pillOffsetX, pillOffsetY) }
                    .size(pillWidthDp, pillHeightDp)
                    .then(dragModifier)
                    .clip(shape)
                    .background(bgColor)
                    .border(borderStroke, borderColor, shape)
                    .then(
                        if (!isExpandedInteractive) {
                            Modifier.clickable(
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
                    CompactPillRow(
                        card = displayedCompact,
                        cameraWidth = with(density) { g.cameraWidth.toDp() },
                        accent = resolveAccent(displayedCompact, a),
                        typography = a.typography,
                        reduced = scene.reduced,
                        now = now,
                        alpha = pillContentAlpha,
                        isPeek = scene.previewing
                    )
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
                                translationX = scene.swipeOffsetX
                            }
                    ) {
                        AnimatedContent(
                            targetState = scene.card.id,
                            transitionSpec = {
                                val ms = if (scene.reduced) 0 else 220
                                val dir = if (scene.switchDirection >= 0) 1 else -1
                                (slideInHorizontally(tween(ms, easing = FastOutSlowInEasing)) { it / 6 * dir } +
                                    fadeIn(tween(ms)))
                                    .togetherWith(
                                        slideOutHorizontally(tween(ms, easing = FastOutSlowInEasing)) { -it / 6 * dir } +
                                            fadeOut(tween((ms * 0.65f).roundToInt()))
                                    )
                            },
                            label = "activity page"
                        ) { id ->
                            val displayed = if (id == scene.card.id) scene.card else cardCache[id] ?: scene.card
                            CompositionLocalProvider(LocalContentColor provides expandedInk) {
                                ExpandedCardBody(
                                    card = displayed,
                                    scene = scene,
                                    cameraClearTop = cameraClearTopDp,
                                    ink = expandedInk,
                                    secondary = expandedSecondary,
                                    accent = resolveAccent(displayed, a),
                                    now = now,
                                    onOpen = onOpen,
                                    onMedia = onMedia,
                                    onAction = onAction,
                                    onDismissNotice = onDismissNotice
                                )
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
            }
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
                card.kind == "battery" -> ChargingGlyph(reduced, tintColor)
                card.kind == "recording" -> RecordingDot(reduced)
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
                    text = if (card.timerStart != null) timerValue(card, now) else "Call",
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
                    color = tintColor,
                    style = typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                "camera" -> Text("Camera", color = IslandInk, style = typography.labelSmall, maxLines = 1)
                "order" -> Text(
                    text = card.shortText ?: card.label,
                    color = tintColor,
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

@Composable
private fun ExpandedCardBody(
    card: ActivityCard,
    scene: CapsuleScene,
    cameraClearTop: Dp,
    ink: Color,
    secondary: Color,
    accent: Color,
    now: Long,
    onOpen: () -> Unit,
    onMedia: (Int) -> Unit,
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
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 14.dp, end = 14.dp, top = 11.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(ink.copy(alpha = 0.08f))
                        .clickable(enabled = canOpen, onClick = onOpen),
                    contentAlignment = Alignment.Center
                ) {
                    val art = card.artwork ?: card.icon
                    if (art != null) {
                        Image(art.asImageBitmap(), card.label, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    } else {
                        Icon(Icons.Rounded.MusicNote, card.label, Modifier.size(34.dp), tint = effectiveAccent)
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
                        PlaybackGlyph(card.playing, scene.reduced, effectiveAccent)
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

                    // Sleek thin progress track + crisp Honor-style monochrome transport controls on ONE tight strip!
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        val duration = card.mediaDuration
                        val fraction = if (duration > 0) card.mediaPosition.toFloat() / duration else 0f
                        val smooth by animateFloatAsState(
                            targetValue = fraction,
                            animationSpec = tween(if (scene.reduced) 0 else 850, easing = LinearEasing),
                            label = "playback position"
                        )
                        if (duration > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Text(
                                    text = clock(card.mediaPosition),
                                    style = a.typography.labelSmall.copy(fontSize = 10.5.sp, fontFeatureSettings = "tnum"),
                                    color = secondary
                                )
                                LinearProgressIndicator(
                                    progress = { smooth.coerceIn(0f, 1f) },
                                    modifier = Modifier.weight(1f).height(3.dp).clip(CircleShape),
                                    color = ink.copy(alpha = 0.90f),
                                    trackColor = ink.copy(alpha = 0.16f),
                                    gapSize = 0.dp,
                                    drawStopIndicator = {}
                                )
                                Text(
                                    text = clock(duration),
                                    style = a.typography.labelSmall.copy(fontSize = 10.5.sp, fontFeatureSettings = "tnum"),
                                    color = secondary
                                )
                            }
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
                                    .background(ink.copy(alpha = 0.14f))
                            ) {
                                Icon(
                                    if (card.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    if (card.playing) "Pause" else "Play",
                                    Modifier.size(23.dp),
                                    tint = ink
                                )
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
                        RecordingWaveform(scene.reduced, accentColor)
                    }
                    Column {
                        Text(
                            text = timerValue(card, now),
                            style = a.typography.headlineSmall.copy(fontSize = 27.sp, lineHeight = 30.sp, fontFeatureSettings = "tnum"),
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

        // 3) ANDROID 16 ProgressStyle / DELIVERY / LIVE UPDATE LAYOUT (uniform expanded height, consistent top heading baseline):
        card.progressStyle != null || card.progress != null -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 16.dp, top = maxOf(10.dp, cameraClearTop - 2.dp), bottom = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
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
                        SourceImage(card, 38.dp, effectiveAccent, circle = true)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = card.title.ifBlank { card.label },
                                style = a.typography.titleMedium.copy(fontSize = 15.5.sp, lineHeight = 19.sp),
                                fontWeight = FontWeight.SemiBold,
                                color = ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (card.detail.isNotBlank()) {
                                Text(
                                    text = card.detail,
                                    style = a.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 16.sp),
                                    color = secondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (card.largeIcon != null) {
                        Image(
                            bitmap = card.largeIcon.asImageBitmap(),
                            contentDescription = card.label,
                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Fit
                        )
                    } else if (card.actions.isNotEmpty()) {
                        RealActions(card, onAction, effectiveAccent, ink, maxCount = 1)
                    }
                }
                ProgressStyleBar(
                    progressStyle = card.progressStyle,
                    fallbackFraction = card.progress,
                    fallbackAccent = effectiveAccent,
                    trackColor = ink.copy(alpha = 0.18f),
                    reduced = scene.reduced
                )
            }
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
    val trackerBitmap = remember(progressStyle?.trackerIcon) {
        progressStyle?.trackerIcon?.asImageBitmap()
    }
    val startBitmap = remember(progressStyle?.startIcon) {
        progressStyle?.startIcon?.asImageBitmap()
    }
    val endBitmap = remember(progressStyle?.endIcon) {
        progressStyle?.endIcon?.asImageBitmap()
    }

    if (indeterminate) {
        LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
            color = fallbackAccent,
            trackColor = trackColor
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

            Canvas(modifier = Modifier.fillMaxWidth().height(5.dp).align(Alignment.Center)) {
                val r = size.height / 2f
                val progressX = size.width * smoothFraction
                drawRoundRect(color = trackColor, cornerRadius = CornerRadius(r, r))
                if (segments.isNotEmpty() && totalLen > 0) {
                    var cursor = 0f
                    segments.forEach { seg ->
                        val segW = size.width * (seg.length.toFloat() / totalLen.toFloat())
                        val segEnd = cursor + segW
                        val segColor = if (seg.color != 0) Color(seg.color) else fallbackAccent
                        val filledRight = minOf(segEnd, progressX)
                        if (filledRight > cursor) {
                            drawRoundRect(
                                color = segColor,
                                topLeft = Offset(cursor, 0f),
                                size = Size((filledRight - cursor).coerceAtLeast(0f), size.height),
                                cornerRadius = CornerRadius(r, r)
                            )
                        }
                        cursor = segEnd
                    }
                } else if (progressX > 0f) {
                    drawRoundRect(
                        color = fallbackAccent,
                        topLeft = Offset.Zero,
                        size = Size(progressX, size.height),
                        cornerRadius = CornerRadius(r, r)
                    )
                }
                if (totalLen > 0) {
                    progressStyle?.points.orEmpty().forEach { pt ->
                        val px = (pt.position.toFloat() / totalLen.toFloat()).coerceIn(0f, 1f) * size.width
                        val dotColor = if (pt.color != 0) Color(pt.color) else fallbackAccent
                        drawCircle(color = dotColor, radius = size.height * 0.72f, center = Offset(px, size.height / 2f))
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
                if (ringed && isStop) {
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
    if (!playing || reduced) {
        Icon(if (playing) Icons.Rounded.GraphicEq else Icons.Rounded.Pause, if (playing) "Playing" else "Paused", Modifier.size(17.dp), tint = colour)
        return
    }
    val transition = rememberInfiniteTransition(label = "playing indicator")
    val phase by transition.animateFloat(0f, 6.283f, infiniteRepeatable(tween(1500, easing = LinearEasing)), label = "playback activity")
    Canvas(Modifier.size(18.dp, 13.dp).semantics { contentDescription = "Playback active" }) {
        repeat(4) { i ->
            val h = size.height * (0.28f + 0.68f * abs(sin(phase + i * 1.1f)))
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
private fun clock(ms: Long): String { val s = (ms / 1000).coerceAtLeast(0); return "%d:%02d".format(s / 60, s % 60) }
private fun timerValue(card: ActivityCard, now: Long) = when {
    card.clockMetric != null -> clock(card.clockMetric.valueMs())
    card.timerEnd != null -> clock(card.timerEnd - now)
    card.timerStart != null -> clock(now - card.timerStart)
    else -> card.title
}
