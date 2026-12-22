package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.launcher.CustomPage
import com.example.launcher.HOME_PAGE
import com.example.launcher.IslandTune
import com.example.launcher.LauncherPreferencesRepository
import com.example.launcher.SystemWidget
import com.example.launcher.WIDGETS_PAGE
import com.example.launcher.activePages
import com.example.launcher.tileOf
import com.example.launcher.tiles
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Sul salvataggio vero: annullare, esportare, importare, cambiare telefono. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LayoutStorageTest {
    @Test fun disposizioneAvantiEIndietro() = runBlocking {
        val repo = LauncherPreferencesRepository(ApplicationProvider.getApplicationContext())
        suspend fun now() = repo.preferencesFlow.first()
        now()

        // Pagina eliminata e ripristinata: il suo widget torna con lei.
        assertTrue(repo.editPages { listOf(CustomPage("p_prova", "Prova")) })
        assertTrue(repo.editSystemWidgets { listOf(SystemWidget(7, 100, "p_prova"), SystemWidget(8, 100)) })
        assertTrue(repo.editPages { emptyList() })
        assertEquals(WIDGETS_PAGE, now().systemWidgets.first { it.id == 7 }.page)
        assertTrue(repo.restoreLayout(repo.layoutHistory().first()))
        assertEquals("p_prova", now().systemWidgets.first { it.id == 7 }.page)
        assertEquals("p_prova", now().customPages.single().id)

        // Il file riporta l'ordine di allora, senza i numeri dei widget di altre app.
        assertTrue(repo.movePage(HOME_PAGE, -1))
        val clock = tileOf(now().homeWidgets.first())
        assertTrue(repo.moveTile(HOME_PAGE, clock, 1))
        val pages = now().activePages()
        val own = now().tiles(HOME_PAGE).filter { it.startsWith("i") }
        val file = checkNotNull(repo.exportConfig())
        assertFalse(file.contains("s8"))
        repo.movePage(HOME_PAGE, 1)
        repo.moveTile(HOME_PAGE, clock, -1)
        repo.setIslandTune(IslandTune(dy = 5))
        assertTrue(repo.importConfig(file))
        assertEquals(pages, now().activePages())
        assertEquals(own, now().tiles(HOME_PAGE).filter { it.startsWith("i") })
        assertEquals("s8" in now().tiles(HOME_PAGE), true)
        assertEquals(5, now().islandTune.dy)

        // Telefono nuovo: restano le scelte, non cio che vale solo sul vecchio.
        assertTrue(repo.forgetOldPhone())
        assertTrue(now().systemWidgets.isEmpty())
        assertEquals(IslandTune(), now().islandTune)
        assertEquals(pages, now().activePages())
    }
}
