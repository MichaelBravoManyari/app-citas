package com.example.citas.presentation.selectlocation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.citas.domain.error.LocationError
import com.example.citas.domain.error.toLocationError
import com.example.citas.domain.model.Location
import com.example.citas.domain.usecase.FetchPlaceDetailsUseCase
import com.example.citas.domain.usecase.GetAddressFromCoordinatesUseCase
import com.example.citas.domain.usecase.GetCurrentLocationUseCase
import com.example.citas.domain.usecase.SearchLocationsUseCase
import com.google.android.gms.maps.model.LatLng
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for the SelectLocation screen.
 *
 * Responsibilities:
 * - Expose [SelectLocationUiState] as a [StateFlow] (single source of truth).
 * - Expose one-time [SelectLocationEvent]s via a [Channel].
 * - Debounce search input to avoid spamming the Places API.
 * - Delegate all business logic to Use Cases.
 * - Convert between Maps SDK [LatLng] and domain [Location].
 */
@OptIn(FlowPreview::class)
@HiltViewModel
class SelectLocationViewModel @Inject constructor(
    private val searchLocationsUseCase: SearchLocationsUseCase,
    private val fetchPlaceDetailsUseCase: FetchPlaceDetailsUseCase,
    private val getAddressFromCoordinatesUseCase: GetAddressFromCoordinatesUseCase,
    private val getCurrentLocationUseCase: GetCurrentLocationUseCase
) : ViewModel() {

    // ── State ─────────────────────────────────────────────────────────────────

    private val _uiState = MutableStateFlow(SelectLocationUiState())
    val uiState: StateFlow<SelectLocationUiState> = _uiState.asStateFlow()

    // ── One-time events ───────────────────────────────────────────────────────

    private val _events = Channel<SelectLocationEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    // ── Search debounce ───────────────────────────────────────────────────────

    private val _searchQueryFlow = MutableStateFlow("")

    init {
        // Debounce search input: wait 400 ms after the user stops typing.
        _searchQueryFlow
            .debounce(400L)
            .distinctUntilChanged()
            .filter { it.isNotBlank() }
            .onEach { query -> performSearch(query) }
            .launchIn(viewModelScope)

        // Location is loaded after permission is granted (see onLocationPermissionGranted).
        // We attempt it here in case permission was already granted before this screen opens.
        loadCurrentLocation()
    }

    // ── Public intent handlers ────────────────────────────────────────────────

    /**
     * Called by [com.example.citas.presentation.components.LocationPermissionHandler] once COARSE or FINE location
     * permission is confirmed as granted.  Safe to call multiple times —
     * duplicate loads are suppressed if userLatLng is already set.
     */
    fun onLocationPermissionGranted() {
        if (_uiState.value.userLatLng != null) return
        loadCurrentLocation()
    }

    /** Called by the search bar on every keystroke. */
    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query, isSearchActive = true) }
        _searchQueryFlow.value = query

        if (query.isBlank()) {
            _uiState.update { it.copy(searchResults = emptyList(), isLoadingSearch = false) }
        }
    }

    /** Called when the user opens/focuses the search bar. */
    fun onSearchActivated() {
        _uiState.update { it.copy(isSearchActive = true) }
    }

    /** Called when the user dismisses the search overlay (back press / outside tap). */
    fun onSearchDismissed() {
        _uiState.update {
            it.copy(
                isSearchActive  = false,
                searchResults   = emptyList(),
                searchQuery     = ""
            )
        }
    }

    /** Called when the user selects a suggestion from the autocomplete list. */
    fun onSearchResultSelected(placeId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingGeocode = true, isSearchActive = false) }
            fetchPlaceDetailsUseCase(placeId)
                .onSuccess { result ->
                    val coords = result.coordinates ?: return@onSuccess
                    val latLng = coords.toLatLng()
                    resolveAndSelectLocation(coords, latLng)
                }
                .onFailure { throwable ->
                    val error = throwable.toLocationError()
                    // Retry re-triggers the full fetch + geocode for the same placeId
                    showError(
                        error       = error,
                        retryAction = { onSearchResultSelected(placeId) }
                            .takeIf { error.isRetryable }
                    )
                }
        }
    }

    /**
     * Called when the user taps anywhere on the map.
     * Places a marker and triggers reverse geocoding.
     */
    fun onMapTapped(latLng: LatLng) {
        _uiState.update {
            it.copy(
                markerPosition = latLng,
                selectedLocation = null,
                isLoadingGeocode = true,
                isSearchActive = false
            )
        }
        viewModelScope.launch {
            resolveAndSelectLocation(latLng.toDomain(), latLng)
        }
    }

    /** Called when the user taps the "Confirm Location" primary button. */
    fun onConfirmLocation() {
        val selected = _uiState.value.selectedLocation ?: return
        viewModelScope.launch {
            _events.send(SelectLocationEvent.ConfirmLocation(selected))
        }
    }

    /**
     * Clears the current [SelectLocationUiState.locationError] after it has
     * been shown (snackbar dismissed, or before retrying).
     */
    fun onErrorDismissed() {
        _uiState.update {
            it.copy(locationError = null, pendingRetryAction = null)
        }
    }

    /**
     * Invokes [SelectLocationUiState.pendingRetryAction] for the last failed
     * operation, then clears the error state.
     * Called by the snackbar "Retry" action button.
     */
    fun onRetry() {
        val retryAction = _uiState.value.pendingRetryAction ?: return
        onErrorDismissed()
        retryAction()
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private suspend fun resolveAndSelectLocation(location: Location, latLng: LatLng) {
        getAddressFromCoordinatesUseCase(location)
            .onSuccess { selected ->
                _uiState.update {
                    it.copy(
                        markerPosition   = latLng,
                        selectedLocation = selected,
                        cameraTarget     = latLng,
                        isLoadingGeocode = false
                    )
                }
                _events.send(SelectLocationEvent.AnimateCameraTo(latLng))
            }
            .onFailure { throwable ->
                val error = throwable.toLocationError()
                val retry: (() -> Unit)? = if (error.isRetryable) {
                    {
                        // Re-set the loading + marker state before retrying
                        _uiState.update {
                            it.copy(isLoadingGeocode = true, markerPosition = latLng)
                        }
                        viewModelScope.launch { resolveAndSelectLocation(location, latLng) }
                    }
                } else null
                showError(error, retryAction = retry)
            }
    }

    private fun performSearch(query: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSearch = true) }
            searchLocationsUseCase(query)
                .onSuccess { results ->
                    _uiState.update {
                        it.copy(searchResults = results, isLoadingSearch = false)
                    }
                }
                .onFailure { throwable ->
                    val error = throwable.toLocationError()
                    // Retry lambda is non-suspending, so it launches its own coroutine
                    val retry: (() -> Unit)? = if (error.isRetryable) {
                        { viewModelScope.launch { performSearch(query) } }
                    } else null
                    showError(error, retryAction = retry)
                }
        }
    }

    private fun loadCurrentLocation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingLocationUser = true) }
            val location = getCurrentLocationUseCase()
            if (location != null) {
                val latLng = location.toLatLng()
                _uiState.update {
                    it.copy(
                        userLatLng   = latLng,
                        cameraTarget = latLng,
                        cameraZoom   = 14f,
                        isLoadingLocationUser = false
                    )
                }
                _events.send(SelectLocationEvent.AnimateCameraTo(latLng, zoom = 14f))
            }
        }
    }

    /**
     * Updates the UI state with a typed [com.example.citas.domain.error.LocationError].
     * Always resets loading flags so the screen does not remain in a
     * spinner state after a failure.
     *
     * @param retryAction  When non-null, stored so the snackbar can offer a
     *                     "Retry" action. Pass `null` for non-retryable errors.
     */
    private fun showError(
        error: LocationError,
        retryAction: (() -> Unit)? = null,
    ) {
        _uiState.update {
            it.copy(
                locationError      = error,
                pendingRetryAction = retryAction,
                isLoadingGeocode   = false,
                isLoadingSearch    = false,
                isSearchActive     = false
            )
        }
    }

    // ── Extension conversions ─────────────────────────────────────────────────

    private fun Location.toLatLng() = LatLng(latitude, longitude)
    private fun LatLng.toDomain() = Location(latitude = latitude, longitude = longitude)
}