package com.example.drivenext.domain.repository

import com.example.drivenext.domain.model.Car

interface CarRepository {
    suspend fun downloadPhoto(path: String): ByteArray

    /** Автомобиль по идентификатору. */
    suspend fun getCar(id: Long): Car

    /** Все доступные для аренды автомобили. */
    suspend fun getCars(): List<Car>

    /** Автомобили, у которых марка или модель содержит [query] (без учёта регистра). */
    suspend fun searchCars(query: String): List<Car>
}
