package com.example.drivenext.ui.booking

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.drivenext.R
import com.example.drivenext.databinding.ActivityBookingDetailsBinding
import com.example.drivenext.di.appContainer
import com.example.drivenext.domain.model.Booking
import com.example.drivenext.domain.model.BookingState
import com.example.drivenext.ui.cars.priceWithSuffix
import com.example.drivenext.ui.common.BaseRequestActivity
import com.example.drivenext.ui.common.BaseViewModel
import com.example.drivenext.ui.common.Formatters
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** «Бронирование # N»: подробности аренды и отмена активного бронирования. */
class BookingDetailsActivity : BaseRequestActivity() {

    private lateinit var binding: ActivityBookingDetailsBinding

    private val bookingId: Long by lazy { intent.getLongExtra(EXTRA_BOOKING_ID, -1) }

    private val viewModel: BookingDetailsViewModel by viewModels {
        BookingDetailsViewModel.factory(bookingId, appContainer.bookingRepository, appContainer.profileRepository)
    }

    override val baseViewModel: BaseViewModel get() = viewModel

    private var confirmDialog: AlertDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBookingDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.tvTitle.text = getString(R.string.booking_details_title, bookingId)
        binding.btnBack.setOnClickListener { finish() }
        binding.states.tvErrorMessage.setText(R.string.load_error_message)
        binding.states.btnRetry.setOnClickListener { viewModel.load() }
        binding.btnCancel.setOnClickListener { confirmCancel() }

        observeRequests()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.booking.combine(viewModel.loadFailed) { booking, failed -> booking to failed }
                        .collect { (booking, failed) -> render(booking, failed) }
                }
                launch { viewModel.driver.collect { renderDriver() } }
                // После отмены — возврат к списку бронирований (он обновится в onStart).
                launch { viewModel.cancelled.collect { finish() } }
            }
        }
    }

    private fun confirmCancel() {
        confirmDialog?.dismiss()
        confirmDialog = AlertDialog.Builder(this)
            .setTitle(R.string.booking_cancel_confirm_title)
            .setPositiveButton(R.string.booking_cancel_confirm_yes) { _, _ -> viewModel.cancelBooking() }
            .setNegativeButton(R.string.booking_cancel_confirm_no, null)
            .show()
    }

    override fun renderLoading(isLoading: Boolean) {
        binding.progressOverlay.root.isVisible = isLoading
    }

    private fun render(booking: Booking?, failed: Boolean) {
        binding.states.errorGroup.isVisible = failed && booking == null
        binding.content.isVisible = booking != null
        booking ?: run {
            binding.btnCancel.isVisible = false
            return
        }

        val car = booking.car
        binding.header.tvModel.text = car.model
        binding.header.tvBrand.text = car.brand
        binding.header.tvPrice.text = priceWithSuffix(this, car.pricePerDay)
        binding.header.carPhoto.show(car)

        binding.tvAddress.text = booking.address
        binding.tvStart.text = Formatters.dateTime(booking.startAt)
        binding.tvEnd.text = Formatters.dateTime(booking.endAt)

        val state = booking.state(System.currentTimeMillis())
        binding.tvStatus.setText(
            when (state) {
                BookingState.ACTIVE -> R.string.booking_status_approved
                BookingState.COMPLETED -> R.string.booking_status_completed
                BookingState.CANCELLED -> R.string.booking_status_cancelled
            }
        )

        val price = booking.price
        val period = getString(R.string.booking_period_days, Formatters.days(price.days))
        binding.tvRentLabel.text = "${getString(R.string.booking_details_rent)} $period"
        binding.tvRentValue.text = Formatters.price(price.rentTotal)
        binding.tvInsuranceLabel.text = "${getString(R.string.booking_insurance_label)} $period"
        binding.tvInsuranceValue.text = Formatters.price(price.insuranceTotal)
        binding.tvTotal.text = Formatters.price(price.total)

        binding.btnCancel.isVisible = state == BookingState.ACTIVE
    }

    private fun renderDriver() {
        val driver = viewModel.driver.value
        binding.tvDriver.text = driver?.fullName.orEmpty()
        binding.tvLicense.text = driver?.licenseNumber.orEmpty()
    }

    override fun onDestroy() {
        confirmDialog?.dismiss()
        confirmDialog = null
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_BOOKING_ID = "extra_booking_id"

        fun intent(context: Context, bookingId: Long): Intent =
            Intent(context, BookingDetailsActivity::class.java).putExtra(EXTRA_BOOKING_ID, bookingId)
    }
}
