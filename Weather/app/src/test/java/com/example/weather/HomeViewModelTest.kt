package com.example.weather

import com.example.weather.domain.AppError
import com.example.weather.domain.AppResult
import com.example.weather.domain.CityWeather
import com.example.weather.fake.FakeWeatherRepository
import com.example.weather.ui.home.HomeEvent
import com.example.weather.ui.home.HomeViewModel
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {
    @get:Rule
    val dispatcherRule = TestDispatcherRule()

    private val cached = CityWeather(sampleCity, sampleWeather, 1_700_000_000_000L)

    @Test
    fun cachedCities_areShownAndRefreshedAutomatically() = runTest {
        val repository = FakeWeatherRepository(listOf(cached))
        val viewModel = HomeViewModel(repository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isInitialLoading)
        assertEquals(listOf(cached), state.cities)
        assertEquals(listOf(1L), repository.refreshCalls)
        assertEquals(emptySet<Long>(), state.refreshingCityIds)
        assertNull(state.error)
    }

    @Test
    fun failedRefresh_keepsCachedWeatherAndShowsError() = runTest {
        val repository = FakeWeatherRepository(listOf(cached))
        repository.refreshHandler = { AppResult.Error(AppError.NETWORK) }
        val viewModel = HomeViewModel(repository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.cities.single().weather)
        assertEquals(AppError.NETWORK, state.error)
        assertEquals(emptySet<Long>(), state.refreshingCityIds)

        viewModel.onEvent(HomeEvent.ErrorShown)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun refreshAllEvent_refreshesEverySavedCity() = runTest {
        val secondCity = cached.copy(city = sampleCity.copy(id = 2L, name = "Казань"))
        val repository = FakeWeatherRepository(listOf(cached, secondCity))
        val viewModel = HomeViewModel(repository)
        advanceUntilIdle()
        repository.refreshCalls.clear()

        viewModel.onEvent(HomeEvent.RefreshAll)
        advanceUntilIdle()

        assertEquals(setOf(1L, 2L), repository.refreshCalls.toSet())
        assertEquals(2, repository.refreshCalls.size)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun successfulRefresh_clearsPreviousNetworkError() = runTest {
        val repository = FakeWeatherRepository(listOf(cached))
        repository.refreshHandler = { AppResult.Error(AppError.NETWORK) }
        val viewModel = HomeViewModel(repository)
        advanceUntilIdle()
        assertEquals(AppError.NETWORK, viewModel.uiState.value.error)

        repository.refreshHandler = { AppResult.Success(Unit) }
        viewModel.onEvent(HomeEvent.RefreshAll)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.error)
    }
}
