package com.example.launcher.live

import android.content.Context
import android.util.AtomicFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class City(val name: String, val region: String, val latitude: Double, val longitude: Double) {
    init {
        require(name.isNotBlank() && latitude in -90.0..90.0 && longitude in -180.0..180.0) {
            "Località non valida"
        }
    }
}

data class HourForecast(val epochMs: Long, val temp: Double, val code: Int, val isDay: Boolean)
data class DayForecast(val epochMs: Long, val min: Double, val max: Double, val code: Int)

data class Weather(
    val city: City,
    val temperature: Double,
    val feelsLike: Double,
    val code: Int,
    val isDay: Boolean,
    val windKmh: Double,
    val min: Double,
    val max: Double,
    val hourly: List<HourForecast>,
    val daily: List<DayForecast>,
    val fetchedAt: Long,
)

class WeatherRepository(context: Context) {
    private val app = context.applicationContext
    private val cache by lazy { AtomicFile(File(app.filesDir, "isola-weather.json")) }

    suspend fun searchCity(query: String): Result<List<City>> = request {
        require(query.isNotBlank()) { "Inserisci il nome di una città" }
        val name = URLEncoder.encode(query.trim(), "UTF-8")
        parseCities(get("https://geocoding-api.open-meteo.com/v1/search?name=$name&language=it&count=8"))
    }

    suspend fun fetch(city: City): Result<Weather> = request {
        val json = get(
            "https://api.open-meteo.com/v1/forecast?latitude=${city.latitude}&longitude=${city.longitude}" +
                "&current=temperature_2m,apparent_temperature,weather_code,is_day,wind_speed_10m" +
                "&hourly=temperature_2m,weather_code,is_day" +
                "&daily=temperature_2m_min,temperature_2m_max,weather_code" +
                "&forecast_days=7&wind_speed_unit=kmh&timezone=auto&timeformat=unixtime"
        )
        val weather = parseWeather(json, city, System.currentTimeMillis())
        val record = JSONObject()
            .put("name", city.name).put("admin1", city.region)
            .put("latitude", city.latitude).put("longitude", city.longitude)
            .put("fetchedAt", weather.fetchedAt).put("forecast", json)
        synchronized(cacheLock) {
            val stream = cache.startWrite()
            try {
                stream.write(record.toString().toByteArray())
                cache.finishWrite(stream)
            } catch (e: Exception) {
                cache.failWrite(stream)
                throw e
            }
        }
        weather
    }

    /** Lettura locale sincrona, da eseguire su Dispatchers.IO. */
    fun loadCached(): Weather? = runCatching {
        val bytes = synchronized(cacheLock) { cache.readFully() }
        val record = JSONObject(bytes.toString(Charsets.UTF_8))
        parseWeather(record.getJSONObject("forecast"), record.city(), record.getLong("fetchedAt"))
    }.getOrNull()

    private suspend fun <T> request(block: () -> T): Result<T> = withContext(Dispatchers.IO) {
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun get(address: String): JSONObject {
        val connection = URL(address).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("User-Agent", "Isola")
            val status = connection.responseCode
            if (status !in 200..299) throw IOException("Servizio meteo non disponibile (HTTP $status)")
            val json = connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
            if (json.optBoolean("error")) throw IOException("Richiesta meteo non valida")
            json
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        private val cacheLock = Any()

        fun isStale(weather: Weather, now: Long): Boolean =
            now < weather.fetchedAt || now - weather.fetchedAt >= 45 * 60_000L

        fun describe(code: Int): String = when (code) {
            0 -> "Sereno"
            1 -> "Prevalentemente sereno"
            2 -> "Parzialmente nuvoloso"
            3 -> "Coperto"
            45 -> "Nebbia"
            48 -> "Nebbia con brina"
            51 -> "Pioviggine debole"
            53 -> "Pioviggine moderata"
            55 -> "Pioviggine intensa"
            56, 57 -> "Pioviggine gelata"
            61 -> "Pioggia debole"
            63 -> "Pioggia moderata"
            65 -> "Pioggia intensa"
            66, 67 -> "Pioggia gelata"
            71 -> "Neve debole"
            73 -> "Neve moderata"
            75 -> "Neve intensa"
            77 -> "Nevischio"
            80 -> "Rovesci deboli"
            81 -> "Rovesci moderati"
            82 -> "Rovesci violenti"
            85, 86 -> "Rovesci di neve"
            95 -> "Temporale"
            96, 99 -> "Temporale con grandine"
            else -> "Condizioni non disponibili"
        }
    }
}

private fun JSONObject.city() = City(
    getString("name"), optString("admin1").ifBlank { optString("country") },
    getDouble("latitude"), getDouble("longitude"),
)

internal fun parseCities(json: JSONObject): List<City> {
    if (!json.has("results")) return emptyList()
    val results = json.getJSONArray("results")
    return List(minOf(8, results.length())) { results.getJSONObject(it).city() }
}

private fun Double.checked(): Double = also { require(it.isFinite()) { "Misura meteo non valida" } }

private fun Int.daylight(): Boolean {
    require(this == 0 || this == 1) { "Indicatore giorno/notte non valido" }
    return this == 1
}

private fun JSONArray.epochMs(index: Int) = Math.multiplyExact(getLong(index), 1_000L)

internal fun parseWeather(json: JSONObject, city: City, fetchedAt: Long): Weather {
    val current = json.getJSONObject("current")
    val hours = json.getJSONObject("hourly")
    val times = hours.getJSONArray("time")
    val temps = hours.getJSONArray("temperature_2m")
    val codes = hours.getJSONArray("weather_code")
    val daylight = hours.getJSONArray("is_day")
    val first = (0 until times.length()).firstOrNull { times.epochMs(it) >= fetchedAt }
        ?: throw IllegalArgumentException("Previsioni orarie assenti")
    val hourly = List(24) { offset ->
        val i = first + offset
        HourForecast(times.epochMs(i), temps.getDouble(i).checked(), codes.getInt(i), daylight.getInt(i).daylight())
    }
    val days = json.getJSONObject("daily")
    val daily = List(7) { i ->
        DayForecast(
            days.getJSONArray("time").epochMs(i),
            days.getJSONArray("temperature_2m_min").getDouble(i).checked(),
            days.getJSONArray("temperature_2m_max").getDouble(i).checked(),
            days.getJSONArray("weather_code").getInt(i),
        )
    }
    return Weather(
        city = city,
        temperature = current.getDouble("temperature_2m").checked(),
        feelsLike = current.getDouble("apparent_temperature").checked(),
        code = current.getInt("weather_code"),
        isDay = current.getInt("is_day").daylight(),
        windKmh = current.getDouble("wind_speed_10m").checked(),
        min = daily.first().min,
        max = daily.first().max,
        hourly = hourly,
        daily = daily,
        fetchedAt = fetchedAt,
    )
}
