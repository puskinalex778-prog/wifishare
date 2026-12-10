package com.glasswidgets.app.data

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

data class CitySearchResult(
    val name: String,
    val country: String,
    val lat: Double,
    val lon: Double
)

object WeatherService {

    val PRESET_CITIES = listOf(
        CitySearchResult("Москва", "Россия", 55.7558, 37.6173),
        CitySearchResult("Санкт-Петербург", "Россия", 59.9343, 30.3351),
        CitySearchResult("Новосибирск", "Россия", 55.0084, 82.9357),
        CitySearchResult("Екатеринбург", "Россия", 56.8389, 60.6057),
        CitySearchResult("Казань", "Россия", 55.7961, 49.1064),
        CitySearchResult("Краснодар", "Россия", 45.0355, 38.9753),
        CitySearchResult("Минск", "Беларусь", 53.9006, 27.5590),
        CitySearchResult("Алматы", "Казахстан", 43.2389, 76.8897)
    )

    fun searchCity(query: String): List<CitySearchResult> {
        val trimmed = query.trim()
        if (trimmed.length < 2) return emptyList()
        return try {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val url = URL("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=5&language=ru&format=json")
            val json = httpGet(url) ?: return emptyList()
            val root = JSONObject(json)
            val results = root.optJSONArray("results") ?: return emptyList()
            buildList {
                for (i in 0 until results.length()) {
                    val item = results.getJSONObject(i)
                    add(
                        CitySearchResult(
                            name = item.optString("name", trimmed),
                            country = item.optString("country", ""),
                            lat = item.optDouble("latitude", 55.7558),
                            lon = item.optDouble("longitude", 37.6173)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun fetchAndSaveWeather(context: Context): Boolean {
        val current = WidgetPreferences.load(context)
        return try {
            val url = URL(
                "https://api.open-meteo.com/v1/forecast" +
                    "?latitude=${current.weatherLat}&longitude=${current.weatherLon}" +
                    "&current=temperature_2m,apparent_temperature,weather_code,wind_speed_10m" +
                    "&wind_speed_unit=ms"
            )
            val json = httpGet(url) ?: return false
            val root = JSONObject(json)
            val cur = root.getJSONObject("current")
            val temp = cur.optDouble("temperature_2m", 20.0).roundToInt()
            val feels = cur.optDouble("apparent_temperature", temp.toDouble()).roundToInt()
            val wind = cur.optDouble("wind_speed_10m", 2.0)
            val code = cur.optInt("weather_code", 0)

            val updated = current.copy(
                weatherTempC = temp,
                weatherFeelsC = feels,
                weatherWindMs = wind,
                weatherCode = code,
                weatherHasLoaded = true
            )
            WidgetPreferences.save(context, updated)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun describeWeatherCode(code: Int): Pair<String, String> {
        return when (code) {
            0 -> "☀️" to "Ясно"
            1 -> "🌤️" to "Преимущественно ясно"
            2 -> "⛅" to "Переменная облачность"
            3 -> "☁️" to "Пасмурно"
            45, 48 -> "🌫️" to "Туман"
            51, 53, 55, 56, 57 -> "🌦️" to "Морось"
            61, 63, 65, 66, 67 -> "🌧️" to "Дождь"
            71, 73, 75, 77 -> "❄️" to "Снег"
            80, 81, 82 -> "🌦️" to "Ливень"
            85, 86 -> "🌨️" to "Снегопад"
            95, 96, 99 -> "⛈️" to "Гроза"
            else -> "⛅" to "Облачно"
        }
    }

    private fun httpGet(url: URL): String? {
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 7000
            readTimeout = 7000
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else null
        } finally {
            conn.disconnect()
        }
    }
}
