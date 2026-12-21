package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.launcher.SafeStart
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SafeStartTest {
    private var time = 1_000_000L
    private val guard = SafeStart(ApplicationProvider.getApplicationContext<Context>()) { time }

    @Test fun dueAvviiFallitiPortanoAllEmergenza() {
        repeat(2) { assertFalse(guard.begin()); time += 2_000 }
        assertTrue(guard.begin())
        guard.stable()
        assertFalse(guard.begin())
    }

    @Test fun avviiRiuscitiOLontaniNonContano() {
        repeat(6) { assertFalse(guard.begin()); guard.stable() }
        repeat(6) { assertFalse(guard.begin()); time += 100_000 }
    }
}
