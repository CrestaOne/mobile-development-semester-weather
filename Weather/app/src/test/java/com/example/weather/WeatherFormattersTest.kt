package com.example.weather

import com.example.weather.ui.common.UpdatedDayRelation
import com.example.weather.ui.common.formatDecimal
import com.example.weather.ui.common.formatHour
import com.example.weather.ui.common.formatShortDate
import com.example.weather.ui.common.formatShortWeekday
import com.example.weather.ui.common.formatTemperature
import com.example.weather.ui.common.formatUpdatedAt
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

class WeatherFormattersTest {
    private val zone = ZoneId.of("Europe/Moscow")

    private fun millis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone).toInstant().toEpochMilli()

    @Test
    fun temperature_roundsAndUsesTypographicMinus() {
        assertEquals("−4°", formatTemperature(-4.2))
        assertEquals("0°", formatTemperature(-0.4))
        assertEquals("13°", formatTemperature(12.6))
        assertEquals("25°", formatTemperature(25.0))
    }

    @Test
    fun decimal_usesRussianComma() {
        assertEquals("5,4", formatDecimal(5.4))
        assertEquals("0,0", formatDecimal(0.0))
        assertEquals("12,35", formatDecimal(12.345, 2))
    }

    @Test
    fun dateAndTime_areFormattedInRussian() {
        assertEquals("08:59", formatHour(LocalDateTime.of(2026, 12, 27, 8, 59)))
        assertEquals("Вс", formatShortWeekday(LocalDate.of(2026, 12, 27)))
        assertEquals("27 дек.", formatShortDate(LocalDate.of(2026, 12, 27)))
    }

    @Test
    fun updatedAt_detectsTodayYesterdayAndOlderDate() {
        val now = millis(2026, 12, 27, 18, 0)
        val today = formatUpdatedAt(millis(2026, 12, 27, 15, 7), now, zone)
        assertEquals(UpdatedDayRelation.TODAY, today.relation)
        assertEquals("15:07", today.time)
        assertEquals("27 декабря", today.date)

        val yesterday = formatUpdatedAt(millis(2026, 12, 26, 23, 55), now, zone)
        assertEquals(UpdatedDayRelation.YESTERDAY, yesterday.relation)
        assertEquals("23:55", yesterday.time)
        assertEquals("26 декабря", yesterday.date)

        val older = formatUpdatedAt(millis(2026, 12, 20, 9, 5), now, zone)
        assertEquals(UpdatedDayRelation.OTHER, older.relation)
        assertEquals("20 декабря", older.date)
        assertEquals("09:05", older.time)
    }
}
