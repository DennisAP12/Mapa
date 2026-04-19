package com.example.mapa

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import org.osmdroid.util.GeoPoint

class MainViewModel : ViewModel() {
    var userLocation by mutableStateOf<GeoPoint?>(null)
    var homeLocation by mutableStateOf<GeoPoint?>(null)
    var routePoints by mutableStateOf<List<GeoPoint>>(emptyList())
    var isLoading by mutableStateOf(false)

    private val orsService: OpenRouteService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.openrouteservice.org/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OpenRouteService::class.java)
    }

    // Tu clave de OpenRouteService
    private val ORS_API_KEY = "eyJvcmciOiI1YjNjZTM1OTc4NTExMTAwMDFjZjYyNDgiLCJpZCI6IjY2NjI1ZTViM2VhNDQ5ZjdiMTJmMDNmZmRmZWJkYjJkIiwiaCI6Im11cm11cjY0In0="

    fun fetchRoute() {
        val start = userLocation ?: return
        val end = homeLocation ?: return

        viewModelScope.launch {
            isLoading = true
            try {
                val startStr = "${start.longitude},${start.latitude}"
                val endStr = "${end.longitude},${end.latitude}"
                val response = orsService.getDirections(ORS_API_KEY, startStr, endStr)
                
                val coords = response.features.firstOrNull()?.geometry?.coordinates
                routePoints = coords?.map { GeoPoint(it[1], it[0]) } ?: emptyList()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isLoading = false
            }
        }
    }
}
