package com.example.citas.presentation.createappointment

import android.annotation.SuppressLint
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.citas.R
import com.example.citas.domain.model.SelectedLocation
import com.example.citas.presentation.components.MapComponent
import com.example.citas.presentation.theme.AppointmentsTheme
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.flow.collectLatest
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// ─────────────────────────────────────────────────────────────────────────────
// Stateful screen — entry point wired by the NavGraph
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Screen for creating a new appointment.
 *
 * Collects [CreateAppointmentUiState] from [CreateAppointmentViewModel] and
 * delegates every user interaction back to the ViewModel (UDF pattern).
 */
@SuppressLint("LocalContextGetResourceValueCall")
@Composable
fun CreateAppointmentScreen(
    onNavigateBack: () -> Unit,
    onNavigateToSelectLocation: () -> Unit,
    selectedLocation: SelectedLocation? = null,
    viewModel: CreateAppointmentViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(selectedLocation) {
        if (selectedLocation != null) {
            viewModel.selectedLocation(selectedLocation)
        }
    }

    // ── One-time events ───────────────────────────────────────────────────────
    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            when (event) {
                CreateAppointmentEvent.AppointmentSaved -> onNavigateBack()
                CreateAppointmentEvent.NavigateToSelectLocation -> onNavigateToSelectLocation()
            }
        }
    }

    // ── Snackbar: DB / runtime errors ─────────────────────────────────────────
    LaunchedEffect(uiState.appointmentError) {
        val error = uiState.appointmentError ?: return@LaunchedEffect

        val message = context.getString(error.toUserMessageRes())
        val actionLabel = context.getString(R.string.retry).takeIf { error.isRetryable }

        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = actionLabel,
            duration = if (error.isRetryable) SnackbarDuration.Long
            else SnackbarDuration.Short,
            withDismissAction = true
        )
        when (result) {
            SnackbarResult.ActionPerformed -> viewModel.onRetry()
            SnackbarResult.Dismissed -> viewModel.onErrorDismissed()
        }
    }

    CreateAppointmentScreenContent(
        title = uiState.title,
        titleError = uiState.titleError,
        selectedDate = uiState.selectedDate,
        selectedTime = uiState.selectedTime,
        selectedLocation = uiState.selectedLocation,
        locationError = uiState.locationError,
        isShowingDatePicker = uiState.isShowingDatePicker,
        isShowingTimePicker = uiState.isShowingTimePicker,
        isSaving = uiState.isSaving,
        canSave = uiState.canSave,
        snackbarHostState = snackbarHostState,
        onTitleChanged = viewModel::onTitleChanged,
        onChangeDateClick = viewModel::onChangeDateClicked,
        onDateSelected = viewModel::onDateSelected,
        onDatePickerDismissed = viewModel::onDatePickerDismissed,
        onSetTimeClick = viewModel::onSetTimeClicked,
        onTimeSelected = viewModel::onTimeSelected,
        onTimePickerDismissed = viewModel::onTimePickerDismissed,
        onSelectOnMapClicked = viewModel::onSelectOnMapClicked,
        onSaveClick = viewModel::onSaveClicked,
        onNavigateBack = onNavigateBack
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// Stateless screen — fully previewable and testable
// ─────────────────────────────────────────────────────────────────────────────

/**
 * **Stateless** rendering layer for the Create Appointment screen.
 *
 * All state is received as parameters; all interactions are delegated through
 * callbacks. This composable has zero knowledge of ViewModels or Android APIs.
 *
 * @param title                 Current value of the client/purpose field.
 * @param titleError            @StringRes for the inline title validation error; null when valid.
 * @param selectedDate          Currently selected appointment date.
 * @param selectedTime          Currently selected appointment time.
 * @param selectedLocation      Location picked on the map; null until the user selects one.
 * @param locationError         @StringRes for the inline location validation error; null when valid.
 * @param isShowingDatePicker   Whether the Material 3 date-picker dialog is open.
 * @param isShowingTimePicker   Whether the time-picker dialog is open.
 * @param isSaving              True while the Room insert is in-flight (shows progress in the button).
 * @param canSave               Controls whether the Save button is enabled.
 * @param snackbarHostState     Created by [CreateAppointmentScreen]; passed here for Scaffold hosting.
 * @param onTitleChanged        Dispatched on every keystroke in the title field.
 * @param onChangeDateClick     Opens the date-picker dialog.
 * @param onDateSelected        Commits the user's date selection and closes the picker.
 * @param onDatePickerDismissed Closes the date-picker without committing.
 * @param onSetTimeClick        Opens the time-picker dialog.
 * @param onTimeSelected        Commits the user's time selection and closes the picker.
 * @param onTimePickerDismissed Closes the time-picker without committing.
 * @param onSelectOnMapClicked  Navigates to the select-location screen.
 * @param onSaveClick           Submits the form for validation + persistence.
 * @param onNavigateBack        Back-navigation for the top-bar arrow and on save success.
 */
@Composable
fun CreateAppointmentScreenContent(
    title: String,
    @StringRes titleError: Int?,
    selectedDate: LocalDate,
    selectedTime: LocalTime,
    selectedLocation: SelectedLocation?,
    @StringRes locationError: Int?,
    isShowingDatePicker: Boolean,
    isShowingTimePicker: Boolean,
    isSaving: Boolean,
    canSave: Boolean,
    snackbarHostState: SnackbarHostState,
    onTitleChanged: (String) -> Unit,
    onChangeDateClick: () -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onDatePickerDismissed: () -> Unit,
    onSetTimeClick: () -> Unit,
    onTimeSelected: (LocalTime) -> Unit,
    onTimePickerDismissed: () -> Unit,
    onSelectOnMapClicked: () -> Unit,
    onSaveClick: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    // ── Dialogs (rendered outside the Scaffold so they float above everything) ─
    if (isShowingDatePicker) {
        AppointmentDatePickerDialog(
            initialDate = selectedDate,
            onDateSelected = onDateSelected,
            onDismiss = onDatePickerDismissed
        )
    }

    if (isShowingTimePicker) {
        AppointmentTimePickerDialog(
            initialHour = selectedTime.hour,
            initialMinute = selectedTime.minute,
            onTimeSelected = onTimeSelected,
            onDismiss = onTimePickerDismissed
        )
    }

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
            CreateAppointmentTopBar(onNavigateBack = onNavigateBack)
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 96.dp)   // clear fixed Save button
            ) {
                Spacer(Modifier.height(16.dp))

                TitleField(
                    value = title,
                    errorRes = titleError,
                    onValueChange = onTitleChanged
                )

                Spacer(Modifier.height(24.dp))

                DateSection(
                    date = selectedDate,
                    onChangeDateClick = onChangeDateClick
                )

                Spacer(Modifier.height(16.dp))

                TimeSection(
                    time = selectedTime,
                    onSetTimeClick = onSetTimeClick
                )

                Spacer(Modifier.height(24.dp))

                AddressSection(
                    selectedLocation = selectedLocation,
                    locationErrorRes = locationError,
                    onSelectOnMapClicked = onSelectOnMapClicked
                )
            }

            SaveButton(
                isSaving = isSaving,
                canSave = canSave,
                onSaveClick = onSaveClick,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .fillMaxWidth()
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Private sub-composables
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateAppointmentTopBar(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    TopAppBar(
        modifier = modifier,
        title = {
            Text(
                text = stringResource(R.string.new_appointment),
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

/** "Client or Purpose" text field with inline validation error. */
@Composable
private fun TitleField(
    value: String,
    @StringRes errorRes: Int?,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = {
            Text(
                stringResource(R.string.hint_client_or_purpose),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        label = { Text(stringResource(R.string.label_client_or_purpose)) },
        trailingIcon = {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.person_24px),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        isError = errorRes != null,
        supportingText = errorRes?.let { res ->
            { Text(stringResource(res), color = MaterialTheme.colorScheme.error) }
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline
        )
    )
}

/** DATE section card: icon, label, formatted date, "Change Date" button. */
@Composable
private fun DateSection(
    date: LocalDate,
    onChangeDateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formattedDate = remember(date) {
        date.format(DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.getDefault()))
    }

    SectionCard(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.calendar_month_24px),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = stringResource(R.string.label_date),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(Modifier.height(4.dp))

        Text(
            text = formattedDate,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = onChangeDateClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = stringResource(R.string.action_change_date),
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

/** TIME section card: icon, label, formatted time, "Set Time" button. */
@Composable
private fun TimeSection(
    time: LocalTime,
    onSetTimeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formattedTime = remember(time) {
        time.format(DateTimeFormatter.ofPattern("hh:mm a", Locale.getDefault()))
    }

    SectionCard(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.schedule_24px),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = stringResource(R.string.label_time),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(Modifier.height(4.dp))

        Text(
            text = formattedTime,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = onSetTimeClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.tertiary
            )
        ) {
            Text(stringResource(R.string.action_set_time))
        }
    }
}

/**
 * "Appointment Address" section: label, map preview (or placeholder),
 * address lines, "Select on Map" button, and an optional inline error.
 */
@Composable
private fun AddressSection(
    selectedLocation: SelectedLocation?,
    @StringRes locationErrorRes: Int?,
    onSelectOnMapClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.label_appointment_address),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))

        val cardBorderColor = if (locationErrorRes != null) MaterialTheme.colorScheme.error
        else MaterialTheme.colorScheme.outlineVariant

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, cardBorderColor, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
        ) {
            MiniMapPreview(
                location = selectedLocation,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
            )

            if (selectedLocation != null) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        text = selectedLocation.neighborhood,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = selectedLocation.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedButton(
                onClick = onSelectOnMapClicked,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(
                        bottom = 16.dp,
                        top = if (selectedLocation == null) 16.dp else 0.dp
                    ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.location_on_24px),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.size(8.dp))
                Text(stringResource(R.string.action_select_on_map))
            }
        }

        if (locationErrorRes != null) {
            Text(
                text = stringResource(locationErrorRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
            )
        }
    }
}

