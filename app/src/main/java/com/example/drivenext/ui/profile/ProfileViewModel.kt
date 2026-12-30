package com.example.drivenext.ui.profile

import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.drivenext.domain.model.UserProfile
import com.example.drivenext.domain.repository.AuthRepository
import com.example.drivenext.domain.repository.ProfileRepository
import com.example.drivenext.ui.common.BaseViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow

class ProfileViewModel(
    private val profileRepository: ProfileRepository,
    private val authRepository: AuthRepository
) : BaseViewModel() {

    private val _profile = MutableStateFlow<UserProfile?>(null)
    val profile: StateFlow<UserProfile?> = _profile

    private val _avatar = MutableStateFlow<ByteArray?>(null)
    val avatar: StateFlow<ByteArray?> = _avatar

    private val signedOutChannel = Channel<Unit>(Channel.BUFFERED)
    val signedOut: Flow<Unit> = signedOutChannel.receiveAsFlow()

    init {
        load()
    }

    fun load() = launchRequest {
        _profile.value = profileRepository.getProfile()
        _avatar.value = profileRepository.loadAvatar()
    }

    /** Загружает выбранное фото как новый аватар и сразу показывает его. */
    fun changeAvatar(uri: String) = launchRequest {
        profileRepository.updateAvatar(uri)
        _avatar.value = profileRepository.loadAvatar()
    }

    fun signOut() {
        authRepository.signOut()
        signedOutChannel.trySend(Unit)
    }

    companion object {
        fun factory(profileRepository: ProfileRepository, authRepository: AuthRepository) = viewModelFactory {
            initializer { ProfileViewModel(profileRepository, authRepository) }
        }
    }
}
