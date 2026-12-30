package com.example.drivenext.ui.booking

import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.drivenext.domain.booking.BookingPriceCalculator
import com.example.drivenext.domain.model.BookingPrice
import com.example.drivenext.domain.model.Car
import com.example.drivenext.domain.model.NewBooking
import com.example.drivenext.domain.repository.BookingRepository
import com.example.drivenext.domain.repository.CarRepository
import com.example.drivenext.ui.common.BaseViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn

class BookingViewModel(
    private val carId: Long,
    private val carRepository: CarRepository,
    private val bookingRepository: BookingRepository
) : BaseViewModel() {

    private val _car = MutableStateFlow<Car?>(null)
    val car: StateFlow<Car?> = _car

    private val _loadFailed = MutableStateFlow(false)
    val loadFailed: StateFlow<Boolean> = _loadFailed

    private val _startAt = MutableStateFlow(defaultStart())
    val startAt: StateFlow<Long> = _startAt

    private val _endAt = MutableStateFlow(_startAt.value + DEFAULT_DURATION_MS)
    val endAt: StateFlow<Long> = _endAt

    /** Стоимость пересчитывается при смене автомобиля или дат. */
    val price: StateFlow<BookingPrice?> = combine(_car, _startAt, _endAt) { car, start, end ->
        car?.let { BookingPriceCalculator.calculate(it, start, end) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val createdChannel = Channel<Unit>(Channel.BUFFERED)
    val bookingCreated: Flow<Unit> = createdChannel.receiveAsFlow()

    init {
        load()
    }

    fun load() = launchRequest {
        withErrorMessage(LOAD_ERROR, onFailure = { _loadFailed.value = true }) {
            _car.value = carRepository.getCar(carId)
            _loadFailed.value = false
        }
    }

    /** Начало аренды выбрано; конец сдвигается, чтобы период не стал отрицательным. */
    fun onStartPicked(millis: Long) {
        if (millis < System.currentTimeMillis() - PAST_TOLERANCE_MS) {
            postError(START_IN_PAST_ERROR)
            return
        }
        val duration = (_endAt.value - _startAt.value).coerceAtLeast(MIN_DURATION_MS)
        _startAt.value = millis
        if (_endAt.value <= millis) _endAt.value = millis + duration
    }

    fun onEndPicked(millis: Long) {
        if (millis <= _startAt.value) {
            postError(PERIOD_ERROR)
            return
        }
        _endAt.value = millis
    }

    fun confirm() {
        val car = _car.value ?: return
        val price = price.value ?: return
        launchRequest {
            withErrorMessage(CREATE_ERROR) {
                bookingRepository.createBooking(
                    NewBooking(car.id, _startAt.value, _endAt.value, car.address, price)
                )
            }
            createdChannel.send(Unit)
        }
    }

    companion object {
        private const val LOAD_ERROR = "Не удалось загрузить данные. Попробуйте снова."
        private const val CREATE_ERROR = "Не удалось оформить бронирование. Попробуйте снова."
        private const val PERIOD_ERROR = "Конец аренды должен быть позже начала."
        private const val START_IN_PAST_ERROR = "Начало аренды не может быть в прошлом."
        private const val HOUR_MS = 60L * 60 * 1000
        private const val MIN_DURATION_MS = HOUR_MS
        private const val DEFAULT_DURATION_MS = 3 * 24 * HOUR_MS
        private const val PAST_TOLERANCE_MS = 60_000L

        /** Ближайший полный час (обычно «08:00»-подобное время, как в макете). */
        private fun defaultStart(): Long = (System.currentTimeMillis() / HOUR_MS + 1) * HOUR_MS

        fun factory(carId: Long, carRepository: CarRepository, bookingRepository: BookingRepository) =
            viewModelFactory { initializer { BookingViewModel(carId, carRepository, bookingRepository) } }
    }
}
