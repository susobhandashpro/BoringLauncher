package com.susobhandash.utilities.capsule

import org.junit.Assert.*
import org.junit.Test

class LiveContextTest {
    private fun navigation(text: String, hint: String? = null) =
        LiveContext.resolve("maps", text, hint, true, false, false, null, true, true)!!

    @Test fun metricAndImperialApproaches() {
        assertEquals(LiveInfo(LiveType.NAVIGATION, "120m", Maneuver.LEFT, true), navigation("Turn left in 120 m"))
        assertTrue(navigation("Keep right", "300 ft").imminent)
        assertFalse(navigation("Turn right in 0.3 mi").imminent)
        assertEquals(Maneuver.U_TURN, navigation("Make a U-turn in 1 km").turn)
    }

    @Test fun unsupportedInstructionsKeepSourceTextAndNoUrgency() {
        assertEquals(LiveInfo(LiveType.NAVIGATION, "90m"), navigation("90 m · Station Road"))
        assertNull(navigation("Continue for 7 minutes").metric)
    }

    @Test fun distinguishesRideAndFood() {
        fun route(pkg: String) = LiveContext.resolve(pkg, "Arriving in 8 min", null, false, true, true, 0.52f, true, true)
        assertEquals(LiveInfo(LiveType.RIDE, "8min"), route("com.ubercab"))
        assertEquals(LiveInfo(LiveType.DELIVERY, "8min"), route("in.swiggy.android"))
    }

    @Test fun noInventedProgress() {
        fun transfer(f: Float?) = LiveContext.resolve("files", "Downloading", null, false, false, true, f, true, false)
        assertEquals(LiveInfo(LiveType.TRANSFER, "50%"), transfer(0.5f))
        assertNull(transfer(null)?.metric)
        assertEquals(LiveType.OTHER, LiveContext.resolve("sport", "Match", "2–0", false, false, false, null, true, true)?.type)
    }

    @Test fun headsetOnlyWhenOngoingWithReadings() {
        fun audio(text: String, ongoing: Boolean = true) =
            LiveContext.resolve("buds", text, null, false, false, false, null, ongoing, false)
        assertEquals(LiveInfo(LiveType.AUDIO, "82%"), audio("Pixel Buds 82%"))
        assertNull(audio("Earbuds 74% · Case 63%")?.metric)
        assertNull(audio("Headphones 50% off", false))
        assertNull(audio("Connected"))
    }
}
