package com.example.weather.domain

/** Типизированные ошибки, которые слой данных возвращает без привязки к Android-ресурсам. */
enum class AppError {
    NETWORK,
    SERVER,
    DATA,
    STORAGE,
    NOT_FOUND,
    UNKNOWN
}

sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(val error: AppError, val cause: Throwable? = null) : AppResult<Nothing>
}
