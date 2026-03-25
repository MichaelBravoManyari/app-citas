package com.example.citas.data.source

import android.content.Context
import android.location.Geocoder
import android.os.Build
import com.example.citas.data.util.NetworkMonitor
import com.example.citas.data.util.checkNetwork
import com.example.citas.domain.error.LocationError
import com.example.citas.domain.error.LocationException
import com.example.citas.domain.model.Location
import com.example.citas.domain.model.SelectedLocation
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Tasks
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale
import javax.inject.Inject
import kotlin.coroutines.resume

/**
 * Data source for reverse geocoding (lat/lng → address) and retrieving
 * the device's current location.
 */
class GeocoderDataSource @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val networkMonitor: NetworkMonitor
) {

    private val geocoder = Geocoder(context, Locale.getDefault())
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

    // ── Reverse Geocoding ─────────────────────────────────────────────────────

    /**
     * Resolves [location] to a [SelectedLocation] with human-readable address fields.
     *
     * @throws com.example.citas.domain.error.LocationException([com.example.citas.domain.error.LocationError.NoInternetConnection]) when offline.
     * @throws com.example.citas.domain.error.LocationException([com.example.citas.domain.error.LocationError.GeocoderServiceUnavailable]) when the
     *         Geocoder backend is not present on the device.
     * @throws com.example.citas.domain.error.LocationException([com.example.citas.domain.error.LocationError.NoAddressFound]) when geocoding
     *         succeeds but returns no results.
     * @throws com.example.citas.domain.error.LocationException([com.example.citas.domain.error.LocationError.Unknown]) for any other failure.
     */
    suspend fun reverseGeocode(
        location: Location
    ): SelectedLocation = withContext(Dispatchers.IO) {

        networkMonitor.checkNetwork()

        if (!Geocoder.isPresent()) {
            throw LocationException(LocationError.GeocoderServiceUnavailable)
        }

        val address = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // API 33+ non-blocking listener path
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(
                        location.latitude,
                        location.longitude,
                        1
                    ) { addresses ->
                        cont.resume(addresses.firstOrNull())
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(location.latitude, location.longitude, 1)
                    ?.firstOrNull()
            }
        } catch (e: IOException) {
            // Geocoder backend returned an I/O error — treat as service unavailable
            // rather than a generic network error because connectivity was verified above.
            throw LocationException(LocationError.GeocoderServiceUnavailable, cause = e)
        } catch (e: Exception) {
            throw LocationException(LocationError.Unknown(cause = e), cause = e)
        }

        // Geocoding returned no results (ocean, unmapped region, invalid coords)
        if (address == null) {
            throw LocationException(LocationError.NoAddressFound)
        }

        // Build a clean neighborhood / locality label for the header
        val neighborhood = address.subLocality
            ?: address.locality
            ?: address.adminArea
            ?: address.countryName
            ?: ""

        // Build the full address line
        val fullAddress = buildString {
            address.locality?.let { append(it) }
            address.thoroughfare?.let {
                if (isNotEmpty()) append(", ")
                append(it)
            }
            address.subThoroughfare?.let {
                if (isNotEmpty()) append(" ")
                append(it)
            }
        }

        SelectedLocation(
            coordinates    = location,
            address        = fullAddress,
            neighborhood   = neighborhood
        )
    }

    // ── Current Location ──────────────────────────────────────────────────────

    /**
     * Returns the device's current location using [com.google.android.gms.location.FusedLocationProviderClient],
     * or `null` if the fix cannot be obtained.
     *
     * @throws SecurityException if READ_LOCATION permission is missing —
     *         caller must check permission before invoking this.
     */
    @Suppress("MissingPermission")
    suspend fun getCurrentLocation(): Location? = withContext(Dispatchers.IO) {
        try {
            val cts = CancellationTokenSource()
            val task = fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                cts.token
            )
            val androidLocation = Tasks.await(task)
            androidLocation?.let {
                Location(latitude = it.latitude, longitude = it.longitude)
            }
        } catch (_: Exception) {
            null
        }
    }
}