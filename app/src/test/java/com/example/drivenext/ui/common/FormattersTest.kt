package com.example.drivenext.ui.common

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class FormattersTest {

    @Test
    fun daysAreDeclined() {
        assertEquals("1 день", Formatters.days(1))
        assertEquals("3 дня", Formatters.days(3))
        assertEquals("5 дней", Formatters.days(5))
        assertEquals("11 дней", Formatters.days(11))
        assertEquals("21 день", Formatters.days(21))
        assertEquals("22 дня", Formatters.days(22))
    }

    @Test
    fun dateTimeUsesGenitiveMonth() {
        val zone = ZoneId.of("UTC")
        val millis = ZonedDateTime.of(2024, 9, 27, 8, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals("08:00, 27 сентября 2024", Formatters.dateTime(millis, zone))
        assertEquals("27 сентября 2024", Formatters.date(millis, zone))
    }
}
