package com.example.weather

import com.example.weather.domain.AppError
import com.example.weather.domain.AppResult
import com.example.weather.domain.CityWeather
import com.example.weather.domain.SavedCity
import com.example.weather.fake.FakeWeatherRepository
import com.example.weather.ui.search.SearchEvent
import com.example.weather.ui.search.SearchMessage
import com.example.weather.ui.search.SearchViewModel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SearchViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @get:Rule
    val dispatcherRule = TestDispatcherRule(dispatcher)

    @Test
    fun query_isDebouncedAndProducesResults() = runTest(dispatcher) {
        val repository = FakeWeatherRepository()
        repository.searchHandler = { AppResult.Success(listOf(sampleSearchResult)) }
        val viewModel = SearchViewModel(repository)

        viewModel.onEvent(SearchEvent.QueryChanged("Москва"))
        advanceTimeBy(449)
        runCurrent()
        assertTrue(repository.searchQueries.isEmpty())
        assertFalse(viewModel.uiState.value.isSearching)

        advanceTimeBy(2)
        advanceUntilIdle()
        assertEquals(listOf("Москва"), repository.searchQueries)
        val state = viewModel.uiState.value
        assertEquals(listOf(sampleSearchResult), state.results)
        assertTrue(state.hasSearched)
        assertFalse(state.isSearching)
        assertNull(state.error)
    }

    @Test
    fun blankQuery_clearsPreviousResultsWithoutNewRequest() = runTest(dispatcher) {
        val repository = FakeWeatherRepository()
        repository.searchHandler = { AppResult.Success(listOf(sampleSearchResult)) }
        val viewModel = SearchViewModel(repository)
        viewModel.onEvent(SearchEvent.QueryChanged("Москва"))
        advanceTimeBy(451)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.results.size)

        viewModel.onEvent(SearchEvent.QueryChanged(""))
        advanceUntilIdle()

        assertEquals(1, repository.searchQueries.size)
        assertTrue(viewModel.uiState.value.results.isEmpty())
        assertFalse(viewModel.uiState.value.hasSearched)
    }

    @Test
    fun networkError_showsErrorAndRetryLoadsResults() = runTest(dispatcher) {
        val repository = FakeWeatherRepository()
        var attempts = 0
        repository.searchHandler = {
            attempts++
            if (attempts == 1) AppResult.Error(AppError.NETWORK)
            else AppResult.Success(listOf(sampleSearchResult))
        }
        val viewModel = SearchViewModel(repository)
        viewModel.onEvent(SearchEvent.QueryChanged("Москва"))
        advanceTimeBy(451)
        advanceUntilIdle()
        assertEquals(AppError.NETWORK, viewModel.uiState.value.error)
        assertTrue(viewModel.uiState.value.hasSearched)
        assertTrue(viewModel.uiState.value.results.isEmpty())

        viewModel.onEvent(SearchEvent.Retry)
        advanceUntilIdle()

        assertEquals(2, repository.searchQueries.size)
        assertNull(viewModel.uiState.value.error)
        assertEquals(listOf(sampleSearchResult), viewModel.uiState.value.results)
    }

    @Test
    fun addCity_reportsSuccessThenDuplicateWithoutSecondInsert() = runTest(dispatcher) {
        val repository = FakeWeatherRepository()
        repository.addHandler = { AppResult.Success(7L) }
        val viewModel = SearchViewModel(repository)
        viewModel.onEvent(SearchEvent.AddCity(sampleSearchResult))
        advanceUntilIdle()
        assertEquals(SearchMessage.CITY_ADDED, viewModel.uiState.value.message)
        assertEquals(1, repository.addCalls.size)
        assertTrue(viewModel.uiState.value.addingCoordinates.isEmpty())

        viewModel.onEvent(SearchEvent.MessageShown)
        repository.cityWeather.value = listOf(
            CityWeather(
                SavedCity(
                    id = 7L,
                    name = sampleSearchResult.name,
                    admin1 = sampleSearchResult.admin1,
                    country = sampleSearchResult.country,
                    latitude = sampleSearchResult.latitude,
                    longitude = sampleSearchResult.longitude,
                    countryCode = sampleSearchResult.countryCode
                )
            )
        )
        advanceUntilIdle()

        viewModel.onEvent(SearchEvent.AddCity(sampleSearchResult))
        advanceUntilIdle()
        assertEquals(SearchMessage.ALREADY_SAVED, viewModel.uiState.value.message)
        assertEquals(1, repository.addCalls.size)
    }

    @Test
    fun addCityError_isExposedInState() = runTest(dispatcher) {
        val repository = FakeWeatherRepository()
        repository.addHandler = { AppResult.Error(AppError.STORAGE) }
        val viewModel = SearchViewModel(repository)
        viewModel.onEvent(SearchEvent.AddCity(sampleSearchResult))
        advanceUntilIdle()

        assertEquals(AppError.STORAGE, viewModel.uiState.value.error)
        assertTrue(viewModel.uiState.value.addingCoordinates.isEmpty())
        viewModel.onEvent(SearchEvent.ErrorShown)
        assertNull(viewModel.uiState.value.error)
    }
}
