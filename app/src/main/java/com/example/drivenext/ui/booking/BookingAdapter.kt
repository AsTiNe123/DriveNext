package com.example.drivenext.ui.booking

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.drivenext.R
import com.example.drivenext.databinding.ItemBookingBinding
import com.example.drivenext.domain.model.Booking
import com.example.drivenext.domain.model.BookingState
import com.example.drivenext.ui.cars.fullTitle
import com.example.drivenext.ui.common.Formatters

/** Строки списка «Мои бронирования»: нажимаются только активные бронирования. */
class BookingAdapter(
    private val onActiveClick: (Booking) -> Unit
) : ListAdapter<Booking, BookingAdapter.BookingViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        BookingViewHolder(ItemBookingBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: BookingViewHolder, position: Int) = holder.bind(getItem(position))

    inner class BookingViewHolder(private val binding: ItemBookingBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(booking: Booking) {
            val context = binding.root.context
            val state = booking.state(System.currentTimeMillis())
            binding.tvTitle.text = booking.car.fullTitle
            binding.tvSubtitle.text = when (state) {
                BookingState.ACTIVE ->
                    context.getString(R.string.booking_active_subtitle, Formatters.dateTime(booking.startAt))
                BookingState.COMPLETED ->
                    context.getString(R.string.booking_completed_subtitle, Formatters.date(booking.endAt))
                BookingState.CANCELLED -> context.getString(R.string.booking_cancelled_subtitle)
            }
            binding.tvBadge.isVisible = state == BookingState.ACTIVE
            binding.tvBadge.setText(R.string.booking_status_approved)
            binding.ivChevron.isVisible = state == BookingState.ACTIVE

            val active = state == BookingState.ACTIVE
            binding.row.isClickable = active
            binding.row.isFocusable = active
            binding.row.setOnClickListener(if (active) View.OnClickListener { onActiveClick(booking) } else null)
        }
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<Booking>() {
            override fun areItemsTheSame(oldItem: Booking, newItem: Booking) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: Booking, newItem: Booking) = oldItem == newItem
        }
    }
}
