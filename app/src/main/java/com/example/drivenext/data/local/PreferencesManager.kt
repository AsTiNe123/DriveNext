package com.example.drivenext.data.local

import android.content.Context
import com.example.drivenext.domain.repository.OnboardingRepository

class PreferencesManager(context: Context) : OnboardingRepository {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override var isOnboardingCompleted: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, value).apply()

    companion object {
        private const val PREFS_NAME = "drivenext_prefs"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
    }
}
