package com.example.weather

import com.example.weather.domain.CurrentWeather
import com.example.weather.domain.CitySearchResult
import com.example.weather.domain.DailyForecast
import com.example.weather.domain.HourlyForecast
import com.example.weather.domain.SavedCity
import com.example.weather.domain.WeatherData
import java.time.LocalDate
import java.time.LocalDateTime

val sampleCity = SavedCity(
    id = 1L,
    name = "Москва",
    admin1 = "Москва",
    country = "Россия",
    latitude = 55.75204,
    longitude = 37.61781,
    countryCode = "RU"
)

val sampleWeather: WeatherData = run {
    val currentTime = LocalDateTime.of(2026, 12, 27, 15, 0)
    WeatherData(
        current = CurrentWeather(
            time = currentTime,
            temperatureC = -1.0,
            feelsLikeC = -4.2,
            humidity = 90,
            windSpeedKmh = 5.4,
            precipitationMm = 0.0,
            weatherCode = 3,
            isDay = true
        ),
        hourly = listOf(
            HourlyForecast(currentTime, -1.0, 3, 10),
            HourlyForecast(currentTime.plusHours(1), -1.5, 71, 25)
        ),
        daily = listOf(
            DailyForecast(
                date = LocalDate.of(2026, 12, 27),
                weatherCode = 77,
                tempMaxC = -0.9,
                tempMinC = -2.6,
                precipitationProbabilityMax = 0,
                sunrise = LocalDateTime.of(2026, 12, 27, 8, 59),
                sunset = LocalDateTime.of(2026, 12, 27, 16, 1)
            )
        ),
        timezone = "Europe/Moscow"
    )
}

val sampleSearchResult = CitySearchResult(
    name = "Москва",
    admin1 = "Москва",
    country = "Россия",
    latitude = 55.75204,
    longitude = 37.61781,
    countryCode = "RU"
)
