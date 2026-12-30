package com.example.drivenext.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatorsTest {

    @Test
    fun email() {
        assertTrue(Validators.isValidEmail("name@domainname.com"))
        assertTrue(Validators.isValidEmail("ivan.petrov@mail.ru"))
        assertFalse(Validators.isValidEmail("name@domainname"))
        assertFalse(Validators.isValidEmail("name.domain.com"))
        assertFalse(Validators.isValidEmail(""))
    }

    @Test
    fun birthDateUsesMonthDayYear() {
        assertTrue(Validators.isValidBirthDate("01/31/1990"))
        assertFalse(Validators.isValidBirthDate("31/01/1990"))
        assertFalse(Validators.isValidBirthDate("02/30/1990"))
        assertFalse(Validators.isValidBirthDate("01/31/2999"))
        assertFalse(Validators.isValidBirthDate("1/3/1990"))
    }

    @Test
    fun issueDateUsesDayMonthYear() {
        assertTrue(Validators.isValidIssueDate("31/01/2020"))
        assertFalse(Validators.isValidIssueDate("01/31/2020"))
        assertFalse(Validators.isValidIssueDate("31/01/2999"))
    }

    @Test
    fun licenseNumberHasTenCharacters() {
        assertTrue(Validators.isValidLicenseNumber("1234567890"))
        assertFalse(Validators.isValidLicenseNumber("123456789"))
        assertFalse(Validators.isValidLicenseNumber("12345678901"))
    }

    @Test
    fun convertsToIso() {
        assertEquals("1990-01-31", Validators.toIsoDate("01/31/1990", "MM/dd/yyyy"))
        assertEquals("2020-01-31", Validators.toIsoDate("31/01/2020", "dd/MM/yyyy"))
    }
}
