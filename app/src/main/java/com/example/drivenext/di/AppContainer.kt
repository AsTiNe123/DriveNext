package com.example.drivenext.di

import android.content.Context
import com.example.drivenext.data.local.FavoritesRepositoryImpl
import com.example.drivenext.data.local.PreferencesManager
import com.example.drivenext.data.local.SearchPreferences
import com.example.drivenext.data.local.SessionPreferences
import com.example.drivenext.data.local.db.AppDatabase
import com.example.drivenext.data.network.ConnectivityNetworkChecker
import com.example.drivenext.data.remote.AuthRepositoryImpl
import com.example.drivenext.data.remote.BookingRepositoryImpl
import com.example.drivenext.data.remote.CarRepositoryImpl
import com.example.drivenext.data.remote.ProfileRepositoryImpl
import com.example.drivenext.data.remote.SupabaseClient
import com.example.drivenext.domain.network.NetworkChecker
import com.example.drivenext.domain.repository.AuthRepository
import com.example.drivenext.domain.repository.BookingRepository
import com.example.drivenext.domain.repository.CarRepository
import com.example.drivenext.domain.repository.FavoritesRepository
import com.example.drivenext.domain.repository.OnboardingRepository
import com.example.drivenext.domain.repository.ProfileRepository
import com.example.drivenext.domain.repository.SearchHistoryStorage
import com.example.drivenext.domain.repository.SessionStorage

/** Ручной контейнер зависимостей: единая точка создания data-слоя для ViewModel. */
class AppContainer(context: Context) {
    val networkChecker: NetworkChecker = ConnectivityNetworkChecker(context)
    val onboardingRepository: OnboardingRepository = PreferencesManager(context)
    val searchHistory: SearchHistoryStorage = SearchPreferences(context)

    private val sessionStorage: SessionStorage = SessionPreferences(context)
    private val supabaseClient = SupabaseClient(networkChecker)

    val authRepository: AuthRepository = AuthRepositoryImpl(supabaseClient, sessionStorage)
    val profileRepository: ProfileRepository = ProfileRepositoryImpl(context, supabaseClient, sessionStorage)
    val listingRepository: com.example.drivenext.domain.repository.ListingRepository =
        com.example.drivenext.data.remote.ListingRepositoryImpl(context.applicationContext, supabaseClient, sessionStorage)
    val carRepository: CarRepository = CarRepositoryImpl(supabaseClient, sessionStorage)
    val bookingRepository: BookingRepository = BookingRepositoryImpl(supabaseClient, sessionStorage)
    val favoritesRepository: FavoritesRepository =
        FavoritesRepositoryImpl(AppDatabase.getInstance(context).favoriteDao(), sessionStorage, carRepository)
}
