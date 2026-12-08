package com.orikino.fatty.ui.views.activities.delivery_rating

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.orikino.fatty.R
import com.orikino.fatty.app.FattyApp
import com.orikino.fatty.databinding.ActivityReviewSubmittedBinding
import com.orikino.fatty.domain.model.RecommendRestaurantVO
import com.orikino.fatty.domain.view_model.TrackOrderViewModel
import com.orikino.fatty.domain.view_model.WishListViewModel
import com.orikino.fatty.domain.viewstates.OrderDetailWithRatingViewState
import com.orikino.fatty.domain.viewstates.WishListViewState
import com.orikino.fatty.ui.views.activities.account_setting.ratings.MyRatingsActivity
import com.orikino.fatty.utils.ImageUrlProvider
import com.orikino.fatty.utils.LocaleHelper
import com.orikino.fatty.utils.PreferenceUtils
import com.orikino.fatty.utils.helper.fixCutoutOfEdgeToEdge
import com.orikino.fatty.utils.helper.showSnackBar
import com.orikino.fatty.utils.helper.toDefaultRestaurantCategoryName
import com.orikino.fatty.utils.helper.toDefaultRestaurantName
import com.squareup.picasso.Picasso
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Shown after a rating is submitted. Every exit (back, close, X) returns
 * to the order detail screen underneath; "See review in your profile" opens the Ratings list instead.
 * Food orders also offer to add the restaurant to the user's favorites (stays on this screen).
 */
@AndroidEntryPoint
class ReviewSubmittedActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReviewSubmittedBinding

    @Inject
    lateinit var imageUrlProvider: ImageUrlProvider

    private val orderViewModel: TrackOrderViewModel by viewModels()
    private val wishListViewModel: WishListViewModel by viewModels()

    private var orderId = 0
    private var restaurant: RecommendRestaurantVO? = null
    private var isFavorite = false

    // The favorite API toggles, so if the restaurant turns out to have been a favorite already
    // (and the call removed it) we toggle once more to land on "added".
    private var hasRetriedToAdd = false

    companion object {
        private const val ORDER_ID = "order_id"
        private const val ORDER_TYPE = "order_type"

        fun getIntent(context: Context, orderId: Int, orderType: String?): Intent =
            Intent(context, ReviewSubmittedActivity::class.java)
                .putExtra(ORDER_ID, orderId)
                .putExtra(ORDER_TYPE, orderType)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReviewSubmittedBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)
        binding.root.fixCutoutOfEdgeToEdge(binding.root)

        orderId = intent.getIntExtra(ORDER_ID, 0)
        val isFood = intent.getStringExtra(ORDER_TYPE) == DeliveryRatingActivity.ORDER_TYPE_FOOD

        binding.ivClose.setOnClickListener { finish() }
        binding.btnClose.setOnClickListener { finish() }
        binding.llSeeReview.setOnClickListener {
            startActivity(MyRatingsActivity.getIntent())
            finish()
        }
        binding.btnFavorite.setOnClickListener { onFavoriteClick() }

        observe()
        // Only food orders have a restaurant to favorite, so parcels skip the order fetch.
        if (isFood) orderViewModel.orderDetailWithRating(orderId.toString(), showLoading = false)
    }

    private fun observe() {
        orderViewModel.viewStateOrderDetail.observe(this) { state ->
            if (state is OrderDetailWithRatingViewState.OnSuccessOrderDetailWithRating) {
                state.data.data?.let { order ->
                    order.restaurant?.let { bindRestaurant(it, order.in_wish_list) }
                }
            }
        }
        wishListViewModel.viewState.observe(this) { state ->
            when (state) {
                is WishListViewState.OnSuccessOperateWishList -> onFavoriteResult(state)
                is WishListViewState.OnFailOperateWishList -> {
                    binding.btnFavorite.isEnabled = true
                    showSnackBar(state.message)
                }
                else -> {}
            }
        }
    }

    private fun bindRestaurant(data: RecommendRestaurantVO, favorite: Boolean) {
        restaurant = data
        binding.tvRestaurantName.text = data.toDefaultRestaurantName()
        val category = data.toDefaultRestaurantCategoryName()
        if (category.isNullOrBlank()) {
            binding.cardCategory.visibility = View.GONE
        } else {
            binding.cardCategory.visibility = View.VISIBLE
            binding.tvCategory.text = category
        }
        Picasso.get()
            .load(imageUrlProvider.get("/restaurant/".plus(data.restaurant_image)))
            .placeholder(R.drawable.restaurant_default_img)
            .error(R.drawable.restaurant_default_img)
            .into(binding.ivRestaurant)
        showFavorite(favorite)
        binding.cardRestaurant.visibility = View.VISIBLE
    }

    private fun showFavorite(favorite: Boolean) {
        isFavorite = favorite
        binding.ivFavorite.setImageResource(
            if (favorite) R.drawable.ic_fav_filled_32dp else R.drawable.ic_favorite_white
        )
        // ic_favorite_white is an outline drawn in white; tint it to match the label.
        binding.ivFavorite.imageTintList =
            if (favorite) null else androidx.core.content.ContextCompat.getColorStateList(this, R.color.fattyPrimary)
        binding.tvFavorite.setText(if (favorite) R.string.txt_added_to_favorite else R.string.txt_add_to_favorite)
        binding.btnFavorite.setCardBackgroundColor(
            androidx.core.content.ContextCompat.getColor(
                this, if (favorite) R.color.fattyPrimaryLight else R.color.white
            )
        )
    }

    private fun onFavoriteClick() {
        val restaurantId = restaurant?.restaurant_id ?: return
        val customerId = PreferenceUtils.readUserVO().customer_id ?: return
        if (isFavorite) return // already a favorite: nothing to add
        binding.btnFavorite.isEnabled = false
        hasRetriedToAdd = false
        wishListViewModel.operateWishList(customerId, restaurantId)
    }

    private fun onFavoriteResult(state: WishListViewState.OnSuccessOperateWishList) {
        if (!state.data.success) {
            binding.btnFavorite.isEnabled = true
            return
        }
        val result = state.data.data
        if (!result.is_wish && !hasRetriedToAdd) {
            // We just removed an existing favorite; toggle again to add it.
            hasRetriedToAdd = true
            PreferenceUtils.readUserVO().customer_id?.let {
                wishListViewModel.operateWishList(it, result.restaurant_id)
            }
            return
        }
        // Keep the Home/wish list screens in sync, as WishListActivity does.
        PreferenceUtils.wishListCount.postValue(result.wishlist_count)
        PreferenceUtils.wishListRestaurant.postValue(Pair(result.restaurant_id, result.is_wish))
        // Stay on this screen and show the "added" state.
        showFavorite(result.is_wish)
        binding.btnFavorite.isEnabled = true
    }

    override fun attachBaseContext(newBase: Context?) {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.TIRAMISU) {
            super.attachBaseContext(LocaleHelper().onAttach(newBase))
        } else {
            super.attachBaseContext(newBase)
        }
    }
}
