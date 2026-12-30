package com.example.drivenext.ui.auth.register

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.drivenext.databinding.FragmentRegisterStep1Binding
import com.example.drivenext.di.appContainer

class RegisterStep1Fragment : Fragment() {

    private var _binding: FragmentRegisterStep1Binding? = null
    private val binding get() = _binding!!

    private val viewModel: RegistrationViewModel by activityViewModels {
        RegistrationViewModel.factory(appContainer.authRepository, appContainer.profileRepository)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentRegisterStep1Binding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Восстанавливаем введённое ранее (возврат с шага 2) до подключения слушателей.
        val draft = viewModel.draft.value
        binding.etEmail.setText(draft.email)
        binding.etPassword.setText(draft.password)
        binding.etRepeatPassword.setText(draft.repeatPassword)
        binding.cbTerms.isChecked = draft.termsAccepted

        binding.etEmail.doAfterTextChanged { text ->
            viewModel.update { it.copy(email = text?.toString().orEmpty()) }
            hideError()
        }
        binding.etPassword.doAfterTextChanged { text ->
            viewModel.update { it.copy(password = text?.toString().orEmpty()) }
            hideError()
        }
        binding.etRepeatPassword.doAfterTextChanged { text ->
            viewModel.update { it.copy(repeatPassword = text?.toString().orEmpty()) }
            hideError()
        }
        binding.cbTerms.setOnCheckedChangeListener { _, checked ->
            viewModel.update { it.copy(termsAccepted = checked) }
            hideError()
        }

        binding.btnNext.setOnClickListener {
            val error = viewModel.step1Error()
            if (error == null) {
                hideError()
                (requireActivity() as RegistrationActivity).openStep(2)
            } else {
                showError(error)
            }
        }
        binding.btnBack.setOnClickListener { requireActivity().onBackPressedDispatcher.onBackPressed() }
    }

    private fun showError(@StringRes messageRes: Int) {
        binding.tvError.setText(messageRes)
        binding.tvError.isVisible = true
    }

    private fun hideError() {
        binding.tvError.isVisible = false
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
