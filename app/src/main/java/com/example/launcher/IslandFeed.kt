package com.example.launcher

import com.example.launcher.LiveNotification.Kind
import com.example.launcher.live.NowPlaying
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.SolarAmber

internal const val MUSIC_ID = "music"
internal const val BATTERY_ID = "battery"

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
    return (live + listOfNotNull(battery, music))
        .filterNot { it.id in dismissed }
        .sortedWith(compareBy({ it.id != promoted }, { if (it.type == IslandType.MUSIC && !it.isPlaying) 99 else it.type.ordinal }))
        .take(5)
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

/** Prima home: poche app riconoscibili, al massimo tre righe. Il resto lo sceglie l'utente. */
internal fun defaultHomeApps(apps: List<AppEntry>, exclude: Set<String>): List<String> {
    val wanted = listOf(
        "com.whatsapp", "com.google.android.apps.maps", "com.google.android.calendar", "com.google.android.gm",
        "com.google.android.apps.photos", "com.google.android.youtube", "com.spotify.music",
        "org.telegram.messenger", "com.google.android.apps.docs", "com.google.android.deskclock",
        "com.android.vending", "com.android.settings",
    )
    return wanted.mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg && !it.isWorkProfile }?.uniqueKey }
        .filterNot { it in exclude }
        .take(8)
}
