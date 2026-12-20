package com.example.launcher

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import kotlin.math.roundToInt

enum class GpsActiveSource {
    NONE,
    CAR_LOCAL,
    PHONE_BLUETOOTH,
    PHONE_WIFI,
    PHONE_BT_WIFI
}

data class CarMapsUiState(
    val hasLocationPermission: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val gpsSource: GpsActiveSource = GpsActiveSource.NONE,
    val searchQuery: String = "",
    val destinationLabel: String? = null,
    val destinationLat: Double? = null,
    val destinationLng: Double? = null,
    val isSearching: Boolean = false,
    val searchNotFound: Boolean = false,
    val isSatellite: Boolean = false,
    val routePoints: List<Pair<Double, Double>> = emptyList(),
    val routeDistanceMeters: Double? = null,
    val routeDurationSeconds: Double? = null,
    val routeOptions: List<MapRouteOption> = emptyList(),
    val selectedRouteIndex: Int = 0,
    val searchSuggestions: List<MapSearchResult> = emptyList(),
    val tripOriginLabel: String? = null,
    val tripOriginLat: Double? = null,
    val tripOriginLon: Double? = null,
    val routeReceivedFromPhone: Boolean = false,
    val routeSentNonce: Int = 0,
    val isLoadingRoute: Boolean = false,
    val routeFailed: Boolean = false,
    val isFollowingGps: Boolean = true,
    val speedKmh: Float = 0f,
    val bearingDegrees: Float? = null,
    val accuracyMeters: Int? = null,
    val refreshNonce: Int = 0
) {
    val embedUrl: String
        get() = LocationRepository.buildEmbedUrl(
            query = searchQuery,
            latitude = latitude,
            longitude = longitude,
            isSatellite = isSatellite
        )
}

enum class OdometerDisplayMode(val storageKey: String) {
    TECH_GLOW("tech_glow"),
    ANALOG("analog"),
    DIGITAL("digital"),
    HUD_ARC("hud_arc"),
    MINIMAL_SPLIT("minimal_split"),
    RALLY_TWIN("rally_twin");

    companion object {
        fun fromKey(key: String?): OdometerDisplayMode =
            entries.firstOrNull { it.storageKey == key } ?: TECH_GLOW
    }
}

enum class OdometerBackgroundStyle(val storageKey: String) {
    SYSTEM("system"),
    BLACK("black"),
    WHITE("white"),
    MIDNIGHT_BLUE("midnight_blue"),
    GRAPHITE("graphite"),
    CRIMSON("crimson"),
    EMERALD("emerald"),
    PURPLE("purple");

    companion object {
        fun fromKey(key: String?): OdometerBackgroundStyle =
            entries.firstOrNull { it.storageKey == key } ?: SYSTEM
    }
}

data class OdometerUiState(
    val hasLocationPermission: Boolean = false,
    val hasGpsFix: Boolean = false,
    val gpsSource: GpsActiveSource = GpsActiveSource.NONE,
    val speedKmh: Float = 0f,
    val maxSpeedKmh: Float = 0f,
    val tripDistanceKm: Double = 0.0,
    val totalDistanceKm: Double = 0.0,
    val accuracyMeters: Int? = null
)

data class GpsSpeedSample(
    val latitude: Double,
    val longitude: Double,
    val speedKmh: Float,
    val deltaDistanceMeters: Float,
    val accuracyMeters: Int?,
    val bearingDegrees: Float? = null
)

class LocationRepository(private val context: Context) {

    private val locationManager =
        context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    private var activeSignal: CancellationSignal? = null
    private var speedListener: LocationListener? = null
    private var lastSampleLocation: Location? = null
    private var isTrackingSpeed = false

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun readBestLastKnownLocation(): Pair<Double, Double>? {
        if (!hasLocationPermission()) return null
        val manager = locationManager ?: return null

        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }

