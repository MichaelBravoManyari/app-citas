package com.example.citas.data.repository

import com.example.citas.data.source.GeocoderDataSource
import com.example.citas.data.source.PlacesDataSource
import com.example.citas.domain.model.Location
import com.example.citas.domain.model.LocationSearchResult
import com.example.citas.domain.model.SelectedLocation
import com.example.citas.domain.repository.LocationRepository
import javax.inject.Inject

/**
 * Concrete implementation of [LocationRepository].
 *
 * Delegates to [PlacesDataSource] (Google Places SDK) and
 * [GeocoderDataSource] (Android Geocoder + FusedLocationProvider).
 * All failures are caught and wrapped in [Result.failure].
 */
class LocationRepositoryImpl @Inject constructor(
    private val placesDataSource: PlacesDataSource,
    private val geocoderDataSource: GeocoderDataSource
) : LocationRepository {

    override suspend fun searchPlaces(query: String): Result<List<LocationSearchResult>> =
        runCatching { placesDataSource.autocomplete(query) }

    override suspend fun fetchPlaceDetails(placeId: String): Result<LocationSearchResult> =
        runCatching { placesDataSource.fetchPlaceDetails(placeId) }

    override suspend fun reverseGeocode(location: Location): Result<SelectedLocation> =
        runCatching {
            geocoderDataSource.reverseGeocode(
                location     = location
            )
        }

    override suspend fun getCurrentLocation(): Location? {
        return geocoderDataSource.getCurrentLocation()
    }
}