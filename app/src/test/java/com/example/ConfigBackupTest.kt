package com.example

import com.example.launcher.ConfigBackup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ConfigBackupTest {
    private val types = mapOf("home_apps" to String::class.java, "grid_columns" to Int::class.javaObjectType,
        "show_labels" to Boolean::class.javaObjectType, "system_widgets" to String::class.java)

    @Test fun andataERitorno() {
        val values = mapOf("home_apps" to "a/b|c/d", "grid_columns" to 5, "show_labels" to false)
        assertEquals(values, ConfigBackup.decode(ConfigBackup.encode(values + ("system_widgets" to "3:180")), types))
    }

    @Test fun scartaCioCheNonConosce() {
        val text = """{"isola":1,"config":{"grid_columns":"cinque","ignota":1,"show_labels":true,"system_widgets":"9:90"}}"""
        assertEquals(mapOf("show_labels" to true), ConfigBackup.decode(text, types))
        for (bad in listOf("", "ciao", "{}", """{"isola":2,"config":{"show_labels":true}}""", """{"isola":1,"config":{}}""")) {
            assertNull(ConfigBackup.decode(bad, types))
        }
    }
}
