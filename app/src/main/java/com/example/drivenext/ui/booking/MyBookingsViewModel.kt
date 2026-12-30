package com.example.drivenext.ui.booking

import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.drivenext.domain.model.Booking
import com.example.drivenext.domain.model.BookingState
import com.example.drivenext.domain.repository.BookingRepository
import com.example.drivenext.ui.common.BaseViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class MyBookingsViewModel(private val bookingRepository: BookingRepository) : BaseViewModel() {

    private val _bookings = MutableStateFlow<List<Booking>>(emptyList())
    val bookings: StateFlow<List<Booking>> = _bookings

    private val _loadFailed = MutableStateFlow(false)
    val loadFailed: StateFlow<Boolean> = _loadFailed

    /** Первая загрузка завершилась успешно (чтобы не показывать «Бронирований нет» до ответа сервера). */
    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded

    fun load() = launchRequest {
        withErrorMessage(LOAD_ERROR, onFailure = { _loadFailed.value = true }) {
            val now = System.currentTimeMillis()
            // Активные — сверху (ближайшие первыми), затем завершённые и отменённые (свежие первыми).
            val (active, rest) = bookingRepository.getBookings().partition { it.state(now) == BookingState.ACTIVE }
            _bookings.value = active.sortedBy { it.startAt } + rest.sortedByDescending { it.endAt }
            _loadFailed.value = false
            _loaded.value = true
        }
    }

    companion object {
        private const val LOAD_ERROR = "Не удалось загрузить данные. Попробуйте снова."

        fun factory(bookingRepository: BookingRepository) =
            viewModelFactory { initializer { MyBookingsViewModel(bookingRepository) } }
    }
}
