package com.susobhandash.utilities.buddy.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.susobhandash.utilities.buddy.model.BuddyActionState
import com.susobhandash.utilities.buddy.model.BuddyOccasion
import com.susobhandash.utilities.buddy.model.BuddyPlayfieldSnapshot
import com.susobhandash.utilities.buddy.model.BuddySubPose
import com.susobhandash.utilities.buddy.model.BuddyThemeSpec
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val FurBase = Color(0xFFC87E3B)
private val FurHighlight = Color(0xFFDF9957)
private val FurShadow = Color(0xFFA66227)
private val SnoutCream = Color(0xFFF3D8B4)
private val EspressoDark = Color(0xFF3E2315)
private val PawPadDark = Color(0xFF4D2E1D)
private val HoodieBlack = Color(0xFF17181E)
private val HoodieSeam = Color(0xFF2D313D)
private val GlassesFrame = Color(0xFF101218)
private val SteelLight = Color(0xFFE2E8F0)
private val SteelMid = Color(0xFF94A3B8)
private val CoffeeRich = Color(0xFF4B2816)
private val PartyGold = Color(0xFFFBBF24)
private val BlushPink = Color(0xFFF48FB1)
private val AngryRed = Color(0xFFEF4444)

/**
 * Renders **Buddy** (cinnamon teddy wearing black Wayfarer shades & Vixeny Technologies black hoodie)
 * with pose-driven Canvas articulation for all 6 core states + occasion props.
 */
