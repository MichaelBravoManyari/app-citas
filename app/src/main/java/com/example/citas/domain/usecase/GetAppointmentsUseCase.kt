package com.example.citas.domain.usecase

import com.example.citas.domain.model.Appointment
import com.example.citas.domain.repository.AppointmentRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Observes all persisted appointments ordered by date ascending.
 *
 * Returns a [Flow] so the UI reacts to insertions or deletions in real-time
 * without polling.
 */
class GetAppointmentsUseCase @Inject constructor(
    private val repository: AppointmentRepository
) {
    operator fun invoke(): Flow<List<Appointment>> = repository.getAllAppointments()
}