package com.example.weather.data

import android.content.Context
import androidx.room.Room
import com.example.weather.data.local.WeatherDatabase
import com.example.weather.data.remote.ForecastApiService
import com.example.weather.data.remote.GeocodingApiService
import com.example.weather.domain.TimeProvider
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit

interface AppContainer {
    val weatherRepository: WeatherRepository
}

class DefaultAppContainer(context: Context) : AppContainer {
    private val appContext = context.applicationContext
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    private val geocodingRetrofit by lazy {
        createRetrofit("https://geocoding-api.open-meteo.com/")
    }
    private val forecastRetrofit by lazy {
        createRetrofit("https://api.open-meteo.com/")
    }
    private val database by lazy {
        WeatherDatabase.getDatabase(appContext)
    }
    private val geocodingApi by lazy {
        geocodingRetrofit.create(GeocodingApiService::class.java)
    }
    private val forecastApi by lazy {
        forecastRetrofit.create(ForecastApiService::class.java)
    }

    override val weatherRepository: WeatherRepository by lazy {
        OfflineFirstWeatherRepository(
            weatherDao = database.weatherDao(),
            geocodingApi = geocodingApi,
            forecastApi = forecastApi,
            json = json,
            timeProvider = TimeProvider { System.currentTimeMillis() }
        )
    }

    private fun createRetrofit(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
}
