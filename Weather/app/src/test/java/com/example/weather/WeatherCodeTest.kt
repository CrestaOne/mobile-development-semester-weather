package com.example.weather

import com.example.weather.domain.WeatherKind
import com.example.weather.domain.weatherCondition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class WeatherCodeTest {

    @Test
    fun wmoCodes_mapToRussianDescriptionsAndKinds() {
        assertEquals("Ясно", weatherCondition(0).description)
        assertEquals(WeatherKind.CLEAR, weatherCondition(0).kind)
        assertEquals(WeatherKind.CLOUDY, weatherCondition(3).kind)
        assertEquals(WeatherKind.FOG, weatherCondition(45).kind)
        assertEquals("Сильный дождь", weatherCondition(65).description)
        assertEquals(WeatherKind.RAIN, weatherCondition(65).kind)
        assertEquals(WeatherKind.SNOW, weatherCondition(75).kind)
        assertEquals("Гроза", weatherCondition(95).description)
        assertEquals(WeatherKind.THUNDERSTORM, weatherCondition(95).kind)
    }

    @Test
    fun unknownCode_isHandledWithoutException() {
        val condition = weatherCondition(404)
        assertEquals(404, condition.code)
        assertEquals("Неизвестная погода", condition.description)
        assertEquals(WeatherKind.UNKNOWN, condition.kind)
    }

    @Test
    fun differentCodes_haveDifferentDescriptions() {
        assertNotEquals(weatherCondition(61).description, weatherCondition(71).description)
    }
}
