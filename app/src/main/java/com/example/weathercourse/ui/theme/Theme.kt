package com.example.weathercourse.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF1D5DFF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDDE4FF),
    onPrimaryContainer = Color(0xFF00174A),
    secondary = Color(0xFF4B57A9),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0E4FF),
    onSecondaryContainer = Color(0xFF101B5E),
    tertiary = Color(0xFF00A9B7),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC9F3F7),
    background = Color(0xFFF6F8FF),
    onBackground = Color(0xFF171C2B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF171C2B),
    surfaceVariant = Color(0xFFE9ECF8),
    onSurfaceVariant = Color(0xFF596074),
    outlineVariant = Color(0xFFD7DBEA),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB7C5FF),
    onPrimary = Color(0xFF002B78),
    primaryContainer = Color(0xFF0040AA),
    onPrimaryContainer = Color(0xFFDDE4FF),
    secondary = Color(0xFFC0C6FF),
    onSecondary = Color(0xFF1D2878),
    secondaryContainer = Color(0xFF343F90),
    onSecondaryContainer = Color(0xFFE0E4FF),
    tertiary = Color(0xFF7ADAE4),
    onTertiary = Color(0xFF00363B),
    tertiaryContainer = Color(0xFF004F57),
    background = Color(0xFF0F1320),
    onBackground = Color(0xFFE3E8F5),
    surface = Color(0xFF171C2B),
    onSurface = Color(0xFFE3E8F5),
    surfaceVariant = Color(0xFF23283A),
    onSurfaceVariant = Color(0xFFC0C6D8),
    outlineVariant = Color(0xFF3A425A),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

@Composable
fun WeatherCourseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = Typography,
        content = content
    )
}
