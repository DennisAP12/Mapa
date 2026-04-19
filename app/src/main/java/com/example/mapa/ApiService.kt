package com.example.mapa

import retrofit2.http.GET
import retrofit2.http.Query

interface OpenRouteService {
    @GET("v2/directions/driving-car")
    suspend fun getDirections(
        @Query("api_key") apiKey: String,
        @Query("start") start: String, // lon,lat
        @Query("end") end: String     // lon,lat
    ): DirectionsResponse
}

data class DirectionsResponse(
    val features: List<Feature>
)

data class Feature(
    val geometry: Geometry
)

data class Geometry(
    val coordinates: List<List<Double>>
)
