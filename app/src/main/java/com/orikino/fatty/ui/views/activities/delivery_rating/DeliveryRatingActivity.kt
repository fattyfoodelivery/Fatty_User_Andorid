package com.orikino.fatty.ui.views.activities.delivery_rating

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.annotation.SuppressLint
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.orikino.fatty.R
import com.orikino.fatty.databinding.ActivityDeliveryRatingBinding
import com.orikino.fatty.databinding.ItemRateCriterionBinding
import com.orikino.fatty.databinding.LayoutConfirmCancelDialogBinding
import com.orikino.fatty.databinding.LayoutRatePartyBinding
import com.orikino.fatty.domain.model.RatingFormTargetVO
import com.orikino.fatty.domain.model.RatingFormVO
import com.orikino.fatty.domain.view_model.RateExperienceViewModel
import com.orikino.fatty.ui.views.activities.auth.login.LoginActivity
import com.orikino.fatty.utils.Constants
import com.orikino.fatty.utils.ImageUrlProvider
import com.orikino.fatty.utils.LoadingProgressDialog
import com.orikino.fatty.utils.LocaleHelper
import com.orikino.fatty.utils.PreferenceUtils
import com.orikino.fatty.utils.WarningDialog
import com.orikino.fatty.utils.helper.fixCutoutOfEdgeToEdge
import com.orikino.fatty.utils.helper.gone
import com.orikino.fatty.utils.helper.show
import com.orikino.fatty.utils.helper.showSnackBar
import com.squareup.picasso.Picasso
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * "Rate Your Experience": the user scores a restaurant (food orders only) and the rider on a few
 * criteria each, 1-5 stars (all start empty; Submit waits until every one is rated).
 */
