package com.example.live

import com.example.launcher.live.City
import com.example.launcher.live.WeatherRepository
import com.example.launcher.live.parseCities
import com.example.launcher.live.parseWeather
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WeatherRepositoryTest {
    private val rome = City("Roma", "Lazio", 41.89, 12.51)
    private val fetchedAt = 1_735_687_800_000L // 00:30 a Roma
    private val forecast = """
        {
          "latitude":41.9, "longitude":12.5, "timezone":"Europe/Rome", "utc_offset_seconds":3600,
          "current":{"time":1735687800,"interval":900,"temperature_2m":7.3,
            "apparent_temperature":5.1,"weather_code":2,"is_day":0,"wind_speed_10m":11.8},
          "hourly":{
            "time":[1735686000,1735689600,1735693200,1735696800,1735700400,1735704000,1735707600,1735711200,1735714800,1735718400,1735722000,1735725600,1735729200,
                    1735732800,1735736400,1735740000,1735743600,1735747200,1735750800,1735754400,1735758000,1735761600,1735765200,1735768800,1735772400,1735776000],
            "temperature_2m":[7.5,7.1,6.8,6.4,6.1,5.9,5.8,6.1,7,8,9,10,11,12,12,11,10,9,9,8,8,7,7,7,6,6],
            "weather_code":[2,3,3,3,3,3,2,2,2,2,1,1,1,1,1,1,1,1,1,1,1,1,1,1,45,45],
            "is_day":[0,0,0,0,0,0,0,0,1,1,1,1,1,1,1,1,1,0,0,0,0,0,0,0,0,0]
          },
          "daily":{
            "time":[1735686000,1735772400,1735858800,1735945200,1736031600,1736118000,1736204400],
            "temperature_2m_min":[5.8,4,4,4.2,3,5,6],
            "temperature_2m_max":[12,11,11,12,12,12,13],
            "weather_code":[3,45,2,61,63,80,2]
          }
        }
    """.trimIndent()

    @Test fun geocodificaEAssenzaDiRisultati() {
        val json = JSONObject("""{"results":[
            {"name":"Roma","admin1":"Lazio","country":"Italia","latitude":41.89,"longitude":12.51},
            {"name":"Monaco","country":"Monaco","latitude":43.73,"longitude":7.42}
        ]}""")
        assertEquals(listOf(rome, City("Monaco", "Monaco", 43.73, 7.42)), parseCities(json))
        assertTrue(parseCities(JSONObject("""{"generationtime_ms":0.2}""")).isEmpty())
    }

    @Test fun orariUnixSenzaDoppioFusoEPrevisioniAllineate() {
        val weather = parseWeather(JSONObject(forecast), rome, fetchedAt)
        assertEquals(rome, weather.city)
        assertEquals(7.3, weather.temperature, 0.001)
        assertEquals(5.1, weather.feelsLike, 0.001)
        assertEquals(11.8, weather.windKmh, 0.001)
        assertFalse(weather.isDay)
        assertEquals(2, weather.code)
        assertEquals(24, weather.hourly.size)
        assertEquals(1_735_689_600_000L, weather.hourly.first().epochMs)
        assertEquals(7.1, weather.hourly.first().temp, 0.001)
        assertTrue(weather.hourly[7].isDay)
        assertEquals(45, weather.hourly.last().code)
        assertEquals(7, weather.daily.size)
        assertEquals(1_735_686_000_000L, weather.daily.first().epochMs)
        assertEquals(5.8, weather.min, 0.001)
        assertEquals(12.0, weather.max, 0.001)
        assertEquals(13.0, weather.daily.last().max, 0.001)
        assertFalse(WeatherRepository.isStale(weather, fetchedAt + 2_699_999))
        assertTrue(WeatherRepository.isStale(weather, fetchedAt + 2_700_000))
    }

    @Test fun datiIncompletiProduconoErrore() {
        val json = JSONObject(forecast)
        json.getJSONObject("hourly").getJSONArray("temperature_2m").put(3, JSONObject.NULL)
        assertTrue(runCatching { parseWeather(json, rome, fetchedAt) }.isFailure)
    }

    @Test fun descrizioniWmo() {
        assertEquals(com.example.R.string.clear, WeatherRepository.descriptionRes(0))
        assertEquals(com.example.R.string.fog, WeatherRepository.descriptionRes(45))
        assertEquals(com.example.R.string.heavy_rain, WeatherRepository.descriptionRes(65))
        assertEquals(com.example.R.string.moderate_snow, WeatherRepository.descriptionRes(73))
        assertEquals(com.example.R.string.thunderstorm_with_hail, WeatherRepository.descriptionRes(99))
        assertEquals(com.example.R.string.conditions_unavailable, WeatherRepository.descriptionRes(-1))
    }
}