/** Primary "Save Appointment" button. Shows a loading state while [isSaving]. */
@Composable
private fun SaveButton(
    isSaving: Boolean,
    canSave: Boolean,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onSaveClick,
        enabled = canSave,
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
            disabledContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f)
        )
    ) {
        if (isSaving) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp
            )
        } else {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.check_circle_24px),
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.size(8.dp))
            Text(
                text = stringResource(R.string.action_save_appointment),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Mini Google Map preview (non-interactive)
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Displays a non-interactive Google Map centered on [location] with a marker.
 * When [location] is null, shows a neutral placeholder surface.
 */
@Composable
private fun MiniMapPreview(
    location: SelectedLocation?,
    modifier: Modifier = Modifier
) {
    if (location != null) {
        val markerLatLng = LatLng(
            location.coordinates.latitude,
            location.coordinates.longitude
        )

        MapComponent(
            modifier = modifier,
            markerPosition = markerLatLng,
            userLatLng = null,      // no "my location" dot in preview
            animateTo = markerLatLng,
            animateZoom = 15f,
            onAnimationConsumed = {},        // nothing to consume
            onMapClick = {}         // read-only: taps are no-ops
        )
    } else {
        // Neutral placeholder when no location is selected
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.location_on_24px),
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.hint_no_location_selected),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Date / Time picker dialogs
// ─────────────────────────────────────────────────────────────────────────────

/** Material 3 date-picker dialog pre-filled with [initialDate]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppointmentDatePickerDialog(
    initialDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val initialMillis = initialDate
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()

    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val picked = Instant.ofEpochMilli(millis)
                            .atZone(ZoneId.of("UTC"))
                            .toLocalDate()
                        onDateSelected(picked)
                    } ?: onDismiss()
                }
            ) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

/**
 * Time-picker dialog wrapping the Material 3 [TimePicker] component.
 * There is no built-in [androidx.compose.material3.TimePickerDialog] in M3, so we use [Dialog] + [TimePicker].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppointmentTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onTimeSelected: (LocalTime) -> Unit,
    onDismiss: () -> Unit
) {
    val timePickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = false
    )

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.label_select_time),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp)
            )

            TimePicker(state = timePickerState)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
                TextButton(
                    onClick = {
                        onTimeSelected(
                            LocalTime.of(
                                timePickerState.hour,
                                timePickerState.minute
                            )
                        )
                    }
                ) {
                    Text(stringResource(R.string.ok))
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Section card wrapper
// ─────────────────────────────────────────────────────────────────────────────

/** Shared outlined card container used by the DATE and TIME sections. */
@Composable
private fun SectionCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(16.dp)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp)
    ) {
        content()
    }
}

@Preview
@Composable
private fun CreateAppointmentScreenPreview() {
    AppointmentsTheme {
        CreateAppointmentScreenContent(
            title = "Citas",
            titleError = null,
            selectedDate = LocalDate.now(),
            selectedTime = LocalTime.now(),
            selectedLocation = null,
            locationError = null,
            isShowingDatePicker = false,
            isShowingTimePicker = false,
            isSaving = false,
            canSave = true,
            onNavigateBack = {},
            onDatePickerDismissed = {},
            onTimePickerDismissed = {},
            onTitleChanged = {},
            onChangeDateClick = {},
            onDateSelected = {},
            onSetTimeClick = {},
            onTimeSelected = {},
            onSelectOnMapClicked = {},
            snackbarHostState = SnackbarHostState(),
            onSaveClick = {}
        )
    }
}
