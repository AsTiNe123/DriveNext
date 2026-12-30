package com.example.drivenext.ui.profile

import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.drivenext.R
import com.example.drivenext.databinding.ActivityProfileBinding
import com.example.drivenext.di.appContainer
import com.example.drivenext.domain.model.Gender
import com.example.drivenext.ui.auth.login.LoginActivity
import com.example.drivenext.ui.common.BaseRequestActivity
import com.example.drivenext.ui.common.BaseViewModel
import kotlinx.coroutines.launch

class ProfileActivity : BaseRequestActivity() {

    private lateinit var binding: ActivityProfileBinding

    private val viewModel: ProfileViewModel by viewModels {
        ProfileViewModel.factory(appContainer.profileRepository, appContainer.authRepository)
    }

    override val baseViewModel: BaseViewModel get() = viewModel

    private val pickAvatar = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { viewModel.changeAvatar(it.toString()) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        binding.avatarContainer.setOnClickListener {
            pickAvatar.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        binding.btnLogout.setOnClickListener { viewModel.signOut() }

        observeRequests()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.profile.collect { renderProfile(it) } }
                launch { viewModel.avatar.collect { renderAvatar(it) } }
                launch { viewModel.signedOut.collect { openLoginScreen() } }
            }
        }
    }

    override fun renderLoading(isLoading: Boolean) {
        binding.progressOverlay.root.isVisible = isLoading
    }

    private fun renderProfile(profile: com.example.drivenext.domain.model.UserProfile?) {
        binding.tvName.text = profile?.fullName.orEmpty()
        binding.tvEmail.text = profile?.email.orEmpty()
        binding.tvGender.text = when (profile?.gender) {
            Gender.MALE -> getString(R.string.gender_male)
            Gender.FEMALE -> getString(R.string.gender_female)
            null -> ""
        }
        val joined = JoinDateFormatter.format(profile?.createdAt)
        binding.tvJoined.isVisible = joined != null
        binding.tvJoined.text = joined?.let { getString(R.string.profile_joined, it) }.orEmpty()

        val googleEmail = profile?.googleEmail
        binding.googleRow.isVisible = googleEmail != null
        binding.googleDivider.isVisible = googleEmail != null
        binding.tvGoogle.text = googleEmail.orEmpty()
    }

    private fun renderAvatar(bytes: ByteArray?) {
        val bitmap = bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
        if (bitmap != null) {
            binding.ivAvatar.setPadding(0, 0, 0, 0)
            binding.ivAvatar.setImageBitmap(bitmap)
        } else {
            val padding = resources.getDimensionPixelSize(R.dimen.avatar_placeholder_padding_large)
            binding.ivAvatar.setPadding(padding, padding, padding, padding)
            binding.ivAvatar.setImageResource(R.drawable.ic_person)
        }
    }

    /** Выход: на экран входа с очисткой стека навигации. */
    private fun openLoginScreen() {
        startActivity(
            Intent(this, LoginActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
    }
}
