package com.susobhandash.utilities.buddy.engine

import com.susobhandash.utilities.buddy.model.BuddyActionState
import com.susobhandash.utilities.buddy.model.BuddyAnimationFrequency
import com.susobhandash.utilities.buddy.model.BuddyBehaviorMode
import com.susobhandash.utilities.buddy.model.BuddyCoverRect
import com.susobhandash.utilities.buddy.model.BuddyGesture
import com.susobhandash.utilities.buddy.model.BuddyOccasion
import com.susobhandash.utilities.buddy.model.BuddyPlayfieldSnapshot
import com.susobhandash.utilities.buddy.model.BuddyPreferences
import com.susobhandash.utilities.buddy.model.BuddySubPose
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Month
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

/**
 * Pure Kotlin personality & finite-state engine for Buddy (zero Android/network deps).
 */
object BuddyPersonalityEngine {

    const val BASE_SPRITE_DP = 128f
    const val MIN_SIZE_SCALE = 0.75f
    const val MAX_SIZE_SCALE = 1.65f

    const val MIN_X = 0.08f
    const val MAX_X = 0.92f
    const val MIN_Y = 0.16f
    const val MAX_Y = 0.90f

    private const val BASE_IDLE_TO_SLEEP_MS = 45_000L
    private const val NIGHT_IDLE_TO_SLEEP_MS = 22_000L

    fun clampSizeScale(scale: Float): Float =
        scale.takeIf { it.isFinite() }?.coerceIn(MIN_SIZE_SCALE, MAX_SIZE_SCALE) ?: 1.0f

    /**
     * Unified character size across both `BUDDY_PLAYGROUND` widget and Home free-roam overlay,
     * only shrinking if a compact widget frame is smaller than the user's chosen target size.
     */
    fun resolveUnifiedSpriteDp(
        sizeScale: Float,
        containerMinDimDp: Float
    ): Float {
        val target = BASE_SPRITE_DP * clampSizeScale(sizeScale)
        if (containerMinDimDp <= 0f) return target
        val maxFit = (containerMinDimDp - 6f).coerceAtLeast(56f)
        return target.coerceAtMost(maxFit)
    }

    fun normalizeMonthDay(input: String): String {
        val clean = input.trim()
        val match = Regex("^(\\d{1,2})[-/](\\d{1,2})$").matchEntire(clean) ?: return ""
        val month = match.groupValues[1].toIntOrNull() ?: return ""
        val day = match.groupValues[2].toIntOrNull() ?: return ""
        if (month !in 1..12) return ""
        val maxDay = Month.of(month).length(true)
        if (day !in 1..maxDay) return ""
        return "%02d-%02d".format(month, day)
    }

    fun resolveActiveOccasion(
        prefs: BuddyPreferences,
        today: LocalDate = LocalDate.now()
    ): BuddyOccasion {
        prefs.previewOccasion?.let { if (it != BuddyOccasion.NONE) return it }
        if (prefs.rainyDayManual) return BuddyOccasion.RAINY_DAY

        val mmdd = "%02d-%02d".format(today.monthValue, today.dayOfMonth)
        val birthday = normalizeMonthDay(prefs.birthdayMonthDay)
        if (birthday.isNotEmpty() && mmdd == birthday) return BuddyOccasion.BIRTHDAY

        val anniversary = normalizeMonthDay(prefs.anniversaryMonthDay)
        if (anniversary.isNotEmpty() && mmdd == anniversary) return BuddyOccasion.VIXENY_ANNIVERSARY

        if ((today.month == Month.DECEMBER && today.dayOfMonth >= 31) ||
            (today.month == Month.JANUARY && today.dayOfMonth <= 2)
        ) {
            return BuddyOccasion.NEW_YEAR
        }

        if (today.month == Month.DECEMBER && today.dayOfMonth in 20..29) {
            return BuddyOccasion.SNOWBALL
        }

        if (prefs.rainyDaySeasonalSurprise) {
            val isMonsoonSeason = today.month in listOf(Month.JUNE, Month.JULY, Month.AUGUST, Month.SEPTEMBER)
            val hash = abs((today.toEpochDay() * 31L + 17L) % 100L)
            val chancePct = if (isMonsoonSeason) 35L else 12L
            if (hash < chancePct) {
                return BuddyOccasion.RAINY_DAY
            }
        }

        return BuddyOccasion.NONE
    }

