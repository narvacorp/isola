package com.example.live

import com.example.launcher.live.EyeMood
import com.example.launcher.live.EyeProp
import com.example.launcher.live.EyeWhim
import com.example.launcher.live.insisting
import com.example.launcher.live.steadyProp
import com.example.launcher.live.Pulse
import com.example.launcher.live.eyeWhim
import com.example.launcher.live.isNewMorning
import com.example.launcher.live.next
import com.example.launcher.live.pulseOf
import com.example.launcher.live.restingMood
import com.example.launcher.live.yoyo
import androidx.compose.ui.geometry.Offset
import com.example.ui.island.DISGUISED
import com.example.ui.island.EyeStage
import com.example.ui.island.beside
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LivingEyesTest {
    @Test fun beatsFallWhereTheMetronomePutsThem() {
        val pulse = Pulse(120, 4, 1_000)
        assertEquals(500L to 1, pulse.next(1_000))
        assertEquals(1L to 1, pulse.next(1_499))
        assertEquals(500L to 0, pulse.next(2_500))
    }

    @Test fun anHourLaterTheyAreStillInTime() {
        val pulse = Pulse(97, 3, 0)
        val beat = 5_820L // un'ora esatta
        val (wait, index) = pulse.next(3_600_000 - 10)
        assertEquals(10L, wait)
        assertEquals((beat % 3).toInt(), index)
    }

    @Test fun impossibleNumbersFromOtherAppsAreIgnored() {
        for (start in listOf(Long.MIN_VALUE, -1L, Long.MAX_VALUE)) assertEquals(null, pulseOf(120, 4, start, 5_000))
        assertEquals(null, pulseOf(0, 4, 0, 5_000))
        assertEquals(Pulse(120, 16, 4_000), pulseOf(120, 99, 4_000, 5_000))
    }

    @Test fun aRhythmStartingLaterStillCounts() = assertEquals(100L to 0, Pulse(60, 4, 5_000).next(4_900))

    @Test fun theYoyoComesBackToTheHand() {
        assertEquals(0f, yoyo(0f), 0.001f)
        assertEquals(0f, yoyo(1f), 0.001f)
        assertEquals(1f, yoyo(0.75f), 0.001f)
        for (step in 0..1_000) {
            assertTrue(yoyo(step / 1_000f) in 0f..1f)
            // Senza strappi: fra un istante e l'altro si sposta poco.
            assertTrue(kotlin.math.abs(yoyo(step / 1_000f) - yoyo((step + 1) / 1_000f)) < 0.02f)
        }
    }

    @Test fun atRestTheyTellHowThePhoneIs() {
        assertEquals(EyeMood.CALM, restingMood(quiet = false, charging = false, hour = 10))
        assertEquals(EyeMood.SLEEPY, restingMood(quiet = true, charging = false, hour = 10))
        assertEquals(EyeMood.SLEEPY, restingMood(quiet = false, charging = false, hour = 2))
        assertEquals(EyeMood.TENDER, restingMood(quiet = false, charging = false, hour = 10, tired = true))
        assertEquals(EyeMood.SLEEPY, restingMood(quiet = false, charging = true, hour = 10, tired = true))
    }

    @Test fun whimsAreRareAndAllOfThemHappen() {
        val all = (0..99).map(::eyeWhim)
        assertEquals(EyeWhim.entries.toSet(), all.toSet())
        assertEquals(52, all.count { it == EyeWhim.BLINK || it == EyeWhim.BLINK_TWICE })
    }

    @Test fun theEyesNeverStandUnderTheIconNorOffTheScreen() {
        assertEquals(Offset(500f, 836f), beside(Offset(500f, 1_000f), 1_080f, 164f, 90f, 280f))
        assertEquals(90f, beside(Offset(20f, 1_000f), 1_080f, 164f, 90f, 280f).x)
        // In alto non c'e posto: di fianco, verso il centro.
        assertEquals(300f, beside(Offset(200f, 300f), 1_080f, 164f, 90f, 280f).y)
        assertEquals(90f, beside(Offset(200f, -40f), 1_080f, 164f, 90f, 280f).y)
        assertTrue(beside(Offset(900f, 300f), 1_080f, 164f, 90f, 280f).x < 900f)
    }

    @Test fun `si svegliano una volta al giorno e solo di mattina`() {
        assertTrue(isNewMorning(lastDay = 9, today = 10, hour = 7))
        assertFalse(isNewMorning(lastDay = 10, today = 10, hour = 7))
        assertFalse(isNewMorning(lastDay = 9, today = 10, hour = 11))
        assertFalse(isNewMorning(lastDay = 9, today = 10, hour = 4))
    }

    @Test fun `gli accessori raccontano quello che succede`() {
        assertEquals(EyeProp.SUNGLASSES, steadyProp(torchOn = true, reading = true))
        assertEquals(EyeProp.READING, steadyProp(torchOn = false, reading = true))
        assertEquals(null, steadyProp(torchOn = false, reading = false))
    }

    @Test fun `il travestimento arriva solo a chi insiste`() {
        assertFalse(insisting(listOf(0L, 100L, 200L)))
        assertFalse(insisting(listOf(0L, 1_000L, 2_000L, 3_000L)))
        assertTrue(insisting(listOf(0L, 5_000L, 5_300L, 5_600L, 5_900L)))
    }

    @Test fun `durante lo scherzo i tocchi non aprono altro, durante una chiamata non si scherza`() {
        val stage = EyeStage()
        assertEquals(listOf(false, false, false, true, true), listOf(10_000L, 10_300L, 10_600L, 10_900L, 11_500L).map(stage::answers))
        assertFalse(stage.answers(10_900L + DISGUISED))
        stage.discreet = true
        assertTrue((1..6).none { stage.answers(20_000L + it * 200L) })
    }
}
