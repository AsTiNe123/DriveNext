package com.example.drivenext.ui.main.home

import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewmodel.initializer
import com.example.drivenext.domain.model.Car
import com.example.drivenext.domain.repository.CarRepository
import com.example.drivenext.ui.common.BaseViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class HomeViewModel(private val carRepository: CarRepository) : BaseViewModel() {

    private val _cars = MutableStateFlow<List<Car>>(emptyList())
    val cars: StateFlow<List<Car>> = _cars

    /** Последняя загрузка закончилась ошибкой: на экране показывается сообщение и кнопка повтора. */
    private val _loadFailed = MutableStateFlow(false)
    val loadFailed: StateFlow<Boolean> = _loadFailed

    init {
        loadCars()
    }

    fun loadCars() = launchRequest {
        withErrorMessage(LOAD_ERROR, onFailure = { _loadFailed.value = true }) {
            _cars.value = carRepository.getCars()
            _loadFailed.value = false
        }
    }

    companion object {
        const val LOAD_ERROR = "Не удалось загрузить данные. Попробуйте снова."

        fun factory(carRepository: CarRepository) = viewModelFactory {
            initializer { HomeViewModel(carRepository) }
        }
    }
}
