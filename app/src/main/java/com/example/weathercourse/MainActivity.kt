package com.example.weathercourse

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.weathercourse.ui.theme.WeatherCourseTheme
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            WeatherCourseTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Color.White) {
                    WeatherScreen()
                }
            }
        }
    }
}

data class DayForecastUi(
    val dateLabel: String,
    val shortDate: String,
    val weatherText: String,
    val maxTemp: Double,
    val minTemp: Double,
    val feelsLikeMax: Double,
    val humidity: Int,
    val windSpeed: Double,
    val pressureHpa: Double?
)

data class HourForecastUi(
    val time: String,
    val temperature: Double
)

@Composable
fun WeatherScreen(viewModel: WeatherViewModel = viewModel()) {
    var query by remember { mutableStateOf("Москва") }

    LaunchedEffect(Unit) {
        viewModel.loadWeather("Москва")
    }

    LaunchedEffect(query) {
        delay(350)
        viewModel.searchCitySuggestions(query)
    }

    Scaffold(containerColor = Color.White) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(horizontal = 24.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            SearchBlock(
                query = query,
                suggestions = viewModel.suggestions,
                isSearchingSuggestions = viewModel.isSearchingSuggestions,
                onQueryChange = { query = it },
                onSearch = { if (query.isNotBlank()) viewModel.loadWeather(query.trim()) },
                onSuggestionClick = { suggestion ->
                    query = suggestion.name
                    viewModel.loadWeatherForSuggestion(suggestion)
                },
                onClear = {
                    query = ""
                    viewModel.clearWeather()
                }
            )

            when {
                viewModel.isLoading -> LoadingBlock()
                viewModel.error != null -> ErrorBlock(viewModel.error ?: "Ошибка")
            }

            viewModel.selectedWeather?.let { cityWeather ->
                val days = remember(cityWeather) { buildDailyForecast(cityWeather) }
                val hours = remember(cityWeather) { buildHourlyForecast(cityWeather) }
                val today = days.firstOrNull()
                if (today != null) {
                    MainWeatherBlock(cityWeather.cityName, today)
                    TodayCard(today, hours)
                    SevenDaysCard(days.take(7))
                }
            }
        }
    }
}

@Composable
private fun SearchBlock(
    query: String,
    suggestions: List<CitySuggestion>,
    isSearchingSuggestions: Boolean,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onSuggestionClick: (CitySuggestion) -> Unit,
    onClear: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Город") },
            singleLine = true,
            keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
            shape = RoundedCornerShape(14.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onSearch, shape = RoundedCornerShape(12.dp)) { Text("Показать") }
            TextButton(onClick = onClear) { Text("Сбросить") }
        }
        if (isSearchingSuggestions) Text("Поиск города…", color = Color.Gray)
        suggestions.take(5).forEach { suggestion ->
            Text(
                text = suggestion.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSuggestionClick(suggestion) }
                    .padding(vertical = 8.dp),
                style = MaterialTheme.typography.bodyLarge
            )
            Divider(color = Color(0xFFEDEDED))
        }
    }
}

@Composable
private fun MainWeatherBlock(cityName: String, today: DayForecastUi) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text(
            text = cityName,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "${formatTemperature(today.maxTemp)}°",
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.Light,
            color = Color.Black
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(today.weatherText, style = MaterialTheme.typography.headlineSmall)
            Text("Ощущается как ${formatTemperature(today.feelsLikeMax)}°", color = Color.Gray, style = MaterialTheme.typography.titleMedium)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SmallInfo("${today.humidity}%", "Влажность")
            SmallInfo("${today.windSpeed.formatOne()} м/с", "Ветер")
            SmallInfo(today.pressureText(), "Давление")
        }
    }
}

