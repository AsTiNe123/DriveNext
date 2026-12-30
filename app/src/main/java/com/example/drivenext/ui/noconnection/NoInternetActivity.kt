package com.example.drivenext.ui.noconnection

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.drivenext.R
import com.example.drivenext.databinding.ActivityNoInternetBinding
import com.example.drivenext.di.appContainer
import com.example.drivenext.ui.splash.SplashActivity
import kotlinx.coroutines.launch

class NoInternetActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNoInternetBinding

    private val viewModel: NoInternetViewModel by viewModels {
        viewModelFactory { initializer { NoInternetViewModel(appContainer.networkChecker) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNoInternetBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnRetry.setOnClickListener { viewModel.retry() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.retryResult.collect { result ->
                    when (result) {
                        RetryResult.SUCCESS -> returnToInterruptedFlow()
                        RetryResult.FAILED -> {
                            Toast.makeText(this@NoInternetActivity, R.string.retry_failed, Toast.LENGTH_SHORT).show()
                            viewModel.onResultHandled()
                        }
                        null -> Unit
                    }
                }
            }
        }
    }

    /** Подключение восстановлено — возвращаемся к процессу, прерванному из-за отсутствия сети. */
    private fun returnToInterruptedFlow() {
        if (intent.getBooleanExtra(EXTRA_RETURN_RESULT, false)) {
            // Экран открыт поверх прерванного запроса: просто сообщаем, что можно повторить.
            setResult(RESULT_OK)
            finish()
            return
        }
        val intent = Intent(this, SplashActivity::class.java)
            .putExtra(SplashActivity.EXTRA_SKIP_DELAY, true)
        startActivity(intent)
        finish()
    }

    companion object {
        /** Если true, экран возвращает RESULT_OK после восстановления сети вместо перехода на Splash. */
        const val EXTRA_RETURN_RESULT = "extra_return_result"
    }
}
