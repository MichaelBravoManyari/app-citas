package com.example.citas.presentation.selectlocation.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.citas.domain.model.Location
import com.example.citas.domain.model.LocationSearchResult
import com.example.citas.domain.model.SelectedLocation
import com.example.citas.presentation.components.SearchBarComponent
import com.example.citas.presentation.components.SelectedLocationCard
import com.example.citas.presentation.theme.AppointmentsTheme

// ─────────────────────────────────────────────────────────────────────────────
// SelectedLocationCard previews
// ─────────────────────────────────────────────────────────────────────────────

@Preview(name = "Card – With location + distance", showBackground = true, widthDp = 390)
@Composable
private fun SelectedLocationCardWithDistancePreview() {
    AppointmentsTheme {
        SelectedLocationCard(
            selectedLocation = SelectedLocation(
                coordinates    = Location(-40.7488, -74.0025),
                address        = "Manhattan, New York, NY 10012",
                neighborhood   = "Greenwich Village"
            ),
            isLoadingGeocode = false,
            canConfirm       = true,
            onConfirmClick   = {}
        )
    }
}

@Preview(name = "Card – No distance chip", showBackground = true, widthDp = 390)
@Composable
private fun SelectedLocationCardNoDistancePreview() {
    AppointmentsTheme {
        SelectedLocationCard(
            selectedLocation = SelectedLocation(
                coordinates  = Location(-12.0464, -77.0428),
                address      = "Miraflores, Lima, Lima 15074",
                neighborhood = "Miraflores"
            ),
            isLoadingGeocode = false,
            canConfirm       = true,
            onConfirmClick   = {}
        )
    }
}

@Preview(name = "Card – Loading geocode", showBackground = true, widthDp = 390)
@Composable
private fun SelectedLocationCardLoadingPreview() {
    AppointmentsTheme {
        SelectedLocationCard(
            selectedLocation = null,
            isLoadingGeocode = true,
            canConfirm       = false,
            onConfirmClick   = {}
        )
    }
}

@Preview(name = "Card – Nothing selected (hidden)", showBackground = true, widthDp = 390)
@Composable
private fun SelectedLocationCardHiddenPreview() {
    AppointmentsTheme {
        SelectedLocationCard(
            selectedLocation = null,
            isLoadingGeocode = false,
            canConfirm       = false,
            onConfirmClick   = {}
        )
    }
}

