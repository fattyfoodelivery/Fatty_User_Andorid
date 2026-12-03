package com.orikino.fatty.ui.views.dialog

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.setFragmentResult
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.orikino.fatty.R
import com.orikino.fatty.databinding.FragmentRatingSortBottomSheetBinding
import com.orikino.fatty.domain.view_model.MyRatingsViewModel.Sort

/**
 * "Sort By" bottom sheet for the Ratings screen. The chosen [Sort] is returned via the
 * fragment result API under [REQUEST_KEY] (key [RESULT_SORT], value = [Sort.name]).
 */
class RatingSortBottomSheetFragment : BottomSheetDialogFragment() {

    private var _binding: FragmentRatingSortBottomSheetBinding? = null
    private val binding get() = _binding!!

    private var selected: Sort = Sort.LATEST

    companion object {
        const val TAG = "RatingSortBottomSheet"
        const val REQUEST_KEY = "rating_sort_request"
        const val RESULT_SORT = "rating_sort"
        private const val ARG_CURRENT = "current_sort"

        fun newInstance(current: Sort) = RatingSortBottomSheetFragment().apply {
            arguments = bundleOf(ARG_CURRENT to current.name)
        }
    }

    override fun getTheme(): Int = R.style.FattyBottomSheetStyle

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRatingSortBottomSheetBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        (dialog as? BottomSheetDialog)?.behavior?.state = BottomSheetBehavior.STATE_EXPANDED

        selected = Sort.valueOf(
            savedInstanceState?.getString(ARG_CURRENT)
                ?: arguments?.getString(ARG_CURRENT)
                ?: Sort.LATEST.name
        )
        binding.rgSort.check(
            if (selected == Sort.HIGHEST_RATED) R.id.rdo_highest_rated else R.id.rdo_latest
        )
        binding.rgSort.setOnCheckedChangeListener { _, checkedId ->
            selected = if (checkedId == R.id.rdo_highest_rated) Sort.HIGHEST_RATED else Sort.LATEST
        }
        binding.btnApply.setOnClickListener {
            setFragmentResult(REQUEST_KEY, bundleOf(RESULT_SORT to selected.name))
            dismiss()
        }
        binding.ivClose.setOnClickListener { dismiss() }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(ARG_CURRENT, selected.name)
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
