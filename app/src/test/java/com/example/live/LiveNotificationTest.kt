package com.example.live

import android.app.Notification
import com.example.launcher.LiveNotification
import com.example.launcher.LiveNotification.Kind
import com.example.launcher.NotificationFacts
import com.example.launcher.classify
import com.example.launcher.isVisible
import com.example.launcher.mergeNotification
import com.example.launcher.recentNotifications
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveNotificationTest {
    private val message = NotificationFacts(Notification.CATEGORY_MESSAGE)
    private val item = LiveNotification("k", "chat", "Chat", "Titolo", "Testo", 100, Kind.MESSAGE)

    @Test fun chiamateConESenzaAzioni() {
        val call = NotificationFacts(Notification.CATEGORY_CALL, ongoing = true)
        assertEquals(Kind.CALL_INCOMING, classify(call.copy(canAnswer = true)))
        assertEquals(Kind.CALL_INCOMING, classify(call.copy(fullScreen = true)))
        assertEquals(Kind.CALL_ONGOING, classify(call.copy(chronometer = true)))
        assertEquals(Kind.CALL_ONGOING, classify(call.copy(canHangUp = true)))
        val style = NotificationFacts(null, template = "android.app.Notification\$CallStyle")
        assertEquals(Kind.CALL_INCOMING, classify(style.copy(callType = 1, ongoing = true)))
        assertEquals(Kind.CALL_ONGOING, classify(style.copy(callType = 2)))
    }

    @Test fun filtriECategorie() {
        assertNull(classify(message.copy(own = true)))
        assertNull(classify(message.copy(summary = true)))
        assertNull(classify(message.copy(media = true)))
        assertNull(classify(message.copy(template = "android.app.Notification\$DecoratedMediaCustomViewStyle")))
        assertNull(classify(message.copy(template = "android.app.Notification\$MediaStyle")))
        assertNull(classify(NotificationFacts(Notification.CATEGORY_SERVICE, ongoing = true)))
        assertEquals(Kind.MESSAGE, classify(message))
        assertEquals(Kind.ALERT, classify(NotificationFacts(null)))
        assertEquals(Kind.PROGRESS, classify(NotificationFacts(null, progress = true)))
        assertEquals(Kind.PROGRESS, classify(NotificationFacts(Notification.CATEGORY_PROGRESS, chronometer = true)))
        assertEquals(Kind.NAVIGATION, classify(NotificationFacts(Notification.CATEGORY_NAVIGATION, progress = true)))
        assertEquals(Kind.TIMER, classify(NotificationFacts(null, chronometer = true)))
        assertEquals(Kind.TIMER, classify(NotificationFacts(null, ongoing = true, promoted = true, timeMetric = true)))
        assertEquals(Kind.PROGRESS, classify(NotificationFacts(null, ongoing = true, promoted = true)))
        assertEquals(Kind.PROGRESS, classify(NotificationFacts(Notification.CATEGORY_SERVICE, ongoing = true, promoted = true)))
    }

    @Test fun segreteSempreEscluseAncheQuandoInCorso() {
        for (kind in Kind.entries) {
            assertFalse(isVisible(kind, secret = true, quiet = false))
            assertTrue(isVisible(kind, secret = false, quiet = false))
            assertEquals(kind !in listOf(Kind.ALERT, Kind.MESSAGE), isVisible(kind, secret = false, quiet = true))
        }
    }

    @Test fun seminaEUnionePerChiave() {
        assertFalse(mergeNotification(null, item, seed = true).isNew)
        val posted = mergeNotification(null, item, seed = false)
        assertTrue(posted.isNew)
        val update = item.copy(postTime = 200, progress = 0.9f)
        assertEquals(update, mergeNotification(posted, update, seed = false))
        assertTrue(mergeNotification(posted, update.copy(text = "Altro"), seed = false).isNew)
        assertTrue(mergeNotification(posted, update.copy(title = "Altro"), seed = false).isNew)
        assertTrue(mergeNotification(posted, update.copy(key = "k2"), seed = false).isNew)
    }

    @Test fun soloLeDodiciPiuRecentiSenzaPerdereLeAltre() {
        val all = (1L..14L).map { item.copy(key = it.toString(), postTime = it) }
        assertEquals((14L downTo 3L).toList(), recentNotifications(all).map { it.postTime })
        assertEquals(2L, recentNotifications(all.dropLast(1)).last().postTime)
    }

    @Test fun attivitaPersistentiFuoriDalLimiteDegliAvvisi() {
        val ordinary = (1L..14L).map { item.copy(key = it.toString(), postTime = it) }
        val persistent = listOf(
            item.copy(key = "call", postTime = 0, kind = Kind.CALL_ONGOING),
            item.copy(key = "timer", postTime = 0, kind = Kind.TIMER),
        )
        val result = recentNotifications(ordinary + persistent)
        assertEquals(persistent + ordinary.takeLast(12).reversed(), result)
    }
}
