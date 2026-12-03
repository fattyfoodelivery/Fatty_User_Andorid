package com.orikino.fatty.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import com.orikino.fatty.R
import com.orikino.fatty.databinding.ItemMyRatingBinding
import com.orikino.fatty.databinding.ItemRatingCriteriaBinding
import com.orikino.fatty.databinding.LayoutRatingPartyBinding
import com.orikino.fatty.domain.model.MyRatingVO
import com.orikino.fatty.domain.model.RatedPartyVO
import com.orikino.fatty.utils.helper.gone
import com.orikino.fatty.utils.helper.show
import com.orikino.fatty.viewholder.BaseViewHolder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MyRatingsAdapter(
    context: Context,
    private val onItemClick: (MyRatingVO) -> Unit
) : BaseAdapter<MyRatingsViewHolder, MyRatingVO>(context) {
    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): BaseViewHolder<MyRatingVO> {
        return MyRatingsViewHolder(
            ItemMyRatingBinding.inflate(LayoutInflater.from(parent.context), parent, false),
            onItemClick
        )
    }
}

class MyRatingsViewHolder(
    val binding: ItemMyRatingBinding,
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
        binding.tvOrderId.text = context.getString(R.string.order_id) + " " + data.order_id
        binding.tvDate.text =
            SimpleDateFormat("dd MMM yyyy | h:mm a", Locale.getDefault()).format(Date(data.created_at))

        bindParty(
            binding.restaurant, data.restaurant,
            context.getString(R.string.txt_rating_restaurant),
            R.drawable.restaurant_default_img
        )
        bindParty(
            binding.rider, data.rider,
            context.getString(R.string.txt_rider),
            R.drawable.ic_profile_placeholder
        )
        binding.divider.visibility =
            if (data.restaurant != null && data.rider != null) View.VISIBLE else View.GONE
    }

    private fun bindParty(
        party: LayoutRatingPartyBinding,
        data: RatedPartyVO?,
        caption: String,
        placeholder: Int
    ) {
        if (data == null) {
            party.root.gone()
            return
        }
        party.root.show()
        party.tvName.text = data.name
        party.tvCaption.text = caption
        party.ivImage.setImageResource(placeholder) // TODO: load remote image once API provides it

        party.llCriteria.removeAllViews()
        val inflater = LayoutInflater.from(context)
        val starSize = (16 * context.resources.displayMetrics.density).toInt()
        data.criteria.forEach { criterion ->
            val row = ItemRatingCriteriaBinding.inflate(inflater, party.llCriteria, false)
            row.tvCriteria.text = criterion.name
            repeat(criterion.star) {
                row.llStars.addView(ImageView(context).apply {
                    setImageResource(R.drawable.ic_full_star_20dp)
                    layoutParams = LinearLayout.LayoutParams(starSize, starSize)
                })
            }
            party.llCriteria.addView(row.root)
        }
    }

    override fun onClick(v: View?) {
        mData?.let(onItemClick)
    }
}
