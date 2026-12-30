package com.example.drivenext.ui.auth.login

import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.drivenext.R
import com.example.drivenext.domain.repository.AuthRepository
import com.example.drivenext.domain.validation.Validators
import com.example.drivenext.ui.common.BaseViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted

class LoginViewModel(private val authRepository: AuthRepository) : BaseViewModel() {

    private val credentials = MutableStateFlow("" to "")

    /** Кнопка «Войти» активна, только когда заполнены оба поля. */
    val isFormFilled: StateFlow<Boolean> = credentials
        .map { (email, password) -> email.isNotBlank() && password.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _emailError = MutableStateFlow<Int?>(null)
    val emailError: StateFlow<Int?> = _emailError

    private val loggedInChannel = Channel<Unit>(Channel.BUFFERED)
    val loggedIn: Flow<Unit> = loggedInChannel.receiveAsFlow()

    fun onCredentialsChanged(email: String, password: String) {
        credentials.value = email to password
        _emailError.value = null
    }

    fun signIn() {
        val (email, password) = credentials.value
        if (!Validators.isValidEmail(email)) {
            _emailError.value = R.string.error_invalid_email
            return
        }
        launchRequest {
            authRepository.signIn(email, password)
            loggedInChannel.send(Unit)
        }
    }

    fun googleOAuthUrl(): String = authRepository.googleOAuthUrl()

    fun onOAuthCallback(accessToken: String, refreshToken: String) {
        launchRequest {
            authRepository.completeOAuth(accessToken, refreshToken)
            loggedInChannel.send(Unit)
        }
    }

    fun onOAuthFailed(message: String) = postError(message)

    companion object {
        fun factory(authRepository: AuthRepository) = viewModelFactory {
            initializer { LoginViewModel(authRepository) }
        }
    }
}
