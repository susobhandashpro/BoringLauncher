package com.susobhandash.boringlauncher.ui.widgets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoSliderConfigTest {

    @Test
    fun parseAndRoundTrip_preservesFolderTransitionIntervalAndLastPosition() {
        val original = PhotoSliderConfig(
            folderUri = "content://com.android.externalstorage.documents/tree/primary%3APictures",
            folderName = "Pictures",
            transition = PhotoSlideTransition.ZOOM,
            intervalSeconds = 15,
            transparentBackground = true,
            lastIndex = 4,
            lastUri = "content://com.android.externalstorage.documents/tree/primary%3APictures/document/img4.jpg"
        )
        val parsed = PhotoSliderConfig.parse(original.toJson())
        assertEquals(original, parsed)

        val clampedRaw = """{"transition":"SLIDE","intervalSec":120,"transparentBg":true}"""
        val clamped = PhotoSliderConfig.parse(clampedRaw)
        assertEquals(PhotoSlideTransition.SLIDE, clamped.transition)
        assertEquals(60, clamped.intervalSeconds)
        assertTrue(clamped.transparentBackground)
        assertEquals(0, clamped.lastIndex)
    }

    @Test
    fun parseMalformed_returnsDefaults() {
        val fallback = PhotoSliderConfig.parse("{not-json")
        assertEquals(PhotoSliderConfig(), fallback)
    }

    @Test
    fun resolveIndex_matchesSavedUriAcrossFolderUpdatesAndClampsFallback() {
        val uris = listOf("u0", "u1", "u2", "u3")
        assertEquals(2, PhotoSliderRuntimeStore.resolveIndex(uris, preferredUri = "u2", fallbackIndex = 0))
        assertEquals(3, PhotoSliderRuntimeStore.resolveIndex(uris, preferredUri = "deleted", fallbackIndex = 9))
        assertEquals(0, PhotoSliderRuntimeStore.resolveIndex(emptyList(), preferredUri = "u1", fallbackIndex = 2))
    }
}
