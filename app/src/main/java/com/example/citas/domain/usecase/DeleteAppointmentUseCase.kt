package com.example.citas.domain.usecase

import com.example.citas.domain.repository.AppointmentRepository
import javax.inject.Inject

/**
 * Permanently removes the appointment identified by id from the repository.
 *
 * Returns [Result.success] with [Unit] when the operation succeeds
 * (including when the id was not found — the item is already absent).
 * Returns [Result.failure] wrapping an
 * [com.example.citas.domain.error.AppointmentException] on persistence errors.
 */
class DeleteAppointmentUseCase @Inject constructor(
    private val repository: AppointmentRepository
) {
    suspend operator fun invoke(id: Long): Result<Unit> =
        repository.deleteAppointment(id)
}