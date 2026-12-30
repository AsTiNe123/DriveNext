package com.example.drivenext.ui.main.settings

import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.drivenext.domain.model.UserProfile
import com.example.drivenext.domain.repository.ProfileRepository
import com.example.drivenext.ui.common.BaseViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class SettingsViewModel(private val profileRepository: ProfileRepository) : BaseViewModel() {

    private val _profile = MutableStateFlow<UserProfile?>(null)
    val profile: StateFlow<UserProfile?> = _profile

    private val _avatar = MutableStateFlow<ByteArray?>(null)
    val avatar: StateFlow<ByteArray?> = _avatar

    fun refresh() = launchRequest {
        _profile.value = profileRepository.getProfile()
        _avatar.value = profileRepository.loadAvatar()
    }

    companion object {
        fun factory(profileRepository: ProfileRepository) = viewModelFactory {
            initializer { SettingsViewModel(profileRepository) }
        }
    }
}
