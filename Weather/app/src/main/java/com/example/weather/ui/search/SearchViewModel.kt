package com.example.weather.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.weather.WeatherApplication
import com.example.weather.data.WeatherRepository
import com.example.weather.domain.AppResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SearchViewModel(
    private val repository: WeatherRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            repository.observeCityWeather()
                .map { cities -> cities.map { it.city.coordinates }.toSet() }
                .distinctUntilChanged()
                .collect { saved ->
                    _uiState.update { it.copy(savedCoordinates = saved) }
                }
        }
    }

    fun onEvent(event: SearchEvent) {
        when (event) {
            is SearchEvent.QueryChanged -> onQueryChanged(event.query)
            SearchEvent.Retry -> startSearch(_uiState.value.query, debounce = false)
            is SearchEvent.AddCity -> addCity(event.city)
            SearchEvent.MessageShown -> _uiState.update { it.copy(message = null) }
            SearchEvent.ErrorShown -> _uiState.update { it.copy(error = null) }
        }
    }

    private fun onQueryChanged(query: String) {
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                query = query,
                results = emptyList(),
                isSearching = false,
                hasSearched = false,
                error = null
            )
        }
        if (query.isNotBlank()) startSearch(query, debounce = true)
    }

    private fun startSearch(query: String, debounce: Boolean) {
        val normalized = query.trim()
        if (normalized.isEmpty()) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (debounce) delay(SEARCH_DEBOUNCE_MS)
            _uiState.update { it.copy(isSearching = true, error = null) }
            when (val result = repository.searchCities(normalized)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        results = result.data,
                        isSearching = false,
                        hasSearched = true,
                        error = null
                    )
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(
                        results = emptyList(),
                        isSearching = false,
                        hasSearched = true,
                        error = result.error
                    )
                }
            }
        }
    }

    private fun addCity(city: com.example.weather.domain.CitySearchResult) {
        val coordinates = city.coordinates
        if (coordinates in _uiState.value.savedCoordinates) {
            _uiState.update { it.copy(message = SearchMessage.ALREADY_SAVED) }
            return
        }
        if (coordinates in _uiState.value.addingCoordinates) return
        _uiState.update {
            it.copy(
                addingCoordinates = it.addingCoordinates + coordinates,
                error = null
            )
        }
        viewModelScope.launch {
            when (val result = repository.addCity(city)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        addingCoordinates = it.addingCoordinates - coordinates,
                        message = SearchMessage.CITY_ADDED
                    )
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(
                        addingCoordinates = it.addingCoordinates - coordinates,
                        error = result.error
                    )
                }
            }
        }
    }

    companion object {
        const val SEARCH_DEBOUNCE_MS = 450L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[APPLICATION_KEY] as WeatherApplication
                SearchViewModel(application.container.weatherRepository)
            }
        }
    }
}
