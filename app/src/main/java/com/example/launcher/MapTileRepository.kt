package com.example.launcher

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
import kotlin.math.roundToInt

data class MapSearchResult(
    val displayName: String,
    val latitude: Double,
    val longitude: Double,
    val subtitle: String = ""
)

data class MapRouteResult(
    val points: List<Pair<Double, Double>>,
    val distanceMeters: Double,
    val durationSeconds: Double
)

data class MapRouteOption(
    val index: Int,
    val label: String,
    val points: List<Pair<Double, Double>>,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val isFastest: Boolean = false,
    val isShortest: Boolean = false
)

class MapTileRepository {

    suspend fun searchPlace(
        query: String,
        nearLat: Double? = null,
        nearLon: Double? = null
    ): MapSearchResult? = searchPlaces(query, nearLat, nearLon, limit = 1).firstOrNull()

    suspend fun searchPlaces(
        query: String,
        nearLat: Double? = null,
        nearLon: Double? = null,
        limit: Int = 5
    ): List<MapSearchResult> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()

        return withContext(Dispatchers.IO) {
            searchPlacesWithNominatim(trimmed, nearLat, nearLon, limit.coerceIn(1, 8))
        }
    }

    private fun searchPlacesWithNominatim(
        query: String,
        nearLat: Double? = null,
        nearLon: Double? = null,
        limit: Int = 5
    ): List<MapSearchResult> {
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        val biasQuery = if (nearLat != null && nearLon != null) {
            val left = nearLon - 0.55
            val right = nearLon + 0.55
            val top = nearLat + 0.55
            val bottom = nearLat - 0.55
            String.format(
                java.util.Locale.US,
                "&viewbox=%.5f,%.5f,%.5f,%.5f&bounded=0",
                left, top, right, bottom
            )
        } else {
            ""
        }
        val urlStr =
            "https://nominatim.openstreetmap.org/search?q=$encoded&format=json&limit=$limit&accept-language=es$biasQuery"
        val body = fetchText(urlStr) ?: return emptyList()
        return parseNominatimResults(body)
    }

    suspend fun fetchDrivingRoute(
        startLat: Double,
        startLon: Double,
        endLat: Double,
        endLon: Double
    ): MapRouteResult? = fetchDrivingRoutes(startLat, startLon, endLat, endLon)
        .firstOrNull()
        ?.let { MapRouteResult(it.points, it.distanceMeters, it.durationSeconds) }

    suspend fun fetchDrivingRoutes(
        startLat: Double,
        startLon: Double,
        endLat: Double,
        endLon: Double
    ): List<MapRouteOption> = withContext(Dispatchers.IO) {
        val full = fetchRoutesWithOsrm(startLat, startLon, endLat, endLon, overview = "full")
        if (full.isNotEmpty()) full
        else fetchRoutesWithOsrm(startLat, startLon, endLat, endLon, overview = "simplified")
    }

    private fun fetchRoutesWithOsrm(
        startLat: Double,
        startLon: Double,
        endLat: Double,
        endLon: Double,
        overview: String = "simplified"
    ): List<MapRouteOption> {
        val coords = String.format(
            java.util.Locale.US,
            "%.6f,%.6f;%.6f,%.6f",
            startLon,
            startLat,
            endLon,
            endLat
        )
        val urlStr =
            "https://router.project-osrm.org/route/v1/driving/$coords?overview=$overview&geometries=geojson&alternatives=true"
        val body = fetchText(urlStr) ?: return emptyList()
        return parseOsrmRoutesJson(body)
    }

    private fun fetchText(urlStr: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", NETWORK_USER_AGENT)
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

    companion object {
        private const val NETWORK_USER_AGENT = "VeloCarLauncher/1.0 (Android; car-dashboard)"
        private const val MAX_ROUTE_POINTS = 240

        fun parseNominatimFirstResult(jsonBody: String): MapSearchResult? =
            parseNominatimResults(jsonBody).firstOrNull()

        fun parseNominatimResults(jsonBody: String): List<MapSearchResult> {
            return runCatching {
                val arr = JSONArray(jsonBody)
                val results = ArrayList<MapSearchResult>(arr.length())
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val lat = obj.optString("lat").toDoubleOrNull() ?: continue
                    val lon = obj.optString("lon").toDoubleOrNull() ?: continue
                    val full = obj.optString("display_name").trim()
                    val name = full.substringBefore(",").trim().ifEmpty { full }
                    val subtitle = full.substringAfter(",", "").trim()
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .take(2)
                        .joinToString(", ")
                    if (name.isNotEmpty()) {
                        results.add(
                            MapSearchResult(
                                displayName = name,
                                latitude = lat,
                                longitude = lon,
                                subtitle = subtitle
                            )
                        )
                    }
                }
                results
            }.getOrDefault(emptyList())
        }

        fun parseOsrmRouteJson(jsonBody: String): MapRouteResult? =
            parseOsrmRoutesJson(jsonBody).firstOrNull()?.let {
                MapRouteResult(
                    points = it.points,
                    distanceMeters = it.distanceMeters,
                    durationSeconds = it.durationSeconds
                )
            }

        fun parseOsrmRoutesJson(jsonBody: String): List<MapRouteOption> {
            return runCatching {
                if (!"\"code\"\\s*:\\s*\"Ok\"".toRegex().containsMatchIn(jsonBody)) return emptyList()
                val routesHeader = "\"routes\"\\s*:\\s*\\[".toRegex().find(jsonBody) ?: return emptyList()
                val routesStart = routesHeader.range.last + 1
                val n = jsonBody.length

                // Split top-level objects inside the "routes" array using brace depth tracking
                val routeBlocks = ArrayList<String>(4)
                var i = routesStart
                var objStart = -1
                var depth = 0
                var inString = false
                var escaped = false
                while (i < n) {
                    val ch = jsonBody[i]
                    if (inString) {
                        if (escaped) {
                            escaped = false
                        } else if (ch == '\\') {
                            escaped = true
                        } else if (ch == '"') {
                            inString = false
                        }
                    } else {
                        when (ch) {
                            '"' -> inString = true
                            '{' -> {
                                if (depth == 0) objStart = i
                                depth++
                            }
                            '}' -> {
                                depth--
                                if (depth == 0 && objStart >= 0) {
                                    routeBlocks.add(jsonBody.substring(objStart, i + 1))
                                    objStart = -1
                                }
                            }
                            ']' -> if (depth == 0) break
                        }
                    }
                    i++
                }

                val distRegex = "\"distance\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)".toRegex()
                val durRegex = "\"duration\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)".toRegex()
                val coordsRegex = "\"coordinates\"\\s*:\\s*\\[".toRegex()

                val rawRoutes = ArrayList<MapRouteResult>(routeBlocks.size.coerceAtLeast(1))
                for (block in routeBlocks) {
                    val coordsHeader = coordsRegex.find(block) ?: continue
                    var ci = coordsHeader.range.last + 1
                    val bn = block.length
                    val rawPoints = ArrayList<Pair<Double, Double>>(64)
                    while (ci < bn) {
                        val c = block[ci]
                        if (c == ']') break
                        if (c == '[') {
                            val closeIdx = block.indexOf(']', ci + 1)
                            if (closeIdx == -1) break
                            val inner = block.substring(ci + 1, closeIdx)
                            val commaIdx = inner.indexOf(',')
                            if (commaIdx > 0) {
                                val lon = inner.substring(0, commaIdx).trim().toDoubleOrNull()
                                val lat = inner.substring(commaIdx + 1).trim().toDoubleOrNull()
                                if (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) {
                                    rawPoints.add(lat to lon)
                                }
                            }
                            ci = closeIdx + 1
                        } else {
                            ci++
                        }
                    }
                    if (rawPoints.size < 2) continue

                    // Prefer top-level route distance/duration (OSRM puts route summary after legs or before geometry;
                    // scanning all matches and taking the last top-level occurrence avoids leg-only values when multiple legs exist)
                    val outsideGeom = block.replace("\"legs\"\\s*:\\s*\\[.*\\]".toRegex(RegexOption.DOT_MATCHES_ALL), "")
                    val distance = distRegex.find(outsideGeom)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                        ?: distRegex.findAll(block).lastOrNull()?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                        ?: continue
                    val duration = durRegex.find(outsideGeom)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                        ?: durRegex.findAll(block).lastOrNull()?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                        ?: continue
                    if (!distance.isFinite() || !duration.isFinite()) continue

                    rawRoutes.add(
                        MapRouteResult(
                            points = decimateRoutePoints(rawPoints),
                            distanceMeters = distance,
                            durationSeconds = duration
                        )
                    )
                }

                buildRouteOptions(rawRoutes)
            }.getOrDefault(emptyList())
        }

        fun buildRouteOptions(rawRoutes: List<MapRouteResult>): List<MapRouteOption> {
            if (rawRoutes.isEmpty()) return emptyList()
            val sorted = rawRoutes.sortedBy { it.durationSeconds }
            val fastestDuration = sorted.minOf { it.durationSeconds }
            val shortestDistance = sorted.minOf { it.distanceMeters }
            val fastestIdx = sorted.indexOfFirst { it.durationSeconds == fastestDuration }.coerceAtLeast(0)
            val shortestIdx = sorted.indexOfFirst { it.distanceMeters == shortestDistance }.coerceAtLeast(0)

            var altCounter = 1
            return sorted.mapIndexed { idx, route ->
                val isFastest = idx == fastestIdx
                val isShortest = idx == shortestIdx
                val label = when {
                    isFastest && isShortest && sorted.size > 1 -> "Mejor ruta"
                    isFastest -> "Más rápida"
                    isShortest -> "Más corta"
                    else -> {
                        altCounter++
                        "Alternativa $altCounter"
                    }
                }
                MapRouteOption(
                    index = idx,
                    label = label,
                    points = route.points,
                    distanceMeters = route.distanceMeters,
                    durationSeconds = route.durationSeconds,
                    isFastest = isFastest,
                    isShortest = isShortest
                )
            }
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

        fun encodeGooglePolyline(points: List<Pair<Double, Double>>, maxPoints: Int = 140): String {
            if (points.size < 2) return ""
            val sampled = if (points.size <= maxPoints) {
                points
            } else {
                val step = ((points.size - 1) / (maxPoints - 1)).coerceAtLeast(1)
                val out = ArrayList<Pair<Double, Double>>(maxPoints)
                var idx = 0
                while (idx < points.size) {
                    out.add(points[idx])
                    idx += step
                }
                if ((points.size - 1) % step != 0) out.add(points.last())
                out
            }

            fun StringBuilder.appendEncodedSigned(value: Int) {
                var v = if (value < 0) (value shl 1).inv() else (value shl 1)
                while (v >= 0x20) {
                    append(((0x20 or (v and 0x1f)) + 63).toChar())
                    v = v shr 5
                }
                append((v + 63).toChar())
            }

            val sb = StringBuilder(sampled.size * 6)
            var lastLat = 0
            var lastLon = 0
            for ((lat, lon) in sampled) {
                val iLat = (lat * 1e5).roundToInt()
                val iLon = (lon * 1e5).roundToInt()
                sb.appendEncodedSigned(iLat - lastLat)
                sb.appendEncodedSigned(iLon - lastLon)
                lastLat = iLat
                lastLon = iLon
            }
            return sb.toString()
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
