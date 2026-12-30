package com.example.drivenext.ui.booking

import android.os.Bundle
import androidx.activity.viewModels
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.drivenext.R
import com.example.drivenext.databinding.ActivityMyBookingsBinding
import com.example.drivenext.di.appContainer
import com.example.drivenext.ui.common.BaseRequestActivity
import com.example.drivenext.ui.common.BaseViewModel
import kotlinx.coroutines.launch

/** «Мои бронирования»: активные и завершённые аренды пользователя. */
class MyBookingsActivity : BaseRequestActivity() {

    private lateinit var binding: ActivityMyBookingsBinding

    private val viewModel: MyBookingsViewModel by viewModels {
        MyBookingsViewModel.factory(appContainer.bookingRepository)
    }

    override val baseViewModel: BaseViewModel get() = viewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMyBookingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        binding.states.tvErrorMessage.setText(R.string.bookings_load_error)
        binding.states.btnRetry.setOnClickListener { viewModel.load() }

        val adapter = BookingAdapter { startActivity(BookingDetailsActivity.intent(this, it.id)) }
        binding.recyclerView.adapter = adapter

        observeRequests()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.bookings.collect {
                        adapter.submitList(it)
                        renderStates()
                    }
                }
                launch { viewModel.loadFailed.collect { renderStates() } }
                launch { viewModel.loaded.collect { renderStates() } }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Бронирование могли отменить на экране деталей — обновляем список при возврате.
        viewModel.load()
    }

    private fun renderStates() {
        val failed = viewModel.loadFailed.value
        binding.states.errorGroup.isVisible = failed
        binding.recyclerView.isVisible = !failed
        binding.tvEmpty.isVisible = !failed && viewModel.loaded.value && viewModel.bookings.value.isEmpty()
    }

    override fun renderLoading(isLoading: Boolean) {
        binding.progressOverlay.root.isVisible = isLoading
    }
}
