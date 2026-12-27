package com.example.weather.ui.details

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
 * Экран деталей сам не ходит в сеть или Room. Он отправляет события Refresh /
 * Delete в репозиторий и собирает DetailsUiState из потока наблюдения.
 */
class DetailsViewModel(
    private val repository: WeatherRepository,
    private val cityId: Long
) : ViewModel() {

    private val _uiState = MutableStateFlow(DetailsUiState(cityId = cityId))
    val uiState: StateFlow<DetailsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeCityWeather(cityId).collect { cityWeather ->
                _uiState.update {
                    it.copy(
                        cityWeather = cityWeather,
                        isLoading = false,
                        isUsingCache = if (cityWeather?.weather == null) false else it.isUsingCache
                    )
                }
            }
        }
        refresh()
    }

    fun onEvent(event: DetailsEvent) {
        when (event) {
            DetailsEvent.Refresh -> refresh()
            DetailsEvent.Delete -> deleteCity()
            DetailsEvent.ErrorShown -> _uiState.update { it.copy(error = null) }
        }
    }

    private fun refresh() {
        if (_uiState.value.isRefreshing) return
        _uiState.update { it.copy(isRefreshing = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.refreshWeather(cityId)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        isRefreshing = false,
                        isUsingCache = false,
                        error = null
                    )
                }
                is AppResult.Error -> _uiState.update { state ->
                    state.copy(
                        isRefreshing = false,
                        isUsingCache = state.cityWeather?.weather != null,
                        error = result.error
                    )
                }
            }
        }
    }

    private fun deleteCity() {
        if (_uiState.value.isDeleting) return
        _uiState.update { it.copy(isDeleting = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.deleteCity(cityId)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(isDeleting = false, deleted = true)
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(isDeleting = false, error = result.error)
                }
            }
        }
    }

    companion object {
        fun factory(cityId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[APPLICATION_KEY] as WeatherApplication
                DetailsViewModel(
                    repository = application.container.weatherRepository,
                    cityId = cityId
                )
            }
        }
    }
}
