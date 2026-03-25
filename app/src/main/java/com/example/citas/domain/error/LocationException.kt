package com.example.citas.domain.error

/**
 * Exception wrapper that carries a typed [LocationError] across architectural
 * boundaries.
 *
 * @param error   The typed domain error that describes what went wrong.
 * @param cause   The original low-level exception for logging/crash-reporting.
 */
class LocationException(
    val error: LocationError,
    cause: Throwable? = null
) : Exception(error.toString(), cause)

/**
 * Maps any [Throwable] to a [LocationError].
 *
 * If the throwable is already a [LocationException] its [LocationError] is
 * returned directly; all other throwable fall back to [LocationError.Unknown].
 */
fun Throwable.toLocationError(): LocationError =
    (this as? LocationException)?.error ?: LocationError.Unknown(cause = this)