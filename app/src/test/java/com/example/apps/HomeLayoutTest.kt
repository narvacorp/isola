package com.example.apps

import com.example.launcher.apps.refreshHome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeLayoutTest {
    private val all = ('a'..'z').map { it.toString() }

    private fun keys(s: String) = s.map { it.toString() }

    private fun refresh(
        current: List<String> = emptyList(),
        ranking: List<String> = all,
        available: Set<String> = all.toSet(),
        dock: Set<String> = emptySet(),
        pinned: Set<String> = emptySet(),
        hidden: Set<String> = emptySet(),
        capacity: Int = 4,
    ) = refreshHome(current, ranking, available, dock, pinned, hidden, capacity)

    @Test fun capienzaRispettata() {
        assertEquals(keys("abcd"), refresh())
        assertEquals(keys("ab"), refresh(ranking = keys("ab")))
        assertEquals(4, refresh(current = keys("abcdefgh")).size)
        assertEquals(2, refresh(current = keys("abcd"), pinned = setOf("x", "y", "z"), capacity = 2).size)
    }

    @Test fun appDellaBarraMaiInHome() {
        val result = refresh(current = keys("abcd"), dock = setOf("a", "c"))
        assertEquals(4, result.size)
        assertFalse("a" in result)
        assertFalse("c" in result)
        assertFalse("z" in refresh(dock = setOf("z"), pinned = setOf("z")))
    }

    @Test fun nascosteEscluse() {
        val result = refresh(current = keys("abcd"), hidden = setOf("b"))
        assertEquals(keys("aecd"), result)
    }

    @Test fun fissatePresentiAncheFuoriClassifica() {
        val ranking = keys("abcdefgh")
        val result = refresh(current = keys("abcd"), ranking = ranking, pinned = setOf("z"))
        assertEquals(4, result.size)
        assertTrue("z" in result)
        assertTrue("z" in refresh(current = result, ranking = emptyList(), pinned = setOf("z")))
    }

    @Test fun fissataGiaPresenteRestaAncheRiducendoLeColonne() {
        val result = refresh(current = keys("abcdz"), pinned = setOf("z"), capacity = 4)
        assertEquals(4, result.size)
        assertTrue("z" in result)
    }

    @Test fun posizioniStabili() {
        val result = refresh(
            current = keys("abcd"), ranking = keys("abcde"),
            available = (all - "b").toSet(),
        )
        assertEquals(keys("aecd"), result)
    }

    @Test fun cambiareOrdineInClassificaNonSposta() {
        assertEquals(keys("abcd"), refresh(current = keys("abcd"), ranking = keys("dcba")))
    }

    @Test fun isteresiScesaDiPocoNonEsce() {
        // d scende al sesto posto: oltre la soglia di 4, ma di poco.
        val result = refresh(current = keys("abcd"), ranking = keys("abcefdgh"))
        assertEquals(keys("abcd"), result)
    }

    @Test fun isteresiScesaDiMoltoEsce() {
        val result = refresh(current = keys("abcd"), ranking = keys("abcefghijkd"))
        assertEquals(keys("abce"), result)
    }

    @Test fun disinstallateRimosse() {
        val result = refresh(
            current = keys("abcd"), available = (all - listOf("a", "z")).toSet(),
            pinned = setOf("z"),
        )
        assertEquals(4, result.size)
        assertFalse("a" in result)
        assertFalse("z" in result)
    }

    @Test fun nessunDuplicato() {
        val result = refresh(current = keys("abcd"), ranking = keys("aabbccddee"), pinned = setOf("a"))
        assertEquals(keys("abcd"), result)
    }

    @Test fun duplicatiGiaSalvatiNonSvuotanoLaHome() {
        val result = refresh(current = keys("aab"), ranking = keys("abc"), capacity = 2)
        assertEquals(keys("ab"), result)
    }

    @Test fun idempotente() {
        val ranking = keys("hgabcdefij")
        val cases = listOf(emptyList(), keys("abcd"), keys("jicb"), keys("abcdefgh"))
        for (current in cases) {
            val once = refresh(current, ranking, dock = setOf("g"), pinned = setOf("z"), hidden = setOf("c"))
            val twice = refresh(once, ranking, dock = setOf("g"), pinned = setOf("z"), hidden = setOf("c"))
            assertEquals("partendo da $current", once, twice)
        }
    }
}
