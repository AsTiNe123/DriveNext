package com.example.drivenext.domain.repository

import com.example.drivenext.domain.model.Session

interface AuthRepository {
    suspend fun signIn(email: String, password: String): Session

    suspend fun signUp(email: String, password: String): Session

    /** Адрес, по которому нужно открыть браузер для входа через Google OAuth. */
    fun googleOAuthUrl(): String

    /** Завершает вход через OAuth по токенам из redirect-ссылки. */
    suspend fun completeOAuth(accessToken: String, refreshToken: String): Session

    fun hasStoredSession(): Boolean

    /**
     * Проверяет сохранённую сессию на сервере (при необходимости обновляет токен).
     * Возвращает false, если токен недействителен и сессия очищена.
     */
    suspend fun restoreSession(): Boolean

    fun signOut()

    companion object {
        /** Адрес возврата из браузера после OAuth; должен быть добавлен в Redirect URLs проекта Supabase. */
        const val OAUTH_REDIRECT = "drivenext://auth-callback"
    }
}
