package com.example.drivenext.ui.cars

import android.content.Context
import com.example.drivenext.domain.model.Car
import com.example.drivenext.ui.booking.BookingActivity
import com.example.drivenext.ui.details.CarDetailsActivity

/** Переходы с карточки автомобиля. */
object CarActions {

    fun openBooking(context: Context, car: Car) =
        context.startActivity(BookingActivity.intent(context, car.id))

    fun openDetails(context: Context, car: Car) =
        context.startActivity(CarDetailsActivity.intent(context, car.id))
}
