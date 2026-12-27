package com.example.weather.data

import android.database.sqlite.SQLiteException
import android.util.Log
import com.example.weather.data.local.SavedCityEntity
import com.example.weather.data.local.WeatherDao
import com.example.weather.data.local.WeatherSnapshotEntity
import com.example.weather.data.remote.ForecastApiService
import com.example.weather.data.remote.ForecastResponseDto
import com.example.weather.data.remote.GeocodingApiService
import com.example.weather.data.remote.toDomain
import com.example.weather.domain.AppError
import com.example.weather.domain.AppResult
import com.example.weather.domain.CitySearchResult
import com.example.weather.domain.CityWeather
import com.example.weather.domain.SavedCity
import com.example.weather.domain.TimeProvider
import com.example.weather.domain.WeatherData
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException

/**
 * Offline-first репозиторий:
 * 1) UI всегда наблюдает город и прогноз из Room — кэш показывается сразу;
 * 2) refreshWeather() идёт в сеть, при успехе перезаписывает снимок в Room;
 * 3) при сетевой ошибке старый снимок остаётся и доступен без интернета.
 */
class OfflineFirstWeatherRepository(
    private val weatherDao: WeatherDao,
    private val geocodingApi: GeocodingApiService,
    private val forecastApi: ForecastApiService,
    private val json: Json,
    private val timeProvider: TimeProvider
) : WeatherRepository {

    override fun observeCityWeather(): Flow<List<CityWeather>> = combine(
        weatherDao.observeCities(),
        weatherDao.observeSnapshots()
    ) { cities, snapshots ->
        val snapshotsByCity = snapshots.associateBy { it.cityId }
        cities.map { city ->
            CityWeather(city = city.toDomain())
                .withCache(decodeSnapshot(snapshotsByCity[city.id]))
        }
    }

    override fun observeCityWeather(cityId: Long): Flow<CityWeather?> = combine(
        weatherDao.observeCity(cityId),
        weatherDao.observeSnapshot(cityId)
    ) { city, snapshot ->
        city?.let { entity ->
            CityWeather(city = entity.toDomain()).withCache(decodeSnapshot(snapshot))
        }
    }

    override suspend fun searchCities(query: String): AppResult<List<CitySearchResult>> {
        val normalized = query.trim()
        if (normalized.isEmpty()) return AppResult.Success(emptyList())
        return safely {
            geocodingApi.searchCities(name = normalized).results.orEmpty()
                .filter { it.name.isNotBlank() }
                .map { it.toDomain() }
        }
    }

    override suspend fun addCity(city: CitySearchResult): AppResult<Long> = safely {
        val existingId = weatherDao.findCityId(city.latitude, city.longitude)
        if (existingId != null) return@safely existingId
        val insertedId = weatherDao.insertCity(city.toEntity())
        if (insertedId > 0L) {
            insertedId
        } else {
            weatherDao.findCityId(city.latitude, city.longitude)
                ?: throw IllegalStateException("Не удалось сохранить город")
        }
    }

    override suspend fun deleteCity(cityId: Long): AppResult<Unit> = safely {
        // Внешний ключ weather_snapshots.cityId настроен на ON DELETE CASCADE.
        weatherDao.deleteCity(cityId)
    }

    override suspend fun refreshWeather(cityId: Long): AppResult<Unit> = safely {
        val city = weatherDao.getCity(cityId) ?: throw CityNotFoundException()
        val response = forecastApi.getForecast(city.latitude, city.longitude)
        if (response.toDomain() == null) throw InvalidWeatherDataException()
        val payload = json.encodeToString(ForecastResponseDto.serializer(), response)
        weatherDao.upsertSnapshot(
            WeatherSnapshotEntity(
                cityId = cityId,
                payload = payload,
                updatedAt = timeProvider.nowMillis()
            )
        )
    }

    private fun decodeSnapshot(snapshot: WeatherSnapshotEntity?): CachedWeather? {
        if (snapshot == null) return null
        return try {
            val dto = json.decodeFromString(ForecastResponseDto.serializer(), snapshot.payload)
            dto.toDomain()?.let { CachedWeather(it, snapshot.updatedAt) }
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private suspend fun <T> safely(block: suspend () -> T): AppResult<T> = try {
        AppResult.Success(block())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (exception: Exception) {
        Log.w("WeatherRepository", "Операция завершилась ошибкой", exception)
        AppResult.Error(mapError(exception), exception)
    }

    private fun mapError(exception: Exception): AppError = when (exception) {
        is CityNotFoundException -> AppError.NOT_FOUND
        is InvalidWeatherDataException -> AppError.DATA
        is IOException -> AppError.NETWORK
        is HttpException -> AppError.SERVER
        is SerializationException -> AppError.DATA
        is SQLiteException -> AppError.STORAGE
        else -> AppError.UNKNOWN
    }

    private data class CachedWeather(val weather: WeatherData, val updatedAt: Long)

    private fun CityWeather.withCache(cache: CachedWeather?): CityWeather =
        copy(weather = cache?.weather, updatedAt = cache?.updatedAt)

    private fun SavedCityEntity.toDomain() = SavedCity(
        id = id,
        name = name,
        admin1 = admin1,
        country = country,
        latitude = latitude,
        longitude = longitude,
        countryCode = countryCode
    )

    private fun CitySearchResult.toEntity() = SavedCityEntity(
        name = name,
        admin1 = admin1,
        country = country,
        latitude = latitude,
        longitude = longitude,
        countryCode = countryCode
    )
}

private class CityNotFoundException : Exception("Город не найден")
private class InvalidWeatherDataException : Exception("Некорректный ответ прогноза")
