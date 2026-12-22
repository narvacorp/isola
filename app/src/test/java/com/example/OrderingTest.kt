package com.example

import com.example.launcher.CustomPage
import com.example.launcher.HOME_PAGE
import com.example.launcher.LauncherPrefs
import com.example.launcher.SystemWidget
import com.example.launcher.WIDGETS_PAGE
import com.example.launcher.activePages
import com.example.launcher.decodeOrder
import com.example.launcher.encodeOrder
import com.example.launcher.decodePageOrder
import com.example.launcher.portableOrder
import com.example.launcher.movedIds
import com.example.launcher.orderedIds
import com.example.launcher.orderedPages
import com.example.launcher.tileOf
import com.example.launcher.tileRuns
import com.example.launcher.tiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderingTest {
    @Test fun vociNuoveInFondoESpariteIgnorate() {
        assertEquals(listOf("c", "a", "b", "d"), orderedIds(listOf("c", "x", "a", "c"), listOf("a", "b", "c", "d")))
        assertEquals(listOf("a", "b"), orderedIds(emptyList(), listOf("a", "b")))
    }

    @Test fun spostamentoSaltaLeNascosteEFermaAiBordi() {
        val order = listOf("a", "b", "c", "d")
        assertEquals(listOf("b", "c", "a", "d"), movedIds(order, setOf("a", "c", "d"), "a", 1))
        assertEquals(order, movedIds(order, order.toSet(), "a", -1))
        assertEquals(order, movedIds(order, order.toSet(), "d", 1))
        assertEquals(order, movedIds(order, order.toSet(), "z", 1))
        assertEquals(listOf("a", "b", "d", "c"), movedIds(order, order.toSet(), "d", -1))
    }

    @Test fun homeEWidgetCiSonoSempre() {
        val prefs = LauncherPrefs(pageOrder = listOf("p_1", "rotto"), enabledThematicPages = emptySet(),
            customPages = listOf(CustomPage("p_1", "Mia")))
        assertEquals(listOf("p_1", HOME_PAGE, WIDGETS_PAGE), prefs.activePages())
        assertEquals(8, prefs.orderedPages().size)
    }

    @Test fun senzaSceltaRestaLaDisposizioneDiSempre() {
        val prefs = LauncherPrefs(systemWidgets = listOf(SystemWidget(7, 100), SystemWidget(8, 100, "MEDIA")))
        assertEquals(listOf("s7") + prefs.homeWidgets.map(::tileOf), prefs.tiles(HOME_PAGE))
        assertEquals(prefs.hubWidgets.map(::tileOf), prefs.tiles(WIDGETS_PAGE))
        assertEquals(listOf("s8"), prefs.tiles("MEDIA"))
    }

    @Test fun ordineDeiWidgetSalvatoERiletto() {
        val order = mapOf(HOME_PAGE to listOf("ia", "s7", "ib"), "MEDIA" to listOf("s8"))
        assertEquals(order, decodeOrder(encodeOrder(order)))
        assertTrue(decodeOrder("rotto;=x;").isEmpty())
        assertTrue(decodeOrder(null).isEmpty())
        assertEquals(listOf(listOf("ia"), listOf("s7", "s8"), listOf("ib", "ic")), tileRuns(listOf("ia", "s7", "s8", "ib", "ic")))
    }

    @Test fun ordineDaFileSenzaNumeriDiWidgetESenzaEccessi() {
        assertEquals("HOME=ia,ib", portableOrder("HOME=ia,s7,ib;MEDIA=s8"))
        assertTrue(decodeOrder("a=x1;".repeat(100_000)).isEmpty())
        assertTrue(decodePageOrder("a|".repeat(100_000)).isEmpty())
        assertEquals(listOf("a", "b"), decodePageOrder("a||b|a"))
    }
}
