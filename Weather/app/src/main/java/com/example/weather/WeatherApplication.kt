package com.example.weather

import android.app.Application
import com.example.weather.data.AppContainer
import com.example.weather.data.DefaultAppContainer

class WeatherApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
    }
}
