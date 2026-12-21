package com.example

import com.example.launcher.neighbour
import com.example.launcher.BATTERY_ID
import com.example.launcher.IslandActivity
import com.example.launcher.IslandType
import com.example.launcher.LiveNotification
import com.example.launcher.LiveNotification.Kind
import com.example.launcher.MUSIC_ID
import com.example.launcher.buildIslandActivities
import com.example.launcher.live.NowPlaying
import com.example.launcher.returnsWhenUpdated
import com.example.launcher.stillDismissed
import org.junit.Assert.assertEquals
import org.junit.Test

class IslandFeedTest {
    private fun note(kind: Kind, key: String = kind.name) =
        LiveNotification(key, "pkg", "App", "Titolo", "Testo", 100, kind)

    private fun music(playing: Boolean = true, title: String = "Brano") =
        NowPlaying("player", "Player", title, "Artista", null, playing, 0, 0, 1f, 1000, true, true, true)

    private val battery = IslandActivity(BATTERY_ID, IslandType.BATTERY, "Batteria", "")

    private fun build(
        items: List<LiveNotification> = emptyList(),
        fresh: Set<String> = emptySet(),
        playing: NowPlaying? = null,
        battery: IslandActivity? = null,
        dismissed: Set<String> = emptySet(),
        promoted: String? = null,
    ) = buildIslandActivities(items, fresh, playing, battery, dismissed, promoted).map { it.id }

    @Test fun messaggiEAvvisiSoloSeAppenaArrivati() {
        val items = listOf(note(Kind.MESSAGE), note(Kind.ALERT))
        assertEquals(emptyList<String>(), build(items))
        assertEquals(listOf("MESSAGE"), build(items, fresh = setOf("MESSAGE")))
        assertEquals(listOf("MESSAGE", "ALERT"), build(items, fresh = setOf("MESSAGE", "ALERT")))
    }

    @Test fun chiamateTimerENavigazioneSempre() {
        val kinds = listOf(Kind.CALL_INCOMING, Kind.CALL_ONGOING, Kind.TIMER, Kind.NAVIGATION, Kind.PROGRESS)
        assertEquals(kinds.map { it.name }, build(kinds.map { note(it) }))
    }

    @Test fun ordineDiPriorita() {
        val first = listOf(Kind.NAVIGATION, Kind.TIMER, Kind.MESSAGE, Kind.CALL_ONGOING, Kind.CALL_INCOMING)
        assertEquals(
            listOf("CALL_INCOMING", "CALL_ONGOING", "MESSAGE", "TIMER", "NAVIGATION"),
            build(first.map { note(it) }, fresh = setOf("MESSAGE")),
        )
        assertEquals(
            listOf(MUSIC_ID, "PROGRESS", BATTERY_ID, "ALERT"),
            build(
                listOf(note(Kind.ALERT), note(Kind.PROGRESS)), fresh = setOf("ALERT"),
                playing = music(), battery = battery,
            ),
        )
    }

    @Test fun chiamataInArrivoPrimaDellAttivitaPromossa() {
        val items = listOf(note(Kind.TIMER), note(Kind.CALL_INCOMING))
        assertEquals(listOf("CALL_INCOMING", "TIMER"), build(items, promoted = "TIMER"))
    }

    @Test fun scorrendoSiVedonoTutte() {
        val items = listOf(note(Kind.TIMER), note(Kind.NAVIGATION), note(Kind.PROGRESS))
        var shown = buildIslandActivities(items, emptySet(), null, null, emptySet(), null)
        val seen = mutableSetOf(shown.first().id)
        repeat(2) {
            shown = buildIslandActivities(items, emptySet(), null, null, emptySet(), neighbour(shown, forward = true))
            seen += shown.first().id
        }
        assertEquals(setOf("TIMER", "NAVIGATION", "PROGRESS"), seen)
        assertEquals(null, neighbour(shown.take(1), forward = true))
    }

    @Test fun nascosteSoloFincheEsistono() {
        val hidden = setOf("TIMER", "PROGRESS", MUSIC_ID)
        assertEquals(setOf("TIMER", MUSIC_ID), stillDismissed(hidden, listOf(note(Kind.TIMER))))
        assertEquals(setOf(Kind.PROGRESS, Kind.NAVIGATION, Kind.TIMER), Kind.entries.filterNot { it.returnsWhenUpdated }.toSet())
    }

    @Test fun musicaInPausaPerUltima() {
        assertEquals(
            listOf("PROGRESS", BATTERY_ID, "ALERT", MUSIC_ID),
            build(
                listOf(note(Kind.ALERT), note(Kind.PROGRESS)), fresh = setOf("ALERT"),
                playing = music(playing = false), battery = battery,
            ),
        )
    }

    @Test fun promossaPerPrima() {
        val items = listOf(note(Kind.CALL_ONGOING), note(Kind.TIMER))
        assertEquals(listOf("TIMER", "CALL_ONGOING"), build(items, promoted = "TIMER"))
        assertEquals(
            listOf(MUSIC_ID, "CALL_ONGOING", "TIMER"),
            build(items, playing = music(playing = false), promoted = MUSIC_ID),
        )
    }

    @Test fun dismissedEscluse() {
        val result = build(
            listOf(note(Kind.TIMER), note(Kind.NAVIGATION)), playing = music(), battery = battery,
            dismissed = setOf("TIMER", MUSIC_ID, BATTERY_ID), promoted = "TIMER",
        )
        assertEquals(listOf("NAVIGATION"), result)
    }

    @Test fun massimoCinque() {
        val items = (1..8).map { note(Kind.TIMER, "t$it") } + note(Kind.CALL_INCOMING)
        assertEquals(listOf("CALL_INCOMING", "t1", "t2", "t3", "t4"), build(items, playing = music()))
    }

    @Test fun messaggiRecentiNonEspellonoChiamateETimer() {
        val messages = (1..12).map { note(Kind.MESSAGE, "m$it") }
        val items = messages + note(Kind.CALL_ONGOING) + note(Kind.TIMER)
        assertEquals(
            listOf("CALL_ONGOING", "m1", "m2", "m3", "TIMER"),
            build(items, fresh = messages.mapTo(mutableSetOf()) { it.key }),
        )
        assertEquals(listOf("CALL_ONGOING", "TIMER"), build(items))
    }

    @Test fun musicaSenzaTitoloAssente() {
        assertEquals(emptyList<String>(), build(playing = music(title = "")))
        assertEquals(emptyList<String>(), build(playing = music(title = "   ")))
    }
}
