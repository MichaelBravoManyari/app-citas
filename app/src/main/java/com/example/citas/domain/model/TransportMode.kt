package com.example.citas.domain.model

/**
 * Supported transportation modes for route calculation.
 * Maps to Google Maps Routes API v2 travelMode values.
 */
enum class TransportMode(
    /** Routes API v2 travelMode string. */
    val apiValue: String
) {
    WALKING(
        apiValue = "WALK"
    ),
    DRIVING(
        apiValue = "DRIVE"
    ),
    TWO_WHEELER(
        apiValue = "TWO_WHEELER"
    ),
    BICYCLE(
        apiValue = "BICYCLE"
    );
}