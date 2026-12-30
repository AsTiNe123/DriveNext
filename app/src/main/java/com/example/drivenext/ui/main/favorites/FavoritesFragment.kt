package com.example.drivenext.ui.main.favorites

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.drivenext.R
import com.example.drivenext.databinding.FragmentFavoritesBinding
import com.example.drivenext.di.appContainer
import com.example.drivenext.ui.cars.CarActions
import com.example.drivenext.ui.cars.CarAdapter
import kotlinx.coroutines.launch

/** Вкладка «Избранное»: автомобили, добавленные пользователем (локальная БД Room). */
class FavoritesFragment : Fragment(R.layout.fragment_favorites) {

    private val viewModel: FavoritesViewModel by viewModels {
        FavoritesViewModel.factory(appContainer.favoritesRepository)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentFavoritesBinding.bind(view)

        val adapter = CarAdapter(
            onBookClick = { CarActions.openBooking(requireContext(), it) },
            onDetailsClick = { CarActions.openDetails(requireContext(), it) }
        )
        binding.recyclerView.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.favorites.collect { cars ->
                    adapter.submitList(cars.orEmpty())
                    binding.emptyGroup.isVisible = cars != null && cars.isEmpty()
                }
            }
        }
    }
}
