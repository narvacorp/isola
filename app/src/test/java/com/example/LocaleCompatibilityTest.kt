package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.example.launcher.AppCategory
import com.example.launcher.IslandMode
import com.example.launcher.LauncherPreferencesRepository
import com.example.launcher.LayoutHistory
import com.example.launcher.ThematicPage
import com.example.launcher.WallpaperPreset
import com.example.launcher.WidgetKind
import com.example.launcher.WidgetSize
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocaleCompatibilityTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test fun readsAndExportsVersionOneConfigurationInEnglish() = runBlocking {
        val repo = LauncherPreferencesRepository(localized(Locale.ENGLISH))
        repo.preferencesFlow.first()
        val legacy = mapOf(
            "wallpaper_preset" to "dusk",
            "enabled_thematic_pages" to "news|media",
            "app_categories" to "app.finance=FINANCE",
            "island_modes" to "app.finance:COMPACT",
            "home_widgets" to "home_clock~CLOCK_DATE~COMPACT",
            "quick_links" to """{"MEDIA":[{"id":"Foto","t":"Album di casa","s":"Ricordi e album","u":"https://photos.google.com","p":"com.google.android.apps.photos"}]}""",
        )
        val backup = JSONObject().put("isola", 1).put("config", JSONObject(legacy)).toString()
        assertTrue(repo.importConfig(backup))
        val prefs = repo.preferencesFlow.first()
        assertEquals(WallpaperPreset.DUSK, prefs.wallpaperPreset)
        assertEquals(setOf(ThematicPage.NEWS, ThematicPage.MEDIA), prefs.enabledThematicPages)
        assertEquals(AppCategory.FINANCE, prefs.categories["app.finance"])
        assertEquals(IslandMode.COMPACT, prefs.islandModes["app.finance"])
        assertEquals(WidgetKind.CLOCK_DATE, prefs.homeWidgets.single().kind)
        assertEquals(WidgetSize.COMPACT, prefs.homeWidgets.single().size)
        val quickLink = prefs.quickLinks.getValue("MEDIA").single()
        assertEquals("Foto", quickLink.id)
        assertEquals("Album di casa", quickLink.title)
        val exported = JSONObject(checkNotNull(repo.exportConfig())).getJSONObject("config")
        for ((key, value) in legacy) {
            if (key == "quick_links") {
                val expected = JSONObject(value).getJSONArray("MEDIA").getJSONObject(0)
                val actual = JSONObject(exported.getString(key)).getJSONArray("MEDIA").getJSONObject(0)
                expected.keys().forEach { assertEquals(it, expected.getString(it), actual.getString(it)) }
            } else {
                assertEquals(key, value, exported.getString(key))
            }
        }
    }

    @Test fun localizesLegacyHistoryAndLeavesItsValuesIntact() {
        val raw = """[{"t":123,"l":"Ordine delle pagine","v":{"page_order":"NEWS|HOME"}}]"""
        val entry = LayoutHistory.decode(raw).single()
        assertEquals("Page order", entry.displayLabel(localized(Locale.ENGLISH)))
        assertEquals("Ordine delle pagine", entry.displayLabel(localized(Locale.ITALIAN)))
        assertEquals("NEWS|HOME", entry.values["page_order"])
        assertEquals(entry, LayoutHistory.decode(LayoutHistory.encode(listOf(entry))).single())
    }

    private fun localized(locale: Locale): Context =
        context.createConfigurationContext(Configuration(context.resources.configuration).apply { setLocale(locale) })
}
