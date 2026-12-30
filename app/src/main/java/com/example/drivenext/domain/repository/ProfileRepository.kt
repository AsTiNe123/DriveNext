package com.example.drivenext.domain.repository

import com.example.drivenext.domain.model.RegistrationData
import com.example.drivenext.domain.model.UserProfile

interface ProfileRepository {
    /** Загружает фото в хранилище и сохраняет профиль текущего пользователя в таблицу profiles. */
    suspend fun saveProfile(data: RegistrationData)

    /** Профиль текущего пользователя. */
    suspend fun getProfile(): UserProfile

    /** Байты аватара (JPEG) или null, если аватар не задан. */
    suspend fun loadAvatar(): ByteArray?

    /** Загружает новый аватар по Uri и сохраняет его в профиле. */
    suspend fun updateAvatar(uriString: String)
}
