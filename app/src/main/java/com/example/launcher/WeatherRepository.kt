package com.example.launcher

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class WeatherData(
    val tempCelsius: Int = 22,
    val condition: String = "Despejado",
    val humidity: Int = 45,
    val windSpeedKmh: Float = 12.0f,
    val locationName: String = "Ciudad",
    val weatherCode: Int = 0,
    val isNight: Boolean = false
)

object WeatherRepository {
    private const val TAG = "WeatherRepository"

    suspend fun fetchWeather(
        latitude: Double,
        longitude: Double,
        cityName: String = "Ubicación"
    ): WeatherData = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val urlStr =
                "https://api.open-meteo.com/v1/forecast?latitude=$latitude&longitude=$longitude&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m,is_day"
            val url = URL(urlStr)
            connection = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                requestMethod = "GET"
            }

            if (connection.responseCode == 200) {
                val jsonStr = BufferedReader(InputStreamReader(connection.inputStream)).use {
                    it.readText()
                }
                parseOpenMeteoJson(jsonStr, cityName) ?: getFallbackWeather(cityName)
            } else {
                getFallbackWeather(cityName)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to fetch weather from API, using fallback", e)
            getFallbackWeather(cityName)
        } finally {
            connection?.disconnect()
        }
    }

    fun parseOpenMeteoJson(jsonStr: String, cityName: String): WeatherData? {
        val currentIdx = jsonStr.indexOf("\"current\"")
        val targetSlice = if (currentIdx != -1) jsonStr.substring(currentIdx) else jsonStr
        val temp = extractJsonFloat(targetSlice, "temperature_2m")?.toInt() ?: return null
        val humidity = extractJsonFloat(targetSlice, "relative_humidity_2m")?.toInt() ?: 45
        val wind = extractJsonFloat(targetSlice, "wind_speed_10m") ?: 12f
        val code = extractJsonInt(targetSlice, "weather_code") ?: 0
        val isDay = extractJsonInt(targetSlice, "is_day") ?: 1

        return WeatherData(
            tempCelsius = temp,
            condition = getWeatherDescription(code),
            humidity = humidity.coerceIn(0, 100),
            windSpeedKmh = wind.coerceAtLeast(0f),
            locationName = cityName,
            weatherCode = code,
            isNight = isDay == 0
        )
    }

    private fun getFallbackWeather(cityName: String): WeatherData {
        return WeatherData(
            tempCelsius = 24,
            condition = "Soleado / Parcial",
            humidity = 50,
            windSpeedKmh = 10.5f,
            locationName = cityName,
            weatherCode = 0,
            isNight = false
        )
    }

    fun getWeatherDescription(code: Int): String {
        return when (code) {
            0 -> "Despejado"
            1, 2, 3 -> "Parcialmente Nublado"
            45, 48 -> "Neblina"
            51, 53, 55, 56, 57 -> "Llovizna"
            61, 63, 65, 66, 67 -> "Lluvia"
            71, 73, 75, 77 -> "Nieve"
            80, 81, 82 -> "Chubascos"
            95, 96, 99 -> "Tormenta"
            else -> "Agradable"
        }
    }

    private fun extractJsonFloat(json: String, key: String): Float? {
        return try {
            val pattern = "\"$key\"\\s*:".toRegex()
            val match = pattern.find(json) ?: return null
            val sub = json.substring(match.range.last + 1).trimStart()
            val endIdx = sub.indexOfAny(charArrayOf(',', '}', ' ', '\n', '\r'))
            val numStr = if (endIdx != -1) sub.substring(0, endIdx) else sub
            numStr.toFloatOrNull()
        } catch (_: Exception) {
            null
        }
    }

    private fun extractJsonInt(json: String, key: String): Int? {
        return extractJsonFloat(json, key)?.toInt()
    }
}
