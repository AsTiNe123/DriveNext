package com.example.drivenext.ui.main.search

import android.os.Bundle
import android.view.View
import androidx.appcompat.widget.SearchView
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.drivenext.R
import com.example.drivenext.databinding.FragmentSearchResultsBinding
import com.example.drivenext.di.appContainer
import com.example.drivenext.ui.cars.CarActions
import com.example.drivenext.ui.cars.CarAdapter
import com.example.drivenext.ui.common.BaseRequestFragment
import com.example.drivenext.ui.common.BaseViewModel
import kotlinx.coroutines.launch

/** «Результаты поиска»: открывается поверх вкладки «Главная», нижнее меню остаётся видимым. */
class SearchResultsFragment : BaseRequestFragment(R.layout.fragment_search_results) {

    private val viewModel: SearchResultsViewModel by viewModels {
        SearchResultsViewModel.factory(
            appContainer.carRepository,
            appContainer.searchHistory,
            arguments?.getString(ARG_QUERY)
        )
    }

    override val baseViewModel: BaseViewModel get() = viewModel

    private var binding: FragmentSearchResultsBinding? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentSearchResultsBinding.bind(view).also { this.binding = it }

        binding.btnBack.setOnClickListener { parentFragmentManager.popBackStack() }

        val adapter = CarAdapter(
            onBookClick = { CarActions.openBooking(requireContext(), it) },
            onDetailsClick = { CarActions.openDetails(requireContext(), it) }
        )
        binding.recyclerView.adapter = adapter

        binding.states.tvErrorMessage.setText(R.string.search_error_message)
        binding.states.btnRetry.setOnClickListener { viewModel.search() }

        // Начальный текст выставляем до подключения слушателя, чтобы не запускать лишний поиск.
        binding.searchView.setQuery(viewModel.query.value, false)
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                binding.searchView.clearFocus()
                viewModel.onQuerySubmitted(query.orEmpty())
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                viewModel.onQueryChanged(newText.orEmpty())
                return true
            }
        })

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.cars.collect { cars ->
                        adapter.submitList(cars)
                        renderStates()
                    }
                }
                launch { viewModel.searchFailed.collect { renderStates() } }
                launch { viewModel.loaded.collect { renderStates() } }
            }
        }
    }

    private fun renderStates() {
        val binding = binding ?: return
        val failed = viewModel.searchFailed.value
        val empty = viewModel.loaded.value && !failed && viewModel.cars.value.isEmpty()
        binding.recyclerView.isVisible = !failed
        binding.states.errorGroup.isVisible = failed
        binding.states.emptyGroup.isVisible = empty
    }

    override fun renderLoading(isLoading: Boolean) {
        binding?.progressOverlay?.root?.isVisible = isLoading
    }

    override fun onDestroyView() {
        binding = null
        super.onDestroyView()
    }

    companion object {
        const val TAG = "search_results"
        private const val ARG_QUERY = "query"

        fun newInstance(query: String) = SearchResultsFragment().apply {
            arguments = bundleOf(ARG_QUERY to query)
        }
    }
}
