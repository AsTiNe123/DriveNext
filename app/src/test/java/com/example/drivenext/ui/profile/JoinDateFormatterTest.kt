package com.example.drivenext.ui.profile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class JoinDateFormatterTest {

    @Test
    fun formatsIsoTimestamp() {
        assertEquals("июле 2024", JoinDateFormatter.format("2024-07-15T10:20:30.123+00:00"))
    }

    @Test
    fun formatsPlainDate() {
        assertEquals("декабре 2023", JoinDateFormatter.format("2023-12-01"))
    }

    @Test
    fun returnsNullForInvalidInput() {
        assertNull(JoinDateFormatter.format(null))
        assertNull(JoinDateFormatter.format(""))
        assertNull(JoinDateFormatter.format("не дата"))
        assertNull(JoinDateFormatter.format("2024-13-01"))
    }
}
