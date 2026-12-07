package com.susobhandash.boringlauncher.ui.minimal

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.data.apps.IconRenderConfig
import com.susobhandash.boringlauncher.data.apps.InstalledAppsRepository
import com.susobhandash.boringlauncher.data.db.AppOverrideEntity
import com.susobhandash.boringlauncher.data.notifications.ActiveNotificationItem
import com.susobhandash.boringlauncher.data.notifications.NotificationStackHelper
import com.susobhandash.boringlauncher.ui.theme.rememberBoringHaptics
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlinx.coroutines.launch

/**
 * Shared borderless swipeable notification card stack for Apps & Notifications (MM-04)
 * and revealed Focus mode (MM-06).
 */
@Composable
fun MinimalNotificationStackSection(
    notifications: List<ActiveNotificationItem>,
    hasAccess: Boolean,
    listenerConnected: Boolean,
    onRequestAccess: () -> Unit,
    onOpenNotification: (ActiveNotificationItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = MinimalTokens.palette
    val haptics = rememberBoringHaptics()
    val cards = remember(notifications) { NotificationStackHelper.deduplicateAndSort(notifications) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val reducedMotion = MinimalTokens.reducedMotion

    var activeIndex by remember { mutableIntStateOf(0) }
    var isAnimatingTransition by remember { mutableStateOf(false) }
    val dragOffsetPx = remember { Animatable(0f) }

    val topKey = cards.firstOrNull()?.key
    LaunchedEffect(topKey) {
        activeIndex = 0
        dragOffsetPx.snapTo(0f)
    }
    LaunchedEffect(cards.size) {
        if (cards.isEmpty()) {
            activeIndex = 0
            dragOffsetPx.snapTo(0f)
        } else if (activeIndex >= cards.size) {
            activeIndex = (cards.size - 1).coerceAtLeast(0)
        }
    }

    val safeIndex = if (cards.isEmpty()) 0 else activeIndex.coerceIn(0, cards.lastIndex)

    fun stepCard(delta: Int, fromSwipeDirection: Int = -delta) {
        if (cards.size <= 1 || isAnimatingTransition) return
        val nextIndex = (safeIndex + delta + cards.size) % cards.size
        haptics.segmentTick()
        if (reducedMotion) {
            activeIndex = nextIndex
            scope.launch { dragOffsetPx.snapTo(0f) }
            return
        }
        isAnimatingTransition = true
        scope.launch {
            val throwPx = with(density) { 300.dp.toPx() } * if (fromSwipeDirection >= 0) 1f else -1f
            dragOffsetPx.animateTo(
                targetValue = throwPx,
                animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
            )
            activeIndex = nextIndex
            dragOffsetPx.snapTo(0f)
            isAnimatingTransition = false
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!hasAccess) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = null,
                        tint = p.inkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Notification Access off",
                            style = MaterialTheme.typography.titleSmall,
                            color = p.ink,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Optional access to preview cards here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.inkMuted
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                MinimalPillButton(
                    label = "Enable",
                    accent = true,
                    onClick = {
                        haptics.tap()
                        onRequestAccess()
                    }
                )
            }
        } else if (!listenerConnected && cards.isEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = null,
                    tint = p.inkMuted,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Reconnecting notification listener...",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.inkMuted
                )
            }
        } else if (cards.isEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = null,
                    tint = p.inkMuted,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "All clear — no active notifications",
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.inkMuted
                )
            }
        } else {
            // Stack header with counter + accessible previous/next triggers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(p.accent)
                    )
                    Text(
                        text = "NOTIFICATIONS",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                        color = p.inkMuted
                    )
                    Text(
                        text = "${safeIndex + 1} / ${cards.size}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = p.ink,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (cards.size > 1) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = { stepCard(delta = -1, fromSwipeDirection = 1) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChevronLeft,
                                contentDescription = "Previous notification",
                                tint = p.inkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { stepCard(delta = 1, fromSwipeDirection = -1) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChevronRight,
                                contentDescription = "Next notification",
                                tint = p.inkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Swipeable stacked card deck (no enclosing outer box)
            val thresholdPx = remember(density) { with(density) { 80.dp.toPx() } }
            val dragProgress = if (cards.size > 1) {
                (abs(dragOffsetPx.value) / thresholdPx).coerceIn(0f, 1f)
            } else {
                0f
            }
            val visibleLayers = minOf(3, cards.size)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
            ) {
                for (depth in (visibleLayers - 1) downTo 0) {
                    val cardIndex = (safeIndex + depth) % cards.size
                    val item = cards[cardIndex]
                    val isTop = depth == 0
                    val effectiveDepth = if (isTop) 0f else (depth - dragProgress).coerceAtLeast(0f)
                    val cardScale = 1f - effectiveDepth * 0.045f
                    val cardShiftY = with(density) { 8.dp.toPx() } * effectiveDepth
                    val cardAlpha = if (depth == 2) {
                        (0.68f + dragProgress * 0.22f).coerceIn(0f, 1f)
                    } else {
                        (1f - effectiveDepth * 0.06f).coerceIn(0f, 1f)
                    }

                    var lastDragDelta by remember(item.key) { mutableFloatStateOf(0f) }
                    val cardInteraction = remember(item.key) { MutableInteractionSource() }

                    val gestureModifier = if (isTop) {
                        Modifier
                            .pointerInput(item.key, cards.size, reducedMotion) {
                                detectHorizontalDragGestures(
                                    onDragStart = { lastDragDelta = 0f },
                                    onDragCancel = {
                                        lastDragDelta = 0f
                                        scope.launch {
                                            if (reducedMotion) {
                                                dragOffsetPx.snapTo(0f)
                                            } else {
                                                dragOffsetPx.animateTo(
                                                    0f,
                                                    spring(dampingRatio = 0.78f, stiffness = 420f)
                                                )
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        if (cards.size > 1 && !isAnimatingTransition) {
                                            val offset = dragOffsetPx.value
                                            val fastFlick = abs(lastDragDelta) >= 22f
                                            when {
                                                offset <= -thresholdPx || (lastDragDelta <= -22f && offset < 0f && fastFlick) ->
                                                    stepCard(delta = 1, fromSwipeDirection = -1)
                                                offset >= thresholdPx || (lastDragDelta >= 22f && offset > 0f && fastFlick) ->
                                                    stepCard(delta = -1, fromSwipeDirection = 1)
                                                else -> {
                                                    scope.launch {
                                                        if (reducedMotion) {
                                                            dragOffsetPx.snapTo(0f)
                                                        } else {
                                                            dragOffsetPx.animateTo(
                                                                0f,
                                                                spring(dampingRatio = 0.78f, stiffness = 420f)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            scope.launch {
                                                dragOffsetPx.animateTo(
                                                    0f,
                                                    spring(dampingRatio = 0.78f, stiffness = 420f)
                                                )
                                            }
                                        }
                                        lastDragDelta = 0f
                                    },
                                    onHorizontalDrag = { change, dragAmount ->
                                        if (isAnimatingTransition) return@detectHorizontalDragGestures
                                        change.consume()
                                        lastDragDelta = dragAmount
                                        val damped = if (cards.size > 1) dragAmount else dragAmount * 0.25f
                                        scope.launch {
                                            dragOffsetPx.snapTo(dragOffsetPx.value + damped)
                                        }
                                    }
                                )
                            }
                            .semantics(mergeDescendants = true) {
                                contentDescription = buildString {
                                    append(item.appName)
                                    if (item.title.isNotBlank()) {
                                        append(". ")
                                        append(item.title)
                                    }
                                    if (item.text.isNotBlank()) {
                                        append(". ")
                                        append(item.text)
                                    }
                                }
                                if (cards.size > 1) {
                                    customActions = listOf(
                                        CustomAccessibilityAction("Next notification") {
                                            stepCard(delta = 1, fromSwipeDirection = -1)
                                            true
                                        },
                                        CustomAccessibilityAction("Previous notification") {
                                            stepCard(delta = -1, fromSwipeDirection = 1)
                                            true
                                        }
                                    )
                                }
                            }
                    } else {
                        Modifier.clearAndSetSemantics { }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isTop) p.surface else p.surfaceElevated,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isTop) p.border else p.border.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(108.dp)
                            .zIndex((visibleLayers - depth).toFloat())
                            .graphicsLayer {
                                translationX = if (isTop) dragOffsetPx.value else 0f
                                translationY = cardShiftY
                                scaleX = cardScale
                                scaleY = cardScale
                                rotationZ = if (isTop && !reducedMotion) {
                                    (dragOffsetPx.value / 42f).coerceIn(-7f, 7f)
                                } else {
                                    0f
                                }
                                alpha = cardAlpha
                            }
                            .then(gestureModifier)
                            .then(
                                if (isTop) {
                                    Modifier.clickable(
                                        interactionSource = cardInteraction,
                                        indication = null,
                                        onClick = {
                                            haptics.tap()
                                            onOpenNotification(item)
                                        }
                                    )
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        NotificationStackCardContent(item = item)
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationStackCardContent(
    item: ActiveNotificationItem
) {
    val p = MinimalTokens.palette
    val timeText = remember(item.postTimeMs) {
        Instant.ofEpochMilli(item.postTimeMs)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("HH:mm"))
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 15.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (item.isOngoing) p.inkMuted else p.accent)
                )
                Text(
                    text = item.appName,
                    style = MaterialTheme.typography.labelMedium,
                    color = p.ink,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (item.isOngoing) "Ongoing · $timeText" else timeText,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = p.inkMuted
            )
        }

        Text(
            text = item.title.ifBlank { item.appName },
            style = MaterialTheme.typography.titleSmall,
            color = p.ink,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (item.text.isNotBlank()) {
            Text(
                text = item.text,
                style = MaterialTheme.typography.bodySmall,
                color = p.inkMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Clean matte search-and-pick app dialog used for Essentials slot selection and Calculator fallback.
 */
@Composable
fun MinimalAppPickerDialog(
    title: String,
    subtitle: String? = null,
    apps: List<InstalledApp>,
    overrides: Map<String, AppOverrideEntity>,
    appsRepository: InstalledAppsRepository,
    onSelectApp: (InstalledApp) -> Unit,
    onDismiss: () -> Unit
) {
    val p = MinimalTokens.palette
    var query by remember { mutableStateOf("") }
    val monochromeFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }

    val filtered = remember(apps, overrides, query) {
        val trimmed = query.trim()
        apps
            .asSequence()
            .filter { !it.isPrivateProfile && overrides[it.appKey]?.isHidden != true }
            .filter { app ->
                val label = overrides[app.appKey]?.customLabel ?: app.label
                trimmed.isEmpty() || label.contains(trimmed, ignoreCase = true)
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { overrides[it.appKey]?.customLabel ?: it.label })
            .toList()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = p.surface,
                border = BorderStroke(1.dp, p.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = p.ink,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = p.inkMuted
                        )
                    }

                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        placeholder = { Text("Search apps", color = p.inkMuted) },
                        leadingIcon = { Icon(Icons.Outlined.Search, null, tint = p.inkMuted) },
                        trailingIcon = if (query.isNotEmpty()) {
                            {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Outlined.Close, "Clear search", tint = p.inkMuted)
                                }
                            }
                        } else null,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = p.surfaceElevated,
                            unfocusedContainerColor = p.surfaceElevated,
                            focusedTextColor = p.ink,
                            unfocusedTextColor = p.ink,
                            focusedBorderColor = p.accent,
                            unfocusedBorderColor = p.border,
                            cursorColor = p.accent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filtered, key = { it.appKey }) { app ->
                            val label = overrides[app.appKey]?.customLabel ?: app.label
                            val iconBitmap by produceState<ImageBitmap?>(
                                initialValue = null,
                                key1 = app.appKey
                            ) {
                                value = appsRepository.getAppIcon(app.appKey, IconRenderConfig())
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = p.surfaceElevated.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectApp(app) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    if (iconBitmap != null) {
                                        Image(
                                            bitmap = iconBitmap!!,
                                            contentDescription = null,
                                            colorFilter = monochromeFilter,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(p.border),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label.take(1).uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = p.ink
                                            )
                                        }
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = p.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        MinimalPillButton(
                            label = "Cancel",
                            onClick = onDismiss
                        )
                    }
                }
            }
        }
    }
}
