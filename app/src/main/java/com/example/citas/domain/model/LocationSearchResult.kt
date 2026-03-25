package com.example.citas.domain.model

/**
 * Domain model representing a single autocomplete result from the Places search.
 *
 * @param placeId       Google Places unique identifier (used to fetch details).
 * @param primaryText   Primary label, e.g. "Greenwich Village".
 * @param secondaryText Secondary label, e.g. "Manhattan, New York, NY 10012".
 * @param coordinates   Resolved lat/lng after a place-details fetch (null until resolved).
 */
data class LocationSearchResult(
    val placeId: String,
    val primaryText: String,
    val secondaryText: String,
    val coordinates: Location? = null
)