package com.example.weathercourse.model

data class CityResponse(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String? = null
)

