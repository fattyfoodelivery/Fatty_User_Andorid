package com.orikino.fatty.ui.views.activities.delivery_rating

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.annotation.SuppressLint
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.activity.addCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.orikino.fatty.R
import com.orikino.fatty.databinding.ActivityDeliveryRatingBinding
import com.orikino.fatty.databinding.ItemRateCriterionBinding
import com.orikino.fatty.databinding.LayoutConfirmCancelDialogBinding
import com.orikino.fatty.databinding.LayoutRatePartyBinding
import com.orikino.fatty.domain.model.ActiveOrderVO
import com.orikino.fatty.domain.model.RatingCriterionDef
import com.orikino.fatty.domain.view_model.RateExperienceViewModel
import com.orikino.fatty.domain.view_model.TrackOrderViewModel
import com.orikino.fatty.domain.viewstates.OrderDetailWithRatingViewState
import com.orikino.fatty.utils.ImageUrlProvider
import com.orikino.fatty.utils.LocaleHelper
import com.orikino.fatty.utils.helper.fixCutoutOfEdgeToEdge
import com.orikino.fatty.utils.helper.gone
import com.squareup.picasso.Picasso
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * "Rate Your Experience": the user scores a restaurant (food orders only) and the rider on a few
 * criteria each, 1-5 stars (all start at 5). Submit is currently a mock (see [RateExperienceViewModel.submit]).
 */
