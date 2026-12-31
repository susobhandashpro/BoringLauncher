package com.susobhandash.boringwidgets

import android.media.session.PlaybackState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

class WidgetModelsTest {

    @Test
    fun habitTracker_supportsMultipleHabitsIndependentMarksStreaksAndRename() {
        val today = LocalDate.of(2026, 12, 30)
        val yesterday = today.minusDays(1)
        val twoDaysAgo = today.minusDays(2)

        var config = HabitTrackerConfig()
            .setMark("h_water", twoDaysAgo, HabitMark.CHECK)
            .setMark("h_water", yesterday, HabitMark.CHECK)
            .toggleCheck("h_water", today)
            .toggleCross("h_read", today)

        val water = config.habits.first { it.id == "h_water" }
        val read = config.habits.first { it.id == "h_read" }
        assertEquals(HabitMark.CHECK, water.markFor(today))
        assertEquals(3, water.currentStreak(today))
        assertEquals(HabitMark.CROSS, read.markFor(today))
        assertEquals(0, read.currentStreak(today))

        // Rename preserves ID and history
        config = config.renameHabit("h_water", "Hydrate 3L")
        val renamed = config.habits.first { it.id == "h_water" }
        assertEquals("Hydrate 3L", renamed.name)
        assertEquals(3, renamed.currentStreak(today))
        assertEquals(HabitMark.CHECK, renamed.markFor(today))

        // Undo today's check drops streak back to yesterday's 2-day run
        config = config.toggleCheck("h_water", today)
        val undone = config.habits.first { it.id == "h_water" }
        assertEquals(HabitMark.NONE, undone.markFor(today))
        assertEquals(2, undone.currentStreak(today))

        // Codec round-trip
        val decoded = HabitTrackerConfig.decode(config.encode())
        assertEquals(config.habits.size, decoded.habits.size)
        assertEquals("Hydrate 3L", decoded.habits[0].name)
        assertEquals(HabitMark.CROSS, decoded.habits[1].markFor(today))
    }

    @Test
    fun habitTracker_capsAtEightAndMigratesBuild7Cleanly() {
        val today = LocalDate.of(2026, 12, 30)
        val yesterday = today.minusDays(1)
        val migrated = HabitStore.migrateFromLegacy(
            content = "",
            doneEpochDays = setOf(today.toEpochDay().toString(), yesterday.toEpochDay().toString(), "invalid")
        )
        assertEquals(1, migrated.habits.size)
        assertEquals("Drink water", migrated.habits.single().name)
        assertEquals(2, migrated.habits.single().currentStreak(today))

        var full = HabitTrackerConfig(habits = emptyList())
        repeat(10) { idx -> full = full.addHabit("Habit $idx") }
        assertEquals(HabitTrackerConfig.MAX_HABITS, full.habits.size)
    }

    @Test
    fun checklist_preservesCompletionAcrossRenameAndMigratesLegacy() {
        val migrated = ChecklistStore.migrateFromLegacy(
            rawContent = "Buy fruit\nRead a chapter\nBuy fruit\nCall home",
            checkedNames = setOf("Read a chapter")
        )
        assertEquals(3, migrated.items.size)
        val chapter = migrated.items[1]
        assertTrue(chapter.done)
        assertFalse(migrated.items[0].done)

        // Rename keeps done state
        val renamed = migrated.rename(chapter.id, "Read two chapters")
        assertTrue(renamed.items[1].done)
        assertEquals("Read two chapters", renamed.items[1].text)

        val decoded = ChecklistConfig.decode(renamed.encode())
        assertEquals(renamed.items, decoded.items)
    }

