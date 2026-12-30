package com.example.drivenext.ui.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.drivenext.domain.ConnectionException
import com.example.drivenext.domain.network.NetworkChecker
import com.example.drivenext.domain.repository.AuthRepository
import com.example.drivenext.domain.repository.OnboardingRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

enum class SplashDestination { NO_CONNECTION, ONBOARDING, AUTH, MAIN }

class SplashViewModel(
    private val networkChecker: NetworkChecker,
    private val onboardingRepository: OnboardingRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val destinationChannel = Channel<SplashDestination>(Channel.BUFFERED)
    val destination: Flow<SplashDestination> = destinationChannel.receiveAsFlow()

    private var started = false

    /** Запускается один раз: повторные вызовы (например, после поворота экрана) игнорируются. */
    fun start(skipDelay: Boolean) {
        if (started) return
        started = true
        viewModelScope.launch {
            if (!skipDelay) delay(SPLASH_DELAY_MS)
            destinationChannel.send(resolveDestination())
        }
    }

    private suspend fun resolveDestination(): SplashDestination = when {
        !networkChecker.isInternetAvailable() -> SplashDestination.NO_CONNECTION
        !onboardingRepository.isOnboardingCompleted -> SplashDestination.ONBOARDING
        else -> resolveByToken()
    }

    /** Главный экран — только при действительном токене, иначе экран входа/регистрации. */
    private suspend fun resolveByToken(): SplashDestination {
        if (!authRepository.hasStoredSession()) return SplashDestination.AUTH
        return try {
            if (authRepository.restoreSession()) SplashDestination.MAIN else SplashDestination.AUTH
        } catch (e: ConnectionException) {
            SplashDestination.NO_CONNECTION
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            SplashDestination.AUTH
        }
    }

    private companion object {
        const val SPLASH_DELAY_MS = 2500L
    }
}
