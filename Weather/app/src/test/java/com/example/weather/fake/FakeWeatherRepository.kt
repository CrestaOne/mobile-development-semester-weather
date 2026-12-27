package com.example.weather.fake

import com.example.weather.data.WeatherRepository
import com.example.weather.domain.AppResult
import com.example.weather.domain.CitySearchResult
import com.example.weather.domain.CityWeather
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeWeatherRepository(initial: List<CityWeather> = emptyList()) : WeatherRepository {
    val cityWeather = MutableStateFlow(initial)
    val refreshCalls = mutableListOf<Long>()
    val addCalls = mutableListOf<CitySearchResult>()
    val deleteCalls = mutableListOf<Long>()
    val searchQueries = mutableListOf<String>()

    var searchHandler: suspend (String) -> AppResult<List<CitySearchResult>> =
        { AppResult.Success(emptyList()) }
    var addHandler: suspend (CitySearchResult) -> AppResult<Long> = { AppResult.Success(1L) }
    var deleteHandler: suspend (Long) -> AppResult<Unit> = { AppResult.Success(Unit) }
    var refreshHandler: suspend (Long) -> AppResult<Unit> = { AppResult.Success(Unit) }

    override fun observeCityWeather(): Flow<List<CityWeather>> = cityWeather

    override fun observeCityWeather(cityId: Long): Flow<CityWeather?> =
        cityWeather.map { cities -> cities.firstOrNull { it.city.id == cityId } }

    override suspend fun searchCities(query: String): AppResult<List<CitySearchResult>> {
        searchQueries += query
        return searchHandler(query)
    }

    override suspend fun addCity(city: CitySearchResult): AppResult<Long> {
        addCalls += city
        return addHandler(city)
    }

    override suspend fun deleteCity(cityId: Long): AppResult<Unit> {
        deleteCalls += cityId
        return deleteHandler(cityId)
    }

    override suspend fun refreshWeather(cityId: Long): AppResult<Unit> {
        refreshCalls += cityId
        return refreshHandler(cityId)
    }
}
