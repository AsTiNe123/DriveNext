package com.example.drivenext.ui.splash

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.drivenext.databinding.ActivitySplashBinding
import com.example.drivenext.di.appContainer
import com.example.drivenext.ui.auth.AuthChoiceActivity
import com.example.drivenext.ui.main.MainActivity
import com.example.drivenext.ui.noconnection.NoInternetActivity
import com.example.drivenext.ui.onboarding.OnboardingActivity
import kotlinx.coroutines.launch

class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding

    private val viewModel: SplashViewModel by viewModels {
        viewModelFactory {
            initializer {
                SplashViewModel(
                    appContainer.networkChecker,
                    appContainer.onboardingRepository,
                    appContainer.authRepository
                )
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Системный SplashScreen API должен подключаться до super.onCreate/setContentView.
        installSplashScreen()
        super.onCreate(savedInstanceState)

        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.destination.collect { navigate(it) }
            }
        }

        viewModel.start(skipDelay = intent.getBooleanExtra(EXTRA_SKIP_DELAY, false))
    }

    private fun navigate(destination: SplashDestination) {
        val target = when (destination) {
            SplashDestination.NO_CONNECTION -> NoInternetActivity::class.java
            SplashDestination.ONBOARDING -> OnboardingActivity::class.java
            SplashDestination.AUTH -> AuthChoiceActivity::class.java
            SplashDestination.MAIN -> MainActivity::class.java
        }
        startActivity(Intent(this, target))
        finish()
    }

    companion object {
        const val EXTRA_SKIP_DELAY = "extra_skip_delay"
    }
}
