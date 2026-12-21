package com.example.apps

import com.example.launcher.LauncherPrefs
import com.example.launcher.apps.HomeFolder
import com.example.launcher.apps.HomeGrid
import com.example.launcher.apps.decodeFolders
import com.example.launcher.apps.encodeFolders
import com.example.launcher.apps.refreshedHome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HomeFoldersTest {
    private val start = HomeGrid(listOf("a", "b", "c", "d"), emptyList())
    private val grid = start.merge("a", "c", "Social")

    @Test fun unireDueAppPoiUnaTerza() {
        assertEquals(HomeGrid(listOf("b", "folder:1", "d"), listOf(HomeFolder("folder:1", "Social", listOf("c", "a")))), grid)
        val three = grid.merge("d", "folder:1", "x")
        assertEquals(listOf("b", "folder:1"), three.home)
        assertEquals(listOf("c", "a", "d"), three.folders.single().apps)
        assertEquals("folder:2", three.copy(home = three.home + listOf("e", "f")).merge("e", "f", "y").folders.last().id)
    }

    @Test fun unioniSenzaSensoNonCambianoNulla() {
        assertEquals(grid, grid.merge("folder:1", "b", "x"))
        assertEquals(grid, grid.merge("b", "b", "x"))
        assertEquals(grid, grid.merge("z", "b", "x"))
        assertEquals(grid, grid.merge("b", "folder:9", "x"))
    }

    @Test fun togliereEScioglierePerNonPerdereApp() {
        assertEquals(HomeGrid(listOf("b", "c", "a", "d"), emptyList()), grid.takeOut("a", toHome = true))
        assertEquals(HomeGrid(listOf("b", "c", "d"), emptyList()), grid.takeOut("a", toHome = false))
        val three = grid.merge("d", "folder:1", "x")
        assertEquals(listOf("b", "folder:1", "a"), three.takeOut("a", toHome = true).home)
        assertEquals(HomeGrid(listOf("b", "c", "a", "d"), emptyList()), three.dissolve("folder:1"))
        assertEquals("Amici", grid.rename("folder:1", " Amici ").folders.single().title)
        assertEquals(grid, grid.rename("folder:1", "  "))
    }

    @Test fun homePienaNonEspelleLeCartelle() {
        assertEquals(listOf("folder:1", "d", "z"), HomeGrid(listOf("folder:1", "b", "d"), grid.folders).add("z", 3).home)
    }

    @Test fun laClassificaRispettaLeCartelle() {
        val prefs = LauncherPrefs(homeApps = grid.home, homeFolders = grid.folders, homePinned = setOf("a"), gridColumns = 4)
        val ranking = ('a'..'z').map { it.toString() }
        for (scratch in listOf(false, true)) {
            val home = refreshedHome(prefs, ranking, ranking.toSet(), scratch, grid.home)!!
            assertEquals(12, home.size)
            assertTrue("folder:1" in home && "a" !in home && "c" !in home)
        }
        assertEquals(1, refreshedHome(prefs, ranking, ranking.toSet(), false, null)!!.indexOf("folder:1"))
        assertTrue("folder:1" !in refreshedHome(prefs, ranking, setOf("b", "d"), false, null)!!)
    }

    @Test fun salvataggioERovine() {
        assertEquals(grid.folders, decodeFolders(encodeFolders(grid.folders)))
        assertTrue(decodeFolders(null).isEmpty() && decodeFolders("[1,{}]").isEmpty() && decodeFolders("{").isEmpty())
        val twice = grid.folders + HomeFolder("folder:2", "B", listOf("a", "e"))
        assertEquals(listOf("e"), decodeFolders(encodeFolders(twice))[1].apps)
    }
}
