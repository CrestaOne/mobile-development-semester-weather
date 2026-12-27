package com.example.weather.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.weather.ui.details.DetailsScreen
import com.example.weather.ui.details.DetailsViewModel
import com.example.weather.ui.home.HomeScreen
import com.example.weather.ui.home.HomeViewModel
import com.example.weather.ui.search.SearchScreen
import com.example.weather.ui.search.SearchViewModel
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object SearchRoute

/** Типизированный аргумент навигации: город передаётся как Long, без строкового route. */
@Serializable
data class CityDetailsRoute(val cityId: Long)

@Composable
fun WeatherApp() {
    val navController = rememberNavController()
    Surface(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = HomeRoute
        ) {
            composable<HomeRoute> {
                HomeScreen(
                    viewModel = viewModel(factory = HomeViewModel.Factory),
                    onAddCity = { navController.navigate(SearchRoute) },
                    onCityClick = { cityId ->
                        navController.navigate(CityDetailsRoute(cityId))
                    }
                )
            }
            composable<SearchRoute> {
                SearchScreen(
                    viewModel = viewModel(factory = SearchViewModel.Factory),
                    onBack = { navController.popBackStack() }
                )
            }
            composable<CityDetailsRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<CityDetailsRoute>()
                DetailsScreen(
                    viewModel = viewModel(
                        key = "city-details-${route.cityId}",
                        factory = DetailsViewModel.factory(route.cityId)
                    ),
                    onBack = { navController.popBackStack() },
                    onDeleted = { navController.popBackStack() }
                )
            }
        }
    }
}
