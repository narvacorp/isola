package com.example.live

import com.example.launcher.live.NowPlaying
import org.junit.Assert.assertEquals
import org.junit.Test

class NowPlayingTest {
    private val track = NowPlaying(
        packageName = "player", appLabel = "Musica", title = "", artist = "", art = null,
        isPlaying = true, positionMs = 2_000, positionUpdatedAtElapsed = 10_000,
        speed = 1.5f, durationMs = 8_000, canSkipNext = false, canSkipPrev = false, canSeek = true,
    )

    @Test fun interpolazioneConVelocitaELimiti() {
        assertEquals(3_500L, track.positionAt(11_000))
        assertEquals(8_000L, track.positionAt(20_000))
        assertEquals(0L, track.copy(speed = -1f).positionAt(15_000))
        assertEquals(17_000L, track.copy(durationMs = 0).positionAt(20_000))
    }

    @Test fun pausaETempiNonValidi() {
        assertEquals(2_000L, track.copy(isPlaying = false).positionAt(13_000))
        assertEquals(2_000L, track.positionAt(9_000))
        assertEquals(2_000L, track.copy(positionUpdatedAtElapsed = 0).positionAt(13_000))
        assertEquals(0L, track.copy(positionMs = -1).positionAt(13_000))
    }
}
