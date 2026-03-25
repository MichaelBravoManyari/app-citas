package com.example.citas.domain.model

import java.time.LocalDateTime

/**
 * Domain model for Appointment.
 */
data class Appointment(
    val id: Long = 0L,
    val title: String,
    val dateTime: LocalDateTime,
    val location: Location,
    val address: String
)
