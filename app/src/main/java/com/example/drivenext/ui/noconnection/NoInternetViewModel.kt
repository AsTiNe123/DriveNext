package com.example.drivenext.ui.noconnection

import androidx.lifecycle.ViewModel
import com.example.drivenext.domain.network.NetworkChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class RetryResult { SUCCESS, FAILED }

class NoInternetViewModel(private val networkChecker: NetworkChecker) : ViewModel() {

    private val _retryResult = MutableStateFlow<RetryResult?>(null)
    val retryResult: StateFlow<RetryResult?> = _retryResult

    fun retry() {
        _retryResult.value = if (networkChecker.isInternetAvailable()) RetryResult.SUCCESS else RetryResult.FAILED
    }

    /** Вызывается после обработки результата, чтобы он не сработал повторно. */
    fun onResultHandled() {
        _retryResult.value = null
    }
}