    fun idleToSleepTimeoutMs(
        frequency: BuddyAnimationFrequency,
        hourOfDay: Int
    ): Long {
        val base = if (hourOfDay >= 23 || hourOfDay < 6) NIGHT_IDLE_TO_SLEEP_MS else BASE_IDLE_TO_SLEEP_MS
        return (base * frequency.idleSleepMultiplier).toLong().coerceAtLeast(14_000L)
    }

    internal data class PeekPlacementTarget(
        val normX: Float,
        val normY: Float,
        val facingRight: Boolean
    )

    internal fun computePeekTargetAroundWidgets(
        coverRects: List<BuddyCoverRect>,
        containerWidthPx: Float,
        containerHeightPx: Float,
        spritePx: Float,
        random: Random = Random.Default
    ): PeekPlacementTarget? {
        if (coverRects.isEmpty() || containerWidthPx <= spritePx || containerHeightPx <= spritePx) {
            return null
        }
        val usableW = (containerWidthPx - spritePx).coerceAtLeast(1f)
        val usableH = (containerHeightPx - spritePx).coerceAtLeast(1f)
        val shuffled = coverRects.shuffled(random)

        for (rect in shuffled) {
            val rectL = rect.left * containerWidthPx
            val rectR = rect.right * containerWidthPx
            val rectT = rect.top * containerHeightPx
            val rectB = rect.bottom * containerHeightPx
            val midY = ((rectT + rectB) * 0.5f - spritePx * 0.5f).coerceIn(0f, usableH)
            val midX = ((rectL + rectR) * 0.5f - spritePx * 0.5f).coerceIn(0f, usableW)

            val candidates = mutableListOf<PeekPlacementTarget>()
            // Peek from LEFT side of widget (~42% peeking out, ~58% tucked behind card)
            if (rectL >= spritePx * 0.16f) {
                val x = ((rectL - spritePx * 0.42f) / usableW).coerceIn(0f, 1f)
                val y = (midY / usableH).coerceIn(0f, 1f)
                candidates += PeekPlacementTarget(normX = x, normY = y, facingRight = false)
            }
            // Peek from RIGHT side of widget (~42% peeking out, ~58% tucked behind card)
            if (containerWidthPx - rectR >= spritePx * 0.16f) {
                val x = ((rectR - spritePx * 0.58f) / usableW).coerceIn(0f, 1f)
                val y = (midY / usableH).coerceIn(0f, 1f)
                candidates += PeekPlacementTarget(normX = x, normY = y, facingRight = true)
            }
            // Peek over TOP edge of widget (ears & lowered shades visible above card)
            if (rectT >= spritePx * 0.16f) {
                val x = (midX / usableW).coerceIn(0f, 1f)
                val y = ((rectT - spritePx * 0.44f) / usableH).coerceIn(0f, 1f)
                candidates += PeekPlacementTarget(normX = x, normY = y, facingRight = random.nextBoolean())
            }
            // Peek out from BELOW bottom edge (especially for full-width top-row widgets!)
            if (containerHeightPx - rectB >= spritePx * 0.24f) {
                val x = (midX / usableW).coerceIn(0f, 1f)
                val y = ((rectB - spritePx * 0.44f) / usableH).coerceIn(0f, 1f)
                candidates += PeekPlacementTarget(normX = x, normY = y, facingRight = random.nextBoolean())
            }
            if (candidates.isNotEmpty()) {
                return candidates[random.nextInt(candidates.size)]
            }
        }
        // Fallback when a single giant widget fills edges: still tuck behind its top-left/bottom-right corner
        val first = shuffled.first()
        val rectL = first.left * containerWidthPx
        val rectT = first.top * containerHeightPx
        val fallbackX = ((rectL + spritePx * 0.12f) / usableW).coerceIn(0f, 1f)
        val fallbackY = ((rectT + spritePx * 0.12f) / usableH).coerceIn(0f, 1f)
        return PeekPlacementTarget(normX = fallbackX, normY = fallbackY, facingRight = true)
    }

