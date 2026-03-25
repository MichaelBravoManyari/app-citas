package com.example.citas.data.remote.dto

import com.google.gson.annotations.SerializedName

// ─────────────────────────────────────────────────────────────────────────────
// Request
// ─────────────────────────────────────────────────────────────────────────────

data class ComputeRoutesRequest(
    @SerializedName("origin") val origin: RouteWaypoint,
    @SerializedName("destination") val destination: RouteWaypoint,
    @SerializedName("travelMode") val travelMode: String,
    @SerializedName("routingPreference") val routingPreference: String = "TRAFFIC_AWARE",
    @SerializedName("languageCode") val languageCode: String = "en-US",
    @SerializedName("units") val units: String = "METRIC"
)

data class RouteWaypoint(
    @SerializedName("location") val location: WaypointLocation
)

data class WaypointLocation(
    @SerializedName("latLng") val latLng: LatLngDto
)

data class LatLngDto(
    @SerializedName("latitude") val latitude: Double,
    @SerializedName("longitude") val longitude: Double
)

// ─────────────────────────────────────────────────────────────────────────────
// Response
// ─────────────────────────────────────────────────────────────────────────────

data class ComputeRoutesResponse(
    @SerializedName("routes") val routes: List<RouteDto>?
)

data class RouteDto(
    @SerializedName("distanceMeters") val distanceMeters: Int?,
    @SerializedName("duration") val duration: String?,
    @SerializedName("polyline") val polyline: PolylineDto?
)

data class PolylineDto(
    @SerializedName("encodedPolyline") val encodedPolyline: String?
)