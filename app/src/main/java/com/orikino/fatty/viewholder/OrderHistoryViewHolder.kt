package com.orikino.fatty.viewholder

import android.annotation.SuppressLint
import android.graphics.Color
import android.view.View
import androidx.core.content.ContextCompat
import com.orikino.fatty.R
import com.orikino.fatty.databinding.ItemOrderHistoriesBinding
import com.orikino.fatty.domain.responses.MyOrderHistoryResponse
import com.orikino.fatty.ui.views.base.NewBaseViewHolder
import com.orikino.fatty.utils.ImageUrlProvider
import com.orikino.fatty.utils.PreferenceUtils
import com.orikino.fatty.utils.helper.gone
import com.orikino.fatty.utils.helper.show
import com.orikino.fatty.utils.helper.toThousandSeparator
import com.squareup.picasso.Picasso

@SuppressLint("SetTextI18n")
class OrderHistoryViewHolder(
    var binding: ItemOrderHistoriesBinding,
    val imageUrlProvider: ImageUrlProvider,
    var callback: (MyOrderHistoryResponse.Data.Data, str: String, pos: Int) -> Unit
) : NewBaseViewHolder<MyOrderHistoryResponse.Data.Data>(binding.root) {

    override fun setData(data: MyOrderHistoryResponse.Data.Data, position: Int) {


        binding.tvOrderTime.text = data.order_time
        binding.tvOrderId.text =
            ContextCompat.getString(binding.root.context, R.string.order_id).plus(" ").plus(data.customer_order_id)

        val itemText = if (data.item_count == 1) ContextCompat.getString(binding.root.context, R.string.txt_item) else ContextCompat.getString(binding.root.context, R.string.txt_items)

        binding.tvItemQty.text =
            "${data.item_count}".plus(" $itemText")



        if (data.order_type == "food") {
            binding.tvRestName.visibility = View.VISIBLE
            binding.tvRestName.text = data.restaurant_name
            binding.tvFromAddress.visibility = View.GONE
            binding.tvToAddress.visibility = View.GONE
            binding.tvPrice.visibility = View.VISIBLE
            binding.tvPrice.text =
                "${data.total?.toThousandSeparator()} ${if (data.currency_id == 1) "MMK" else "¥"}"
            binding.tvFrom.gone()
            binding.tvTo.gone()
            binding.imvRiderAccept.gone()
            binding.imvRestaurant.show()
            binding.llOrderBg.setBackgroundResource(R.drawable.bg_orderid_pink)
            binding.imvOrderTypeIcon.setImageResource(R.drawable.ic_food_id_24dp)
            Picasso.get()
                .load(imageUrlProvider.get(("/restaurant/").plus(data.restaurant_image)))
                .placeholder(R.drawable.restaurant_default_img)
                .error(R.drawable.restaurant_default_img)
                .into(binding.imvRestaurant)

            binding.root.setOnClickListener {
                callback.invoke(data, "track_food_finish", position)
            }
            var actions: String = ""
            when (data.order_status_id) {
                1 -> {
                    binding.tvOrderActionsStatus.text =
                        ContextCompat.getString(binding.root.context, R.string.txt_order_cancel)
                    binding.tvOrderActionsStatus.setBackgroundResource(R.drawable.negative_corner_gray)
                    binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_processing_20dp)
                    binding.tvOrderStatusMsg.text = data.order_status
                    binding.tvOrderStatusMsg.setTextColor(
                        ContextCompat.getColor(
                            binding.root.context,
                            R.color.textPrimary02
                        )
                    )
                    actions = "cancel"
                }
                2 -> {
                    binding.tvOrderActionsStatus.show()
                    binding.tvOrderActionsStatus.text =
                        ContextCompat.getString(binding.root.context, R.string.txt_view)
                    binding.tvOrderActionsStatus.setBackgroundResource(R.drawable.bg_cancel_order)
                    binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_status_error_20dp)
                    binding.tvOrderStatusMsg.text = data.order_status
                    binding.tvOrderStatusMsg.setTextColor(
                        ContextCompat.getColor(
                            binding.root.context,
                            R.color.textPrimary02
                        )
                    )
                    actions = "view"
                }

                3 -> {
                    binding.tvOrderActionsStatus.show()
                    binding.tvOrderActionsStatus.text =
                        ContextCompat.getString(binding.root.context, R.string.str_track)
                    binding.tvOrderActionsStatus.setBackgroundResource(R.drawable.negative_corner_track)
                    binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_processing_20dp)
                    binding.tvOrderStatusMsg.text = data.order_status
                    binding.tvOrderStatusMsg.setTextColor(
                        ContextCompat.getColor(
                            binding.root.context,
                            R.color.textPrimary02
                        )
                    )
                    actions = "view"
                }

                4 -> {
                    binding.tvOrderActionsStatus.show()
                    binding.tvOrderActionsStatus.text =
                        ContextCompat.getString(binding.root.context, R.string.txt_view)
                    binding.tvOrderActionsStatus.setBackgroundResource(R.drawable.negative_corner_track)
                    binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_processing_20dp)
                    binding.tvOrderStatusMsg.text = data.order_status
                    binding.tvOrderStatusMsg.setTextColor(
                        ContextCompat.getColor(
                            binding.root.context,
                            R.color.textPrimary02
                        )
                    )
                    actions = "view"
                }

                6 -> {
                    binding.tvOrderActionsStatus.show()
                    binding.tvOrderActionsStatus.text =
                        ContextCompat.getString(binding.root.context, R.string.str_track)
                    binding.tvOrderActionsStatus.setBackgroundResource(R.drawable.negative_corner_track)
                    binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_processing_20dp)
                    binding.tvOrderStatusMsg.text = data.order_status
                    binding.tvOrderStatusMsg.setTextColor(
                        ContextCompat.getColor(
                            binding.root.context,
                            R.color.textPrimary02
                        )
                    )
                    actions = "view"
                }

                7 -> {
                    // Delivered and can still be rated: offer to rate (a skipped order too).
                    val showRateNow = data.restaurant_rating == null && data.rider_rating == null && data.can_rate != false &&
                        // Offered while at least one of the two is switched on.
                        (data.setting?.is_rider_rating_enabled == true || data.setting?.is_restaurant_rating_enabled == true)
                    binding.tvOrderActionsStatus.show()
                    binding.tvOrderActionsStatus.text =
                        ContextCompat.getString(
                            binding.root.context,
                            if (showRateNow) R.string.txt_rate_now else R.string.txt_view
                        )
                    binding.tvOrderActionsStatus.setBackgroundResource(R.drawable.bg_success_order)
                    binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_success_20dp)
                    binding.tvOrderStatusMsg.text = data.order_status
                    binding.tvOrderStatusMsg.setTextColor(
                        ContextCompat.getColor(
                            binding.root.context,
                            R.color.textPrimary02
                        )
                    )
                    actions = if (showRateNow) "rate_now" else "view"
                }

                8 -> {
                    binding.tvOrderActionsStatus.show()
                    binding.tvOrderActionsStatus.text =
                        ContextCompat.getString(binding.root.context, R.string.str_track)
                    binding.tvOrderActionsStatus.setBackgroundResource(R.drawable.negative_corner_track)
                    binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_processing_20dp)
                    binding.tvOrderStatusMsg.text = data.order_status
                    binding.tvOrderStatusMsg.setTextColor(
                        ContextCompat.getColor(
                            binding.root.context,
                            R.color.textPrimary02
                        )
                    )
                    actions = "view"
                }

                9 -> {
                    binding.tvOrderActionsStatus.show()
                    binding.tvOrderActionsStatus.text =
                        ContextCompat.getString(binding.root.context, R.string.txt_view)
                    binding.tvOrderActionsStatus.setBackgroundResource(R.drawable.bg_cancel_order)
                    binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_status_error_20dp)
                    binding.tvOrderStatusMsg.text = data.order_status
                    binding.tvOrderStatusMsg.setTextColor(
                        ContextCompat.getColor(
                            binding.root.context,
                            R.color.textPrimary02
                        )
                    )
                    actions = "view"
                }

                18 -> {
                    binding.tvOrderActionsStatus.show()
                    binding.tvOrderActionsStatus.text =
                        ContextCompat.getString(binding.root.context, R.string.txt_view)
                    binding.tvOrderActionsStatus.setBackgroundResource(R.drawable.bg_cancel_order)
                    binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_status_error_20dp)
                    binding.tvOrderStatusMsg.text = data.order_status
                    binding.tvOrderStatusMsg.setTextColor(
                        ContextCompat.getColor(
                            binding.root.context,
                            R.color.textPrimary02
                        )
                    )
                    actions = "view"
                }

                19 -> {
                    binding.tvOrderActionsStatus.show()
                    binding.tvOrderActionsStatus.text =
                        ContextCompat.getString(binding.root.context, R.string.txt_order_cancel)
                    binding.tvOrderActionsStatus.setBackgroundResource(R.drawable.negative_corner_gray)
                    binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_success_20dp)
                    binding.tvOrderStatusMsg.text = data.order_status
                    binding.tvOrderStatusMsg.setTextColor(
                        ContextCompat.getColor(
                            binding.root.context,
                            R.color.textPrimary02
                        )
                    )
                    actions = "cancel"
                }

                21 -> {
                    binding.tvOrderActionsStatus.show()
                    binding.tvOrderActionsStatus.text =
                        ContextCompat.getString(binding.root.context, R.string.str_track)
                    binding.tvOrderActionsStatus.setBackgroundResource(R.drawable.negative_corner_track)
                    binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_processing_20dp)
                    binding.tvOrderStatusMsg.text = data.order_status
                    binding.tvOrderStatusMsg.setTextColor(
                        ContextCompat.getColor(
                            binding.root.context,
                            R.color.textPrimary02
                        )
                    )
                    actions = "view"
                }

                else -> {
                    binding.tvOrderActionsStatus.show()
                    binding.tvOrderActionsStatus.text =
                        ContextCompat.getString(binding.root.context, R.string.txt_view)
                    binding.tvOrderActionsStatus.setBackgroundResource(R.drawable.negative_corner_track)
                    binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_processing_20dp)
                    binding.tvOrderStatusMsg.text = data.order_status
                    binding.tvOrderStatusMsg.setTextColor(
                        ContextCompat.getColor(
                            binding.root.context,
                            R.color.textPrimary02
                        )
                    )
                    actions = "view"
                }

            }
            binding.tvOrderActionsStatus.setOnClickListener {
                callback.invoke(data, actions, position)
            }
        } else {
            var actions: String = ""
            binding.tvFrom.show()
            binding.tvTo.show()
            binding.imvRiderAccept.show()
            binding.imvRestaurant.gone()
            binding.tvFromAddress.visibility = View.VISIBLE
            binding.tvFromAddress.text = data.from_block
            binding.tvRestName.visibility = View.GONE
            binding.tvToAddress.visibility = View.VISIBLE
            binding.tvToAddress.text = data.to_block
            binding.tvPrice.visibility = View.GONE
            binding.llOrderBg.setBackgroundResource(R.drawable.bg_orderid_yellow)
            binding.imvOrderTypeIcon.setImageResource(R.drawable.ic_order_status_box)
            binding.imvRiderAccept.setImageResource(R.drawable.parcel_default_img)

            binding.root.setOnClickListener {
                callback.invoke(data, "track_parcel_finish", position)
            }

            when (data.order_status_id) {
                11 -> {
                    binding.tvOrderActionsStatus.show()
                    binding.tvOrderActionsStatus.text =
                        ContextCompat.getString(binding.root.context, R.string.str_track)
                    binding.tvOrderActionsStatus.setBackgroundResource(R.drawable.negative_corner_track)
                    binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_processing_20dp)
                    binding.tvOrderStatusMsg.text = data.order_status
                    binding.tvOrderStatusMsg.setTextColor(
                        ContextCompat.getColor(
                            binding.root.context,
                            R.color.textPrimary02
                        )
                    )
                    actions = "track"
                }

                12 -> {
                    binding.tvOrderActionsStatus.show()
                    binding.tvOrderActionsStatus.text =
                        binding.root.context.getString(R.string.str_track)
                    binding.tvOrderActionsStatus.setBackgroundResource(R.drawable.negative_corner_track)
                    binding.tvOrderStatusMsg.text = data.order_status
                    binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_processing_20dp)
                    binding.tvOrderStatusMsg.setTextColor(
                        ContextCompat.getColor(
                            binding.root.context,
                            R.color.textPrimary02
                        )
                    )
                    actions = "track"
                }

                13 -> {
                    binding.tvOrderActionsStatus.show()
                    binding.tvOrderActionsStatus.text =
                        ContextCompat.getString(binding.root.context, R.string.txt_view)
                    binding.tvOrderActionsStatus.setBackgroundResource(R.drawable.negative_corner_track)
                    binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_processing_20dp)
                    binding.tvOrderStatusMsg.text = data.order_status
                    binding.tvOrderStatusMsg.setTextColor(
                        ContextCompat.getColor(
                            binding.root.context,
                            R.color.textPrimary02
                        )
                    )
                    actions = "track"
                }

                14 -> {
                    binding.tvOrderActionsStatus.show()
                    binding.tvOrderActionsStatus.text =
                        binding.root.context.getString(R.string.str_track)
                    binding.tvOrderActionsStatus.setBackgroundResource(R.drawable.negative_corner_track)
                    binding.tvOrderStatusMsg.text = data.order_status
                    binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_processing_20dp)
                    binding.tvOrderStatusMsg.setTextColor(
                        ContextCompat.getColor(
                            binding.root.context,
                            R.color.textPrimary02
                        )
                    )
                    actions = "track"
                }

                15 -> {
                    // Delivered and can still be rated: offer to rate (a skipped order too).
                    val showRateNow = data.rider_rating == null && data.can_rate != false &&
                        data.setting?.is_rider_rating_enabled == true
                    binding.tvOrderActionsStatus.show()
                    binding.tvOrderActionsStatus.text =
                        ContextCompat.getString(
                            binding.root.context,
                            if (showRateNow) R.string.txt_rate_now else R.string.txt_view
                        )
                    binding.tvOrderActionsStatus.setBackgroundResource(R.drawable.bg_success_order)
                    binding.tvOrderStatusMsg.text = data.order_status
                    binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_success_20dp)
                    binding.tvOrderStatusMsg.setTextColor(
                        ContextCompat.getColor(
                            binding.root.context,
                            R.color.textPrimary02
                        )
                    )
                    actions = if (showRateNow) "rate_now" else "track"
                }

                16 -> {
                    binding.tvOrderActionsStatus.text =
                        ContextCompat.getString(binding.root.context, R.string.str_track)
                    binding.tvOrderActionsStatus.setBackgroundResource(R.drawable.negative_corner_track)
                    binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_processing_20dp)
                    binding.tvOrderStatusMsg.text = data.order_status
                    binding.tvOrderStatusMsg.setTextColor(
                        ContextCompat.getColor(
                            binding.root.context,
                            R.color.textPrimary02
                        )
                    )
                    actions = "track"
                }

                17 -> {
                    binding.tvOrderStatusMsg.text = data.order_status
                    binding.tvOrderActionsStatus.text =
                        binding.root.context.getString(R.string.str_track)
                    binding.tvOrderActionsStatus.setBackgroundResource(R.drawable.negative_corner_track)
                    binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_processing_20dp)
                    binding.tvOrderStatusMsg.setTextColor(
                        ContextCompat.getColor(
                            binding.root.context,
                            R.color.textPrimary02
                        )
                    )
                    actions = "track"
                }
                20 -> {
                    binding.tvOrderActionsStatus.show()
                    binding.tvOrderActionsStatus.text =
                        ContextCompat.getString(binding.root.context, R.string.txt_view)
                    binding.tvOrderActionsStatus.setBackgroundResource(R.drawable.bg_cancel_order)
                    binding.tvOrderStatusMsg.text = data.order_status
                    binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_status_error_20dp)
                    binding.tvOrderStatusMsg.setTextColor(
                        ContextCompat.getColor(
                            binding.root.context,
                            R.color.textPrimary02
                        )
                    )
                    actions = "track"
                }
                21 -> {
                    binding.tvOrderActionsStatus.show()
                    binding.tvOrderActionsStatus.text =
                        binding.root.context.getString(R.string.str_track)
                    binding.tvOrderActionsStatus.setBackgroundResource(R.drawable.negative_corner_track)
                    binding.tvOrderStatusMsg.text = data.order_status
                    binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_processing_20dp)
                    binding.tvOrderStatusMsg.setTextColor(
                        ContextCompat.getColor(
                            binding.root.context,
                            R.color.textPrimary02
                        )
                    )
                    actions = "track"
                }
                else -> {
                    binding.tvOrderActionsStatus.show()
                    binding.tvOrderActionsStatus.text =
                        ContextCompat.getString(binding.root.context, R.string.txt_view)
                    binding.tvOrderActionsStatus.setBackgroundResource(R.drawable.negative_corner_track)
                    binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_processing_20dp)
                    binding.tvOrderStatusMsg.text = data.order_status
                    binding.tvOrderStatusMsg.setTextColor(
                        ContextCompat.getColor(
                            binding.root.context,
                            R.color.textPrimary02
                        )
                    )
                    actions = "track"
                }
            }

            binding.tvOrderActionsStatus.setOnClickListener {
                callback.invoke(data, actions, position)
            }
        }
    }
}