@Preview(name = "Card – Dark theme", showBackground = true, widthDp = 390, uiMode = 0x21)
@Composable
private fun SelectedLocationCardDarkPreview() {
    AppointmentsTheme(darkTheme = true) {
        SelectedLocationCard(
            selectedLocation = SelectedLocation(
                coordinates    = Location(-40.7488, -74.0025),
                address        = "Manhattan, New York, NY 10012",
                neighborhood   = "Greenwich Village"
            ),
            isLoadingGeocode = false,
            canConfirm       = true,
            onConfirmClick   = {}
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// SearchBarComponent previews
// ─────────────────────────────────────────────────────────────────────────────

@Preview(name = "SearchBar – Idle", showBackground = true, widthDp = 390)
@Composable
private fun SearchBarIdlePreview() {
    AppointmentsTheme {
        SearchBarComponent(
            query             = "",
            searchResults     = emptyList(),
            isSearchActive    = false,
            isLoadingSearch   = false,
            onQueryChanged    = {},
            onSearchActivated = {},
            onSearchDismissed = {},
            onResultSelected  = {},
            onMyLocationClicked = {},
            modifier          = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        )
    }
}

@Preview(name = "SearchBar – With results", showBackground = true, widthDp = 390)
@Composable
private fun SearchBarWithResultsPreview() {
    AppointmentsTheme {
        SearchBarComponent(
            query          = "Greenwich",
            searchResults  = listOf(
                LocationSearchResult("1", "Greenwich Village", "Manhattan, New York, NY 10012"),
                LocationSearchResult("2", "Greenwich, CT", "Greenwich, Connecticut, USA"),
                LocationSearchResult("3", "Greenwich Park", "London, SE10 8QY, UK")
            ),
            isSearchActive    = true,
            isLoadingSearch   = false,
            onQueryChanged    = {},
            onSearchActivated = {},
            onSearchDismissed = {},
            onResultSelected  = {},
            onMyLocationClicked = {},
            modifier          = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        )
    }
}

@Preview(name = "SearchBar – Loading", showBackground = true, widthDp = 390)
@Composable
private fun SearchBarLoadingPreview() {
    AppointmentsTheme {
        SearchBarComponent(
            query             = "Times Sq",
            searchResults     = emptyList(),
            isSearchActive    = true,
            isLoadingSearch   = true,
            onQueryChanged    = {},
            onSearchActivated = {},
            onSearchDismissed = {},
            onResultSelected  = {},
            onMyLocationClicked = {},
            modifier          = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        )
    }
}

@Preview(name = "SearchBar – Dark theme", showBackground = true, widthDp = 390, uiMode = 0x21)
@Composable
private fun SearchBarDarkPreview() {
    AppointmentsTheme(darkTheme = true) {
        SearchBarComponent(
            query          = "Central Park",
            searchResults  = listOf(
                LocationSearchResult("1", "Central Park", "New York, NY, USA"),
                LocationSearchResult("2", "Central Park West", "Manhattan, New York, NY 10023")
            ),
            isSearchActive    = true,
            isLoadingSearch   = false,
            onQueryChanged    = {},
            onSearchActivated = {},
            onSearchDismissed = {},
            onResultSelected  = {},
            onMyLocationClicked = {},
            modifier          = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Full-screen composite preview (mocked — no real map rendered in preview)
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Simulates the full SelectLocation screen layout using a placeholder Box
 * in place of the live Google Maps (which cannot render in Android Studio previews).
 */
@Preview(
    name        = "SelectLocation – Full screen (mocked map)",
    showBackground = true,
    widthDp     = 390,
    heightDp    = 844
)
@Composable
private fun SelectLocationFullPreview() {
    AppointmentsTheme {
        Box(modifier = Modifier.fillMaxSize()) {

            // ── Placeholder for GoogleMap ──────────────────────────────────
            androidx.compose.foundation.layout.Spacer(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        Modifier.background(
                            androidx.compose.ui.graphics.Color(0xFFD4E3C0)
                        )
                    )
            )

            // ── Search bar overlay ────────────────────────────────────────
            SearchBarComponent(
                query             = "",
                searchResults     = emptyList(),
                isSearchActive    = false,
                isLoadingSearch   = false,
                onQueryChanged    = {},
                onSearchActivated = {},
                onSearchDismissed = {},
                onResultSelected  = {},
                onMyLocationClicked = {},
                modifier          = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 64.dp)
            )

            // ── "Set Appointment Here" button ─────────────────────────────
            androidx.compose.material3.Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(50.dp),
                color = androidx.compose.ui.graphics.Color(0xFF0A1628),
                shadowElevation = 8.dp,
                modifier = Modifier.align(Alignment.Center)
            ) {
                androidx.compose.material3.Text(
                    text     = "Set Appointment Here",
                    color    = androidx.compose.ui.graphics.Color.White,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    style    = androidx.compose.material3.MaterialTheme.typography.labelLarge
                )
            }

            // ── Bottom card ───────────────────────────────────────────────
            SelectedLocationCard(
                selectedLocation = SelectedLocation(
                    coordinates    = Location(-40.7488, -74.0025),
                    address        = "Manhattan, New York, NY 10012",
                    neighborhood   = "Greenwich Village"
                ),
                isLoadingGeocode = false,
                canConfirm       = true,
                onConfirmClick   = {},
                modifier         = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}