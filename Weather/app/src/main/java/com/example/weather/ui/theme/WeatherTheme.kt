package com.example.weather.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val WeatherColors = lightColorScheme(
    primary = Color(0xFF176B9E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7ECFB),
    onPrimaryContainer = Color(0xFF0B2D45),
    secondary = Color(0xFFE08A2E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE3C2),
    onSecondaryContainer = Color(0xFF3A2200),
    tertiary = Color(0xFF2C7A7B),
    onTertiary = Color.White,
    background = Color(0xFFF4F8FC),
    onBackground = Color(0xFF17212B),
    surface = Color.White,
    onSurface = Color(0xFF17212B),
    surfaceVariant = Color(0xFFE4EDF5),
    onSurfaceVariant = Color(0xFF465666),
    outline = Color(0xFF738392),
    outlineVariant = Color(0xFFC5D3E0),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

@Composable
fun WeatherTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = WeatherColors, content = content)
}
