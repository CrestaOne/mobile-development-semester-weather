package com.example.weather.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

object WeatherApiQueries {
    const val CURRENT =
        "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,weather_code,wind_speed_10m"
    const val HOURLY = "temperature_2m,weather_code,precipitation_probability"
    const val DAILY =
        "weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,precipitation_probability_max"
}

interface GeocodingApiService {
    @GET("v1/search")
    suspend fun searchCities(
        @Query("name") name: String,
        @Query("count") count: Int = 20,
        @Query("language") language: String = "ru",
        @Query("format") format: String = "json"
    ): GeocodingResponseDto
}

interface ForecastApiService {
    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = WeatherApiQueries.CURRENT,
        @Query("hourly") hourly: String = WeatherApiQueries.HOURLY,
        @Query("daily") daily: String = WeatherApiQueries.DAILY,
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 7,
        @Query("wind_speed_unit") windSpeedUnit: String = "kmh"
    ): ForecastResponseDto
}
