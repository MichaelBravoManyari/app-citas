package com.example.citas.presentation.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.citas.domain.model.Location
import com.example.citas.presentation.home.RouteState
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState

/**
 * Full-screen map that renders the current route polyline, origin marker
 * (user location) and destination marker (appointment location).
 *
 * Camera animation is driven externally via [animateTo] so the ViewModel
 * stays in control of camera position without holding Compose state.
 *
 * @param userLatLng            Current device location for the "My Location" dot.
 * @param destinationLatLng     Appointment location for the destination marker.
 * @param routeState            Current route state; polyline rendered on [RouteState.Success].
 * @param animateTo             One-shot camera target; reset by [onAnimationConsumed].
 * @param animateZoom           Zoom level for the camera animation.
 * @param onAnimationConsumed   Callback to reset [animateTo] after the animation fires.
 */
@Composable
fun RouteMapComponent(
    modifier: Modifier = Modifier,
    userLatLng: LatLng?,
    destinationLatLng: LatLng?,
    routeState: RouteState,
    animateTo: LatLng?,
    animateZoom: Float = 14f,
    onAnimationConsumed: () -> Unit
) {
    val initialPosition = userLatLng ?: LatLng(-12.122486, -77.031354)
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(initialPosition, 14f)
    }

    // Consume the one-time camera animation event
    LaunchedEffect(animateTo) {
        if (animateTo != null) {
            cameraPositionState.animate(
                update = CameraUpdateFactory.newLatLngZoom(animateTo, animateZoom),
                durationMs = 700
            )
            onAnimationConsumed()
        }
    }

    // When a successful route is computed, fit the camera to show the entire route
    val routePoints = (routeState as? RouteState.Success)?.routeInfo?.polylinePoints?.toLatLng()
    LaunchedEffect(routePoints) {
        if (!routePoints.isNullOrEmpty()) {
            val boundsBuilder = LatLngBounds.Builder()
            routePoints.forEach { boundsBuilder.include(it) }
            userLatLng?.let { boundsBuilder.include(it) }
            destinationLatLng?.let { boundsBuilder.include(it) }
            val bounds = boundsBuilder.build()
            cameraPositionState.animate(
                update = CameraUpdateFactory.newLatLngBounds(bounds, 120),
                durationMs = 800
            )
        }
    }

    GoogleMap(
        modifier = modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState,
        properties = MapProperties(
            isMyLocationEnabled = userLatLng != null,
            mapType = MapType.NORMAL,
            isBuildingEnabled = true
        ),
        uiSettings = MapUiSettings(
            myLocationButtonEnabled = false,
            zoomControlsEnabled = false,
            mapToolbarEnabled = false,
            compassEnabled = true
        )
    ) {
        // ── Route polyline ────────────────────────────────────────────────────
        if (routeState is RouteState.Success) {
            Polyline(
                points = routeState.routeInfo.polylinePoints.toLatLng(),
                color = MaterialTheme.colorScheme.secondary,
                width = 12f,
                geodesic = true,
                zIndex = 1f
            )
        }

        // ── Destination marker ────────────────────────────────────────────────
        destinationLatLng?.let { dest ->
            Marker(
                state = MarkerState(position = dest),
                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE),
                title = stringResource(com.example.citas.R.string.appointment_here),
                zIndex = 2f
            )
        }
    }
}

private fun List<Location>.toLatLng() = map { LatLng(it.latitude, it.longitude) }