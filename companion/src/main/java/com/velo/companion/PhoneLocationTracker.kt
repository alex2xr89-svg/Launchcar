package com.velo.companion

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt

data class PhoneGpsSample(
    val latitude: Double,
    val longitude: Double,
    val speedKmh: Float,
    val accuracyMeters: Int
)

class PhoneLocationTracker(private val context: Context) {

    private val locationManager =
        context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    private var activeListener: LocationListener? = null
    private var lastSampleLocation: Location? = null
    private var isTracking = false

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
    fun startTracking(onSample: (PhoneGpsSample) -> Unit) {
        if (!hasLocationPermission()) return
        val manager = locationManager ?: return
        if (isTracking) return

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                val previous = lastSampleLocation
                val rawDistance = if (previous != null) previous.distanceTo(location) else 0f
                val accuracy = if (location.hasAccuracy()) location.accuracy else 999f
                val elapsedMs = if (previous != null) (location.time - previous.time) else 0L

                val kmh = if (location.hasSpeed()) {
                    metersPerSecondToKmh(location.speed)
                } else if (previous != null && elapsedMs > 0L && accuracy <= 50f) {
                    val dtSec = elapsedMs / 1000f
                    if (dtSec > 0f && rawDistance > 0.5f) metersPerSecondToKmh(rawDistance / dtSec) else 0f
                } else {
                    0f
                }

                if (!location.hasAccuracy() || location.accuracy <= 45f) {
                    lastSampleLocation = location
                }

                onSample(
                    PhoneGpsSample(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        speedKmh = kmh,
                        accuracyMeters = if (location.hasAccuracy()) location.accuracy.roundToInt() else 15
                    )
                )
            }

            @Suppress("DEPRECATION")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
            override fun onProviderEnabled(provider: String) = Unit
            override fun onProviderDisabled(provider: String) = Unit
        }

        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
        }

        var attachedAny = false
        for (provider in providers) {
            val enabled = runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false)
            if (!enabled) continue
            val ok = runCatching {
                manager.requestLocationUpdates(
                    provider,
                    1000L,
                    1.0f,
                    listener,
                    Looper.getMainLooper()
                )
            }.isSuccess
            if (ok) attachedAny = true
        }

        if (attachedAny) {
            activeListener = listener
            isTracking = true
        }
    }

    fun stopTracking() {
        val listener = activeListener ?: return
        runCatching { locationManager?.removeUpdates(listener) }
        activeListener = null
        lastSampleLocation = null
        isTracking = false
    }

    private fun metersPerSecondToKmh(mps: Float): Float {
        if (!mps.isFinite() || mps <= 0f) return 0f
        val kmh = mps * 3.6f
        return if (kmh < 1.2f) 0f else kmh.coerceAtMost(350f)
    }
}
