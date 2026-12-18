package com.susobhandash.boringlauncher.ui.widgets

import com.susobhandash.boringlauncher.data.media.MediaPlaybackSnapshot
import com.susobhandash.boringlauncher.data.media.MediaSessionInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaPlayerWidgetConfigTest {

    @Test
    fun parseAndRoundTrip_preservesPreferredPlayerAndTransparency() {
        val original = MediaPlayerWidgetConfig(
            preferredPlayerPackage = "com.spotify.music",
            transparentBackground = true
        )
        val parsed = MediaPlayerWidgetConfig.parse(original.toJson())
        assertEquals(original, parsed)

        val auto = MediaPlayerWidgetConfig(preferredPlayerPackage = null, transparentBackground = false)
        assertEquals(auto, MediaPlayerWidgetConfig.parse(auto.toJson()))
        assertEquals(MediaPlayerWidgetConfig(), MediaPlayerWidgetConfig.parse("{malformed"))
    }

    @Test
    fun resolveDisplayedMediaState_prefersPlayingSessionThenLinkedPlayerIdleOverUnusedIdleApp() {
        val amazonIdle = MediaSessionInfo(
            packageName = "com.amazon.mp3",
            appLabel = "Amazon Music",
            isPlaying = false,
            title = "Old Song",
            artist = "Paused · Amazon Music"
        )
        val spotifyPaused = MediaSessionInfo(
            packageName = "com.spotify.music",
            appLabel = "Spotify",
            isPlaying = false,
            title = "Maahi",
            artist = "Shaarib Toshi"
        )
        val spotifyConfig = MediaPlayerWidgetConfig(preferredPlayerPackage = "com.spotify.music")

        // When preferred player has no session and only Amazon Music is idle, show linked Spotify idle instead of Amazon Music
        val linkedIdle = resolveDisplayedMediaState(
            snapshot = MediaPlaybackSnapshot(
                hasAccess = true,
                hasActiveSession = true,
                isPlaying = false,
                title = amazonIdle.title,
                artist = amazonIdle.artist,
                packageName = amazonIdle.packageName,
                appLabel = amazonIdle.appLabel,
                sessions = listOf(amazonIdle)
            ),
            config = spotifyConfig,
            preferredAppLabel = "Spotify"
        )
        assertEquals("Spotify", linkedIdle.title)
        assertEquals("Tap to open Spotify", linkedIdle.subtitle)
        assertEquals("com.spotify.music", linkedIdle.targetPackage)
        assertFalse(linkedIdle.hasControllableSession)

        // When preferred player has a paused session alongside another idle session, pick preferred player
        val linkedPaused = resolveDisplayedMediaState(
            snapshot = MediaPlaybackSnapshot(
                hasAccess = true,
                hasActiveSession = true,
                sessions = listOf(amazonIdle, spotifyPaused)
            ),
            config = spotifyConfig,
            preferredAppLabel = "Spotify"
        )
        assertEquals("Maahi", linkedPaused.title)
        assertEquals("com.spotify.music", linkedPaused.targetPackage)
        assertTrue(linkedPaused.hasControllableSession)

        // When another app is actively playing, show active playback
        val ytPlaying = MediaSessionInfo(
            packageName = "com.google.android.apps.youtube.music",
            appLabel = "YT Music",
            isPlaying = true,
            title = "Live Track",
            artist = "Artist"
        )
        val activePlayback = resolveDisplayedMediaState(
            snapshot = MediaPlaybackSnapshot(
                hasAccess = true,
                hasActiveSession = true,
                sessions = listOf(spotifyPaused, ytPlaying)
            ),
            config = spotifyConfig,
            preferredAppLabel = "Spotify"
        )
        assertEquals("Live Track", activePlayback.title)
        assertEquals("com.google.android.apps.youtube.music", activePlayback.targetPackage)
        assertTrue(activePlayback.isPlaying)

        // No access prompt preserves preferred label when set
        val noAccess = resolveDisplayedMediaState(
            snapshot = MediaPlaybackSnapshot(hasAccess = false),
            config = MediaPlayerWidgetConfig(),
            preferredAppLabel = null
        )
        assertEquals("Media Player", noAccess.title)
        assertNull(noAccess.targetPackage)
    }
}
