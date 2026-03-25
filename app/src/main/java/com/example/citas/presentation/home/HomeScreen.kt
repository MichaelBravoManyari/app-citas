package com.example.citas.presentation.home

import android.annotation.SuppressLint
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.example.citas.domain.model.Appointment
import com.example.citas.domain.model.TransportMode
import com.example.citas.presentation.components.AppointmentCard
import com.example.citas.presentation.components.LocationPermissionHandler
import com.example.citas.presentation.components.NextStopOverlay
import com.example.citas.presentation.components.RouteErrorBanner
import com.example.citas.presentation.components.RouteMapComponent
import com.example.citas.presentation.components.TransportModeMenu
import com.example.citas.presentation.selectlocation.toUserMessage
import com.example.citas.presentation.theme.AppointmentsTheme
import com.google.android.gms.maps.model.LatLng

// ─────────────────────────────────────────────────────────────────────────────
// Stateful screen — entry point wired by the NavGraph
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Home screen — the app's primary destination.
 */
@SuppressLint("LocalContextGetResourceValueCall")
@Composable
fun HomeScreen(
    onNavigateToCreateAppointment: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    // One-shot camera animation consumed after firing
    var animateTo by remember { mutableStateOf<LatLng?>(null) }
    var animateZoom by remember { mutableFloatStateOf(14f) }

    // Consume ViewModel side-effects exactly once
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                HomeEvent.NavigateToCreateAppointment ->
                    onNavigateToCreateAppointment()

                is HomeEvent.ShowError ->
                    snackbarHostState.showSnackbar(
                        message = context.getString(event.message),
                        duration = SnackbarDuration.Short
                    )

                is HomeEvent.AnimateCameraTo -> {
                    animateTo = event.latLng
                    animateZoom = event.zoom
                }
            }
        }
    }

    // Show a snackbar whenever a delete operation fails.
    // Keyed on deleteError so a new snackbar fires even if the same error occurs twice.
    LaunchedEffect(uiState.deleteError) {
        val error = uiState.deleteError ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = context.getString(error.toDeleteErrorMessageRes()),
            duration = SnackbarDuration.Short
        )
        viewModel.onDeleteErrorDismissed()
    }

    LaunchedEffect(uiState.locationState) {
        val locationError =
            (uiState.locationState as? LocationState.Unavailable)?.error ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = context.getString(locationError.toUserMessage()),
            duration = SnackbarDuration.Short
        )

    }

    LocationPermissionHandler(
        onPermissionResult = { granted ->
            if (granted) viewModel.onRetryLocation()
        }
    )

    HomeScreenContent(
        appointments = uiState.displayedAppointments,
        selectedAppointmentId = uiState.selectedAppointment?.id,
        selectedAppointment = uiState.selectedAppointment,
        userLatLng = uiState.userLatLng,
        destinationLatLng = uiState.destinationLatLng,
        routeState = uiState.routeState,
        locationState = uiState.locationState,
        selectedTransportMode = uiState.selectedTransportMode,
        isTransportMenuOpen = uiState.isTransportMenuOpen,
        snackbarHostState = snackbarHostState,
        animateTo = animateTo,
        animateZoom = animateZoom,
        onAnimationConsumed = { animateTo = null },
        onTransportToggle = viewModel::onTransportMenuToggled,
        onTransportSelected = viewModel::onTransportModeSelected,
        onRetryRoute = viewModel::onRetryRoute,
        onAppointmentClick = viewModel::onAppointmentSelected,
        onAppointmentSwiped = viewModel::onAppointmentSwiped,
        onAddAppointmentClick = viewModel::onAddAppointmentClicked
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// Stateless screen — fully previewable and testable
// ─────────────────────────────────────────────────────────────────────────────

/**
 * **Stateless** rendering layer for the Home screen.
 *
 * @param appointments            Filtered list (pending-delete items already excluded).
 * @param selectedAppointmentId   ID used to highlight the active appointment card.
 * @param selectedAppointment     Full object needed by [NextStopOverlay].
 * @param userLatLng              Device location; null while acquiring.
 * @param destinationLatLng       Active appointment's coordinates.
 * @param routeState              Route computation lifecycle state.
 * @param locationState           Device-location acquisition lifecycle state.
 * @param selectedTransportMode   Active transport mode.
 * @param isTransportMenuOpen     Whether the transport-mode picker is expanded.
 * @param snackbarHostState       Created in [HomeScreen]; passed here to host in the Scaffold.
 * @param animateTo               One-shot camera target; caller sets to null after consumption.
 * @param animateZoom             Zoom level for [animateTo].
 * @param onAnimationConsumed     Resets [animateTo] to null.
 * @param onTransportToggle       Expands/collapses the transport-mode picker.
 * @param onTransportSelected     Commits the chosen [TransportMode].
 * @param onRetryRoute            Retries a failed route computation.
 * @param onAppointmentClick      Selects an appointment and animates the map.
 * @param onAppointmentSwiped     Triggers optimistic delete for the swiped item.
 * @param onAddAppointmentClick   FAB action — navigates to create-appointment.
 */
@Composable
fun HomeScreenContent(
    appointments: List<Appointment>,
    selectedAppointmentId: Long?,
    selectedAppointment: Appointment?,
    userLatLng: LatLng?,
    destinationLatLng: LatLng?,
    routeState: RouteState,
    locationState: LocationState,
    selectedTransportMode: TransportMode,
    isTransportMenuOpen: Boolean,
    snackbarHostState: SnackbarHostState,
    animateTo: LatLng?,
    animateZoom: Float,
    onAnimationConsumed: () -> Unit,
    onTransportToggle: () -> Unit,
    onTransportSelected: (TransportMode) -> Unit,
    onRetryRoute: () -> Unit,
    onAppointmentClick: (Appointment) -> Unit,
    onAppointmentSwiped: (Appointment) -> Unit,
    onAddAppointmentClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { HomeTopAppBar() },
        floatingActionButton = { AddAppointmentFab(onClick = onAddAppointmentClick) },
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
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            MapSection(
                userLatLng = userLatLng,
                destinationLatLng = destinationLatLng,
                routeState = routeState,
                locationState = locationState,
                selectedTransportMode = selectedTransportMode,
                isTransportMenuOpen = isTransportMenuOpen,
                selectedAppointment = selectedAppointment,
                animateTo = animateTo,
                animateZoom = animateZoom,
                onAnimationConsumed = onAnimationConsumed,
                onTransportToggle = onTransportToggle,
                onTransportSelected = onTransportSelected,
                onRetryRoute = onRetryRoute,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
            )

            Text(
                text = stringResource(R.string.upcoming_appointments),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(vertical = 12.dp, horizontal = 12.dp)
            )

            AppointmentListSection(
                appointments = appointments,
                selectedAppointmentId = selectedAppointmentId,
                onAppointmentClick = onAppointmentClick,
                onAppointmentSwiped = onAppointmentSwiped,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Top app bar
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeTopAppBar() {
    TopAppBar(
        title = {
            Text(
                text = stringResource(R.string.appointments_title),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.onPrimary
        )
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// Map section
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun MapSection(
    userLatLng: LatLng?,
    destinationLatLng: LatLng?,
    routeState: RouteState,
    locationState: LocationState,
    selectedTransportMode: TransportMode,
    isTransportMenuOpen: Boolean,
    selectedAppointment: Appointment?,
    animateTo: LatLng?,
    animateZoom: Float,
    onAnimationConsumed: () -> Unit,
    onTransportToggle: () -> Unit,
    onTransportSelected: (TransportMode) -> Unit,
    onRetryRoute: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        // Full-screen map with route polyline
        RouteMapComponent(
            modifier            = Modifier.fillMaxSize(),
            userLatLng          = userLatLng,
            destinationLatLng   = destinationLatLng,
            routeState          = routeState,
            animateTo           = animateTo,
            animateZoom         = animateZoom,
            onAnimationConsumed = onAnimationConsumed
        )

        // Route error banner (top of map, animated)
        RouteErrorBanner(
            routeState = routeState,
            onRetry    = onRetryRoute,
            modifier   = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(top = 8.dp)
        )

        val isLoading = routeState is RouteState.Loading
                || locationState is LocationState.Loading

        // Loading spinner while route is being computed
        if (isLoading) {
            CircularProgressIndicator(
                color    = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(40.dp)
            )
        }

        // Transport mode menu (top-right, above error banner)
        TransportModeMenu(
            selectedMode   = selectedTransportMode,
            isMenuOpen     = isTransportMenuOpen,
            onToggle       = onTransportToggle,
            onModeSelected = onTransportSelected,
            modifier       = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
        )

        // Next-stop info card (bottom of map)
        NextStopOverlay(
            appointment = selectedAppointment,
            routeState  = routeState,
            modifier    = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Appointments list
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun AppointmentListSection(
    appointments: List<Appointment>,
    selectedAppointmentId: Long?,
    onAppointmentClick: (Appointment) -> Unit,
    onAppointmentSwiped: (Appointment) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = 96.dp          // space for FAB
        )
    ) {
        if (appointments.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.no_appointments),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
        }

        items(
            items = appointments,
            key = { it.id }
        ) { appointment ->
            SwipeToDeleteContainer(
                onSwiped = { onAppointmentSwiped(appointment) },
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                AppointmentCard(
                    appointment = appointment,
                    isSelected = appointment.id == selectedAppointmentId,
                    onClick = { onAppointmentClick(appointment) }
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Swipe-to-delete container
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun SwipeToDeleteContainer(
    onSwiped: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        positionalThreshold = { totalDistance -> totalDistance * 0.40f }
    )

    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue == SwipeToDismissBoxValue.StartToEnd ||
            dismissState.currentValue == SwipeToDismissBoxValue.EndToStart
        ) {
            onSwiped()
            dismissState.reset()
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = { DeleteBackground(dismissState.dismissDirection) },
        content = { content() }
    )
}

/**
 * Red background revealed while swiping, with a trash icon aligned to the
 * active swipe direction.
 *
 * [direction] is `null` when the item is fully at rest (not being swiped).
 */

@Composable
private fun DeleteBackground(
    direction: SwipeToDismissBoxValue,
    modifier: Modifier = Modifier
) {
    val isActive = direction != SwipeToDismissBoxValue.Settled

    val backgroundColor by animateColorAsState(
        targetValue = if (isActive) MaterialTheme.colorScheme.errorContainer
        else MaterialTheme.colorScheme.surfaceVariant,
        animationSpec = tween(durationMillis = 200),
        label = "deleteBackgroundColor"
    )

    val iconTint by animateColorAsState(
        targetValue = if (isActive) MaterialTheme.colorScheme.onErrorContainer
        else Color.Transparent,
        animationSpec = tween(durationMillis = 200),
        label = "deleteIconTint"
    )

    val iconAlignment = when (direction) {
        SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
        SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
        else -> Alignment.Center
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor, RoundedCornerShape(16.dp))
            .padding(horizontal = 20.dp),
        contentAlignment = iconAlignment
    ) {
        Icon(
            imageVector = ImageVector.vectorResource(R.drawable.delete_24px),
            contentDescription = stringResource(R.string.delete_appointment),
            tint = iconTint,
            modifier = Modifier.size(24.dp)
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// FAB
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun AddAppointmentFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier,
        shape = CircleShape,
        containerColor = MaterialTheme.colorScheme.onBackground,
        contentColor = Color.White,
        elevation = FloatingActionButtonDefaults.elevation(
            defaultElevation = 6.dp
        )
    ) {
        Icon(
            imageVector = ImageVector.vectorResource(R.drawable.add_24px),
            contentDescription = stringResource(R.string.new_appointment),
            modifier = Modifier.size(28.dp)
        )
    }
}

@Preview
@Composable
private fun HomeScreenPreview() {
    AppointmentsTheme {
        HomeScreenContent(
            appointments = emptyList(),
            selectedAppointmentId = null,
            selectedAppointment = null,
            userLatLng = null,
            destinationLatLng = null,
            routeState = RouteState.Idle,
            locationState = LocationState.Available,
            selectedTransportMode = TransportMode.WALKING,
            isTransportMenuOpen = false,
            snackbarHostState = SnackbarHostState(),
            animateTo = null,
            animateZoom = 14f,
            onAnimationConsumed = {},
            onTransportToggle = {},
            onTransportSelected = {},
            onRetryRoute = {},
            onAppointmentClick = {},
            onAppointmentSwiped = {},
            onAddAppointmentClick = {}
        )
    }
}