package com.example.citas.presentation.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.citas.R
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.accompanist.permissions.shouldShowRationale

/**
 * Handles the full runtime location permission lifecycle:
 *
 * 1. On first composition: silently requests COARSE + FINE location.
 * 2. If denied and rationale should be shown: presents a bottom-sheet
 *    explaining why location improves the experience.
 * 3. If permanently denied (user chose "Don't ask again"):
 *    shows a settings-redirect bottom sheet.
 * 4. Calls [onPermissionResult] with the final outcome.
 *
 * @param onPermissionResult   Called with `true` if at least COARSE location
 *                             is granted, `false` otherwise.
 */
@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LocationPermissionHandler(
    onPermissionResult: (granted: Boolean) -> Unit
) {
    val locationPermissions = rememberMultiplePermissionsState(
        permissions = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    )

    var showRationaleSheet by remember { mutableStateOf(false) }
    var showPermanentDenySheet by remember { mutableStateOf(false) }

    // Single entry point for permission evaluation
    LaunchedEffect(
        locationPermissions.allPermissionsGranted,
        locationPermissions.permissions.map { it.status }
    ) {
        val granted = locationPermissions.permissions.any { it.status.isGranted }

        when {
            granted -> {
                onPermissionResult(true)
            }

            locationPermissions.permissions.any { it.status.shouldShowRationale } -> {
                showRationaleSheet = true
            }

            !locationPermissions.shouldShowRationale -> {
                // Either first-time or permanently denied
                if (locationPermissions.permissions.none { it.status.isGranted }) {
                    locationPermissions.launchMultiplePermissionRequest()
                }
            }

            else -> {
                // Permanently denied
                showPermanentDenySheet = true
            }
        }
    }

    // ── Rationale bottom sheet ────────────────────────────────────────────────
    if (showRationaleSheet) {
        PermissionBottomSheet(
            title = stringResource(R.string.enable_location),
            description = stringResource(R.string.location_permission_rationale),
            primaryLabel = stringResource(R.string.allow_location),
            secondaryLabel = stringResource(R.string.continue_without_location),
            onPrimary = {
                locationPermissions.launchMultiplePermissionRequest()
            },
            onSecondary = {
                showRationaleSheet = false
                showPermanentDenySheet = true
                onPermissionResult(false)
            },
            onDismiss = {
                showRationaleSheet = false
                onPermissionResult(false)
            }
        )
    }

    // ── Permanently denied — redirect to Settings ─────────────────────────────
    if (showPermanentDenySheet) {
        val settingsLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartActivityForResult()
        ) {
            // Re-check permissions after returning
            val granted = locationPermissions.permissions.any { it.status.isGranted }

            if (granted) {
                onPermissionResult(true)
            } else {
                onPermissionResult(false)
            }

            showPermanentDenySheet = false
        }

        PermissionBottomSheet(
            title = stringResource(R.string.location_permission_blocked_title),
            description = stringResource(R.string.location_permission_blocked_description),
            primaryLabel = stringResource(R.string.open_settings_label),
            secondaryLabel = stringResource(R.string.continue_without_location),
            onPrimary = {
                val intent = android.content.Intent(
                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.fromParts("package", "com.example.citas", null)
                )
                settingsLauncher.launch(intent)
            },
            onSecondary = {
                showPermanentDenySheet = false
                onPermissionResult(false)
            },
            onDismiss = {
                showPermanentDenySheet = false
                onPermissionResult(false)
            }
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Reusable permission explanation bottom sheet
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PermissionBottomSheet(
    title: String,
    description: String,
    primaryLabel: String,
    secondaryLabel: String,
    onPrimary: () -> Unit,
    onSecondary: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.location_on_24px),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onPrimary,
                shape = RoundedCornerShape(50.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF0A1628)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = primaryLabel,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            OutlinedButton(
                onClick = onSecondary,
                shape = RoundedCornerShape(50.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = secondaryLabel,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}