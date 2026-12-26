package com.powerplayx.powertv.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/**
 * Resolves the device's current country using Android location services and
 * the platform geocoder. Requires ACCESS_COARSE_LOCATION at runtime. All
 * coordinates stay local; no coordinates are sent to the PowerTV server.
 */
class LocationCountryDetector(context: Context) {
    private val appContext = context.applicationContext
    private val locationManager: LocationManager? =
        appContext.getSystemService(LocationManager::class.java)

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.ACCESS_FINE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED

    fun isLocationAvailable(): Boolean {
        val manager = locationManager ?: return false
        if (!LocationManagerCompat.isLocationEnabled(manager)) return false
        val providers = runCatching { manager.allProviders }.getOrDefault(emptyList())
        return providers.any {
            it == LocationManager.NETWORK_PROVIDER ||
                it == LocationManager.GPS_PROVIDER ||
                it == LocationManager.PASSIVE_PROVIDER ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && it == LocationManager.FUSED_PROVIDER)
        }
    }

    suspend fun detectCountryIso(): String? = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext null
        val manager = locationManager ?: return@withContext null
        try {
            val location = locate(manager) ?: return@withContext null
            reverseGeocode(location.latitude, location.longitude)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    private fun locate(manager: LocationManager): Location? {
        val lastKnown = locationProviders()
            .mapNotNull { provider ->
                runCatching {
                    if (manager.isProviderEnabled(provider)) manager.getLastKnownLocation(provider) else null
                }.getOrNull()
            }
            .maxByOrNull { it.time }

        if (lastKnown != null && System.currentTimeMillis() - lastKnown.time <= RECENT_ENOUGH_MS) {
            return lastKnown
        }

        val fresh = requestFreshLocation(manager)
        return fresh ?: lastKnown
    }

    private fun locationProviders(): List<String> = buildList {
        add(LocationManager.NETWORK_PROVIDER)
        add(LocationManager.GPS_PROVIDER)
        add(LocationManager.PASSIVE_PROVIDER)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
    }

    private fun requestFreshLocation(manager: LocationManager): Location? {
        val enabled = runCatching { manager.getProviders(true) }.getOrDefault(emptyList())
        val candidates = buildList {
            if (LocationManager.NETWORK_PROVIDER in enabled) add(LocationManager.NETWORK_PROVIDER)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                LocationManager.FUSED_PROVIDER in enabled
            ) {
                add(LocationManager.FUSED_PROVIDER)
            }
            if (LocationManager.PASSIVE_PROVIDER in enabled) add(LocationManager.PASSIVE_PROVIDER)
        }
        for (provider in candidates) {
            requestSingleLocation(manager, provider)?.let { return it }
        }
        return null
    }

    // Callers run on Dispatchers.IO. A LocationListener with the main looper
    // keeps the callback delivery independent of the worker thread while the
    // latch bounds how long the startup detection can take.
    @SuppressLint("MissingPermission")
    private fun requestSingleLocation(manager: LocationManager, provider: String): Location? {
        val latch = CountDownLatch(1)
        val result = AtomicReference<Location?>()
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                result.set(location)
                latch.countDown()
            }

            override fun onProviderEnabled(provider: String) = Unit

            override fun onProviderDisabled(provider: String) {
                latch.countDown()
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        }
        return try {
            manager.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper())
            latch.await(FRESH_LOCATION_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            result.get()
        } catch (_: Exception) {
            null
        } finally {
            runCatching { manager.removeUpdates(listener) }
        }
    }

    @Suppress("DEPRECATION")
    private fun reverseGeocode(latitude: Double, longitude: Double): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(appContext, Locale.getDefault())
        val address: Address? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val latch = CountDownLatch(1)
            val result = AtomicReference<Address?>()
            geocoder.getFromLocation(
                latitude,
                longitude,
                1,
                object : Geocoder.GeocodeListener {
                    override fun onGeocode(addresses: MutableList<Address>) {
                        result.set(addresses.firstOrNull())
                        latch.countDown()
                    }

                    override fun onError(errorMessage: String?) {
                        latch.countDown()
                    }
                },
            )
            latch.await(GEOCODER_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            result.get()
        } else {
            geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
        }
        return address?.countryCode?.trim()?.uppercase(Locale.ROOT)?.takeIf { it.length == 2 }
    }

    companion object {
        private const val RECENT_ENOUGH_MS = 15 * 60 * 1000L
        private const val FRESH_LOCATION_TIMEOUT_MS = 6_000L
        private const val GEOCODER_TIMEOUT_MS = 6_000L
    }
}
