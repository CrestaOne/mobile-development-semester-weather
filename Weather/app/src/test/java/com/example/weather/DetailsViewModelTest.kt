package com.example.weather

import com.example.weather.domain.AppError
import com.example.weather.domain.AppResult
import com.example.weather.domain.CityWeather
import com.example.weather.fake.FakeWeatherRepository
import com.example.weather.ui.details.DetailsEvent
import com.example.weather.ui.details.DetailsViewModel
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DetailsViewModelTest {
    @get:Rule
    val dispatcherRule = TestDispatcherRule()

    private val cached = CityWeather(sampleCity, sampleWeather, 1_700_000_000_000L)

    @Test
    fun cachedForecast_isShownAndRefreshedOnOpen() = runTest {
        val repository = FakeWeatherRepository(listOf(cached))
        val viewModel = DetailsViewModel(repository, 1L)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isRefreshing)
        assertFalse(state.isUsingCache)
        assertEquals(sampleWeather, state.cityWeather?.weather)
        assertEquals(listOf(1L), repository.refreshCalls)
    }

    @Test
    fun failedRefreshWithCache_setsOfflineNoticeAndKeepsWeather() = runTest {
        val repository = FakeWeatherRepository(listOf(cached))
        repository.refreshHandler = { AppResult.Error(AppError.NETWORK) }
        val viewModel = DetailsViewModel(repository, 1L)
        advanceUntilIdle()

        var state = viewModel.uiState.value
        assertEquals(AppError.NETWORK, state.error)
        assertTrue(state.isUsingCache)
        assertNotNull(state.cityWeather?.weather)
        viewModel.onEvent(DetailsEvent.ErrorShown)
        state = viewModel.uiState.value
        assertNull(state.error)
        assertTrue(state.isUsingCache)
    }

    @Test
    fun failedRefreshWithoutCache_showsErrorAndNoWeather() = runTest {
        val repository = FakeWeatherRepository(
            listOf(CityWeather(sampleCity, weather = null, updatedAt = null))
        )
        repository.refreshHandler = { AppResult.Error(AppError.NETWORK) }
        val viewModel = DetailsViewModel(repository, 1L)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(AppError.NETWORK, state.error)
        assertFalse(state.isUsingCache)
        assertNull(state.cityWeather?.weather)
        assertFalse(state.isRefreshing)
    }

    @Test
    fun deleteSuccess_setsDeletedAndCallsRepository() = runTest {
        val repository = FakeWeatherRepository(listOf(cached))
        val viewModel = DetailsViewModel(repository, 1L)
        advanceUntilIdle()

        viewModel.onEvent(DetailsEvent.Delete)
        advanceUntilIdle()

        assertEquals(listOf(1L), repository.deleteCalls)
        assertTrue(viewModel.uiState.value.deleted)
        assertFalse(viewModel.uiState.value.isDeleting)
    }

    @Test
    fun deleteFailure_keepsCityAndShowsStorageError() = runTest {
        val repository = FakeWeatherRepository(listOf(cached))
        repository.deleteHandler = { AppResult.Error(AppError.STORAGE) }
        val viewModel = DetailsViewModel(repository, 1L)
        advanceUntilIdle()

        viewModel.onEvent(DetailsEvent.Delete)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.deleted)
        assertEquals(AppError.STORAGE, viewModel.uiState.value.error)
        assertNotNull(viewModel.uiState.value.cityWeather)
    }
}
