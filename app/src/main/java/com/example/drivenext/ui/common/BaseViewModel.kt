package com.example.drivenext.ui.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.drivenext.domain.ApiException
import com.example.drivenext.domain.AppException
import com.example.drivenext.domain.ConnectionException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** Общие для всех запросов к серверу события, которые UI обязан показать. */
sealed interface RequestEvent {
    /** Текст ошибки сервера для диалогового окна. */
    data class Error(val message: String) : RequestEvent

    /** Нет интернета: нужно показать экран No Connection. */
    data object NoConnection : RequestEvent
}

/**
 * База для ViewModel, выполняющих запросы к серверу: управляет индикатором загрузки,
 * превращает ошибки в [RequestEvent] и умеет повторить прерванный из-за сети запрос.
 */
abstract class BaseViewModel : ViewModel() {

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val eventsChannel = Channel<RequestEvent>(Channel.BUFFERED)
    val requestEvents: Flow<RequestEvent> = eventsChannel.receiveAsFlow()

    private var interruptedRequest: (suspend () -> Unit)? = null
    private var requestCounter = 0

    /**
     * Выполняет [block] с индикатором загрузки и единой обработкой ошибок.
     * Пока идёт другой запрос, вызов игнорируется, если не задан [replaceRunning]:
     * тогда предыдущий запрос отменяется (нужно, например, для поиска по мере ввода).
     */
    protected fun launchRequest(replaceRunning: Boolean = false, block: suspend () -> Unit) {
        if (_isLoading.value && !replaceRunning) return
        val requestId = ++requestCounter
        viewModelScope.launch {
            _isLoading.value = true
            try {
                block()
                interruptedRequest = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: ConnectionException) {
                interruptedRequest = block
                eventsChannel.send(RequestEvent.NoConnection)
            } catch (e: AppException) {
                eventsChannel.send(RequestEvent.Error(e.message ?: GENERIC_ERROR))
            } catch (e: Exception) {
                // Любая непредвиденная ошибка не должна ронять приложение.
                eventsChannel.send(RequestEvent.Error(GENERIC_ERROR))
            } finally {
                // Устаревший (заменённый новым) запрос не должен гасить индикатор нового.
                if (requestId == requestCounter) _isLoading.value = false
            }
        }
    }

    /**
     * Выполняет [block]; при любой ошибке вызывает [onFailure] и заменяет текст ошибки сервера на [message].
     * Отсутствие сети пробрасывается как есть, чтобы показать экран No Connection.
     */
    protected suspend fun <T> withErrorMessage(message: String, onFailure: () -> Unit = {}, block: suspend () -> T): T =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: ConnectionException) {
            onFailure()
            throw e
        } catch (e: Exception) {
            onFailure()
            throw ApiException(message)
        }

    /** Показывает ошибку в диалоге без выполнения запроса (например, отказ пользователя при OAuth). */
    protected fun postError(message: String) {
        viewModelScope.launch { eventsChannel.send(RequestEvent.Error(message)) }
    }

    /** Повторяет запрос, прерванный из-за отсутствия интернета (после возврата с экрана No Connection). */
    fun retryInterruptedRequest() {
        interruptedRequest?.let { launchRequest(block = it) }
    }

    fun cancelInterruptedRequest() {
        interruptedRequest = null
    }

    private companion object {
        const val GENERIC_ERROR = "Произошла непредвиденная ошибка. Попробуйте ещё раз."
    }
}
