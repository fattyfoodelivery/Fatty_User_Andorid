package com.orikino.fatty.ui.views.activities.account_setting.ratings

import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import android.view.View
import android.widget.TextView
import com.orikino.fatty.R
import com.orikino.fatty.adapters.MyRatingsAdapter
import com.orikino.fatty.app.FattyApp
import com.orikino.fatty.databinding.ActivityMyRatingsBinding
import com.orikino.fatty.domain.model.MyRatingVO
import com.orikino.fatty.domain.view_model.MyRatingsViewModel
import com.orikino.fatty.domain.view_model.MyRatingsViewModel.Filter
import com.orikino.fatty.domain.view_model.MyRatingsViewModel.Sort
import com.orikino.fatty.ui.views.dialog.RatingSortBottomSheetFragment
import com.orikino.fatty.domain.viewstates.MyRatingsViewState
import com.orikino.fatty.ui.views.activities.order.OrderDetailActivity
import com.orikino.fatty.ui.views.activities.parcel.ParcelDetailActivity
import com.orikino.fatty.utils.PreferenceUtils
import com.orikino.fatty.utils.LocaleHelper
import com.orikino.fatty.utils.helper.fixCutoutOfEdgeToEdge
import com.orikino.fatty.utils.helper.gone
import com.orikino.fatty.utils.helper.show
import com.orikino.fatty.utils.helper.showSnackBar
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MyRatingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMyRatingsBinding
    private lateinit var ratingsAdapter: MyRatingsAdapter
    private val viewModel: MyRatingsViewModel by viewModels()

    companion object {
        fun getIntent(): Intent {
            return Intent(FattyApp.getInstance(), MyRatingsActivity::class.java)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMyRatingsBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)
        binding.root.fixCutoutOfEdgeToEdge(binding.root)

        binding.tvTitle.text = getString(R.string.txt_ratings)
        binding.emptyView.emptyImage.setImageResource(R.drawable.img_no_rating)
        binding.emptyView.emptyMessageDes.text = ""

        setUpRecycler()
        subscribeUI()
        binding.ivBack.setOnClickListener { finish() }
        binding.swipeRefresh.setOnRefreshListener { viewModel.fetchMyRatings() }
        // The list is nested inside the refresh layout, so tell it when the list can still scroll up.
        binding.swipeRefresh.setOnChildScrollUpCallback { _, _ ->
            binding.rvRatings.canScrollVertically(-1)
        }
        setUpFilters()

        if (savedInstanceState == null) viewModel.fetchMyRatings()
    }

    private fun setUpFilters() {
        binding.btnFilterAll.setOnClickListener { viewModel.setFilter(Filter.ALL) }
        binding.btnFilterFood.setOnClickListener { viewModel.setFilter(Filter.FOOD) }
        binding.btnFilterParcel.setOnClickListener { viewModel.setFilter(Filter.PARCEL) }
        binding.btnSort.setOnClickListener {
            RatingSortBottomSheetFragment.newInstance(viewModel.sort)
                .show(supportFragmentManager, RatingSortBottomSheetFragment.TAG)
        }
        supportFragmentManager.setFragmentResultListener(
            RatingSortBottomSheetFragment.REQUEST_KEY, this
        ) { _, result ->
            result.getString(RatingSortBottomSheetFragment.RESULT_SORT)
                ?.let { viewModel.setSort(Sort.valueOf(it)) }
        }
        updateFilterUI()
    }

    private fun updateFilterUI() {
        styleFilter(binding.btnFilterAll, viewModel.filter == Filter.ALL)
        styleFilter(binding.btnFilterFood, viewModel.filter == Filter.FOOD)
        styleFilter(binding.btnFilterParcel, viewModel.filter == Filter.PARCEL)
        binding.tvSort.setText(
            if (viewModel.sort == Sort.LATEST) R.string.txt_sort_latest else R.string.txt_sort_highest_rated
        )
    }

    private fun styleFilter(button: TextView, selected: Boolean) {
        button.backgroundTintList = ContextCompat.getColorStateList(
            this, if (selected) R.color.fattyPrimary else R.color.natural_200
        )
        button.setTextColor(
            ContextCompat.getColor(this, if (selected) R.color.fattyWhite else R.color.text_primary_01)
        )
    }

    private fun setUpRecycler() {
        ratingsAdapter = MyRatingsAdapter(this) { openOrderDetail(it) }
        binding.rvRatings.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false)
        val itemSpacing = (16 * resources.displayMetrics.density).toInt()
        binding.rvRatings.addItemDecoration(object : RecyclerView.ItemDecoration() {
            override fun getItemOffsets(
                outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State
            ) {
                // 16dp gap between items, none after the last one
                val isLast = parent.getChildAdapterPosition(view) == state.itemCount - 1
                outRect.bottom = if (isLast) 0 else itemSpacing
            }
        })
        binding.rvRatings.adapter = ratingsAdapter
    }

    private fun showEmptyState() {
        binding.emptyView.emptyMessage.setText(
            when (viewModel.filter) {
                Filter.ALL -> R.string.txt_no_ratings_yet
                Filter.FOOD -> R.string.txt_no_food_ratings_yet
                Filter.PARCEL -> R.string.txt_no_parcel_ratings_yet
            }
        )
        binding.emptyView.root.show()
        binding.rlCountSort.gone()
    }

    private fun hideEmptyState() {
        binding.emptyView.root.gone()
        binding.rlCountSort.show()
    }

    private fun openOrderDetail(rating: MyRatingVO) {
        PreferenceUtils.needToShow = false
        PreferenceUtils.isBackground = false
        val intent = if (rating.order_type == MyRatingVO.TYPE_FOOD) {
            Intent(this, OrderDetailActivity::class.java)
                .putExtra(OrderDetailActivity.ORDER_ID, rating.order_id)
                .putExtra(OrderDetailActivity.INTENT_FROM, true)
        } else {
            Intent(this, ParcelDetailActivity::class.java)
                .putExtra(ParcelDetailActivity.ORDER_ID, rating.order_id)
                .putExtra(ParcelDetailActivity.PARCEL_HISTORY, true)
        }
        startActivity(intent)
    }

    private fun subscribeUI() {
        viewModel.viewState.observe(this) { render(it) }
    }

    private fun render(state: MyRatingsViewState) {
        when (state) {
            is MyRatingsViewState.OnLoadingMyRatings -> binding.swipeRefresh.isRefreshing = true
            is MyRatingsViewState.OnSuccessMyRatings -> {
                binding.swipeRefresh.isRefreshing = false
                updateFilterUI()
                binding.tvOrderCount.text = getString(R.string.txt_rating_orders_count, state.data.size)
                ratingsAdapter.setNewData(state.data.toMutableList())
                if (state.data.isEmpty()) showEmptyState() else hideEmptyState()
            }
            is MyRatingsViewState.OnFailMyRatings -> {
                binding.swipeRefresh.isRefreshing = false
                showSnackBar(state.message)
            }
        }
    }

    override fun attachBaseContext(newBase: Context?) {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.TIRAMISU) {
            super.attachBaseContext(LocaleHelper().onAttach(newBase))
        } else {
            super.attachBaseContext(newBase)
        }
    }
}
