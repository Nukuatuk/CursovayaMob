package com.example.weathercourse

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query
import java.util.Locale

private const val CITY_API_KEY = "O0apLkDggFAP442fPceD1pnjqGaca5yaf5AXKIwo"
private const val CURRENT_FORECAST_FIELDS =
    "temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,pressure_msl,wind_speed_10m"
private const val HOURLY_FORECAST_FIELDS =
    "temperature_2m,weather_code,pressure_msl,relative_humidity_2m,wind_speed_10m"
private const val DAILY_FORECAST_FIELDS =
    "weather_code,temperature_2m_max,temperature_2m_min,apparent_temperature_max,precipitation_probability_max,wind_speed_10m_max"

data class CityResponse(
    val name: String,
    val country: String?,
    val latitude: Double,
    val longitude: Double
)

data class WeatherResponse(
    val current: CurrentWeather?,
    val hourly: HourlyWeather?,
    val daily: DailyWeather
)

data class CurrentWeather(
    val time: String?,
    val temperature_2m: Double?,
    val relative_humidity_2m: Int?,
    val apparent_temperature: Double?,
    val weather_code: Int?,
    val pressure_msl: Double?,
    val wind_speed_10m: Double?
)

data class HourlyWeather(
    val time: List<String>,
    val temperature_2m: List<Double>,
    val weather_code: List<Int>,
    val pressure_msl: List<Double>,
    val relative_humidity_2m: List<Int>,
    val wind_speed_10m: List<Double>
)

data class DailyWeather(
    val time: List<String>,
    val weather_code: List<Int>,
    val temperature_2m_max: List<Double>,
    val temperature_2m_min: List<Double>,
    val apparent_temperature_max: List<Double>,
    val precipitation_probability_max: List<Int>,
    val wind_speed_10m_max: List<Double>
)

data class CityWeather(
    val cityName: String,
    val country: String?,
    val latitude: Double,
    val longitude: Double,
    val weather: WeatherResponse
)

data class CitySuggestion(
    val name: String,
    val country: String?,
    val latitude: Double,
    val longitude: Double
) {
    val title: String
        get() = listOfNotNull(name, country).joinToString(", ")
}

interface CityApi {
    @GET("v1/geocoding")
    suspend fun getCity(
        @Query("city") city: String,
        @Header("X-Api-Key") apiKey: String,
        @Query("country") country: String? = null
    ): List<CityResponse>
}

interface WeatherApi {
    @GET("v1/forecast")
    suspend fun getWeather(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = CURRENT_FORECAST_FIELDS,
        @Query("hourly") hourly: String = HOURLY_FORECAST_FIELDS,
        @Query("daily") daily: String = DAILY_FORECAST_FIELDS,
        @Query("forecast_days") forecastDays: Int = 16,
        @Query("timezone") timezone: String = "auto"
    ): WeatherResponse
}

class WeatherViewModel : ViewModel() {

