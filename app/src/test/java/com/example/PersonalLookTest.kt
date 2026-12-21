package com.example

import androidx.compose.ui.graphics.Color
import com.example.launcher.AppCategory
import com.example.launcher.AppEntry
import com.example.launcher.CategoryChoices
import com.example.ui.theme.duotone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalLookTest {
    @Test fun laSceltaDellaRaccoltaVince() {
        val choices = CategoryChoices.decode(CategoryChoices.encode(mapOf("a.b" to AppCategory.GAMES)))
        val apps = listOf(AppEntry("a.b", "M", "A", AppCategory.OTHER, null), AppEntry("c.d", "M", "C", AppCategory.TOOLS, null))
        assertEquals(listOf(AppCategory.GAMES, AppCategory.TOOLS), CategoryChoices.apply(apps, choices).map { it.category })
        assertTrue(CategoryChoices.decode("rotto|x=BOH|=|").isEmpty())
        assertTrue(CategoryChoices.decode(null).isEmpty())
    }

    @Test fun laTintaVaDaScuroAChiaro() {
        val m = duotone(Color(0xFF3366CC))
        for (row in 0..2) {
            val black = m[row * 5 + 4]
            val white = black + 255f * (m[row * 5] + m[row * 5 + 1] + m[row * 5 + 2])
            assertTrue(black in 0f..80f && white in 100f..255.5f)
        }
    }
}
