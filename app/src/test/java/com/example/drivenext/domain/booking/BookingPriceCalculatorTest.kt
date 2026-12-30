package com.example.drivenext.domain.booking

import com.example.drivenext.domain.model.Car
import org.junit.Assert.assertEquals
import org.junit.Test

class BookingPriceCalculatorTest {

    private val car = Car(
        id = 1, brand = "Mercedes-Benz", model = "S 500 Sedan", pricePerDay = 2500,
        transmission = "A/T", fuel = "Бензин", colorHex = "#000000", seats = 5, year = 2023,
        deposit = 15000
    )
    private val hour = 60L * 60 * 1000
    private val day = 24 * hour

    @Test
    fun threeDaysMatchesFigmaExample() {
        val price = BookingPriceCalculator.calculate(car, 0, 3 * day)
        assertEquals(3, price.days)
        assertEquals(7500, price.rentTotal)
        assertEquals(900, price.insuranceTotal)
        assertEquals(8400, price.total)
        assertEquals(15000, price.deposit)
    }

    @Test
    fun partialDayIsRoundedUp() {
        assertEquals(2, BookingPriceCalculator.days(0, day + hour))
    }

    @Test
    fun minimumIsOneDay() {
        assertEquals(1, BookingPriceCalculator.days(0, hour))
        assertEquals(1, BookingPriceCalculator.days(5 * hour, 0))
    }
}
