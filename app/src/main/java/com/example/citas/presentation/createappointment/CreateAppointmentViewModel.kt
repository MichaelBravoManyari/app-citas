package com.example.citas.presentation.createappointment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.citas.domain.error.AppointmentError
import com.example.citas.domain.error.toAppointmentError
import com.example.citas.domain.model.SelectedLocation
import com.example.citas.domain.usecase.CreateAppointmentUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import com.example.citas.R

/**
 * ViewModel for the "New Appointment" screen.
 *
 * Responsibilities
 * ─────────────────
 * • Expose [CreateAppointmentUiState] as a [StateFlow] (single source of truth).
 * • Emit one-time [CreateAppointmentEvent]s via a [Channel].
 * • Delegate persistence + validation to [CreateAppointmentUseCase].
 * • Map typed [AppointmentError] values to UI-readable state.
 */
@HiltViewModel
class CreateAppointmentViewModel @Inject constructor(
    private val createAppointmentUseCase: CreateAppointmentUseCase
) : ViewModel() {

    // ── State ─────────────────────────────────────────────────────────────────

    private val _uiState = MutableStateFlow(CreateAppointmentUiState())
    val uiState: StateFlow<CreateAppointmentUiState> = _uiState.asStateFlow()

    // ── One-time events ───────────────────────────────────────────────────────

    private val _events = Channel<CreateAppointmentEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    // ── Pending retry action ──────────────────────────────────────────────────

    /**
     * Stores the last save attempt so [onRetry] can replay it.
     * Non-null only while [CreateAppointmentUiState.appointmentError] is set
     * and [AppointmentError.isRetryable] is true.
     */
    private var pendingRetryAction: (() -> Unit)? = null

    // ── Public intent handlers ────────────────────────────────────────────────

    fun onTitleChanged(value: String) {
        //savedStateHandle.set(KEY_TITLE, value)   // persist so saveState captures it
        _uiState.update { it.copy(title = value, titleError = null) }
    }

    // ── Date ──────────────────────────────────────────────────────────────────

    fun onChangeDateClicked() {
        _uiState.update { it.copy(isShowingDatePicker = true) }
    }

    fun onDateSelected(date: LocalDate) {
        //savedStateHandle.set(KEY_DATE, date.toString())
        _uiState.update { it.copy(selectedDate = date, isShowingDatePicker = false) }
    }

    fun onDatePickerDismissed() {
        _uiState.update { it.copy(isShowingDatePicker = false) }
    }

    // ── Time ──────────────────────────────────────────────────────────────────

    fun onSetTimeClicked() {
        _uiState.update { it.copy(isShowingTimePicker = true) }
    }

    fun onTimeSelected(time: LocalTime) {
        //savedStateHandle.set(KEY_TIME, time.toString())
        _uiState.update { it.copy(selectedTime = time, isShowingTimePicker = false) }
    }

    fun onTimePickerDismissed() {
        _uiState.update { it.copy(isShowingTimePicker = false) }
    }

    // ── Location ──────────────────────────────────────────────────────────────

    fun onSelectOnMapClicked() {
        viewModelScope.launch {
            _events.send(CreateAppointmentEvent.NavigateToSelectLocation)
        }
    }

    fun selectedLocation(selectedLocation: SelectedLocation) {
        _uiState.update {
            it.copy(selectedLocation = selectedLocation, locationError = null)
        }
    }

    // ── Save ──────────────────────────────────────────────────────────────────

    fun onSaveClicked() {
        executeSave()
    }

    /**
     * Retries the last failed save operation.
     * No-op if no retry action is stored (non-retryable error or already dismissed).
     */
    fun onRetry() {
        val action = pendingRetryAction ?: return
        onErrorDismissed()
        action()
    }

    /** Clears the snackbar error after it has been shown or dismissed. */
    fun onErrorDismissed() {
        _uiState.update { it.copy(appointmentError = null) }
        pendingRetryAction = null
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    /**
     * Runs the full save pipeline:
     *   validate → call use case → react to Result.
     *
     * Extracted into a named function so [onRetry] can replay it without
     * duplicating logic.
     */
    private fun executeSave() {
        val state = _uiState.value
        _uiState.update { it.copy(isSaving = true, appointmentError = null) }

        viewModelScope.launch {
            createAppointmentUseCase(
                title             = state.title,
                date              = state.selectedDate,
                time              = state.selectedTime,
                selectedLocation  = state.selectedLocation
            ).onSuccess {
                _uiState.update { it.copy(isSaving = false) }
                _events.send(CreateAppointmentEvent.AppointmentSaved)

            }.onFailure { throwable ->
                val error = throwable.toAppointmentError()
                _uiState.update { it.copy(isSaving = false) }
                handleError(error)
            }
        }
    }

    /**
     * Routes an [AppointmentError] to either a field-level inline error or
     * a snackbar-level error depending on its [AppointmentError.isFieldError] flag.
     */
    private fun handleError(error: AppointmentError) {
        // ── Inline field errors ───────────────────────────────────────────
        when (error) {
            is AppointmentError.TitleBlank -> {
                _uiState.update {
                    it.copy(titleError = R.string.error_title_blank)
                }
            }

            is AppointmentError.LocationNotSelected -> {
                _uiState.update {
                    it.copy(locationError = R.string.error_location_not_selected)
                }
            }

            // ── Snackbar errors ───────────────────────────────────────────────
            else -> {
                pendingRetryAction = if (error.isRetryable) {
                    { executeSave() }
                } else null

                _uiState.update { it.copy(appointmentError = error) }
            }
        }
    }
}