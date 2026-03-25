package com.example.citas.presentation.home

import androidx.annotation.StringRes
import com.example.citas.R
import com.example.citas.domain.error.AppointmentError
import com.example.citas.domain.error.LocationError
import com.example.citas.domain.error.RouteError
import com.example.citas.domain.model.Appointment
import com.example.citas.domain.model.Location
import com.example.citas.domain.model.RouteInfo
import com.example.citas.domain.model.TransportMode
import com.google.android.gms.maps.model.LatLng

/**
 * Complete UI state for the Home screen, modeled as a single immutable data class
 * so the ViewModel can emit atomic snapshots and the composable can derive its view
 * purely from this state (unidirectional data flow).
 *
 * @param appointments          Full list of registered appointments (sorted by date ASC).
 * @param pendingDeleteIds      IDs currently being deleted. These items are hidden from
 *                              [displayedAppointments] immediately (optimistic UI) and
 *                              removed from this set once the DB operation resolves.
 *¨@param deleteError           Non-null when a delete operation failed. Shown as a snackbar.
 * @param selectedAppointment   Appointment whose route is currently shown on the map.
 * @param userLocation          Device's current location (null while acquiring).
 * @param selectedTransportMode Currently active transport mode for route calculation.
 * @param routeState            Current route loading / success / error state.
 * @param locationState         Acquisition state for the user's device location.
 * @param isTransportMenuOpen   Whether the transport-mode drop-down is visible.
 */
data class HomeUiState(
    val appointments: List<Appointment> = emptyList(),
    val pendingDeleteIds: Set<Long> = emptySet(),
    val deleteError: AppointmentError? = null,
    val selectedAppointment: Appointment? = null,
    val userLocation: Location? = null,
    val selectedTransportMode: TransportMode = TransportMode.WALKING,
    val routeState: RouteState = RouteState.Idle,
    val locationState: LocationState = LocationState.Loading,
    val isTransportMenuOpen: Boolean = false
) {
    val displayedAppointments: List<Appointment>
        get() = if (pendingDeleteIds.isEmpty()) appointments
        else appointments.filter { it.id !in pendingDeleteIds }

    /** Convenience accessor — the marker the map should center on. */
    val destinationLatLng: LatLng?
        get() = selectedAppointment?.let {
            LatLng(it.location.latitude, it.location.longitude)
        }

    val userLatLng: LatLng?
        get() = userLocation?.let { LatLng(it.latitude, it.longitude) }
}

// ─────────────────────────────────────────────────────────────────────────────
// Route sub-state
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Represents the lifecycle of a route computation request.
 */
sealed interface RouteState {
    /** No route has been requested yet (initial state / no appointment selected). */
    object Idle : RouteState

    /** A route request is in-flight. */
    object Loading : RouteState

    /** A route was successfully computed. */
    data class Success(val routeInfo: RouteInfo) : RouteState

    /** Route computation failed with a typed error. */
    data class Error(val error: RouteError) : RouteState
}

// ─────────────────────────────────────────────────────────────────────────────
// Location sub-state
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Represents the lifecycle of fetching the user's current location.
 */
sealed interface LocationState {
    /** Acquiring the device location. */
    object Loading : LocationState

    /** Location successfully acquired. */
    object Available : LocationState

    /** Location could not be obtained or permission was denied. */
    data class Unavailable(val error: LocationError) : LocationState
}

// ─────────────────────────────────────────────────────────────────────────────
// One-shot UI events (side-effects)
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Events emitted by [HomeViewModel] that the composable consumes exactly once.
 * Using a sealed interface avoids strongly-typed event channels.
 */
sealed interface HomeEvent {
    /** Navigate to the create-appointment screen. */
    object NavigateToCreateAppointment : HomeEvent

    /** Display a transient error message (snackbar). */
    data class ShowError(val message: Int) : HomeEvent

    /** Animate the camera to the given position. */
    data class AnimateCameraTo(val latLng: LatLng, val zoom: Float = 14f) : HomeEvent
}

@StringRes
fun RouteError.toUserMessage(): Int = when (this) {
    RouteError.NoInternetConnection -> R.string.error_no_internet
    RouteError.ApiKeyInvalid -> R.string.error_location_service_unavailable
    RouteError.QuotaExceeded -> R.string.error_quota_exceeded
    RouteError.ServiceUnavailable -> R.string.error_service_unavailable
    RouteError.SameOriginAndDestination -> R.string.error_same_origin_and_destination
    RouteError.NoRouteFound -> R.string.error_no_route_for_mode
    is RouteError.Unknown -> R.string.error_unknown
}

@StringRes
fun AppointmentError.toDeleteErrorMessageRes(): Int = when (this) {
    AppointmentError.DatabaseError -> R.string.error_delete_database
    else                           -> R.string.error_unknown
}