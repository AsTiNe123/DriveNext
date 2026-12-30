package com.example.drivenext.domain.repository

import com.example.drivenext.domain.model.Booking
import com.example.drivenext.domain.model.NewBooking

interface BookingRepository {
    suspend fun createBooking(booking: NewBooking): Booking

    /** Бронирования текущего пользователя, новые сверху. */
    suspend fun getBookings(): List<Booking>

    suspend fun getBooking(id: Long): Booking

    suspend fun cancelBooking(id: Long)
}
