package com.example

import com.example.launcher.AppCategory
import com.example.launcher.AppEntry
import com.example.launcher.CategoryChoices
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryChoicesTest {
    @Test fun laSceltaDellaRaccoltaVince() {
        val choices = CategoryChoices.decode(CategoryChoices.encode(mapOf("a.b" to AppCategory.GAMES)))
        val apps = listOf(AppEntry("a.b", "M", "A", AppCategory.OTHER, null), AppEntry("c.d", "M", "C", AppCategory.TOOLS, null))
        assertEquals(listOf(AppCategory.GAMES, AppCategory.TOOLS), CategoryChoices.apply(apps, choices).map { it.category })
        assertTrue(CategoryChoices.decode("rotto|x=BOH|=|").isEmpty())
        assertTrue(CategoryChoices.decode(null).isEmpty())
    }
}
