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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.drivenext.R
import com.example.drivenext.databinding.FragmentRegisterStep2Binding
import com.example.drivenext.di.appContainer
import com.example.drivenext.domain.model.Gender
import com.example.drivenext.ui.common.showPastDatePicker
import kotlinx.coroutines.launch

class RegisterStep2Fragment : Fragment() {

    private var _binding: FragmentRegisterStep2Binding? = null
    private val binding get() = _binding!!

    private val viewModel: RegistrationViewModel by activityViewModels {
        RegistrationViewModel.factory(appContainer.authRepository, appContainer.profileRepository)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentRegisterStep2Binding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val draft = viewModel.draft.value
        binding.etLastName.setText(draft.lastName)
        binding.etFirstName.setText(draft.firstName)
        binding.etMiddleName.setText(draft.middleName)
        binding.etBirthDate.setText(draft.birthDate)
        when (draft.gender) {
            Gender.MALE -> binding.rbMale.isChecked = true
            Gender.FEMALE -> binding.rbFemale.isChecked = true
            null -> Unit
        }

        binding.etLastName.doAfterTextChanged { text -> onFieldChanged { it.copy(lastName = text?.toString().orEmpty()) } }
        binding.etFirstName.doAfterTextChanged { text -> onFieldChanged { it.copy(firstName = text?.toString().orEmpty()) } }
        binding.etMiddleName.doAfterTextChanged { text -> onFieldChanged { it.copy(middleName = text?.toString().orEmpty()) } }
        binding.etBirthDate.doAfterTextChanged { text -> onFieldChanged { it.copy(birthDate = text?.toString().orEmpty()) } }
        binding.rgGender.setOnCheckedChangeListener { _, checkedId ->
            val gender = when (checkedId) {
                R.id.rbMale -> Gender.MALE
                R.id.rbFemale -> Gender.FEMALE
                else -> null
            }
            onFieldChanged { it.copy(gender = gender) }
        }

        // Дату можно ввести вручную или выбрать в календаре (иконка в конце поля).
        binding.tilBirthDate.setEndIconOnClickListener {
            parentFragmentManager.showPastDatePicker(getString(R.string.choose_date_title), "MM/dd/yyyy") {
                binding.etBirthDate.setText(it)
            }
        }

        binding.btnNext.setOnClickListener {
            val error = viewModel.step2Error()
            if (error == null) {
                hideError()
                (requireActivity() as RegistrationActivity).openStep(3)
            } else {
                showError(error)
            }
        }
        binding.btnBack.setOnClickListener { requireActivity().onBackPressedDispatcher.onBackPressed() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.draft.collect { binding.btnNext.isEnabled = it.isStep2Filled }
            }
        }
    }

    private fun onFieldChanged(transform: (RegistrationDraft) -> RegistrationDraft) {
        viewModel.update(transform)
        hideError()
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
