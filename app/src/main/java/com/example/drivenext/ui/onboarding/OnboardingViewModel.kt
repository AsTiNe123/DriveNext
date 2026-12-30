package com.example.drivenext.ui.onboarding

import androidx.lifecycle.ViewModel
import com.example.drivenext.R
import com.example.drivenext.domain.repository.OnboardingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class OnboardingPage(val imageRes: Int, val titleRes: Int, val descriptionRes: Int)

class OnboardingViewModel(private val onboardingRepository: OnboardingRepository) : ViewModel() {

    val pages: List<OnboardingPage> = listOf(
        OnboardingPage(R.drawable.ic_onboarding_car, R.string.onboarding_title_1, R.string.onboarding_desc_1),
        OnboardingPage(R.drawable.ic_onboarding_shield, R.string.onboarding_title_2, R.string.onboarding_desc_2),
        OnboardingPage(R.drawable.ic_onboarding_tag, R.string.onboarding_title_3, R.string.onboarding_desc_3)
    )

    private val _currentPage = MutableStateFlow(0)
    val currentPage: StateFlow<Int> = _currentPage

    fun onPageSelected(position: Int) {
        _currentPage.value = position
    }

    /** Сохраняет, что онбординг пройден, чтобы не показывать его повторно. */
    fun completeOnboarding() {
        onboardingRepository.isOnboardingCompleted = true
    }
}
