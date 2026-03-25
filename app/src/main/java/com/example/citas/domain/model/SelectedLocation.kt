package com.example.citas.domain.model

/**
 * Represents a fully resolved location that the user has confirmed.
 */
data class SelectedLocation(
    val coordinates: Location,
    val address: String,
    val neighborhood: String
) {
    /**
     * Companion used by the navigation layer.
     * Format: "lat|lon|address|neighborhood|distanceMeters"
     */
    companion object {
        private const val DELIMITER = "|"

        fun fromNavString(value: String): SelectedLocation {
            val parts = value.split(DELIMITER)
            require(parts.size >= 4) {
                "Invalid SelectedLocation nav string: $value"
            }
            return SelectedLocation(
                coordinates = Location(parts[0].toDouble(), parts[1].toDouble()),
                address = parts[2],
                neighborhood = parts[3]
            )
        }
    }

    fun toNavString(): String = buildString {
        append(coordinates.latitude); append(DELIMITER)
        append(coordinates.longitude); append(DELIMITER)
        append(address); append(DELIMITER)
        append(neighborhood); append(DELIMITER)
    }
}
