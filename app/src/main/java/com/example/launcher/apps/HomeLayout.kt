package com.example.launcher.apps

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import com.example.launcher.AppEntry
import com.example.launcher.LauncherPrefs

const val HOME_ROWS = 3
const val DOCK_SLOTS = 5
private const val SLACK = 3

/**
 * Aggiorna le app della home senza rimescolarle: chi resta conserva il posto, i nuovi ingressi riempiono i vuoti.
 * Un'app gia presente esce solo se scende chiaramente sotto soglia, cosi la home non cambia per un'apertura in piu.
 */
fun refreshHome(
    current: List<String>,
    ranking: List<String>,
    available: Set<String>,
    dock: Set<String>,
    pinned: Set<String>,
    hidden: Set<String>,
    capacity: Int,
): List<String> {
    val eligible = ranking.distinct().filter { it in available && it !in dock && it !in hidden && it !in pinned }
    val keptPins = pinned.filter { it in available && it !in dock }.take(capacity)
    val free = capacity - keptPins.size
    // Le piu usate entrano sempre; la tolleranza riguarda soltanto gli ultimi posti.
    val certain = eligible.take((free - SLACK).coerceAtLeast(0))
    val safe = eligible.take(free + SLACK).toSet()
    val stay = current.distinct().filter { it in safe }.sortedBy(eligible::indexOf)
    val chosen = (certain + stay + eligible).distinct().take(free).toSet() + keptPins
    val incoming = ArrayDeque((keptPins + eligible).filter { it in chosen && it !in current })
    val placed = current.distinct().take(capacity).mapNotNull { key ->
        if (key in chosen) key else incoming.removeFirstOrNull()
    }
    return (placed + current.filter { it in chosen } + incoming).distinct().take(capacity)
}

internal fun refreshedHome(
    prefs: LauncherPrefs,
    ranking: List<String>,
    available: Set<String>,
    fromScratch: Boolean,
    previousHome: List<String>?,
): List<String>? {
    if (!prefs.homeAuto) return prefs.homeApps
    // Una cartella tiene il suo posto; le app che contiene non occupano altre caselle.
    val folders = prefs.homeFolders.filter { folder -> folder.apps.any { it in available } }.map { it.id }
    val inFolders = prefs.homeFolders.flatMap { it.apps }
    val reset = fromScratch && prefs.homeApps == previousHome
    return refreshHome(
        current = if (reset) emptyList() else prefs.homeApps.orEmpty(),
        ranking = ranking,
        available = available + folders,
        dock = prefs.dockPackages.orEmpty().toSet() + inFolders,
        pinned = folders.toSet() + prefs.homePinned,
        hidden = prefs.homeHidden,
        capacity = HOME_ROWS * prefs.gridColumns,
    )
}

internal fun assignDockKey(current: List<String>, slotIndex: Int, key: String): List<String> {
    val list = current.toMutableList()
    val from = list.indexOf(key)
    if (slotIndex in list.indices) {
        if (from >= 0) list[from] = list[slotIndex]
        list[slotIndex] = key
    } else if (from >= 0) {
        list.add(list.removeAt(from))
    } else {
        list.add(key)
    }
    return list.take(DOCK_SLOTS)
}

/** Le app piu usate davanti; le altre restano in ordine alfabetico. */
fun List<AppEntry>.byUsage(ranking: List<String>): List<AppEntry> {
    val rank = ranking.withIndex().associate { it.value to it.index }
    return sortedBy { rank[it.uniqueKey] ?: Int.MAX_VALUE }
}

/** Uso reale del telefono negli ultimi 30 giorni. Richiede l'Accesso ai dati di utilizzo. */
class PhoneUsage(private val context: Context) {
    fun isGranted(): Boolean = runCatching {
        val ops = context.getSystemService(AppOpsManager::class.java)
        @Suppress("DEPRECATION")
        val mode = if (Build.VERSION.SDK_INT >= 29) {
            ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        mode == AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)

    /** Chiavi delle app dalla piu usata. Bloccante: chiamare fuori dal main thread. */
    fun ranking(apps: List<AppEntry>, now: Long = System.currentTimeMillis()): List<String> {
        if (!isGranted()) return emptyList()
        val stats = runCatching {
            context.getSystemService(UsageStatsManager::class.java)
                .queryAndAggregateUsageStats(now - 30L * 24 * 60 * 60 * 1000, now)
        }.getOrNull().orEmpty()
        return apps.filter { !it.isWorkProfile }.distinctBy { it.packageName }
            .mapNotNull { app ->
                val time = stats[app.packageName]?.totalTimeInForeground ?: 0L
                if (time >= 60_000L) app.uniqueKey to time else null
            }
            .sortedByDescending { it.second }
            .map { it.first }
    }
}
