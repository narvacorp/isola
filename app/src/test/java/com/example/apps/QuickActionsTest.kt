package com.example.apps

import com.example.launcher.apps.QuickAction
import com.example.launcher.apps.SearchHint
import com.example.launcher.apps.calculate
import com.example.launcher.apps.searchHints
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickActionsTest {
    @Test fun comandi() {
        assertEquals(SearchHint.Command(QuickAction.WIFI), searchHints("Wifi").first())
        assertEquals(SearchHint.Command(QuickAction.BATTERY), searchHints("batt").first())
        assertEquals(SearchHint.Command(QuickAction.DISPLAY), searchHints("luminosità").first())
        assertTrue(searchHints("w").isEmpty())
        assertTrue(searchHints("whatsapp").isEmpty())
    }

    @Test fun timerConMinuti() {
        assertEquals(listOf(SearchHint.StartTimer(10)), searchHints("timer 10"))
        assertEquals(listOf(SearchHint.StartTimer(5)), searchHints("Timer 5 minuti"))
        assertEquals(SearchHint.Command(QuickAction.TIMERS), searchHints("timer").first())
        assertTrue(searchHints("timer 0").isEmpty())
    }

    @Test fun comandiInInglese() {
        assertEquals(SearchHint.Command(QuickAction.TORCH), searchHints("flashlight").first())
        assertEquals(SearchHint.Command(QuickAction.BATTERY), searchHints("battery").first())
        assertEquals(listOf(SearchHint.StartTimer(5)), searchHints("timer 5 minutes"))
        assertEquals("0.3", calculate("0.1+0.2", java.util.Locale.ENGLISH))
    }

    @Test fun calcoli() {
        assertEquals("96", calculate("12*8"))
        assertEquals("0,3", calculate("0,1+0,2"))
        assertEquals("14", calculate("2+3x4"))
        assertEquals("20", calculate("(2+3)*4"))
        assertEquals("-6", calculate("-2*3"))
        for (bad in listOf("5", "-5", "5/0", "2+", "(2+3", "1..2+1", "ciao+1", "17track")) assertNull(bad, calculate(bad))
    }
}
