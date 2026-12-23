/**
 * @author      masjohncook
 * @version     1.0.0
 * @copyright   (C) Copyright 2026
 * @license     None
 * @maintainer  masjohncook
 * @status      Development
 */
package com.example.shalatku.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.util.Locale
import kotlin.coroutines.resume

// Seam for testability: ShalatkuViewModel depends on this interface, not the concrete
// Play-Services-backed class, so unit tests can substitute a plain in-memory fake.
/**
 * Abstraction over "get the device's last known location" so callers don't
 * depend on a concrete Play Services implementation.
 */
interface LocationSource {
    /**
     * Returns the device's last known location, if available.
     *
     * @return a (latitude, longitude) pair, or null if unavailable/denied.
     */
    suspend fun getLastLocation(): Pair<Double, Double>?

    /**
     * Reverse-geocodes [lat] and [lon] into a human-readable city/region name
     * (e.g. "Yogyakarta, Indonesia"). Returns a fallback string on failure.
     */
    suspend fun getLocationName(lat: Double, lon: Double): String
}

// Device location for the real prayer schedule / Qibla direction. Requires
// ACCESS_COARSE_LOCATION to already be granted by the caller before use.
/**
 * Play-Services-backed [LocationSource] used to power the real prayer
 * schedule and Qibla direction features.
 *
 * @param context application/activity context used to obtain the fused
 * location provider client.
 */
class LocationProvider(private val context: Context) : LocationSource {

    /**
     * Requests a current fix, falling back to the last one the device cached.
     *
     * @return a (latitude, longitude) pair, or null when permission is denied, location
     * is switched off, Play Services is unavailable, or no fix arrives in time.
     */
    @SuppressLint("MissingPermission") // checked on the first line
    override suspend fun getLastLocation(): Pair<Double, Double>? {
        if (!hasLocationPermission()) return null
        val client = LocationServices.getFusedLocationProviderClient(context)
        val request = CurrentLocationRequest.Builder()
            // Unlike balanced power, this may also use GPS when Wi-Fi/cell positioning is
            // unavailable. The coarse permission still blurs what we receive.
            .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
            .setMaxUpdateAgeMillis(MAX_FIX_AGE_MS)
            .setDurationMillis(FIX_TIMEOUT_MS)
            .build()
        val cancellation = CancellationTokenSource()
        val location = client.getCurrentLocation(request, cancellation.token)
            .awaitOrNull { cancellation.cancel() }
            ?: client.lastLocation.awaitOrNull()
        return location?.let { it.latitude to it.longitude }
    }

    /**
     * Looks up the city and country for the coordinates with Android's [Geocoder].
     * Falls back to the formatted coordinates when offline or when no place is known.
     */
    override suspend fun getLocationName(lat: Double, lon: Double): String {
        val address = withTimeoutOrNull(GEOCODER_TIMEOUT_MS) { reverseGeocode(lat, lon) }
        val city = address?.locality ?: address?.subAdminArea ?: address?.adminArea
        return listOfNotNull(city, address?.countryName)
            .filter { it.isNotBlank() }
            .joinToString(", ")
            .ifEmpty { String.format(Locale.US, "%.3f, %.3f", lat, lon) }
    }

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /** Best address match for the coordinates, or null if the lookup fails. */
    private suspend fun reverseGeocode(lat: Double, lon: Double): Address? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.getDefault())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return suspendCancellableCoroutine { cont ->
                geocoder.getFromLocation(lat, lon, 1, object : Geocoder.GeocodeListener {
                    override fun onGeocode(addresses: MutableList<Address>) {
                        if (cont.isActive) cont.resume(addresses.firstOrNull())
                    }

                    override fun onError(errorMessage: String?) {
                        if (cont.isActive) cont.resume(null)
                    }
                })
            }
        }
        // Before Android 13 the lookup blocks on the network, so keep it off the main thread.
        return runInterruptible(Dispatchers.IO) {
            try {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
            } catch (e: IOException) {
                null
            }
        }
    }

    /**
     * Suspends until this Play Services [Task] finishes.
     * @param onCancel called if the waiting coroutine is cancelled first.
     * @return the result, or null if the task failed or was cancelled.
     */
    private suspend fun <T> Task<T>.awaitOrNull(onCancel: () -> Unit = {}): T? =
        suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation { onCancel() }
            addOnCompleteListener { task ->
                if (cont.isActive) cont.resume(if (task.isSuccessful) task.result else null)
            }
        }

    companion object {
        // Fallback used when location permission isn't granted or the fetch fails:
        // Yogyakarta, so the schedule/Qibla features still work out of the box.
        val FALLBACK_LOCATION = -7.7956 to 110.3695

        /** Tells the user this is a default, not their detected position. */
        const val FALLBACK_NAME = "Yogyakarta (default location)"

        private const val MAX_FIX_AGE_MS = 60_000L
        private const val FIX_TIMEOUT_MS = 10_000L
        private const val GEOCODER_TIMEOUT_MS = 5_000L
    }
}
