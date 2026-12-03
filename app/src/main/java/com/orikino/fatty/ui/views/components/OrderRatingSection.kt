package com.orikino.fatty.ui.views.components

import android.view.View
import com.orikino.fatty.R
import com.orikino.fatty.databinding.LayoutOrderRatingBinding
import com.orikino.fatty.databinding.LayoutRatingPartyBinding
import com.orikino.fatty.domain.model.ActiveOrderVO
import com.orikino.fatty.domain.model.RatingCriteriaVO
import com.orikino.fatty.domain.model.RatingDetailVO
import com.orikino.fatty.utils.ImageUrlProvider
import com.orikino.fatty.utils.helper.bindRatingCriteria
import com.squareup.picasso.Picasso
import kotlin.math.roundToInt

/**
 * Binds the "Rating" section at the bottom of a completed order, shared by OrderDetailActivity
 * (restaurant + rider) and ParcelDetailActivity (rider only).
 *
 * Shows the given ratings, or a "Not rated yet" card with a Rate Now button when there are none.
 */
class OrderRatingSection(
    private val binding: LayoutOrderRatingBinding,
    private val imageUrlProvider: ImageUrlProvider,
    private val includeRestaurant: Boolean,
    private val onRateNow: () -> Unit
) {
    private val context get() = binding.root.context

    fun bind(order: ActiveOrderVO) {
        // The model defaults reviews to an empty object, so "rated" means a real review id.
        val restaurantReview = if (includeRestaurant) order.restaurant_review?.takeIf { it.id != 0 } else null
        val riderReview = order.rider_review?.takeIf { it.id != 0 }

        if (restaurantReview == null && riderReview == null) {
            binding.llRated.visibility = View.GONE
            binding.llNotRated.visibility = View.VISIBLE
            binding.tvRatingStatus.setText(R.string.txt_not_rated_yet)
            binding.btnRateNow.setOnClickListener { onRateNow() }
            return
        }

        binding.llNotRated.visibility = View.GONE
        binding.llRated.visibility = View.VISIBLE
        binding.tvRatingStatus.text =
            (restaurantReview ?: riderReview)?.review_date.orEmpty()

        bindParty(
            binding.restaurant, restaurantReview,
            name = order.restaurant?.restaurant_name.orEmpty(),
            caption = context.getString(R.string.txt_rating_restaurant),
            imagePath = "/restaurant/".plus(order.restaurant?.restaurant_image),
            placeholder = R.drawable.restaurant_default_img
        )
        bindParty(
            binding.rider, riderReview,
            name = order.rider?.rider_user_name.orEmpty(),
            caption = context.getString(R.string.txt_rider),
            imagePath = "/rider/".plus(order.rider?.rider_image),
            placeholder = R.drawable.fatty
        )
        binding.divider.visibility =
            if (restaurantReview != null && riderReview != null) View.VISIBLE else View.GONE
    }

    private fun bindParty(
        party: LayoutRatingPartyBinding,
        review: RatingDetailVO?,
        name: String,
        caption: String,
        imagePath: String,
        placeholder: Int
    ) {
        if (review == null) {
            party.root.visibility = View.GONE
            return
        }
        party.root.visibility = View.VISIBLE
        party.tvName.text = name
        party.tvCaption.text = caption
        Picasso.get()
            .load(imageUrlProvider.get(imagePath))
            .placeholder(placeholder)
            .error(placeholder)
            .into(party.ivImage)
        bindRatingCriteria(party.llCriteria, criteriaOf(review))
    }

    // Per-criterion scores when the backend provides them; otherwise a single "Overall" row
    // built from the one star value the current API returns.
    private fun criteriaOf(review: RatingDetailVO): List<RatingCriteriaVO> =
        review.criteria?.takeIf { it.isNotEmpty() }
            ?: listOf(
                RatingCriteriaVO(
                    context.getString(R.string.txt_rating_overall),
                    (review.star ?: 0.0).roundToInt()
                )
            )
}
