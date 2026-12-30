package com.example.drivenext.ui.details

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.drivenext.R
import com.example.drivenext.databinding.ActivityCarDetailsBinding
import com.example.drivenext.di.appContainer
import com.example.drivenext.domain.model.Car
import com.example.drivenext.ui.booking.BookingActivity
import com.example.drivenext.ui.cars.fullTitle
import com.example.drivenext.ui.common.BaseRequestActivity
import com.example.drivenext.ui.common.BaseViewModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class CarDetailsActivity : BaseRequestActivity() {

    private var photoIndex = 0
    private lateinit var binding: ActivityCarDetailsBinding

    private val carId: Long by lazy { intent.getLongExtra(EXTRA_CAR_ID, -1) }

    private val viewModel: CarDetailsViewModel by viewModels {
        CarDetailsViewModel.factory(carId, appContainer.carRepository, appContainer.favoritesRepository)
    }

    override val baseViewModel: BaseViewModel get() = viewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        photoIndex = savedInstanceState?.getInt("photoIndex") ?: 0
        binding = ActivityCarDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        binding.btnFavorite.setOnClickListener { viewModel.toggleFavorite() }
        binding.states.tvErrorMessage.setText(R.string.load_error_message)
        binding.states.btnRetry.setOnClickListener { viewModel.load() }
        binding.btnBook.setOnClickListener { startActivity(BookingActivity.intent(this, carId)) }

        observeRequests()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.car.combine(viewModel.loadFailed) { car, failed -> car to failed }
                        .collect { (car, failed) -> render(car, failed) }
                }
                launch { viewModel.isFavorite.collect { renderFavorite(it) } }
            }
        }
    }

    override fun renderLoading(isLoading: Boolean) {
        binding.progressOverlay.root.isVisible = isLoading
    }

    private fun render(car: Car?, failed: Boolean) {
        binding.states.errorGroup.isVisible = failed && car == null
        binding.content.isVisible = car != null
        binding.bottomBar.isVisible = car != null
        car ?: return

        renderPhoto(car)
        binding.tvTitle.text = if (car.year > 0) "${car.fullTitle} ${car.year}" else car.fullTitle
        binding.tvTransmission.text = car.transmission
        binding.tvFuel.text = car.fuel
        binding.tvSeats.text = getString(R.string.details_seats_format, car.seats)
        binding.tvAddress.text = car.address
        binding.tvDescription.text = car.description
        binding.tvPrice.text = getString(R.string.price_per_day_short, car.pricePerDay)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("photoIndex", photoIndex)
    }

    private fun renderPhoto(car: Car) {
        val count = car.photoPaths.size
        if (photoIndex !in car.photoPaths.indices) photoIndex = 0
        binding.carPhoto.show(car, car.photoPaths.getOrNull(photoIndex))
        binding.nextPhoto.isVisible = count > 1
        if (count > 1) {
            binding.nextPhoto.text = getString(R.string.car_photo_counter, photoIndex + 1, count)
            binding.nextPhoto.setOnClickListener {
                photoIndex = (photoIndex + 1) % count
                renderPhoto(car)
            }
        }
    }

    private fun renderFavorite(isFavorite: Boolean) {
        binding.btnFavorite.isSelected = isFavorite
        binding.btnFavorite.contentDescription = getString(
            if (isFavorite) R.string.favorite_remove_description else R.string.favorite_add_description
        )
    }

    companion object {
        private const val EXTRA_CAR_ID = "extra_car_id"

        fun intent(context: Context, carId: Long): Intent =
            Intent(context, CarDetailsActivity::class.java).putExtra(EXTRA_CAR_ID, carId)
    }
}
