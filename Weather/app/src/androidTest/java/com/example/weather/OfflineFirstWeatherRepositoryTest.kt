package com.example.weather

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.weather.data.OfflineFirstWeatherRepository
import com.example.weather.data.local.WeatherDatabase
import com.example.weather.data.remote.CurrentWeatherDto
import com.example.weather.data.remote.DailyDto
import com.example.weather.data.remote.ForecastApiService
import com.example.weather.data.remote.ForecastResponseDto
import com.example.weather.data.remote.GeocodingApiService
import com.example.weather.data.remote.GeocodingResponseDto
import com.example.weather.data.remote.GeocodingResultDto
import com.example.weather.data.remote.HourlyDto
import com.example.weather.domain.AppError
import com.example.weather.domain.AppResult
import com.example.weather.domain.CitySearchResult
import com.example.weather.domain.TimeProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class OfflineFirstWeatherRepositoryTest {
    private lateinit var database: WeatherDatabase
    private lateinit var geocodingApi: FakeGeocodingApi
    private lateinit var forecastApi: FakeForecastApi
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }
    private val cityResult = CitySearchResult(
        name = "Москва",
        admin1 = "Москва",
        country = "Россия",
        latitude = 55.75204,
        longitude = 37.61781,
        countryCode = "RU"
    )

    @Before
    fun createEnvironment() {
        val context: Context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, WeatherDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        geocodingApi = FakeGeocodingApi()
        forecastApi = FakeForecastApi(sampleForecastDto())
    }

    @After
    fun closeDb() {
        database.close()
    }

    private fun newRepository(nowMillis: Long = 1_000L) = OfflineFirstWeatherRepository(
        weatherDao = database.weatherDao(),
        geocodingApi = geocodingApi,
        forecastApi = forecastApi,
        json = json,
        timeProvider = TimeProvider { nowMillis }
    )

    private fun sampleForecastDto(temperature: Double = -1.0, code: Int = 3) =
        ForecastResponseDto(
            timezone = "Europe/Moscow",
            current = CurrentWeatherDto(
                time = "2026-12-27T15:00",
                temperature2m = temperature,
                relativeHumidity2m = 90,
                apparentTemperature = temperature - 3.2,
                isDay = 1,
                precipitation = 0.0,
                weatherCode = code,
                windSpeed10m = 5.4
            ),
            hourly = HourlyDto(
                time = listOf("2026-12-27T15:00", "2026-12-27T16:00"),
                temperature2m = listOf(temperature, temperature - 0.5),
                weatherCode = listOf(code, 71),
                precipitationProbability = listOf(10, 25)
            ),
            daily = DailyDto(
                time = listOf("2026-12-27"),
                weatherCode = listOf(code),
                temperature2mMax = listOf(temperature + 0.9),
                temperature2mMin = listOf(temperature - 1.1),
                sunrise = listOf("2026-12-27T08:59"),
                sunset = listOf("2026-12-27T16:01"),
                precipitationProbabilityMax = listOf(0)
            )
        )

    @Test
    fun refreshSuccess_storesSnapshotInRoomAndEmitsDomainForecast() = runBlocking {
        val repository = newRepository()
        val id = (repository.addCity(cityResult) as AppResult.Success).data
        forecastApi.response = sampleForecastDto(temperature = -3.5, code = 71)

        val result = repository.refreshWeather(id)

        assertTrue(result is AppResult.Success)
        val cached = repository.observeCityWeather(id).first()
        assertNotNull(cached)
        assertEquals("Москва", cached?.city?.name)
        assertEquals(-3.5, cached?.weather?.current?.temperatureC ?: 0.0, 0.001)
        assertEquals(71, cached?.weather?.current?.weatherCode)
        assertEquals(2, cached?.weather?.hourly?.size)
        assertEquals(1_000L, cached?.updatedAt)
        assertEquals(55.75204, forecastApi.requests.last().first, 0.00001)
        assertEquals(37.61781, forecastApi.requests.last().second, 0.00001)
    }

    @Test
    fun networkFailure_keepsOldCacheAndErrorIsTyped() = runBlocking {
        val repository = newRepository(nowMillis = 1_000L)
        val id = (repository.addCity(cityResult) as AppResult.Success).data
        assertTrue(repository.refreshWeather(id) is AppResult.Success)

        forecastApi.failure = IOException("Нет сети")
        val result = repository.refreshWeather(id)

        assertTrue(result is AppResult.Error)
        assertEquals(AppError.NETWORK, (result as AppResult.Error).error)
        val cached = repository.observeCityWeather(id).first()
        assertEquals(-1.0, cached?.weather?.current?.temperatureC ?: 0.0, 0.001)
        assertEquals(1_000L, cached?.updatedAt)
    }

    @Test
    fun reopenedRepositoryWithoutNetwork_stillReadsCachedForecast() = runBlocking {
        val onlineRepository = newRepository(nowMillis = 1_000L)
        val id = (onlineRepository.addCity(cityResult) as AppResult.Success).data
        assertTrue(onlineRepository.refreshWeather(id) is AppResult.Success)

        forecastApi.failure = IOException("Самолётный режим")
        val reopenedRepository = newRepository(nowMillis = 9_000L)
        val refreshResult = reopenedRepository.refreshWeather(id)
        val cached = reopenedRepository.observeCityWeather(id).first()

        assertTrue(refreshResult is AppResult.Error)
        assertEquals(AppError.NETWORK, (refreshResult as AppResult.Error).error)
        assertNotNull(cached?.weather)
        assertEquals(-1.0, cached?.weather?.current?.temperatureC ?: 0.0, 0.001)
        assertEquals(1_000L, cached?.updatedAt)
        assertEquals(listOf("Москва"), reopenedRepository.observeCityWeather().first().map { it.city.name })
    }

    @Test
    fun searchCities_mapsLocalizedGeocodingResultsAndBlankQuerySkipsApi() = runBlocking {
        geocodingApi.response = GeocodingResponseDto(
            results = listOf(
                GeocodingResultDto(
                    id = 42L,
                    name = " Казань ",
                    latitude = 55.79,
                    longitude = 49.12,
                    country = "Россия",
                    admin1 = "Татарстан",
                    countryCode = "RU"
                )
            )
        )
        val repository = newRepository()

        val result = repository.searchCities("Казань")
        assertTrue(result is AppResult.Success)
        val city = (result as AppResult.Success).data.single()
        assertEquals("Казань", city.name)
        assertEquals("Татарстан, Россия", city.regionLine)
        assertEquals("RU", city.countryCode)
        assertEquals(1, geocodingApi.calls)

        val blank = repository.searchCities("   ")
        assertEquals(emptyList<CitySearchResult>(), (blank as AppResult.Success).data)
        assertEquals(1, geocodingApi.calls)
    }

    @Test
    fun duplicateCity_returnsExistingIdAndDeleteRemovesCache() = runBlocking {
        val repository = newRepository(nowMillis = 500L)
        val firstId = (repository.addCity(cityResult) as AppResult.Success).data
        val secondId = (repository.addCity(cityResult) as AppResult.Success).data
        assertEquals(firstId, secondId)
        assertEquals(1, repository.observeCityWeather().first().size)
        assertTrue(repository.refreshWeather(firstId) is AppResult.Success)

        assertTrue(repository.deleteCity(firstId) is AppResult.Success)

        assertNull(repository.observeCityWeather(firstId).first())
        assertTrue(repository.observeCityWeather().first().isEmpty())
        val missingRefresh = repository.refreshWeather(firstId)
        assertEquals(AppError.NOT_FOUND, (missingRefresh as AppResult.Error).error)
    }

    @Test
    fun invalidForecastResponse_returnsDataErrorAndKeepsCache() = runBlocking {
        val repository = newRepository(nowMillis = 700L)
        val id = (repository.addCity(cityResult) as AppResult.Success).data
        assertTrue(repository.refreshWeather(id) is AppResult.Success)

        forecastApi.response = ForecastResponseDto()
        val result = repository.refreshWeather(id)

        assertEquals(AppError.DATA, (result as AppResult.Error).error)
        val cached = repository.observeCityWeather(id).first()
        assertNotNull(cached?.weather)
        assertEquals(700L, cached?.updatedAt)
    }
}

private class FakeGeocodingApi : GeocodingApiService {
    var response = GeocodingResponseDto(results = null)
    var calls = 0

    override suspend fun searchCities(
        name: String,
        count: Int,
        language: String,
        format: String
    ): GeocodingResponseDto {
        calls++
        return response
    }
}

private class FakeForecastApi(var response: ForecastResponseDto) : ForecastApiService {
    var failure: Exception? = null
    val requests = mutableListOf<Pair<Double, Double>>()

    override suspend fun getForecast(
        latitude: Double,
        longitude: Double,
        current: String,
        hourly: String,
        daily: String,
        timezone: String,
        forecastDays: Int,
        windSpeedUnit: String
    ): ForecastResponseDto {
        requests += latitude to longitude
        failure?.let { throw it }
        return response
    }
}
