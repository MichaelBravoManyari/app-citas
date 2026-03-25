package com.example.citas.domain.model

/**
 * Domain model representing a computed route between two locations.
 *
 * @param polylinePoints     Decoded list of [Location] that form the route path.
 * @param distanceMeters     Total route distance in meters.
 * @param durationSeconds    Estimated travel time in seconds.
 * @param origin             Starting point of the route.
 * @param destination        End point of the route.
 * @param transportMode      Transportation mode used to compute this route.
 */
data class RouteInfo(
    val polylinePoints: List<Location>,
    val distanceMeters: Int,
    val durationSeconds: Int,
    val origin: Location,
    val destination: Location,
    val transportMode: TransportMode
) {
    /** Human-readable distance string (e.g. "2.4 miles" or "3.8 km"). */
    val formattedDistance: String
        get() = if (distanceMeters >= 1_000) {
            val km = distanceMeters / 1_000.0
            "%.1f km".format(km)
        } else {
            "$distanceMeters m"
        }

    /** Human-readable duration string (e.g. "12 min" or "1 h 5 min"). */
    val formattedDuration: String
        get() {
            val totalMinutes = durationSeconds / 60
            val hours = totalMinutes / 60
            val minutes = totalMinutes % 60
            return when {
                hours > 0 -> "$hours h $minutes min"
                else -> "$totalMinutes min"
            }
        }
}