    @Test
    fun calendarGrid_handlesLocaleStartsFourToSixWeeksAndLeapYears() {
        // Feb 2026 starts on Sunday: in en-US (Sun start) it has exact 4 weeks!
        val feb2026Us = CalendarGridBuilder.build(
            month = YearMonth.of(2026, 2),
            today = LocalDate.of(2026, 2, 14),
            selectedDate = null,
            locale = Locale.US
        )
        assertEquals(listOf("S", "M", "T", "W", "T", "F", "S"), feb2026Us.weekdayHeaders)
        assertEquals(4, feb2026Us.weeks.size)
        assertEquals(1, feb2026Us.weeks[0][0].dayNumber)
        assertEquals(28, feb2026Us.weeks[3][6].dayNumber)

        // Feb 2024 leap year in UK (Monday start) has 29 days
        val feb2024Uk = CalendarGridBuilder.build(
            month = YearMonth.of(2024, 2),
            today = LocalDate.of(2024, 2, 29),
            selectedDate = null,
            locale = Locale.UK
        )
        assertEquals("M", feb2024Uk.weekdayHeaders[0])
        val days2024 = feb2024Uk.weeks.flatten().mapNotNull { it.dayNumber }
        assertEquals(29, days2024.size)
        assertTrue(feb2024Uk.weeks.flatten().first { it.dayNumber == 29 }.isToday)

        // Aug 2026 starts on Saturday: in en-US (Sun start) needs 6 weeks
        val aug2026Us = CalendarGridBuilder.build(
            month = YearMonth.of(2026, 8),
            today = LocalDate.of(2026, 8, 1),
            selectedDate = null,
            locale = Locale.US
        )
        assertEquals(6, aug2026Us.weeks.size)
        assertNull(aug2026Us.weeks[0][0].dayNumber)
        assertEquals(1, aug2026Us.weeks[0][6].dayNumber)
    }

    @Test
    fun mediaProgress_extrapolatesDuringPlaybackStopsOnPauseAndClampsAtDuration() {
        // Playing at 1x speed: 30_000ms + 12_500ms elapsed = 42_500ms of 180_000ms
        val playing = MediaProgressCalculator.compute(
            stateCode = PlaybackState.STATE_PLAYING,
            reportedPositionMs = 30_000L,
            lastPositionUpdateTimeMs = 1_000L,
            playbackSpeed = 1.0f,
            durationMs = 180_000L,
            nowElapsedRealtimeMs = 13_500L
        )
        assertNotNull(playing)
        assertEquals(42_500L, playing!!.positionMs)
        assertEquals(236, playing.permille)
        assertTrue(playing.isPlaying)

        // Playing at 1.5x speed
        val fast = MediaProgressCalculator.compute(
            stateCode = PlaybackState.STATE_PLAYING,
            reportedPositionMs = 10_000L,
            lastPositionUpdateTimeMs = 1_000L,
            playbackSpeed = 1.5f,
            durationMs = 100_000L,
            nowElapsedRealtimeMs = 11_000L
        )
        assertEquals(25_000L, fast!!.positionMs)

        // Paused does NOT advance past reported position
        val paused = MediaProgressCalculator.compute(
            stateCode = PlaybackState.STATE_PAUSED,
            reportedPositionMs = 42_500L,
            lastPositionUpdateTimeMs = 1_000L,
            playbackSpeed = 1.0f,
            durationMs = 180_000L,
            nowElapsedRealtimeMs = 99_000L
        )
        assertEquals(42_500L, paused!!.positionMs)
        assertFalse(paused.isPlaying)

        // End of track clamps cleanly
        val ended = MediaProgressCalculator.compute(
            stateCode = PlaybackState.STATE_PLAYING,
            reportedPositionMs = 175_000L,
            lastPositionUpdateTimeMs = 1_000L,
            playbackSpeed = 1.0f,
            durationMs = 180_000L,
            nowElapsedRealtimeMs = 50_000L
        )
        assertEquals(180_000L, ended!!.positionMs)
        assertEquals(1000, ended.permille)

        // Missing duration returns null
        assertNull(
            MediaProgressCalculator.compute(
                stateCode = PlaybackState.STATE_PLAYING,
                reportedPositionMs = 10_000L,
                lastPositionUpdateTimeMs = 1_000L,
                playbackSpeed = 1.0f,
                durationMs = 0L,
                nowElapsedRealtimeMs = 5_000L
            )
        )
    }

    @Test
    fun dailyQuote_hasThirtyCuratedQuotesAndSupportsCustomSelection() {
        assertEquals(30, DailyQuoteLibrary.preSeeded.size)
        val today = LocalDate.of(2026, 12, 30)
        var config = DailyQuoteConfig()
        val first = config.resolveActiveQuote(today)
        assertTrue(first.id.startsWith("q"))

        config = config.addCustomQuote("Stay steady", "Owner", today)
        assertEquals(31, config.allQuotes.size)
        assertEquals("Stay steady", config.resolveActiveQuote(today).text)

        val decoded = DailyQuoteConfig.decode(config.encode())
        assertEquals("Stay steady", decoded.resolveActiveQuote(today).text)

        val removed = decoded.removeCustomQuote(decoded.customQuotes.single().id)
        assertEquals(30, removed.allQuotes.size)
    }

