package com.orikino.fatty.ui.views.activities.account_setting.ratings

import android.content.Context
import android.content.Intent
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
import com.orikino.fatty.utils.VerticalSpaceItemDecoration
import com.orikino.fatty.ui.views.activities.auth.login.LoginActivity
import com.orikino.fatty.utils.Constants
import com.orikino.fatty.utils.ImageUrlProvider
import com.orikino.fatty.utils.LocaleHelper
import com.orikino.fatty.utils.WarningDialog
import com.orikino.fatty.utils.helper.fixCutoutOfEdgeToEdge
import com.orikino.fatty.utils.helper.gone
import com.orikino.fatty.utils.helper.show
import com.orikino.fatty.utils.helper.showSnackBar
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MyRatingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMyRatingsBinding
    private lateinit var ratingsAdapter: MyRatingsAdapter

    @Inject
    lateinit var imageUrlProvider: ImageUrlProvider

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
        binding.swipeRefresh.setOnRefreshListener { viewModel.refresh() }
        // The list is nested inside the refresh layout, so tell it when the list can still scroll up.
        binding.swipeRefresh.setOnChildScrollUpCallback { _, _ ->
            binding.rvRatings.canScrollVertically(-1)
        }
        setUpFilters()

        if (viewModel.viewState.value == null) viewModel.refresh()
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
        ratingsAdapter = MyRatingsAdapter(this, imageUrlProvider) { openOrderDetail(it) }
        binding.rvRatings.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false)
        binding.rvRatings.addItemDecoration(
            VerticalSpaceItemDecoration((16 * resources.displayMetrics.density).toInt())
        )
        binding.rvRatings.adapter = ratingsAdapter
        // Load the next page as the user nears the end of the list.
        binding.rvRatings.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (dy <= 0) return
                val manager = recyclerView.layoutManager as LinearLayoutManager
                if (manager.findLastVisibleItemPosition() >= ratingsAdapter.itemCount - 3) {
                    viewModel.loadNextPage()
                }
            }
        })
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
        updateFilterUI()
        when (state) {
            is MyRatingsViewState.OnLoadingMyRatings -> {
                // Don't leave the previous filter's orders on screen while loading.
                ratingsAdapter.setNewData(mutableListOf())
                binding.emptyView.root.gone()
                // Show the count and sort row during loading only for a tab known to have orders,
                // so it doesn't flash on an empty one.
                val total = viewModel.knownTotal
                if (total > 0) {
                    binding.tvOrderCount.text = getString(R.string.txt_rating_orders_count, total.toString())
                    binding.rlCountSort.show()
                } else {
                    binding.rlCountSort.gone()
                }
                binding.swipeRefresh.isRefreshing = true
            }
            is MyRatingsViewState.OnSuccessMyRatings -> {
                binding.swipeRefresh.isRefreshing = false
                binding.tvOrderCount.text = getString(R.string.txt_rating_orders_count, state.totalOrders.toString())
                ratingsAdapter.setNewData(state.data.toMutableList())
                if (state.data.isEmpty()) showEmptyState() else hideEmptyState()
            }
            is MyRatingsViewState.OnFailMyRatings -> {
                binding.swipeRefresh.isRefreshing = false
                renderError(state.message)
            }
        }
    }

    private fun renderError(message: String) {
        when (message) {
            Constants.ANOTHER_LOGIN -> WarningDialog.Builder(this,
                resources.getString(R.string.already_login_title),
                resources.getString(R.string.already_login_msg),
                resources.getString(R.string.force_login),
                callback = {
                    PreferenceUtils.clearCache()
                    finish()
                    startActivity(LoginActivity.getIntent("my_ratings"))
                }).show(supportFragmentManager, MyRatingsActivity::class.simpleName)

            Constants.DENIED -> WarningDialog.Builder(this,
                resources.getString(R.string.maintain_title),
                resources.getString(R.string.maintain_msg),
                "OK",
                callback = { finishAffinity() }
            ).show(supportFragmentManager, MyRatingsActivity::class.simpleName)

            else -> showSnackBar(message)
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