    fun reduceGesture(
        current: BuddyPlayfieldSnapshot,
        gesture: BuddyGesture
    ): BuddyPlayfieldSnapshot = when (gesture) {
        is BuddyGesture.TapHead -> {
            if (current.action == BuddyActionState.SLEEP) {
                grumpyWakeSnapshot(current, gesture.timestampMs, "Hey!! I was sleeping!")
            } else {
                current.copy(
                    action = BuddyActionState.NOSE_BOOP,
                    subPose = BuddySubPose.NONE,
                    glassesLowered = true,
                    isBehindWidgets = false,
                    speechText = "*boop!*",
                    stateStartedAtMs = gesture.timestampMs,
                    stateDurationMs = 1_600L,
                    lastInteractionAtMs = gesture.timestampMs
                )
            }
        }

        is BuddyGesture.TapBody -> {
            if (current.action == BuddyActionState.SLEEP) {
                grumpyWakeSnapshot(current, gesture.timestampMs, "Grrr... five more mins!")
            } else {
                val peek = !current.glassesLowered
                current.copy(
                    action = BuddyActionState.IDLE,
                    subPose = if (peek) BuddySubPose.GLASSES_PEEK else BuddySubPose.WAVE,
                    glassesLowered = peek,
                    isBehindWidgets = false,
                    speechText = if (peek) "Found me!" else "Heya!",
                    stateStartedAtMs = gesture.timestampMs,
                    stateDurationMs = 3_600L,
                    lastInteractionAtMs = gesture.timestampMs
                )
            }
        }

        is BuddyGesture.DoubleTap -> {
            current.copy(
                action = BuddyActionState.CELEBRATE,
                subPose = BuddySubPose.COFFEE_EXCITED,
                glassesLowered = false,
                isBehindWidgets = false,
                speechText = "Dance break!",
                stateStartedAtMs = gesture.timestampMs,
                stateDurationMs = 3_200L,
                lastInteractionAtMs = gesture.timestampMs
            )
        }

        is BuddyGesture.LongPressStart -> {
            current.copy(
                action = BuddyActionState.PICKED_UP,
                subPose = BuddySubPose.NONE,
                normX = gesture.normX.coerceIn(0f, 1f),
                normY = gesture.normY.coerceIn(0f, 1f),
                targetX = gesture.normX.coerceIn(0f, 1f),
                targetY = gesture.normY.coerceIn(0f, 1f),
                glassesLowered = true,
                isBehindWidgets = false,
                speechText = "Whoa, put me down!",
                stateStartedAtMs = gesture.timestampMs,
                stateDurationMs = 15_000L,
                lastInteractionAtMs = gesture.timestampMs
            )
        }

        is BuddyGesture.LongPressDrag -> {
            if (current.action != BuddyActionState.PICKED_UP) {
                current
            } else {
                val clampedX = gesture.normX.coerceIn(0f, 1f)
                val clampedY = gesture.normY.coerceIn(0f, 1f)
                current.copy(
                    normX = clampedX,
                    normY = clampedY,
                    targetX = clampedX,
                    targetY = clampedY,
                    isBehindWidgets = false,
                    facingRight = if (abs(clampedX - current.normX) > 0.005f) clampedX >= current.normX else current.facingRight
                )
            }
        }

        is BuddyGesture.LongPressEnd -> {
            if (current.action != BuddyActionState.PICKED_UP) {
                current
            } else {
                current.copy(
                    action = BuddyActionState.IDLE,
                    subPose = BuddySubPose.SIT_SWING_LEGS,
                    glassesLowered = false,
                    isBehindWidgets = false,
                    speechText = "Safe landing!",
                    stateStartedAtMs = gesture.timestampMs,
                    stateDurationMs = 3_200L,
                    lastInteractionAtMs = gesture.timestampMs
                )
            }
        }

        is BuddyGesture.Swipe -> {
            if (current.action == BuddyActionState.SLEEP) {
                grumpyWakeSnapshot(current, gesture.timestampMs, "Don't poke the bear!")
            } else {
                val dirRight = gesture.vxNorm >= 0f
                val targetX = (current.normX + (gesture.vxNorm * 0.45f)).coerceIn(MIN_X, MAX_X)
                val targetY = (current.normY + (gesture.vyNorm * 0.36f)).coerceIn(MIN_Y, MAX_Y)
                current.copy(
                    action = BuddyActionState.MISCHIEF,
                    subPose = BuddySubPose.MISCHIEF_SPRINT,
                    targetX = targetX,
                    targetY = targetY,
                    facingRight = dirRight,
                    glassesLowered = false,
                    isBehindWidgets = false,
                    speechText = "Zoom!",
                    stateStartedAtMs = gesture.timestampMs,
                    stateDurationMs = 2_400L,
                    lastInteractionAtMs = gesture.timestampMs
                )
            }
        }

        is BuddyGesture.Shake -> {
            if (current.action == BuddyActionState.SLEEP) {
                grumpyWakeSnapshot(current, gesture.timestampMs, "Earthquake?! Let me nap!")
            } else {
                current.copy(
                    action = BuddyActionState.STARTLED,
                    subPose = BuddySubPose.NONE,
                    glassesLowered = true,
                    isBehindWidgets = false,
                    speechText = "Whoa!!",
                    stateStartedAtMs = gesture.timestampMs,
                    stateDurationMs = 2_200L,
                    lastInteractionAtMs = gesture.timestampMs
                )
            }
        }
    }

