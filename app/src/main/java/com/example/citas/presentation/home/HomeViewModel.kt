package com.example.citas.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.citas.domain.error.LocationError
import com.example.citas.domain.error.RouteError
import com.example.citas.domain.error.RouteException
import com.example.citas.domain.error.toAppointmentError
import com.example.citas.domain.model.Appointment
import com.example.citas.domain.model.Location
import com.example.citas.domain.model.TransportMode
import com.example.citas.domain.usecase.DeleteAppointmentUseCase
import com.example.citas.domain.usecase.GetAppointmentsUseCase
import com.example.citas.domain.usecase.GetCurrentLocationUseCase
import com.example.citas.domain.usecase.GetOptimalRouteUseCase
import com.google.android.gms.maps.model.LatLng
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for the Home screen.
 *
 * Responsibilities:
 * - Observe the appointments list from Room via [GetAppointmentsUseCase].
 * - Acquire the user's current location via [GetCurrentLocationUseCase].
 * - Compute routes via [GetOptimalRouteUseCase] whenever the selected
 *   appointment or transport mode changes.
 * - Expose a single [HomeUiState] snapshot to the composable.
 * - Emit one-shot [HomeEvent]s for navigation and snackbar messages.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getAppointmentsUseCase: GetAppointmentsUseCase,
    private val getCurrentLocationUseCase: GetCurrentLocationUseCase,
    private val getOptimalRouteUseCase: GetOptimalRouteUseCase,
    private val deleteAppointmentUseCase: DeleteAppointmentUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    /** Channel for side effects that should be consumed exactly once. */
    private val _events = Channel<HomeEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        observeAppointments()
        loadCurrentLocation()
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Init helpers
    // ─────────────────────────────────────────────────────────────────────────

    private fun observeAppointments() {
        getAppointmentsUseCase()
            .onEach { appointments ->
                _uiState.update { it.copy(appointments = appointments) }
                // Auto-select the first upcoming appointment if none is selected
                if (_uiState.value.selectedAppointment == null && appointments.isNotEmpty()) {
                    onAppointmentSelected(appointments.first())
                }
            }
            .launchIn(viewModelScope)
    }

    private fun loadCurrentLocation() {
        viewModelScope.launch {
            _uiState.update { it.copy(locationState = LocationState.Loading) }
            val location = getCurrentLocationUseCase()
            if (location != null) {
                _uiState.update {
                    it.copy(
                        userLocation = location,
                        locationState = LocationState.Available
                    )
                }
                // Animate camera to user position on first load
                _events.send(
                    HomeEvent.AnimateCameraTo(
                        latLng = LatLng(location.latitude, location.longitude),
                        zoom = 14f
                    )
                )
                // If an appointment was already auto-selected, compute the route now
                _uiState.value.selectedAppointment?.let { computeRoute(it, location) }
            } else {
                _uiState.update {
                    it.copy(locationState = LocationState.Unavailable(LocationError.LocationUnavailable))
                }
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // User actions
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Called when the user taps an appointment in the list.
     * Updates the selected appointment and triggers a route computation.
     */
    fun onAppointmentSelected(appointment: Appointment) {
        _uiState.update { it.copy(selectedAppointment = appointment) }
        val origin = _uiState.value.userLocation ?: return
        computeRoute(appointment, origin)
        // Animate camera to the appointment's location
        viewModelScope.launch {
            _events.send(
                HomeEvent.AnimateCameraTo(
                    latLng = LatLng(appointment.location.latitude, appointment.location.longitude),
                    zoom = 13f
                )
            )
        }
    }

    /**
     * Called when the user selects a transport mode from the menu.
     */
    fun onTransportModeSelected(mode: TransportMode) {
        _uiState.update { it.copy(selectedTransportMode = mode, isTransportMenuOpen = false) }
        val appointment = _uiState.value.selectedAppointment ?: return
        val origin = _uiState.value.userLocation ?: return
        computeRoute(appointment, origin, mode)
    }

    /** Toggles the transport-mode dropdown visibility. */
    fun onTransportMenuToggled() {
        _uiState.update { it.copy(isTransportMenuOpen = !it.isTransportMenuOpen) }
    }

    /** FAB clicked — navigate to the create-appointment screen. */
    fun onAddAppointmentClicked() {
        viewModelScope.launch {
            _events.send(HomeEvent.NavigateToCreateAppointment)
        }
    }

    /** Retry button for route errors. */
    fun onRetryRoute() {
        val appointment = _uiState.value.selectedAppointment ?: return
        val origin = _uiState.value.userLocation ?: return
        computeRoute(appointment, origin)
    }

    /** Retry button for location errors. */
    fun onRetryLocation() {
        loadCurrentLocation()
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Delete
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Called when the user swipes an appointment card (left or right).
     */
    fun onAppointmentSwiped(appointment: Appointment) {
        // Optimistic hide
        _uiState.update { state ->
            state.copy(
                pendingDeleteIds = state.pendingDeleteIds + appointment.id,
                // Clear selection if we're deleting the currently selected item
                selectedAppointment = if (state.selectedAppointment?.id == appointment.id) null
                else state.selectedAppointment,
                // Clear the route if its destination is being deleted
                routeState = if (state.selectedAppointment?.id == appointment.id) RouteState.Idle
                else state.routeState
            )
        }

        // Persist delete
        viewModelScope.launch {
            deleteAppointmentUseCase(appointment.id)
                .onSuccess {
                    // Room Flow will re-emit the list without this item.
                    // Remove the pending ID so the item doesn't flash back.
                    _uiState.update { state ->
                        state.copy(pendingDeleteIds = state.pendingDeleteIds - appointment.id)
                    }
                }
                .onFailure { throwable ->
                    val error = throwable.toAppointmentError()
                    // ── Rollback: remove from pending so item reappears ────────
                    _uiState.update { state ->
                        state.copy(
                            pendingDeleteIds = state.pendingDeleteIds - appointment.id,
                            deleteError      = error
                        )
                    }
                }
        }
    }

    /** Clears the delete error snackbar after it has been shown. */
    fun onDeleteErrorDismissed() {
        _uiState.update { it.copy(deleteError = null) }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Route computation
    // ─────────────────────────────────────────────────────────────────────────

    private fun computeRoute(
        appointment: Appointment,
        origin: Location,
        mode: TransportMode = _uiState.value.selectedTransportMode
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(routeState = RouteState.Loading) }

            val destination = appointment.location

            getOptimalRouteUseCase(
                origin = origin,
                destination = destination,
                transportMode = mode
            ).fold(
                onSuccess = { routeInfo ->
                    _uiState.update { it.copy(routeState = RouteState.Success(routeInfo)) }
                },
                onFailure = { throwable ->
                    val error = (throwable as? RouteException)
                        ?.error
                        ?: RouteError.Unknown(throwable)
                    _uiState.update { it.copy(routeState = RouteState.Error(error)) }
                }
            )
        }
    }
}