    @Test
    fun habitAndChecklist_encodeEmptyListsWithoutRestoringDefaults() {
        val emptyHabits = HabitTrackerConfig.decode(HabitTrackerConfig(habits = emptyList()).encode())
        assertTrue(emptyHabits.habits.isEmpty())

        val emptyChecklist = ChecklistConfig.decode(ChecklistConfig(items = emptyList()).encode())
        assertTrue(emptyChecklist.items.isEmpty())
    }

    @Test
    fun frostedVeilAlpha_mapsDefaultAndBoundsAcrossPolarities() {
        assertEquals(0, WidgetSurfaceRenderer.frostedVeilAlpha(0, isLight = false))
        assertEquals(0, WidgetSurfaceRenderer.frostedVeilAlpha(-10, isLight = true))
        assertEquals(47, WidgetSurfaceRenderer.frostedVeilAlpha(18, isLight = false))
        assertEquals(47, WidgetSurfaceRenderer.frostedVeilAlpha(18, isLight = true))
        assertEquals(81, WidgetSurfaceRenderer.frostedVeilAlpha(34, isLight = false))
        assertEquals(224, WidgetSurfaceRenderer.frostedVeilAlpha(100, isLight = false))
        assertEquals(224, WidgetSurfaceRenderer.frostedVeilAlpha(150, isLight = true))
    }

    @Test
    fun legacyFrostedCalibration_migratesAuto78OnceAndPreservesCustomValues() {
        val autoLegacy = InMemorySharedPreferences().apply {
            edit()
                .putString("look", Look.Frosted.name)
                .putInt("opacity", WidgetSurfaceRenderer.LEGACY_AUTO_FROSTED_OPACITY)
                .apply()
        }
        WidgetThemeDefaults.calibrateLegacyFrostedIfNeeded(autoLegacy)
        assertEquals(WidgetSurfaceRenderer.DEFAULT_FROSTED_OPACITY, autoLegacy.getInt("opacity", -1))
        assertTrue(autoLegacy.getBoolean("frosted_v11_calibrated", false))

        val autoV10 = InMemorySharedPreferences().apply {
            edit()
                .putString("look", Look.Frosted.name)
                .putInt("opacity", WidgetSurfaceRenderer.LEGACY_V10_FROSTED_OPACITY)
                .putBoolean("frosted_v10_calibrated", true)
                .apply()
        }
        WidgetThemeDefaults.calibrateLegacyFrostedIfNeeded(autoV10)
        assertEquals(WidgetSurfaceRenderer.DEFAULT_FROSTED_OPACITY, autoV10.getInt("opacity", -1))
        assertTrue(autoV10.getBoolean("frosted_v11_calibrated", false))

        // Subsequent manual change back to 34/78 must not be overwritten after v11 calibration.
        autoLegacy.edit().putInt("opacity", 78).apply()
        WidgetThemeDefaults.calibrateLegacyFrostedIfNeeded(autoLegacy)
        assertEquals(78, autoLegacy.getInt("opacity", -1))

        val customFrosted = InMemorySharedPreferences().apply {
            edit()
                .putString("look", Look.Frosted.name)
                .putInt("opacity", 58)
                .apply()
        }
        WidgetThemeDefaults.calibrateLegacyFrostedIfNeeded(customFrosted)
        assertEquals(58, customFrosted.getInt("opacity", -1))

        val nonFrosted = InMemorySharedPreferences().apply {
            edit()
                .putString("look", Look.Nothing.name)
                .putInt("opacity", 78)
                .apply()
        }
        WidgetThemeDefaults.calibrateLegacyFrostedIfNeeded(nonFrosted)
        assertEquals(78, nonFrosted.getInt("opacity", -1))
    }

