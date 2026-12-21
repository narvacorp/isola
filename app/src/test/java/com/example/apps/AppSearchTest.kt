package com.example.apps

import com.example.launcher.AppCategory
import com.example.launcher.AppEntry
import com.example.launcher.apps.search
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSearchTest {
    private fun app(label: String) = AppEntry(label, "Main", label, AppCategory.OTHER, null)

    @Test fun normalizesAccentsCaseAndSeparators() {
        val cafe = app("Caffè–Città")
        assertEquals(listOf(cafe), search(listOf(cafe), "  CAFFE   CITTA  "))
        assertEquals(listOf(cafe), search(listOf(cafe), "cc"))
    }

    @Test fun qualityPrecedesUsageAndTiesAreStable() {
        val exact = app("GM")
        val prefix = app("Gmail")
        val initials = app("Google Maps")
        val middle = app("Segmenti")
        val other = app("Google Meet")
        val apps = listOf(middle, initials, other, prefix, exact)
        assertEquals(listOf(exact, prefix, other, initials, middle),
            search(apps, "gm", listOf(middle.uniqueKey, other.uniqueKey)))
        assertEquals(listOf(exact, prefix, initials, other, middle), search(apps, "gm"))
    }

    @Test fun oneEditOnlyForLongQueries() {
        val apps = listOf(app("Google Maps"))
        for (q in listOf("mops", "maaps", "gogle", "googel", "gool", "mapx")) {
            assertEquals(q, apps, search(apps, q))
        }
        assertTrue(search(apps, "mop").isEmpty())
        assertTrue(search(apps, "moxs").isEmpty())
    }

    @Test fun blankPreservesOrderAndRankingUsesFullKey() {
        val first = app("Mail")
        val work = first.copy(isWorkProfile = true, userSerial = 9)
        val apps = listOf(first, work)
        assertEquals(apps, search(apps, " ", listOf(work.uniqueKey)))
        assertEquals(apps.reversed(), search(apps, "mai", listOf(work.uniqueKey)))
    }
}
