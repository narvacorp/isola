package com.example.launcher.live

import androidx.compose.runtime.Immutable
import kotlin.math.abs

enum class Sky { RAIN, SNOW, HORIZON }

/** Cio che la Island racconta quando non ha nulla in primo piano. Sempre dati veri, mai animazioni continue. */
@Immutable
data class IslandMood(
    val lively: Boolean = false,
    val quiet: Boolean = false,
    val focusEndsAt: Long? = null,
    /** 0..1 durante la ricarica, altrimenti null. */
    val charge: Float? = null,
    val nextAlarmAt: Long? = null,
    val sky: Sky? = null,
)

private const val HOUR = 3_600_000L

/** Pioggia e neve adesso, oppure alba e tramonto entro tre quarti d'ora. Meteo vecchio: silenzio. */
internal fun skyFor(weather: Weather?, now: Long): Sky? {
    if (weather == null || now - weather.fetchedAt > 3 * HOUR) return null
    return when (weather.code) {
        in 51..67, in 80..82, in 95..99 -> Sky.RAIN
        in 71..77, 85, 86 -> Sky.SNOW
        else -> Sky.HORIZON.takeIf {
            weather.hourly.zipWithNext().any { (a, b) -> a.isDay != b.isDay && abs(b.epochMs - now) < HOUR * 3 / 4 }
        }
    }
}

/** La sveglia interessa solo se suona entro mezza giornata. */
internal fun alarmSoon(at: Long?, now: Long): Long? = at?.takeIf { it - now in 0..12 * HOUR }

/** Acqua e postura: di giorno, al massimo ogni due ore. */
internal fun careDue(last: Long, now: Long, hour: Int): Boolean = hour in 9..19 && now - last >= 2 * HOUR
