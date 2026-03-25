package com.example.citas.domain.error

/**
 * Typed error hierarchy for route computation failures.
 */
sealed class RouteError {

    // ── Network ───────────────────────────────────────────────────────────────

    /** Device has no active internet connection. */
    object NoInternetConnection : RouteError()

    // ── Routes API ────────────────────────────────────────────────────────────

    /** API key is missing, invalid, or the Routes API is not enabled. */
    object ApiKeyInvalid : RouteError()

    /** Daily/per-second quota for the Routes API has been exhausted. */
    object QuotaExceeded : RouteError()

    /** Routes backend returned an error or timed out. */
    object ServiceUnavailable : RouteError()

    /**
     * No route could be found between origin and destination
     * for the selected transport mode (e.g. BICYCLE on a motorway).
     */
    object NoRouteFound : RouteError()

    /**
     * Origin and destination are the same location.
     * No route needs to be calculated.
     */
    object SameOriginAndDestination : RouteError()

    // ── Fallback ──────────────────────────────────────────────────────────────

    /** An unexpected error. [cause] is for logging only — never shown to users. */
    data class Unknown(val cause: Throwable? = null) : RouteError()

    // ── Helpers ───────────────────────────────────────────────────────────────

    /** Returns `true` for transient errors worth retrying. */
    val isRetryable: Boolean
        get() = this is NoInternetConnection || this is ServiceUnavailable
}