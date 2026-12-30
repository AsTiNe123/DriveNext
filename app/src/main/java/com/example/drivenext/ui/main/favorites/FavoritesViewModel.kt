package com.example.drivenext.ui.main.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.drivenext.domain.model.Car
import com.example.drivenext.domain.repository.FavoritesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn

class FavoritesViewModel(favoritesRepository: FavoritesRepository) : ViewModel() {

    /** Избранное из Room: список обновляется сам при добавлении/удалении на экране «Детали». */
    val favorites: StateFlow<List<Car>?> = favoritesRepository.observeFavorites()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    companion object {
        fun factory(favoritesRepository: FavoritesRepository) =
            viewModelFactory { initializer { FavoritesViewModel(favoritesRepository) } }
    }
}
