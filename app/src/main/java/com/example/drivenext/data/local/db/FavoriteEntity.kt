package com.example.drivenext.data.local.db

import androidx.room.Entity

/** Избранный автомобиль пользователя; хранится снимок данных, чтобы список работал без сети. */
@Entity(tableName = "favorites", primaryKeys = ["userId", "carId"])
data class FavoriteEntity(
    val userId: String,
    val carId: Long,
    val brand: String,
    val model: String,
    val pricePerDay: Int,
    val transmission: String,
    val fuel: String,
    val colorHex: String,
    val seats: Int,
    val year: Int,
    val address: String,
    val description: String,
    val deposit: Int,
    val addedAt: Long,
    val coverPhotoPath: String? = null
)
