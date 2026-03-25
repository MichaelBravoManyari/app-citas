package com.example.citas.domain.usecase

import com.example.citas.domain.error.RouteError
import com.example.citas.domain.error.RouteException
import com.example.citas.domain.model.Location
import com.example.citas.domain.model.RouteInfo
import com.example.citas.domain.model.TransportMode
import com.example.citas.domain.repository.RouteRepository
import javax.inject.Inject

/**
 * Computes the optimal route between two locations for a given transport mode.
 *
 * Validates that origin and destination are distinct before delegating to the
 * repository to avoid a wasteful API call.
 */
class GetOptimalRouteUseCase @Inject constructor(
    private val repository: RouteRepository
) {
    suspend operator fun invoke(
        origin: Location,
        destination: Location,
        transportMode: TransportMode
    ): Result<RouteInfo> {
        // Guard: same point — no route needed
        if (origin.latitude == destination.latitude &&
            origin.longitude == destination.longitude
        ) {
            return Result.failure(RouteException(RouteError.SameOriginAndDestination))
        }
        return repository.getRoute(
            origin = origin,
            destination = destination,
            transportMode = transportMode
        )
    }
}