package com.example.drivenext.ui.booking

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.drivenext.R
import com.example.drivenext.databinding.ActivityBookingBinding
import com.example.drivenext.di.appContainer
import com.example.drivenext.domain.model.BookingPrice
import com.example.drivenext.domain.model.Car
import com.example.drivenext.ui.cars.fullTitle
import com.example.drivenext.ui.cars.priceWithSuffix
import com.example.drivenext.ui.common.BaseRequestActivity
import com.example.drivenext.ui.common.BaseViewModel
import com.example.drivenext.ui.common.Formatters
import com.example.drivenext.ui.common.showDateTimePicker
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** «Оформление аренды»: выбор дат, расчёт стоимости и создание бронирования. */
class BookingActivity : BaseRequestActivity() {

    private lateinit var binding: ActivityBookingBinding

    private val carId: Long by lazy { intent.getLongExtra(EXTRA_CAR_ID, -1) }

    private val viewModel: BookingViewModel by viewModels {
        BookingViewModel.factory(carId, appContainer.carRepository, appContainer.bookingRepository)
    }

    override val baseViewModel: BaseViewModel get() = viewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBookingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        binding.states.tvErrorMessage.setText(R.string.load_error_message)
        binding.states.btnRetry.setOnClickListener { viewModel.load() }
        binding.btnContinue.setOnClickListener { viewModel.confirm() }

        binding.rowStart.setOnClickListener {
            supportFragmentManager.showDateTimePicker(
                getString(R.string.booking_pick_start_title),
                initialMillis = viewModel.startAt.value,
                minMillis = System.currentTimeMillis(),
                onPicked = viewModel::onStartPicked
            )
        }
        binding.rowEnd.setOnClickListener {
            supportFragmentManager.showDateTimePicker(
                getString(R.string.booking_pick_end_title),
                initialMillis = viewModel.endAt.value,
                minMillis = viewModel.startAt.value,
                onPicked = viewModel::onEndPicked
            )
        }

        observeRequests()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.car.combine(viewModel.loadFailed) { car, failed -> car to failed }
                        .collect { (car, failed) -> renderCar(car, failed) }
                }
                launch { viewModel.startAt.collect { binding.tvStart.text = Formatters.dateTime(it) } }
                launch { viewModel.endAt.collect { binding.tvEnd.text = Formatters.dateTime(it) } }
                launch { viewModel.price.collect { renderPrice(it) } }
                launch { viewModel.bookingCreated.collect { openSuccessScreen() } }
            }
        }
    }

    override fun renderLoading(isLoading: Boolean) {
        binding.progressOverlay.root.isVisible = isLoading
    }

    private fun renderCar(car: Car?, failed: Boolean) {
        binding.states.errorGroup.isVisible = failed && car == null
        binding.content.isVisible = car != null
        binding.btnContinue.isVisible = car != null
        car ?: return

        binding.header.tvModel.text = car.model
        binding.header.tvBrand.text = car.brand
        binding.header.tvPrice.text = priceWithSuffix(this, car.pricePerDay)
        binding.header.carPhoto.show(car)
        binding.tvAddress.text = car.address
    }

    private fun renderPrice(price: BookingPrice?) {
        price ?: return
        val period = getString(R.string.booking_period_days, Formatters.days(price.days))
        binding.tvRentLabel.text = "${getString(R.string.booking_rent_label)} $period"
        binding.tvRentValue.text = Formatters.price(price.rentTotal)
        binding.tvInsuranceLabel.text = "${getString(R.string.booking_insurance_label)} $period"
        binding.tvInsuranceValue.text = Formatters.price(price.insuranceTotal)
        binding.tvTotal.text = Formatters.price(price.total)
        binding.tvDeposit.text = Formatters.price(price.deposit)
    }

    /** Переход к «Удачной поездки» с очисткой стека навигации. */
    private fun openSuccessScreen() {
        startActivity(
            Intent(this, BookingSuccessActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
    }

    companion object {
        private const val EXTRA_CAR_ID = "extra_car_id"

        fun intent(context: Context, carId: Long): Intent =
            Intent(context, BookingActivity::class.java).putExtra(EXTRA_CAR_ID, carId)
    }
}
