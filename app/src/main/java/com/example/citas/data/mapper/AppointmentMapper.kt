package com.example.citas.data.mapper

import com.example.citas.data.entity.AppointmentEntity
import com.example.citas.domain.model.Appointment
import com.example.citas.domain.model.Location
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Pure mapper (stateless, no dependencies) between AppointmentEntity ↔ Appointment.
 *
 * Uses ZoneId.systemDefault() to respect the user's time zone.
 */
object AppointmentMapper {

    // ── Entity → Domain ───────────────────────────────────────────────────────

    fun AppointmentEntity.toDomain(): Appointment = Appointment(
        id        = id,
        title     = title,
        dateTime  = dateTimeMs.toLocalDateTime(),
        location  = Location(
            latitude = latitude,
            longitude = longitude
        ),
        address   = address
    )

    fun List<AppointmentEntity>.toDomain(): List<Appointment> =
        map { it.toDomain() }

    // ── Domain → Entity ───────────────────────────────────────────────────────

    fun Appointment.toEntity(): AppointmentEntity = AppointmentEntity(
        id          = id,
        title       = title,
        dateTimeMs  = dateTime.toEpochMilli(),
        latitude    = location.latitude,
        longitude   = location.longitude,
        address     = address
    )

    // ── Date conversion helpers ───────────────────────────────────────────────

    private fun Long.toLocalDateTime(): LocalDateTime =
        LocalDateTime.ofInstant(
            Instant.ofEpochMilli(this),
            ZoneId.systemDefault()
        )

    private fun LocalDateTime.toEpochMilli(): Long =
        atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
}