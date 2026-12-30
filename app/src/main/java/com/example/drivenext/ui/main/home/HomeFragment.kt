package com.example.drivenext.ui.main.home

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.appcompat.widget.SearchView
import com.example.drivenext.R
import com.example.drivenext.databinding.FragmentHomeBinding
import com.example.drivenext.di.appContainer
import com.example.drivenext.ui.cars.CarActions
import com.example.drivenext.ui.cars.CarAdapter
import com.example.drivenext.ui.common.BaseRequestFragment
import com.example.drivenext.ui.common.BaseViewModel
import com.example.drivenext.ui.main.search.SearchResultsFragment
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class HomeFragment : BaseRequestFragment(R.layout.fragment_home) {

    private val viewModel: HomeViewModel by viewModels { HomeViewModel.factory(appContainer.carRepository) }

    override val baseViewModel: BaseViewModel get() = viewModel

    private var binding: FragmentHomeBinding? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentHomeBinding.bind(view).also { this.binding = it }

        val adapter = CarAdapter(
            onBookClick = { CarActions.openBooking(requireContext(), it) },
            onDetailsClick = { CarActions.openDetails(requireContext(), it) }
        )
        binding.recyclerView.adapter = adapter

        binding.states.tvErrorMessage.setText(R.string.load_error_message)
        binding.states.btnRetry.setOnClickListener { viewModel.loadCars() }

        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                val text = query?.trim().orEmpty()
                if (text.isNotEmpty()) {
                    binding.searchView.clearFocus()
                    openSearchResults(text)
                }
                return true
            }

            // Переход на «Результаты поиска» выполняется по подтверждению запроса, а не при каждом символе.
            override fun onQueryTextChange(newText: String?): Boolean = false
        })

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.cars.combine(viewModel.loadFailed) { cars, failed -> cars to failed }
                    .collect { (cars, failed) ->
                        adapter.submitList(cars)
                        binding.recyclerView.isVisible = !failed
                        binding.states.errorGroup.isVisible = failed
                    }
            }
        }
    }

    private fun openSearchResults(query: String) {
        parentFragmentManager.beginTransaction()
            .add(R.id.fragmentContainer, SearchResultsFragment.newInstance(query), SearchResultsFragment.TAG)
            .addToBackStack(SearchResultsFragment.TAG)
            .commit()
    }

    override fun renderLoading(isLoading: Boolean) {
        binding?.progressOverlay?.root?.isVisible = isLoading
    }

    override fun onDestroyView() {
        binding = null
        super.onDestroyView()
    }
}
