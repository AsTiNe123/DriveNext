package com.example.drivenext.ui.main.search

import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.drivenext.domain.model.Car
import com.example.drivenext.domain.repository.CarRepository
import com.example.drivenext.domain.repository.SearchHistoryStorage
import com.example.drivenext.ui.common.BaseViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class SearchResultsViewModel(
    private val carRepository: CarRepository,
    private val searchHistory: SearchHistoryStorage,
    initialQuery: String?
) : BaseViewModel() {

    private val _query = MutableStateFlow(initialQuery?.trim().takeUnless { it.isNullOrEmpty() } ?: searchHistory.lastQuery)
    val query: StateFlow<String> = _query

    private val _cars = MutableStateFlow<List<Car>>(emptyList())
    val cars: StateFlow<List<Car>> = _cars

    private val _searchFailed = MutableStateFlow(false)
    val searchFailed: StateFlow<Boolean> = _searchFailed

    /** Результат хотя бы раз успешно загружен (чтобы не показывать «Ничего не найдено» до ответа сервера). */
    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded

    private var debounceJob: Job? = null

    init {
        search()
    }

    /** Текст в поле поиска изменился: обновляем результаты после короткой паузы в наборе. */
    fun onQueryChanged(text: String) {
        if (text.trim() == _query.value) return
        _query.value = text.trim()
        debounceJob?.cancel()
        debounceJob = viewModelScope.launch {
            delay(DEBOUNCE_MS)
            search()
        }
    }

    fun onQuerySubmitted(text: String) {
        debounceJob?.cancel()
        _query.value = text.trim()
        search()
    }

    fun search() = launchRequest(replaceRunning = true) {
        withErrorMessage(SEARCH_ERROR, onFailure = { _searchFailed.value = true }) {
            val query = _query.value
            searchHistory.lastQuery = query
            _cars.value = carRepository.searchCars(query)
            _searchFailed.value = false
            _loaded.value = true
        }
    }

    companion object {
        const val SEARCH_ERROR = "Не удалось выполнить поиск. Попробуйте снова."
        private const val DEBOUNCE_MS = 400L

        fun factory(carRepository: CarRepository, searchHistory: SearchHistoryStorage, initialQuery: String?) =
            viewModelFactory {
                initializer { SearchResultsViewModel(carRepository, searchHistory, initialQuery) }
            }
    }
}
