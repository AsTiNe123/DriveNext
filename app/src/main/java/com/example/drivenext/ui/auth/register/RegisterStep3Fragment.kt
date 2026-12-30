package com.example.drivenext.ui.auth.register

import android.content.ActivityNotFoundException
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.drivenext.R
import com.example.drivenext.databinding.FragmentRegisterStep3Binding
import com.example.drivenext.di.appContainer
import com.example.drivenext.ui.common.showPastDatePicker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class RegisterStep3Fragment : Fragment() {

    private var _binding: FragmentRegisterStep3Binding? = null
    private val binding get() = _binding!!

    private val viewModel: RegistrationViewModel by activityViewModels {
        RegistrationViewModel.factory(appContainer.authRepository, appContainer.profileRepository)
    }

    // Activity Result API: контракты регистрируются до STARTED, результат приходит как Uri.
    private val pickImage = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPhotoChosen(uri)
    }
    private val takePicture = registerForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        if (saved) viewModel.pendingCameraUri?.let(::onPhotoChosen)
    }

    private var shownAvatarUri: String? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentRegisterStep3Binding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.ivAvatar.clipToOutline = true

        val draft = viewModel.draft.value
        binding.etLicenseNumber.setText(draft.licenseNumber)
        binding.etIssueDate.setText(draft.licenseIssueDate)

        binding.etLicenseNumber.doAfterTextChanged { text ->
            viewModel.update { it.copy(licenseNumber = text?.toString().orEmpty()) }
            hideError()
        }
        binding.etIssueDate.doAfterTextChanged { text ->
            viewModel.update { it.copy(licenseIssueDate = text?.toString().orEmpty()) }
            hideError()
        }
        binding.tilIssueDate.setEndIconOnClickListener {
            parentFragmentManager.showPastDatePicker(getString(R.string.choose_date_title), "dd/MM/yyyy") {
                binding.etIssueDate.setText(it)
            }
        }

        binding.ivAvatar.setOnClickListener { chooseSource(PhotoTarget.AVATAR) }
        binding.btnUploadLicense.setOnClickListener { chooseSource(PhotoTarget.LICENSE) }
        binding.btnUploadPassport.setOnClickListener { chooseSource(PhotoTarget.PASSPORT) }

        binding.btnNext.setOnClickListener {
            val error = viewModel.step3Error()
            if (error == null) {
                hideError()
                viewModel.submit()
            } else {
                showError(error)
            }
        }
        binding.btnBack.setOnClickListener { requireActivity().onBackPressedDispatcher.onBackPressed() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.draft.collect { render(it) }
            }
        }
    }

    private fun render(draft: RegistrationDraft) {
        binding.btnNext.isEnabled = draft.isStep3Filled
        val uploaded = getString(R.string.photo_uploaded)
        binding.tvLicenseStatus.text = if (draft.licensePhotoUri != null) uploaded else ""
        binding.tvPassportStatus.text = if (draft.passportPhotoUri != null) uploaded else ""
        renderAvatar(draft.avatarUri)
    }

    private fun renderAvatar(uri: String?) {
        if (uri == shownAvatarUri) return
        shownAvatarUri = uri
        if (uri == null) {
            binding.ivAvatar.setImageResource(R.drawable.ic_add_photo)
            binding.ivAvatar.setPadding(placeholderPaddingPx, placeholderPaddingPx, placeholderPaddingPx, placeholderPaddingPx)
            return
        }
        viewLifecycleOwner.lifecycleScope.launch {
            val bitmap = withContext(Dispatchers.IO) { PhotoUtils.loadPreview(requireContext(), uri, AVATAR_PREVIEW_PX) }
            if (bitmap != null && _binding != null && shownAvatarUri == uri) {
                binding.ivAvatar.setPadding(0, 0, 0, 0)
                binding.ivAvatar.setImageBitmap(bitmap)
            }
        }
    }

    /** Отступ иконки-заглушки (как в разметке), чтобы она не растягивалась на весь круг. */
    private val placeholderPaddingPx: Int
        get() = (28 * resources.displayMetrics.density).toInt()

    private fun chooseSource(target: PhotoTarget) {
        viewModel.pendingPhotoTarget = target
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.photo_source_title)
            .setItems(
                arrayOf(getString(R.string.photo_source_gallery), getString(R.string.photo_source_camera))
            ) { _, which ->
                if (which == 0) openGallery() else openCamera()
            }
            .show()
    }

    private fun openGallery() {
        pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    private fun openCamera() {
        try {
            val uri = PhotoUtils.createCameraUri(requireContext())
            viewModel.pendingCameraUri = uri
            takePicture.launch(uri)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(requireContext(), R.string.camera_unavailable, Toast.LENGTH_SHORT).show()
        } catch (e: java.io.IOException) {
            Toast.makeText(requireContext(), R.string.camera_unavailable, Toast.LENGTH_SHORT).show()
        }
    }

    private fun onPhotoChosen(uri: Uri) {
        val value = uri.toString()
        when (viewModel.pendingPhotoTarget) {
            PhotoTarget.AVATAR -> viewModel.update { it.copy(avatarUri = value) }
            PhotoTarget.LICENSE -> viewModel.update { it.copy(licensePhotoUri = value) }
            PhotoTarget.PASSPORT -> viewModel.update { it.copy(passportPhotoUri = value) }
            null -> Unit
        }
        hideError()
    }

    private fun showError(@StringRes messageRes: Int) {
        binding.tvError.setText(messageRes)
        binding.tvError.isVisible = true
    }

    private fun hideError() {
        _binding?.tvError?.isVisible = false
    }

    override fun onDestroyView() {
        shownAvatarUri = null
        _binding = null
        super.onDestroyView()
    }

    private companion object {
        const val AVATAR_PREVIEW_PX = 384
    }
}