    fun onCoffeeChanged(
        current: BuddyPlayfieldSnapshot,
        totalCount: Int,
        isIncrement: Boolean,
        nowMs: Long
    ): BuddyPlayfieldSnapshot {
        return if (isIncrement) {
            current.copy(
                action = BuddyActionState.CELEBRATE,
                subPose = BuddySubPose.COFFEE_EXCITED,
                glassesLowered = false,
                isBehindWidgets = false,
                speechText = if (totalCount >= 3) "Espresso hype x$totalCount!" else "Coffee party!",
                stateStartedAtMs = nowMs,
                stateDurationMs = 3_800L,
                lastInteractionAtMs = nowMs,
                coffeeTotalCount = totalCount
            )
        } else {
            current.copy(
                action = BuddyActionState.COFFEE,
                subPose = BuddySubPose.COFFEE_OFFENDED_EMPTY,
                glassesLowered = true,
                isBehindWidgets = false,
                speechText = if (totalCount <= 0) "Zero cups?! Rude." else "Hey! My coffee!!",
                stateStartedAtMs = nowMs,
                stateDurationMs = 3_800L,
                lastInteractionAtMs = nowMs,
                coffeeTotalCount = totalCount.coerceAtLeast(0)
            )
        }
    }

    fun onForceHideAndPeek(
        current: BuddyPlayfieldSnapshot,
        coverRects: List<BuddyCoverRect>,
        containerWidthPx: Float,
        containerHeightPx: Float,
        spritePx: Float,
        nowMs: Long,
        random: Random = Random.Default
    ): BuddyPlayfieldSnapshot {
        val widgetTarget = computePeekTargetAroundWidgets(
            coverRects = coverRects,
            containerWidthPx = containerWidthPx,
            containerHeightPx = containerHeightPx,
            spritePx = spritePx,
            random = random
        )
        val peekRightCorner = widgetTarget?.let { it.normX >= 0.5f } ?: (current.normX < 0.5f)
        return current.copy(
            action = BuddyActionState.MISCHIEF,
            subPose = BuddySubPose.MISCHIEF_HIDE_PEEK,
            targetX = widgetTarget?.normX ?: if (peekRightCorner) 0.90f else 0.10f,
            targetY = widgetTarget?.normY ?: 0.78f,
            facingRight = widgetTarget?.facingRight ?: !peekRightCorner,
            glassesLowered = true,
            isBehindWidgets = widgetTarget != null,
            hideCornerRight = peekRightCorner,
            speechText = "👀 Peek!",
            stateStartedAtMs = nowMs,
            stateDurationMs = 7_500L,
            lastInteractionAtMs = nowMs,
            stepCounter = current.stepCounter + 1
        )
    }

