package com.example.citas.domain.error

/**
 * Typed error hierarchy for appointment.
 */
sealed class AppointmentError {

    // ── Validation ────────────────────────────────────────────────────────────

    /**
     * The appointment title was blank or contained only whitespace.
     * Should be shown as an inline error beneath the title field.
     */
    object TitleBlank : AppointmentError()

    /**
     * The user attempted to save without selecting a location on the map.
     * Should be shown as an inline error in the address section.
     */
    object LocationNotSelected : AppointmentError()

    // ── Persistence ───────────────────────────────────────────────────────────

    /**
     * Room reported a constraint violation or general DB failure during insert.
     * Shown as a snackbar — the user can try again.
     */
    object DatabaseError : AppointmentError()

    /**
     * An unexpected error that does not fit any other category.
     * The [cause] is kept for logging/crash-reporting; never shown to the user.
     */
    data class Unknown(val cause: Throwable? = null) : AppointmentError()

    // ── Helpers ───────────────────────────────────────────────────────────────

    /**
     * `true` for errors that are worth retrying (i.e., DB failures).
     * Validation errors do not benefit from retry — the user must fix input.
     */
    val isRetryable: Boolean
        get() = this is DatabaseError || this is Unknown

    /** `true` for field-level validation errors (shown inline, not as snackbar). */
    val isFieldError: Boolean
        get() = this is TitleBlank || this is LocationNotSelected
}