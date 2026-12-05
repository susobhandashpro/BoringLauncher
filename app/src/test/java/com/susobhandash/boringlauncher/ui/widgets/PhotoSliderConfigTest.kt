package com.susobhandash.boringlauncher.ui.widgets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoSliderConfigTest {

    @Test
    fun parseAndRoundTrip_preservesFolderTransitionAndClampsInterval() {
        val original = PhotoSliderConfig(
            folderUri = "content://com.android.externalstorage.documents/tree/primary%3APictures",
            folderName = "Pictures",
            transition = PhotoSlideTransition.ZOOM,
            intervalSeconds = 15,
            transparentBackground = true
        )
        val parsed = PhotoSliderConfig.parse(original.toJson())
        assertEquals(original, parsed)

        val clampedRaw = """{"transition":"SLIDE","intervalSec":120,"transparentBg":true}"""
        val clamped = PhotoSliderConfig.parse(clampedRaw)
        assertEquals(PhotoSlideTransition.SLIDE, clamped.transition)
        assertEquals(60, clamped.intervalSeconds)
        assertTrue(clamped.transparentBackground)
    }

    @Test
    fun parseMalformed_returnsDefaults() {
        val fallback = PhotoSliderConfig.parse("{not-json")
        assertEquals(PhotoSliderConfig(), fallback)
    }
}
