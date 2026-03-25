package com.example.citas.presentation.selectlocation

import androidx.annotation.StringRes
import com.example.citas.R
import com.example.citas.domain.error.LocationError
import com.example.citas.domain.model.LocationSearchResult
import com.example.citas.domain.model.SelectedLocation
import com.google.android.gms.maps.model.LatLng

/**
 * Immutable UI state for the SelectLocation screen.
 *
 * All state transitions happen exclusively in [SelectLocationViewModel] —
 * the composable never mutates state directly (UDF).
 *
 * @param cameraTarget        Current map camera center (drives CameraPositionState).
 * @param markerPosition      Position of the placed marker (null = no marker yet).
 * @param selectedLocation    Fully resolved location with address (null = none confirmed).
 * @param userLatLng          Device's current position (null = permission denied / unavailable).
 * @param searchQuery         Current text in the search bar.
 * @param searchResults       Autocomplete suggestions for [searchQuery].
 * @param isSearchActive      Whether the search overlay / results list is visible.
 * @param isLoadingSearch     True while the Places autocomplete request is in-flight.
 * @param isLoadingGeocode    True while reverse geocoding is in-flight.
 * @param locationError       Non-null when an operation has failed (shown as a snackbar).
 * @param pendingRetryAction  Lambda to re-invoke the last failed operation, set only
 *                            when [locationError] is retryable
 */
data class SelectLocationUiState(
    val cameraTarget: LatLng = LatLng(40.7128, -74.0060), // Default: New York City
    val cameraZoom: Float = 14f,
    val markerPosition: LatLng? = null,
    val selectedLocation: SelectedLocation? = null,
    val userLatLng: LatLng? = null,
    val searchQuery: String = "",
    val searchResults: List<LocationSearchResult> = emptyList(),
    val isSearchActive: Boolean = false,
    val isLoadingSearch: Boolean = false,
    val isLoadingGeocode: Boolean = false,
    val isLoadingLocationUser: Boolean = true,
    val locationError: LocationError? = null,
    val pendingRetryAction: (() -> Unit)? = null
) {
    /** True when the "Confirm Location" button should be enabled. */
    val canConfirm: Boolean get() = selectedLocation != null && !isLoadingGeocode

    /**
     * True when the current error is worth retrying and a [pendingRetryAction]
     * is available.  Used by the UI to show a "Retry" snackbar action.
     */
    val canRetry: Boolean
        get() = locationError?.isRetryable == true && pendingRetryAction != null
}

// ── Error → user-readable message ────────────────────────────────────────────

/**
 * Maps a [LocationError]
 */
@StringRes
fun LocationError.toUserMessage(): Int = when (this) {

    LocationError.NoInternetConnection ->
        R.string.error_no_internet

    LocationError.PlacesApiKeyInvalid ->
        R.string.error_location_service_unavailable

    LocationError.PlacesQuotaExceeded ->
        R.string.error_quota_exceeded

    LocationError.PlacesServiceUnavailable ->
        R.string.error_service_unavailable

    LocationError.PlaceNotFound ->
        R.string.error_place_not_found

    LocationError.GeocoderServiceUnavailable ->
        R.string.error_geocoder_unavailable

    LocationError.NoAddressFound ->
        R.string.error_no_address_found

    LocationError.LocationUnavailable ->
        R.string.error_location_unavailable

    is LocationError.Unknown ->
        R.string.error_unknown
}

/**
 * One-time events that the ViewModel sends to the UI.
 * These are consumed once and not stored in [SelectLocationUiState]
 * to avoid re-delivery on recomposition.
 */
sealed interface SelectLocationEvent {
    /** Navigate back and pass the confirmed location to the caller. */
    data class ConfirmLocation(val selectedLocation: SelectedLocation) : SelectLocationEvent

    /** Animate the camera to a new position. */
    data class AnimateCameraTo(val target: LatLng, val zoom: Float = 15f) : SelectLocationEvent
}