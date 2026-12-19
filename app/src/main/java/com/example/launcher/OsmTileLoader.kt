package com.example.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

object OsmMapMath {
    const val TILE_SIZE = 256.0
    const val MIN_ZOOM = 3f
    const val MAX_ZOOM = 18.5f
    private const val MAX_MERCATOR_LAT = 85.05112878
    private const val EARTH_CIRCUMFERENCE_METERS = 40_075_016.686

    fun clampLat(lat: Double): Double = lat.coerceIn(-MAX_MERCATOR_LAT, MAX_MERCATOR_LAT)

    fun wrapLon(lon: Double): Double {
        var normalized = lon
        while (normalized < -180.0) normalized += 360.0
        while (normalized > 180.0) normalized -= 360.0
        return normalized
    }

    fun worldSizePx(zoom: Float): Double = TILE_SIZE * 2.0.pow(zoom.toDouble())

    fun latLonToWorldPx(lat: Double, lon: Double, zoom: Float): Pair<Double, Double> {
        val clampedLat = clampLat(lat)
        val wrappedLon = wrapLon(lon)
        val scale = worldSizePx(zoom)
        val x = (wrappedLon + 180.0) / 360.0 * scale
        val latRad = Math.toRadians(clampedLat)
        val mercN = asinh(tan(latRad))
        val y = (1.0 - mercN / PI) / 2.0 * scale
        return x to y
    }

    fun worldPxToLatLon(wx: Double, wy: Double, zoom: Float): Pair<Double, Double> {
        val scale = worldSizePx(zoom)
        val wrappedX = ((wx % scale) + scale) % scale
        val lon = wrappedX / scale * 360.0 - 180.0
        val clampedY = wy.coerceIn(0.0, scale)
        val n = PI - 2.0 * PI * (clampedY / scale)
        val lat = Math.toDegrees(atan(sinh(n)))
        return clampLat(lat) to wrapLon(lon)
    }

    fun metersPerPixel(lat: Double, zoom: Float): Double {
        val latRad = Math.toRadians(clampLat(lat))
        return (EARTH_CIRCUMFERENCE_METERS * cos(latRad)) / worldSizePx(zoom)
    }

    fun computeFitCamera(
        points: List<Pair<Double, Double>>,
        viewWidthPx: Float,
        viewHeightPx: Float,
        paddingPx: Float
    ): Pair<Pair<Double, Double>, Float> {
        if (points.isEmpty()) return (19.4326 to -99.1332) to 13f
        if (points.size == 1) return points.first() to 15.5f

        var minLat = Double.MAX_VALUE
        var maxLat = -Double.MAX_VALUE
        var minLon = Double.MAX_VALUE
        var maxLon = -Double.MAX_VALUE
        for ((lat, lon) in points) {
            if (lat < minLat) minLat = lat
            if (lat > maxLat) maxLat = lat
            if (lon < minLon) minLon = lon
            if (lon > maxLon) maxLon = lon
        }

        val centerLat = (minLat + maxLat) / 2.0
        val centerLon = (minLon + maxLon) / 2.0

        val usableW = (viewWidthPx - paddingPx * 2f).coerceAtLeast(64f).toDouble()
        val usableH = (viewHeightPx - paddingPx * 2f).coerceAtLeast(64f).toDouble()

        val (x1, y1) = latLonToWorldPx(maxLat, minLon, 0f)
        val (x2, y2) = latLonToWorldPx(minLat, maxLon, 0f)
        val dx = (x2 - x1).coerceAtLeast(1e-6)
        val dy = (y2 - y1).coerceAtLeast(1e-6)

        val zoomX = ln(usableW / dx) / ln(2.0)
        val zoomY = ln(usableH / dy) / ln(2.0)
        val zoom = minOf(zoomX, zoomY).toFloat().coerceIn(MIN_ZOOM, 16.5f)
        return (centerLat to centerLon) to zoom
    }
}

class OsmTileLoader(context: Context) {

    private val cacheDir = File(context.cacheDir, "osm_tiles").apply { mkdirs() }
    private val memoryCache = LruCache<String, ImageBitmap>(MAX_MEMORY_TILES)
    private val inFlight = ConcurrentHashMap<String, Boolean>()

    fun getCachedMemory(z: Int, x: Int, y: Int, isSatellite: Boolean): ImageBitmap? {
        return memoryCache.get(buildKey(z, x, y, isSatellite))
    }

    suspend fun loadTile(z: Int, x: Int, y: Int, isSatellite: Boolean): ImageBitmap? {
        val n = 1 shl z
        if (y < 0 || y >= n) return null
        val wrappedX = ((x % n) + n) % n
        val key = buildKey(z, wrappedX, y, isSatellite)
        memoryCache.get(key)?.let { return it }

        if (inFlight.putIfAbsent(key, true) != null) return null
        return try {
            withContext(Dispatchers.IO) {
                val diskFile = File(cacheDir, "${if (isSatellite) "sat" else "osm"}_${z}_${wrappedX}_${y}.img")
                if (diskFile.exists() && diskFile.length() > 0L) {
                    val bmp = decodeFileRgb565(diskFile)
                    if (bmp != null) {
                        val img = bmp.asImageBitmap()
                        memoryCache.put(key, img)
                        return@withContext img
                    } else {
                        runCatching { diskFile.delete() }
                    }
                }

                val urlStr = if (isSatellite) {
                    "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$z/$y/$wrappedX"
                } else {
                    "https://tile.openstreetmap.org/$z/$wrappedX/$y.png"
                }
                val bytes = downloadBytes(urlStr) ?: return@withContext null
                val bmp = decodeBytesRgb565(bytes) ?: return@withContext null
                runCatching {
                    diskFile.writeBytes(bytes)
                    trimDiskCacheIfNeeded()
                }
                val img = bmp.asImageBitmap()
                memoryCache.put(key, img)
                img
            }
        } finally {
            inFlight.remove(key)
        }
    }

    private fun downloadBytes(urlStr: String): ByteArray? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 8000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", TILE_USER_AGENT)
                setRequestProperty("Accept", "image/png,image/jpeg,image/*")
            }
            if (connection.responseCode in 200..299) {
                connection.inputStream.use { it.readBytes() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun decodeBytesRgb565(bytes: ByteArray): Bitmap? {
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.RGB_565
            inMutable = false
        }
        return runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) }.getOrNull()
    }

    private fun decodeFileRgb565(file: File): Bitmap? {
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.RGB_565
            inMutable = false
        }
        return runCatching { BitmapFactory.decodeFile(file.absolutePath, opts) }.getOrNull()
    }

    private fun trimDiskCacheIfNeeded() {
        val files = cacheDir.listFiles() ?: return
        if (files.size <= MAX_DISK_FILES) return
        files.sortedBy { it.lastModified() }
            .take(files.size - (MAX_DISK_FILES * 3 / 4))
            .forEach { runCatching { it.delete() } }
    }

    private fun buildKey(z: Int, x: Int, y: Int, isSatellite: Boolean): String {
        return "${if (isSatellite) "s" else "m"}_$z/$x/$y"
    }

    companion object {
        private const val TILE_USER_AGENT = "VeloCarLauncher/1.0 (Android; car-dashboard)"
        private const val MAX_MEMORY_TILES = 72
        private const val MAX_DISK_FILES = 220
    }
}
