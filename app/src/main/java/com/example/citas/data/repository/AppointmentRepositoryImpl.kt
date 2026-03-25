package com.example.citas.data.repository

import com.example.citas.data.dao.AppointmentDao
import com.example.citas.data.mapper.AppointmentMapper.toDomain
import com.example.citas.data.mapper.AppointmentMapper.toEntity
import com.example.citas.domain.error.AppointmentError
import com.example.citas.domain.error.AppointmentException
import com.example.citas.domain.model.Appointment
import com.example.citas.domain.repository.AppointmentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Concrete implementation of [AppointmentRepository] backed by Room.
 */
class AppointmentRepositoryImpl @Inject constructor(
    private val dao: AppointmentDao
) : AppointmentRepository {

    override suspend fun createAppointment(appointment: Appointment): Result<Long> =
        runCatching {
            val entity = appointment.toEntity()
            dao.insert(entity)
        }

    override fun getAllAppointments(): Flow<List<Appointment>> =
        dao.observeAll().map { entities -> entities.toDomain() }

    override suspend fun deleteAppointment(id: Long): Result<Unit> =
        runCatching {
            val rowsAffected = dao.deleteById(id)
            // rowsAffected == 0 means the id was not found — treat as success
            // (the item is already gone from the user's perspective).
            if (rowsAffected < 0) {
                throw AppointmentException(AppointmentError.DatabaseError)
            }
        }
}