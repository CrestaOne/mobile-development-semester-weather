package com.example.weather.data.remote

import com.example.weather.domain.CitySearchResult
import com.example.weather.domain.CurrentWeather
import com.example.weather.domain.DailyForecast
import com.example.weather.domain.HourlyForecast
import com.example.weather.domain.WeatherData
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeParseException

fun GeocodingResultDto.toDomain(): CitySearchResult = CitySearchResult(
    name = name.trim(),
    admin1 = admin1?.trim()?.takeIf { it.isNotEmpty() },
    country = country?.trim().orEmpty(),
    latitude = latitude,
    longitude = longitude,
    countryCode = countryCode?.trim()?.takeIf { it.isNotEmpty() }
)

/**
 * Маппинг ответа Open-Meteo в доменную модель. Необязательные значения
 * проверяются через getOrNull, поэтому неполный ответ не роняет приложение.
 */
fun ForecastResponseDto.toDomain(): WeatherData? {
    val currentDto = current ?: return null
    val currentTime = currentDto.time.toDateTimeOrNull() ?: return null
    val temperature = currentDto.temperature2m ?: return null
    val currentWeather = CurrentWeather(
        time = currentTime,
        temperatureC = temperature,
        feelsLikeC = currentDto.apparentTemperature ?: temperature,
        humidity = currentDto.relativeHumidity2m ?: 0,
        windSpeedKmh = currentDto.windSpeed10m ?: 0.0,
        precipitationMm = currentDto.precipitation ?: 0.0,
        weatherCode = currentDto.weatherCode ?: -1,
        isDay = (currentDto.isDay ?: 1) == 1
    )

    val hourlyDomain = hourly?.toDomain(currentTime).orEmpty()
    val dailyDomain = daily?.toDomain().orEmpty()
    return WeatherData(
        current = currentWeather,
        hourly = hourlyDomain,
        daily = dailyDomain,
        timezone = timezone
    )
}

private fun HourlyDto.toDomain(now: LocalDateTime): List<HourlyForecast> {
    val result = mutableListOf<HourlyForecast>()
    time.forEachIndexed { index, rawTime ->
        val parsedTime = rawTime.toDateTimeOrNull() ?: return@forEachIndexed
        val temperature = temperature2m.getOrNull(index) ?: return@forEachIndexed
        result += HourlyForecast(
            time = parsedTime,
            temperatureC = temperature,
            weatherCode = weatherCode.getOrNull(index) ?: -1,
            precipitationProbability = precipitationProbability.getOrNull(index)
        )
    }
    return result.filter { !it.time.isBefore(now) }.take(24)
}

private fun DailyDto.toDomain(): List<DailyForecast> {
    val result = mutableListOf<DailyForecast>()
    time.forEachIndexed { index, rawDate ->
        val parsedDate = rawDate.toDateOrNull() ?: return@forEachIndexed
        val max = temperature2mMax.getOrNull(index) ?: return@forEachIndexed
        val min = temperature2mMin.getOrNull(index) ?: return@forEachIndexed
        result += DailyForecast(
            date = parsedDate,
            weatherCode = weatherCode.getOrNull(index) ?: -1,
            tempMaxC = max,
            tempMinC = min,
            precipitationProbabilityMax = precipitationProbabilityMax.getOrNull(index),
            sunrise = sunrise.getOrNull(index)?.toDateTimeOrNull(),
            sunset = sunset.getOrNull(index)?.toDateTimeOrNull()
        )
    }
    return result.take(7)
}

private fun String.toDateTimeOrNull(): LocalDateTime? = try {
    LocalDateTime.parse(this)
} catch (_: DateTimeParseException) {
    null
}

private fun String.toDateOrNull(): LocalDate? = try {
    LocalDate.parse(this)
} catch (_: DateTimeParseException) {
    null
}
