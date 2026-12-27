package com.example.weather.data

import com.example.weather.domain.AppResult
import com.example.weather.domain.CitySearchResult
import com.example.weather.domain.CityWeather
import kotlinx.coroutines.flow.Flow

/**
 * Единственный источник правды для UI. ViewModel не знает о Room и Retrofit,
 * а получает уже собранные доменные модели и типизированные результаты.
 */
interface WeatherRepository {
    fun observeCityWeather(): Flow<List<CityWeather>>
    fun observeCityWeather(cityId: Long): Flow<CityWeather?>
    suspend fun searchCities(query: String): AppResult<List<CitySearchResult>>
    suspend fun addCity(city: CitySearchResult): AppResult<Long>
    suspend fun deleteCity(cityId: Long): AppResult<Unit>
    suspend fun refreshWeather(cityId: Long): AppResult<Unit>
}
