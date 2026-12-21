package com.example

import com.example.launcher.coverScale
import org.junit.Assert.assertEquals
import org.junit.Test

class WallpaperScaleTest {
    @Test fun copreLoSchermoSenzaIngrandire() {
        assertEquals(0.5f, coverScale(2440, 5424, 1220, 2712), 0.001f)
        assertEquals(2712f / 3000f, coverScale(4000, 3000, 1220, 2712), 0.001f)
        assertEquals(1f, coverScale(800, 600, 1220, 2712), 0.001f)
    }
}
