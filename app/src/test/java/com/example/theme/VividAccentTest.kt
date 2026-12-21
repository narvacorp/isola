package com.example.theme

import com.example.ui.theme.vividAccent
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VividAccentTest {
    private val gray = 0xFF808080.toInt()
    private val blue = 0xFF0000FF.toInt()
    private val red = 0xFFFF0000.toInt()

    @Test fun grigiSenzaTinta() {
        val grays = IntArray(256) { 0xFF000000.toInt() or (it shl 16) or (it shl 8) or it }
        assertNull(vividAccent(grays))
    }

    @Test fun prevalenzaBluDaTintaBlu() {
        val accent = vividAccent(IntArray(100) { if (it < 60) blue else if (it < 80) red else gray })
        assertNotNull(accent)
        assertTrue(accent!!.blue > accent.red)
        assertTrue(accent.blue > accent.green)
    }

    @Test fun pochiPixelSaturiSottoSogliaIgnorati() {
        assertNull(vividAccent(IntArray(1000) { if (it < 5) blue else gray }))
        assertNotNull(vividAccent(IntArray(1000) { if (it < 50) blue else gray }))
    }
}