    fun onAppLaunched(
        current: BuddyPlayfieldSnapshot,
        prefs: BuddyPreferences,
        nowMs: Long
    ): BuddyPlayfieldSnapshot {
        if (current.action == BuddyActionState.PICKED_UP || current.action == BuddyActionState.CELEBRATE) {
            return current
        }
        val allowWorkPretend = prefs.behaviorMode == BuddyBehaviorMode.AUTO_MIX ||
            prefs.behaviorMode == BuddyBehaviorMode.MISCHIEF
        if (!allowWorkPretend) return current
        return current.copy(
            action = BuddyActionState.MISCHIEF,
            subPose = BuddySubPose.MISCHIEF_PRETEND_WORK,
            glassesLowered = true,
            isBehindWidgets = false,
            speechText = "Definitely working!",
            stateStartedAtMs = nowMs,
            stateDurationMs = 3_600L
        )
    }

    fun stepSimulation(
        current: BuddyPlayfieldSnapshot,
        prefs: BuddyPreferences,
        nowMs: Long,
        deltaSec: Float,
        localDateTime: LocalDateTime = LocalDateTime.now(),
        coverRects: List<BuddyCoverRect> = emptyList(),
        containerWidthPx: Float = 0f,
        containerHeightPx: Float = 0f,
        spritePx: Float = 0f,
        random: Random = Random.Default
    ): BuddyPlayfieldSnapshot {
        if (current.action == BuddyActionState.PICKED_UP) return current

        val speed = when {
            current.action == BuddyActionState.WANDER -> 0.17f
            current.action == BuddyActionState.MISCHIEF && current.subPose == BuddySubPose.MISCHIEF_SPRINT -> 0.44f
            current.action == BuddyActionState.MISCHIEF && current.subPose == BuddySubPose.MISCHIEF_HIDE_PEEK -> 0.54f
            else -> 0f
        }

        var nextX = current.normX
        var nextY = current.normY
        var nextFacing = current.facingRight
        if (speed > 0f && deltaSec > 0f) {
            val dx = current.targetX - current.normX
            val dy = current.targetY - current.normY
            val dist = hypot(dx, dy)
            val maxMove = speed * deltaSec
            if (dist <= maxMove || dist < 0.004f) {
                nextX = current.targetX
                nextY = current.targetY
            } else {
                nextX = (current.normX + (dx / dist) * maxMove).coerceIn(0f, 1f)
                nextY = (current.normY + (dy / dist) * maxMove).coerceIn(0f, 1f)
            }
            if (abs(dx) > 0.01f &&
                !(current.action == BuddyActionState.MISCHIEF && current.subPose == BuddySubPose.MISCHIEF_HIDE_PEEK)
            ) {
                nextFacing = dx >= 0f
            }
        }

        val moved = current.copy(normX = nextX, normY = nextY, facingRight = nextFacing)

        val sleepTimeout = idleToSleepTimeoutMs(prefs.animationFrequency, localDateTime.hour)
        val idleElapsed = (nowMs - moved.lastInteractionAtMs).coerceAtLeast(0L)
        val canSleep = moved.action != BuddyActionState.SLEEP &&
            moved.action != BuddyActionState.CELEBRATE &&
            moved.action != BuddyActionState.GRUMPY_WAKE &&
            moved.action != BuddyActionState.STARTLED &&
            moved.action != BuddyActionState.NOSE_BOOP
        if (idleElapsed >= sleepTimeout && canSleep) {
            return moved.copy(
                action = BuddyActionState.SLEEP,
                subPose = BuddySubPose.CURLED_SNOOZE,
                glassesLowered = false,
                isBehindWidgets = false,
                speechText = "Zzz",
                stateStartedAtMs = nowMs,
                stateDurationMs = 20_000L,
                stepCounter = moved.stepCounter + 1
            )
        }

        val elapsed = nowMs - moved.stateStartedAtMs
        if (elapsed < moved.stateDurationMs) {
            return moved
        }

        return selectNextAutonomousState(
            current = moved,
            prefs = prefs,
            nowMs = nowMs,
            hourOfDay = localDateTime.hour,
            coverRects = coverRects,
            containerWidthPx = containerWidthPx,
            containerHeightPx = containerHeightPx,
            spritePx = spritePx,
            random = random
        )
    }

