package com.example.drivenext.ui.common

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.LayoutRes
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.drivenext.R
import com.example.drivenext.ui.noconnection.NoInternetActivity
import kotlinx.coroutines.launch

/** Аналог [BaseRequestActivity] для фрагментов: loader, диалог ошибки и экран No Connection. */
abstract class BaseRequestFragment(@LayoutRes layoutId: Int) : Fragment(layoutId) {

    protected abstract val baseViewModel: BaseViewModel

    /** Показать/скрыть индикатор загрузки. */
    protected abstract fun renderLoading(isLoading: Boolean)

    private val noConnectionLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == Activity.RESULT_OK) {
            baseViewModel.retryInterruptedRequest()
        } else {
            baseViewModel.cancelInterruptedRequest()
        }
    }

    private var errorDialog: AlertDialog? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { baseViewModel.isLoading.collect { renderLoading(it) } }
                launch {
                    baseViewModel.requestEvents.collect { event ->
                        when (event) {
                            is RequestEvent.Error -> showErrorDialog(event.message)
                            RequestEvent.NoConnection -> noConnectionLauncher.launch(
                                Intent(requireContext(), NoInternetActivity::class.java)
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
        errorDialog = AlertDialog.Builder(requireContext())
            .setTitle(R.string.error_dialog_title)
            .setMessage(message)
            .setPositiveButton(R.string.ok_button, null)
            .show()
    }

    override fun onDestroyView() {
        errorDialog?.dismiss()
        errorDialog = null
        super.onDestroyView()
    }
}
