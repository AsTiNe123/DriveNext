package com.example.drivenext.ui.common

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Форматирование дат и сумм для экранов бронирования. */
object Formatters {

    private val RU = Locale.forLanguageTag("ru")
    private val DATE_TIME = DateTimeFormatter.ofPattern("HH:mm, d MMMM yyyy", RU)
    private val DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", RU)

    /** «08:00, 27 сентября 2024» */
    fun dateTime(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        DATE_TIME.format(Instant.ofEpochMilli(epochMillis).atZone(zone))

    /** «27 сентября 2024» */
    fun date(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        DATE.format(Instant.ofEpochMilli(epochMillis).atZone(zone))

    /** «2500 ₽» */
    fun price(value: Int): String = "$value ₽"

    /** «3 дня» — с правильным склонением. */
    fun days(count: Int): String {
        val mod100 = count % 100
        val mod10 = count % 10
        val word = when {
            mod100 in 11..14 -> "дней"
            mod10 == 1 -> "день"
            mod10 in 2..4 -> "дня"
            else -> "дней"
        }
        return "$count $word"
    }
}
