package com.example

import com.example.launcher.QuickLink
import com.example.launcher.edited
import com.example.launcher.moveLink
import com.example.launcher.webAddress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuickLinksTest {
    private val claude = QuickLink("Claude", "Claude", "Anthropic", "https://claude.ai", "com.anthropic.claude")
    private val other = QuickLink("u_1", "Ansa", "ansa.it", "https://ansa.it")

    @Test fun indirizzi() {
        assertEquals("https://ansa.it", webAddress(" ansa.it "))
        assertEquals("https://esempio.it", webAddress("esempio. it"))
        assertEquals("http://a.b/c?d=1", webAddress("http://a.b/c?d=1"))
        for (bad in listOf("", "ciao", "ciao mondo.it", "javascript:alert(1)", "file:///etc/x.y", "intent://a.b")) assertNull(bad, webAddress(bad))
    }

    @Test fun rinominareTieneLappEcambiareIndirizzoNo() {
        assertEquals("com.anthropic.claude", claude.edited("Il mio", claude.url).packageName)
        val moved = claude.edited("Altro", "https://www.esempio.it/x")
        assertNull(moved.packageName)
        assertEquals("esempio.it", moved.subtitle)
    }

    @Test fun sposta() {
        assertEquals(listOf(other, claude), moveLink(listOf(claude, other), "Claude", 1))
        assertEquals(listOf(claude, other), moveLink(listOf(claude, other), "Claude", -1))
    }
}
