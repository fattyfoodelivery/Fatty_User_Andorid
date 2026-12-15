package com.orikino.fatty.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.orikino.fatty.R
import com.orikino.fatty.databinding.ItemMyRatingBinding
import com.orikino.fatty.databinding.LayoutRatingPartyBinding
import com.orikino.fatty.domain.model.MyRatingVO
import com.orikino.fatty.domain.model.RatingCriteriaVO
import com.orikino.fatty.domain.model.RatingTargetVO
import com.orikino.fatty.utils.ImageUrlProvider
import com.orikino.fatty.utils.helper.bindRatingCriteria
import com.orikino.fatty.utils.helper.formatRatedAt
import com.orikino.fatty.utils.helper.gone
import com.orikino.fatty.utils.helper.show
import com.orikino.fatty.viewholder.BaseViewHolder
import com.squareup.picasso.Picasso

class MyRatingsAdapter(
    context: Context,
    private val imageUrlProvider: ImageUrlProvider,
    private val onItemClick: (MyRatingVO) -> Unit
) : BaseAdapter<MyRatingsViewHolder, MyRatingVO>(context) {
    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): BaseViewHolder<MyRatingVO> {
        return MyRatingsViewHolder(
            ItemMyRatingBinding.inflate(LayoutInflater.from(parent.context), parent, false),
            imageUrlProvider,
            onItemClick
        )
    }
}

class MyRatingsViewHolder(
    val binding: ItemMyRatingBinding,
    private val imageUrlProvider: ImageUrlProvider,
    private val onItemClick: (MyRatingVO) -> Unit
) :
    BaseViewHolder<MyRatingVO>(binding.root) {

    private val context = binding.root.context

    override fun setData(data: MyRatingVO, position: Int) {
        mData = data
        val isFood = data.order_type == MyRatingVO.TYPE_FOOD

        binding.llOrderBg.setBackgroundResource(
            if (isFood) R.drawable.bg_orderid_pink else R.drawable.bg_orderid_yellow
        )
        binding.ivOrderType.setImageResource(
            if (isFood) R.drawable.ic_food_id_24dp else R.drawable.ic_order_status_box
        )
        // The customer-facing order number, as on the order detail screen.
        binding.tvOrderId.text = context.getString(R.string.order_id) + " " + data.customer_order_id
        binding.tvDate.text = formatRatedAt(data.rated_at, "MMM dd, yyyy | h:mm a") // as on My Orders

        val restaurant = data.target(RatingTargetVO.TYPE_RESTAURANT)
        val rider = data.target(RatingTargetVO.TYPE_RIDER)
        bindParty(
            binding.restaurant, restaurant,
            context.getString(R.string.txt_rating_restaurant),
            "/restaurant/",
            R.drawable.restaurant_default_img
        )
        binding.rider.cvImage.apply { radius = layoutParams.width / 2f } // circle
        bindParty(
            binding.rider, rider,
            context.getString(R.string.txt_rider),
            "/rider/",
            R.drawable.fatty
        )
        binding.divider.visibility =
            if (restaurant != null && rider != null) View.VISIBLE else View.GONE
    }

    private fun bindParty(
        party: LayoutRatingPartyBinding,
        data: RatingTargetVO?,
        caption: String,
        imageFolder: String,
        placeholder: Int
    ) {
        if (data == null) {
            party.root.gone()
            return
        }
        party.root.show()
        party.tvName.text = data.target_name.orEmpty()
        party.tvCaption.text = caption
        if (data.target_image.isNullOrBlank()) {
            Picasso.get().cancelRequest(party.ivImage) // recycled view may still be loading
            party.ivImage.setImageResource(placeholder)
        } else {
            Picasso.get()
                .load(imageUrlProvider.get(imageFolder + data.target_image))
                .placeholder(placeholder)
                .error(placeholder)
                .into(party.ivImage)
        }
        bindRatingCriteria(
            party.llCriteria,
            data.services.orEmpty().map { RatingCriteriaVO(it.service_name.orEmpty(), it.stars) }
        )
    }

    override fun onClick(v: View?) {
        mData?.let(onItemClick)
    }
}
