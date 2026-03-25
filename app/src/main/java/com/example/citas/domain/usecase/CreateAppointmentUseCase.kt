package com.example.citas.domain.usecase

import com.example.citas.domain.error.AppointmentError
import com.example.citas.domain.error.AppointmentException
import com.example.citas.domain.model.Appointment
import com.example.citas.domain.model.SelectedLocation
import com.example.citas.domain.repository.AppointmentRepository
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject

/**
 * Validates and persists a new appointment.
 *
 * Validation rules (all checked before reaching the repository):
 *  1. title must not be blank.
 *  2. selectedLocation must not be null.
 *
 * @param repository  Repository that persists the [Appointment].
 */
class CreateAppointmentUseCase @Inject constructor(
    private val repository: AppointmentRepository
) {

    /**
     * @param title            Appointment title / client name.
     * @param date             Selected date component.
     * @param time             Selected time component.
     * @param selectedLocation Location chosen on the map (null = not selected).
     * @return [Result.success] with the new row ID, or [Result.failure] with
     *         an [AppointmentException] describing what went wrong.
     */
    suspend operator fun invoke(
        title: String,
        date: LocalDate,
        time: LocalTime,
        selectedLocation: SelectedLocation?
    ): Result<Long> {

        // ── Validation ────────────────────────────────────────────────────────

        if (title.isBlank()) {
            return Result.failure(AppointmentException(AppointmentError.TitleBlank))
        }

        if (selectedLocation == null) {
            return Result.failure(AppointmentException(AppointmentError.LocationNotSelected))
        }

        // ── Build domain model ────────────────────────────────────────────────

        val appointment = Appointment(
            title    = title.trim(),
            dateTime = LocalDateTime.of(date, time),
            location = selectedLocation.coordinates,
            address  = selectedLocation.address
        )

        return repository.createAppointment(appointment)
    }
}