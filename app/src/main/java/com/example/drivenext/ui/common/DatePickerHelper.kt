package com.example.drivenext.ui.common

import androidx.fragment.app.FragmentManager
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointBackward
import com.google.android.material.datepicker.MaterialDatePicker
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Показывает MaterialDatePicker (только прошедшие даты) и возвращает выбранную дату строкой в формате [pattern].
 * MaterialDatePicker отдаёт дату как миллисекунды UTC полуночи, поэтому и форматируем в UTC —
 * иначе в часовых поясах западнее UTC дата сдвинется на день назад.
 */
fun FragmentManager.showPastDatePicker(title: String, pattern: String, onPicked: (String) -> Unit) {
    val constraints = CalendarConstraints.Builder()
        .setValidator(DateValidatorPointBackward.now())
        .build()
    val picker = MaterialDatePicker.Builder.datePicker()
        .setTitleText(title)
        .setCalendarConstraints(constraints)
        .build()
    picker.addOnPositiveButtonClickListener { selectedDateUtcMillis ->
        val format = SimpleDateFormat(pattern, Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        onPicked(format.format(Date(selectedDateUtcMillis)))
    }
    picker.show(this, "date_picker")
}
