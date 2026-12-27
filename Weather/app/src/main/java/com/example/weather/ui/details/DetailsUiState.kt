package com.example.weather.ui.details

import com.example.weather.domain.AppError
import com.example.weather.domain.CityWeather

data class DetailsUiState(
    val cityId: Long,
    val cityWeather: CityWeather? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isUsingCache: Boolean = false,
    val error: AppError? = null,
    val isDeleting: Boolean = false,
    val deleted: Boolean = false
)

sealed interface DetailsEvent {
    data object Refresh : DetailsEvent
    data object Delete : DetailsEvent
    data object ErrorShown : DetailsEvent
}
