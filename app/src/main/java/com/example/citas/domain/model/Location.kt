package com.example.citas.domain.model

/**
 * Value Object that encapsulates geographic coordinates.
 * Ensures invariants: latitude [-90, 90] and longitude [-180, 180].
 */
data class Location(
    val latitude: Double,
    val longitude: Double
) {
    init {
        require(latitude in -90.0..90.0) {
            "Invalid latitude: $latitude. Must be between -90 and 90."
        }
        require(longitude in -180.0..180.0) {
            "Invalid longitude: $longitude. Must be between -180 and 180."
        }
    }
}
