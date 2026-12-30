package com.example.drivenext.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.drivenext.domain.ApiException
import com.example.drivenext.domain.model.Gender
import com.example.drivenext.domain.model.RegistrationData
import com.example.drivenext.domain.model.UserProfile
import com.example.drivenext.domain.repository.ProfileRepository
import com.example.drivenext.domain.repository.SessionStorage
import com.example.drivenext.domain.validation.Validators
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException

class ProfileRepositoryImpl(
    context: Context,
    private val client: SupabaseClient,
    private val sessionStorage: SessionStorage
) : ProfileRepository {

    private val contentResolver = context.applicationContext.contentResolver

    /** Аватар текущего пользователя (userId to JPEG), чтобы не скачивать его при каждом открытии экрана. */
    private var avatarCache: Pair<String, ByteArray>? = null

    override suspend fun saveProfile(data: RegistrationData) {
        val session = sessionStorage.session ?: throw ApiException("Сессия не найдена. Войдите в аккаунт заново.")
        val userId = session.userId
        val token = session.accessToken

        val avatarPath = data.avatarUri?.let { upload(it, "$userId/avatar.jpg", token) }
        val licensePath = upload(data.licensePhotoUri, "$userId/license.jpg", token)
        val passportPath = upload(data.passportPhotoUri, "$userId/passport.jpg", token)

        val profile = JSONObject()
            .put("id", userId)
            .put("email", data.email.trim())
            .put("last_name", data.lastName.trim())
            .put("first_name", data.firstName.trim())
            .put("middle_name", data.middleName?.trim()?.ifBlank { null } ?: JSONObject.NULL)
            .put("birth_date", Validators.toIsoDate(data.birthDate, "MM/dd/yyyy"))
            .put("gender", data.gender.dbValue)
            .put("license_number", data.licenseNumber.trim())
            .put("license_issue_date", Validators.toIsoDate(data.licenseIssueDate, "dd/MM/yyyy"))
            .put("avatar_path", avatarPath ?: JSONObject.NULL)
            .put("license_photo_path", licensePath)
            .put("passport_photo_path", passportPath)

        client.postJson(
            "/rest/v1/profiles",
            profile,
            token,
            mapOf("Prefer" to "resolution=merge-duplicates,return=minimal")
        )
    }

    override suspend fun getProfile(): UserProfile {
        val session = requireSession()
        try {
            val rows = JSONArray(
                client.send("GET", "/rest/v1/profiles?id=eq.${session.userId}&select=*", token = session.accessToken)
            )
            val account = JSONObject(client.send("GET", "/auth/v1/user", token = session.accessToken))
            val identities = account.optJSONArray("identities") ?: JSONArray()
            val google = (0 until identities.length()).asSequence()
                .mapNotNull { identities.optJSONObject(it) }
                .firstOrNull { it.optString("provider") == "google" }
            val googleData = google?.optJSONObject("identity_data")
            val googleEmail = googleData.text("email") ?: account.text("email")?.takeIf { google != null }

            val row = rows.optJSONObject(0)
            if (row == null) {
                if (google == null) throw ApiException("Профиль пользователя не найден.")
                val metadata = account.optJSONObject("user_metadata")
                val given = googleData.text("given_name") ?: metadata.text("given_name")
                val family = googleData.text("family_name") ?: metadata.text("family_name")
                val displayName = googleData.text("full_name") ?: googleData.text("name")
                    ?: metadata.text("full_name") ?: metadata.text("name")
                return UserProfile(
                    id = session.userId,
                    email = account.text("email") ?: googleEmail.orEmpty(),
                    firstName = given ?: if (family == null) displayName.orEmpty() else "",
                    lastName = family.orEmpty(),
                    gender = null,
                    createdAt = account.text("created_at"),
                    licenseNumber = "",
                    googleEmail = googleEmail
                )
            }
            return UserProfile(
                id = session.userId,
                email = row.optString("email"),
                firstName = row.optString("first_name"),
                lastName = row.optString("last_name"),
                gender = Gender.entries.firstOrNull { it.dbValue == row.optString("gender") },
                createdAt = row.optString("created_at").ifBlank { null },
                licenseNumber = row.optString("license_number"),
                googleEmail = googleEmail
            )
        } catch (e: JSONException) {
            throw ApiException("Сервер вернул некорректный ответ.")
        }
    }

    private fun JSONObject?.text(key: String): String? =
        (this?.opt(key) as? String)?.trim()?.takeIf { it.isNotEmpty() }

    override suspend fun loadAvatar(): ByteArray? {
        val session = requireSession()
        avatarCache?.takeIf { it.first == session.userId }?.let { return it.second }

        val rows = try {
            JSONArray(
                client.send("GET", "/rest/v1/profiles?id=eq.${session.userId}&select=avatar_path", token = session.accessToken)
            )
        } catch (e: JSONException) {
            return null
        }
        val row = rows.optJSONObject(0)
        // Для аккаунта без анкеты updateAvatar сохраняет файл по постоянному пути пользователя.
        val path = if (row == null) "${session.userId}/avatar.jpg" else row.text("avatar_path") ?: return null
        // Аватар второстепенен: если файла нет в хранилище (404 и т. п.), показываем заглушку, а не ошибку.
        val bytes = try {
            client.download("/storage/v1/object/authenticated/$BUCKET/$path", session.accessToken)
        } catch (e: ApiException) {
            return null
        }
        avatarCache = session.userId to bytes
        return bytes
    }

    override suspend fun updateAvatar(uriString: String) {
        val session = requireSession()
        val bytes = readAndCompress(Uri.parse(uriString))
        val path = "${session.userId}/avatar.jpg"
        uploadBytes(bytes, path, session.accessToken)
        client.send(
            method = "PATCH",
            path = "/rest/v1/profiles?id=eq.${session.userId}",
            body = JSONObject().put("avatar_path", path).toString().toRequestBody(SupabaseClient.JSON),
            token = session.accessToken,
            headers = mapOf("Prefer" to "return=minimal")
        )
        avatarCache = session.userId to bytes
    }

    private fun requireSession() =
        sessionStorage.session ?: throw ApiException("Сессия не найдена. Войдите в аккаунт заново.")

    private suspend fun upload(uriString: String, path: String, token: String): String =
        uploadBytes(readAndCompress(Uri.parse(uriString)), path, token)

    private suspend fun uploadBytes(bytes: ByteArray, path: String, token: String): String {
        client.send(
            method = "POST",
            path = "/storage/v1/object/$BUCKET/$path",
            body = bytes.toRequestBody("image/jpeg".toMediaType()),
            token = token,
            headers = mapOf("x-upsert" to "true")
        )
        return path
    }

    /** Читает фото по Uri и уменьшает до разумного размера, чтобы не грузить многомегабайтные снимки. */
    private suspend fun readAndCompress(uri: Uri): ByteArray = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_SIDE_PX) sample *= 2

            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val bitmap = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                ?: throw ApiException("Не удалось прочитать выбранное фото.")
            ByteArrayOutputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                bitmap.recycle()
                out.toByteArray()
            }
        } catch (e: IOException) {
            throw ApiException("Не удалось прочитать выбранное фото.")
        } catch (e: SecurityException) {
            throw ApiException("Нет доступа к выбранному фото.")
        }
    }

    private companion object {
        const val BUCKET = "user-documents"
        const val MAX_SIDE_PX = 1600
        const val JPEG_QUALITY = 85
    }
}
