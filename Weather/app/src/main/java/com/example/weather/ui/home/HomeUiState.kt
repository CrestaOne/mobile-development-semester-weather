package com.example.weather.ui.home

import com.example.weather.domain.AppError
import com.example.weather.domain.CityWeather

data class HomeUiState(
    val cities: List<CityWeather> = emptyList(),
    val isInitialLoading: Boolean = true,
    val refreshingCityIds: Set<Long> = emptySet(),
    val error: AppError? = null
)

sealed interface HomeEvent {
    data object RefreshAll : HomeEvent
    data object ErrorShown : HomeEvent
}
