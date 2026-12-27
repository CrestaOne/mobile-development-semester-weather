package com.example.weather

import com.example.weather.data.remote.ForecastResponseDto
import com.example.weather.data.remote.GeocodingResponseDto
import com.example.weather.data.remote.toDomain
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class WeatherDtoMappingTest {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    @Test
    fun forecastJson_mapsCurrentNext24HoursAndSevenDays() {
        val raw = """
            {
              "timezone":"Europe/Moscow",
              "current":{"time":"2026-12-27T15:00","temperature_2m":-1.0,"relative_humidity_2m":90,
                "apparent_temperature":-4.2,"is_day":1,"precipitation":0.0,"weather_code":3,"wind_speed_10m":5.4},
              "hourly":{"time":["2026-12-27T14:00","2026-12-27T15:00","2026-12-27T16:00"],
                "temperature_2m":[-0.5,-1.0,-1.5],"weather_code":[2,3,71],
                "precipitation_probability":[5,10,25]},
              "daily":{"time":["2026-12-27","2026-12-28"],"weather_code":[77,3],
                "temperature_2m_max":[-0.9,-1.4],"temperature_2m_min":[-2.6,-2.4],
                "sunrise":["2026-12-27T08:59","2026-12-28T08:59"],
                "sunset":["2026-12-27T16:01","2026-12-28T16:02"],
                "precipitation_probability_max":[0,68]}
            }
        """.trimIndent()
        val dto = json.decodeFromString(ForecastResponseDto.serializer(), raw)
        val domain = dto.toDomain()

        assertNotNull(domain)
        domain!!
        assertEquals(-1.0, domain.current.temperatureC, 0.001)
        assertEquals(-4.2, domain.current.feelsLikeC, 0.001)
        assertEquals(90, domain.current.humidity)
        assertEquals(5.4, domain.current.windSpeedKmh, 0.001)
        assertEquals(3, domain.current.weatherCode)
        assertTrue(domain.current.isDay)
        assertEquals(2, domain.hourly.size)
        assertEquals(LocalDateTime.of(2026, 12, 27, 15, 0), domain.hourly.first().time)
        assertEquals(25, domain.hourly.last().precipitationProbability)
        assertEquals(2, domain.daily.size)
        assertEquals(LocalDate.of(2026, 12, 27), domain.daily.first().date)
        assertEquals(77, domain.daily.first().weatherCode)
        assertEquals(LocalDateTime.of(2026, 12, 27, 16, 1), domain.daily.first().sunset)
        assertEquals("Europe/Moscow", domain.timezone)
    }

    @Test
    fun geocodingJson_mapsLocalizedNameAndGracefullyHandlesMissingSections() {
        val raw = """{"results":[{"id":1,"name":" Москва ","latitude":55.75204,
            "longitude":37.61781,"country":"Россия","admin1":"Москва",
            "country_code":"RU","timezone":"Europe/Moscow"}]}"""
        val geo = json.decodeFromString(GeocodingResponseDto.serializer(), raw)
        val city = geo.results!!.single().toDomain()
        assertEquals("Москва", city.name)
        assertEquals("Москва, Россия", city.regionLine)
        assertEquals("RU", city.countryCode)

        val emptyForecast = json.decodeFromString(ForecastResponseDto.serializer(), "{}")
        assertNull(emptyForecast.toDomain())
    }
}
