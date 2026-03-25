package com.example.citas.domain.error

import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteException

/**
 * Exception wrapper that carries a typed [AppointmentError] across architectural
 * boundaries inside a [Result.failure].
 *
 * @param error  Typed domain error.
 * @param cause  Original low-level exception for logging / crash-reporting.
 */
class AppointmentException(
    val error: AppointmentError,
    cause: Throwable? = null
) : Exception(error.toString(), cause)

/**
 * Maps any [Throwable] to an [AppointmentError].
 */
fun Throwable.toAppointmentError(): AppointmentError = when (this) {
    is AppointmentException -> error
    is SQLiteConstraintException,
    is SQLiteException -> AppointmentError.DatabaseError

    else -> AppointmentError.Unknown(cause = this)
}