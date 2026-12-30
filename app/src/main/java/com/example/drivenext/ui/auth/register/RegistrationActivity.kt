package com.example.drivenext.ui.auth.register

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.drivenext.R
import com.example.drivenext.databinding.ActivityRegistrationBinding
import com.example.drivenext.di.appContainer
import com.example.drivenext.ui.common.BaseRequestActivity
import com.example.drivenext.ui.common.BaseViewModel
import kotlinx.coroutines.launch

/** Хост трёх шагов регистрации; шаги разделяют одну [RegistrationViewModel]. */
class RegistrationActivity : BaseRequestActivity() {

    private lateinit var binding: ActivityRegistrationBinding

    private val viewModel: RegistrationViewModel by viewModels {
        RegistrationViewModel.factory(appContainer.authRepository, appContainer.profileRepository)
    }

    override val baseViewModel: BaseViewModel get() = viewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegistrationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, RegisterStep1Fragment())
                .commit()
        }

        observeRequests()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.registered.collect {
                    startActivity(Intent(this@RegistrationActivity, RegistrationSuccessActivity::class.java))
                    finish()
                }
            }
        }
    }

    override fun renderLoading(isLoading: Boolean) {
        binding.progressOverlay.root.isVisible = isLoading
    }

    fun openStep(step: Int) {
        val fragment = when (step) {
            2 -> RegisterStep2Fragment()
            3 -> RegisterStep3Fragment()
            else -> return
        }
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .addToBackStack(null)
            .commit()
    }
}
