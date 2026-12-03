package com.orikino.fatty.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.orikino.fatty.R
import com.orikino.fatty.databinding.ItemTopRatingBinding
import com.orikino.fatty.domain.model.RestaurantTopRatingVO
import com.orikino.fatty.utils.helper.bindRatingCriteria
import com.orikino.fatty.viewholder.BaseViewHolder

class RestaurantTopRatingsAdapter(context: Context) :
    BaseAdapter<RestaurantTopRatingsViewHolder, RestaurantTopRatingVO>(context) {

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): BaseViewHolder<RestaurantTopRatingVO> = RestaurantTopRatingsViewHolder(
        ItemTopRatingBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )
}

class RestaurantTopRatingsViewHolder(private val binding: ItemTopRatingBinding) :
    BaseViewHolder<RestaurantTopRatingVO>(binding.root) {

    override fun setData(data: RestaurantTopRatingVO, position: Int) {
        mData = data
        binding.tvName.text = data.customerName
        binding.tvDate.text = data.reviewDate
        binding.ivAvatar.setImageResource(R.drawable.ic_profile_placeholder) // TODO: customer photo from API
        bindRatingCriteria(binding.llCriteria, data.criteria)
    }

    override fun onClick(v: View?) {}
}
