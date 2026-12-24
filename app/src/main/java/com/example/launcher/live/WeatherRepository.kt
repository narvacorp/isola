package com.example.launcher.live

import com.example.R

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
        val language = if (app.resources.configuration.locales[0].language == "it") "it" else "en"
        parseCities(get("https://geocoding-api.open-meteo.com/v1/search?name=$name&language=$language&count=8"))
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

        @androidx.annotation.StringRes
        fun descriptionRes(code: Int): Int = when (code) {
            0 -> R.string.clear
            1 -> R.string.mostly_clear
            2 -> R.string.partly_cloudy
            3 -> R.string.overcast
            45 -> R.string.fog
            48 -> R.string.freezing_fog
            51 -> R.string.light_drizzle
            53 -> R.string.moderate_drizzle
            55 -> R.string.heavy_drizzle
            56, 57 -> R.string.freezing_drizzle
            61 -> R.string.light_rain
            63 -> R.string.moderate_rain
            65 -> R.string.heavy_rain
            66, 67 -> R.string.freezing_rain
            71 -> R.string.light_snow
            73 -> R.string.moderate_snow
            75 -> R.string.heavy_snow
            77 -> R.string.snow_grains
            80 -> R.string.light_showers
            81 -> R.string.moderate_showers
            82 -> R.string.heavy_showers
            85, 86 -> R.string.snow_showers
            95 -> R.string.thunderstorm
            96, 99 -> R.string.thunderstorm_with_hail
            else -> R.string.conditions_unavailable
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
