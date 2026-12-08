package com.orikino.fatty.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.orikino.fatty.R
import com.orikino.fatty.databinding.ItemTopRatingBinding
import com.orikino.fatty.domain.model.RatingCriteriaVO
import com.orikino.fatty.domain.model.RestaurantTopRatingVO
import com.orikino.fatty.utils.ImageUrlProvider
import com.orikino.fatty.utils.helper.bindRatingCriteria
import com.orikino.fatty.utils.helper.formatRatedAt
import com.orikino.fatty.viewholder.BaseViewHolder
import com.squareup.picasso.Picasso

class RestaurantTopRatingsAdapter(
    context: Context,
    private val imageUrlProvider: ImageUrlProvider
) : BaseAdapter<RestaurantTopRatingsViewHolder, RestaurantTopRatingVO>(context) {

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): BaseViewHolder<RestaurantTopRatingVO> = RestaurantTopRatingsViewHolder(
        ItemTopRatingBinding.inflate(LayoutInflater.from(parent.context), parent, false),
        imageUrlProvider
    )
}

class RestaurantTopRatingsViewHolder(
    private val binding: ItemTopRatingBinding,
    private val imageUrlProvider: ImageUrlProvider
) : BaseViewHolder<RestaurantTopRatingVO>(binding.root) {

    override fun setData(data: RestaurantTopRatingVO, position: Int) {
        mData = data
        binding.tvName.text = data.customer_name.orEmpty()
        binding.tvDate.text = formatRatedAt(data.rated_at)
        if (data.customer_image.isNullOrBlank()) {
            Picasso.get().cancelRequest(binding.ivAvatar) // recycled view may still be loading
            binding.ivAvatar.setImageResource(R.drawable.ic_profile_placeholder)
        } else {
            Picasso.get()
                .load(imageUrlProvider.get("/customer/" + data.customer_image))
                .placeholder(R.drawable.ic_profile_placeholder)
                .error(R.drawable.ic_profile_placeholder)
                .into(binding.ivAvatar)
        }
        bindRatingCriteria(
            binding.llCriteria,
            data.rating_details.orEmpty().map { RatingCriteriaVO(it.service_name.orEmpty(), it.stars) }
        )
    }

    override fun onClick(v: View?) {}
}
