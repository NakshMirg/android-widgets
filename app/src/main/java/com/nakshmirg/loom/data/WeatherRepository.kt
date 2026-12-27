package com.nakshmirg.loom.data

import android.content.Context
import com.nakshmirg.loom.core.ConfigStore
import com.nakshmirg.loom.core.WeatherSnapshot
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Lightweight Open-Meteo client using built-in HttpURLConnection and org.json (zero extra deps).
 */
object WeatherRepository {

    data class CityResult(val name: String, val admin: String, val country: String, val lat: Double, val lon: Double) {
        val displayLabel: String
            get() = listOf(name, admin, country).filter { it.isNotBlank() }.joinToString(", ")
    }

    fun searchCities(query: String): List<CityResult> {
        if (query.trim().length < 2) return emptyList()
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val url = URL("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=6&language=en&format=json")
        return runCatching {
            val raw = fetchGet(url)
            val json = JSONObject(raw)
            val arr = json.optJSONArray("results") ?: return emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        CityResult(
                            name = obj.optString("name", ""),
                            admin = obj.optString("admin1", ""),
                            country = obj.optString("country", ""),
                            lat = obj.optDouble("latitude", 0.0),
                            lon = obj.optDouble("longitude", 0.0)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun fetchForecast(
        cityName: String,
        lat: Double,
        lon: Double
    ): Result<WeatherSnapshot> = runCatching {
        val url = URL(
            "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,weather_code" +
                "&daily=temperature_2m_max,temperature_2m_min,sunrise,sunset" +
                "&timezone=auto&forecast_days=1"
        )
        val raw = fetchGet(url)
        val json = JSONObject(raw)
        val current = json.getJSONObject("current")
        val daily = json.getJSONObject("daily")
        val tzId = json.optString("timezone", "UTC")

        val sunriseStr = daily.optJSONArray("sunrise")?.optString(0) ?: ""
        val sunsetStr = daily.optJSONArray("sunset")?.optString(0) ?: ""

        WeatherSnapshot(
            cityName = cityName,
            latitude = lat,
            longitude = lon,
            tempC = current.optDouble("temperature_2m", 0.0),
            highC = daily.optJSONArray("temperature_2m_max")?.optDouble(0) ?: 0.0,
            lowC = daily.optJSONArray("temperature_2m_min")?.optDouble(0) ?: 0.0,
            weatherCode = current.optInt("weather_code", 0),
            sunriseEpochMillis = parseIsoLocal(sunriseStr, tzId),
            sunsetEpochMillis = parseIsoLocal(sunsetStr, tzId),
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    fun refreshIfNeeded(context: Context, force: Boolean = false): WeatherSnapshot? {
        val cached = ConfigStore.getCachedWeather(context)
        val refreshMs = ConfigStore.getWeatherRefreshMinutes(context).coerceAtLeast(15) * 60_000L
        if (!force && cached != null && System.currentTimeMillis() - cached.updatedAtMillis < refreshMs) {
            return cached
        }
        val loc = ConfigStore.getWeatherLocation(context) ?: return cached
        val fresh = fetchForecast(loc.first, loc.second, loc.third).getOrNull() ?: return cached
        ConfigStore.setCachedWeather(context, fresh)
        return fresh
    }

    fun conditionLabel(code: Int): String = when (code) {
        0 -> "Clear"
        1, 2 -> "Partly Cloudy"
        3 -> "Overcast"
        45, 48 -> "Fog"
        51, 53, 55, 56, 57 -> "Drizzle"
        61, 63, 65, 66, 67 -> "Rain"
        71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Showers"
        85, 86 -> "Snow Showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Clear"
    }

    fun formatTemp(tempC: Double, useCelsius: Boolean): String {
        val v = if (useCelsius) tempC else (tempC * 9.0 / 5.0 + 32.0)
        return "${kotlin.math.round(v).toInt()}°"
    }

    private fun parseIsoLocal(iso: String, tzId: String): Long {
        if (iso.isBlank()) return 0L
        return runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US)
            fmt.timeZone = TimeZone.getTimeZone(tzId)
            fmt.parse(iso)?.time ?: 0L
        }.getOrDefault(0L)
    }

    private fun fetchGet(url: URL): String {
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("User-Agent", "LoomWidgets/1.0")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) error("HTTP $code")
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
