package com.susobhandash.utilities.buddy

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.susobhandash.utilities.buddy.engine.BuddyPersonalityEngine
import com.susobhandash.utilities.buddy.model.BuddyAnimationFrequency
import com.susobhandash.utilities.buddy.model.BuddyBehaviorMode
import com.susobhandash.utilities.buddy.model.BuddyCharacterId
import com.susobhandash.utilities.buddy.model.BuddyOccasion
import com.susobhandash.utilities.buddy.model.BuddyPolicy
import com.susobhandash.utilities.buddy.model.BuddyPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class BuddyExternalSignal(
    val seq: Long = 0L,
    val type: SignalType = SignalType.NONE,
    val coffeeTotalCount: Int = 0,
    val timestampMs: Long = 0L
) {
    enum class SignalType {
        NONE,
        COFFEE_INCREMENTED,
        COFFEE_DECREMENTED,
        APP_LAUNCHED,
        FORCE_PEEK
    }
}

/**
 * Isolated host coordinator for `:utility:buddy`. Zero `:app` imports, zero network/location.
 */
object BuddyRuntime {
    private const val PREFS_NAME = "utility_buddy_prefs"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_CHARACTER = "character"
    private const val KEY_MODE = "mode"
    private const val KEY_FREQUENCY = "frequency"
    private const val KEY_SIZE_SCALE = "size_scale"
    private const val KEY_SHAKE = "shake_opt_in"
    private const val KEY_HOME_OVERLAY = "home_overlay"
    private const val KEY_RAINY_MANUAL = "rainy_manual"
    private const val KEY_RAINY_SURPRISE = "rainy_surprise"
    private const val KEY_BIRTHDAY = "birthday_mmdd"
    private const val KEY_ANNIVERSARY = "anniversary_mmdd"
    private const val KEY_COFFEE_TOTAL = "coffee_total_cache"

    private val _policy = MutableStateFlow(BuddyPolicy())
    val policy: StateFlow<BuddyPolicy> = _policy.asStateFlow()

    private val _preferences = MutableStateFlow(BuddyPreferences())
    val preferences: StateFlow<BuddyPreferences> = _preferences.asStateFlow()

    private val _signal = MutableStateFlow(BuddyExternalSignal())
    val signal: StateFlow<BuddyExternalSignal> = _signal.asStateFlow()

    @Volatile
    private var loaded = false

    fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun ensureLoaded(context: Context): BuddyPreferences {
        if (!loaded) {
            synchronized(this) {
                if (!loaded) {
                    val sp = prefs(context)
                    val loadedPrefs = BuddyPreferences(
                        enabled = sp.getBoolean(KEY_ENABLED, true),
                        selectedCharacter = enumByName(sp.getString(KEY_CHARACTER, null), BuddyCharacterId.BUDDY),
                        behaviorMode = enumByName(sp.getString(KEY_MODE, null), BuddyBehaviorMode.AUTO_MIX),
                        animationFrequency = enumByName(sp.getString(KEY_FREQUENCY, null), BuddyAnimationFrequency.BALANCED),
                        sizeScale = BuddyPersonalityEngine.clampSizeScale(sp.getFloat(KEY_SIZE_SCALE, 1.0f)),
                        shakeEnabled = sp.getBoolean(KEY_SHAKE, false),
                        homeOverlayEnabled = sp.getBoolean(KEY_HOME_OVERLAY, false),
                        rainyDayManual = sp.getBoolean(KEY_RAINY_MANUAL, false),
                        rainyDaySeasonalSurprise = sp.getBoolean(KEY_RAINY_SURPRISE, true),
                        birthdayMonthDay = BuddyPersonalityEngine.normalizeMonthDay(sp.getString(KEY_BIRTHDAY, "").orEmpty()),
                        anniversaryMonthDay = BuddyPersonalityEngine.normalizeMonthDay(sp.getString(KEY_ANNIVERSARY, "").orEmpty()),
                        previewOccasion = null
                    )
                    _preferences.value = loadedPrefs
                    val cachedCoffee = sp.getInt(KEY_COFFEE_TOTAL, 0).coerceAtLeast(0)
                    _signal.value = _signal.value.copy(coffeeTotalCount = cachedCoffee)
                    loaded = true
                }
            }
        }
        return _preferences.value
    }

