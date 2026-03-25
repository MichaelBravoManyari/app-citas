package com.example.citas.presentation.selectlocation

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.citas.R
import com.example.citas.domain.model.LocationSearchResult
import com.example.citas.domain.model.SelectedLocation
import com.example.citas.presentation.components.LocationPermissionHandler
import com.example.citas.presentation.components.MapComponent
import com.example.citas.presentation.components.SearchBarComponent
import com.example.citas.presentation.components.SelectedLocationCard
import com.example.citas.presentation.theme.AppointmentsTheme
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.flow.collectLatest

/**
 * Root composable for the "Select Location" screen.
 *
 * Wires together the ViewModel, the Map, the SearchBar, and the BottomCard.
 * Handles one-time events (navigation, camera animation) via a LaunchedEffect
 * on the [SelectLocationViewModel.events] channel.
 *
 * @param onLocationConfirmed   Called with the final [SelectedLocation] when the
 *                              user taps "Confirm Location". The caller should
 *                              save the result to the back-stack and pop.
 * @param onNavigateBack        Called when the user taps the back arrow.
 */
@SuppressLint("LocalContextGetResourceValueCall")
@Composable
fun SelectLocationScreen(
    onLocationConfirmed: (SelectedLocation) -> Unit,
    onNavigateBack: () -> Unit,
    viewModel: SelectLocationViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    // One-time event: camera animation target (consumed after animation)
    var animateTo by remember { mutableStateOf<LatLng?>(null) }
    var animateZoom by remember { mutableFloatStateOf(15f) }

    // Collect one-time ViewModel events
    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is SelectLocationEvent.ConfirmLocation -> {
                    onLocationConfirmed(event.selectedLocation)
                }

                is SelectLocationEvent.AnimateCameraTo -> {
                    animateTo = event.target
                    animateZoom = event.zoom
                }
            }
        }
    }

    // ── Error snackbar ────────────────────────────────────────────────────────
    // Keyed on the error instance so a new snackbar is triggered every time
    // the error changes (even if two consecutive errors have the same type).
    LaunchedEffect(uiState.locationError) {
        val error = uiState.locationError ?: return@LaunchedEffect

        val message = context.getString(error.toUserMessage())
        val actionLabel = context.getString(R.string.retry).takeIf { uiState.canRetry }

        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = actionLabel,
            duration = if (uiState.canRetry) SnackbarDuration.Long
            else SnackbarDuration.Short,
            withDismissAction = true
        )

        when (result) {
            // User tapped "Retry"
            SnackbarResult.ActionPerformed -> viewModel.onRetry()
            // Snackbar timed-out or was swiped away
            SnackbarResult.Dismissed -> viewModel.onErrorDismissed()
        }
    }

    // Request location permission; ViewModel reacts via loadCurrentLocation()
    // which is gated on the result here.
    LocationPermissionHandler(
        onPermissionResult = { granted ->
            if (granted) viewModel.onLocationPermissionGranted()
        }
    )

    SelectLocationScreenContent(
        searchQuery = uiState.searchQuery,
        searchResults = uiState.searchResults,
        isSearchActive = uiState.isSearchActive,
        isLoadingSearch = uiState.isLoadingSearch,
        isLoadingGeocode = uiState.isLoadingGeocode,
        isLoadingLocationUser = uiState.isLoadingLocationUser,
        canConfirm = uiState.canConfirm,
        canRetry = uiState.canRetry,
        markerPosition = uiState.markerPosition,
        userLatLng = uiState.userLatLng,
        selectedLocation = uiState.selectedLocation,
        animateTo = animateTo,
        animateZoom = animateZoom,
        snackbarHostState = snackbarHostState,
        onAnimationConsumed = { animateTo = null },
        onMapClick = viewModel::onMapTapped,
        onQueryChanged = viewModel::onSearchQueryChanged,
        onSearchActivated = viewModel::onSearchActivated,
        onSearchDismissed = viewModel::onSearchDismissed,
        onResultSelected = viewModel::onSearchResultSelected,
        onMyLocationClicked = {
            uiState.userLatLng?.let { latLng ->
                animateTo = latLng
                animateZoom = 15f
            }
        },
        onConfirmClick = viewModel::onConfirmLocation,
        onNavigateBack = onNavigateBack
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// Stateless screen — fully previewable and testable
// ─────────────────────────────────────────────────────────────────────────────

/**
 * **Stateless** rendering layer for the Select Location screen.
 *
 * All state is received as parameters; all interactions are communicated through
 * callbacks. This composable has zero knowledge of ViewModels or Android APIs.
 *
 * @param searchQuery         Current text typed in the search bar.
 * @param searchResults       Autocomplete suggestions for [searchQuery].
 * @param isSearchActive      Whether the search overlay is visible.
 * @param isLoadingSearch     True while the Places autocomplete call is in-flight.
 * @param isLoadingGeocode    True while reverse geocoding is in-flight.
 * @param canConfirm          Whether the "Confirm Location" button is enabled.
 * @param canRetry            Whether the error snackbar should show a "Retry" action.
 * @param markerPosition      Current marker placement on the map; null = no marker.
 * @param userLatLng          Device location for the "My Location" dot; null while acquiring.
 * @param selectedLocation    Fully resolved location with address; null until resolved.
 * @param animateTo           One-shot camera animation target; caller sets to null after use.
 * @param animateZoom         Zoom level for [animateTo].
 * @param snackbarHostState   Created by [SelectLocationScreen]; passed here for Scaffold hosting.
 * @param onAnimationConsumed Resets [animateTo] to null after the animation fires.
 * @param onMapClick          Called when the user taps a point on the map.
 * @param onQueryChanged      Dispatched on every keystroke in the search field.
 * @param onSearchActivated   Opens the search overlay.
 * @param onSearchDismissed   Closes the search overlay.
 * @param onResultSelected    Commits a chosen autocomplete suggestion (passes its placeId).
 * @param onMyLocationClicked Animates the camera back to the user's current position.
 * @param onConfirmClick      Confirms the selected location and triggers navigation back.
 * @param onNavigateBack      Back-navigation for the top-bar arrow.
 */

@Composable
fun SelectLocationScreenContent(
    searchQuery: String,
    searchResults: List<LocationSearchResult>,
    isSearchActive: Boolean,
    isLoadingSearch: Boolean,
    isLoadingGeocode: Boolean,
    isLoadingLocationUser: Boolean,
    canConfirm: Boolean,
    canRetry: Boolean,
    markerPosition: LatLng?,
    userLatLng: LatLng?,
    selectedLocation: SelectedLocation?,
    animateTo: LatLng?,
    animateZoom: Float,
    snackbarHostState: SnackbarHostState,
    onAnimationConsumed: () -> Unit,
    onMapClick: (LatLng) -> Unit,
    onQueryChanged: (String) -> Unit,
    onSearchActivated: () -> Unit,
    onSearchDismissed: () -> Unit,
    onResultSelected: (String) -> Unit,
    onMyLocationClicked: () -> Unit,
    onConfirmClick: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(12.dp),
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    actionColor = MaterialTheme.colorScheme.primary
                )
            }
        },
        topBar = {
            SelectLocationTopBar(onNavigateBack = onNavigateBack)
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // ── Layer 1: Full-screen Map ──────────────────────────────────────
            MapComponent(
                markerPosition = markerPosition,
                userLatLng = userLatLng,
                animateTo = animateTo,
                animateZoom = animateZoom,
                onAnimationConsumed = onAnimationConsumed,
                onMapClick = onMapClick,
                modifier = Modifier.fillMaxSize()
            )

            // ── Layer 2: Search bar ───────────────────────────────────────────
            SearchBarComponent(
                query = searchQuery,
                searchResults = searchResults,
                isSearchActive = isSearchActive,
                isLoadingSearch = isLoadingSearch,
                onQueryChanged = onQueryChanged,
                onSearchActivated = onSearchActivated,
                onSearchDismissed = onSearchDismissed,
                onResultSelected = onResultSelected,
                onMyLocationClicked = onMyLocationClicked,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            if (isLoadingLocationUser) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(40.dp)
                )
            }

            // ── Layer 3: Confirm card ─────────────────────────────────────────
            SelectedLocationCard(
                selectedLocation = selectedLocation,
                isLoadingGeocode = isLoadingGeocode,
                canConfirm = canConfirm,
                onConfirmClick = onConfirmClick,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Private sub-composables — each receives only what it renders
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectLocationTopBar(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    TopAppBar(
        modifier = modifier,
        title = {
            Text(
                text = stringResource(R.string.select_location),
                fontWeight = FontWeight.SemiBold
            )
        },
        navigationIcon = {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.outline_arrow_back_24),
                    contentDescription = stringResource(R.string.back)
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    )
}

@Preview
@Composable
fun SelectLocationScreenContentPreview() {
    AppointmentsTheme {
        SelectLocationScreenContent(
            searchQuery = "",
            searchResults = emptyList(),
            isSearchActive = false,
            isLoadingSearch = false,
            isLoadingGeocode = false,
            isLoadingLocationUser = false,
            canConfirm = false,
            canRetry = false,
            markerPosition = null,
            userLatLng = null,
            selectedLocation = null,
            animateTo = null,
            animateZoom = 15f,
            snackbarHostState = SnackbarHostState(),
            onAnimationConsumed = {},
            onMapClick = {},
            onQueryChanged = {},
            onSearchActivated = {},
            onSearchDismissed = {},
            onResultSelected = {},
            onMyLocationClicked = {},
            onConfirmClick = {},
            onNavigateBack = {}
        )
    }
}