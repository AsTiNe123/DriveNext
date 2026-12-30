package com.example.drivenext.domain.booking

import com.example.drivenext.domain.model.BookingPrice
import com.example.drivenext.domain.model.Car

object BookingPriceCalculator {

    /** Стоимость страховки за сутки, ₽. */
    const val INSURANCE_PER_DAY = 300

    private const val DAY_MS = 24L * 60 * 60 * 1000

    /** Число суток аренды: неполные сутки округляются вверх, минимум одни. */
    fun days(startAt: Long, endAt: Long): Int {
        val duration = (endAt - startAt).coerceAtLeast(0)
        return ((duration + DAY_MS - 1) / DAY_MS).toInt().coerceAtLeast(1)
    }

    fun calculate(car: Car, startAt: Long, endAt: Long): BookingPrice {
        val days = days(startAt, endAt)
        val rent = days * car.pricePerDay
        val insurance = days * INSURANCE_PER_DAY
        return BookingPrice(
            days = days,
            pricePerDay = car.pricePerDay,
            insurancePerDay = INSURANCE_PER_DAY,
            rentTotal = rent,
            insuranceTotal = insurance,
            total = rent + insurance,
            deposit = car.deposit
        )
    }
}
