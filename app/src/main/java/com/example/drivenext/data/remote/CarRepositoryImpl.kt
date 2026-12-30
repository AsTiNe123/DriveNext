package com.example.drivenext.data.remote

import com.example.drivenext.domain.ApiException
import com.example.drivenext.domain.model.Car
import com.example.drivenext.domain.repository.CarRepository
import com.example.drivenext.domain.repository.SessionStorage
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.net.URLEncoder

/** Автомобили из таблицы cars в Supabase (PostgREST). */
class CarRepositoryImpl(
    private val client: SupabaseClient,
    private val sessionStorage: SessionStorage
) : CarRepository {

    override suspend fun downloadPhoto(path: String): ByteArray {
        val objectPath = path.split('/').joinToString("/") { android.net.Uri.encode(it) }
        return client.download("/storage/v1/object/authenticated/car-photos/$objectPath", sessionStorage.session?.accessToken)
    }

    override suspend fun getCars(): List<Car> = load("/rest/v1/cars?select=*&order=brand.asc,model.asc")

    override suspend fun getCar(id: Long): Car =
        load("/rest/v1/cars?select=*&id=eq.$id").firstOrNull() ?: throw ApiException("Автомобиль не найден.")

    override suspend fun searchCars(query: String): List<Car> {
        // Символы, имеющие особый смысл в фильтре PostgREST, из запроса убираем.
        val term = query.filterNot { it in FILTER_SPECIAL_CHARS }.trim()
        if (term.isEmpty()) return getCars()
        val pattern = URLEncoder.encode("*$term*", "UTF-8")
        return load("/rest/v1/cars?select=*&or=(brand.ilike.$pattern,model.ilike.$pattern)&order=brand.asc,model.asc")
    }

    private suspend fun load(path: String): List<Car> {
        val response = client.send("GET", path, token = sessionStorage.session?.accessToken)
        return try {
            val array = JSONArray(response)
            List(array.length()) { parseCar(array.getJSONObject(it)) }
        } catch (e: JSONException) {
            throw ApiException("Сервер вернул некорректный ответ.")
        }
    }

    private companion object {
        const val FILTER_SPECIAL_CHARS = ",()*%\\\""
    }
}

/** Разбор строки таблицы cars (используется и для автомобиля, вложенного в бронирование). */
internal fun parseCar(json: JSONObject) = Car(
    id = json.getLong("id"),
    brand = json.getString("brand"),
    model = json.getString("model"),
    pricePerDay = json.getInt("price_per_day"),
    transmission = json.optString("transmission"),
    fuel = json.optString("fuel"),
    colorHex = json.optString("color", "#2B1B41"),
    seats = json.optInt("seats", 5),
    year = json.optInt("year"),
    address = json.optString("address"),
    description = json.optString("description"),
    deposit = json.optInt("deposit"),
    photoPaths = json.optJSONArray("photo_paths")?.let { paths ->
        (0 until paths.length()).mapNotNull { (paths.opt(it) as? String)?.takeIf(String::isNotBlank) }
    }.orEmpty()
)
