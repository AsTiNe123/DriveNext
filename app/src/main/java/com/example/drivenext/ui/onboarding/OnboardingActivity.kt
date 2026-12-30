package com.example.drivenext.ui.onboarding

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.viewpager2.widget.ViewPager2
import com.example.drivenext.R
import com.example.drivenext.databinding.ActivityOnboardingBinding
import com.example.drivenext.di.appContainer
import com.example.drivenext.ui.auth.AuthChoiceActivity
import kotlinx.coroutines.launch

class OnboardingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOnboardingBinding
    private lateinit var dots: List<View>

    private val viewModel: OnboardingViewModel by viewModels {
        viewModelFactory { initializer { OnboardingViewModel(appContainer.onboardingRepository) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dots = listOf(binding.dot0, binding.dot1, binding.dot2)
        val pages = viewModel.pages

        binding.viewPager.adapter = OnboardingPagerAdapter(this, pages)
        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                viewModel.onPageSelected(position)
            }
        })

        binding.tvSkip.setOnClickListener { completeOnboarding() }
        binding.btnNext.setOnClickListener {
            val nextItem = binding.viewPager.currentItem + 1
            if (nextItem < pages.size) {
                binding.viewPager.setCurrentItem(nextItem, true)
            } else {
                completeOnboarding()
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.currentPage.collect { updatePageIndicator(it, pages.lastIndex) }
            }
        }
    }

    private fun updatePageIndicator(position: Int, lastIndex: Int) {
        dots.forEachIndexed { index, dot ->
            val selected = index == position
            dot.background = ContextCompat.getDrawable(
                this,
                if (selected) R.drawable.dot_selected else R.drawable.dot_unselected
            )
            dot.layoutParams = dot.layoutParams.apply {
                width = resources.getDimensionPixelSize(
                    if (selected) R.dimen.dot_width_selected else R.dimen.dot_width_unselected
                )
            }
        }
        binding.btnNext.text = getString(
            if (position == lastIndex) R.string.start_button else R.string.next_button
        )
    }

    private fun completeOnboarding() {
        viewModel.completeOnboarding()
        startActivity(Intent(this, AuthChoiceActivity::class.java))
        finish()
    }
}
