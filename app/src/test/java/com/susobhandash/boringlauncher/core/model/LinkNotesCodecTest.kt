package com.susobhandash.boringlauncher.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkNotesCodecTest {

    @Test
    fun encodeAndParse_roundTripsUrlsShortcutsAndEscapedNotes() {
        val items = listOf(
            LinkNoteItem(
                id = "link-1",
                title = "Kotlin \"Coroutines\" Guide",
                url = "https://kotlinlang.org/docs/coroutines-overview.html?tab=1",
                packageName = "com.android.chrome",
                shortcutId = "abc-123",
                userSerial = 0L,
                sourceLabel = "Chrome",
                note = "Line 1\nLine 2 \\ backup",
                createdAtEpochMs = 1765800000000L
            ),
            LinkNoteItem(
                id = "link-2",
                title = "Pinned Shortcut Only",
                url = null,
                packageName = "org.mozilla.firefox",
                shortcutId = "ff-shortcut-9",
                userSerial = 10L,
                sourceLabel = "Firefox",
                note = null,
                createdAtEpochMs = 1765800001000L
            )
        )

        val encoded = LinkNotesCodec.encode(items)
        val parsed = LinkNotesCodec.parse(encoded)
        assertEquals(items, parsed)
    }

    @Test
    fun extractHttpUrl_extractsCleanUrlFromShareTextAndMetadata() {
        assertEquals(
            "https://developer.android.com/guide",
            LinkNotesCodec.extractHttpUrl(
                "uuid-1234",
                "Check out this page: https://developer.android.com/guide."
            )
        )
        assertEquals(
            "http://localhost:8080/notes",
            LinkNotesCodec.extractHttpUrl("http://localhost:8080/notes,")
        )
        assertNull(LinkNotesCodec.extractHttpUrl("Chrome shortcut", "no-url-here"))
    }

    @Test
    fun upsertLink_deduplicatesByUrlAndByShortcutIdentity() {
        val first = LinkNotesCodec.upsertLink(
            existing = emptyList(),
            title = "Example",
            url = "https://example.com/article",
            sourceLabel = "Shared Link",
            nowEpochMs = 100L
        )
        assertEquals(1, first.size)

        val second = LinkNotesCodec.upsertLink(
            existing = first,
            title = "Example Updated",
            url = "https://example.com/article",
            note = "Read later",
            nowEpochMs = 200L
        )
        assertEquals(1, second.size)
        assertEquals("Example Updated", second.first().title)
        assertEquals("Read later", second.first().note)

        val withShortcut = LinkNotesCodec.upsertLink(
            existing = second,
            title = "Docs",
            url = null,
            packageName = "com.android.chrome",
            shortcutId = "sc-1",
            userSerial = 0L,
            sourceLabel = "Chrome",
            nowEpochMs = 300L
        )
        assertEquals(2, withShortcut.size)

        // Updating the same shortcut with an attached URL merges cleanly
        val updatedShortcut = LinkNotesCodec.upsertLink(
            existing = withShortcut,
            title = "Docs",
            url = "https://docs.example.com",
            packageName = "com.android.chrome",
            shortcutId = "sc-1",
            userSerial = 0L,
            sourceLabel = "Chrome",
            nowEpochMs = 400L
        )
        assertEquals(2, updatedShortcut.size)
        assertEquals("https://docs.example.com", updatedShortcut.first().url)
        assertEquals("sc-1", updatedShortcut.first().shortcutId)
    }

    @Test
    fun formatForManualBackupText_producesReadableCopyPasteText() {
        val text = LinkNotesCodec.formatForManualBackupText(
            listOf(
                LinkNoteItem(
                    id = "1",
                    title = "Android Docs",
                    url = "https://developer.android.com",
                    note = "Reference"
                ),
                LinkNoteItem(
                    id = "2",
                    title = "My Bank",
                    packageName = "com.android.chrome",
                    shortcutId = "id-2",
                    sourceLabel = "Chrome"
                )
            )
        )
        assertTrue(text.contains("Android Docs\nhttps://developer.android.com\nReference"))
        assertTrue(text.contains("My Bank\n[Shortcut: Chrome — open or attach URL]"))
    }
}