    @Test
    fun appearanceAndCalendarVariant_roundTripBuild10DefaultsAndStripVariant() {
        val prefs = InMemorySharedPreferences()
        val saved = Appearance(
            theme = Look.Frosted,
            polarity = ThemePolarity.DARK,
            fontPreset = FontPreset.SPACE_GROTESK,
            opacity = WidgetSurfaceRenderer.DEFAULT_FROSTED_OPACITY,
            calendarVariant = CalendarVariant.DAY_STRIP
        )
        saved.save(prefs)
        val restored = Appearance.read(prefs)

        assertEquals(Look.Frosted, restored.theme)
        assertEquals(FontPreset.SPACE_GROTESK, restored.fontPreset)
        assertEquals(18, restored.opacity)
        assertEquals(CalendarVariant.DAY_STRIP, restored.calendarVariant)
        assertEquals("Strip", restored.calendarVariant.shortLabel)
        assertTrue(prefs.getBoolean("frosted_v11_calibrated", false))
        assertEquals(FontPreset.NOTHING, FontPreset.resolve("UNKNOWN_FONT"))
        assertEquals(CalendarVariant.MONTH_GRID, CalendarVariant.resolve(null))
        assertEquals(16, Face.entries.size)
        assertEquals(11, digitalFaces.size)
    }

    @Test
    fun mediaProgress_rejectsInvalidSentinelLivestreamDurations() {
        assertNull(
            MediaProgressCalculator.compute(
                stateCode = PlaybackState.STATE_PLAYING,
                reportedPositionMs = 2_402_449_988L,
                lastPositionUpdateTimeMs = 1_000L,
                playbackSpeed = 1.0f,
                durationMs = 2_402_444_800L,
                nowElapsedRealtimeMs = 2_000L
            )
        )
    }

    @Test
    fun coffeeTracker_tapsTimestampsMultiStepUndoCelebrationAndRoundTrip() {
        var cfg = CoffeeTrackerConfig()
        assertEquals(2, cfg.entries.size)
        cfg = cfg.addEntry("Alex")
        assertEquals(3, cfg.entries.size)
        val alexId = cfg.entries.last().id

        val t1 = 1_700_000_000_000L
        val t2 = 1_700_000_060_000L
        cfg = cfg.recordTap(alexId, t1, celebrationWindowMs = 3_000L)
        var alex = cfg.entries.last()
        assertEquals(1, alex.count)
        assertEquals(t1, alex.lastTapEpochMs)
        assertTrue(alex.isCelebrating(t1 + 1_500L))
        assertFalse(alex.isCelebrating(t1 + 3_500L))

        cfg = cfg.recordTap(alexId, t2, celebrationWindowMs = 3_000L)
        alex = cfg.entries.last()
        assertEquals(2, alex.count)
        assertEquals(t2, alex.lastTapEpochMs)

        // Undo second tap restores count=1 and exact previous timestamp t1
        cfg = cfg.undoTap(alexId)
        alex = cfg.entries.last()
        assertEquals(1, alex.count)
        assertEquals(t1, alex.lastTapEpochMs)
        assertFalse(alex.isCelebrating(t2))

        // Encode / decode round-trip preserves counts, timestamps, and undo history
        val decoded = CoffeeTrackerConfig.decode(cfg.encode())
        val decodedAlex = decoded.entries.last()
        assertEquals("Alex", decodedAlex.label)
        assertEquals(1, decodedAlex.count)
        assertEquals(t1, decodedAlex.lastTapEpochMs)
        assertTrue(decodedAlex.canUndo)

        // Undo back to 0 clears timestamp
        val backToZero = decoded.undoTap(alexId).entries.last()
        assertEquals(0, backToZero.count)
        assertEquals(0L, backToZero.lastTapEpochMs)
        assertFalse(backToZero.canUndo)
    }

