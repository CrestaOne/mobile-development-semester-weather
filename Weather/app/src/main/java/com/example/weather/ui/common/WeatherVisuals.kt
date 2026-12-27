package com.example.weather.ui.common

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.weather.R
import com.example.weather.domain.AppError
import com.example.weather.domain.WeatherKind

fun weatherIcon(kind: WeatherKind): ImageVector = when (kind) {
    WeatherKind.CLEAR -> Icons.Filled.WbSunny
    WeatherKind.PARTLY_CLOUDY, WeatherKind.CLOUDY, WeatherKind.FOG, WeatherKind.UNKNOWN -> Icons.Filled.Cloud
    WeatherKind.RAIN -> Icons.Filled.Grain
    WeatherKind.SNOW -> Icons.Filled.AcUnit
    WeatherKind.THUNDERSTORM -> Icons.Filled.FlashOn
}

val HumidityIcon: ImageVector get() = Icons.Filled.WaterDrop
val WindIcon: ImageVector get() = Icons.Filled.Air
val PrecipitationIcon: ImageVector get() = Icons.Filled.Grain

/** Цвета hero-карточки: ночью темнее, в дождь и снег — холоднее. */
fun heroGradient(kind: WeatherKind, isDay: Boolean): List<Color> {
    if (!isDay) return listOf(Color(0xFF18233F), Color(0xFF34436F))
    return when (kind) {
        WeatherKind.SNOW -> listOf(Color(0xFF3F6D8E), Color(0xFF79A7C4))
        WeatherKind.RAIN, WeatherKind.THUNDERSTORM -> listOf(Color(0xFF2F5E80), Color(0xFF5288AA))
        WeatherKind.FOG, WeatherKind.CLOUDY -> listOf(Color(0xFF3D6B85), Color(0xFF6D97AB))
        WeatherKind.CLEAR -> listOf(Color(0xFF176B9E), Color(0xFF3CA3C9))
        WeatherKind.PARTLY_CLOUDY -> listOf(Color(0xFF2A79A6), Color(0xFF63B2CE))
        WeatherKind.UNKNOWN -> listOf(Color(0xFF3D6B85), Color(0xFF6D97AB))
    }
}

@StringRes
fun AppError.messageRes(): Int = when (this) {
    AppError.NETWORK -> R.string.error_network
    AppError.SERVER -> R.string.error_server
    AppError.DATA -> R.string.error_data
    AppError.STORAGE -> R.string.error_storage
    AppError.NOT_FOUND -> R.string.error_not_found
    AppError.UNKNOWN -> R.string.error_unknown
}

/** Средняя температура по шкале, чтобы быстро отметить холодный/жаркий день. */
fun temperatureAccent(celsius: Double): Color = when {
    celsius >= 25.0 -> Color(0xFFD35400)
    celsius >= 10.0 -> Color(0xFFE08A2E)
    celsius >= 0.0 -> Color(0xFF176B9E)
    else -> Color(0xFF3F6D8E)
}
