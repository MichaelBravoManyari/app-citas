package com.example.citas.domain.repository

import com.example.citas.domain.model.Appointment
import kotlinx.coroutines.flow.Flow

/**
 * Appointment repository contract.
 */
interface AppointmentRepository {

    /**
     * Persists a new [appointment] and returns the auto-generated row ID on success.
     *
     * @return [Result.success] with the inserted row ID, or
     *         [Result.failure] wrapping an [com.example.citas.domain.error.AppointmentException].
     */
    suspend fun createAppointment(appointment: Appointment): Result<Long>

    /**
     * Returns a [Flow] that emits the full list of appointments whenever
     * the underlying data changes. Ordered by dateTimeMs ASC so upcoming
     * appointments appear first.
     */
    fun getAllAppointments(): Flow<List<Appointment>>

    /**
     * Permanently removes the appointment identified by [id].
     * @return [Result.success] with [Unit] if the row was deleted, or
     *         [Result.failure] wrapping an [com.example.citas.domain.error.AppointmentException].
     */
    suspend fun deleteAppointment(id: Long): Result<Unit>
}