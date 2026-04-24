package com.example.weathercourse.repository

import com.example.weathercourse.api.CityApi
import com.example.weathercourse.api.WeatherApi
import com.example.weathercourse.model.WeatherResponse

class WeatherRepository(
    private val cityApi: CityApi,
    private val weatherApi: WeatherApi
) {
    suspend fun getWeatherByCity(cityName: String, apiKey: String): WeatherResponse {
        val cities = cityApi.getCity(city = cityName, apiKey = apiKey)
        val city = cities.firstOrNull()
            ?: error("Город не найден")

        return weatherApi.getWeather(
            lat = city.latitude,
            lon = city.longitude
        )
    }
}

