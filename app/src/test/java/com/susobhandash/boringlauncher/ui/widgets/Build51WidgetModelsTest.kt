package com.susobhandash.boringlauncher.ui.widgets

import com.susobhandash.boringlauncher.core.model.DailyChecklistItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Build51WidgetModelsTest {

    @Test
    fun tapCounter_roundTripsIncrementResetAndRename() {
        val initial = TapCounterConfig(count = 0, label = "Water | Cups", transparentBackground = true)
            .increment()
            .increment()
            .increment()
        val encoded = initial.toJson()
        val decoded = TapCounterConfig.parse(encoded)

        assertEquals(3, decoded.count)
        assertEquals("Water | Cups", decoded.label)
        assertTrue(decoded.transparentBackground)

        val reset = TapCounterConfig.parse(decoded.reset().toJson())
        assertEquals(0, reset.count)
        assertEquals("Water | Cups", reset.label)
    }

    @Test
    fun habitTracker_supportsGreenCheckRedCrossAndStreak() {
        val today = LocalDate.of(2026, 12, 24)
        var config = HabitTrackerConfig(habits = emptyList())
            .addHabit("Read")
            .addHabit("Walk")
        val readId = config.habits[0].id
        val walkId = config.habits[1].id

        config = config
            .setMark(readId, today.minusDays(2), HabitMark.CHECK)
            .setMark(readId, today.minusDays(1), HabitMark.CHECK)
            .setMark(readId, today, HabitMark.CHECK)
            .setMark(walkId, today, HabitMark.CROSS)

        val parsed = HabitTrackerConfig.parse(config.toJson())
        assertEquals(2, parsed.habits.size)
        assertEquals(HabitMark.CHECK, parsed.habits[0].markFor(today))
        assertEquals(3, parsed.habits[0].currentStreak(today))
        assertEquals(HabitMark.CROSS, parsed.habits[1].markFor(today))
        assertEquals(0, parsed.habits[1].currentStreak(today))

        // Clearing today drops today's mark while keeping prior 2-day streak intact.
        val cleared = parsed.clearDate(today)
        assertEquals(HabitMark.NONE, cleared.habits[0].markFor(today))
        assertEquals(2, cleared.habits[0].currentStreak(today))
    }

    @Test
    fun calendarAgenda_roundTripsAllThreeVariants() {
        CalendarWidgetVariant.entries.forEach { variant ->
            val cfg = CalendarAgendaConfig(variant = variant, transparentBackground = true)
            val parsed = CalendarAgendaConfig.parse(cfg.toJson())
            assertEquals(variant, parsed.variant)
            assertTrue(parsed.transparentBackground)
        }
        assertEquals(CalendarWidgetVariant.MONTH_GRID, CalendarAgendaConfig.parse("bad json").variant)
    }

    @Test
    fun quickContacts_roundTripsInitialsAndLimits() {
        var config = QuickContactsConfig()
            .addOrUpdate("Aarav Sharma", "+91 98765 43210", "Home")
            .addOrUpdate("Maya", "555-0199", "Work")

        val parsed = QuickContactsConfig.parse(config.toJson())
        assertEquals(2, parsed.contacts.size)
        assertEquals("AS", parsed.contacts[0].initials)
        assertEquals("Home", parsed.contacts[0].badge)
        assertEquals("MA", parsed.contacts[1].initials)

        val removed = parsed.removeContact(parsed.contacts[0].id)
        assertEquals(1, removed.contacts.size)
    }

    @Test
    fun dailyQuote_hasThirtyPreSeededAndRotatesDailyWithoutNext() {
        assertEquals(30, DailyQuoteLibrary.preSeeded.size)

        val day1 = LocalDate.of(2026, 12, 24)
        val day2 = day1.plusDays(1)
        val base = DailyQuoteConfig()

        val q1 = base.resolveActiveQuote(day1)
        val q2 = base.resolveActiveQuote(day2)
        assertEquals(q1.id, base.resolveActiveQuote(day1).id)
        assertNotEquals(q1.id, q2.id)

        // Adding a custom quote selects it for today; next day auto-rotates when dailyRotate = true.
        val withCustom = base.addCustomQuote("Stay kind, stay curious.", "Me", day1)
        val parsed = DailyQuoteConfig.parse(withCustom.toJson())
        assertEquals(1, parsed.customQuotes.size)
        assertEquals("Stay kind, stay curious.", parsed.resolveActiveQuote(day1).text)
        assertEquals("Me", parsed.resolveActiveQuote(day1).author)

        // Pinned mode keeps the chosen quote across days.
        val pinned = parsed.setDailyRotate(false)
        assertEquals("Stay kind, stay curious.", pinned.resolveActiveQuote(day2).text)
        assertFalse(pinned.dailyRotate)
    }

    @Test
    fun shelfChecklist_roundTripsUpToMaxItems() {
        val items = (1..15).map { idx ->
            DailyChecklistItem(id = "i$idx", text = "Task #$idx | note", done = idx % 2 == 0)
        }
        val decoded = ShelfChecklistCodec.decode(ShelfChecklistCodec.encode(items))
        assertEquals(ShelfChecklistCodec.MAX_ITEMS, decoded.size)
        assertEquals("Task #1 | note", decoded.first().text)
        assertTrue(decoded[1].done)
    }

    @Test
    fun iconRenderConfig_cacheKeyIncludesThemeIconStyleAndAccent() {
        val base = com.susobhandash.boringlauncher.data.apps.IconRenderConfig(
            themedIconsEnabled = true,
            themeIconStyle = com.susobhandash.boringlauncher.data.icons.BuiltinThemeIconStyle.MONOCHROME,
            themedBgColor = 0xFF111114.toInt(),
            themedFgColor = 0xFFF5F5F5.toInt(),
            themedAccentColor = 0
        )
        val dotMatrix = base.copy(
            themeIconStyle = com.susobhandash.boringlauncher.data.icons.BuiltinThemeIconStyle.DOT_MATRIX,
            themedAccentColor = 0xFFD71921.toInt()
        )
        assertNotEquals(base.cacheKeyFor("com.example"), dotMatrix.cacheKeyFor("com.example"))
    }

    @Test
    fun monochromeMaskAnalyzer_rejectsOpaqueBoxesAndAcceptsSparseSilhouettes() {
        val size = 48
        val opaqueBox = IntArray(size * size) { 0xFF224466.toInt() }
        assertFalse(
            com.susobhandash.boringlauncher.data.icons.MonochromeMaskAnalyzer.hasUsableSilhouette(
                pixels = opaqueBox,
                width = size,
                height = size,
                hasExplicitMonochrome = false
            )
        )

        val empty = IntArray(size * size) { 0x00000000 }
        assertFalse(
            com.susobhandash.boringlauncher.data.icons.MonochromeMaskAnalyzer.hasUsableSilhouette(
                pixels = empty,
                width = size,
                height = size,
                hasExplicitMonochrome = true
            )
        )

        val crossGlyph = IntArray(size * size) { idx ->
            val x = idx % size
            val y = idx / size
            if (x in 20..27 && y in 10..37 || y in 20..27 && x in 10..37) 0xFFFFFFFF.toInt() else 0
        }
        assertTrue(
            com.susobhandash.boringlauncher.data.icons.MonochromeMaskAnalyzer.hasUsableSilhouette(
                pixels = crossGlyph,
                width = size,
                height = size,
                hasExplicitMonochrome = false
            )
        )
    }

    @Test
    fun iconGlyphExtractor_extractsFullNetflixTwoToneNOnBlackPlate() {
        val size = 64
        val black = 0xFF000000.toInt()
        val darkRed = 0xFFB20710.toInt()
        val brightRed = 0xFFE50914.toInt()
        val pixels = IntArray(size * size) { black }
        // Draw Netflix-like N: darker vertical bars + brighter diagonal ribbon.
        for (y in 12..51) {
            for (x in 16..23) pixels[y * size + x] = darkRed
            for (x in 40..47) pixels[y * size + x] = darkRed
            val diagX = 18 + ((y - 12) * 24) / 39
            for (dx in -3..3) pixels[y * size + (diagX + dx).coerceIn(0, size - 1)] = brightRed
        }
        val mask = com.susobhandash.boringlauncher.data.icons.IconGlyphExtractor.extractContrastMask(pixels, size, size)
        assertTrue(mask != null)
        mask!!
        // Both darker vertical bars AND diagonal ribbon must be strongly preserved.
        assertTrue(mask[32 * size + 19] > 0.9f)
        assertTrue(mask[32 * size + 43] > 0.9f)
        assertTrue(mask[32 * size + 30] > 0.9f)
        assertTrue(mask[4 * size + 4] < 0.05f)
    }

    @Test
    fun iconGlyphExtractor_rejectsUniformBoxAndExtractsInnerLogoFromBadge() {
        val size = 64
        val flat = IntArray(size * size) { 0xFF224466.toInt() }
        assertTrue(com.susobhandash.boringlauncher.data.icons.IconGlyphExtractor.extractContrastMask(flat, size, size) == null)

        // Spotify-like solid green circle on transparent canvas with dark inner bar logo.
        val pixels = IntArray(size * size) { 0 }
        val green = 0xFF1DB954.toInt()
        val dark = 0xFF121212.toInt()
        for (y in 0 until size) {
            for (x in 0 until size) {
                val dx = x - 31.5f
                val dy = y - 31.5f
                if (dx * dx + dy * dy <= 24f * 24f) {
                    pixels[y * size + x] = green
                }
            }
        }
        for (y in 22..26) for (x in 19..44) pixels[y * size + x] = dark
        for (y in 31..35) for (x in 21..42) pixels[y * size + x] = dark
        for (y in 40..43) for (x in 23..40) pixels[y * size + x] = dark

        val inner = com.susobhandash.boringlauncher.data.icons.IconGlyphExtractor.extractInnerLogoMask(pixels, size, size)
        assertTrue(inner != null)
        inner!!
        assertTrue(inner[24 * size + 32] > 0.9f)
        assertTrue(inner[14 * size + 32] < 0.1f)
    }

    @Test
    fun iconGlyphExtractor_dotStrengthsPreserveDarkerAlphaStrokes() {
        val size = 34
        val maskPixels = IntArray(size * size) { 0 }
        // Dark-red opaque bar on left + bright-white opaque diagonal on right.
        for (y in 4..29) {
            for (x in 6..9) maskPixels[y * size + x] = 0xFFB20710.toInt()
            for (x in 24..27) maskPixels[y * size + x] = 0xFFFFFFFF.toInt()
        }
        val strengths = com.susobhandash.boringlauncher.data.icons.IconGlyphExtractor.computeDotStrengths(
            maskPixels = maskPixels,
            width = size,
            height = size,
            gridCount = 17
        )
        // Row 8, col 3 (left dark-red bar) and col 13 (right white bar) must be equally strong.
        assertTrue(strengths[8 * 17 + 3] > 0.9f)
        assertTrue(strengths[8 * 17 + 13] > 0.9f)
    }

    @Test
    fun coffeeTracker_roundTripsAddRenameTapMultiUndoResetAndCelebration() {
        val base = CoffeeTrackerConfig(transparentBackground = true)
            .addEntry("Alex")
            .renameEntry("cf_espresso", "Double Shot")
        val alexId = base.entries.last().id

        val tapped1 = base.recordTap(alexId, nowEpochMs = 1_000L, celebrationWindowMs = 3_000L)
        val tapped2 = tapped1.recordTap(alexId, nowEpochMs = 2_000L, celebrationWindowMs = 3_000L)

        val decoded = CoffeeTrackerConfig.parse(tapped2.toJson())
        assertTrue(decoded.transparentBackground)
        assertEquals(3, decoded.entries.size)
        assertEquals("Double Shot", decoded.entries[0].label)

        val alex = decoded.entries.last()
        assertEquals(2, alex.count)
        assertEquals(2_000L, alex.lastTapEpochMs)
        assertTrue(alex.canUndo)
        assertTrue(alex.isCelebrating(nowEpochMs = 4_500L))
        assertFalse(alex.isCelebrating(nowEpochMs = 5_500L))

        val undone1 = decoded.undoTap(alexId)
        assertEquals(1, undone1.entries.last().count)
        assertEquals(1_000L, undone1.entries.last().lastTapEpochMs)
        assertFalse(undone1.entries.last().isCelebrating(nowEpochMs = 2_000L))

        val reset = undone1.resetAllCounts()
        assertEquals(0, reset.entries.last().count)
        assertFalse(reset.entries.last().canUndo)
    }
}