@AndroidEntryPoint
class DeliveryRatingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDeliveryRatingBinding

    @Inject
    lateinit var imageUrlProvider: ImageUrlProvider

    private val formViewModel: RateExperienceViewModel by viewModels()

    private var leaveDialog: AlertDialog? = null
    private var orderId = 0
    private var orderType = ORDER_TYPE_FOOD

    companion object {
        /** Set to true to show the image beside each rating item again. */
        private const val SHOW_SECTION_ICONS = false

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

        // Both cards stay hidden until the form says what can be rated.
        binding.restaurant.root.gone()
        binding.rider.root.gone()
        setUpActions()
        observe()
        updateSubmit()
        if (formViewModel.form.value == null) LoadingProgressDialog.showLoadingProgress(this)
        formViewModel.loadForm(orderId)
    }

    private fun bindForm(form: RatingFormVO) {
        val restaurant = form.restaurant?.takeIf { form.can_rate && it.isRatable }
        val rider = form.rider?.takeIf { form.can_rate && it.isRatable }
        if (restaurant == null && rider == null) {
            Toast.makeText(this, R.string.txt_rating_unavailable, Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        restaurant?.let {
            bindTarget(
                binding.restaurant, it, getString(R.string.txt_rating_restaurant),
                "/restaurant/", R.drawable.restaurant_default_img, cornerDp = 12
            )
        }
        rider?.let {
            bindTarget(
                binding.rider, it, getString(R.string.txt_rider),
                "/rider/", R.drawable.fatty, cornerDp = 28
            )
        }
        updateSubmit()
    }

    private fun bindTarget(
        party: LayoutRatePartyBinding,
        target: RatingFormTargetVO,
        caption: String,
        imageFolder: String,
        placeholder: Int,
        cornerDp: Int
    ) {
        party.root.show()
        party.tvName.text = target.info?.name.orEmpty()
        party.tvCaption.text = caption
        party.cvImage.radius = dp(cornerDp).toFloat()
        val image = target.info?.profile_image
        if (image.isNullOrBlank()) {
            party.ivImage.setImageResource(placeholder)
        } else {
            Picasso.get().load(imageUrlProvider.get(imageFolder + image))
                .placeholder(placeholder).error(placeholder).into(party.ivImage)
        }

        party.llCriteria.removeAllViews()
        val inflater = LayoutInflater.from(this)
        val language = PreferenceUtils.readLanguage()
        target.rating_sections.orEmpty().sortedBy { it.sequence_id }.forEach { section ->
            val row = ItemRateCriterionBinding.inflate(inflater, party.llCriteria, false)
            row.tvLabel.text = section.name?.forLanguage(language).orEmpty()
            // Icons are hidden for now; the row's ImageView stays "gone" (its XML default).
            if (SHOW_SECTION_ICONS) {
                // The backend's image when it has one, else the icon the app ships for the code.
                val fallback = iconFor(section.code)
                if (!section.image.isNullOrBlank()) {
                    row.ivIcon.visibility = View.VISIBLE
                    val request = Picasso.get().load(imageUrlProvider.get("/rating-service/" + section.image))
                    if (fallback != null) request.placeholder(fallback).error(fallback)
                    request.into(row.ivIcon)
                } else if (fallback != null) {
                    row.ivIcon.setImageResource(fallback)
                    row.ivIcon.visibility = View.VISIBLE
                } else {
                    row.ivIcon.visibility = View.INVISIBLE // keep labels aligned
                }
            }
            buildStars(row.llStars, formViewModel.starKey(target, section))
            party.llCriteria.addView(row.root)
        }
    }

    /** The app ships an icon per known section code; a new code without an image shows none. */
    private fun iconFor(code: String?): Int? = when (code) {
        "TASTE" -> R.drawable.ic_taste
        "PORTION_SIZE" -> R.drawable.ic_potion_size
        "MENU_VARIETY" -> R.drawable.ic_menu_variety
        "DELIVERY_SPEED" -> R.drawable.ic_delivery_speed
        "COMMUNICATION" -> R.drawable.ic_communication
        "CLEANLINESS" -> R.drawable.ic_cleanliness
        else -> null
    }

    // Taps and horizontal drags anywhere on the row of stars set the rating, so the (small)
    // stars themselves are not the only touch target.
    @SuppressLint("ClickableViewAccessibility")
    private fun buildStars(container: LinearLayout, key: String) {
        container.removeAllViews()
        // The row is half the screen wide: five equal cells, each star centered in its cell, so
        // the touch position below lines up with the star under the finger.
        repeat(RateExperienceViewModel.MAX_STARS) {
            container.addView(ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, dp(44), 1f)
                setPadding(dp(2), dp(8), dp(2), dp(8))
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
                    updateSubmit()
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
        val form = formViewModel.form.value
        // Submit stays off until every item has stars.
        val enabled = form != null && !formViewModel.hasUnrated(form) && formViewModel.isSubmitting.value != true
        binding.btnSubmit.isEnabled = enabled
        binding.btnSubmit.alpha = if (enabled) 1f else 0.5f
    }

    private fun setUpActions() {
        binding.ivClose.setOnClickListener { showLeaveDialog() }
        onBackPressedDispatcher.addCallback(this) { showLeaveDialog() }
        binding.btnSubmit.setOnClickListener { formViewModel.submit(orderId) }
    }

    private fun observe() {
        formViewModel.isSubmitting.observe(this) { submitting ->
            // Only ever shows here: hiding on `false` would also close the form's loading spinner.
            if (submitting == true) LoadingProgressDialog.showLoadingProgress(this)
            updateSubmit()
        }
        formViewModel.submitError.observe(this) { message ->
            if (message == null) return@observe
            LoadingProgressDialog.hideLoadingProgress()
            // Stay on the screen so the stars aren't lost and Submit can be retried.
            if (!showSessionError(message)) showSnackBar(message)
            formViewModel.submitError.value = null
        }
        formViewModel.submitted.observe(this) { done ->
            if (done == true) {
                LoadingProgressDialog.hideLoadingProgress()
                startActivity(ReviewSubmittedActivity.getIntent(this, orderId, orderType))
                finish()
            }
        }
        formViewModel.form.observe(this) {
            LoadingProgressDialog.hideLoadingProgress()
            bindForm(it)
        }
        formViewModel.loadError.observe(this) {
            LoadingProgressDialog.hideLoadingProgress()
            showLoadError(it)
        }
    }

    // Asked on both the toolbar close and the system back, since ratings aren't saved until Submit.
    private fun showLeaveDialog() {
        if (formViewModel.form.value == null) {
            finish()
            return
        }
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

    // Without a form there is nothing to do here, so every load error leaves the screen.
    private fun showLoadError(message: String) {
        if (showSessionError(message)) return
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        finish()
    }

    /** Shows the app's dialog for "another login" / maintenance. False for any other error. */
    private fun showSessionError(message: String): Boolean {
        when (message) {
            Constants.ANOTHER_LOGIN -> WarningDialog.Builder(this,
                resources.getString(R.string.already_login_title),
                resources.getString(R.string.already_login_msg),
                resources.getString(R.string.force_login),
                callback = {
                    PreferenceUtils.clearCache()
                    finish()
                    startActivity(LoginActivity.getIntent("delivery_rating"))
                }).show(supportFragmentManager, DeliveryRatingActivity::class.simpleName)

            Constants.DENIED -> WarningDialog.Builder(this,
                resources.getString(R.string.maintain_title),
                resources.getString(R.string.maintain_msg),
                "OK",
                callback = { finishAffinity() }
            ).show(supportFragmentManager, DeliveryRatingActivity::class.simpleName)

            else -> return false
        }
        return true
    }

    override fun onDestroy() {
        LoadingProgressDialog.hideLoadingProgress()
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
