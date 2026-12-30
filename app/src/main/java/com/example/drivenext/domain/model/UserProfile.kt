package com.example.drivenext.domain.model

data class UserProfile(
    val id: String,
    val email: String,
    val firstName: String,
    val lastName: String,
    val gender: Gender?,
    /** Дата регистрации в формате ISO-8601 или null, если сервер её не вернул. */
    val createdAt: String?,
    val licenseNumber: String,
    val googleEmail: String?
) {
    val fullName: String get() = "$firstName $lastName".trim()
}
