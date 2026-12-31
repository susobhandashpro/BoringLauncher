package com.susobhandash.utilities.buddy.engine

import com.susobhandash.utilities.buddy.model.BuddyActionState
import com.susobhandash.utilities.buddy.model.BuddyAnimationFrequency
import com.susobhandash.utilities.buddy.model.BuddyBehaviorMode
import com.susobhandash.utilities.buddy.model.BuddyCharacterId
import com.susobhandash.utilities.buddy.model.BuddyCoverRect
import com.susobhandash.utilities.buddy.model.BuddyGesture
import com.susobhandash.utilities.buddy.model.BuddyOccasion
import com.susobhandash.utilities.buddy.model.BuddyPlayfieldSnapshot
import com.susobhandash.utilities.buddy.model.BuddyPreferences
import com.susobhandash.utilities.buddy.model.BuddySubPose
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.random.Random

class BuddyPersonalityEngineTest {

    @Test
    fun disturbingSleep_triggersGrumpyWake_whileDoubleTapCelebrates() {
        val sleeping = BuddyPlayfieldSnapshot(
            action = BuddyActionState.SLEEP,
            subPose = BuddySubPose.CURLED_SNOOZE,
            stateStartedAtMs = 1_000L,
            stateDurationMs = 20_000L,
            lastInteractionAtMs = 1_000L
        )
        val woken = BuddyPersonalityEngine.reduceGesture(sleeping, BuddyGesture.TapHead(5_000L))
        assertEquals(BuddyActionState.GRUMPY_WAKE, woken.action)
        assertTrue(woken.glassesLowered)

        val shaken = BuddyPersonalityEngine.reduceGesture(sleeping, BuddyGesture.Shake(6_000L))
        assertEquals(BuddyActionState.GRUMPY_WAKE, shaken.action)

        val doubleTapped = BuddyPersonalityEngine.reduceGesture(sleeping, BuddyGesture.DoubleTap(7_000L))
        assertEquals(BuddyActionState.CELEBRATE, doubleTapped.action)
    }

    @Test
    fun coffeeUpdates_celebrateOnIncrement_andGetSadGrumpyOnRemoveOrEmpty() {
        val idle = BuddyPlayfieldSnapshot(action = BuddyActionState.IDLE)
        val party = BuddyPersonalityEngine.onCoffeeChanged(idle, totalCount = 3, isIncrement = true, nowMs = 2_000L)
        assertEquals(BuddyActionState.CELEBRATE, party.action)
        assertEquals(3, party.coffeeTotalCount)

        val removedOne = BuddyPersonalityEngine.onCoffeeChanged(party, totalCount = 2, isIncrement = false, nowMs = 2_500L)
        assertEquals(BuddyActionState.COFFEE, removedOne.action)
        assertEquals(BuddySubPose.COFFEE_OFFENDED_EMPTY, removedOne.subPose)
        assertEquals(2, removedOne.coffeeTotalCount)
        assertTrue(removedOne.glassesLowered)

        val empty = BuddyPersonalityEngine.onCoffeeChanged(idle, totalCount = 0, isIncrement = false, nowMs = 3_000L)
        assertEquals(BuddyActionState.COFFEE, empty.action)
        assertEquals(BuddySubPose.COFFEE_OFFENDED_EMPTY, empty.subPose)
        assertTrue(empty.glassesLowered)
    }

    @Test
    fun appLaunch_triggersMischiefPretendWork_inAutoOrMischiefMode() {
        val sipping = BuddyPlayfieldSnapshot(
            action = BuddyActionState.COFFEE,
            subPose = BuddySubPose.COFFEE_SIP
        )
        val pretending = BuddyPersonalityEngine.onAppLaunched(
            current = sipping,
            prefs = BuddyPreferences(behaviorMode = BuddyBehaviorMode.MISCHIEF),
            nowMs = 4_000L
        )
        assertEquals(BuddyActionState.MISCHIEF, pretending.action)
        assertEquals(BuddySubPose.MISCHIEF_PRETEND_WORK, pretending.subPose)
    }

    @Test
    fun offlineOccasions_resolveCalendarAndUserDatesWithoutNetwork() {
        assertEquals(
            BuddyOccasion.NEW_YEAR,
            BuddyPersonalityEngine.resolveActiveOccasion(BuddyPreferences(), LocalDate.of(2026, 1, 1))
        )
        assertEquals(
            BuddyOccasion.SNOWBALL,
            BuddyPersonalityEngine.resolveActiveOccasion(BuddyPreferences(), LocalDate.of(2026, 12, 24))
        )
        assertEquals(
            BuddyOccasion.BIRTHDAY,
            BuddyPersonalityEngine.resolveActiveOccasion(
                BuddyPreferences(birthdayMonthDay = "7/14"),
                LocalDate.of(2026, 7, 14)
            )
        )
        assertEquals(
            BuddyOccasion.VIXENY_ANNIVERSARY,
            BuddyPersonalityEngine.resolveActiveOccasion(
                BuddyPreferences(anniversaryMonthDay = "04-09"),
                LocalDate.of(2026, 4, 9)
            )
        )
        assertEquals(
            BuddyOccasion.RAINY_DAY,
            BuddyPersonalityEngine.resolveActiveOccasion(
                BuddyPreferences(rainyDayManual = true),
                LocalDate.of(2026, 3, 10)
            )
        )
    }

