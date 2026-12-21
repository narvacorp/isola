package com.example.apps

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.launcher.LauncherPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AutomaticHomeRefreshTest {
    @Test fun salvaUsandoLePreferenzeModificateDopoLaClassifica() = runBlocking {
        withTimeout(10_000L) {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val repo = LauncherPreferencesRepository(context)
            repo.preferencesFlow.first()
            val ranking = ('a'..'z').map { it.toString() }
            val previous = ranking.take(12)
            val reordered = previous.reversed()
            assertTrue(repo.setHomeApps(previous))
            assertTrue(repo.setHomeAuto(true))

            assertTrue(repo.setHomeApps(reordered))
            assertTrue(repo.refreshHomeApps(ranking, ranking.toSet(), true, previous))
            assertEquals(reordered, repo.preferencesFlow.first().homeApps)

            assertTrue(repo.setHomeAuto(false))
            assertTrue(repo.refreshHomeApps(ranking.reversed(), ranking.toSet(), false, reordered))
            assertEquals(reordered, repo.preferencesFlow.first().homeApps)
        }
    }
}
