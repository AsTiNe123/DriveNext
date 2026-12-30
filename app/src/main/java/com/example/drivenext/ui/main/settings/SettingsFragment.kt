package com.example.drivenext.ui.main.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.drivenext.R
import com.example.drivenext.databinding.FragmentSettingsBinding
import com.example.drivenext.di.appContainer
import com.example.drivenext.ui.common.BaseRequestFragment
import com.example.drivenext.ui.common.BaseViewModel
import com.example.drivenext.ui.booking.MyBookingsActivity
import com.example.drivenext.ui.listing.ListingActivity
import com.example.drivenext.ui.profile.ProfileActivity
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

/** Вкладка «Настройки»: краткий профиль и меню разделов. */
class SettingsFragment : BaseRequestFragment(R.layout.fragment_settings) {

    private val viewModel: SettingsViewModel by viewModels { SettingsViewModel.factory(appContainer.profileRepository) }

    override val baseViewModel: BaseViewModel get() = viewModel

    private var binding: FragmentSettingsBinding? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentSettingsBinding.bind(view).also { this.binding = it }

        binding.rowProfile.setOnClickListener { startActivity(Intent(requireContext(), ProfileActivity::class.java)) }
        binding.rowBookings.setOnClickListener {
            startActivity(Intent(requireContext(), MyBookingsActivity::class.java))
        }
        binding.rowConnectCar.setOnClickListener {
            startActivity(Intent(requireContext(), ListingActivity::class.java))
        }
        binding.rowInvite.setOnClickListener { shareInvite() }
        val comingSoon = View.OnClickListener { Snackbar.make(binding.root, R.string.settings_soon, Snackbar.LENGTH_SHORT).show() }
        binding.rowTheme.setOnClickListener(comingSoon)
        binding.rowNotifications.setOnClickListener(comingSoon)
        binding.rowHelp.setOnClickListener(comingSoon)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.profile.collect { profile ->
                        binding.tvName.text = profile?.fullName.orEmpty()
                        binding.tvEmail.text = profile?.email.orEmpty()
                    }
                }
                launch { viewModel.avatar.collect { renderAvatar(it) } }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Вкладка скрыта (show/hide) — не грузим данные и не показываем ошибки поверх других вкладок.
        if (!isHidden) viewModel.refresh()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden) viewModel.refresh()
    }

    private fun renderAvatar(bytes: ByteArray?) {
        val avatar = binding?.ivAvatar ?: return
        val bitmap = bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
        if (bitmap != null) {
            avatar.setPadding(0, 0, 0, 0)
            avatar.setImageBitmap(bitmap)
        } else {
            val padding = resources.getDimensionPixelSize(R.dimen.avatar_placeholder_padding_small)
            avatar.setPadding(padding, padding, padding, padding)
            avatar.setImageResource(R.drawable.ic_person)
        }
    }

    private fun shareInvite() {
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, getString(R.string.invite_text))
        try {
            startActivity(Intent.createChooser(send, getString(R.string.invite_chooser_title)))
        } catch (e: ActivityNotFoundException) {
            binding?.let { Snackbar.make(it.root, R.string.settings_soon, Snackbar.LENGTH_SHORT).show() }
        }
    }

    override fun renderLoading(isLoading: Boolean) {
        binding?.progressOverlay?.root?.isVisible = isLoading
    }

    override fun onDestroyView() {
        binding = null
        super.onDestroyView()
    }
}
