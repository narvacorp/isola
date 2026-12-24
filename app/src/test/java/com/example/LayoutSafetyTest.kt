package com.example

import com.example.launcher.live.eyeCue
import com.example.launcher.live.EyeCue
import com.example.launcher.live.eyeMood
import com.example.launcher.live.EyeMood
import com.example.launcher.rehomeWidgets
import com.example.launcher.SystemWidget
import com.example.launcher.CustomPage
import com.example.launcher.LayoutHistory
import com.example.launcher.LayoutSnapshot
import com.example.launcher.IslandMode
import com.example.launcher.decodeModes
import com.example.launcher.encodeModes
import com.example.launcher.maskSecrets
import com.example.launcher.decodePages
import com.example.launcher.encodePages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LayoutSafetyTest {
    @Test fun riconoscimentoInInglese() {
        assertEquals(EyeMood.LOVE, eyeMood("Love you", 9))
        assertEquals(EyeMood.LAUGH, eyeMood("Haha", 9))
        assertEquals(EyeMood.WOW, eyeMood("Congratulations!", 9))
        assertEquals("Verification code: ••••••", maskSecrets("Verification code: 482913"))
        assertEquals("Card payment: •••", maskSecrets("Card payment: USD 1,234.50"))
        assertEquals("Order code: AB12CD", maskSecrets("Order code: AB12CD"))
    }

    @Test fun codiciCoperti() {
        assertEquals("Il tuo codice è ••••••", maskSecrets("Il tuo codice è 482913"))
        assertEquals("G-•••••• è il codice di verifica", maskSecrets("G-482913 è il codice di verifica"))
        assertEquals("OTP: ••••••.", maskSecrets("OTP: 482 913."))
        assertFalse("AB12CD" in maskSecrets("Usa AB12CD", "Codice di accesso Usa AB12CD"))
    }

    @Test fun codiciAttaccatiEMinuscoli() {
        assertEquals("OTP:••••••", maskSecrets("OTP:482913"))
        assertEquals("Codice: ••••••", maskSecrets("Codice: ab12cd"))
        assertEquals("Il codice postale è 00100", maskSecrets("Il codice postale è 00100"))
    }

    @Test fun widgetDiPagineSparite() {
        val list = listOf(SystemWidget(1, 100, "p_1"), SystemWidget(2, 100, "p_2"), SystemWidget(3, 100))
        assertEquals(listOf("p_1", "WIDGETS", "HOME"), rehomeWidgets(list, listOf(CustomPage("p_1", "x"))).map { it.page })
    }

    @Test fun espressioni() {
        assertEquals(EyeMood.LOVE, eyeMood("Buongiorno amore", 9))
        assertEquals(EyeMood.LAUGH, eyeMood("ahahah bella", 9))
        assertEquals(EyeMood.WOW, eyeMood("Tanti auguri", 9))
        assertEquals(EyeMood.CURIOUS, eyeMood("Ci sei?", 9))
        assertEquals(EyeMood.SLEEPY, eyeMood("Ci sei?", 2))
        assertEquals(EyeMood.HAPPY, eyeMood("Arrivo", 9))
    }

    @Test fun occhiateOgniTanto() {
        assertEquals(null, eyeCue(1_000, 30_000, 10, 1, 0))
        assertEquals(EyeCue(EyeMood.HAPPY, -1, 50_000), eyeCue(1_000, 50_000, 10, -1, 0))
        assertEquals(EyeMood.WINK, eyeCue(0, 5, 10, 0, 1)?.mood)
        assertEquals(EyeMood.SLEEPY, eyeCue(0, 5, 23, 1, 1)?.mood)
    }

    @Test fun importiCoperti() {
        assertEquals("Pagamento di ••• con carta", maskSecrets("Pagamento di 1.234,50 € con carta"))
        assertEquals("Addebito •••", maskSecrets("Addebito EUR 20,00"))
    }

    @Test fun testiNormaliIntatti() {
        for (text in listOf("Ci vediamo alle 20:30", "Treno 9612 in partenza", "Costa 20 € al mercato", "Il codice postale arriva domani", "Il pin è nuovo"))
            assertEquals(text, maskSecrets(text))
    }

    @Test fun cronologiaLimitataESenzaDoppioni() {
        fun snap(i: Int) = LayoutSnapshot(i.toLong(), "Home", mapOf("home_apps" to "$i"))
        var list = emptyList<LayoutSnapshot>()
        repeat(20) { list = LayoutHistory.remember(list, snap(it)) }
        assertEquals(LayoutHistory.MAX, list.size)
        assertEquals("19", list.first().values["home_apps"])
        assertEquals(list, LayoutHistory.remember(list, snap(19).copy(at = 99)))
        assertEquals(list, LayoutHistory.decode(LayoutHistory.encode(list)))
    }

    @Test fun modiPerApp() {
        val modes = mapOf("a.b" to IslandMode.OFF, "c.d" to IslandMode.COMPACT)
        assertEquals(modes, decodeModes(encodeModes(modes + ("e.f" to IslandMode.NORMAL))))
        assertEquals(emptyMap<String, IslandMode>(), decodeModes("a.b:BOH|:OFF|"))
    }

    @Test fun pagine() {
        val pages = listOf(CustomPage("p_1", "Lavoro", "work", 2, listOf("a/b", "c/d")))
        assertEquals(pages, decodePages(encodePages(pages)))
        assertEquals(emptyList<CustomPage>(), decodePages("rotto"))
        assertEquals(emptyList<CustomPage>(), decodePages(encodePages(listOf(CustomPage("HOME", "x")))))
    }
}
