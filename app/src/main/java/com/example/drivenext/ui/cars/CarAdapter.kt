package com.example.drivenext.ui.cars

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.drivenext.databinding.ItemCarBinding
import com.example.drivenext.domain.model.Car

/** Список карточек автомобилей; общий для экранов «Главная» и «Результаты поиска». */
class CarAdapter(
    private val onBookClick: (Car) -> Unit,
    private val onDetailsClick: (Car) -> Unit
) : ListAdapter<Car, CarAdapter.CarViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CarViewHolder {
        val binding = ItemCarBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CarViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CarViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class CarViewHolder(private val binding: ItemCarBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(car: Car) {
            val context = binding.root.context
            binding.tvModel.text = car.model
            binding.tvBrand.text = car.brand
            binding.tvTransmission.text = car.transmission
            binding.tvFuel.text = car.fuel
            binding.tvPrice.text = priceWithSuffix(context, car.pricePerDay)

            binding.carPhoto.show(car)

            binding.btnBook.setOnClickListener { onBookClick(car) }
            binding.btnDetails.setOnClickListener { onDetailsClick(car) }
        }
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<Car>() {
            override fun areItemsTheSame(oldItem: Car, newItem: Car) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: Car, newItem: Car) = oldItem == newItem
        }
    }
}
