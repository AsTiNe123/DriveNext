package com.example.drivenext.data.remote

import com.example.drivenext.BuildConfig
import com.example.drivenext.domain.ApiException
import com.example.drivenext.domain.ConnectionException
import com.example.drivenext.domain.network.NetworkChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Тонкая обёртка над REST API Supabase (Auth, PostgREST, Storage). */
class SupabaseClient(
    private val networkChecker: NetworkChecker,
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()
) {

    val baseUrl: String get() = BuildConfig.SUPABASE_URL.trimEnd('/')

    /**
     * Выполняет запрос и возвращает тело ответа.
     * @throws ConnectionException при сетевых сбоях
     * @throws ApiException при ошибке, возвращённой сервером
     */
    suspend fun send(
        method: String,
        path: String,
        body: RequestBody? = null,
        token: String? = null,
        headers: Map<String, String> = emptyMap()
    ): String = execute(method, path, body, token, headers) { it.string() }

    /** GET-запрос, возвращающий сырые байты (например, файл из Storage). */
    suspend fun download(path: String, token: String? = null): ByteArray =
        execute("GET", path, null, token, emptyMap()) { it.bytes() }

    private suspend fun <T> execute(
        method: String,
        path: String,
        body: RequestBody?,
        token: String?,
        headers: Map<String, String>,
        read: (ResponseBody) -> T
    ): T = withContext(Dispatchers.IO) {
        if (BuildConfig.SUPABASE_URL.isBlank() || BuildConfig.SUPABASE_ANON_KEY.isBlank()) {
            throw ApiException(
                "Не настроено подключение к Supabase. Укажите SUPABASE_URL и SUPABASE_ANON_KEY в local.properties."
            )
        }

        val builder = Request.Builder()
            .url(baseUrl + path)
            .method(method, body)
            .header("apikey", BuildConfig.SUPABASE_ANON_KEY)
        // Publishable-ключ (sb_publishable_...) — не JWT, его нельзя передавать как Bearer-токен.
        // Для запросов без сессии достаточно заголовка apikey.
        val bearer = token ?: BuildConfig.SUPABASE_ANON_KEY.takeUnless { it.startsWith("sb_") }
        if (bearer != null) builder.header("Authorization", "Bearer $bearer")
        headers.forEach { (name, value) -> builder.header(name, value) }

        try {
            http.newCall(builder.build()).execute().use { response ->
                if (!response.isSuccessful) {
                    val text = response.body?.string().orEmpty()
                    throw ApiException(parseError(text, response.code), response.code)
                }
                val responseBody = response.body ?: throw ApiException("Сервер вернул пустой ответ.", response.code)
                read(responseBody)
            }
        } catch (e: IOException) {
            // Экран No Connection — только если интернета действительно нет. Иначе это сбой связи
            // с сервером (DNS, TLS, таймаут, приостановленный проект Supabase): показываем причину в диалоге.
            if (!networkChecker.isInternetAvailable()) throw ConnectionException(e)
            throw ApiException(
                "Не удалось связаться с сервером (${e.javaClass.simpleName}: ${e.message.orEmpty()}). Попробуйте позже."
            )
        }
    }

    suspend fun postJson(path: String, json: JSONObject, token: String? = null, headers: Map<String, String> = emptyMap()) =
        send("POST", path, json.toString().toRequestBody(JSON), token, headers)

    private fun parseError(text: String, code: Int): String {
        val raw = try {
            val json = JSONObject(text)
            listOf("error_description", "msg", "message", "error")
                .firstNotNullOfOrNull { key -> json.optString(key).takeIf { it.isNotBlank() } }
        } catch (e: org.json.JSONException) {
            null
        } ?: text.ifBlank { "Ошибка сервера ($code)" }

        return when {
            raw.contains("Invalid login credentials", ignoreCase = true) ->
                "Неверный адрес электронной почты или пароль."
            raw.contains("already registered", ignoreCase = true) ->
                "Пользователь с таким адресом электронной почты уже зарегистрирован."
            raw.contains("Email not confirmed", ignoreCase = true) ->
                "Адрес электронной почты не подтверждён. Проверьте почту."
            raw.contains("at least", ignoreCase = true) && raw.contains("password", ignoreCase = true) ->
                "Пароль слишком короткий (минимум 6 символов)."
            else -> raw
        }
    }

    companion object {
        val JSON = "application/json; charset=utf-8".toMediaType()
    }
}

internal fun String.toRequestBodyJson(): RequestBody = toRequestBody(SupabaseClient.JSON)