    @Test
    fun linkNotes_screenTimeBudget_contacts_photoSlider_andControlsModels() {
        // Link Notes: URL extraction, upsert deduplication, quick note, and round-trip
        val url = LinkNotesCodec.extractHttpUrl("Check this out: https://developer.android.com/widgets.")
        assertEquals("https://developer.android.com/widgets", url)
        var notes = LinkNotesCodec.upsert(emptyList(), "", url, "Pinned article")
        notes = LinkNotesCodec.upsert(notes, "Shopping note", null, "Coffee beans & milk")
        assertEquals(2, notes.size)
        val parsedNotes = LinkNotesCodec.decode(LinkNotesCodec.encode(notes))
        assertEquals(2, parsedNotes.size)
        assertEquals("Shopping note", parsedNotes[0].title)
        assertFalse(parsedNotes[0].hasDirectUrl)
        assertTrue(parsedNotes[1].hasDirectUrl)

        // Screen-Time Budget
        val under = ScreenTimeBudgetCalculator.compute(95L * 60_000L, 180)
        assertFalse(under.isOverBudget)
        assertEquals("1h 35m", under.usedLabel)
        assertEquals("3h", under.goalLabel)
        assertEquals("1h 25m left today", under.statusLabel)

        val over = ScreenTimeBudgetCalculator.compute(200L * 60_000L, 180)
        assertTrue(over.isOverBudget)
        assertEquals("20m over budget", over.statusLabel)

        // Priority Contacts
        var contacts = PriorityContactsConfig()
            .addOrUpdate("Maya Lin", "+15550100", "maya@example.com", "Family")
            .addOrUpdate("Alex", "", "alex@example.com", "Work")
        assertEquals(2, contacts.contacts.size)
        assertEquals("ML", contacts.contacts[0].initials)
        val decodedContacts = PriorityContactsConfig.decode(contacts.encode())
        assertEquals("maya@example.com", decodedContacts.contacts[0].email)
        contacts = decodedContacts.removeContact(decodedContacts.contacts[0].id)
        assertEquals(1, contacts.contacts.size)

        // Photo Slider wraparound & codec
        assertEquals(4, PhotoSliderConfig.wrapIndex(0, -1, 5))
        assertEquals(0, PhotoSliderConfig.wrapIndex(4, +1, 5))
        val photoCfg = PhotoSliderConfig(folderUri = "content://tree/123", folderName = "Trips", intervalMinutes = 30, currentIndex = 2)
        val decodedPhoto = PhotoSliderConfig.decode(photoCfg.encode())
        assertEquals("Trips", decodedPhoto.folderName)
        assertEquals(30, decodedPhoto.intervalMinutes)
        assertEquals(2, decodedPhoto.currentIndex)

        // Control Grid expanded quick toggles
        assertTrue(Control.SILENT.needsPolicyAccess)
        assertTrue(Control.DND.needsPolicyAccess)
        assertFalse(Control.RING.needsPolicyAccess)
        assertFalse(Control.VIBRATE.needsPolicyAccess)
        assertEquals(Control.DND, Control.parse("DND"))
    }

    private class InMemorySharedPreferences : android.content.SharedPreferences {
        private val data = linkedMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = data.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? = data[key] as? String ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (data[key] as? Set<String>)?.toMutableSet() ?: defValues
        override fun getInt(key: String?, defValue: Int): Int = (data[key] as? Int) ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = (data[key] as? Long) ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = (data[key] as? Float) ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = (data[key] as? Boolean) ?: defValue
        override fun contains(key: String?): Boolean = data.containsKey(key)
        override fun registerOnSharedPreferenceChangeListener(
            listener: android.content.SharedPreferences.OnSharedPreferenceChangeListener?
        ) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(
            listener: android.content.SharedPreferences.OnSharedPreferenceChangeListener?
        ) = Unit

        override fun edit(): android.content.SharedPreferences.Editor =
            object : android.content.SharedPreferences.Editor {
                private val pending = linkedMapOf<String, Any?>()
                private val removals = linkedSetOf<String>()
                private var clearAll = false

                override fun putString(key: String?, value: String?) = apply {
                    if (key != null) { removals.remove(key); pending[key] = value }
                }
                override fun putStringSet(key: String?, values: MutableSet<String>?) = apply {
                    if (key != null) { removals.remove(key); pending[key] = values?.toSet() }
                }
                override fun putInt(key: String?, value: Int) = apply {
                    if (key != null) { removals.remove(key); pending[key] = value }
                }
                override fun putLong(key: String?, value: Long) = apply {
                    if (key != null) { removals.remove(key); pending[key] = value }
                }
                override fun putFloat(key: String?, value: Float) = apply {
                    if (key != null) { removals.remove(key); pending[key] = value }
                }
                override fun putBoolean(key: String?, value: Boolean) = apply {
                    if (key != null) { removals.remove(key); pending[key] = value }
                }
                override fun remove(key: String?) = apply {
                    if (key != null) { pending.remove(key); removals.add(key) }
                }
                override fun clear() = apply { clearAll = true; pending.clear(); removals.clear() }
                override fun commit(): Boolean { apply(); return true }
                override fun apply() {
                    if (clearAll) data.clear()
                    removals.forEach { data.remove(it) }
                    data.putAll(pending)
                }
            }
    }
}
