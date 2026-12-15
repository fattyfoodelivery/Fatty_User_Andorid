package com.orikino.fatty.ui.views.components

import android.view.View
import com.orikino.fatty.R
import com.orikino.fatty.databinding.LayoutOrderRatingBinding
import com.orikino.fatty.databinding.LayoutRatingPartyBinding
import com.orikino.fatty.domain.model.RatingCriteriaVO
import com.orikino.fatty.domain.model.RatingFormTargetVO
import com.orikino.fatty.domain.model.RatingFormVO
import com.orikino.fatty.utils.ImageUrlProvider
import com.orikino.fatty.utils.PreferenceUtils
import com.orikino.fatty.utils.helper.bindRatingCriteria
import com.orikino.fatty.utils.helper.formatUtcTimestamp
import com.squareup.picasso.Picasso

/**
 * Binds the "Rating" section at the bottom of a delivered order, shared by OrderDetailActivity
 * (restaurant + rider) and ParcelDetailActivity (rider only), from the order's rating form.
 *
 * Shows the ratings already given, or a "Not rated yet" card with a Rate Now button.
 */
class OrderRatingSection(
    private val binding: LayoutOrderRatingBinding,
    private val imageUrlProvider: ImageUrlProvider,
    private val includeRestaurant: Boolean,
    private val onRateNow: () -> Unit
) {
    private val context get() = binding.root.context

    /** Returns false when there is nothing to show: not rated, and rating isn't allowed. */
    fun bind(form: RatingFormVO): Boolean {
        val restaurant = form.restaurant.takeIf { includeRestaurant }
        val ratedRestaurant = restaurant?.takeIf { it.is_rated && it.existing_rating != null }
        val ratedRider = form.rider?.takeIf { it.is_rated && it.existing_rating != null }

        if (ratedRestaurant == null && ratedRider == null) {
            val canRate = form.can_rate &&
                (restaurant?.isRatable == true || form.rider?.isRatable == true)
            if (!canRate) return false
            binding.llRated.visibility = View.GONE
            binding.llNotRated.visibility = View.VISIBLE
            binding.tvRatingStatus.setText(R.string.txt_not_rated_yet)
            binding.btnRateNow.setOnClickListener { onRateNow() }
            return true
        }

        binding.llNotRated.visibility = View.GONE
        binding.llRated.visibility = View.VISIBLE
        binding.tvRatingStatus.text =
            formatUtcTimestamp((ratedRestaurant ?: ratedRider)?.existing_rating?.created_at)

        bindParty(
            binding.restaurant, ratedRestaurant,
            context.getString(R.string.txt_rating_restaurant),
            "/restaurant/", R.drawable.restaurant_default_img
        )
        binding.rider.cvImage.apply { radius = layoutParams.width / 2f } // circle
        bindParty(
            binding.rider, ratedRider,
            context.getString(R.string.txt_rider),
            "/rider/", R.drawable.fatty
        )
        binding.divider.visibility =
            if (ratedRestaurant != null && ratedRider != null) View.VISIBLE else View.GONE
        return true
    }

    private fun bindParty(
        party: LayoutRatingPartyBinding,
        target: RatingFormTargetVO?,
        caption: String,
        imageFolder: String,
        placeholder: Int
    ) {
        if (target == null) {
            party.root.visibility = View.GONE
            return
        }
        party.root.visibility = View.VISIBLE
        party.tvName.text = target.info?.name.orEmpty()
        party.tvCaption.text = caption
        val image = target.info?.profile_image
        if (image.isNullOrBlank()) {
            party.ivImage.setImageResource(placeholder)
        } else {
            Picasso.get().load(imageUrlProvider.get(imageFolder + image))
                .placeholder(placeholder).error(placeholder).into(party.ivImage)
        }

        // Same order as on the rating form.
        val order = target.rating_sections.orEmpty().associate { it.rating_service_id to it.sequence_id }
        val language = PreferenceUtils.readLanguage()
        bindRatingCriteria(
            party.llCriteria,
            target.existing_rating?.details.orEmpty()
                .sortedBy { order[it.rating_service_id] ?: Int.MAX_VALUE }
                .map { RatingCriteriaVO(it.service_name?.forLanguage(language).orEmpty(), it.stars) }
        )
    }
}
