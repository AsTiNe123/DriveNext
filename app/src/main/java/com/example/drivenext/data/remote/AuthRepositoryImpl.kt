package com.example.drivenext.data.remote

import com.example.drivenext.domain.ApiException
import com.example.drivenext.domain.model.Session
import com.example.drivenext.domain.repository.AuthRepository
import com.example.drivenext.domain.repository.SessionStorage
import org.json.JSONException
import org.json.JSONObject
import java.net.URLEncoder

class AuthRepositoryImpl(
    private val client: SupabaseClient,
    private val sessionStorage: SessionStorage
) : AuthRepository {

    override suspend fun signIn(email: String, password: String): Session {
        val response = client.postJson(
            "/auth/v1/token?grant_type=password",
            JSONObject().put("email", email.trim()).put("password", password)
        )
        return saveSession(response)
    }

    override suspend fun signUp(email: String, password: String): Session {
        val response = client.postJson(
            "/auth/v1/signup",
            JSONObject().put("email", email.trim()).put("password", password)
        )
        val json = parseJson(response)
        if (!json.has("access_token")) {
            // В проекте Supabase включено подтверждение почты — сессия не выдаётся сразу.
            throw ApiException(
                "Регистрация создана, но требуется подтверждение почты. " +
                    "Отключите «Confirm email» в настройках Supabase Auth."
            )
        }
        return saveSession(response)
    }

    override fun googleOAuthUrl(): String =
        "${client.baseUrl}/auth/v1/authorize?provider=google&redirect_to=" +
            URLEncoder.encode(AuthRepository.OAUTH_REDIRECT, "UTF-8")

    override suspend fun completeOAuth(accessToken: String, refreshToken: String): Session {
        val userId = fetchUserId(accessToken)
        return Session(accessToken, refreshToken, userId).also { sessionStorage.session = it }
    }

    override fun hasStoredSession(): Boolean = sessionStorage.session != null

    override suspend fun restoreSession(): Boolean {
        val stored = sessionStorage.session ?: return false
        return try {
            fetchUserId(stored.accessToken)
            true
        } catch (e: ApiException) {
            refresh(stored)
        }
    }

    override fun signOut() {
        sessionStorage.session = null
    }

    private suspend fun refresh(stored: Session): Boolean = try {
        val response = client.postJson(
            "/auth/v1/token?grant_type=refresh_token",
            JSONObject().put("refresh_token", stored.refreshToken)
        )
        saveSession(response)
        true
    } catch (e: ApiException) {
        // Токен недействителен и обновить его нельзя — нужен повторный вход.
        sessionStorage.session = null
        false
    }

    private suspend fun fetchUserId(accessToken: String): String {
        val response = client.send("GET", "/auth/v1/user", token = accessToken)
        return parseJson(response).optString("id").ifBlank { throw ApiException("Не удалось получить данные пользователя.") }
    }

    private fun saveSession(response: String): Session {
        val json = parseJson(response)
        val access = json.optString("access_token")
        val refresh = json.optString("refresh_token")
        val userId = json.optJSONObject("user")?.optString("id").orEmpty()
        if (access.isBlank() || userId.isBlank()) throw ApiException("Сервер вернул некорректный ответ.")
        return Session(access, refresh, userId).also { sessionStorage.session = it }
    }

    private fun parseJson(text: String): JSONObject = try {
        JSONObject(text)
    } catch (e: JSONException) {
        throw ApiException("Сервер вернул некорректный ответ.")
    }
}
