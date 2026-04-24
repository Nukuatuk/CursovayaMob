package com.example.weathercourse.api

import com.example.weathercourse.model.CityResponse
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

interface CityApi {
    @GET("v1/geocoding")
    suspend fun getCity(
        @Query("city") city: String,
        @Header("X-Api-Key") apiKey: String,
        @Query("country") country: String? = null
    ): List<CityResponse>
}

