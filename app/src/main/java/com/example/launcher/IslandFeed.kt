package com.example.launcher

import com.example.launcher.LiveNotification.Kind
import com.example.launcher.live.NowPlaying
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.SolarAmber

internal const val MUSIC_ID = "music"
internal const val BATTERY_ID = "battery"

/** Un messaggio nuovo merita di tornare; un avanzamento o una navigazione cambiano testo di continuo e resterebbero tra i piedi. */
internal val Kind.returnsWhenUpdated: Boolean
    get() = this != Kind.PROGRESS && this != Kind.NAVIGATION && this != Kind.TIMER

/** Toglie dalle voci nascoste le notifiche che non esistono piu. */
internal fun stillDismissed(dismissed: Set<String>, items: List<LiveNotification>): Set<String> {
    val alive = items.mapTo(mutableSetOf(MUSIC_ID, BATTERY_ID)) { it.key }
    return dismissed.filterTo(mutableSetOf()) { it in alive }
}

/**
 * Decide cosa merita la Island e in che ordine. Messaggi e avvisi compaiono solo se appena arrivati ([fresh]);
 * chiamate, timer, navigazione e avanzamenti restano finche esistono.
 */
internal fun buildIslandActivities(
    items: List<LiveNotification>,
    fresh: Set<String>,
    playing: NowPlaying?,
    battery: IslandActivity?,
    dismissed: Set<String>,
    promoted: String?,
): List<IslandActivity> {
    val live = items
        .filter { (it.kind != Kind.MESSAGE && it.kind != Kind.ALERT) || it.key in fresh }
        .map(LiveNotification::toIsland)
    val music = playing?.takeIf { it.title.isNotBlank() }?.let {
        IslandActivity(
            id = MUSIC_ID, type = IslandType.MUSIC, title = it.title, subtitle = it.artist,
            badgeText = it.appLabel, accent = IrisViolet, isPlaying = it.isPlaying,
            packageName = it.packageName, icon = it.art,
        )
    }
    val ordered = (live + listOfNotNull(battery, music))
        .filterNot { it.id in dismissed }
        .sortedWith(compareBy({ it.type != IslandType.INCOMING_CALL }, { it.id != promoted }, { if (it.type == IslandType.MUSIC && !it.isPlaying) 99 else it.type.ordinal }))
    val (persistent, others) = ordered.partition {
        it.id == promoted || it.notification?.kind?.let { kind -> kind != Kind.MESSAGE && kind != Kind.ALERT } == true
    }
    val selected = (persistent + others).take(5).mapTo(mutableSetOf()) { it.id }
    return ordered.filter { it.id in selected }
}

private fun LiveNotification.toIsland(): IslandActivity {
    val type = when (kind) {
        Kind.CALL_INCOMING -> IslandType.INCOMING_CALL
        Kind.CALL_ONGOING -> IslandType.ACTIVE_CALL
        Kind.MESSAGE -> IslandType.MESSAGE
        Kind.TIMER -> IslandType.TIMER
        Kind.NAVIGATION -> IslandType.NAVIGATION
        Kind.PROGRESS -> IslandType.PROGRESS
        Kind.ALERT -> IslandType.REAL_NOTIFICATION
    }
    return IslandActivity(
        id = key, type = type, title = title.ifBlank { appLabel }, subtitle = text, badgeText = appLabel,
        accent = when (type) {
            IslandType.INCOMING_CALL, IslandType.ACTIVE_CALL, IslandType.MESSAGE -> EmeraldMint
            IslandType.TIMER -> SolarAmber
            else -> AuroraCyan
        },
        progress = progress, packageName = packageName, icon = icon, notification = this,
        chronometerBase = chronometerBase, countDown = countDown,
    )
}
