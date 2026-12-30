package com.example.drivenext.domain.repository

data class ListingDetails(val address: String, val year: Int, val brand: String, val model: String,
                          val transmission: String, val mileage: Int, val description: String)

interface ListingRepository {
    suspend fun save(id: String, details: ListingDetails)
    suspend fun publish(id: String, photos: List<String>)
}
