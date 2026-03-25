package com.example.citas.data.repository

import com.example.citas.BuildConfig
import com.example.citas.data.remote.RoutesApiService
import com.example.citas.data.remote.dto.ComputeRoutesRequest
import com.example.citas.data.remote.dto.LatLngDto
import com.example.citas.data.remote.dto.RouteWaypoint
import com.example.citas.data.remote.dto.WaypointLocation
import com.example.citas.data.util.NetworkMonitor
import com.example.citas.domain.error.RouteError
import com.example.citas.domain.error.RouteException
import com.example.citas.domain.error.toRouteError
import com.example.citas.domain.model.Location
import com.example.citas.domain.model.RouteInfo
import com.example.citas.domain.model.TransportMode
import com.example.citas.domain.repository.RouteRepository
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.PolyUtil
import retrofit2.HttpException
import javax.inject.Inject

/**
 * Concrete implementation of [RouteRepository] backed by the
 * Google Maps Routes API v2 via Retrofit.
 */
class RouteRepositoryImpl @Inject constructor(
    private val api: RoutesApiService,
    private val networkMonitor: NetworkMonitor
) : RouteRepository {

    override suspend fun getRoute(
        origin: Location,
        destination: Location,
        transportMode: TransportMode
    ): Result<RouteInfo> = runCatching {

        // Fast-fail when offline — avoids a timeout
        networkMonitor.checkNetworkForRoutes()

        val request = ComputeRoutesRequest(
            origin      = origin.toWaypoint(),
            destination = destination.toWaypoint(),
            travelMode  = transportMode.apiValue,
            // Traffic-aware routing is only available for DRIVE / TWO_WHEELER
            routingPreference = if (transportMode == TransportMode.DRIVING ||
                transportMode == TransportMode.TWO_WHEELER
            ) "TRAFFIC_AWARE" else "ROUTING_PREFERENCE_UNSPECIFIED"
        )

        val response = api.computeRoutes(
            apiKey    = BuildConfig.MAPS_API_KEY,
            request   = request
        )

        val route = response.routes?.firstOrNull()
            ?: throw RouteException(RouteError.NoRouteFound)

        val encodedPolyline = route.polyline?.encodedPolyline
            ?: throw RouteException(RouteError.NoRouteFound)

        val durationSeconds = route.duration
            ?.removeSuffix("s")
            ?.toIntOrNull()
            ?: 0

        RouteInfo(
            polylinePoints  = PolyUtil.decode(encodedPolyline).toLocationList(),
            distanceMeters  = route.distanceMeters ?: 0,
            durationSeconds = durationSeconds,
            origin          = origin,
            destination     = destination,
            transportMode   = transportMode
        )
    }.recoverRouteErrors()

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun Location.toWaypoint() = RouteWaypoint(
        location = WaypointLocation(
            latLng = LatLngDto(latitude = latitude, longitude = longitude)
        )
    )

    /** Maps HTTP error codes to typed [RouteError]s. */
    private fun <T> Result<T>.recoverRouteErrors(): Result<T> =
        recoverCatching { throwable ->
            when (throwable) {

                is RouteException -> throw throwable

                is HttpException -> {
                    throw when (throwable.code()) {
                        400 -> RouteException(RouteError.NoRouteFound, throwable)
                        401, 403 -> RouteException(RouteError.ApiKeyInvalid, throwable)
                        429 -> RouteException(RouteError.QuotaExceeded, throwable)
                        in 500..599 -> RouteException(RouteError.ServiceUnavailable, throwable)
                        else -> RouteException(RouteError.Unknown(throwable), throwable)
                    }
                }

                else -> throw RouteException(
                    throwable.toRouteError(),
                    throwable
                )
            }
        }
}

/** Throws [RouteException] with [RouteError.NoInternetConnection] when offline. */
private fun NetworkMonitor.checkNetworkForRoutes() {
    if (!isConnected) throw RouteException(RouteError.NoInternetConnection)
}

private fun List<LatLng>.toLocationList(): List<Location> = map {
    Location(it.latitude, it.longitude)
}