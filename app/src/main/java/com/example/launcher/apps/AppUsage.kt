package com.example.launcher.apps

import android.content.Context
import android.util.AtomicFile
import com.example.launcher.AppEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileNotFoundException
import java.util.Calendar
import kotlin.math.pow

private const val WEEK = 7 * 24 * 60 * 60 * 1000L

// Quattro fasce di sei ore. Tutti i pesi hanno lo stesso istante di riferimento.
internal data class UsageStats(
    val count: Long = 0,
    val last: Long = 0,
    val weights: List<Double> = List(4) { 0.0 },
) {
    private fun decay(now: Long) = 0.5.pow((now - last).coerceAtLeast(0) / WEEK.toDouble())

    fun record(now: Long, hour: Int): UsageStats {
        val factor = decay(now)
        return UsageStats(count + 1, now, weights.mapIndexed { slot, weight ->
            weight * factor + if (slot == hour / 6) 1.0 else 0.0
        })
    }

    fun score(now: Long, hour: Int): Double =
        (weights.sum() + 0.5 * weights[hour / 6]) * decay(now)
}

internal fun rankUsage(stats: Map<String, UsageStats>, now: Long, hour: Int): List<String> =
    stats.map { (key, value) -> key to value.score(now, hour) }
        .sortedWith(compareByDescending<Pair<String, Double>> { it.second }.thenBy { it.first })
        .map { it.first }

private fun hourAt(now: Long) = Calendar.getInstance().apply { timeInMillis = now }
    .get(Calendar.HOUR_OF_DAY)

internal fun selectSuggestions(
    apps: List<AppEntry>, ranking: List<String>, limit: Int, exclude: Set<String>,
): List<AppEntry> {
    val available = apps.associateBy { it.uniqueKey }
    return ranking.asSequence().filterNot { it in exclude }.mapNotNull(available::get)
        .take(limit.coerceAtLeast(0)).toList()
}

class AppUsage(context: Context) {
    private val store = synchronized(stores) {
        stores.getOrPut(context.applicationContext) { UsageStore(context.applicationContext) }
    }
    val ranking: StateFlow<List<String>> = store.ranking.asStateFlow()
    val error: StateFlow<Exception?> = store.error.asStateFlow()

    fun record(key: String) = store.record(key)

    fun suggestions(
        apps: List<AppEntry>,
        now: Long = System.currentTimeMillis(),
        limit: Int = 4,
        exclude: Set<String> = emptySet(),
    ): List<AppEntry> = selectSuggestions(apps, rankUsage(store.stats, now, hourAt(now)), limit, exclude)

    private companion object {
        val stores = mutableMapOf<Context, UsageStore>()
    }
}

// Un solo scrittore per applicazione. Lettura iniziale, avvii e salvataggi sono serializzati.
private class UsageStore(context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private val file by lazy { AtomicFile(File(context.filesDir, "app-usage.json")) }
    private var pending: Job? = null
    val error = MutableStateFlow<Exception?>(null)
    val ranking = MutableStateFlow<List<String>>(emptyList())
    @Volatile var stats = emptyMap<String, UsageStats>()
        private set

    init {
        scope.launch {
            try {
                val json = JSONObject(file.readFully().decodeToString())
                stats = json.keys().asSequence().associateWith { key ->
                    val item = json.getJSONObject(key)
                    val weights = item.getJSONArray("weights")
                    UsageStats(item.getLong("count"), item.getLong("last"),
                        List(4) { weights.getDouble(it) })
                }
                val now = System.currentTimeMillis()
                ranking.value = rankUsage(stats, now, hourAt(now))
            } catch (_: FileNotFoundException) {
                // Primo avvio.
            } catch (e: Exception) {
                error.value = e
            }
        }
    }

    fun record(key: String) {
        require(key.isNotBlank())
        val now = System.currentTimeMillis()
        scope.launch {
            val hour = hourAt(now)
            stats = stats + (key to (stats[key] ?: UsageStats()).record(now, hour))
            ranking.value = rankUsage(stats, now, hour)
            pending?.cancel()
            pending = scope.launch {
                delay(500)
                try {
                    save()
                    error.value = null
                } catch (e: Exception) {
                    error.value = e
                }
            }
        }
    }

    private fun save() {
        val json = JSONObject()
        stats.forEach { (key, value) ->
            json.put(key, JSONObject().put("count", value.count).put("last", value.last)
                .put("weights", JSONArray(value.weights)))
        }
        val stream = file.startWrite()
        try {
            stream.write(json.toString().encodeToByteArray())
            file.finishWrite(stream)
        } catch (e: Exception) {
            file.failWrite(stream)
            throw e
        }
    }
}