@Composable
private fun SmallInfo(value: String, title: String) {
    Column {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
        Text(title, color = Color.Gray, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun TodayCard(today: DayForecastUi, hours: List<HourForecastUi>) {
    val date = today.shortDate
    val shownHours = hours.take(5).ifEmpty {
        listOf("16:00", "17:00", "18:00", "19:00", "20:00").mapIndexed { index, time ->
            HourForecastUi(time, today.maxTemp - index.toDouble())
        }
    }

    WhiteCard {
        Text("Сегодня, $date", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(26.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            shownHours.forEach { hour ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(22.dp)) {
                    Text(hour.time, color = Color.Gray, style = MaterialTheme.typography.bodyLarge)
                    Text("${formatTemperature(hour.temperature)}°", style = MaterialTheme.typography.headlineSmall)
                }
            }
        }
    }
}

@Composable
private fun SevenDaysCard(days: List<DayForecastUi>) {
    WhiteCard {
        Text("Прогноз на 7 дней", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(22.dp))
        days.forEachIndexed { index, day ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (index == 0) "Сегодня" else day.dateLabel.take(2),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = day.weatherText,
                    modifier = Modifier.weight(1.6f),
                    color = Color.Gray,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = "${formatTemperature(day.minTemp)}°",
                    modifier = Modifier.width(52.dp),
                    color = Color.Gray,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "${formatTemperature(day.maxTemp)}°",
                    modifier = Modifier.width(52.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun WhiteCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(18.dp),
            content = content
        )
    }
}

@Composable
private fun LoadingBlock() {
    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun ErrorBlock(message: String) {
    Text("Ошибка: $message", color = Color.Red, modifier = Modifier.padding(vertical = 8.dp))
}

private fun buildDailyForecast(cityWeather: CityWeather): List<DayForecastUi> {
    val daily = cityWeather.weather.daily
    val current = cityWeather.weather.current
    return daily.time.indices.map { index ->
        val date = LocalDate.parse(daily.time[index])
        val weatherCode = if (index == 0) current?.weather_code ?: daily.weather_code.getOrElse(index) { 0 } else daily.weather_code.getOrElse(index) { 0 }
        DayForecastUi(
            dateLabel = date.format(DateTimeFormatter.ofPattern("EEEE", Locale("ru"))).replaceFirstChar { it.uppercase() },
            shortDate = date.format(DateTimeFormatter.ofPattern("d MMMM", Locale("ru"))),
            weatherText = weatherCode.toWeatherDescription(),
            maxTemp = if (index == 0) current?.temperature_2m ?: daily.temperature_2m_max.getOrElse(index) { 0.0 } else daily.temperature_2m_max.getOrElse(index) { 0.0 },
            minTemp = daily.temperature_2m_min.getOrElse(index) { 0.0 },
            feelsLikeMax = if (index == 0) current?.apparent_temperature ?: daily.apparent_temperature_max.getOrElse(index) { 0.0 } else daily.apparent_temperature_max.getOrElse(index) { 0.0 },
            humidity = if (index == 0) current?.relative_humidity_2m ?: daily.precipitation_probability_max.getOrElse(index) { 0 } else daily.precipitation_probability_max.getOrElse(index) { 0 },
            windSpeed = if (index == 0) current?.wind_speed_10m ?: daily.wind_speed_10m_max.getOrElse(index) { 0.0 } else daily.wind_speed_10m_max.getOrElse(index) { 0.0 },
            pressureHpa = if (index == 0) current?.pressure_msl else null
        )
    }
}

private fun buildHourlyForecast(cityWeather: CityWeather): List<HourForecastUi> {
    val hourly = cityWeather.weather.hourly ?: return emptyList()
    val currentTime = cityWeather.weather.current?.time
    return hourly.time.zip(hourly.temperature_2m)
        .dropWhile { (time, _) -> currentTime != null && time < currentTime }
        .take(5)
        .map { (time, temp) -> HourForecastUi(time.toHourMinute(), temp) }
}

private fun DayForecastUi.pressureText(): String = pressureHpa
    ?.let { "${(it * 0.75006).roundToInt()} мм рт. ст." }
    ?: "Нет данных"

private fun Int.toWeatherDescription(): String = when (this) {
    0 -> "Ясно"
    1, 2 -> "Малооблачно"
    3 -> "Пасмурно"
    45, 48 -> "Туман"
    51, 53, 55, 56, 57 -> "Морось"
    61, 63, 65, 66, 67 -> "Дождь"
    71, 73, 75, 77 -> "Снег"
    80, 81, 82 -> "Ливни"
    85, 86 -> "Снегопад"
    95, 96, 99 -> "Гроза"
    else -> "Переменная погода"
}

private fun formatTemperature(value: Double): Int = value.roundToInt()
private fun Double.formatOne(): String = String.format(Locale.US, "%.1f", this)

private fun String.toHourMinute(): String = try {
    LocalDateTime.parse(this).format(DateTimeFormatter.ofPattern("HH:mm"))
} catch (_: Exception) {
    this.takeLast(5)
}

