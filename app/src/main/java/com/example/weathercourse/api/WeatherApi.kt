package com.example.weathercourse.api

import com.example.weathercourse.model.WeatherResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface WeatherApi {
    @GET("v1/forecast")
    suspend fun getWeather(
        @Query("latitude") lat: Double,
        @Query("longitude") lon: Double,
        @Query("daily") daily: String = "temperature_2m_max,temperature_2m_min",
        @Query("forecast_days") forecastDays: Int = 14,
        @Query("timezone") timezone: String = "auto"
    ): WeatherResponse
}

