package com.example.drivenext.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import com.example.drivenext.domain.ApiException
import com.example.drivenext.domain.repository.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

class ListingRepositoryImpl(private val context: Context, private val client: SupabaseClient,
                            private val sessions: SessionStorage) : ListingRepository {
    private fun session() = sessions.session ?: throw ApiException("Войдите в аккаунт.")

    override suspend fun save(id: String, details: ListingDetails) {
        val user = session()
        val body = JSONObject().put("id", id).put("owner_id", user.userId)
            .put("address", details.address).put("year", details.year).put("brand", details.brand)
            .put("model", details.model).put("transmission", details.transmission)
            .put("mileage", details.mileage).put("description", details.description)
        client.postJson("/rest/v1/car_listings?on_conflict=id", body, user.accessToken,
            mapOf("Prefer" to "resolution=merge-duplicates"))
    }

    override suspend fun publish(id: String, photos: List<String>) {
        val user = session()
        val paths = JSONArray()
        for ((index, uri) in photos.withIndex()) {
            val bytes = withContext(Dispatchers.IO) {
                val source = ImageDecoder.createSource(context.contentResolver, Uri.parse(uri))
                val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val ratio = minOf(1.0, 1600.0 / maxOf(info.size.width, info.size.height))
                    decoder.setTargetSize((info.size.width * ratio).toInt().coerceAtLeast(1),
                        (info.size.height * ratio).toInt().coerceAtLeast(1))
                }
                try {
                    ByteArrayOutputStream().use {
                        check(bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it))
                        it.toByteArray()
                    }
                } finally { bitmap.recycle() }
            }
            val path = "${user.userId}/$id/$index.jpg"
            client.send("POST", "/storage/v1/object/car-photos/$path",
                bytes.toRequestBody("image/jpeg".toMediaType()), user.accessToken, mapOf("x-upsert" to "true"))
            paths.put(path)
        }
        client.postJson("/rest/v1/rpc/publish_car_listing",
            JSONObject().put("listing_id", id).put("photo_paths", paths), user.accessToken)
    }
}
