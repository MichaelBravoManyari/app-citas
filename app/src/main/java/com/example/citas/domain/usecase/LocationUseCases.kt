package com.example.citas.domain.usecase

import com.example.citas.domain.model.Location
import com.example.citas.domain.model.LocationSearchResult
import com.example.citas.domain.model.SelectedLocation
import com.example.citas.domain.repository.LocationRepository
import javax.inject.Inject

/**
 * Returns autocomplete predictions for a search query.
 * Validates that the query is not blank before hitting the API.
 */
class SearchLocationsUseCase @Inject constructor(
    private val repository: LocationRepository
) {
    suspend operator fun invoke(query: String): Result<List<LocationSearchResult>> {
        if (query.isBlank()) return Result.success(emptyList())
        return repository.searchPlaces(query.trim())
    }
}

/**
 * Fetches place coordinates and details from a Places placeId.
 */
class FetchPlaceDetailsUseCase @Inject constructor(
    private val repository: LocationRepository
) {
    suspend operator fun invoke(placeId: String): Result<LocationSearchResult> =
        repository.fetchPlaceDetails(placeId)
}

/**
 * Resolves a human-readable address and neighborhood via reverse geocoding.
 * Used when the user taps on the map or uses the "Set Appointment Here" button.
 */
class GetAddressFromCoordinatesUseCase @Inject constructor(
    private val repository: LocationRepository
) {
    suspend operator fun invoke(location: Location): Result<SelectedLocation> =
        repository.reverseGeocode(location)
}

/**
 * Retrieves the device's current location (requires permission to be granted
 * before calling this use case).
 */
class GetCurrentLocationUseCase @Inject constructor(
    private val repository: LocationRepository
) {
    suspend operator fun invoke(): Location? = repository.getCurrentLocation()
}