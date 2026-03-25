package com.example.citas.domain.repository

import com.example.citas.domain.model.Location
import com.example.citas.domain.model.LocationSearchResult
import com.example.citas.domain.model.SelectedLocation

/**
 * Contract for the location / places repository.
 */
interface LocationRepository {

    /**
     * Returns autocomplete suggestions for the given [query].
     * Results may include a null [LocationSearchResult.coordinates] until
     * [fetchPlaceDetails] is called.
     */
    suspend fun searchPlaces(query: String): Result<List<LocationSearchResult>>

    /**
     * Fetches full place details (including coordinates) for [placeId].
     * Returns a [LocationSearchResult] with non-null [LocationSearchResult.coordinates].
     */
    suspend fun fetchPlaceDetails(placeId: String): Result<LocationSearchResult>

    /**
     * Resolves a human-readable address and neighborhood for [location]
     * using reverse geocoding.
     */
    suspend fun reverseGeocode(location: Location): Result<SelectedLocation>

    /**
     * Returns the device's last known location, or null if unavailable /
     * permission not granted.
     */
    suspend fun getCurrentLocation(): Location?
}