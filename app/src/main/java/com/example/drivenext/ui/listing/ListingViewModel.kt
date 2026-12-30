package com.example.drivenext.ui.listing

import androidx.lifecycle.SavedStateHandle
import com.example.drivenext.domain.repository.ListingDetails
import com.example.drivenext.domain.repository.ListingRepository
import com.example.drivenext.ui.common.BaseViewModel
import java.time.Year
import java.util.UUID

class ListingViewModel(val state: SavedStateHandle, private val repository: ListingRepository) : BaseViewModel() {
    val step = state.getStateFlow("step", 0)
    val photos get() = state.get<ArrayList<String>>("photos").orEmpty()
    private val id = state.get<String>("id") ?: UUID.randomUUID().toString().also { state["id"] = it }
    fun value(key: String) = state.get<String>(key).orEmpty().trim()
    fun addPhotos(items: List<String>) {
        state["photos"] = ArrayList((photos + items).distinct().take(5))
    }
    fun removePhoto(uri: String) { state["photos"] = ArrayList(photos - uri) }

    fun valid() = when (step.value) {
        1 -> value("address").isNotEmpty()
        2 -> value("year").toIntOrNull() in 1886..Year.now().value + 1 &&
            listOf("brand", "model", "transmission", "description").all { value(it).isNotEmpty() } &&
            (value("mileage").toIntOrNull() ?: -1) >= 0
        3 -> photos.isNotEmpty()
        else -> true
    }

    fun next() {
        if (!valid() || isLoading.value) return
        when (step.value) {
            0, 1 -> state["step"] = step.value + 1
            2 -> {
                val details = ListingDetails(value("address"), value("year").toInt(), value("brand"),
                    value("model"), value("transmission"), value("mileage").toInt(), value("description"))
                launchRequest { repository.save(id, details); state["step"] = 3 }
            }
            3 -> {
                val selected = photos.toList()
                launchRequest { repository.publish(id, selected); state["step"] = 4 }
            }
        }
    }
}
