package com.example.weather.ui.search

import com.example.weather.domain.AppError
import com.example.weather.domain.CitySearchResult
import com.example.weather.domain.Coordinates

data class SearchUiState(
    val query: String = "",
    val results: List<CitySearchResult> = emptyList(),
    val isSearching: Boolean = false,
    val hasSearched: Boolean = false,
    val error: AppError? = null,
    val savedCoordinates: Set<Coordinates> = emptySet(),
    val addingCoordinates: Set<Coordinates> = emptySet(),
    val message: SearchMessage? = null
)

enum class SearchMessage {
    CITY_ADDED,
    ALREADY_SAVED
}

sealed interface SearchEvent {
    data class QueryChanged(val query: String) : SearchEvent
    data object Retry : SearchEvent
    data class AddCity(val city: CitySearchResult) : SearchEvent
    data object MessageShown : SearchEvent
    data object ErrorShown : SearchEvent
}
