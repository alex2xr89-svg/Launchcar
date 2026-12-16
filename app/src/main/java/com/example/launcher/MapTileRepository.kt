package com.example.launcher

import android.content.ComponentCallbacks2
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.BuildConfig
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

data class MapRouteResult(
    val points: List<Pair<Double, Double>>,
    val distanceMeters: Double,
    val durationSeconds: Double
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
                val primaryUrl = buildTileUrl(style, zoom, x, y)
                val fallbackUrl = buildFallbackTileUrl(style, zoom, x, y)
                val bitmap = fetchDecodedTile(primaryUrl)
                    ?: fallbackUrl?.let { fetchDecodedTile(it) }
                if (bitmap != null) {
                    val imageBitmap = bitmap.asImageBitmap()
                    tileCache.put(key, imageBitmap)
                    imageBitmap
                } else {
                    null
                }
            }
        } finally {
            inFlight.remove(key)
        }
    }

    private fun fetchDecodedTile(urlStr: String): Bitmap? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("User-Agent", TILE_USER_AGENT)
                setRequestProperty("Accept", "image/png,image/jpeg,*/*")
            }
            if (connection.responseCode !in 200..299) return null
            val decodeOpts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.RGB_565
                inMutable = false
            }
            connection.inputStream.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun searchPlace(query: String): MapSearchResult? {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return null

        return withContext(Dispatchers.IO) {
            if (isGoogleMapsApiKeyConfigured()) {
                val googleResult = searchPlaceWithGoogle(trimmed, BuildConfig.MAPS_API_KEY)
                if (googleResult != null) return@withContext googleResult
            }
            searchPlaceWithNominatim(trimmed)
        }
    }

    private fun searchPlaceWithGoogle(query: String, apiKey: String): MapSearchResult? {
        val encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        val encodedKey = URLEncoder.encode(apiKey.trim(), StandardCharsets.UTF_8.name())
        val urlStr = "https://maps.googleapis.com/maps/api/geocode/json?address=$encodedQuery&language=es&key=$encodedKey"
        val body = fetchText(urlStr) ?: return null
        return parseGoogleGeocodingJson(body)
    }

    private fun searchPlaceWithNominatim(query: String): MapSearchResult? {
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        val urlStr = "https://nominatim.openstreetmap.org/search?q=$encoded&format=json&limit=1&accept-language=es"
        val body = fetchText(urlStr) ?: return null
        return parseNominatimFirstResult(body)
    }

    suspend fun fetchDrivingRoute(
        startLat: Double,
        startLon: Double,
        endLat: Double,
        endLon: Double
    ): MapRouteResult? = withContext(Dispatchers.IO) {
        if (isGoogleMapsApiKeyConfigured()) {
            val googleRoute = fetchRouteWithGoogleDirections(
                startLat = startLat,
                startLon = startLon,
                endLat = endLat,
                endLon = endLon,
                apiKey = BuildConfig.MAPS_API_KEY
            )
            if (googleRoute != null) return@withContext googleRoute
        }
        fetchRouteWithOsrm(startLat, startLon, endLat, endLon)
    }

    private fun fetchRouteWithGoogleDirections(
        startLat: Double,
        startLon: Double,
        endLat: Double,
        endLon: Double,
        apiKey: String
    ): MapRouteResult? {
        val origin = String.format(java.util.Locale.US, "%.6f,%.6f", startLat, startLon)
        val destination = String.format(java.util.Locale.US, "%.6f,%.6f", endLat, endLon)
        val encodedKey = URLEncoder.encode(apiKey.trim(), StandardCharsets.UTF_8.name())
        val urlStr =
            "https://maps.googleapis.com/maps/api/directions/json?origin=$origin&destination=$destination&mode=driving&language=es&key=$encodedKey"
        val body = fetchText(urlStr) ?: return null
        return parseGoogleDirectionsJson(body)
    }

    private fun fetchRouteWithOsrm(
        startLat: Double,
        startLon: Double,
        endLat: Double,
        endLon: Double
    ): MapRouteResult? {
        val coords = String.format(
            java.util.Locale.US,
            "%.6f,%.6f;%.6f,%.6f",
            startLon,
            startLat,
            endLon,
            endLat
        )
        val urlStr = "https://router.project-osrm.org/route/v1/driving/$coords?overview=simplified&geometries=geojson"
        val body = fetchText(urlStr) ?: return null
        return parseOsrmRouteJson(body)
    }

    private fun fetchText(urlStr: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", TILE_USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            if (connection.responseCode in 200..299) {
                BufferedReader(InputStreamReader(connection.inputStream, StandardCharsets.UTF_8), 4096).use {
                    it.readText()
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

    private fun cacheKey(style: MapTileStyle, zoom: Int, x: Int, y: Int): String {
        // Dark and Light street modes share the same base OSM/Esri bitmap (night styling is applied via ColorFilter)
        val group = if (style == MapTileStyle.SATELLITE) "sat" else "street"
        return "$group/$zoom/$x/$y"
    }

    companion object {
        const val MIN_LAT = -85.05112878
        const val MAX_LAT = 85.05112878
        private const val TILE_USER_AGENT = "VeloCarLauncher/1.0 (Android; car-dashboard)"
        private const val MAX_ROUTE_POINTS = 240

        fun buildTileUrl(style: MapTileStyle, zoom: Int, x: Int, y: Int): String {
            return when (style) {
                MapTileStyle.STREET_DARK,
                MapTileStyle.STREET_LIGHT ->
                    "https://tile.openstreetmap.org/$zoom/$x/$y.png"
                MapTileStyle.SATELLITE ->
                    "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$zoom/$y/$x"
            }
        }

        fun buildFallbackTileUrl(style: MapTileStyle, zoom: Int, x: Int, y: Int): String? {
            return when (style) {
                MapTileStyle.STREET_DARK,
                MapTileStyle.STREET_LIGHT ->
                    "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/$zoom/$y/$x"
                MapTileStyle.SATELLITE -> null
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

        fun parseOsrmRouteJson(jsonBody: String): MapRouteResult? {
            return runCatching {
                val okCode = "\"code\"\\s*:\\s*\"Ok\"".toRegex().containsMatchIn(jsonBody)
                if (!okCode) return null

                val distance = "\"distance\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)".toRegex()
                    .find(jsonBody)?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: return null
                val duration = "\"duration\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)".toRegex()
                    .find(jsonBody)?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: return null

                val coordsHeader = "\"coordinates\"\\s*:\\s*\\[".toRegex().find(jsonBody) ?: return null
                var i = coordsHeader.range.last + 1
                val n = jsonBody.length
                val rawPoints = ArrayList<Pair<Double, Double>>(64)

                while (i < n) {
                    val ch = jsonBody[i]
                    if (ch == ']') break
                    if (ch == '[') {
                        val closeIdx = jsonBody.indexOf(']', i + 1)
                        if (closeIdx == -1) break
                        val inner = jsonBody.substring(i + 1, closeIdx)
                        val commaIdx = inner.indexOf(',')
                        if (commaIdx > 0) {
                            val lon = inner.substring(0, commaIdx).trim().toDoubleOrNull()
                            val lat = inner.substring(commaIdx + 1).trim().toDoubleOrNull()
                            if (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) {
                                rawPoints.add(lat to lon)
                            }
                        }
                        i = closeIdx + 1
                    } else {
                        i++
                    }
                }

                val total = rawPoints.size
                if (total < 2) return null
                val points = if (total <= MAX_ROUTE_POINTS) {
                    rawPoints
                } else {
                    val step = ((total - 1) / (MAX_ROUTE_POINTS - 1)).coerceAtLeast(1)
                    val decimated = ArrayList<Pair<Double, Double>>(MAX_ROUTE_POINTS)
                    var idx = 0
                    while (idx < total) {
                        decimated.add(rawPoints[idx])
                        idx += step
                    }
                    if ((total - 1) % step != 0) {
                        decimated.add(rawPoints.last())
                    }
                    decimated
                }

                MapRouteResult(
                    points = points,
                    distanceMeters = distance,
                    durationSeconds = duration
                )
            }.getOrNull()
        }

        fun isGoogleMapsApiKeyConfigured(apiKey: String = BuildConfig.MAPS_API_KEY): Boolean {
            val trimmed = apiKey.trim()
            return trimmed.isNotEmpty() &&
                trimmed != "MY_MAPS_API_KEY" &&
                !trimmed.startsWith("YOUR_")
        }

        fun parseGoogleGeocodingJson(jsonBody: String): MapSearchResult? {
            return runCatching {
                val okStatus = "\"status\"\\s*:\\s*\"OK\"".toRegex().containsMatchIn(jsonBody)
                if (!okStatus) return null

                val locMatch =
                    "\"location\"\\s*:\\s*\\{\\s*\"lat\"\\s*:\\s*(-?[0-9]+(?:\\.[0-9]+)?)\\s*,\\s*\"lng\"\\s*:\\s*(-?[0-9]+(?:\\.[0-9]+)?)"
                        .toRegex()
                        .find(jsonBody) ?: return null
                val lat = locMatch.groupValues[1].toDoubleOrNull() ?: return null
                val lon = locMatch.groupValues[2].toDoubleOrNull() ?: return null

                val rawAddress = "\"formatted_address\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"".toRegex()
                    .find(jsonBody)?.groupValues?.getOrNull(1)
                    ?.let(::unescapeJsonString)
                    .orEmpty()
                val shortName = rawAddress.substringBefore(",").trim().ifEmpty { rawAddress.trim() }
                if (shortName.isEmpty()) return null
                MapSearchResult(displayName = shortName, latitude = lat, longitude = lon)
            }.getOrNull()
        }

        fun parseGoogleDirectionsJson(jsonBody: String): MapRouteResult? {
            return runCatching {
                val okStatus = "\"status\"\\s*:\\s*\"OK\"".toRegex().containsMatchIn(jsonBody)
                if (!okStatus) return null

                val distance = "\"distance\"\\s*:\\s*\\{[^}]*\"value\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)"
                    .toRegex()
                    .find(jsonBody)?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: return null
                val duration = "\"duration\"\\s*:\\s*\\{[^}]*\"value\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)"
                    .toRegex()
                    .find(jsonBody)?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: return null
                val encodedPoly = "\"overview_polyline\"\\s*:\\s*\\{[^}]*\"points\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\""
                    .toRegex()
                    .find(jsonBody)?.groupValues?.getOrNull(1)
                    ?.let(::unescapeJsonString) ?: return null

                val rawPoints = decodeGooglePolyline(encodedPoly)
                if (rawPoints.size < 2) return null
                MapRouteResult(
                    points = decimateRoutePoints(rawPoints),
                    distanceMeters = distance,
                    durationSeconds = duration
                )
            }.getOrNull()
        }

        fun decodeGooglePolyline(encoded: String): List<Pair<Double, Double>> {
            val points = ArrayList<Pair<Double, Double>>(64)
            var index = 0
            val len = encoded.length
            var lat = 0
            var lng = 0

            while (index < len) {
                var b: Int
                var shift = 0
                var result = 0
                do {
                    if (index >= len) return points
                    b = encoded[index++].code - 63
                    result = result or ((b and 0x1f) shl shift)
                    shift += 5
                } while (b >= 0x20)
                val dLat = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
                lat += dLat

                shift = 0
                result = 0
                do {
                    if (index >= len) return points
                    b = encoded[index++].code - 63
                    result = result or ((b and 0x1f) shl shift)
                    shift += 5
                } while (b >= 0x20)
                val dLng = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
                lng += dLng

                points.add((lat / 1e5) to (lng / 1e5))
            }
            return points
        }

        private fun decimateRoutePoints(rawPoints: List<Pair<Double, Double>>): List<Pair<Double, Double>> {
            val total = rawPoints.size
            if (total <= MAX_ROUTE_POINTS) return rawPoints
            val step = ((total - 1) / (MAX_ROUTE_POINTS - 1)).coerceAtLeast(1)
            val decimated = ArrayList<Pair<Double, Double>>(MAX_ROUTE_POINTS)
            var idx = 0
            while (idx < total) {
                decimated.add(rawPoints[idx])
                idx += step
            }
            if ((total - 1) % step != 0) {
                decimated.add(rawPoints.last())
            }
            return decimated
        }

        private fun unescapeJsonString(raw: String): String {
            val sb = StringBuilder(raw.length)
            var i = 0
            while (i < raw.length) {
                val c = raw[i]
                if (c == '\\' && i + 1 < raw.length) {
                    val next = raw[i + 1]
                    if (next == '\\') {
                        sb.append('\\'); i += 2
                    } else if (next == '"') {
                        sb.append('"'); i += 2
                    } else if (next == '/') {
                        sb.append('/'); i += 2
                    } else if (next == 'u' && i + 5 < raw.length) {
                        val code = raw.substring(i + 2, i + 6).toIntOrNull(16)
                        if (code != null) {
                            sb.append(code.toChar())
                            i += 6
                        } else {
                            sb.append(c); i++
                        }
                    } else {
                        sb.append(next); i += 2
                    }
                } else {
                    sb.append(c)
                    i++
                }
            }
            return sb.toString()
        }

        fun formatRouteSummary(distanceMeters: Double, durationSeconds: Double): String {
            val distText = if (distanceMeters >= 1000.0) {
                String.format(java.util.Locale.US, "%.1f km", distanceMeters / 1000.0)
            } else {
                "${distanceMeters.toInt().coerceAtLeast(10)} m"
            }
            val totalMin = (durationSeconds / 60.0).toInt().coerceAtLeast(1)
            val timeText = if (totalMin >= 60) {
                val h = totalMin / 60
                val m = totalMin % 60
                if (m == 0) "$h h" else "$h h $m min"
            } else {
                "$totalMin min"
            }
            return "$distText · $timeText"
        }
    }
}