    internal fun selectNextAutonomousState(
        current: BuddyPlayfieldSnapshot,
        prefs: BuddyPreferences,
        nowMs: Long,
        hourOfDay: Int,
        coverRects: List<BuddyCoverRect> = emptyList(),
        containerWidthPx: Float = 0f,
        containerHeightPx: Float = 0f,
        spritePx: Float = 0f,
        random: Random = Random.Default
    ): BuddyPlayfieldSnapshot {
        val nextStep = current.stepCounter + 1
        if (current.action == BuddyActionState.SLEEP) {
            return current.copy(
                stateStartedAtMs = nowMs,
                stateDurationMs = 15_000L,
                stepCounter = nextStep
            )
        }

        val mult = prefs.animationFrequency.intervalMultiplier
        fun scaledMs(baseMs: Long): Long = (baseMs * mult).toLong().coerceAtLeast(2_000L)

        val targetBucket = when (prefs.behaviorMode) {
            BuddyBehaviorMode.EVERYDAY -> {
                val roll = random.nextInt(100)
                when {
                    roll < 42 -> "WANDER"
                    roll < 64 -> "GLASSES_PEEK"
                    roll < 84 -> "SIT_SWING"
                    else -> "WAVE_LOOK"
                }
            }
            BuddyBehaviorMode.COFFEE -> {
                val roll = random.nextInt(100)
                when {
                    current.coffeeTotalCount <= 0 && roll < 55 -> "COFFEE_EMPTY"
                    roll < 70 -> "COFFEE_SIP"
                    roll < 85 -> "GLASSES_PEEK"
                    else -> "WANDER"
                }
            }
            BuddyBehaviorMode.MISCHIEF -> {
                val roll = random.nextInt(100)
                when {
                    roll < 45 -> "MISCHIEF_HIDE_PEEK"
                    roll < 75 -> "MISCHIEF_SPRINT"
                    roll < 90 -> "MISCHIEF_PRETEND"
                    else -> "GLASSES_PEEK"
                }
            }
            BuddyBehaviorMode.HIDE_PEEK -> {
                val roll = random.nextInt(100)
                when {
                    roll < 78 -> "MISCHIEF_HIDE_PEEK"
                    else -> "MISCHIEF_SPRINT"
                }
            }
            BuddyBehaviorMode.AUTO_MIX -> {
                val coffeeBoost = if (hourOfDay in 7..11 || hourOfDay in 14..17) 14 else 0
                val roll = random.nextInt(100)
                when {
                    roll < 22 -> "WANDER"
                    roll < (44 + coffeeBoost) -> if (current.coffeeTotalCount <= 0 && random.nextBoolean()) "COFFEE_EMPTY" else "COFFEE_SIP"
                    roll < (62 + coffeeBoost / 2) -> "GLASSES_PEEK"
                    roll < 76 -> "SIT_SWING"
                    roll < 92 -> "MISCHIEF_HIDE_PEEK"
                    else -> "MISCHIEF_SPRINT"
                }
            }
        }

        return when (targetBucket) {
            "WANDER" -> {
                val tx = MIN_X + random.nextFloat() * (MAX_X - MIN_X)
                val ty = 0.42f + random.nextFloat() * (MAX_Y - 0.42f)
                current.copy(
                    action = BuddyActionState.WANDER,
                    subPose = BuddySubPose.NONE,
                    targetX = tx,
                    targetY = ty,
                    facingRight = tx >= current.normX,
                    glassesLowered = false,
                    isBehindWidgets = false,
                    speechText = null,
                    stateStartedAtMs = nowMs,
                    stateDurationMs = scaledMs(4_600L),
                    stepCounter = nextStep
                )
            }
            "GLASSES_PEEK" -> current.copy(
                action = BuddyActionState.IDLE,
                subPose = BuddySubPose.GLASSES_PEEK,
                glassesLowered = true,
                isBehindWidgets = false,
                speechText = null,
                stateStartedAtMs = nowMs,
                stateDurationMs = scaledMs(5_200L),
                stepCounter = nextStep
            )
            "SIT_SWING" -> current.copy(
                action = BuddyActionState.IDLE,
                subPose = BuddySubPose.SIT_SWING_LEGS,
                glassesLowered = false,
                isBehindWidgets = false,
                speechText = null,
                stateStartedAtMs = nowMs,
                stateDurationMs = scaledMs(6_200L),
                stepCounter = nextStep
            )
            "WAVE_LOOK" -> current.copy(
                action = BuddyActionState.IDLE,
                subPose = if (nextStep % 2 == 0) BuddySubPose.WAVE else BuddySubPose.LOOK_AROUND,
                glassesLowered = false,
                isBehindWidgets = false,
                speechText = if (nextStep % 2 == 0) "Hi boss!" else null,
                stateStartedAtMs = nowMs,
                stateDurationMs = scaledMs(4_800L),
                stepCounter = nextStep
            )
            "COFFEE_SIP" -> current.copy(
                action = BuddyActionState.COFFEE,
                subPose = BuddySubPose.COFFEE_SIP,
                glassesLowered = false,
                isBehindWidgets = false,
                speechText = "*sips*",
                stateStartedAtMs = nowMs,
                stateDurationMs = scaledMs(5_800L),
                stepCounter = nextStep
            )
            "COFFEE_EMPTY" -> current.copy(
                action = BuddyActionState.COFFEE,
                subPose = BuddySubPose.COFFEE_OFFENDED_EMPTY,
                glassesLowered = true,
                isBehindWidgets = false,
                speechText = "Cup's empty...",
                stateStartedAtMs = nowMs,
                stateDurationMs = scaledMs(5_000L),
                stepCounter = nextStep
            )
            "MISCHIEF_HIDE_PEEK" -> {
                val widgetTarget = computePeekTargetAroundWidgets(
                    coverRects = coverRects,
                    containerWidthPx = containerWidthPx,
                    containerHeightPx = containerHeightPx,
                    spritePx = spritePx,
                    random = random
                )
                val peekRightCorner = if (widgetTarget != null) {
                    widgetTarget.normX >= 0.5f
                } else {
                    random.nextBoolean()
                }
                val tx = widgetTarget?.normX ?: if (peekRightCorner) 0.90f else 0.10f
                val ty = widgetTarget?.normY ?: 0.78f
                val facing = widgetTarget?.facingRight ?: !peekRightCorner
                current.copy(
                    action = BuddyActionState.MISCHIEF,
                    subPose = BuddySubPose.MISCHIEF_HIDE_PEEK,
                    targetX = tx,
                    targetY = ty,
                    facingRight = facing,
                    glassesLowered = true,
                    isBehindWidgets = widgetTarget != null,
                    hideCornerRight = peekRightCorner,
                    speechText = "👀",
                    stateStartedAtMs = nowMs,
                    stateDurationMs = scaledMs(5_000L),
                    stepCounter = nextStep
                )
            }
            "MISCHIEF_SPRINT" -> {
                val sprintRight = current.normX < 0.5f
                val tx = if (sprintRight) MAX_X else MIN_X
                current.copy(
                    action = BuddyActionState.MISCHIEF,
                    subPose = BuddySubPose.MISCHIEF_SPRINT,
                    targetX = tx,
                    targetY = 0.56f + random.nextFloat() * 0.22f,
                    facingRight = sprintRight,
                    glassesLowered = false,
                    isBehindWidgets = false,
                    speechText = "Catch me!",
                    stateStartedAtMs = nowMs,
                    stateDurationMs = scaledMs(3_200L),
                    stepCounter = nextStep
                )
            }
            else -> current.copy(
                action = BuddyActionState.MISCHIEF,
                subPose = BuddySubPose.MISCHIEF_PRETEND_WORK,
                glassesLowered = true,
                isBehindWidgets = false,
                speechText = "Busy intern!",
                stateStartedAtMs = nowMs,
                stateDurationMs = scaledMs(4_800L),
                stepCounter = nextStep
            )
        }
    }

    private fun grumpyWakeSnapshot(
        current: BuddyPlayfieldSnapshot,
        nowMs: Long,
        line: String
    ): BuddyPlayfieldSnapshot = current.copy(
        action = BuddyActionState.GRUMPY_WAKE,
        subPose = BuddySubPose.NONE,
        glassesLowered = true,
        isBehindWidgets = false,
        speechText = line,
        stateStartedAtMs = nowMs,
        stateDurationMs = 2_400L,
        lastInteractionAtMs = nowMs
    )
}
