package com.example.drivenext.ui.auth.login

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.viewModels
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.drivenext.R
import com.example.drivenext.databinding.ActivityLoginBinding
import com.example.drivenext.di.appContainer
import com.example.drivenext.domain.repository.AuthRepository
import com.example.drivenext.ui.auth.register.RegistrationActivity
import com.example.drivenext.ui.common.BaseRequestActivity
import com.example.drivenext.ui.common.BaseViewModel
import com.example.drivenext.ui.main.MainActivity
import kotlinx.coroutines.launch

class LoginActivity : BaseRequestActivity() {

    private lateinit var binding: ActivityLoginBinding

    private val viewModel: LoginViewModel by viewModels { LoginViewModel.factory(appContainer.authRepository) }

    override val baseViewModel: BaseViewModel get() = viewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val onChanged = {
            viewModel.onCredentialsChanged(
                binding.etEmail.text?.toString().orEmpty(),
                binding.etPassword.text?.toString().orEmpty()
            )
        }
        binding.etEmail.doAfterTextChanged { onChanged() }
        binding.etPassword.doAfterTextChanged { onChanged() }

        binding.btnSignIn.setOnClickListener { viewModel.signIn() }
        binding.btnGoogle.setOnClickListener { openGoogleSignIn() }
        binding.tvSignUp.setOnClickListener { startActivity(Intent(this, RegistrationActivity::class.java)) }

        observeRequests()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.isFormFilled.collect { binding.btnSignIn.isEnabled = it } }
                launch {
                    viewModel.emailError.collect { error ->
                        binding.tilEmail.error = error?.let { getString(it) }
                    }
                }
                launch { viewModel.loggedIn.collect { openMainScreen() } }
            }
        }

        if (savedInstanceState == null) handleOAuthRedirect(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOAuthRedirect(intent)
    }

    override fun renderLoading(isLoading: Boolean) {
        binding.progressOverlay.root.isVisible = isLoading
    }

    private fun openGoogleSignIn() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(viewModel.googleOAuthUrl())))
        } catch (e: ActivityNotFoundException) {
            viewModel.onOAuthFailed(getString(R.string.oauth_no_browser))
        }
    }

    /** Supabase возвращает токены во фрагменте redirect-ссылки: drivenext://auth-callback#access_token=... */
    private fun handleOAuthRedirect(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme != OAUTH_SCHEME || data.host != OAUTH_HOST) return

        val params = Uri.parse("$OAUTH_SCHEME://$OAUTH_HOST?${data.fragment ?: data.query.orEmpty()}")
        val accessToken = params.getQueryParameter("access_token")
        val refreshToken = params.getQueryParameter("refresh_token")
        // Обработанная ссылка не должна сработать повторно (например, после поворота экрана).
        setIntent(Intent())

        if (accessToken.isNullOrBlank() || refreshToken.isNullOrBlank()) {
            viewModel.onOAuthFailed(params.getQueryParameter("error_description") ?: getString(R.string.oauth_failed))
        } else {
            viewModel.onOAuthCallback(accessToken, refreshToken)
        }
    }

    private fun openMainScreen() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
    }

    private companion object {
        val OAUTH_SCHEME: String = AuthRepository.OAUTH_REDIRECT.substringBefore("://")
        val OAUTH_HOST: String = AuthRepository.OAUTH_REDIRECT.substringAfter("://")
    }
}
