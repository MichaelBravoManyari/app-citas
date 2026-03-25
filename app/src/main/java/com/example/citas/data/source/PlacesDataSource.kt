package com.example.citas.data.source

import com.example.citas.data.util.NetworkMonitor
import com.example.citas.data.util.checkNetwork
import com.example.citas.domain.error.LocationError
import com.example.citas.domain.error.LocationException
import com.example.citas.domain.model.Location
import com.example.citas.domain.model.LocationSearchResult
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.tasks.Tasks
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import com.google.android.libraries.places.api.net.PlacesClient
import com.google.android.libraries.places.api.net.PlacesStatusCodes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.concurrent.ExecutionException
import javax.inject.Inject

/**
 * Data source wrapping the Google Places SDK.
 *
 * Uses [Tasks.await] on [Dispatchers.IO] to bridge the Task-based Places API
 * with Kotlin coroutines.
 */
class PlacesDataSource @Inject constructor(
    private val placesClient: PlacesClient,
    private val networkMonitor: NetworkMonitor
) {

    /**
     * Returns autocomplete predictions for [query].
     * @throws com.example.citas.domain.error.LocationException with a typed [com.example.citas.domain.error.LocationError] on any failure.
     */
    suspend fun autocomplete(query: String): List<LocationSearchResult> =
        withContext(Dispatchers.IO) {
            networkMonitor.checkNetwork()

            try {
                val request = FindAutocompletePredictionsRequest.builder()
                    .setQuery(query)
                    .build()

                val response =
                    Tasks.await(placesClient.findAutocompletePredictions(request))

                response.autocompletePredictions.map { prediction ->
                    LocationSearchResult(
                        placeId = prediction.placeId,
                        primaryText = prediction.getPrimaryText(null).toString(),
                        secondaryText = prediction.getSecondaryText(null).toString()
                    )
                }
            } catch (e: ExecutionException) {
                throw e.cause?.toLocationException() ?: LocationException(LocationError.Unknown(e))
            } catch (e: LocationException) {
                throw e
            } catch (e: Exception) {
                throw e.toLocationException()
            }
        }

    /**
     * Fetches full place details (name + lat/lng) for [placeId].
     *
     * * @throws LocationException with a typed [LocationError] on any failure.
     */
    suspend fun fetchPlaceDetails(placeId: String): LocationSearchResult =
        withContext(Dispatchers.IO) {
            networkMonitor.checkNetwork()

            try {
                val fields = listOf(
                    Place.Field.ID,
                    Place.Field.DISPLAY_NAME,
                    Place.Field.LOCATION,
                    Place.Field.FORMATTED_ADDRESS
                )
                val request = FetchPlaceRequest.newInstance(placeId, fields)
                val response = Tasks.await(placesClient.fetchPlace(request))
                val place = response.place

                val latLng = place.location
                    ?: throw LocationException(LocationError.PlaceNotFound)

                LocationSearchResult(
                    placeId = placeId,
                    primaryText = place.displayName ?: "",
                    secondaryText = place.formattedAddress ?: "",
                    coordinates = Location(
                        latitude = latLng.latitude,
                        longitude = latLng.longitude
                    )
                )
            } catch (e: ExecutionException) {
                throw e.cause?.toLocationException() ?: LocationException(LocationError.Unknown(e))
            } catch (e: LocationException) {
                throw e
            } catch (e: Exception) {
                throw e.toLocationException()
            }
        }

    /**
     * Maps any [Throwable] coming from the Places SDK to a typed [LocationException].
     *
     * Status codes reference:
     * • [CommonStatusCodes.NETWORK_ERROR] (7)   → network layer failure
     * • [CommonStatusCodes.TIMEOUT]        (15) → request timed out
     * • [CommonStatusCodes.API_NOT_CONNECTED] (17) → SDK not initialized / key missing
     * • [CommonStatusCodes.ERROR]          (13) → generic server-side error
     * • [PlacesStatusCodes.NOT_FOUND] (9013) → invalid / deleted place ID
     * • [PlacesStatusCodes.INVALID_REQUEST] → malformed request
     * • HTTP 9012 (over quota) is surfaced by the SDK as ApiException code 9010
     *   (OVER_DAILY_LIMIT).
     */
    private fun Throwable.toLocationException(): LocationException = when (this) {
        is LocationException -> this

        is ApiException -> {
            val error = when (statusCode) {
                CommonStatusCodes.NETWORK_ERROR,
                CommonStatusCodes.TIMEOUT -> LocationError.PlacesServiceUnavailable

                CommonStatusCodes.API_NOT_CONNECTED,
                CommonStatusCodes.SIGN_IN_REQUIRED -> LocationError.PlacesApiKeyInvalid

                PlacesStatusCodes.OVER_QUERY_LIMIT, PlacesStatusCodes.INVALID_REQUEST -> LocationError.PlacesQuotaExceeded

                PlacesStatusCodes.NOT_FOUND -> LocationError.PlaceNotFound

                else -> LocationError.PlacesServiceUnavailable
            }
            LocationException(error, cause = this)
        }

        is IOException -> LocationException(LocationError.NoInternetConnection, cause = this)

        else -> LocationException(LocationError.Unknown(cause = this), cause = this)
    }
}