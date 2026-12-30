package com.example.drivenext.domain.model

data class Car(
    val id: Long,
    val brand: String,
    val model: String,
    val pricePerDay: Int,
    val transmission: String,
    val fuel: String,
    /** Цвет кузова в формате #RRGGBB, используется для иллюстрации автомобиля. */
    val colorHex: String,
    val seats: Int,
    val year: Int,
    val address: String = "",
    val description: String = "",
    /** Возвращаемый депозит, ₽. */
    val deposit: Int = 0,
    val photoPaths: List<String> = emptyList()
)
