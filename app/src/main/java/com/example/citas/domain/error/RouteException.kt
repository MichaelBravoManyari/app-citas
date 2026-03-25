package com.example.citas.domain.error

/**
 * Exception wrapper that carries a typed [RouteError] across architectural
 * boundaries inside a [Result.failure].
 *
 * @param error  Typed domain error.
 * @param cause  Original low-level exception for logging / crash-reporting.
 */
class RouteException(
    val error: RouteError,
    cause: Throwable? = null
) : Exception(error.toString(), cause)

fun Throwable.toRouteError(): RouteError =
    (this as? RouteException)?.error ?: RouteError.Unknown(cause = this)