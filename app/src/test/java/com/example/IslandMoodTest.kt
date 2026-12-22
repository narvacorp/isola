package com.example

import com.example.launcher.live.City
import com.example.launcher.live.HourForecast
import com.example.launcher.live.Sky
import com.example.launcher.live.Weather
import com.example.launcher.live.alarmSoon
import com.example.launcher.live.careDue
import com.example.launcher.live.skyFor
import com.example.ui.island.beatMillis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandMoodTest {
    private val hour = 3_600_000L
    private val now = 1_000 * hour

    private fun weather(code: Int, fetchedAt: Long = now, sunset: Long = now + 6 * hour) = Weather(
        City("Prova", "", 1.0, 1.0), 10.0, 10.0, code, true, 0.0, 5.0, 12.0,
        listOf(HourForecast(sunset - hour, 1.0, 0, true), HourForecast(sunset, 1.0, 0, false)), emptyList(), fetchedAt,
    )

    @Test fun cieloSoloSeVeroERecente() {
        assertEquals(Sky.RAIN, skyFor(weather(61), now))
        assertEquals(Sky.SNOW, skyFor(weather(75), now))
        assertNull(skyFor(weather(0), now))
        assertEquals(Sky.HORIZON, skyFor(weather(0, sunset = now + hour / 2), now))
        assertNull(skyFor(weather(61, fetchedAt = now - 4 * hour), now))
        assertNull(skyFor(null, now))
    }

    @Test fun svegliaVicina() {
        assertEquals(now + hour, alarmSoon(now + hour, now))
        assertNull(alarmSoon(now + 13 * hour, now))
        assertNull(alarmSoon(now - 1, now))
    }

    @Test fun acquaDiGiornoEOgniDueOre() {
        assertTrue(careDue(now - 2 * hour, now, 11))
        assertFalse(careDue(now - hour, now, 11))
        assertFalse(careDue(0, now, 22))
    }

    @Test fun battiti() {
        assertEquals(500L, beatMillis(120))
        assertEquals(beatMillis(220), beatMillis(999))
    }
}
