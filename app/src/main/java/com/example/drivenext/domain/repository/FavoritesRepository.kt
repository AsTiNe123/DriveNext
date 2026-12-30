package com.example.drivenext.domain.repository

import com.example.drivenext.domain.model.Car
import kotlinx.coroutines.flow.Flow

/** Избранные автомобили текущего пользователя (хранятся локально в Room). */
interface FavoritesRepository {
    fun observeFavorites(): Flow<List<Car>>

    fun observeIsFavorite(carId: Long): Flow<Boolean>

    /** Добавляет автомобиль в избранное или удаляет из него; возвращает true, если теперь он в избранном. */
    suspend fun toggle(car: Car): Boolean
}
