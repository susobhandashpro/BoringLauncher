package com.susobhandash.boringlauncher.ui.widgets

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.susobhandash.utilities.buddy.BuddyRuntime
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.ui.theme.ThemedActionPill
import com.susobhandash.boringlauncher.ui.theme.ThemedLauncherDialog
import com.susobhandash.boringlauncher.ui.theme.launcherTextFieldColors
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics
import kotlinx.coroutines.delay
import java.util.Date
import kotlin.math.sin

/**
 * Animated Teddy celebrating a logged coffee cup using Jetpack Compose Canvas animations
 * (unavailable in standard Android 3rd-party RemoteViews widgets).
 */
@Composable
fun AnimatedTeddyCoffeeArt(
    modifier: Modifier = Modifier,
    animated: Boolean = true
) {
    val reducedEffects = BoringThemeTokens.reducedEffects
    val runMotion = animated && !reducedEffects

    val popScale = remember { Animatable(if (runMotion) 0.4f else 1f) }
    LaunchedEffect(runMotion) {
        if (runMotion) {
            popScale.snapTo(0.4f)
            popScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        } else {
            popScale.snapTo(1f)
        }
    }

    val motionPhase = if (runMotion) {
        val transition = rememberInfiniteTransition(label = "teddyCoffeeMotion")
        val sway by transition.animateFloat(
            initialValue = -5.5f,
            targetValue = 5.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 680, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "teddySway"
        )
        val hop by transition.animateFloat(
            initialValue = 0f,
            targetValue = -4.2f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "teddyHop"
        )
        val steamRise by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "teddySteam"
        )
        val heartPulse by transition.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.22f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 540, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "teddyHeart"
        )
        floatArrayOf(sway, hop, steamRise, heartPulse)
    } else {
        floatArrayOf(0f, 0f, 0.3f, 1f)
    }

    val swayDeg = motionPhase[0]
    val hopUnits = motionPhase[1]
    val steamPhase = motionPhase[2]
    val heartScale = motionPhase[3]

    Canvas(modifier = modifier) {
        val u = size.minDimension / 100f
        val furColor = Color(0xFFC68B59)
        val innerEarColor = Color(0xFFF2C6A0)
        val darkInk = Color(0xFF2B1B12)
        val blushColor = Color(0x88FF8DB0)
        val cupColor = Color(0xFFFDF8F2)
        val cupStrokeColor = Color(0xFFD9C7B8)
        val coffeeColor = Color(0xFF5A3421)
        val steamBaseColor = Color(0xFFFFF4E6)
        val heartColor = Color(0xFFFF6870)

        val enterScale = popScale.value
        scale(scale = enterScale, pivot = center) {
            // Pulsing & floating heart sparkle above right ear
            val heartYShift = -steamPhase * 6f * u
            val heartPivot = Offset(84.8f * u, 19f * u + heartYShift)
            scale(scale = heartScale, pivot = heartPivot) {
                drawCircle(heartColor, radius = 3.2f * u, center = Offset(82f * u, 16f * u + heartYShift))
                drawCircle(heartColor, radius = 3.2f * u, center = Offset(87.5f * u, 16f * u + heartYShift))
                val hp = Path().apply {
                    moveTo(79f * u, 17.5f * u + heartYShift)
                    lineTo(84.8f * u, 24.5f * u + heartYShift)
                    lineTo(90.6f * u, 17.5f * u + heartYShift)
                    close()
                }
                drawPath(hp, color = heartColor)
            }

            // Rising coffee steam curls above mug
            for (sx in listOf(41f, 51f)) {
                val rise = steamPhase * 10f * u
                val steamAlpha = (1f - steamPhase * 0.75f).coerceIn(0.15f, 0.85f)
                val waveOffset = sin((steamPhase * 6.283f + sx).toDouble()).toFloat() * 2.5f * u
                val sp = Path().apply {
                    moveTo(sx * u, 49f * u - rise * 0.5f)
                    cubicTo(
                        (sx - 4f) * u + waveOffset, 43f * u - rise * 0.7f,
                        (sx + 4f) * u - waveOffset, 37f * u - rise * 0.9f,
                        sx * u + waveOffset * 0.4f, 30f * u - rise
                    )
                }
                drawPath(
                    path = sp,
                    color = steamBaseColor.copy(alpha = steamAlpha),
                    style = Stroke(width = 2.4f * u, cap = StrokeCap.Round)
                )
            }

            translate(left = 0f, top = hopUnits * u) {
                rotate(degrees = swayDeg, pivot = Offset(50f * u, 68f * u)) {
                    // Ears
                    drawCircle(furColor, radius = 11f * u, center = Offset(27f * u, 24f * u))
                    drawCircle(furColor, radius = 11f * u, center = Offset(73f * u, 24f * u))
                    drawCircle(innerEarColor, radius = 6.2f * u, center = Offset(27f * u, 24f * u))
                    drawCircle(innerEarColor, radius = 6.2f * u, center = Offset(73f * u, 24f * u))

                    // Body
                    drawOval(
                        color = furColor,
                        topLeft = Offset(23f * u, 56f * u),
                        size = Size(54f * u, 40f * u)
                    )

                    // Head
                    drawOval(
                        color = furColor,
                        topLeft = Offset(22f * u, 20f * u),
                        size = Size(56f * u, 46f * u)
                    )

                    // Muzzle
                    drawOval(
                        color = innerEarColor,
                        topLeft = Offset(36f * u, 42f * u),
                        size = Size(28f * u, 18f * u)
                    )

                    // Happy eyes & rosy cheeks
                    drawCircle(darkInk, radius = 3.4f * u, center = Offset(38f * u, 38f * u))
                    drawCircle(darkInk, radius = 3.4f * u, center = Offset(62f * u, 38f * u))
                    drawCircle(blushColor, radius = 4.5f * u, center = Offset(30f * u, 47f * u))
                    drawCircle(blushColor, radius = 4.5f * u, center = Offset(70f * u, 47f * u))

                    // Nose & smile
                    drawOval(
                        color = darkInk,
                        topLeft = Offset(45.5f * u, 44f * u),
                        size = Size(9f * u, 5.5f * u)
                    )
                    drawArc(
                        color = darkInk,
                        startAngle = 18f,
                        sweepAngle = 144f,
                        useCenter = false,
                        topLeft = Offset(43f * u, 47f * u),
                        size = Size(14f * u, 8f * u),
                        style = Stroke(width = 2.2f * u, cap = StrokeCap.Round)
                    )

                    // Coffee mug held in front (subtle sip bounce)
                    val mugShiftY = (hopUnits * 0.45f) * u
                    // Handle
                    drawArc(
                        color = cupStrokeColor,
                        startAngle = -90f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(59f * u, 63f * u + mugShiftY),
                        size = Size(16f * u, 17f * u),
                        style = Stroke(width = 2.6f * u)
                    )
                    drawRoundRect(
                        color = cupColor,
                        topLeft = Offset(34f * u, 56f * u + mugShiftY),
                        size = Size(32f * u, 32f * u),
                        cornerRadius = CornerRadius(7f * u, 7f * u)
                    )
                    drawRoundRect(
                        color = cupStrokeColor,
                        topLeft = Offset(34f * u, 56f * u + mugShiftY),
                        size = Size(32f * u, 32f * u),
                        cornerRadius = CornerRadius(7f * u, 7f * u),
                        style = Stroke(width = 2.4f * u)
                    )
                    // Coffee rim
                    drawOval(
                        color = coffeeColor,
                        topLeft = Offset(36f * u, 56f * u + mugShiftY),
                        size = Size(28f * u, 7f * u)
                    )

                    // Paws hugging the mug
                    drawOval(
                        color = furColor,
                        topLeft = Offset(23f * u, 64f * u + mugShiftY),
                        size = Size(16f * u, 14f * u)
                    )
                    drawOval(
                        color = furColor,
                        topLeft = Offset(61f * u, 64f * u + mugShiftY),
                        size = Size(16f * u, 14f * u)
                    )
                }
            }
        }
    }
}