    fun updatePreferences(context: Context, transform: (BuddyPreferences) -> BuddyPreferences) {
        val current = ensureLoaded(context)
        val updated = transform(current).let { p ->
            p.copy(
                selectedCharacter = BuddyCharacterId.BUDDY,
                sizeScale = BuddyPersonalityEngine.clampSizeScale(p.sizeScale),
                birthdayMonthDay = BuddyPersonalityEngine.normalizeMonthDay(p.birthdayMonthDay),
                anniversaryMonthDay = BuddyPersonalityEngine.normalizeMonthDay(p.anniversaryMonthDay)
            )
        }
        _preferences.value = updated
        prefs(context).edit {
            putBoolean(KEY_ENABLED, updated.enabled)
            putString(KEY_CHARACTER, updated.selectedCharacter.name)
            putString(KEY_MODE, updated.behaviorMode.name)
            putString(KEY_FREQUENCY, updated.animationFrequency.name)
            putFloat(KEY_SIZE_SCALE, updated.sizeScale)
            putBoolean(KEY_SHAKE, updated.shakeEnabled)
            putBoolean(KEY_HOME_OVERLAY, updated.homeOverlayEnabled)
            putBoolean(KEY_RAINY_MANUAL, updated.rainyDayManual)
            putBoolean(KEY_RAINY_SURPRISE, updated.rainyDaySeasonalSurprise)
            putString(KEY_BIRTHDAY, updated.birthdayMonthDay)
            putString(KEY_ANNIVERSARY, updated.anniversaryMonthDay)
        }
    }

    fun updatePolicy(regularModeActive: Boolean, reducedEffects: Boolean) {
        val next = BuddyPolicy(regularModeActive = regularModeActive, reducedEffects = reducedEffects)
        if (_policy.value != next) {
            _policy.value = next
        }
    }

    fun seedCoffeeTotal(context: Context, totalCount: Int) {
        val cleanTotal = totalCount.coerceAtLeast(0)
        prefs(context).edit { putInt(KEY_COFFEE_TOTAL, cleanTotal) }
        val prev = _signal.value
        if (prev.coffeeTotalCount != cleanTotal) {
            _signal.value = prev.copy(coffeeTotalCount = cleanTotal)
        }
    }

    fun syncCoffeeTotal(context: Context, totalCount: Int, isIncrement: Boolean) {
        val cleanTotal = totalCount.coerceAtLeast(0)
        prefs(context).edit { putInt(KEY_COFFEE_TOTAL, cleanTotal) }
        val prev = _signal.value
        _signal.value = BuddyExternalSignal(
            seq = prev.seq + 1L,
            type = if (isIncrement) BuddyExternalSignal.SignalType.COFFEE_INCREMENTED
            else BuddyExternalSignal.SignalType.COFFEE_DECREMENTED,
            coffeeTotalCount = cleanTotal,
            timestampMs = System.currentTimeMillis()
        )
    }

    fun notifyAppLaunched() {
        val prev = _signal.value
        _signal.value = prev.copy(
            seq = prev.seq + 1L,
            type = BuddyExternalSignal.SignalType.APP_LAUNCHED,
            timestampMs = System.currentTimeMillis()
        )
    }

    fun triggerHideAndPeekNow(context: Context, enableRoamOverlay: Boolean = true) {
        if (enableRoamOverlay) {
            updatePreferences(context) { it.copy(enabled = true, homeOverlayEnabled = true) }
        }
        val prev = _signal.value
        _signal.value = prev.copy(
            seq = prev.seq + 1L,
            type = BuddyExternalSignal.SignalType.FORCE_PEEK,
            timestampMs = System.currentTimeMillis()
        )
    }

    fun previewOccasion(context: Context, occasion: BuddyOccasion?) {
        val target = occasion?.takeIf { it != BuddyOccasion.NONE }
        updatePreferences(context) { it.copy(previewOccasion = target) }
    }

    private inline fun <reified E : Enum<E>> enumByName(name: String?, fallback: E): E =
        name?.let { raw -> enumValues<E>().firstOrNull { it.name == raw } } ?: fallback
}
