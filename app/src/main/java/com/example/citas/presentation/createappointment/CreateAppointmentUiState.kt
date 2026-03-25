package com.example.citas.presentation.createappointment

import androidx.annotation.StringRes
import com.example.citas.R
import com.example.citas.domain.error.AppointmentError
import com.example.citas.domain.model.SelectedLocation
import java.time.LocalDate
import java.time.LocalTime

/**
 * Immutable UI state for the Create-Appointment screen.
 *
 * All mutations happen exclusively in [CreateAppointmentViewModel] (UDF).
 *
 * @param title               Current value of the title / client-name field.
 * @param titleError          @StringRes for the inline title error, null when valid.
 * @param selectedDate        Currently selected date for the appointment.
 * @param selectedTime        Currently selected time for the appointment.
 * @param selectedLocation    Location chosen via the map screen, null until set.
 * @param locationError       @StringRes for the inline location error, null when valid.
 * @param isShowingDatePicker Whether the date-picker dialog is open.
 * @param isShowingTimePicker Whether the time-picker dialog is open.
 * @param isSaving            True while the DB insert is in progress.
 * @param appointmentError    Non-null when a DB/runtime error has occurred.
 */
data class CreateAppointmentUiState(
    val title: String = "",
    @param:StringRes val titleError: Int? = null,
    val selectedDate: LocalDate = LocalDate.now(),
    val selectedTime: LocalTime = LocalTime.now().withSecond(0).withNano(0),
    val selectedLocation: SelectedLocation? = null,
    @param:StringRes val locationError: Int? = null,
    val isShowingDatePicker: Boolean = false,
    val isShowingTimePicker: Boolean = false,
    val isSaving: Boolean = false,
    val appointmentError: AppointmentError? = null
) {
    /** True when the save button should be enabled. */
    val canSave: Boolean get() = !isSaving
}

// ── Error → string resource ────────────────────────────────────────────────────

/**
 * Maps an [AppointmentError] to a user-facing string resource ID.
 */
@StringRes
fun AppointmentError.toUserMessageRes(): Int = when (this) {
    AppointmentError.TitleBlank         -> R.string.error_title_blank
    AppointmentError.LocationNotSelected -> R.string.error_location_not_selected
    AppointmentError.DatabaseError      -> R.string.error_database
    is AppointmentError.Unknown         -> R.string.error_unknown
}

// ── One-time events ────────────────────────────────────────────────────────────

/**
 * One-time events emitted by [CreateAppointmentViewModel].
 * Consumed exactly once by the screen; not stored in [CreateAppointmentUiState].
 */
sealed interface CreateAppointmentEvent {

    /** The appointment was persisted successfully — pop the back stack. */
    object AppointmentSaved : CreateAppointmentEvent

    /** The user tapped "Select on Map" — navigate to the SelectLocation screen. */
    object NavigateToSelectLocation : CreateAppointmentEvent
}