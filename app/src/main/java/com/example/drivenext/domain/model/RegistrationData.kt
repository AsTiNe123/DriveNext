package com.example.drivenext.domain.model

enum class Gender(val dbValue: String) {
    MALE("male"),
    FEMALE("female")
}

/** Все данные трёхшаговой регистрации. Фото передаются как строковые Uri. */
data class RegistrationData(
    val email: String,
    val password: String,
    val lastName: String,
    val firstName: String,
    val middleName: String?,
    /** Дата рождения в формате MM/DD/YYYY. */
    val birthDate: String,
    val gender: Gender,
    val licenseNumber: String,
    /** Дата выдачи прав в формате DD/MM/YYYY. */
    val licenseIssueDate: String,
    val avatarUri: String?,
    val licensePhotoUri: String,
    val passportPhotoUri: String
)
