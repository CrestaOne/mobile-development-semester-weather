package com.example.weather.domain

enum class WeatherKind {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    RAIN,
    SNOW,
    THUNDERSTORM,
    UNKNOWN
}

data class WeatherCondition(
    val code: Int,
    val description: String,
    val kind: WeatherKind
)

/** WMO weather interpretation codes, которые возвращает Open-Meteo. */
fun weatherCondition(code: Int): WeatherCondition = when (code) {
    0 -> WeatherCondition(code, "Ясно", WeatherKind.CLEAR)
    1 -> WeatherCondition(code, "Преимущественно ясно", WeatherKind.PARTLY_CLOUDY)
    2 -> WeatherCondition(code, "Переменная облачность", WeatherKind.PARTLY_CLOUDY)
    3 -> WeatherCondition(code, "Пасмурно", WeatherKind.CLOUDY)
    45 -> WeatherCondition(code, "Туман", WeatherKind.FOG)
    48 -> WeatherCondition(code, "Туман с изморозью", WeatherKind.FOG)
    51 -> WeatherCondition(code, "Небольшая морось", WeatherKind.RAIN)
    53 -> WeatherCondition(code, "Морось", WeatherKind.RAIN)
    55 -> WeatherCondition(code, "Сильная морось", WeatherKind.RAIN)
    56 -> WeatherCondition(code, "Слабая ледяная морось", WeatherKind.RAIN)
    57 -> WeatherCondition(code, "Сильная ледяная морось", WeatherKind.RAIN)
    61 -> WeatherCondition(code, "Небольшой дождь", WeatherKind.RAIN)
    63 -> WeatherCondition(code, "Дождь", WeatherKind.RAIN)
    65 -> WeatherCondition(code, "Сильный дождь", WeatherKind.RAIN)
    66 -> WeatherCondition(code, "Слабый ледяной дождь", WeatherKind.RAIN)
    67 -> WeatherCondition(code, "Сильный ледяной дождь", WeatherKind.RAIN)
    71 -> WeatherCondition(code, "Небольшой снег", WeatherKind.SNOW)
    73 -> WeatherCondition(code, "Снег", WeatherKind.SNOW)
    75 -> WeatherCondition(code, "Сильный снег", WeatherKind.SNOW)
    77 -> WeatherCondition(code, "Снежные зёрна", WeatherKind.SNOW)
    80 -> WeatherCondition(code, "Небольшой ливень", WeatherKind.RAIN)
    81 -> WeatherCondition(code, "Ливень", WeatherKind.RAIN)
    82 -> WeatherCondition(code, "Сильный ливень", WeatherKind.RAIN)
    85 -> WeatherCondition(code, "Небольшой снегопад", WeatherKind.SNOW)
    86 -> WeatherCondition(code, "Сильный снегопад", WeatherKind.SNOW)
    95 -> WeatherCondition(code, "Гроза", WeatherKind.THUNDERSTORM)
    96 -> WeatherCondition(code, "Гроза с небольшим градом", WeatherKind.THUNDERSTORM)
    99 -> WeatherCondition(code, "Гроза с сильным градом", WeatherKind.THUNDERSTORM)
    else -> WeatherCondition(code, "Неизвестная погода", WeatherKind.UNKNOWN)
}