        var bestLocation: Location? = null
        for (provider in providers) {
            val candidate = runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
                ?: continue
            if (bestLocation == null || candidate.time > bestLocation.time) {
                bestLocation = candidate
            }
        }
        return bestLocation?.let { it.latitude to it.longitude }
    }

    @SuppressLint("MissingPermission")
    fun requestSingleLocationUpdate(onResult: (Double, Double) -> Unit) {
        if (!hasLocationPermission()) return
        val manager = locationManager ?: return

        val provider = when {
            runCatching { manager.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false) ->
                LocationManager.GPS_PROVIDER
            runCatching { manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false) ->
                LocationManager.NETWORK_PROVIDER
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                runCatching { manager.isProviderEnabled(LocationManager.FUSED_PROVIDER) }.getOrDefault(false) ->
                LocationManager.FUSED_PROVIDER
            else -> return
        }

        activeSignal?.cancel()
        val signal = CancellationSignal()
        activeSignal = signal

        runCatching {
            LocationManagerCompat.getCurrentLocation(
                manager,
                provider,
                signal,
                ContextCompat.getMainExecutor(context)
            ) { location ->
                if (location != null) {
                    onResult(location.latitude, location.longitude)
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startSpeedTracking(onSample: (GpsSpeedSample) -> Unit) {
        if (!hasLocationPermission()) return
        val manager = locationManager ?: return
        if (isTrackingSpeed) return

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                val previous = lastSampleLocation
                val rawDistance = if (previous != null) previous.distanceTo(location) else 0f
                val deltaMeters = filterOdometerDeltaMeters(
                    rawDistanceMeters = rawDistance,
                    accuracyMeters = if (location.hasAccuracy()) location.accuracy else 999f,
                    elapsedMs = if (previous != null) (location.time - previous.time) else 0L
                )

                val kmh = if (location.hasSpeed()) {
                    metersPerSecondToKmh(location.speed)
                } else if (previous != null && deltaMeters > 0f && location.time > previous.time) {
                    val dtSec = (location.time - previous.time) / 1000f
                    if (dtSec > 0f) metersPerSecondToKmh(deltaMeters / dtSec) else 0f
                } else {
                    0f
                }

                if (!location.hasAccuracy() || location.accuracy <= MAX_VALID_ACCURACY_METERS) {
                    lastSampleLocation = location
                }

                onSample(
                    GpsSpeedSample(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        speedKmh = kmh,
                        deltaDistanceMeters = deltaMeters,
                        accuracyMeters = if (location.hasAccuracy()) location.accuracy.roundToInt() else null,
                        bearingDegrees = if (location.hasBearing()) location.bearing else null
                    )
                )
            }

            @Deprecated("Deprecated in Android API 29")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
            override fun onProviderEnabled(provider: String) = Unit
            override fun onProviderDisabled(provider: String) = Unit
        }

        val providers = buildList {
            if (runCatching { manager.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)) {
                add(LocationManager.GPS_PROVIDER)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                runCatching { manager.isProviderEnabled(LocationManager.FUSED_PROVIDER) }.getOrDefault(false)
            ) {
                add(LocationManager.FUSED_PROVIDER)
            }
            if (isEmpty() && runCatching { manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)) {
                add(LocationManager.NETWORK_PROVIDER)
            }
        }

        if (providers.isEmpty()) return
        speedListener = listener
        var registeredAny = false
        for (provider in providers) {
            val ok = runCatching {
                manager.requestLocationUpdates(
                    provider,
                    1000L,
                    0f,
                    listener,
                    Looper.getMainLooper()
                )
            }.isSuccess
            if (ok) registeredAny = true
        }
        isTrackingSpeed = registeredAny
    }

    @SuppressLint("MissingPermission")
    fun stopSpeedTracking() {
        val listener = speedListener ?: return
        runCatching { locationManager?.removeUpdates(listener) }
        speedListener = null
        isTrackingSpeed = false
    }

    fun openExternalNavigation(query: String, latitude: Double?, longitude: Double?): Boolean {
        val uri = when {
            query.isNotBlank() -> Uri.parse("geo:0,0?q=${Uri.encode(query.trim())}")
            latitude != null && longitude != null ->
                Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude")
            else -> Uri.parse("geo:0,0?q=")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    fun release() {
        stopSpeedTracking()
        activeSignal?.cancel()
        activeSignal = null
    }

    companion object {
        private const val DEFAULT_LAT = 19.4326
        private const val DEFAULT_LNG = -99.1332
        private const val MAX_VALID_ACCURACY_METERS = 65f

        fun metersPerSecondToKmh(speedMps: Float): Float {
            if (speedMps.isNaN() || speedMps <= 0f) return 0f
            val kmh = speedMps * 3.6f
            return if (kmh < 1.2f) 0f else kmh.coerceAtMost(320f)
        }

        fun filterOdometerDeltaMeters(
            rawDistanceMeters: Float,
            accuracyMeters: Float,
            elapsedMs: Long
        ): Float {
            if (rawDistanceMeters.isNaN() || rawDistanceMeters <= 0f) return 0f
            if (accuracyMeters > MAX_VALID_ACCURACY_METERS) return 0f
            if (rawDistanceMeters < 2.5f) return 0f
            if (elapsedMs in 1L..2000L && rawDistanceMeters > 220f) return 0f
            return rawDistanceMeters.coerceAtMost(5000f)
        }

        fun buildEmbedUrl(
            query: String,
            latitude: Double?,
            longitude: Double?,
            isSatellite: Boolean
        ): String {
            val layer = if (isSatellite) "k" else "m"
            val trimmed = query.trim()
            return if (trimmed.isNotEmpty()) {
                val encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.name())
                "https://maps.google.com/maps?q=$encoded&z=14&t=$layer&hl=es&output=embed"
            } else if (latitude != null && longitude != null) {
                "https://maps.google.com/maps?q=$latitude,$longitude&ll=$latitude,$longitude&z=15&t=$layer&hl=es&output=embed"
            } else {
                "https://maps.google.com/maps?q=$DEFAULT_LAT,$DEFAULT_LNG&z=12&t=$layer&hl=es&output=embed"
            }
        }
    }
}
