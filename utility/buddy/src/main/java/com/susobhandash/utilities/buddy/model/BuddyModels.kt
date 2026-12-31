package com.susobhandash.utilities.buddy.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class BuddyThemeSpec(
    val contentColor: Color,
    val mutedContentColor: Color,
    val accentColor: Color,
    val badgeContainerColor: Color,
    val badgeContentColor: Color,
    val isDarkSurface: Boolean,
    val reducedEffects: Boolean
)

data class BuddyPolicy(
    val regularModeActive: Boolean = true,
    val reducedEffects: Boolean = false
)

enum class BuddyCharacterId(
    val displayName: String,
    val roleLabel: String
) {
    BUDDY("Buddy", "Office Intern · Cinnamon Teddy")
}

@Immutable
data class BuddyCharacterDescriptor(
    val id: BuddyCharacterId,
    val tagline: String,
    val primaryColorHex: Long,
    val accentColorHex: Long
)

object BuddyCharacterRegistry {
    val characters: List<BuddyCharacterDescriptor> = listOf(
        BuddyCharacterDescriptor(
            id = BuddyCharacterId.BUDDY,
            tagline = "Coffee-fuelled intern in shades & Vixeny hoodie",
            primaryColorHex = 0xFFC87E3B,
            accentColorHex = 0xFF17181E
        )
    )

    fun resolve(id: BuddyCharacterId): BuddyCharacterDescriptor =
        characters.firstOrNull { it.id == id } ?: characters.first()
}

enum class BuddyBehaviorMode(
    val displayName: String,
    val description: String
) {
    AUTO_MIX("Smart Mix", "Switches naturally between Everyday, Coffee & Mischief"),
    EVERYDAY("Everyday", "Wanders, sits swinging legs, waves & snoozes"),
    COFFEE("Coffee Mode", "Obsessed with his davara-tumbler & Coffee Tracker"),
    MISCHIEF("Mischief", "Sprints, hides behind widgets, peeks & pretends to work"),
    HIDE_PEEK("Hide & Peek", "Continuously sneaks behind Home widgets and peeks out")
}

enum class BuddyAnimationFrequency(
    val displayName: String,
    val description: String,
    val intervalMultiplier: Float,
    val idleSleepMultiplier: Float
) {
    CALM("Calm", "Battery-friendly resting rhythm", 1.75f, 0.75f),
    BALANCED("Balanced", "Natural office intern energy", 1.0f, 1.0f),
    HYPER("Hyper Intern", "Extra espresso energy", 0.58f, 1.35f)
}

enum class BuddyOccasion(
    val displayName: String,
    val subtitle: String
) {
    NONE("Standard Day", "Regular Vixeny hoodie & black shades"),
    NEW_YEAR("New Year Party", "Party hat & celebratory confetti"),
    RAINY_DAY("Rainy-Day Coffee", "Cozy offline rain & steaming davara-tumbler"),
    SNOWBALL("Snowball Fight", "Winter snow & bouncy snowballs"),
    BIRTHDAY("Birthday Celebration", "Party hat, cupcake & balloon"),
    VIXENY_ANNIVERSARY("Vixeny Anniversary", "Glowing Vixeny crest & espresso toast")
}

enum class BuddyActionState {
    IDLE,
    WANDER,
    COFFEE,
    CELEBRATE,
    MISCHIEF,
    SLEEP,
    GRUMPY_WAKE,
    PICKED_UP,
    NOSE_BOOP,
    STARTLED
}

enum class BuddySubPose {
    NONE,
    LOOK_AROUND,
    GLASSES_PEEK,
    SIT_SWING_LEGS,
    WAVE,
    COFFEE_SIP,
    COFFEE_EXCITED,
    COFFEE_OFFENDED_EMPTY,
    MISCHIEF_SPRINT,
    MISCHIEF_HIDE_PEEK,
    MISCHIEF_PRETEND_WORK,
    CURLED_SNOOZE
}

/**
 * Normalized [0f..1f] rectangle inside the active Home grid page representing a placed widget or folder
 * that Buddy can duck behind and peek out from.
 */
@Immutable
data class BuddyCoverRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

sealed interface BuddyGesture {
    data class TapHead(val timestampMs: Long) : BuddyGesture
    data class TapBody(val timestampMs: Long) : BuddyGesture
    data class DoubleTap(val timestampMs: Long) : BuddyGesture
    data class LongPressStart(val normX: Float, val normY: Float, val timestampMs: Long) : BuddyGesture
    data class LongPressDrag(val normX: Float, val normY: Float) : BuddyGesture
    data class LongPressEnd(val timestampMs: Long) : BuddyGesture
    data class Swipe(val vxNorm: Float, val vyNorm: Float, val timestampMs: Long) : BuddyGesture
    data class Shake(val timestampMs: Long) : BuddyGesture
}

data class BuddyPreferences(
    val enabled: Boolean = true,
    val selectedCharacter: BuddyCharacterId = BuddyCharacterId.BUDDY,
    val behaviorMode: BuddyBehaviorMode = BuddyBehaviorMode.AUTO_MIX,
    val animationFrequency: BuddyAnimationFrequency = BuddyAnimationFrequency.BALANCED,
    val sizeScale: Float = 1.0f,
    val shakeEnabled: Boolean = false,
    val homeOverlayEnabled: Boolean = false,
    val rainyDayManual: Boolean = false,
    val rainyDaySeasonalSurprise: Boolean = true,
    val birthdayMonthDay: String = "",
    val anniversaryMonthDay: String = "",
    val previewOccasion: BuddyOccasion? = null
)

data class BuddyPlayfieldSnapshot(
    val action: BuddyActionState = BuddyActionState.IDLE,
    val subPose: BuddySubPose = BuddySubPose.GLASSES_PEEK,
    val normX: Float = 0.5f,
    val normY: Float = 0.64f,
    val targetX: Float = 0.5f,
    val targetY: Float = 0.64f,
    val facingRight: Boolean = true,
    val glassesLowered: Boolean = true,
    val isBehindWidgets: Boolean = false,
    val hideCornerRight: Boolean = false,
    val speechText: String? = null,
    val stateStartedAtMs: Long = 0L,
    val stateDurationMs: Long = 6_000L,
    val lastInteractionAtMs: Long = 0L,
    val coffeeTotalCount: Int = 0,
    val stepCounter: Int = 0
)
