package com.example.drivenext.data.local

import com.example.drivenext.data.local.db.FavoriteDao
import com.example.drivenext.data.local.db.FavoriteEntity
import com.example.drivenext.domain.model.Car
import com.example.drivenext.domain.repository.FavoritesRepository
import com.example.drivenext.domain.repository.SessionStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.transform
import com.example.drivenext.domain.AppException
import com.example.drivenext.domain.repository.CarRepository

/** Избранное в локальной БД Room; у каждого пользователя свой список. */
class FavoritesRepositoryImpl(
    private val dao: FavoriteDao,
    private val sessionStorage: SessionStorage,
    private val catalog: CarRepository
) : FavoritesRepository {

    override fun observeFavorites(): Flow<List<Car>> {
        val userId = sessionStorage.session?.userId ?: return emptyFlow()
        return dao.observeAll(userId).transform { list ->
            emit(list.map { it.toCar() })
            val migrated = list.filter { it.coverPhotoPath == "" }
            if (migrated.isNotEmpty()) {
                val cars = try {
                    catalog.getCars().associateBy { it.id }
                } catch (e: AppException) {
                    return@transform
                }
                for (entry in migrated) {
                    dao.restoreCover(userId, entry.carId, cars[entry.carId]?.photoPaths?.firstOrNull())
                }
            }
        }
    }

    override fun observeIsFavorite(carId: Long): Flow<Boolean> {
        val userId = sessionStorage.session?.userId ?: return emptyFlow()
        return dao.observeExists(userId, carId)
    }

    override suspend fun toggle(car: Car): Boolean {
        val userId = sessionStorage.session?.userId ?: error("Нет активной сессии")
        return if (dao.exists(userId, car.id)) {
            dao.delete(userId, car.id)
            false
        } else {
            dao.insert(car.toEntity(userId))
            true
        }
    }

    private fun Car.toEntity(userId: String) = FavoriteEntity(
        userId = userId, carId = id, brand = brand, model = model, pricePerDay = pricePerDay,
        transmission = transmission, fuel = fuel, colorHex = colorHex, seats = seats, year = year,
        address = address, description = description, deposit = deposit, addedAt = System.currentTimeMillis(),
        coverPhotoPath = photoPaths.firstOrNull()
    )

    private fun FavoriteEntity.toCar() = Car(
        id = carId, brand = brand, model = model, pricePerDay = pricePerDay, transmission = transmission,
        fuel = fuel, colorHex = colorHex, seats = seats, year = year,
        address = address, description = description, deposit = deposit, photoPaths = listOfNotNull(coverPhotoPath?.takeIf(String::isNotBlank))
    )
}
