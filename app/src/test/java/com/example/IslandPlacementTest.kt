package com.example

import com.example.launcher.IslandTune
import com.example.ui.island.Cutout
import com.example.ui.island.IslandGeometry
import com.example.ui.island.placeIsland
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandPlacementTest {
    private val auto = IslandTune()

    /** Regole valide sempre: pillola dentro lo schermo e fotocamera mai coperta da contenuto. */
    private fun check(g: IslandGeometry, screen: Float, cutouts: List<Cutout>) {
        val width = g.compactWidth.value
        val x = screen / 2 + g.offsetFor(g.compactWidth).value
        assertTrue("sinistra", x - width / 2 >= 7.9f)
        assertTrue("destra", x + width / 2 <= screen - 7.9f)
        assertTrue("alto", g.compactTop.value >= 1.9f)
        for (c in cutouts) {
            val touches = c.right > x - width / 2 && c.left < x + width / 2 &&
                c.bottom > g.compactTop.value && c.top < g.compactTop.value + g.height.value
            if (touches) {
                assertTrue("foro a sinistra", c.left >= x - g.holeWidth.value / 2 - 0.1f)
                assertTrue("foro a destra", c.right <= x + g.holeWidth.value / 2 + 0.1f)
            }
        }
    }

    @Test fun foroCentrale() {
        val hole = listOf(Cutout(188f, 10f, 214f, 36f))
        val g = placeIsland(402f, 46f, hole, auto)
        check(g, 402f, hole)
        assertEquals(26f, g.holeWidth.value, 0.1f)
        assertEquals(23f, g.centerY.value, 0.1f)
        assertEquals(38f, g.height.value, 0.1f)
    }

    @Test fun foroLateraleLasciaLaPillolaAlCentro() {
        val hole = listOf(Cutout(12f, 10f, 40f, 38f))
        val g = placeIsland(411f, 48f, hole, auto)
        check(g, 411f, hole)
        assertEquals(0f, g.holeWidth.value, 0.1f)
        assertEquals(0f, g.offsetX.value, 0.1f)
        assertTrue(g.stripStart.value >= 48f)
    }

    @Test fun notchLargoScendeSotto() {
        val notch = listOf(Cutout(80f, 0f, 331f, 32f))
        val g = placeIsland(411f, 32f, notch, auto)
        check(g, 411f, notch)
        assertTrue(g.compactTop.value >= 32f)
        assertTrue(g.contentTop.value > g.compactTop.value + g.height.value)
    }

    @Test fun nessunRitaglio() {
        val g = placeIsland(800f, 24f, emptyList(), auto)
        check(g, 800f, emptyList())
        assertEquals(0f, g.holeWidth.value, 0.1f)
        assertEquals(30f, g.height.value, 0.1f)
    }

    @Test fun regolazioniEstremeRestanoSicure() {
        val shapes = listOf(
            emptyList(), listOf(Cutout(188f, 10f, 214f, 36f)), listOf(Cutout(12f, 10f, 40f, 38f)),
            listOf(Cutout(12f, 10f, 40f, 38f), Cutout(362f, 10f, 390f, 38f)), listOf(Cutout(80f, 0f, 322f, 32f)),
            listOf(Cutout(170f, 0f, 232f, 28f)),
        )
        for (screen in listOf(320f, 402f, 800f)) for (cutouts in shapes) for (dx in listOf(-600, -90, -20, 0, 35, 600))
            for (dy in listOf(-30, 0, 20, 60)) for (h in listOf(0, 28, 56)) for (w in listOf(0, 80)) {
                val inside = cutouts.filter { it.right <= screen }
                check(placeIsland(screen, 40f, inside, IslandTune(dx, dy, h, w)), screen, inside)
            }
    }

    @Test fun regolazioneSalvataERiletta() {
        val tune = IslandTune(-12, 8, 44, 20)
        assertEquals(tune, IslandTune.decode(tune.encode()))
        assertEquals(auto, IslandTune.decode("1,2"))
        assertEquals(auto, IslandTune.decode(null))
        assertEquals(IslandTune(600, 60, 56, 80), IslandTune.decode("9999,999,999,999"))
    }
}