    private val cityApi = Retrofit.Builder()
        .baseUrl("https://api.api-ninjas.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(CityApi::class.java)

    private val weatherApi = Retrofit.Builder()
        .baseUrl("https://api.open-meteo.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(WeatherApi::class.java)

    private var suggestionSearchJob: Job? = null

    val recentCities = mutableStateListOf<String>()

    var suggestions by mutableStateOf<List<CitySuggestion>>(emptyList())
        private set

    var isSearchingSuggestions by mutableStateOf(false)
        private set

    var selectedWeather by mutableStateOf<CityWeather?>(null)
        private set

    var isLoading by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    fun searchCitySuggestions(query: String) {
        val preparedQuery = query.trim()
        suggestionSearchJob?.cancel()

        if (preparedQuery.length < 2) {
            suggestions = emptyList()
            isSearchingSuggestions = false
            return
        }

        suggestionSearchJob = viewModelScope.launch {
            delay(250)
            try {
                isSearchingSuggestions = true
                suggestions = findCities(preparedQuery)
                    .distinctBy { it.title.normalizeForSearch() }
                    .take(6)
            } catch (_: Exception) {
                suggestions = emptyList()
            } finally {
                isSearchingSuggestions = false
            }
        }
    }

    fun loadWeather(city: String) {
        val preparedCity = city.trim()
        if (preparedCity.isBlank()) {
            error = "Введите город"
            return
        }

        viewModelScope.launch {
            isLoading = true
            error = null
            suggestions = emptyList()

            try {
                val cityData = findCities(preparedCity).firstOrNull()
                    ?: run {
                        selectedWeather = null
                        error = "Город не найден"
                        return@launch
                    }

                fetchWeatherForLocation(cityData)
            } catch (e: Exception) {
                selectedWeather = null
                error = e.message ?: "Не удалось загрузить данные"
            } finally {
                isLoading = false
            }
        }
    }

    fun loadWeatherForSuggestion(suggestion: CitySuggestion) {
        viewModelScope.launch {
            isLoading = true
            error = null
            suggestions = emptyList()

            try {
                fetchWeatherForLocation(suggestion)
            } catch (e: Exception) {
                selectedWeather = null
                error = e.message ?: "Не удалось загрузить данные"
            } finally {
                isLoading = false
            }
        }
    }

    fun clearWeather() {
        selectedWeather = null
        error = null
        suggestions = emptyList()
        isSearchingSuggestions = false
    }

    private suspend fun findCities(query: String): List<CitySuggestion> {
        val prepared = query.trim()
        if (prepared.isBlank()) return emptyList()

        val result = mutableListOf<CitySuggestion>()
        val countries = if (prepared.hasCyrillic()) listOf("Russia", null) else listOf<String?>(null)

        for (candidate in prepared.toApiCityNames()) {
            for (country in countries) {
                val cities = try {
                    cityApi.getCity(
                        city = candidate,
                        apiKey = CITY_API_KEY,
                        country = country
                    )
                } catch (e: HttpException) {
                    // Api-Ninjas иногда возвращает HTTP 400 на неподходящий текст запроса.
                    // Такой вариант просто пропускаем и пробуем следующий.
                    if (e.code() == 400 || e.code() == 404) emptyList() else throw e
                }

                result += cities.map { city ->
                    CitySuggestion(
                        name = city.name,
                        country = city.country,
                        latitude = city.latitude,
                        longitude = city.longitude
                    )
                }

                if (result.isNotEmpty()) break
            }

            if (result.isNotEmpty()) break
        }

        return result.distinctBy { "${it.name}|${it.country}|${it.latitude}|${it.longitude}" }
    }

    private suspend fun fetchWeatherForLocation(location: CitySuggestion) {
        val forecast = weatherApi.getWeather(
            latitude = location.latitude,
            longitude = location.longitude
        )

        selectedWeather = CityWeather(
            cityName = location.name,
            country = location.country,
            latitude = location.latitude,
            longitude = location.longitude,
            weather = forecast
        )

        recentCities.removeAll { it.equals(location.title, ignoreCase = true) }
        recentCities.add(0, location.title)
        while (recentCities.size > 5) {
            recentCities.removeAt(recentCities.lastIndex)
        }
    }
}

private fun String.normalizeForSearch(): String = trim().lowercase(Locale.ROOT)

private fun String.hasCyrillic(): Boolean = any { it in 'А'..'я' || it == 'ё' || it == 'Ё' }

private fun String.toApiCityNames(): List<String> {
    val prepared = trim().replace(Regex("\\s+"), " ")
    if (prepared.isBlank()) return emptyList()

    if (!hasCyrillic()) {
        return listOf(prepared)
            .map { it.cleanApiCityName() }
            .filter { it.length >= 2 }
            .distinctBy { it.lowercase(Locale.ROOT) }
    }

    // Без словарей: Api-Ninjas чаще находит российские города по латинскому
    // фрагменту названия. Поэтому пробуем полную транслитерацию, отдельные
    // слова и короткие префиксы. Например, "Москва" -> "moskva" и "mos".
    val transliterated = prepared.transliterateRuToLatin().cleanApiCityName()
    val words = transliterated
        .split(" ", "-")
        .map { it.cleanApiCityName() }
        .filter { it.length >= 3 }

    val candidates = mutableListOf<String>()
    candidates += transliterated
    candidates += words
    candidates += words.map { it.take(5) }.filter { it.length >= 3 }
    candidates += words.map { it.take(4) }.filter { it.length >= 3 }
    candidates += words.map { it.take(3) }.filter { it.length >= 3 }

    return candidates
        .map { it.cleanApiCityName() }
        .filter { it.length >= 2 }
        .distinctBy { it.lowercase(Locale.ROOT) }
}

private fun String.cleanApiCityName(): String =
    trim()
        .replace(Regex("[^A-Za-zА-Яа-яЁё\\- ]"), "")
        .replace(Regex("\\s+"), " ")

private fun String.transliterateRuToLatin(): String {
    val map = mapOf(
        'а' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'д' to "d", 'е' to "e", 'ё' to "e", 'ж' to "zh", 'з' to "z", 'и' to "i", 'й' to "y",
        'к' to "k", 'л' to "l", 'м' to "m", 'н' to "n", 'о' to "o", 'п' to "p", 'р' to "r", 'с' to "s", 'т' to "t", 'у' to "u", 'ф' to "f",
        'х' to "kh", 'ц' to "ts", 'ч' to "ch", 'ш' to "sh", 'щ' to "shch", 'ъ' to "", 'ы' to "y", 'ь' to "", 'э' to "e", 'ю' to "yu", 'я' to "ya"
    )
    return lowercase(Locale.ROOT).map { ch ->
        when {
            ch == '-' -> "-"
            ch == ' ' -> " "
            map.containsKey(ch) -> map.getValue(ch)
            else -> ch.toString()
        }
    }.joinToString("").replaceFirstChar { it.uppercase() }
}

