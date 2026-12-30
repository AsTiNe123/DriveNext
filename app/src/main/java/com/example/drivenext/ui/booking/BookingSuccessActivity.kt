package com.example.drivenext.ui.booking

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.TaskStackBuilder
import com.example.drivenext.databinding.ActivityBookingSuccessBinding
import com.example.drivenext.ui.main.MainActivity

/** «Удачной поездки»: бронирование создано, дальше — к списку бронирований или домой. */
class BookingSuccessActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityBookingSuccessBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnMyBookings.setOnClickListener {
            // Главный экран под списком бронирований, чтобы «Назад» вело домой.
            TaskStackBuilder.create(this)
                .addNextIntent(mainIntent())
                .addNextIntent(Intent(this, MyBookingsActivity::class.java))
                .startActivities()
            finish()
        }
        binding.btnHome.setOnClickListener { openHome() }
    }

    @Deprecated("Назад ведёт домой, а не на оформление уже созданного бронирования")
    override fun onBackPressed() = openHome()

    private fun openHome() {
        startActivity(mainIntent())
        finish()
    }

    private fun mainIntent() = Intent(this, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
}
