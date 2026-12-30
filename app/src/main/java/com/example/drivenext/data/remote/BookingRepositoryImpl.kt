package com.example.drivenext.data.remote

import com.example.drivenext.domain.ApiException
import com.example.drivenext.domain.booking.BookingPriceCalculator
import com.example.drivenext.domain.model.Booking
import com.example.drivenext.domain.model.BookingPrice
import com.example.drivenext.domain.model.BookingStatus
import com.example.drivenext.domain.model.NewBooking
import com.example.drivenext.domain.repository.BookingRepository
import com.example.drivenext.domain.repository.SessionStorage
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.time.Instant
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException

/** Бронирования в таблице bookings Supabase; автомобиль подгружается вложенным ресурсом cars(*). */
class BookingRepositoryImpl(
    private val client: SupabaseClient,
    private val sessionStorage: SessionStorage
) : BookingRepository {

    override suspend fun createBooking(booking: NewBooking): Booking {
        val session = requireSession()
        val body = JSONObject()
            .put("user_id", session.userId)
            .put("car_id", booking.carId)
            .put("start_at", Instant.ofEpochMilli(booking.startAt).toString())
            .put("end_at", Instant.ofEpochMilli(booking.endAt).toString())
            .put("address", booking.address)
            .put("rent_total", booking.price.rentTotal)
            .put("insurance_total", booking.price.insuranceTotal)
            .put("total", booking.price.total)
            .put("deposit", booking.price.deposit)
            .put("status", BookingStatus.APPROVED.dbValue)
        val response = client.postJson(
            "/rest/v1/bookings?select=$SELECT",
            body,
            session.accessToken,
            mapOf("Prefer" to "return=representation")
        )
        return parse(response).firstOrNull() ?: throw ApiException("Сервер вернул некорректный ответ.")
    }

    override suspend fun getBookings(): List<Booking> {
        val session = requireSession()
        val response = client.send(
            "GET",
            "/rest/v1/bookings?select=$SELECT&user_id=eq.${session.userId}&order=start_at.desc",
            token = session.accessToken
        )
        return parse(response)
    }

    override suspend fun getBooking(id: Long): Booking {
        val session = requireSession()
        val response = client.send(
            "GET",
            "/rest/v1/bookings?select=$SELECT&id=eq.$id&user_id=eq.${session.userId}",
            token = session.accessToken
        )
        return parse(response).firstOrNull() ?: throw ApiException("Бронирование не найдено.")
    }

    override suspend fun cancelBooking(id: Long) {
        val session = requireSession()
        client.send(
            method = "PATCH",
            path = "/rest/v1/bookings?id=eq.$id&user_id=eq.${session.userId}",
            body = JSONObject().put("status", BookingStatus.CANCELLED.dbValue).toString().toRequestBodyJson(),
            token = session.accessToken,
            headers = mapOf("Prefer" to "return=minimal")
        )
    }

    private fun requireSession() =
        sessionStorage.session ?: throw ApiException("Сессия не найдена. Войдите в аккаунт заново.")

    private fun parse(response: String): List<Booking> = try {
        val array = JSONArray(response)
        List(array.length()) { toBooking(array.getJSONObject(it)) }
    } catch (e: JSONException) {
        throw ApiException("Сервер вернул некорректный ответ.")
    } catch (e: DateTimeParseException) {
        throw ApiException("Сервер вернул некорректный ответ.")
    }

    private fun toBooking(json: JSONObject): Booking {
        val car = parseCar(json.getJSONObject("cars"))
        val startAt = OffsetDateTime.parse(json.getString("start_at")).toInstant().toEpochMilli()
        val endAt = OffsetDateTime.parse(json.getString("end_at")).toInstant().toEpochMilli()
        return Booking(
            id = json.getLong("id"),
            car = car,
            startAt = startAt,
            endAt = endAt,
            address = json.optString("address").ifBlank { car.address },
            price = BookingPrice(
                days = BookingPriceCalculator.days(startAt, endAt),
                pricePerDay = car.pricePerDay,
                insurancePerDay = BookingPriceCalculator.INSURANCE_PER_DAY,
                rentTotal = json.getInt("rent_total"),
                insuranceTotal = json.getInt("insurance_total"),
                total = json.getInt("total"),
                deposit = json.optInt("deposit")
            ),
            status = BookingStatus.fromDb(json.optString("status"))
        )
    }

    private companion object {
        const val SELECT = "*,cars(*)"
    }
}
