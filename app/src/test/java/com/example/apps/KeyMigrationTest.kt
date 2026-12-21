package com.example.apps

import com.example.launcher.AppCategory
import com.example.launcher.AppEntry
import com.example.launcher.apps.migrateKeys
import org.junit.Assert.assertEquals
import org.junit.Test

class KeyMigrationTest {
    private val main = AppEntry("pkg", "Main", "App", AppCategory.OTHER, null, userSerial = 12)
    private val work = main.copy(isWorkProfile = true, userSerial = 25)

    @Test fun keysAreStableAcrossProfilesAndActivities() {
        val apps = listOf(work, main, main.copy(activityName = "Other"))
        val saved = listOf("pkg", "pkg/Other", "pkg/Main#25", "absent", "missing/Activity#40")
        val expected = listOf("pkg/Main", "pkg/Other", "pkg/Main#25", "absent", "missing/Activity#40")
        assertEquals("pkg/Main#25", work.uniqueKey)
        assertEquals(expected, migrateKeys(saved, apps))
        assertEquals(expected, migrateKeys(expected, apps))
    }

    @Test fun neverRedirectsAnAbsentPersonalAppToWork() {
        val saved = listOf("pkg", "absent/Old")
        assertEquals(saved, migrateKeys(saved, listOf(work)))
        assertEquals(listOf("pkg/Main", "absent/Old"), migrateKeys(saved, listOf(main)))
    }
}