@AndroidEntryPoint
class DeliveryRatingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDeliveryRatingBinding

    @Inject
    lateinit var imageUrlProvider: ImageUrlProvider

    private val formViewModel: RateExperienceViewModel by viewModels()
    private val orderViewModel: TrackOrderViewModel by viewModels()

    private var leaveDialog: AlertDialog? = null
    private var orderId = 0
    private var orderType = ORDER_TYPE_FOOD
    private val includeRestaurant get() = orderType == ORDER_TYPE_FOOD

    companion object {
        const val ORDER_ID = "order_id"
        const val ORDER_TYPE = "order_type"
        const val ORDER_TYPE_FOOD = "food"

        /** Kept for callers that reset it; this screen no longer uses it. */
        const val DOUBLE_SCREEN_CHECK = "double_screen_check"

        fun getIntent(context: Context, order_id: Int, orderType: String?): Intent {
            val intent = Intent(context, DeliveryRatingActivity::class.java)
            intent.putExtra(ORDER_ID, order_id)
            intent.putExtra(ORDER_TYPE, orderType)
            return intent
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDeliveryRatingBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)
        binding.root.fixCutoutOfEdgeToEdge(binding.root)

        orderId = intent.getIntExtra(ORDER_ID, 0)
        orderType = intent.getStringExtra(ORDER_TYPE) ?: ORDER_TYPE_FOOD

        setUpParties()
        setUpActions()
        observe()
        orderViewModel.orderDetailWithRating(orderId.toString(), showLoading = false)
    }

    private fun setUpParties() {
        if (includeRestaurant) {
            setUpParty(
                binding.restaurant, formViewModel.restaurantCriteria,
                getString(R.string.txt_rating_restaurant), cornerDp = 12
            )
        } else {
            binding.restaurant.root.gone()
        }
        setUpParty(
            binding.rider, formViewModel.riderCriteria,
            getString(R.string.txt_rider), cornerDp = 28
        )
    }

    private fun setUpParty(
        party: LayoutRatePartyBinding,
        criteria: List<RatingCriterionDef>,
        caption: String,
        cornerDp: Int
    ) {
        party.tvCaption.text = caption
        party.cvImage.radius = dp(cornerDp).toFloat()
        party.ivImage.setImageResource(
            if (cornerDp == 28) R.drawable.ic_profile_placeholder else R.drawable.restaurant_default_img
        )
        party.llCriteria.removeAllViews()
        val inflater = LayoutInflater.from(this)
        criteria.forEach { criterion ->
            val row = ItemRateCriterionBinding.inflate(inflater, party.llCriteria, false)
            row.tvLabel.setText(criterion.labelRes)
            criterion.iconRes?.let {
                row.ivIcon.setImageResource(it)
                row.ivIcon.visibility = android.view.View.VISIBLE
            }
            buildStars(row.llStars, criterion.key)
            party.llCriteria.addView(row.root)
        }
    }

    // Taps and horizontal drags anywhere on the row of stars set the rating, so the (small)
    // stars themselves are not the only touch target.
    @SuppressLint("ClickableViewAccessibility")
    private fun buildStars(container: LinearLayout, key: String) {
        container.removeAllViews()
        val iconSize = dp(28)
        val pad = dp(2)
        repeat(RateExperienceViewModel.MAX_STARS) {
            container.addView(ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(iconSize + pad * 2, dp(44))
                setPadding(pad, dp(8), pad, dp(8))
                scaleType = ImageView.ScaleType.FIT_CENTER
            })
        }
        container.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                    view.parent?.requestDisallowInterceptTouchEvent(true)
                    val value = ((event.x / view.width) * RateExperienceViewModel.MAX_STARS).toInt() + 1
                    formViewModel.setStars(key, value.coerceIn(1, RateExperienceViewModel.MAX_STARS))
                    renderStars(container, key)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    view.performClick()
                    true
                }
                else -> false
            }
        }
        renderStars(container, key)
    }

    private fun renderStars(container: LinearLayout, key: String) {
        val filled = formViewModel.starsOf(key)
        for (i in 0 until container.childCount) {
            (container.getChildAt(i) as ImageView).setImageResource(
                if (i < filled) R.drawable.ic_star else R.drawable.ic_star_unselected
            )
        }
    }

    private fun updateSubmit() {
        val enabled = formViewModel.isSubmitting.value != true
        binding.btnSubmit.isEnabled = enabled
        binding.btnSubmit.alpha = if (enabled) 1f else 0.5f
    }

    private fun setUpActions() {
        binding.ivClose.setOnClickListener { showLeaveDialog() }
        onBackPressedDispatcher.addCallback(this) { showLeaveDialog() }
        binding.btnSubmit.setOnClickListener { formViewModel.submit() }
    }

    private fun observe() {
        formViewModel.isSubmitting.observe(this) { updateSubmit() }
        formViewModel.submitted.observe(this) { done ->
            if (done == true) {
                startActivity(ReviewSubmittedActivity.getIntent(this, orderId, orderType))
                finish()
            }
        }
        orderViewModel.viewStateOrderDetail.observe(this) { state ->
            if (state is OrderDetailWithRatingViewState.OnSuccessOrderDetailWithRating) {
                state.data.data?.let { bindOrderInfo(it) }
            }
        }
    }

    private fun bindOrderInfo(order: ActiveOrderVO) {
        if (includeRestaurant) {
            binding.restaurant.tvName.text = order.restaurant?.restaurant_name.orEmpty()
            loadImage(binding.restaurant.ivImage, "/restaurant/".plus(order.restaurant?.restaurant_image), R.drawable.restaurant_default_img)
        }
        binding.rider.tvName.text = order.rider?.rider_user_name.orEmpty()
        loadImage(binding.rider.ivImage, "/rider/".plus(order.rider?.rider_image), R.drawable.ic_profile_placeholder)
    }

    private fun loadImage(target: ImageView, path: String, placeholder: Int) {
        Picasso.get().load(imageUrlProvider.get(path)).placeholder(placeholder).error(placeholder).into(target)
    }

    // Asked on both the toolbar close and the system back, since ratings aren't saved until Submit.
    private fun showLeaveDialog() {
        if (leaveDialog?.isShowing == true) return
        val dialogBinding = LayoutConfirmCancelDialogBinding.inflate(LayoutInflater.from(this))
        leaveDialog = AlertDialog.Builder(this).setView(dialogBinding.root).create().apply {
            window?.setBackgroundDrawableResource(android.R.color.transparent)
            dialogBinding.tvTitle.setText(R.string.txt_leave_page_title)
            dialogBinding.tvDesc.setText(R.string.txt_leave_page_desc)
            dialogBinding.btnCancel.setText(R.string.txt_stay)
            dialogBinding.btnContact.setText(R.string.txt_leave)
            dialogBinding.ivClose.setOnClickListener { dismiss() }
            dialogBinding.btnCancel.setOnClickListener { dismiss() }
            dialogBinding.btnContact.setOnClickListener {
                dismiss()
                finish()
            }
            show()
        }
    }

    override fun onDestroy() {
        leaveDialog?.dismiss()
        super.onDestroy()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun attachBaseContext(newBase: Context?) {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.TIRAMISU) {
            super.attachBaseContext(LocaleHelper().onAttach(newBase))
        } else {
            super.attachBaseContext(newBase)
        }
    }
}
