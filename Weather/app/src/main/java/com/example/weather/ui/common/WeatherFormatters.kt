package com.example.weather.ui.common

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val monthsGenitive = listOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря"
)
private val monthsShort = listOf(
    "янв.", "февр.", "мар.", "апр.", "мая", "июн.",
    "июл.", "авг.", "сент.", "окт.", "нояб.", "дек."
)
private val weekdaysShort = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

/** −4° для отрицательных, 12° для положительных. Типографический минус U+2212. */
fun formatTemperature(celsius: Double): String {
    val rounded = celsius.roundToInt()
    val sign = if (rounded < 0) "−" else ""
    return "$sign${abs(rounded)}°"
}

fun formatDecimal(value: Double, digits: Int = 1): String =
    String.format(Locale.forLanguageTag("ru-RU"), "%.${digits}f", value)

fun formatHour(time: LocalDateTime): String =
    String.format(Locale.ROOT, "%02d:%02d", time.hour, time.minute)

fun formatShortWeekday(date: LocalDate): String = weekdaysShort[date.dayOfWeek.value - 1]

fun formatShortDate(date: LocalDate): String =
    "${date.dayOfMonth} ${monthsShort[date.monthValue - 1]}"

fun formatDayMonth(date: LocalDate): String =
    "${date.dayOfMonth} ${monthsGenitive[date.monthValue - 1]}"

enum class UpdatedDayRelation {
    TODAY,
    YESTERDAY,
    OTHER
}

data class UpdatedAtLabel(
    val relation: UpdatedDayRelation,
    val time: String,
    val date: String
)

/** Время последнего обновления в локальном часовом поясе устройства. */
fun formatUpdatedAt(
    timestamp: Long,
    nowMillis: Long,
    zone: ZoneId = ZoneId.systemDefault()
): UpdatedAtLabel {
    val zoned = Instant.ofEpochMilli(timestamp).atZone(zone)
    val nowDate = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val relation = when (ChronoUnit.DAYS.between(zoned.toLocalDate(), nowDate)) {
        0L -> UpdatedDayRelation.TODAY
        1L -> UpdatedDayRelation.YESTERDAY
        else -> UpdatedDayRelation.OTHER
    }
    return UpdatedAtLabel(
        relation = relation,
        time = String.format(Locale.ROOT, "%02d:%02d", zoned.hour, zoned.minute),
        date = formatDayMonth(zoned.toLocalDate())
    )
}
