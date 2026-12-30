package com.example.apps

import com.example.launcher.AppCategory
import com.example.launcher.apps.AppCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppCatalogTest {
    @Test fun ourAppsHaveAPlaceEvenTheFutureOnes() {
        assertEquals(AppCategory.MEDIA, AppCatalog.curated("org.narvacorp.narvaltuner"))
        assertEquals(AppCategory.TOOLS, AppCatalog.curated("org.narvacorp.qualcosa"))
        assertEquals(AppCategory.HEALTH, AppCatalog.curated("com.aistudio.nightguardsleep.nvqtxk"))
    }

    @Test fun aSimilarNameIsNotOurs() = assertNull(AppCatalog.curated("org.narvacorpus.app"))
}
