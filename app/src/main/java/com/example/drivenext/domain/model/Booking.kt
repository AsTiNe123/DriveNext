package com.example.drivenext.domain.model

enum class BookingStatus(val dbValue: String) {
    APPROVED("approved"),
    CANCELLED("cancelled");

    companion object {
        fun fromDb(value: String): BookingStatus = entries.firstOrNull { it.dbValue == value } ?: APPROVED
    }
}

/** Состояние бронирования с точки зрения пользователя. */
enum class BookingState { ACTIVE, COMPLETED, CANCELLED }

data class Booking(
    val id: Long,
    val car: Car,
    /** Начало и конец аренды, мс с начала эпохи (UTC). */
    val startAt: Long,
    val endAt: Long,
    val address: String,
    val price: BookingPrice,
    val status: BookingStatus
) {
    /** Одобренное бронирование активно, пока аренда не закончилась. */
    fun state(now: Long): BookingState = when {
        status == BookingStatus.CANCELLED -> BookingState.CANCELLED
        endAt > now -> BookingState.ACTIVE
        else -> BookingState.COMPLETED
    }
}

/** Данные для создания бронирования. */
data class NewBooking(
    val carId: Long,
    val startAt: Long,
    val endAt: Long,
    val address: String,
    val price: BookingPrice
)

data class BookingPrice(
    val days: Int,
    val pricePerDay: Int,
    val insurancePerDay: Int,
    val rentTotal: Int,
    val insuranceTotal: Int,
    val total: Int,
    val deposit: Int
)
