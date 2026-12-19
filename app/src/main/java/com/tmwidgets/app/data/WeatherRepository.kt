package com.tmwidgets.app.data

import android.content.Context
import com.tmwidgets.app.model.WeatherCondition
import com.tmwidgets.app.model.WeatherForecastSlot
import com.tmwidgets.app.model.WeatherSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

class WeatherRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val hmFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

    fun getCachedOrPlaceholder(city: String, useFahrenheit: Boolean): WeatherSnapshot {
        val cleanCity = city.trim().ifBlank { "Moscow" }
        val key = cacheKey(cleanCity)
        val raw = prefs.getString(key, null)
        if (raw != null) {
            decode(raw, useFahrenheit)?.let { return it }
        }
        return WeatherSnapshot(
            city = cleanCity,
            tempDisplay = if (useFahrenheit) 30 else -1,
            feelsLikeDisplay = if (useFahrenheit) 25 else -4,
            unitSymbol = if (useFahrenheit) "°F" else "°C",
            windKmh = 9,
            humidityPercent = 82,
            condition = WeatherCondition.PARTLY_CLOUDY,
            updatedAtHm = "--:--",
            forecast = listOf(
                WeatherForecastSlot("09h", if (useFahrenheit) 28 else -2, WeatherCondition.CLOUDY),
                WeatherForecastSlot("15h", if (useFahrenheit) 34 else 1, WeatherCondition.PARTLY_CLOUDY),
                WeatherForecastSlot("21h", if (useFahrenheit) 27 else -3, WeatherCondition.SNOW)
            )
        )
    }

    suspend fun fetchAndCache(city: String, useFahrenheit: Boolean): WeatherSnapshot =
        withContext(Dispatchers.IO) {
            val cleanCity = city.trim().ifBlank { "Moscow" }
            try {
                val (lat, lon, resolvedName) = geocodeCity(cleanCity)
                val forecastUrl =
                    "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                        "&current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m" +
                        "&hourly=temperature_2m,weather_code&forecast_days=1&timezone=auto"
                val json = JSONObject(httpGet(forecastUrl))
                val current = json.getJSONObject("current")
                val tempC = current.getDouble("temperature_2m")
                val feelsC = current.getDouble("apparent_temperature")
                val humidity = current.getInt("relative_humidity_2m")
                val windKmh = current.getDouble("wind_speed_10m").roundToInt()
                val code = current.getInt("weather_code")
                val condition = mapWmoCode(code)

                val hourlyObj = json.optJSONObject("hourly")
                val times = hourlyObj?.optJSONArray("time")
                val temps = hourlyObj?.optJSONArray("temperature_2m")
                val codes = hourlyObj?.optJSONArray("weather_code")

                val rawSlots = mutableListOf<Triple<String, Double, Int>>()
                if (times != null && temps != null && codes != null) {
                    val targetHours = listOf(9, 15, 21)
                    for (th in targetHours) {
                        if (th < temps.length() && th < codes.length()) {
                            rawSlots.add(Triple("%02dh".format(th), temps.getDouble(th), codes.getInt(th)))
                        }
                    }
                }

                val updatedAt = LocalTime.now().format(hmFormatter)
                val cacheObj = JSONObject().apply {
                    put("city", resolvedName)
                    put("tempC", tempC)
                    put("feelsC", feelsC)
                    put("humidity", humidity)
                    put("windKmh", windKmh)
                    put("code", code)
                    put("updatedAt", updatedAt)
                    put("slots", JSONArray().apply {
                        for ((h, tc, c) in rawSlots) {
                            put(JSONObject().apply {
                                put("h", h)
                                put("tC", tc)
                                put("c", c)
                            })
                        }
                    })
                }
                prefs.edit().putString(cacheKey(cleanCity), cacheObj.toString()).apply()

                decode(cacheObj.toString(), useFahrenheit) ?: getCachedOrPlaceholder(cleanCity, useFahrenheit)
            } catch (_: Exception) {
                val cached = prefs.getString(cacheKey(cleanCity), null)?.let { decode(it, useFahrenheit) }
                cached ?: WeatherSnapshot(
                    city = cleanCity,
                    tempDisplay = 0,
                    feelsLikeDisplay = 0,
                    unitSymbol = if (useFahrenheit) "°F" else "°C",
                    windKmh = 0,
                    humidityPercent = 0,
                    condition = WeatherCondition.CLOUDY,
                    updatedAtHm = "--:--",
                    errorMessage = if (AppLanguageStore.isRussian(appContext)) "не удалось загрузить" else "fetch failed"
                )
            }
        }

    private fun geocodeCity(city: String): Triple<Double, Double, String> {
        val encoded = URLEncoder.encode(city, "UTF-8")
        val lang = if (AppLanguageStore.isRussian(appContext)) "ru" else "en"
        val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=$lang&format=json"
        val json = JSONObject(httpGet(url))
        val results = json.optJSONArray("results")
        if (results == null || results.length() == 0) {
            throw IllegalStateException("City not found")
        }
        val first = results.getJSONObject(0)
        return Triple(
            first.getDouble("latitude"),
            first.getDouble("longitude"),
            first.optString("name", city)
        )
    }

    private fun decode(raw: String, useFahrenheit: Boolean): WeatherSnapshot? = runCatching {
        val obj = JSONObject(raw)
        val tempC = obj.getDouble("tempC")
        val feelsC = obj.getDouble("feelsC")
        val slotsArr = obj.optJSONArray("slots") ?: JSONArray()
        val slots = buildList {
            for (i in 0 until slotsArr.length()) {
                val s = slotsArr.getJSONObject(i)
                add(
                    WeatherForecastSlot(
                        hourLabel = s.getString("h"),
                        tempDisplay = convertTemp(s.getDouble("tC"), useFahrenheit),
                        condition = mapWmoCode(s.getInt("c"))
                    )
                )
            }
        }
        WeatherSnapshot(
            city = obj.getString("city"),
            tempDisplay = convertTemp(tempC, useFahrenheit),
            feelsLikeDisplay = convertTemp(feelsC, useFahrenheit),
            unitSymbol = if (useFahrenheit) "°F" else "°C",
            windKmh = obj.getInt("windKmh"),
            humidityPercent = obj.getInt("humidity"),
            condition = mapWmoCode(obj.getInt("code")),
            updatedAtHm = obj.optString("updatedAt", "--:--"),
            forecast = slots
        )
    }.getOrNull()

    private fun convertTemp(celsius: Double, toFahrenheit: Boolean): Int {
        val value = if (toFahrenheit) celsius * 9.0 / 5.0 + 32.0 else celsius
        return value.roundToInt()
    }

    private fun mapWmoCode(code: Int): WeatherCondition = when (code) {
        0 -> WeatherCondition.CLEAR
        1, 2 -> WeatherCondition.PARTLY_CLOUDY
        3 -> WeatherCondition.CLOUDY
        45, 48 -> WeatherCondition.FOG
        in 51..67, in 80..82 -> WeatherCondition.RAIN
        in 71..77, 85, 86 -> WeatherCondition.SNOW
        in 95..99 -> WeatherCondition.STORM
        else -> WeatherCondition.CLOUDY
    }

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 7000
            readTimeout = 7000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "TMWidgets-Android/2.0")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun cacheKey(city: String): String = "weather_${city.lowercase(Locale.ROOT)}"

    companion object {
        private const val PREFS_NAME = "tmwidgets_weather_cache"
    }
}
