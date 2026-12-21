package com.example.launcher.apps

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import com.example.launcher.AppEntry

const val HOME_ROWS = 3
const val DOCK_SLOTS = 5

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
    val safe = eligible.take(free + 3).toSet()
    val stay = current.filter { it in safe }.sortedBy(eligible::indexOf).take(free)
    val chosen = (stay + eligible.filter { it !in stay }).take(free).toSet() + keptPins
    val incoming = ArrayDeque((keptPins + eligible).filter { it in chosen && it !in current })
    val placed = current.take(capacity).mapNotNull { key ->
        if (key in chosen) key else incoming.removeFirstOrNull()
    }
    return (placed + current.filter { it in chosen } + incoming).distinct().take(capacity)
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
