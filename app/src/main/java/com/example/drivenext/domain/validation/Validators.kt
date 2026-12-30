package com.example.drivenext.domain.validation

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Validators {

    const val LICENSE_NUMBER_LENGTH = 10
    private const val MIN_YEAR = 1900

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$")

    fun isValidEmail(email: String): Boolean = EMAIL_REGEX.matches(email.trim())

    /** Дата рождения в формате MM/DD/YYYY: существующая календарная дата, не в будущем. */
    fun isValidBirthDate(value: String): Boolean = isValidPastDate(value, "MM/dd/yyyy")

    /** Дата выдачи удостоверения в формате DD/MM/YYYY: существующая календарная дата, не в будущем. */
    fun isValidIssueDate(value: String): Boolean = isValidPastDate(value, "dd/MM/yyyy")

    fun isValidLicenseNumber(value: String): Boolean = value.trim().length == LICENSE_NUMBER_LENGTH

    /** Преобразует дату из формата [pattern] в ISO (yyyy-MM-dd) для хранения в БД. */
    fun toIsoDate(value: String, pattern: String): String {
        val parsed = parse(value, pattern) ?: throw IllegalArgumentException("Некорректная дата: $value")
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(parsed)
    }

    private fun isValidPastDate(value: String, pattern: String): Boolean {
        val trimmed = value.trim()
        if (trimmed.length != pattern.length) return false
        val date = parse(trimmed, pattern) ?: return false
        val year = SimpleDateFormat("yyyy", Locale.US).format(date).toInt()
        return year >= MIN_YEAR && !date.after(Date())
    }

    private fun parse(value: String, pattern: String): Date? {
        val format = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
        return try {
            format.parse(value.trim())
        } catch (e: java.text.ParseException) {
            null
        }
    }
}
