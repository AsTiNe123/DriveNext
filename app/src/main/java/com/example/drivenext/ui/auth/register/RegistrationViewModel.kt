package com.example.drivenext.ui.auth.register

import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.drivenext.R
import com.example.drivenext.domain.model.Gender
import com.example.drivenext.domain.model.RegistrationData
import com.example.drivenext.domain.repository.AuthRepository
import com.example.drivenext.domain.repository.ProfileRepository
import com.example.drivenext.domain.validation.Validators
import com.example.drivenext.ui.common.BaseViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update

enum class PhotoTarget { AVATAR, LICENSE, PASSPORT }

/** Данные, введённые на всех шагах регистрации; хранятся во ViewModel, чтобы «Назад» не терял ввод. */
data class RegistrationDraft(
    val email: String = "",
    val password: String = "",
    val repeatPassword: String = "",
    val termsAccepted: Boolean = false,
    val lastName: String = "",
    val firstName: String = "",
    val middleName: String = "",
    val birthDate: String = "",
    val gender: Gender? = null,
    val licenseNumber: String = "",
    val licenseIssueDate: String = "",
    val avatarUri: String? = null,
    val licensePhotoUri: String? = null,
    val passportPhotoUri: String? = null
) {
    /** Обязательные поля шага 2 заполнены (кнопка «Далее» активна). */
    val isStep2Filled: Boolean
        get() = lastName.isNotBlank() && firstName.isNotBlank() && birthDate.isNotBlank() && gender != null

    /** Обязательные текстовые поля шага 3 заполнены (кнопка «Далее» активна). */
    val isStep3Filled: Boolean
        get() = licenseNumber.isNotBlank() && licenseIssueDate.isNotBlank()
}

class RegistrationViewModel(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository
) : BaseViewModel() {

    private val _draft = MutableStateFlow(RegistrationDraft())
    val draft: StateFlow<RegistrationDraft> = _draft

    private val registeredChannel = Channel<Unit>(Channel.BUFFERED)
    val registered: Flow<Unit> = registeredChannel.receiveAsFlow()

    /** Куда сохранить выбранное фото; хранится здесь, чтобы пережить пересоздание экрана. */
    var pendingPhotoTarget: PhotoTarget? = null
    var pendingCameraUri: Uri? = null

    /** Аккаунт уже создан на сервере: при повторе после сбоя сети повторная регистрация не нужна. */
    private var accountCreated = false

    fun update(transform: (RegistrationDraft) -> RegistrationDraft) = _draft.update(transform)

    @StringRes
    fun step1Error(): Int? {
        val d = _draft.value
        return when {
            !Validators.isValidEmail(d.email) -> R.string.error_invalid_email
            d.password.isEmpty() || d.repeatPassword.isEmpty() -> R.string.error_fill_required
            d.password != d.repeatPassword -> R.string.error_passwords_mismatch
            !d.termsAccepted -> R.string.error_terms_required
            else -> null
        }
    }

    @StringRes
    fun step2Error(): Int? {
        val d = _draft.value
        return when {
            !d.isStep2Filled -> R.string.error_fill_required
            !Validators.isValidBirthDate(d.birthDate) -> R.string.error_invalid_birth_date
            else -> null
        }
    }

    @StringRes
    fun step3Error(): Int? {
        val d = _draft.value
        return when {
            !d.isStep3Filled -> R.string.error_fill_required
            !Validators.isValidLicenseNumber(d.licenseNumber) -> R.string.error_license_length
            !Validators.isValidIssueDate(d.licenseIssueDate) -> R.string.error_invalid_issue_date
            d.licensePhotoUri == null || d.passportPhotoUri == null -> R.string.error_photos_required
            else -> null
        }
    }

    /** Завершает регистрацию: создаёт аккаунт, загружает фото и сохраняет профиль. */
    fun submit() {
        val d = _draft.value
        val gender = d.gender ?: return
        val licensePhoto = d.licensePhotoUri ?: return
        val passportPhoto = d.passportPhotoUri ?: return
        val data = RegistrationData(
            email = d.email.trim(),
            password = d.password,
            lastName = d.lastName,
            firstName = d.firstName,
            middleName = d.middleName.ifBlank { null },
            birthDate = d.birthDate,
            gender = gender,
            licenseNumber = d.licenseNumber,
            licenseIssueDate = d.licenseIssueDate,
            avatarUri = d.avatarUri,
            licensePhotoUri = licensePhoto,
            passportPhotoUri = passportPhoto
        )
        launchRequest {
            if (!accountCreated) {
                authRepository.signUp(data.email, data.password)
                accountCreated = true
            }
            profileRepository.saveProfile(data)
            registeredChannel.send(Unit)
        }
    }

    companion object {
        fun factory(authRepository: AuthRepository, profileRepository: ProfileRepository) = viewModelFactory {
            initializer { RegistrationViewModel(authRepository, profileRepository) }
        }
    }
}
