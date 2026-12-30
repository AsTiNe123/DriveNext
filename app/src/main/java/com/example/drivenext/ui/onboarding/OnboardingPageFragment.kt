package com.example.drivenext.ui.onboarding

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.drivenext.databinding.FragmentOnboardingPageBinding

class OnboardingPageFragment : Fragment() {

    private var _binding: FragmentOnboardingPageBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOnboardingPageBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val args = requireArguments()
        binding.ivPage.setImageResource(args.getInt(ARG_IMAGE_RES))
        binding.tvPageTitle.setText(args.getInt(ARG_TITLE_RES))
        binding.tvPageDescription.setText(args.getInt(ARG_DESCRIPTION_RES))
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    companion object {
        private const val ARG_IMAGE_RES = "arg_image_res"
        private const val ARG_TITLE_RES = "arg_title_res"
        private const val ARG_DESCRIPTION_RES = "arg_description_res"

        fun newInstance(imageRes: Int, titleRes: Int, descriptionRes: Int): OnboardingPageFragment {
            return OnboardingPageFragment().apply {
                arguments = Bundle().apply {
                    putInt(ARG_IMAGE_RES, imageRes)
                    putInt(ARG_TITLE_RES, titleRes)
                    putInt(ARG_DESCRIPTION_RES, descriptionRes)
                }
            }
        }
    }
}