@Composable
fun TeddyCharacterSprite(
    snapshot: BuddyPlayfieldSnapshot,
    occasion: BuddyOccasion,
    animClockSec: Float,
    themeSpec: BuddyThemeSpec,
    spriteSize: Dp,
    modifier: Modifier = Modifier
) {
    val reduced = themeSpec.reducedEffects

    val glassesSlide by animateFloatAsState(
        targetValue = if (snapshot.glassesLowered) 1f else 0f,
        animationSpec = if (reduced) tween(0) else spring(dampingRatio = 0.68f, stiffness = 420f),
        label = "buddyGlassesSlide"
    )
    val squashY by animateFloatAsState(
        targetValue = when (snapshot.action) {
            BuddyActionState.CELEBRATE -> 1.07f
            BuddyActionState.NOSE_BOOP -> 0.91f
            BuddyActionState.PICKED_UP -> 1.08f
            BuddyActionState.SLEEP -> 0.78f
            else -> 1f
        },
        animationSpec = if (reduced) tween(0) else spring(dampingRatio = 0.62f, stiffness = 360f),
        label = "buddySquashY"
    )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopCenter
    ) {
        Box(modifier = Modifier.size(spriteSize)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val u = minOf(w, h) / 100f
                val t = if (reduced) 0f else animClockSec

                val facingScaleX = if (snapshot.facingRight) 1f else -1f

                val hopOffset = when {
                    reduced -> 0f
                    snapshot.action == BuddyActionState.CELEBRATE -> -abs(sin(t * 7.5f)) * 9f * u
                    snapshot.action == BuddyActionState.WANDER -> -abs(sin(t * 8.2f)) * 3.5f * u
                    snapshot.action == BuddyActionState.MISCHIEF &&
                        snapshot.subPose == BuddySubPose.MISCHIEF_SPRINT -> -abs(sin(t * 13f)) * 6f * u
                    snapshot.action == BuddyActionState.STARTLED -> -abs(sin(t * 9f)) * 8f * u
                    snapshot.action == BuddyActionState.PICKED_UP -> sin(t * 4.2f) * 2.5f * u
                    snapshot.action == BuddyActionState.IDLE -> sin(t * 2.1f) * 1.2f * u
                    else -> 0f
                }

                val tiltDeg = when {
                    reduced -> 0f
                    snapshot.action == BuddyActionState.CELEBRATE -> sin(t * 7.5f) * 8f
                    snapshot.action == BuddyActionState.PICKED_UP -> sin(t * 5.2f) * 9f
                    snapshot.action == BuddyActionState.GRUMPY_WAKE -> sin(t * 18f) * 3.5f
                    snapshot.action == BuddyActionState.COFFEE &&
                        snapshot.subPose == BuddySubPose.COFFEE_OFFENDED_EMPTY -> sin(t * 14f) * 2.6f
                    snapshot.action == BuddyActionState.STARTLED -> -10f
                    snapshot.action == BuddyActionState.IDLE &&
                        snapshot.subPose == BuddySubPose.LOOK_AROUND -> sin(t * 2.2f) * 6f
                    else -> 0f
                }

                val blink = !reduced && ((t % 4.3f) > 4.14f)
                val showCoffeeProp = snapshot.action == BuddyActionState.COFFEE ||
                    snapshot.action == BuddyActionState.CELEBRATE ||
                    occasion == BuddyOccasion.RAINY_DAY ||
                    occasion == BuddyOccasion.VIXENY_ANNIVERSARY

                // Soft ground shadow (smaller when picked up or jumping)
                val shadowScale = when (snapshot.action) {
                    BuddyActionState.PICKED_UP -> 0.55f
                    BuddyActionState.CELEBRATE -> 0.80f
                    else -> 1f
                }
                drawOval(
                    color = Color.Black.copy(alpha = if (themeSpec.isDarkSurface) 0.28f else 0.16f),
                    topLeft = Offset(50f * u - 26f * u * shadowScale, 87f * u),
                    size = Size(52f * u * shadowScale, 9f * u * shadowScale)
                )

                if (snapshot.action == BuddyActionState.SLEEP) {
                    drawCurledSleepingBuddy(
                        u = u,
                        t = t,
                        reduced = reduced,
                        occasion = occasion,
                        accent = themeSpec.accentColor
                    )
                    return@Canvas
                }

                val hideCrouchY = if (snapshot.action == BuddyActionState.MISCHIEF &&
                    snapshot.subPose == BuddySubPose.MISCHIEF_HIDE_PEEK
                ) 10f * u else 0f

                withTransform({
                    translate(left = 0f, top = hopOffset + hideCrouchY)
                    rotate(degrees = tiltDeg, pivot = Offset(50f * u, 60f * u))
                    scale(scaleX = 0.88f, scaleY = 0.88f * squashY, pivot = Offset(50f * u, 90f * u))
                }) {
                    // 1. Seated/standing legs & dark brown paw pads
                    drawLegsAndPaws(
                        u = u,
                        t = t,
                        action = snapshot.action,
                        subPose = snapshot.subPose
                    )

                    // 2. Black Vixeny Technologies hoodie torso + kangaroo pocket + fox crest
                    drawVixenyHoodieTorso(
                        u = u,
                        occasion = occasion,
                        accent = themeSpec.accentColor
                    )

                    // 3. Arms / Paws (waving, retrieving coffee from kangaroo pocket, typing, picking up, crossed)
                    drawArmsAndProps(
                        u = u,
                        t = t,
                        reduced = reduced,
                        facingScaleX = facingScaleX,
                        action = snapshot.action,
                        subPose = snapshot.subPose,
                        showCoffeeProp = showCoffeeProp
                    )

                    // 4. Fluffy Cinnamon Head + Ears + Snout + Expression + Slide-down Shades
                    drawBuddyHead(
                        u = u,
                        t = t,
                        reduced = reduced,
                        blink = blink,
                        glassesSlide = glassesSlide,
                        facingScaleX = facingScaleX,
                        action = snapshot.action,
                        subPose = snapshot.subPose
                    )

                    // 5. Special Occasion Hat / Cupcake / Celebration accents attached to Buddy
                    drawHeadOccasionProps(
                        u = u,
                        t = t,
                        occasion = occasion,
                        accent = themeSpec.accentColor
                    )
                }

                    // 6. Floating reaction accents (angry mark, heart boop, sparkles)
                drawReactionOverlays(
                    u = u,
                    t = t,
                    reduced = reduced,
                    action = snapshot.action,
                    subPose = snapshot.subPose,
                    occasion = occasion,
                    accent = themeSpec.accentColor
                )
            }
        }

        val showBubble = !snapshot.speechText.isNullOrBlank()
        AnimatedVisibility(
            visible = showBubble,
            enter = if (reduced) fadeIn(tween(0)) else fadeIn(tween(140)) + scaleIn(initialScale = 0.78f),
            exit = if (reduced) fadeOut(tween(0)) else fadeOut(tween(160)) + scaleOut(targetScale = 0.85f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-14).dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = themeSpec.badgeContainerColor,
                border = BorderStroke(0.75.dp, themeSpec.accentColor.copy(alpha = 0.55f))
            ) {
                Text(
                    text = snapshot.speechText.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = themeSpec.badgeContentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }
}

private fun DrawScope.drawLegsAndPaws(
    u: Float,
    t: Float,
    action: BuddyActionState,
    subPose: BuddySubPose
) {
    val swingL = when {
        action == BuddyActionState.PICKED_UP -> sin(t * 9.5f) * 16f
        action == BuddyActionState.IDLE && subPose == BuddySubPose.SIT_SWING_LEGS -> sin(t * 4.5f) * 14f
        action == BuddyActionState.WANDER -> sin(t * 8.2f) * 18f
        action == BuddyActionState.MISCHIEF && subPose == BuddySubPose.MISCHIEF_SPRINT -> sin(t * 14f) * 26f
        else -> 0f
    }
    val swingR = -swingL

    // Left leg & brown paw pad
    rotate(swingL, pivot = Offset(38f * u, 74f * u)) {
        drawRoundRect(
            color = FurShadow,
            topLeft = Offset(29f * u, 72f * u),
            size = Size(16f * u, 16f * u),
            cornerRadius = CornerRadius(7.5f * u, 7.5f * u)
        )
        drawOval(
            color = SnoutCream,
            topLeft = Offset(26f * u, 78f * u),
            size = Size(17f * u, 13f * u)
        )
        drawPawPads(center = Offset(34.5f * u, 85f * u), u = u)
    }

    // Right leg & brown paw pad
    rotate(swingR, pivot = Offset(62f * u, 74f * u)) {
        drawRoundRect(
            color = FurShadow,
            topLeft = Offset(55f * u, 72f * u),
            size = Size(16f * u, 16f * u),
            cornerRadius = CornerRadius(7.5f * u, 7.5f * u)
        )
        drawOval(
            color = SnoutCream,
            topLeft = Offset(57f * u, 78f * u),
            size = Size(17f * u, 13f * u)
        )
        drawPawPads(center = Offset(65.5f * u, 85f * u), u = u)
    }
}

