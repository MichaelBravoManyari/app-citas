package com.example.citas.data.remote


import com.example.citas.data.remote.dto.ComputeRoutesRequest
import com.example.citas.data.remote.dto.ComputeRoutesResponse
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

/**
 * Retrofit service for the Google Maps Routes API v2.
 *
 * Docs: https://developers.google.com/maps/documentation/routes
 *
 * Authentication is handled via the X-Goog-Api-Key header, passed
 * per-request so it can be read from BuildConfig at call-site without
 * being baked into an OkHttp interceptor.
 *
 * The X-Goog-FieldMask header restricts the response to only the fields
 * we need — this reduces payload size and avoids billing for unused fields.
 */
interface RoutesApiService {

    @POST("directions/v2:computeRoutes")
    suspend fun computeRoutes(
        @Header("X-Goog-Api-Key")   apiKey: String,
        @Header("X-Goog-FieldMask") fieldMask: String =
            "routes.duration,routes.distanceMeters,routes.polyline.encodedPolyline",
        @Body request: ComputeRoutesRequest
    ): ComputeRoutesResponse
}