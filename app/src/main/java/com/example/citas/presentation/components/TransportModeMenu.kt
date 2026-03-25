package com.example.citas.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import com.example.citas.R
import com.example.citas.domain.model.TransportMode

/**
 * Floating transport-mode selector rendered as a vertical card on the map.
 *
 * @param selectedMode          Currently active transport mode.
 * @param isMenuOpen            Whether the mode-list panel is expanded.
 * @param onToggle              Called when the trigger button is tapped.
 * @param onModeSelected        Called with the tapped [TransportMode].
 */
@Composable
fun TransportModeMenu(
    selectedMode: TransportMode,
    isMenuOpen: Boolean,
    onToggle: () -> Unit,
    onModeSelected: (TransportMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // ── Trigger button (always visible) ──────────────────────────────────
        TransportIconButton(
            iconRes = selectedMode.iconRes(),
            onClick = onToggle
        )

        // ── Expanded mode options ─────────────────────────────────────────────
        AnimatedVisibility(
            visible = isMenuOpen,
            enter = fadeIn(tween(200)) + slideInVertically(tween(200)) { -it / 2 },
            exit = fadeOut(tween(150)) + slideOutVertically(tween(150)) { -it / 2 }
        ) {
            TransportModeDropdown(
                modes = ALL_TRANSPORT_MODES.filter { it != selectedMode },
                onModeSelected = onModeSelected
            )
//            Surface(
//                modifier = Modifier
//                    .padding(top = 8.dp)
//                    .shadow(8.dp, RoundedCornerShape(16.dp)),
//                shape = RoundedCornerShape(16.dp),
//                color = MaterialTheme.colorScheme.onSecondary
//            ) {
//                Column(modifier = Modifier.padding(vertical = 8.dp)) {
//                    // Only show the non-walking modes in the expanded list
//                    listOf(
//                        TransportMode.DRIVING,
//                        TransportMode.TWO_WHEELER,
//                        TransportMode.BICYCLE,
//                        TransportMode.WALKING
//                    ).filter { it != selectedMode }.forEach { mode ->
//                        TransportModeRow(
//                            mode = mode,
//                            onClick = { onModeSelected(mode) }
//                        )
//                    }
//                }
//            }
        }
    }
}

@Composable
private fun TransportModeDropdown(
    modes: List<TransportMode>,
    onModeSelected: (TransportMode) -> Unit
) {
    Surface(
        modifier = Modifier
            .padding(top = 8.dp)
            .shadow(8.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            modes.forEach { mode ->
                TransportModeRow(
                    mode = mode,
                    onClick = { onModeSelected(mode) }
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun TransportIconButton(
    iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        tonalElevation = 3.dp,
        modifier = modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = ImageVector.vectorResource(iconRes),
                contentDescription = stringResource(R.string.toggle_transport_menu),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun TransportModeRow(
    mode: TransportMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = ImageVector.vectorResource(mode.iconRes()),
            contentDescription = stringResource(mode.labelRes()),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )

        Spacer(Modifier.width(12.dp))

        Text(
            text = stringResource(mode.labelRes()),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun TransportMode.iconRes(): Int = when (this) {
    TransportMode.WALKING -> R.drawable.directions_walk_24px
    TransportMode.DRIVING -> R.drawable.directions_car_24px
    TransportMode.TWO_WHEELER -> R.drawable.directions_bike_24px
    TransportMode.BICYCLE -> R.drawable.pedal_bike_24px
}

@Composable
private fun TransportMode.labelRes(): Int = when (this) {
    TransportMode.WALKING -> R.string.transport_walking
    TransportMode.DRIVING -> R.string.transport_driving
    TransportMode.TWO_WHEELER -> R.string.transport_two_wheeler
    TransportMode.BICYCLE -> R.string.transport_bicycle
}

private val ALL_TRANSPORT_MODES = listOf(
    TransportMode.DRIVING,
    TransportMode.TWO_WHEELER,
    TransportMode.BICYCLE,
    TransportMode.WALKING
)