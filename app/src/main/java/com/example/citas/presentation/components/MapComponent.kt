package com.example.citas.presentation.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.citas.R
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState

/**
 * Full-screen Google Map composable.
 *
 * @param markerPosition    Current marker placement (null = no marker).
 * @param userLatLng        User's current location for the My Location dot.
 * @param animateTo         When non-null, the camera animates to this position.
 *                          Must be reset to null by the caller after consumption.
 * @param onMapClick        Callback when the user taps the map.
 */
@Composable
fun MapComponent(
    modifier: Modifier = Modifier,
    markerPosition: LatLng?,
    userLatLng: LatLng?,
    animateTo: LatLng?,
    animateZoom: Float = 15f,
    onAnimationConsumed: () -> Unit,
    onMapClick: (LatLng) -> Unit
) {
    val initialPosition = userLatLng ?: LatLng(-12.122486, -77.031354)
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(initialPosition, 14f)
    }

    // Consume the one-time camera animation event from the ViewModel.
    LaunchedEffect(animateTo) {
        if (animateTo != null) {
            cameraPositionState.animate(
                update   = CameraUpdateFactory.newLatLngZoom(animateTo, animateZoom),
                durationMs = 700
            )
            onAnimationConsumed()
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
            myLocationButtonEnabled = false, // custom button in the search bar
            zoomControlsEnabled     = false,
            mapToolbarEnabled       = false,
            compassEnabled          = true
        ),
        onMapClick = onMapClick
    ) {
        // Single marker — always replaced, never stacked.
        markerPosition?.let { position ->
            Marker(
                state = MarkerState(position = position),
                icon  = BitmapDescriptorFactory.defaultMarker(
                    BitmapDescriptorFactory.HUE_AZURE
                ),
                title = stringResource(R.string.appointment_here),
                zIndex = 1f
            )
        }
    }
}
