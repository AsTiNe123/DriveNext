package com.example.drivenext.ui.booking

import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.drivenext.domain.AppException
import com.example.drivenext.domain.ConnectionException
import com.example.drivenext.domain.model.Booking
import com.example.drivenext.domain.model.UserProfile
import com.example.drivenext.domain.repository.BookingRepository
import com.example.drivenext.domain.repository.ProfileRepository
import com.example.drivenext.ui.common.BaseViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow

class BookingDetailsViewModel(
    private val bookingId: Long,
    private val bookingRepository: BookingRepository,
    private val profileRepository: ProfileRepository
) : BaseViewModel() {

    private val _booking = MutableStateFlow<Booking?>(null)
    val booking: StateFlow<Booking?> = _booking

    /** Профиль водителя; null, если его не удалось получить (тогда ФИО и номер ВУ не показываются). */
    private val _driver = MutableStateFlow<UserProfile?>(null)
    val driver: StateFlow<UserProfile?> = _driver

    private val _loadFailed = MutableStateFlow(false)
    val loadFailed: StateFlow<Boolean> = _loadFailed

    private val cancelledChannel = Channel<Unit>(Channel.BUFFERED)
    val cancelled: Flow<Unit> = cancelledChannel.receiveAsFlow()

    init {
        load()
    }

    fun load() = launchRequest {
        withErrorMessage(LOAD_ERROR, onFailure = { _loadFailed.value = true }) {
            _booking.value = bookingRepository.getBooking(bookingId)
            _driver.value = try {
                profileRepository.getProfile()
            } catch (e: ConnectionException) {
                throw e
            } catch (e: AppException) {
                null
            }
            _loadFailed.value = false
        }
    }

    fun cancelBooking() = launchRequest {
        withErrorMessage(CANCEL_ERROR) { bookingRepository.cancelBooking(bookingId) }
        cancelledChannel.send(Unit)
    }

    companion object {
        private const val LOAD_ERROR = "Не удалось загрузить данные. Попробуйте снова."
        private const val CANCEL_ERROR = "Не удалось отменить бронирование. Попробуйте снова."

        fun factory(bookingId: Long, bookingRepository: BookingRepository, profileRepository: ProfileRepository) =
            viewModelFactory { initializer { BookingDetailsViewModel(bookingId, bookingRepository, profileRepository) } }
    }
}
