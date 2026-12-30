package com.example.drivenext.ui.common

import android.app.Activity
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.drivenext.R
import com.example.drivenext.ui.noconnection.NoInternetActivity
import kotlinx.coroutines.launch

/**
 * Экран, выполняющий запросы к серверу через [BaseViewModel]:
 * показывает loader, диалог с текстом ошибки и экран No Connection.
 */
abstract class BaseRequestActivity : AppCompatActivity() {

    protected abstract val baseViewModel: BaseViewModel

    /** Показать/скрыть индикатор загрузки и заблокировать повторные нажатия. */
    protected abstract fun renderLoading(isLoading: Boolean)

    private val noConnectionLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == Activity.RESULT_OK) {
            baseViewModel.retryInterruptedRequest()
        } else {
            baseViewModel.cancelInterruptedRequest()
        }
    }

    private var errorDialog: AlertDialog? = null

    /** Вызывается из onCreate после setContentView. */
    protected fun observeRequests() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { baseViewModel.isLoading.collect { renderLoading(it) } }
                launch {
                    baseViewModel.requestEvents.collect { event ->
                        when (event) {
                            is RequestEvent.Error -> showErrorDialog(event.message)
                            RequestEvent.NoConnection -> noConnectionLauncher.launch(
                                Intent(this@BaseRequestActivity, NoInternetActivity::class.java)
                                    .putExtra(NoInternetActivity.EXTRA_RETURN_RESULT, true)
                            )
                        }
                    }
                }
            }
        }
    }

    protected fun showErrorDialog(message: String) {
        errorDialog?.dismiss()
        errorDialog = AlertDialog.Builder(this)
            .setTitle(R.string.error_dialog_title)
            .setMessage(message)
            .setPositiveButton(R.string.ok_button, null)
            .show()
    }

    override fun onDestroy() {
        errorDialog?.dismiss()
        errorDialog = null
        super.onDestroy()
    }
}
