package com.example.drivenext.ui.details

import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.drivenext.domain.model.Car
import com.example.drivenext.domain.repository.CarRepository
import com.example.drivenext.domain.repository.FavoritesRepository
import com.example.drivenext.ui.common.BaseViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn

class CarDetailsViewModel(
    private val carId: Long,
    private val carRepository: CarRepository,
    private val favoritesRepository: FavoritesRepository
) : BaseViewModel() {

    private val _car = MutableStateFlow<Car?>(null)
    val car: StateFlow<Car?> = _car

    private val _loadFailed = MutableStateFlow(false)
    val loadFailed: StateFlow<Boolean> = _loadFailed

    /** Автомобиль в избранном (локальная БД Room, обновляется автоматически). */
    val isFavorite: StateFlow<Boolean> = favoritesRepository.observeIsFavorite(carId)
        .catch { emit(false) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    init {
        load()
    }

    fun load() = launchRequest {
        withErrorMessage(LOAD_ERROR, onFailure = { _loadFailed.value = true }) {
            _car.value = carRepository.getCar(carId)
            _loadFailed.value = false
        }
    }

    fun toggleFavorite() {
        val car = _car.value ?: return
        launchRequest {
            withErrorMessage(FAVORITE_ERROR) { favoritesRepository.toggle(car) }
        }
    }

    companion object {
        const val LOAD_ERROR = "Не удалось загрузить данные. Попробуйте снова."
        const val FAVORITE_ERROR = "Не удалось добавить в избранное. Попробуйте снова."

        fun factory(carId: Long, carRepository: CarRepository, favoritesRepository: FavoritesRepository) =
            viewModelFactory { initializer { CarDetailsViewModel(carId, carRepository, favoritesRepository) } }
    }
}