    @Test
    fun idleTimeout_transitionsIntoSleep_andClampsPickupBounds() {
        val prefs = BuddyPreferences(animationFrequency = BuddyAnimationFrequency.CALM)
        val idle = BuddyPlayfieldSnapshot(
            action = BuddyActionState.IDLE,
            stateStartedAtMs = 0L,
            stateDurationMs = 60_000L,
            lastInteractionAtMs = 0L
        )
        val sleeping = BuddyPersonalityEngine.stepSimulation(
            current = idle,
            prefs = prefs,
            nowMs = 50_000L,
            deltaSec = 0.016f,
            localDateTime = LocalDateTime.of(2026, 12, 31, 16, 0)
        )
        assertEquals(BuddyActionState.SLEEP, sleeping.action)
        assertEquals(BuddySubPose.CURLED_SNOOZE, sleeping.subPose)

        val picked = BuddyPersonalityEngine.reduceGesture(
            sleeping,
            BuddyGesture.LongPressStart(0.99f, 0.01f, 51_000L)
        )
        assertEquals(BuddyActionState.PICKED_UP, picked.action)
        assertEquals(0.99f, picked.normX, 0.0001f)
        assertEquals(0.01f, picked.normY, 0.0001f)
    }

    @Test
    fun unifiedSizeAndPeekTarget_matchWidgetAndFreeRoamAndHideBehindPlacedWidgets() {
        assertEquals(listOf(BuddyCharacterId.BUDDY), BuddyCharacterId.entries)

        val scale = BuddyPersonalityEngine.clampSizeScale(1.25f)
        val widgetSize = BuddyPersonalityEngine.resolveUnifiedSpriteDp(scale, containerMinDimDp = 220f)
        val roamSize = BuddyPersonalityEngine.resolveUnifiedSpriteDp(scale, containerMinDimDp = 390f)
        assertEquals(160f, widgetSize, 0.01f)
        assertEquals(widgetSize, roamSize, 0.01f)

        val compactSize = BuddyPersonalityEngine.resolveUnifiedSpriteDp(1.5f, containerMinDimDp = 120f)
        assertEquals(114f, compactSize, 0.01f)

        val peek = BuddyPersonalityEngine.computePeekTargetAroundWidgets(
            coverRects = listOf(BuddyCoverRect(left = 0.25f, top = 0.22f, right = 0.85f, bottom = 0.56f)),
            containerWidthPx = 1000f,
            containerHeightPx = 1400f,
            spritePx = 320f,
            random = Random(42)
        )
        assertNotNull(peek)

        val fullWidthTopPeek = BuddyPersonalityEngine.computePeekTargetAroundWidgets(
            coverRects = listOf(BuddyCoverRect(left = 0.02f, top = 0.01f, right = 0.98f, bottom = 0.25f)),
            containerWidthPx = 1000f,
            containerHeightPx = 1400f,
            spritePx = 320f,
            random = Random(7)
        )
        assertNotNull(fullWidthTopPeek)

        val forcedPeek = BuddyPersonalityEngine.onForceHideAndPeek(
            current = BuddyPlayfieldSnapshot(),
            coverRects = listOf(BuddyCoverRect(left = 0.02f, top = 0.01f, right = 0.98f, bottom = 0.25f)),
            containerWidthPx = 1000f,
            containerHeightPx = 1400f,
            spritePx = 320f,
            nowMs = 12_000L,
            random = Random(7)
        )
        assertEquals(BuddyActionState.MISCHIEF, forcedPeek.action)
        assertEquals(BuddySubPose.MISCHIEF_HIDE_PEEK, forcedPeek.subPose)
        assertEquals(true, forcedPeek.isBehindWidgets)
    }

    @Test
    fun hidePeekBehaviorMode_prioritizesPeekingAcrossTransitions() {
        val prefs = BuddyPreferences(behaviorMode = BuddyBehaviorMode.HIDE_PEEK)
        var state = BuddyPlayfieldSnapshot(
            action = BuddyActionState.IDLE,
            stateStartedAtMs = 0L,
            stateDurationMs = 1_000L,
            lastInteractionAtMs = 0L
        )
        state = BuddyPersonalityEngine.stepSimulation(
            current = state,
            prefs = prefs,
            nowMs = 2_000L,
            deltaSec = 0.016f,
            localDateTime = LocalDateTime.of(2026, 12, 31, 16, 0),
            coverRects = listOf(BuddyCoverRect(left = 0.25f, top = 0.25f, right = 0.85f, bottom = 0.55f)),
            containerWidthPx = 1000f,
            containerHeightPx = 1400f,
            spritePx = 320f,
            random = Random(1)
        )
        assertEquals(BuddyActionState.MISCHIEF, state.action)
        assertEquals(BuddySubPose.MISCHIEF_HIDE_PEEK, state.subPose)
        assertEquals(true, state.isBehindWidgets)
    }
}
