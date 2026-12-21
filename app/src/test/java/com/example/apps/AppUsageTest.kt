package com.example.apps

import com.example.launcher.AppCategory
import com.example.launcher.AppEntry
import com.example.launcher.apps.UsageStats
import com.example.launcher.apps.rankUsage
import com.example.launcher.apps.selectSuggestions
import org.junit.Assert.assertEquals
import org.junit.Test

class AppUsageTest {
    private val week = 604_800_000L

    @Test fun decaysAndAccumulatesWithoutLosingRawCounts() {
        val first = UsageStats().record(0, 9)
        assertEquals(0.5, first.score(week, 18), 1e-10)
        assertEquals(0.25, first.score(2 * week, 18), 1e-10)
        val second = first.record(week, 1)
        assertEquals(2L, second.count)
        assertEquals(1.5, second.score(week, 18), 1e-10)
        assertEquals(1.75, second.score(week, 9), 1e-10)
    }

    @Test fun timeSlotChangesRankingWithoutAnotherLaunch() {
        val stats = mapOf("a" to UsageStats().record(0, 5), "b" to UsageStats().record(0, 6))
        assertEquals(listOf("a", "b"), rankUsage(stats, week, 5))
        assertEquals(listOf("b", "a"), rankUsage(stats, week, 6))
    }

    @Test fun recentLaunchOutweighsTwoOldOnesAndClockRollbackDoesNotBoostScore() {
        val old = UsageStats().record(0, 10).record(0, 10)
        val recent = UsageStats().record(2 * week, 10)
        assertEquals(1.0, recent.score(0, 18), 1e-10)
        assertEquals(listOf("new", "old"), rankUsage(mapOf("old" to old, "new" to recent), 2 * week, 10))
    }

    @Test fun suggestionsSkipMissingAndExcludedKeysBeforeApplyingLimit() {
        val main = AppEntry("mail", "Main", "Mail", AppCategory.COMMUNICATION, null)
        val work = main.copy(isWorkProfile = true, userSerial = 17)
        val other = main.copy(activityName = "Other")
        val apps = listOf(main, other, work)
        val ranking = listOf("absent", main.uniqueKey, work.uniqueKey, other.uniqueKey)
        assertEquals(listOf(work), selectSuggestions(apps, ranking, 1, setOf(main.uniqueKey)))
        assertEquals(emptyList<AppEntry>(), selectSuggestions(apps, emptyList(), 4, emptySet()))
    }
}
