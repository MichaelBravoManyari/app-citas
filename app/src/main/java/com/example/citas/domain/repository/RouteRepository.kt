package com.example.citas.domain.repository

import com.example.citas.domain.model.Location
import com.example.citas.domain.model.RouteInfo
import com.example.citas.domain.model.TransportMode

/**
 * Abstraction for computing navigation routes between two geographic points.
 *
 * Concrete implementation delegates to the Google Maps Routes API v2.
 */
interface RouteRepository {

    /**
     * Computes the optimal route from [origin] to [destination] using
     * the given [transportMode].
     *
     * @return [Result.success] wrapping a [RouteInfo] on success, or
     *         [Result.failure] wrapping a domain exception on error.
     */
    suspend fun getRoute(
        origin: Location,
        destination: Location,
        transportMode: TransportMode
    ): Result<RouteInfo>
}