package com.example.citas.domain.error

/**
 * Typed error hierarchy for the location feature.
 *
 * Every failure that can occur in [com.example.citas.domain.repository.LocationRepository]
 * is represented here so that the ViewModel can react to each case specifically
 * and the UI can show a meaningful, actionable message to the user.
 */
sealed class LocationError {

    // ── Network ───────────────────────────────────────────────────────────────

    /**
     * The device has no active internet connection.
     * This is checked *before* making any network call, so the user gets
     * an instant offline message rather than a timeout.
     */
    object NoInternetConnection : LocationError()

    // ── Google Places API ─────────────────────────────────────────────────────

    /**
     * The API key is missing, invalid, or the Places SDK is not initialized.
     * Typically, a developer/configuration error; shown as a generic service
     * error to end-users.
     */
    object PlacesApiKeyInvalid : LocationError()

    /**
     * The daily or per-second quota for the Places API has been exhausted.
     */
    object PlacesQuotaExceeded : LocationError()

    /**
     * The Places backend returned an error or timed out.
     * Includes transient server-side errors that may resolve on retry.
     */
    object PlacesServiceUnavailable : LocationError()

    /**
     * The requested placeId does not correspond to a known place
     */
    object PlaceNotFound : LocationError()

    // ── Geocoder ──────────────────────────────────────────────────────────────

    /**
     * The Android Geocoder backend service is unavailable on this device
     */
    object GeocoderServiceUnavailable : LocationError()

    /**
     * Reverse geocoding succeeded technically, but returned zero address
     * results for the given coordinates (e.g. coordinates in the ocean).
     */
    object NoAddressFound : LocationError()

    // ── Current Location ──────────────────────────────────────────────────────

    /**
     * The device could not obtain a GPS / network fix within the expected
     * time (FusedLocationProvider returned null).
     */
    object LocationUnavailable : LocationError()

    // ── Fallback ──────────────────────────────────────────────────────────────

    /**
     * An unexpected error that does not fit any specific category.
     * The [cause] is kept for logging/crash-reporting purposes only —
     * it must never be shown directly to the user.
     */
    data class Unknown(val cause: Throwable? = null) : LocationError()

    // ── Helpers ───────────────────────────────────────────────────────────────

    /**
     * Returns `true` for errors that are likely transient and worth retrying
     * (network failures, service unavailability, location timeouts).
     */
    val isRetryable: Boolean
        get() = this is NoInternetConnection
                || this is PlacesServiceUnavailable
                || this is GeocoderServiceUnavailable
                || this is LocationUnavailable
}