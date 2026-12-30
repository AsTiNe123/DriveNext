package com.example.drivenext.ui.common

import androidx.fragment.app.FragmentManager
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointForward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import java.util.Calendar
import java.util.TimeZone

/**
 * Последовательно показывает выбор даты (не раньше [minMillis]) и времени и возвращает момент
 * в миллисекундах UTC. MaterialDatePicker отдаёт полночь выбранного дня в UTC, поэтому год/месяц/день
 * читаем в UTC, а время собираем в часовом поясе устройства.
 */
fun FragmentManager.showDateTimePicker(
    title: String,
    initialMillis: Long,
    minMillis: Long,
    onPicked: (Long) -> Unit
) {
    val constraints = CalendarConstraints.Builder()
        .setValidator(DateValidatorPointForward.from(startOfDayUtc(minMillis)))
        .build()
    val datePicker = MaterialDatePicker.Builder.datePicker()
        .setTitleText(title)
        .setSelection(startOfDayUtc(initialMillis))
        .setCalendarConstraints(constraints)
        .build()

    datePicker.addOnPositiveButtonClickListener { selectedUtcMidnight ->
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = selectedUtcMidnight }
        val initial = Calendar.getInstance().apply { timeInMillis = initialMillis }

        val timePicker = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(initial.get(Calendar.HOUR_OF_DAY))
            .setMinute(initial.get(Calendar.MINUTE))
            .setTitleText(title)
            .build()
        timePicker.addOnPositiveButtonClickListener {
            val result = Calendar.getInstance().apply {
                clear()
                set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH), timePicker.hour, timePicker.minute)
            }
            onPicked(result.timeInMillis)
        }
        timePicker.show(this, "time_picker")
    }
    datePicker.show(this, "date_time_picker")
}

/** Полночь (UTC) того календарного дня, который по местному времени соответствует [millis]. */
private fun startOfDayUtc(millis: Long): Long {
    val local = Calendar.getInstance().apply { timeInMillis = millis }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis
}
