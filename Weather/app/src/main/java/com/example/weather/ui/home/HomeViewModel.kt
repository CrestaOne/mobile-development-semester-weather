package com.example.weather.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.weather.WeatherApplication
import com.example.weather.data.WeatherRepository
import com.example.weather.domain.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * HomeViewModel обрабатывает события экрана и преобразует доменные данные в
 * HomeUiState. Кэш из Room приходит первым; после него для новых городов
 * автоматически запускается обновление из сети.
 */
class HomeViewModel(
    private val repository: WeatherRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()
    private val autoRefreshedCityIds = mutableSetOf<Long>()

    init {
        viewModelScope.launch {
            repository.observeCityWeather().collect { cities ->
                _uiState.update { it.copy(cities = cities, isInitialLoading = false) }
                cities.forEach { cityWeather ->
                    val cityId = cityWeather.city.id
                    if (autoRefreshedCityIds.add(cityId)) refreshCity(cityId)
                }
            }
        }
    }

    fun onEvent(event: HomeEvent) {
        when (event) {
            HomeEvent.RefreshAll -> {
                _uiState.value.cities.forEach { cityWeather ->
                    refreshCity(cityWeather.city.id)
                }
            }
            HomeEvent.ErrorShown -> _uiState.update { it.copy(error = null) }
        }
    }

    private fun refreshCity(cityId: Long) {
        if (cityId in _uiState.value.refreshingCityIds) return
        _uiState.update { it.copy(refreshingCityIds = it.refreshingCityIds + cityId) }
        viewModelScope.launch {
            val result = repository.refreshWeather(cityId)
            _uiState.update { state ->
                state.copy(
                    refreshingCityIds = state.refreshingCityIds - cityId,
                    // Успешное обновление снимает старую сетевую ошибку,
                    // например после возврата из оффлайн-режима.
                    error = if (result is AppResult.Error) result.error else null
                )
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[APPLICATION_KEY] as WeatherApplication
                HomeViewModel(application.container.weatherRepository)
            }
        }
    }
}