private fun DrawScope.drawPawPads(center: Offset, u: Float) {
    drawOval(
        color = PawPadDark,
        topLeft = Offset(center.x - 3.6f * u, center.y - 1.5f * u),
        size = Size(7.2f * u, 5.2f * u)
    )
    listOf(-4.2f, -1.5f, 1.5f, 4.2f).forEachIndexed { idx, dx ->
        val dy = if (idx == 1 || idx == 2) -4.2f else -3.0f
        drawCircle(
            color = PawPadDark,
            radius = 1.25f * u,
            center = Offset(center.x + dx * u, center.y + dy * u)
        )
    }
}

private fun DrawScope.drawVixenyHoodieTorso(
    u: Float,
    occasion: BuddyOccasion,
    accent: Color
) {
    // Hoodie hood collar rim around neck
    drawOval(
        color = HoodieSeam,
        topLeft = Offset(29f * u, 44f * u),
        size = Size(42f * u, 14f * u)
    )
    // Main black hoodie torso
    drawRoundRect(
        color = HoodieBlack,
        topLeft = Offset(30f * u, 47f * u),
        size = Size(40f * u, 33f * u),
        cornerRadius = CornerRadius(14f * u, 14f * u)
    )
    drawRoundRect(
        color = HoodieSeam,
        topLeft = Offset(30f * u, 47f * u),
        size = Size(40f * u, 33f * u),
        cornerRadius = CornerRadius(14f * u, 14f * u),
        style = Stroke(width = 1.1f * u)
    )

    // Kangaroo pocket outline at lower belly
    val pocketPath = Path().apply {
        moveTo(39f * u, 68f * u)
        lineTo(61f * u, 68f * u)
        lineTo(64f * u, 77f * u)
        lineTo(36f * u, 77f * u)
        close()
    }
    drawPath(pocketPath, color = Color(0xFF1F222B))
    drawPath(pocketPath, color = HoodieSeam, style = Stroke(width = 0.9f * u))

    // White geometric Vixeny Technologies fox crest on chest
    val crestGlow = if (occasion == BuddyOccasion.VIXENY_ANNIVERSARY) accent else Color.White
    val foxPath = Path().apply {
        moveTo(50f * u, 63.5f * u) // chin tip
        lineTo(43.5f * u, 57.5f * u) // left cheek
        lineTo(44.5f * u, 52.0f * u) // left ear tip
        lineTo(47.8f * u, 55.2f * u) // inner left ear
        lineTo(52.2f * u, 55.2f * u) // forehead bridge
        lineTo(55.5f * u, 52.0f * u) // right ear tip
        lineTo(56.5f * u, 57.5f * u) // right cheek
        close()
    }
    drawPath(
        path = foxPath,
        color = crestGlow,
        style = Stroke(width = 1.45f * u, join = StrokeJoin.Round, cap = StrokeCap.Round)
    )
    // Minimal fox inner eyes accent
    drawLine(
        color = crestGlow,
        start = Offset(46.8f * u, 57.6f * u),
        end = Offset(48.5f * u, 58.6f * u),
        strokeWidth = 1.0f * u,
        cap = StrokeCap.Round
    )
    drawLine(
        color = crestGlow,
        start = Offset(53.2f * u, 57.6f * u),
        end = Offset(51.5f * u, 58.6f * u),
        strokeWidth = 1.0f * u,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawArmsAndProps(
    u: Float,
    t: Float,
    reduced: Boolean,
    facingScaleX: Float,
    action: BuddyActionState,
    subPose: BuddySubPose,
    showCoffeeProp: Boolean
) {
    when {
        action == BuddyActionState.COFFEE && subPose == BuddySubPose.COFFEE_OFFENDED_EMPTY -> {
            // Crossed offended paws over chest + empty upturned davara-tumbler beside foot
            drawRoundRect(
                color = FurBase,
                topLeft = Offset(34f * u, 56f * u),
                size = Size(22f * u, 9.5f * u),
                cornerRadius = CornerRadius(5f * u, 5f * u)
            )
            drawRoundRect(
                color = FurHighlight,
                topLeft = Offset(44f * u, 59f * u),
                size = Size(22f * u, 9.5f * u),
                cornerRadius = CornerRadius(5f * u, 5f * u)
            )
            // Upturned empty tumbler on side
            rotate(138f, pivot = Offset(77f * u, 77f * u)) {
                drawDavaraTumbler(center = Offset(77f * u, 77f * u), u = u, empty = true, steamPhase = 0f)
            }
        }

        action == BuddyActionState.MISCHIEF && subPose == BuddySubPose.MISCHIEF_PRETEND_WORK -> {
            // Tiny clipboard/tablet propped in paws + quick typing motion
            val typeBob = if (reduced) 0f else sin(t * 22f) * 2.2f * u
            drawRoundRect(
                color = Color(0xFF334155),
                topLeft = Offset(38f * u, 54f * u),
                size = Size(24f * u, 16f * u),
                cornerRadius = CornerRadius(3f * u, 3f * u)
            )
            drawRoundRect(
                color = Color(0xFF93C5FD).copy(alpha = 0.85f),
                topLeft = Offset(41f * u, 56.5f * u),
                size = Size(18f * u, 9f * u),
                cornerRadius = CornerRadius(1.5f * u, 1.5f * u)
            )
            drawCircle(color = FurHighlight, radius = 5.5f * u, center = Offset(37f * u, 65f * u + typeBob))
            drawCircle(color = FurHighlight, radius = 5.5f * u, center = Offset(63f * u, 65f * u - typeBob))
        }

        showCoffeeProp -> {
            // Retrieving from kangaroo pocket & lifting davara-tumbler up toward snout to sip
            val liftPhase = if (reduced) 0.6f else (0.5f + 0.5f * sin(t * 2.8f))
            val cupOffsetX = if (facingScaleX >= 0f) 56f * u else 44f * u
            val cupY = (68f - liftPhase * 9f) * u
            drawDavaraTumbler(
                center = Offset(cupOffsetX, cupY),
                u = u,
                empty = false,
                steamPhase = if (reduced) 0f else t * 3.5f
            )
            // Left sleeve + paw reaching
            drawCircle(color = HoodieBlack, radius = 5.8f * u, center = Offset(31f * u, 62f * u))
            drawCircle(color = FurBase, radius = 5.2f * u, center = Offset(36f * u, 68f * u))
            // Drinking paw gripping tumbler
            drawCircle(color = FurHighlight, radius = 5.5f * u, center = Offset(cupOffsetX, cupY + 4f * u))
        }

        else -> {
            // Wave, celebrate fist-pumps, dangle, or natural relaxed sleeves
            val leftWave = when {
                action == BuddyActionState.CELEBRATE -> -48f + sin(t * 9f) * 28f
                action == BuddyActionState.IDLE && subPose == BuddySubPose.WAVE -> -56f + sin(t * 8f) * 22f
                action == BuddyActionState.PICKED_UP -> -34f + sin(t * 10f) * 18f
                else -> sin(t * 2.5f) * 5f
            }
            val rightWave = when {
                action == BuddyActionState.CELEBRATE -> 48f - sin(t * 9f) * 28f
                action == BuddyActionState.PICKED_UP -> 34f - sin(t * 10f) * 18f
                else -> -sin(t * 2.5f) * 5f
            }
            rotate(leftWave, pivot = Offset(31f * u, 52f * u)) {
                drawRoundRect(
                    color = HoodieBlack,
                    topLeft = Offset(22f * u, 51f * u),
                    size = Size(10f * u, 16f * u),
                    cornerRadius = CornerRadius(5f * u, 5f * u)
                )
                drawCircle(color = FurBase, radius = 5.3f * u, center = Offset(27f * u, 68f * u))
            }
            rotate(rightWave, pivot = Offset(69f * u, 52f * u)) {
                drawRoundRect(
                    color = HoodieBlack,
                    topLeft = Offset(68f * u, 51f * u),
                    size = Size(10f * u, 16f * u),
                    cornerRadius = CornerRadius(5f * u, 5f * u)
                )
                drawCircle(color = FurBase, radius = 5.3f * u, center = Offset(73f * u, 68f * u))
            }
        }
    }
}

private fun DrawScope.drawDavaraTumbler(
    center: Offset,
    u: Float,
    empty: Boolean,
    steamPhase: Float
) {
    // Flared South Indian davara saucer base
    val saucer = Path().apply {
        moveTo(center.x - 8.2f * u, center.y + 1.8f * u)
        lineTo(center.x + 8.2f * u, center.y + 1.8f * u)
        lineTo(center.x + 5.8f * u, center.y + 6.4f * u)
        lineTo(center.x - 5.8f * u, center.y + 6.4f * u)
        close()
    }
    drawPath(saucer, color = SteelMid)
    drawPath(saucer, color = SteelLight, style = Stroke(width = 0.8f * u))

    // Tapered stainless-steel tumbler resting in davara
    val tumbler = Path().apply {
        moveTo(center.x - 6.0f * u, center.y - 6.8f * u)
        lineTo(center.x + 6.0f * u, center.y - 6.8f * u)
        lineTo(center.x + 4.4f * u, center.y + 3.2f * u)
        lineTo(center.x - 4.4f * u, center.y + 3.2f * u)
        close()
    }
    drawPath(tumbler, color = SteelLight)
    drawPath(tumbler, color = SteelMid, style = Stroke(width = 0.8f * u))

    if (!empty) {
        drawOval(
            color = CoffeeRich,
            topLeft = Offset(center.x - 5.2f * u, center.y - 7.4f * u),
            size = Size(10.4f * u, 2.8f * u)
        )
        // Animated hot steam curls
        for (i in -1..1 step 2) {
            val sx = center.x + i * 2.3f * u
            val drift = sin(steamPhase + i) * 1.4f * u
            drawLine(
                color = Color.White.copy(alpha = 0.72f),
                start = Offset(sx, center.y - 9f * u),
                end = Offset(sx + drift, center.y - 15f * u),
                strokeWidth = 1.25f * u,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawBuddyHead(
    u: Float,
    t: Float,
    reduced: Boolean,
    blink: Boolean,
    glassesSlide: Float,
    facingScaleX: Float,
    action: BuddyActionState,
    subPose: BuddySubPose
) {
    val headCenter = Offset(50f * u, 30.5f * u)

    // Ears (fluffy tan outer + cream-peach inner)
    for (side in listOf(-1f, 1f)) {
        val earCenter = Offset(headCenter.x + side * 17.5f * u, 13.5f * u)
        drawCircle(color = FurShadow, radius = 8.8f * u, center = earCenter)
        drawCircle(color = FurBase, radius = 7.6f * u, center = earCenter)
        drawCircle(
            color = SnoutCream.copy(alpha = 0.78f),
            radius = 4.2f * u,
            center = Offset(earCenter.x + side * 0.5f * u, earCenter.y + 0.5f * u)
        )
    }

    // Fluffy round head with subtle cheek tufts
    drawCircle(color = FurShadow, radius = 21.5f * u, center = Offset(headCenter.x, headCenter.y + 0.6f * u))
    drawCircle(color = FurBase, radius = 20.6f * u, center = headCenter)
    drawOval(
        color = FurHighlight.copy(alpha = 0.5f),
        topLeft = Offset(34f * u, 14f * u),
        size = Size(32f * u, 18f * u)
    )

    // Nose boop / celebrate rosy cheeks
    if (action == BuddyActionState.NOSE_BOOP || action == BuddyActionState.CELEBRATE) {
        drawCircle(color = BlushPink.copy(alpha = 0.55f), radius = 4.2f * u, center = Offset(35f * u, 34f * u))
        drawCircle(color = BlushPink.copy(alpha = 0.55f), radius = 4.2f * u, center = Offset(65f * u, 34f * u))
    }

    // Eyes (visible above frame whenever glasses slide down, blink, or startled!)
    val lookDx = if (action == BuddyActionState.IDLE && subPose == BuddySubPose.LOOK_AROUND && !reduced) {
        sin(t * 2.4f) * 1.8f * u
    } else {
        facingScaleX * 0.6f * u
    }
    for (side in listOf(-1f, 1f)) {
        val eyeC = Offset(50f * u + side * 8.2f * u + lookDx, 26.8f * u)
        if (blink) {
            drawLine(
                color = EspressoDark,
                start = Offset(eyeC.x - 2.6f * u, eyeC.y),
                end = Offset(eyeC.x + 2.6f * u, eyeC.y),
                strokeWidth = 1.6f * u,
                cap = StrokeCap.Round
            )
        } else {
            drawCircle(color = Color(0xFF151214), radius = 2.6f * u, center = eyeC)
            drawCircle(color = Color.White, radius = 0.9f * u, center = Offset(eyeC.x - 0.8f * u, eyeC.y - 0.8f * u))
        }
        // Angry/offended slanted brows when grumpy or empty coffee
        if (action == BuddyActionState.GRUMPY_WAKE ||
            (action == BuddyActionState.COFFEE && subPose == BuddySubPose.COFFEE_OFFENDED_EMPTY)
        ) {
            drawLine(
                color = EspressoDark,
                start = Offset(eyeC.x - 3.6f * u, eyeC.y - (if (side < 0) 4.8f else 2.2f) * u),
                end = Offset(eyeC.x + 3.6f * u, eyeC.y - (if (side < 0) 2.2f else 4.8f) * u),
                strokeWidth = 1.7f * u,
                cap = StrokeCap.Round
            )
        }
    }

    // Soft cream muzzle / snout
    drawOval(
        color = SnoutCream,
        topLeft = Offset(37.5f * u, 29.5f * u),
        size = Size(25f * u, 16.5f * u)
    )

    // Expression mouth
    when {
        action == BuddyActionState.GRUMPY_WAKE ||
            (action == BuddyActionState.COFFEE && subPose == BuddySubPose.COFFEE_OFFENDED_EMPTY) -> {
            drawArc(
                color = EspressoDark,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(44.5f * u, 39.2f * u),
                size = Size(11f * u, 5.2f * u),
                style = Stroke(width = 1.6f * u, cap = StrokeCap.Round)
            )
        }

        action == BuddyActionState.COFFEE && subPose == BuddySubPose.COFFEE_SIP -> {
            drawCircle(color = EspressoDark, radius = 2.0f * u, center = Offset(50f * u, 40.5f * u))
        }

        else -> {
            // Iconic happy Buddy open grin + pink tongue!
            drawArc(
                color = EspressoDark,
                startAngle = 10f,
                sweepAngle = 160f,
                useCenter = true,
                topLeft = Offset(42.5f * u, 35.5f * u),
                size = Size(15f * u, 8.8f * u)
            )
            drawOval(
                color = Color(0xFFEC768B),
                topLeft = Offset(46.2f * u, 39.8f * u),
                size = Size(7.6f * u, 3.8f * u)
            )
        }
    }

    // Chocolate triangle nose
    val nosePath = Path().apply {
        moveTo(46.2f * u, 32.0f * u)
        lineTo(53.8f * u, 32.0f * u)
        lineTo(50.0f * u, 36.2f * u)
        close()
    }
    drawPath(nosePath, color = EspressoDark)
    drawCircle(color = Color(0xFF7B5038), radius = 1.1f * u, center = Offset(48.5f * u, 33.1f * u))

    // Articulated Black Wayfarer Sunglasses (slides smoothly down snout to peek!)
    val glassesDropY = glassesSlide * 6.4f * u
    val glassesTilt = if (action == BuddyActionState.STARTLED) -9f else 0f
    rotate(glassesTilt, pivot = Offset(50f * u, 26f * u + glassesDropY)) {
        val frameY = 21.8f * u + glassesDropY
        // Nose bridge
        drawLine(
            color = GlassesFrame,
            start = Offset(45.5f * u, frameY + 2.4f * u),
            end = Offset(54.5f * u, frameY + 2.4f * u),
            strokeWidth = 2.4f * u,
            cap = StrokeCap.Round
        )
        // Left & Right lenses
        for (lx in listOf(31.5f * u, 51.5f * u)) {
            drawRoundRect(
                color = GlassesFrame,
                topLeft = Offset(lx, frameY),
                size = Size(17f * u, 11.4f * u),
                cornerRadius = CornerRadius(3.5f * u, 3.5f * u)
            )
            // Subtle glass specular diagonal reflection
            drawLine(
                color = Color.White.copy(alpha = 0.28f),
                start = Offset(lx + 3.2f * u, frameY + 2.2f * u),
                end = Offset(lx + 7.2f * u, frameY + 8.4f * u),
                strokeWidth = 1.4f * u,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawCurledSleepingBuddy(
    u: Float,
    t: Float,
    reduced: Boolean,
    occasion: BuddyOccasion,
    accent: Color
) {
    val breathe = if (reduced) 1f else 1f + sin(t * 2.1f) * 0.03f
    withTransform({
        scale(scaleX = 1f, scaleY = breathe, pivot = Offset(50f * u, 86f * u))
    }) {
        // Coiled black hoodie lump + cinnamon fluffy head resting on paws
        drawOval(
            color = HoodieBlack,
            topLeft = Offset(28f * u, 58f * u),
            size = Size(48f * u, 28f * u)
        )
        drawOval(
            color = HoodieSeam,
            topLeft = Offset(28f * u, 58f * u),
            size = Size(48f * u, 28f * u),
            style = Stroke(width = 1.0f * u)
        )
        // Ears
        drawCircle(color = FurBase, radius = 6.5f * u, center = Offset(27f * u, 55f * u))
        drawCircle(color = FurBase, radius = 6.5f * u, center = Offset(49f * u, 52f * u))
        // Resting head
        drawCircle(color = FurBase, radius = 16.5f * u, center = Offset(38f * u, 68f * u))
        drawOval(color = SnoutCream, topLeft = Offset(26f * u, 68f * u), size = Size(16f * u, 11f * u))
        drawCircle(color = EspressoDark, radius = 2.0f * u, center = Offset(31f * u, 72.5f * u))
        // Peaceful closed snooze eyes
        drawArc(
            color = EspressoDark,
            startAngle = 10f,
            sweepAngle = 160f,
            useCenter = false,
            topLeft = Offset(31f * u, 62f * u),
            size = Size(6f * u, 3.5f * u),
            style = Stroke(width = 1.4f * u, cap = StrokeCap.Round)
        )
        // Sunglasses tucked beside his resting cheek
        rotate(-18f, pivot = Offset(58f * u, 74f * u)) {
            drawRoundRect(
                color = GlassesFrame,
                topLeft = Offset(49f * u, 70f * u),
                size = Size(18f * u, 6.5f * u),
                cornerRadius = CornerRadius(2.5f * u, 2.5f * u)
            )
        }
        // Subtle brown paw pad peeking at tail edge
        drawOval(color = SnoutCream, topLeft = Offset(66f * u, 73f * u), size = Size(12f * u, 10f * u))
        drawPawPads(center = Offset(72f * u, 78f * u), u = u * 0.72f)
    }

    if (occasion == BuddyOccasion.VIXENY_ANNIVERSARY) {
        drawCircle(color = accent.copy(alpha = 0.2f), radius = 12f * u, center = Offset(55f * u, 68f * u))
    }

    // Floating Zzz lines
    if (!reduced) {
        for (i in 0..2) {
            val zProgress = ((t * 0.55f + i * 0.33f) % 1f)
            val zx = (58f + i * 8f) * u
            val zy = (52f - zProgress * 22f) * u
            val zAlpha = (1f - zProgress).coerceIn(0f, 1f) * 0.85f
            val zs = (4f + i * 1.1f) * u
            val zPath = Path().apply {
                moveTo(zx, zy)
                lineTo(zx + zs, zy)
                lineTo(zx, zy + zs)
                lineTo(zx + zs, zy + zs)
            }
            drawPath(
                zPath,
                color = Color.White.copy(alpha = zAlpha),
                style = Stroke(width = 1.4f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

private fun DrawScope.drawHeadOccasionProps(
    u: Float,
    t: Float,
    occasion: BuddyOccasion,
    accent: Color
) {
    when (occasion) {
        BuddyOccasion.NEW_YEAR, BuddyOccasion.BIRTHDAY -> {
            // Striped party hat perched jauntily on head
            val hatColor = if (occasion == BuddyOccasion.NEW_YEAR) PartyGold else Color(0xFFEC4899)
            val hatPath = Path().apply {
                moveTo(41f * u, 12f * u)
                lineTo(59f * u, 12f * u)
                lineTo(51.5f * u, -2f * u)
                close()
            }
            drawPath(hatPath, color = hatColor)
            drawPath(hatPath, color = Color.White.copy(alpha = 0.45f), style = Stroke(width = 1.1f * u))
            drawCircle(
                color = if (occasion == BuddyOccasion.NEW_YEAR) Color(0xFF60A5FA) else PartyGold,
                radius = 3.2f * u,
                center = Offset(51.5f * u, -2.5f * u)
            )
            if (occasion == BuddyOccasion.BIRTHDAY) {
                // Floating balloon beside Buddy
                val bob = sin(t * 2.5f) * 2.5f * u
                drawLine(
                    color = Color.White.copy(alpha = 0.65f),
                    start = Offset(80f * u, 28f * u + bob),
                    end = Offset(75f * u, 60f * u),
                    strokeWidth = 1.0f * u
                )
                drawOval(
                    color = Color(0xFF38BDF8),
                    topLeft = Offset(73f * u, 12f * u + bob),
                    size = Size(13f * u, 16f * u)
                )
            }
        }

        BuddyOccasion.VIXENY_ANNIVERSARY -> {
            // Luminous Vixeny celebration badge floating near top ear
            drawCircle(
                color = accent.copy(alpha = 0.25f),
                radius = 8f * u,
                center = Offset(80f * u, 18f * u)
            )
            drawCircle(
                color = PartyGold,
                radius = 3.5f * u,
                center = Offset(80f * u, 18f * u)
            )
        }

        else -> Unit
    }
}

private fun DrawScope.drawReactionOverlays(
    u: Float,
    t: Float,
    reduced: Boolean,
    action: BuddyActionState,
    subPose: BuddySubPose,
    occasion: BuddyOccasion,
    accent: Color
) {
    if (action == BuddyActionState.GRUMPY_WAKE ||
        (action == BuddyActionState.COFFEE && subPose == BuddySubPose.COFFEE_OFFENDED_EMPTY)
    ) {
        // Cartoon anger cross tick above right temple
        val cx = 74f * u
        val cy = 14f * u
        for (a in 0..3) {
            val rad = (a * 90f + 45f) * PI.toFloat() / 180f
            drawLine(
                color = AngryRed,
                start = Offset(cx + cos(rad) * 2.5f * u, cy + sin(rad) * 2.5f * u),
                end = Offset(cx + cos(rad) * 6.5f * u, cy + sin(rad) * 6.5f * u),
                strokeWidth = 1.8f * u,
                cap = StrokeCap.Round
            )
        }
        // Little sad teardrop on left cheek when mourning lost/empty coffee
        if (subPose == BuddySubPose.COFFEE_OFFENDED_EMPTY) {
            val tearY = (34f + if (reduced) 0f else (t * 6f % 6f)) * u
            drawOval(
                color = Color(0xFF60A5FA).copy(alpha = 0.85f),
                topLeft = Offset(37f * u, tearY),
                size = Size(3.2f * u, 4.6f * u)
            )
        }
    }

    if ((action == BuddyActionState.CELEBRATE || occasion == BuddyOccasion.NEW_YEAR) && !reduced) {
        val colors = listOf(accent, PartyGold, Color(0xFF60A5FA), Color(0xFFF472B6))
        for (i in 0..5) {
            val phase = ((t * 1.4f + i * 0.2f) % 1f)
            val px = (18f + (i * 13f)) * u
            val py = (28f - phase * 24f) * u
            drawCircle(
                color = colors[i % colors.size].copy(alpha = (1f - phase).coerceIn(0f, 1f)),
                radius = 2.0f * u,
                center = Offset(px, py)
            )
        }
    }
}

/**
 * Ambient seasonal backdrop layer (offline Rainy-day drizzle / Winter snowballs) drawn behind Buddy.
 */
@Composable
fun BuddyOccasionBackdropLayer(
    occasion: BuddyOccasion,
    animClockSec: Float,
    reducedEffects: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    if (occasion != BuddyOccasion.RAINY_DAY && occasion != BuddyOccasion.SNOWBALL) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val t = if (reducedEffects) 0.4f else animClockSec

        if (occasion == BuddyOccasion.RAINY_DAY) {
            for (i in 0..14) {
                val seed = (i * 73) % 100
                val p = ((t * 1.35f + i * 0.19f) % 1f)
                val x = (seed / 100f) * w + p * 10f
                val y = p * h
                drawLine(
                    color = accentColor.copy(alpha = 0.24f),
                    start = Offset(x, y),
                    end = Offset(x - 4f, y + 12f),
                    strokeWidth = 1.6f,
                    cap = StrokeCap.Round
                )
            }
        } else if (occasion == BuddyOccasion.SNOWBALL) {
            for (i in 0..12) {
                val seed = (i * 59) % 100
                val p = ((t * 0.45f + i * 0.21f) % 1f)
                val x = (seed / 100f) * w + sin(t * 2f + i) * 8f
                val y = p * h
                val radius = if (i % 5 == 0) 5.5f else 2.6f
                drawCircle(
                    color = Color.White.copy(alpha = if (i % 5 == 0) 0.72f else 0.42f),
                    radius = radius,
                    center = Offset(x, y)
                )
            }
        }
    }
}

internal fun computeSpriteOffsetPx(
    containerWidthPx: Float,
    containerHeightPx: Float,
    spritePx: Float,
    normX: Float,
    normY: Float
): IntOffset {
    val usableW = (containerWidthPx - spritePx).coerceAtLeast(0f)
    val usableH = (containerHeightPx - spritePx).coerceAtLeast(0f)
    val x = (normX.coerceIn(0f, 1f) * usableW).roundToInt()
    val y = (normY.coerceIn(0f, 1f) * usableH).roundToInt()
    return IntOffset(x, y)
}

/**
 * In-widget desktop folder/card cover rendered in front of Buddy's hiding corner so
 * `MISCHIEF_HIDE_PEEK` physically tucks behind an object even inside the standalone widget.
 */
@Composable
fun BuddyInWidgetCornerCover(
    hideCornerRight: Boolean,
    themeSpec: BuddyThemeSpec,
    modifier: Modifier = Modifier
) {
    val cardColor = if (themeSpec.isDarkSurface) Color(0xFF1E222D).copy(alpha = 0.94f) else Color(0xFFF3F5FA).copy(alpha = 0.95f)
    val tabColor = themeSpec.accentColor.copy(alpha = 0.90f)
    val borderColor = themeSpec.accentColor.copy(alpha = 0.48f)
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .size(width = 76.dp, height = 56.dp)
            .padding(2.dp)
    ) {
        // Folder tab
        Box(
            modifier = Modifier
                .align(if (hideCornerRight) Alignment.TopEnd else Alignment.TopStart)
                .padding(horizontal = 8.dp)
                .size(width = 28.dp, height = 10.dp)
                .background(tabColor, RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
        )
        // Main card
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .size(width = 72.dp, height = 44.dp)
                .background(cardColor, shape)
                .border(1.dp, borderColor, shape)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Column(modifier = Modifier.align(Alignment.CenterStart)) {
                Text(
                    text = "DESK",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = themeSpec.accentColor
                )
                Text(
                    text = "TOP SECRET",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 7.sp,
                    color = themeSpec.mutedContentColor,
                    maxLines = 1
                )
            }
        }
    }
}