/**
 * Built-in Coffee Tracker widget ported from BoringWidgets with Compose-animated Teddy celebrations.
 */
@Composable
fun CoffeeTrackerWidgetCard(
    config: CoffeeTrackerConfig,
    isMoveSource: Boolean,
    onUpdateConfig: (CoffeeTrackerConfig) -> Unit,
    modifier: Modifier = Modifier,
    onMoveSelect: () -> Unit = {},
    inMoveMode: Boolean = false
) {
    val context = LocalContext.current
    val haptics = rememberBoringHaptics()
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showManageDialog by remember { mutableStateOf(false) }

    val handleConfigUpdate: (CoffeeTrackerConfig) -> Unit = { updated ->
        val prevTotal = config.entries.sumOf { it.count }
        val nextTotal = updated.entries.sumOf { it.count }
        onUpdateConfig(updated)
        if (nextTotal != prevTotal) {
            BuddyRuntime.syncCoffeeTotal(
                context = context,
                totalCount = nextTotal,
                isIncrement = nextTotal > prevTotal
            )
        } else if (updated.entries.size < config.entries.size && updated.entries.isEmpty()) {
            BuddyRuntime.syncCoffeeTotal(
                context = context,
                totalCount = 0,
                isIncrement = false
            )
        }
    }

    val recordEntryTap: (String) -> Unit = { entryId ->
        if (inMoveMode) {
            onMoveSelect()
        } else {
            val tapNow = System.currentTimeMillis()
            nowMs = tapNow
            haptics.confirm()
            handleConfigUpdate(config.recordTap(entryId, tapNow))
        }
    }
    val undoEntryTap: (String) -> Unit = { entryId ->
        if (inMoveMode) {
            onMoveSelect()
        } else {
            haptics.tap()
            handleConfigUpdate(config.undoTap(entryId))
        }
    }

    val nextExpiryMs = remember(config.entries) {
        config.entries.maxOfOrNull { it.celebrateUntilEpochMs } ?: 0L
    }
    LaunchedEffect(nextExpiryMs) {
        val current = System.currentTimeMillis()
        nowMs = current
        if (nextExpiryMs > current) {
            delay((nextExpiryMs - current) + 60L)
            nowMs = System.currentTimeMillis()
            if (config.entries.any { it.celebrateUntilEpochMs > 0L }) {
                handleConfigUpdate(config.clearCelebrations())
            }
        } else if (config.entries.any { it.celebrateUntilEpochMs > 0L }) {
            handleConfigUpdate(config.clearCelebrations())
        }
    }

    ThemeWidgetSurface(
        transparentBackground = config.transparentBackground,
        isMoveSource = isMoveSource,
        modifier = modifier
    ) {
        val cardTokens = BoringThemeTokens.surfaces
        val accent = MaterialTheme.colorScheme.primary
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            val boxMaxWidth = maxWidth
            val boxMaxHeight = maxHeight
            val isExtraSmall = boxMaxWidth < 115.dp || boxMaxHeight < 100.dp
            val compactHeader = boxMaxWidth < 155.dp
            val hideHeader = boxMaxWidth < 115.dp && boxMaxHeight < 86.dp
            val wideMode = boxMaxWidth >= boxMaxHeight * 1.05f && boxMaxWidth >= 165.dp

            Column(modifier = Modifier.fillMaxSize()) {
                if (!hideHeader) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    if (inMoveMode) onMoveSelect() else {
                                        haptics.tap()
                                        showManageDialog = true
                                    }
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocalCafe,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (compactHeader) "Coffee" else "Coffee Tracker",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = cardTokens.contentOnOverlay,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = cardTokens.badgeContainer,
                            border = BorderStroke(0.75.dp, cardTokens.cardBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    if (inMoveMode) onMoveSelect() else {
                                        haptics.tap()
                                        showManageDialog = true
                                    }
                                }
                        ) {
                            Text(
                                text = if (compactHeader) "＋" else "＋ Edit",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }

                if (config.entries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(cardTokens.badgeContainer.copy(alpha = if (config.transparentBackground) 0.14f else 0.34f))
                            .clickable {
                                if (inMoveMode) onMoveSelect() else showManageDialog = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Tap ＋ Edit to add names or coffee types",
                            style = MaterialTheme.typography.bodySmall,
                            color = cardTokens.mutedOnOverlay
                        )
                    }
                } else if (isExtraSmall) {
                    val primary = config.entries.first()
                    CoffeeEntryCard(
                        entry = primary,
                        celebrating = primary.isCelebrating(nowMs),
                        compact = true,
                        wideRow = false,
                        transparentBackground = config.transparentBackground,
                        onTap = { recordEntryTap(primary.id) },
                        onUndo = { undoEntryTap(primary.id) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                } else if (wideMode && config.entries.size <= 3) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        config.entries.forEach { entry ->
                            CoffeeEntryCard(
                                entry = entry,
                                celebrating = entry.isCelebrating(nowMs),
                                compact = config.entries.size >= 3 || boxMaxHeight < 130.dp,
                                wideRow = true,
                                transparentBackground = config.transparentBackground,
                                onTap = { recordEntryTap(entry.id) },
                                onUndo = { undoEntryTap(entry.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                } else if (wideMode) {
                    val rows = config.entries.chunked((config.entries.size + 1) / 2)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rows.forEach { chunk ->
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                chunk.forEach { entry ->
                                    CoffeeEntryCard(
                                        entry = entry,
                                        celebrating = entry.isCelebrating(nowMs),
                                        compact = true,
                                        wideRow = true,
                                        transparentBackground = config.transparentBackground,
                                        onTap = { recordEntryTap(entry.id) },
                                        onUndo = { undoEntryTap(entry.id) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        config.entries.forEach { entry ->
                            CoffeeEntryCard(
                                entry = entry,
                                celebrating = entry.isCelebrating(nowMs),
                                compact = boxMaxHeight < 170.dp || config.entries.size >= 3,
                                wideRow = false,
                                transparentBackground = config.transparentBackground,
                                onTap = { recordEntryTap(entry.id) },
                                onUndo = { undoEntryTap(entry.id) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }

    if (showManageDialog) {
        CoffeeTrackerManageDialog(
            config = config,
            onSave = handleConfigUpdate,
            onDismiss = { showManageDialog = false }
        )
    }
}

@Composable
private fun CoffeeEntryCard(
    entry: CoffeeEntry,
    celebrating: Boolean,
    compact: Boolean,
    wideRow: Boolean,
    transparentBackground: Boolean,
    onTap: () -> Unit,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cardTokens = BoringThemeTokens.surfaces
    val accent = MaterialTheme.colorScheme.primary
    val reducedEffects = BoringThemeTokens.reducedEffects
    val bgAlpha = when {
        celebrating -> 0.24f
        transparentBackground -> 0.16f
        else -> 0.44f
    }
    val bgColor = if (celebrating) {
        accent.copy(alpha = bgAlpha)
    } else {
        cardTokens.badgeContainer.copy(alpha = bgAlpha)
    }
    val shape = RoundedCornerShape(14.dp)

    val subtitle = when {
        celebrating -> "Cheers!"
        entry.lastTapEpochMs > 0L -> DateFormat.getTimeFormat(context).format(Date(entry.lastTapEpochMs))
        else -> "Tap +1"
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .then(
                if (celebrating) {
                    Modifier.border(1.2.dp, accent.copy(alpha = 0.72f), shape)
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTap
            )
            .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = if (compact) 6.dp else 8.dp)
    ) {
        if (wideRow) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = entry.label,
                        style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = cardTokens.contentOnOverlay,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (entry.canUndo) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(cardTokens.badgeContainer)
                                .clickable(onClick = onUndo),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Undo,
                                contentDescription = "Undo ${entry.label}",
                                tint = cardTokens.badgeContent,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        AnimatedCoffeeCountText(
                            count = entry.count,
                            color = if (celebrating) accent else cardTokens.contentOnOverlay,
                            fontSizeSp = if (compact) 20 else 25,
                            reducedEffects = reducedEffects
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = if (compact) 10.sp else 11.sp,
                            fontWeight = if (celebrating) FontWeight.Bold else FontWeight.Normal,
                            color = if (celebrating) accent else cardTokens.mutedOnOverlay,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    AnimatedVisibility(
                        visible = celebrating,
                        enter = fadeIn() + scaleIn(initialScale = 0.65f),
                        exit = fadeOut() + scaleOut(targetScale = 0.75f)
                    ) {
                        AnimatedTeddyCoffeeArt(
                            modifier = Modifier.size(if (compact) 34.dp else 44.dp),
                            animated = true
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = cardTokens.contentOnOverlay,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (celebrating) FontWeight.Bold else FontWeight.Normal,
                        color = if (celebrating) accent else cardTokens.mutedOnOverlay,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                AnimatedVisibility(
                    visible = celebrating,
                    enter = fadeIn() + scaleIn(initialScale = 0.65f),
                    exit = fadeOut() + scaleOut(targetScale = 0.75f)
                ) {
                    AnimatedTeddyCoffeeArt(
                        modifier = Modifier.size(if (compact) 32.dp else 40.dp),
                        animated = true
                    )
                }

                AnimatedCoffeeCountText(
                    count = entry.count,
                    color = if (celebrating) accent else cardTokens.contentOnOverlay,
                    fontSizeSp = if (compact) 19 else 23,
                    reducedEffects = reducedEffects
                )

                if (entry.canUndo) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(cardTokens.badgeContainer)
                            .clickable(onClick = onUndo),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Undo,
                            contentDescription = "Undo ${entry.label}",
                            tint = cardTokens.badgeContent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedCoffeeCountText(
    count: Int,
    color: Color,
    fontSizeSp: Int,
    reducedEffects: Boolean
) {
    if (reducedEffects) {
        Text(
            text = count.toString(),
            fontSize = fontSizeSp.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
            maxLines = 1
        )
    } else {
        AnimatedContent(
            targetState = count,
            transitionSpec = {
                (fadeIn() + scaleIn(initialScale = 0.82f))
                    .togetherWith(fadeOut() + scaleOut(targetScale = 1.12f))
            },
            label = "coffee_count_anim"
        ) { target ->
            Text(
                text = target.toString(),
                fontSize = fontSizeSp.sp,
                fontWeight = FontWeight.Bold,
                color = color,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CoffeeTrackerManageDialog(
    config: CoffeeTrackerConfig,
    onSave: (CoffeeTrackerConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = rememberBoringHaptics()
    var labelDraft by remember { mutableStateOf("") }
    var renamingTarget by remember { mutableStateOf<CoffeeEntry?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(config.entries) {
        nowMs = System.currentTimeMillis()
        val maxExp = config.entries.maxOfOrNull { it.celebrateUntilEpochMs } ?: 0L
        if (maxExp > nowMs) {
            delay((maxExp - nowMs) + 60L)
            nowMs = System.currentTimeMillis()
        }
    }

    fun addCurrent() {
        val trimmed = labelDraft.trim()
        if (trimmed.isEmpty()) return
        haptics.confirm()
        onSave(config.addEntry(trimmed))
        labelDraft = ""
    }

    ThemedLauncherDialog(
        title = "Coffee Tracker",
        subtitle = "Add up to ${CoffeeTrackerConfig.MAX_ENTRIES} people or coffee types",
        onDismiss = onDismiss
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = labelDraft,
                onValueChange = { labelDraft = it.take(24) },
                placeholder = { Text("e.g. Alex or Espresso") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { addCurrent() }),
                colors = launcherTextFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            Button(
                enabled = labelDraft.isNotBlank() && config.entries.size < CoffeeTrackerConfig.MAX_ENTRIES,
                onClick = { addCurrent() }
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add")
            }
        }

        if (config.entries.isEmpty()) {
            Text(
                text = "No entries yet. Add someone or a brew above.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(config.entries, key = { it.id }) { entry ->
                    val celebrating = entry.isCelebrating(nowMs)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (celebrating) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                val t = System.currentTimeMillis()
                                nowMs = t
                                haptics.confirm()
                                onSave(config.recordTap(entry.id, t))
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append("${entry.count} cup${if (entry.count == 1) "" else "s"}")
                                        if (entry.lastTapEpochMs > 0L) {
                                            append(" · ")
                                            append(DateFormat.getTimeFormat(context).format(Date(entry.lastTapEpochMs)))
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            AnimatedVisibility(
                                visible = celebrating,
                                enter = fadeIn() + scaleIn(initialScale = 0.65f),
                                exit = fadeOut() + scaleOut(targetScale = 0.75f)
                            ) {
                                AnimatedTeddyCoffeeArt(
                                    modifier = Modifier.size(38.dp),
                                    animated = true
                                )
                            }

                            if (entry.canUndo) {
                                IconButton(
                                    onClick = {
                                        haptics.tap()
                                        onSave(config.undoTap(entry.id))
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "Undo", modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(
                                onClick = {
                                    haptics.tap()
                                    renamingTarget = entry
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Rename", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    haptics.tap()
                                    onSave(config.removeEntry(entry.id))
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (config.entries.any { it.count > 0 }) {
                TextButton(onClick = { showResetConfirm = true }) {
                    Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset all")
                }
            } else {
                Spacer(Modifier.width(1.dp))
            }
            ThemedActionPill(label = "Done", primary = true, onClick = onDismiss)
        }
    }

    renamingTarget?.let { target ->
        var renameDraft by remember(target.id) { mutableStateOf(target.label) }
        AlertDialog(
            onDismissRequest = { renamingTarget = null },
            title = { Text("Rename item") },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it.take(24) },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSave(config.renameEntry(target.id, renameDraft))
                    renamingTarget = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renamingTarget = null }) { Text("Cancel") }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset all coffee counters?") },
            text = { Text("Sets all counts back to 0 while keeping your people and coffee types.") },
            confirmButton = {
                Button(onClick = {
                    haptics.confirm()
                    onSave(config.resetAllCounts())
                    showResetConfirm = false
                }) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
