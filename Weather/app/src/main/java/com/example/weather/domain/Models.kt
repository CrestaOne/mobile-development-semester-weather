package com.example.weather.domain

import java.time.LocalDate
import java.time.LocalDateTime

data class SavedCity(
    val id: Long = 0L,
    val name: String,
    val admin1: String?,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val countryCode: String? = null
) {
    val coordinates: Coordinates get() = Coordinates(latitude, longitude)
    val regionLine: String
        get() = listOfNotNull(admin1?.takeIf { it.isNotBlank() }, country.takeIf { it.isNotBlank() })
            .distinct()
            .joinToString(", ")
}

data class Coordinates(val latitude: Double, val longitude: Double)

data class CitySearchResult(
    val name: String,
    val admin1: String?,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val countryCode: String? = null
) {
    val coordinates: Coordinates get() = Coordinates(latitude, longitude)
    val regionLine: String
        get() = listOfNotNull(admin1?.takeIf { it.isNotBlank() }, country.takeIf { it.isNotBlank() })
            .distinct()
            .joinToString(", ")
}

data class CurrentWeather(
    val time: LocalDateTime,
    val temperatureC: Double,
    val feelsLikeC: Double,
    val humidity: Int,
    val windSpeedKmh: Double,
    val precipitationMm: Double,
    val weatherCode: Int,
    val isDay: Boolean
)

data class HourlyForecast(
    val time: LocalDateTime,
    val temperatureC: Double,
    val weatherCode: Int,
    val precipitationProbability: Int?
)

data class DailyForecast(
    val date: LocalDate,
    val weatherCode: Int,
    val tempMaxC: Double,
    val tempMinC: Double,
    val precipitationProbabilityMax: Int?,
    val sunrise: LocalDateTime?,
    val sunset: LocalDateTime?
)

data class WeatherData(
    val current: CurrentWeather,
    val hourly: List<HourlyForecast>,
    val daily: List<DailyForecast>,
    val timezone: String
)

data class CityWeather(
    val city: SavedCity,
    val weather: WeatherData? = null,
    val updatedAt: Long? = null
)

fun interface TimeProvider {
    fun nowMillis(): Long
}
