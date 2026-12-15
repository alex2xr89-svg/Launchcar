package com.example.launcher

import android.content.ComponentCallbacks2
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

enum class MapTileStyle(val key: String) {
    STREET_DARK("dark"),
    STREET_LIGHT("light"),
    SATELLITE("sat")
}

data class MapSearchResult(
    val displayName: String,
    val latitude: Double,
    val longitude: Double
)

class MapTileRepository {

    // Bounded to 24 tiles in RGB_565 (~128 KB each => ~3 MB max vs ~110 MB previously)
    private val tileCache = object : LruCache<String, ImageBitmap>(24) {}
    private val inFlight = ConcurrentHashMap.newKeySet<String>()

    fun getCachedTile(style: MapTileStyle, zoom: Int, x: Int, y: Int): ImageBitmap? {
        return tileCache.get(cacheKey(style, zoom, x, y))
    }

    fun trimMemory(level: Int) {
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND ||
                level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> {
                tileCache.evictAll()
            }
            level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> {
                tileCache.trimToSize(6)
            }
        }
    }

    suspend fun loadTile(style: MapTileStyle, zoom: Int, x: Int, y: Int): ImageBitmap? {
        val key = cacheKey(style, zoom, x, y)
        tileCache.get(key)?.let { return it }
        if (!inFlight.add(key)) return null

        return try {
            withContext(Dispatchers.IO) {
                val urlStr = buildTileUrl(style, zoom, x, y)
                var connection: HttpURLConnection? = null
                try {
                    connection = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 5000
                        readTimeout = 5000
                        setRequestProperty("User-Agent", "VeloCarLauncher/1.0 (Android)")
                        setRequestProperty("Accept", "image/png,image/jpeg,*/*")
                    }
                    if (connection.responseCode in 200..299) {
                        val decodeOpts = BitmapFactory.Options().apply {
                            inPreferredConfig = Bitmap.Config.RGB_565
                            inMutable = false
                        }
                        connection.inputStream.use { stream ->
                            val bitmap = BitmapFactory.decodeStream(stream, null, decodeOpts)
                            if (bitmap != null) {
                                val imageBitmap = bitmap.asImageBitmap()
                                tileCache.put(key, imageBitmap)
                                imageBitmap
                            } else {
                                null
                            }
                        }
                    } else {
                        null
                    }
                } catch (_: Exception) {
                    null
                } finally {
                    connection?.disconnect()
                }
            }
        } finally {
            inFlight.remove(key)
        }
    }

    suspend fun searchPlace(query: String): MapSearchResult? {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return null

        return withContext(Dispatchers.IO) {
            val encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.name())
            val urlStr = "https://nominatim.openstreetmap.org/search?q=$encoded&format=json&limit=1&accept-language=es"
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 6000
                    readTimeout = 6000
                    setRequestProperty("User-Agent", "VeloCarLauncher/1.0 (Android)")
                    setRequestProperty("Accept", "application/json")
                }
                if (connection.responseCode in 200..299) {
                    val body = BufferedReader(InputStreamReader(connection.inputStream, StandardCharsets.UTF_8), 4096).use {
                        it.readText()
                    }
                    parseNominatimFirstResult(body)
                } else {
                    null
                }
            } catch (_: Exception) {
                null
            } finally {
                connection?.disconnect()
            }
        }
    }

    private fun cacheKey(style: MapTileStyle, zoom: Int, x: Int, y: Int): String =
        "${style.key}/$zoom/$x/$y"

    companion object {
        const val MIN_LAT = -85.05112878
        const val MAX_LAT = 85.05112878

        fun buildTileUrl(style: MapTileStyle, zoom: Int, x: Int, y: Int): String {
            val sub = arrayOf("a", "b", "c", "d")[((x + y) and 3)]
            return when (style) {
                MapTileStyle.STREET_DARK ->
                    "https://$sub.basemaps.cartocdn.com/dark_all/$zoom/$x/$y.png"
                MapTileStyle.STREET_LIGHT ->
                    "https://$sub.basemaps.cartocdn.com/rastertiles/voyager/$zoom/$x/$y.png"
                MapTileStyle.SATELLITE ->
                    "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$zoom/$y/$x"
            }
        }

        fun latLonToTile(latitude: Double, longitude: Double, zoom: Int): Pair<Double, Double> {
            val n = 2.0.pow(zoom)
            val clampedLat = latitude.coerceIn(MIN_LAT, MAX_LAT)
            val latRad = Math.toRadians(clampedLat)
            val x = ((longitude + 180.0) / 360.0) * n
            val y = ((1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0) * n
            return x to y
        }

        fun tileToLatLon(tileX: Double, tileY: Double, zoom: Int): Pair<Double, Double> {
            val n = 2.0.pow(zoom)
            val wrappedX = ((tileX % n) + n) % n
            val clampedY = tileY.coerceIn(0.0, n - 1e-6)
            val lon = (wrappedX / n) * 360.0 - 180.0
            val latRad = atan(sinh(PI * (1.0 - 2.0 * clampedY / n)))
            val lat = Math.toDegrees(latRad).coerceIn(MIN_LAT, MAX_LAT)
            return lat to lon
        }

        fun parseNominatimFirstResult(jsonBody: String): MapSearchResult? {
            return runCatching {
                val arr = JSONArray(jsonBody)
                if (arr.length() == 0) return null
                val obj = arr.getJSONObject(0)
                val lat = obj.optString("lat").toDoubleOrNull() ?: return null
                val lon = obj.optString("lon").toDoubleOrNull() ?: return null
                val name = obj.optString("display_name")
                    .substringBefore(",")
                    .trim()
                    .ifEmpty { obj.optString("display_name").trim() }
                MapSearchResult(displayName = name, latitude = lat, longitude = lon)
            }.getOrNull()
        }
    }
}
