package com.orikino.fatty.ui.views.activities.parcel

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import com.orikino.fatty.R
import com.orikino.fatty.databinding.ActivityParcelDetailBinding
import com.orikino.fatty.domain.model.ActiveOrderVO
import com.orikino.fatty.domain.model.RatingFormVO
import com.orikino.fatty.domain.model.OrderStatusVO
import com.orikino.fatty.domain.view_model.OrderRatingViewModel
import com.orikino.fatty.domain.view_model.TrackOrderViewModel
import com.orikino.fatty.data.socket.OrderSocketEvent
import com.orikino.fatty.domain.viewstates.OrderDetailWithRatingViewState
import com.orikino.fatty.domain.viewstates.TrackParcelViewState
import com.orikino.fatty.ui.views.activities.auth.login.LoginActivity
import com.orikino.fatty.ui.views.activities.delivery_rating.DeliveryRatingActivity
import com.orikino.fatty.ui.views.components.DeliveryCompletedDialog
import com.orikino.fatty.ui.views.components.OrderRatingSection
import com.orikino.fatty.utils.Constants
import com.orikino.fatty.ui.views.activities.rest_detail.PhotoViewActivity
import com.orikino.fatty.utils.GpsTracker
import com.orikino.fatty.utils.ImageUrlProvider
import com.orikino.fatty.utils.LoadingProgressDialog
import com.orikino.fatty.utils.LocaleHelper
import com.orikino.fatty.utils.PreferenceUtils
import com.orikino.fatty.utils.WarningDialog
import com.orikino.fatty.utils.helper.fixCutoutOfEdgeToEdge
import com.orikino.fatty.utils.helper.OrderStatusIds
import com.orikino.fatty.utils.helper.bindRatingChip
import com.orikino.fatty.utils.helper.gone
import com.orikino.fatty.utils.helper.show
import com.orikino.fatty.utils.helper.showSnackBar
import com.orikino.fatty.utils.helper.toHourMinuteString
import com.orikino.fatty.utils.helper.toThousandSeparator
import com.squareup.picasso.Picasso
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import androidx.core.net.toUri

@AndroidEntryPoint
class ParcelDetailActivity : AppCompatActivity() {

    private lateinit var binding : ActivityParcelDetailBinding
    @Inject
    lateinit var imageUrlProvider: ImageUrlProvider

    private var order_id : String? = ""

    companion object {
        const val ORDER_ID = "order_id"
        const val PARCEL_HISTORY = "parcel_history"
    }

    private var hasResumedOnce = false
    private val ratingViewModel: OrderRatingViewModel by viewModels()
    private var deliveredDialog: android.app.AlertDialog? = null

    private val ratingSection by lazy {
        OrderRatingSection(binding.layoutRating, imageUrlProvider, includeRestaurant = false) {
            openRating()
        }
    }

    private var parcelHistoryVO = ""
    private var data = ActiveOrderVO()

    private val viewModel : TrackOrderViewModel by viewModels()


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityParcelDetailBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)
        binding.root.fixCutoutOfEdgeToEdge(binding.root)

        order_id = intent.getIntExtra(ORDER_ID,0).toString()
        setUpSubScribe()
        onBackPress()



    }



    private fun onBackPress() {
        binding.ivBack.setOnClickListener { finish() }
    }


    private fun setUpSubScribe() {
        //order_id?.let { viewModel.trackParcelOrder(it) }
        order_id?.let { viewModel.orderDetailWithRating(it) }
        viewModel.viewStateOrderDetail.observe(this) {render(it)}
        ratingViewModel.form.observe(this) {
            showRatingSection(ratingSection.bind(it))
            offerRating(it)
        }
        ratingViewModel.skipError.observe(this) { message ->
            if (message == null) return@observe
            showSnackBar(message)
            ratingViewModel.skipError.value = null
        }
        viewModel.socketEvent.observe(this) { event ->
            if (event == null) return@observe
            viewModel.socketEvent.value = null
            onSocketEvent(event)
        }
    }

    private fun render(state : OrderDetailWithRatingViewState) {
        when(state) {
            is OrderDetailWithRatingViewState.OnLoadingOrderDetailDetailWithRating -> renderOnLoadingTrackParcelOrder()
            is OrderDetailWithRatingViewState.OnSuccessOrderDetailWithRating -> renderOnSuccessOrderDetailWithRating(state)
            is OrderDetailWithRatingViewState.OnFailOrderDetailWithRating -> renderOnFailOrderDetailWithRating(state)

        }
    }


    private fun renderOnSuccessOrderDetailWithRating(state: OrderDetailWithRatingViewState.OnSuccessOrderDetailWithRating) {
        LoadingProgressDialog.hideLoadingProgress()
        if (state.data.success == true) {
           state.data.data?.let {
               bindCheckParcelInfo(it)
               updateSocket(it)
           }
        }

    }

    private fun renderOnFailOrderDetailWithRating(state: OrderDetailWithRatingViewState.OnFailOrderDetailWithRating) {

    }

    private fun renderOnLoadingTrackParcelOrder() {
        LoadingProgressDialog.showLoadingProgress(this@ParcelDetailActivity)
    }


    @SuppressLint("SetTextI18n")
    private fun bindCheckParcelInfo(data : ActiveOrderVO) {
        data.order_status?.let { localizeOrderStatus(it) }
        binding.tvOrderId.text = "${getString(R.string.order_id)} ${data.customer_order_id}"
        binding.tvParcelTypeName.text = data.parcel_type?.parcel_type_name
        binding.tvParcelPrice.text= data.item_total_price?.toThousandSeparator().plus(" ").plus(PreferenceUtils.readCurrCurrency()?.currency_symbol)
        binding.tvParcelQtyCount.text = data.item_qty.toString()
        binding.tvOrderStatus.text = data.order_status?.order_status_name
        binding.tvParcelEstimatedDate.text = data.order_date.plus(" | ").plus(data.order_time)
           // (data.estimated_start_time)?.let { dateFormat(it).plus(" | ").plus(data.order_time) }
        binding.tvDeliverDurationDistance.text = ( data.distance_time?.toHourMinuteString()).plus("/").plus(data.distance.toString().plus(" km"))
        binding.tvOrderFrom.text = getString(R.string.sender)
        binding.tvSenderName.text = data.from_sender_name
        binding.tvSenderAddress.text = data.from_parcel_city_name
        binding.tvSenderPhone.text = data.from_sender_phone
        binding.tvSenderNote.text = data.from_pickup_note?.ifEmpty { "-" }

        if (data.to_recipent_name != null){
            binding.tvReceiverName.text = data.to_recipent_name!!.ifEmpty { "-" }
        }
        binding.tvReceiverAddress.text = data.to_parcel_city_name?.ifEmpty { "-" }
        binding.tvReceiverPhone.text  = data.to_recipent_phone?.ifEmpty { "-" }
        binding.tvReceiverNote.text = data.to_drop_note?.ifEmpty { "-" }

        if (!data.parcel_order_note.isNullOrEmpty()){
            binding.llNote.show()
            binding.viewSeven.show()
            binding.tvNote.text = data.parcel_order_note
        }else{
            binding.llNote.gone()
            binding.viewSeven.gone()
        }

        //Ye Yint Note : refractor this, this is only for temporary purpose
        if (data.parcel_images.isNotEmpty()){
            try {
                Log.d("Image",imageUrlProvider.get(("/parcel/parcel_image/").plus(data.parcel_images[0].parcel_image)))
                binding.iv1.show()
                Picasso.get()
                    .load(imageUrlProvider.get(("/parcel/parcel_image/").plus(data.parcel_images[0].parcel_image)))
                    .error(R.drawable.img_parcel_placeholder)
                    .placeholder(R.drawable.img_parcel_placeholder)
                    .into(binding.iv1)
                binding.iv1.setOnClickListener {
                    val photoViewActivity = PhotoViewActivity.newInstance(imageUrlProvider.get(("/parcel/parcel_image/").plus(data.parcel_images[0].parcel_image)), getString(R.string.txt_image_detail))
                    startActivity(photoViewActivity)
                }
            }catch (e : IndexOutOfBoundsException){
                binding.iv1.gone()
            }
            try {
                binding.iv2.show()
                Picasso.get()
                    .load(imageUrlProvider.get(("/parcel/parcel_image/").plus(data.parcel_images[1].parcel_image)))
                    .error(R.drawable.img_parcel_placeholder)
                    .placeholder(R.drawable.img_parcel_placeholder)
                    .into(binding.iv2)
                binding.iv2.setOnClickListener {
                    val photoViewActivity = PhotoViewActivity.newInstance(imageUrlProvider.get(("/parcel/parcel_image/").plus(data.parcel_images[1].parcel_image)),getString(R.string.txt_image_detail))
                    startActivity(photoViewActivity)
                }
            }catch (e : IndexOutOfBoundsException){
                binding.iv2.gone()
            }
            try {
                binding.iv3.show()
                Picasso.get()
                    .load(imageUrlProvider.get(("/parcel/parcel_image/").plus(data.parcel_images[2].parcel_image)))
                    .error(R.drawable.img_parcel_placeholder)
                    .placeholder(R.drawable.img_parcel_placeholder)
                    .into(binding.iv3)
                binding.iv3.setOnClickListener {
                    val photoViewActivity = PhotoViewActivity.newInstance(imageUrlProvider.get(("/parcel/parcel_image/").plus(data.parcel_images[2].parcel_image)),getString(R.string.txt_image_detail))
                    startActivity(photoViewActivity)
                }
            }catch (e : IndexOutOfBoundsException){
                binding.iv3.gone()
            }
            try {
                binding.iv4.show()
                Picasso.get()
                    .load(imageUrlProvider.get(("/parcel/parcel_image/").plus(data.parcel_images[3].parcel_image)))
                    .error(R.drawable.img_parcel_placeholder)
                    .placeholder(R.drawable.img_parcel_placeholder)
                    .into(binding.iv4)
                binding.iv4.setOnClickListener {
                    val photoViewActivity = PhotoViewActivity.newInstance(imageUrlProvider.get(("/parcel/parcel_image/").plus(data.parcel_images[3].parcel_image)),getString(R.string.txt_image_detail))
                    startActivity(photoViewActivity)
                }
            }catch (e : IndexOutOfBoundsException){
                binding.iv4.gone()
            }
            try {
                binding.iv5.show()
                Picasso.get()
                    .load(imageUrlProvider.get(("/parcel/parcel_image/").plus(data.parcel_images[4].parcel_image)))
                    .error(R.drawable.img_parcel_placeholder)
                    .placeholder(R.drawable.img_parcel_placeholder)
                    .into(binding.iv5)
                binding.iv5.setOnClickListener {
                    val photoViewActivity = PhotoViewActivity.newInstance(imageUrlProvider.get(("/parcel/parcel_image/").plus(data.parcel_images[4].parcel_image)),getString(R.string.txt_image_detail))
                    startActivity(photoViewActivity)
                }
            }catch (e : IndexOutOfBoundsException){
                binding.iv5.gone()
            }
        }

        /*if (data.parcel_extra != null) {
            tv_extra_cover.visibility = View.VISIBLE
            tv_extra_cover_cost.text = "${data.parcel_extra?.parcel_extra_cover_price?.toThousandSeparator()} ${if(data.currency_id == 1) "MMK" else "¥"  }"
            tv_extra_cover_price.text = "${data.parcel_extra?.parcel_extra_cover_price?.toThousandSeparator()} ${if(data.currency_id == 1) "MMK" else "¥"  }"
            //imv_extra_cover.loadSlide(if (BuildConfig.DEBUG) "${Preference.DEVELOPMENT_URL}uploads/parcel/parcel_extra_cover/${data.parcel_extra?.parcel_extra_cover_image}" else "${Preference.PRODUCTION_URL}uploads/parcel/parcel_extra_cover/${data.parcel_extra?.parcel_extra_cover_image}")
        } else {
            tv_extra_cover.visibility = View.GONE
            tv_extra_cover_price.visibility = View.GONE
            imv_extra_cover.visibility = View.GONE
            tv_extra_cover_cost.text = "0 ${if(data?.currency_id == 1) "MMK" else "¥"  }"
        }*/

        /*if (data.have_review == 0) {
            binding.riderRatingView.gone()
        } else {
            binding.riderRatingView.show()
        }

        */
        binding.tvTotalItemPrice.text = data.item_qty.toString()
        if (data.is_abnormal == true){
            binding.tvDeliveryFeeTitle.text = getString(R.string.delivery_fees_abnormal)
        }else{
            binding.tvDeliveryFeeTitle.text = getString(R.string.delivery_fees)
        }

        binding.tvDeliveryFeePrice.text = data.delivery_fee.toThousandSeparator().plus(" ").plus(PreferenceUtils.readCurrCurrency()?.currency_symbol)
        //binding.tvExtraFeePrice.text = data.parcel_extra?.parcel_extra_cover_price?.toThousandSeparator().plus(PreferenceUtils.readCurrCurrency()?.currency_symbol)
        binding.tvBillTotalPrice.text = data.bill_total_price.toThousandSeparator().plus(" ").plus(PreferenceUtils.readCurrCurrency()?.currency_symbol)

        if (data.additional_fee != 0.0 || data.additional_fee_yuan != 0.0){
            binding.rlAdditional.show()
            if (data.currency_id == 1){
                binding.tvAdditionalFee.text = data.additional_fee.toThousandSeparator().plus(" ").plus(PreferenceUtils.readCurrCurrency()?.currency_symbol)
            }else{
                binding.tvAdditionalFee.text = data.additional_fee_yuan.toThousandSeparator().plus(" ").plus(PreferenceUtils.readCurrCurrency()?.currency_symbol)
            }
        }else{
            binding.rlAdditional.gone()
        }

        if (data.parcel_extra?.parcel_extra_cover_price != 0.0){
            binding.rlExtra.show()
            binding.tvExtraFell.text = data.parcel_extra?.parcel_extra_cover_price?.toThousandSeparator().plus(" ").plus(PreferenceUtils.readCurrCurrency()?.currency_symbol)
        }


        if (data.payment_method?.payment_method_id == 1) {
            binding.imvPayment.setImageResource(R.drawable.ic_cash)
            binding.tvPaymentName.text = getString(R.string.cash_on_delivery)
        } else {
            binding.imvPayment.setImageResource(R.drawable.kbz_payment)
            binding.tvPaymentName.text = data.payment_method?.payment_method_name
        }

        bindRiderInfo(data)

        bindRatingSection(data)

        /*when (orderStatus) {
            "parcel" -> {
                binding.tvOrderId.text = "${"Order ID "}: $orderId"
                binding.tvOrderStatus.text = data.parcel_type?.parcel_type_name//resources.getString(R.string.booked_order_successfully)
                MainActivity.isParcel = true
                PreferenceUtils.needToShow = false
            }
            else -> {
                MainActivity.isParcel = false
                binding.tvOrderStatus.text = data.parcel_type?.parcel_type_name//resources.getString(R.string.booked_order_successfully)
                if (isKPay) try {
                    KBZPay.startPay(this@ParcelDetailActivity, orderInfo, sing, singType)
                } catch (e: Exception) {
                    showSnackBar("Kpay Error Found")
                    MainActivity.isOrderHistory = true
                    PreferenceUtils.needToShow = false
                    finish()
                    startActivity<MainActivity>()

                }
            }
        }*/
    }

    private fun bindRiderInfo(data: ActiveOrderVO) {
        val rider = data.rider
        if (rider != null) {
            binding.cvRiderInfo.show()
            binding.tvRiderName.text = rider.rider_user_name
            bindRatingChip(
                binding.llRiderRating,
                binding.ivRiderStar,
                binding.tvRiderRating,
                rider.average_rating
            )
            Picasso.get()
                .load(imageUrlProvider.get("/rider/".plus(rider.rider_image)))
                .placeholder(R.drawable.fatty)
                .error(R.drawable.fatty)
                .into(binding.ivRiderAvatar)
            binding.imvRiderCall.setOnClickListener {
                val intent = android.content.Intent(android.content.Intent.ACTION_DIAL).apply {
                    this.data = "tel:${rider.rider_user_phone}".toUri()
                }
                startActivity(intent)
            }
        } else {
            binding.cvRiderInfo.gone()
        }
    }

    fun convertPhoneNumber(input: String) {
        val formattedNumber = input.removePrefix("+95").removePrefix("959")
        binding.tvReceiverPhone.text = formattedNumber
    }
    // Only a delivered order can have a rating, and only the rating form API knows whether it does.
    private fun bindRatingSection(data: ActiveOrderVO) {
        isRatingSkipped = data.is_rating_skipped
        val id = order_id?.toIntOrNull()
        if (id != null && data.order_status?.order_status_id == OrderStatusIds.PARCEL_DELIVERED) ratingViewModel.load(id)
        else showRatingSection(false)
    }

    private var isRatingSkipped: Int? = null

    // Ask once the order is delivered, can still be rated and was never skipped. The dialog stays
    // until Later (which skips it for good) or Rate Now.
    private fun offerRating(form: RatingFormVO) {
        if (!form.can_rate) {
            deliveredDialog?.dismiss()
            return
        }
        if (isRatingSkipped != 0 || ratingViewModel.skipped || deliveredDialog?.isShowing == true) return
        deliveredDialog = DeliveryCompletedDialog.show(
            this,
            isParcel = true,
            onLater = { order_id?.toIntOrNull()?.let { ratingViewModel.skip(it) } },
            onRateNow = { openRating() }
        )
    }

    private fun showRatingSection(visible: Boolean) {
        val visibility = if (visible) android.view.View.VISIBLE else android.view.View.GONE
        binding.viewRatingDivider.visibility = visibility
        binding.layoutRating.root.visibility = visibility
    }

    // Live updates only while the order is in progress and this screen is visible. A connection
    // already open when the order completes stays until the screen stops, for `order.rated`.
    private var isOngoing = false

    private fun updateSocket(data: ActiveOrderVO) {
        isOngoing = OrderStatusIds.isParcelOngoing(data.order_status?.order_status_id)
        if (isOngoing && lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) listenToOrder()
    }

    private fun listenToOrder() {
        order_id?.let { viewModel.listenToOrder(it) }
    }

    override fun onStart() {
        super.onStart()
        if (isOngoing) listenToOrder()
    }

    override fun onStop() {
        viewModel.stopListeningToOrder()
        super.onStop()
    }

    private fun onSocketEvent(event: OrderSocketEvent) {
        when (event) {
            // Both reload; the rating dialog follows from the fresh rating form.
            OrderSocketEvent.COMPLETED, OrderSocketEvent.RATED -> reloadOrder()
        }
    }

    private fun reloadOrder() {
        order_id?.let { viewModel.orderDetailWithRating(it, showLoading = false) }
    }

    override fun onDestroy() {
        deliveredDialog?.dismiss()
        super.onDestroy()
    }

    private fun openRating() {
        val id = order_id?.toIntOrNull() ?: return
        startActivity(DeliveryRatingActivity.getIntent(this, id, "parcel"))
    }


    private fun localizeOrderStatus(type : OrderStatusVO) {
        when (type.order_status_id) {
            11 -> {
                binding.tvOrderStatus.text = type.order_status_name
                binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_processing_20dp)
            }
            12 -> {
                binding.tvOrderStatus.text = type.order_status_name
                binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_processing_20dp)
            }
            14 -> {
                binding.tvOrderStatus.text = type.order_status_name
                binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_processing_20dp)
            }
            15 -> {
                binding.tvOrderStatus.text = type.order_status_name
                binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_success_20dp)
            }
            16 -> {
                binding.tvOrderStatus.text = type.order_status_name
                binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_processing_20dp)
            }
            17 -> {
                binding.tvOrderStatus.text = type.order_status_name
                binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_processing_20dp)
            }
            18 -> {
                binding.tvOrderStatus.text = type.order_status_name//resources.getString(R.string.kpay_pending)
                binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_processing_20dp)
            }

            19 -> {
                binding.tvOrderStatus.text = type.order_status_name//resources.getString(R.string.kpay_success)
                binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_success_20dp)
            }

            20 -> {
                binding.tvOrderStatus.text = type.order_status_name//resources.getString(R.string.kpay_fail)
                binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_status_error_20dp)
            }
            21 -> {
                binding.tvOrderStatus.text = type.order_status_name//resources.getString(R.string.kpay_pending)
                binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_processing_20dp)
            }
            else -> {
                binding.tvOrderStatus.text = type.order_status_name//resources.getString(R.string.kpay_pending)
                binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_processing_20dp)
            }

        }
    }
    private fun renderOnFailTrackParcelOrder(state: TrackParcelViewState.OnFailTrackParcelOrder) {
        LoadingProgressDialog.hideLoadingProgress()
        when (state.message) {

            "Server Issue" -> {
                showSnackBar(state.message)
            }

            "Another Login" -> {
                WarningDialog.Builder(this@ParcelDetailActivity,
                    resources.getString(R.string.already_login_title),
                    resources.getString(R.string.already_login_msg),
                    resources.getString(R.string.force_login),
                    callback = {
                        PreferenceUtils.clearCache()
                        finish()
                        startActivity(LoginActivity.getIntent("wish_list"))
                    }).show(supportFragmentManager, ParcelDetailActivity::class.simpleName)
            }

            "Denied" -> WarningDialog.Builder(this@ParcelDetailActivity,
                resources.getString(R.string.maintain_title),
                resources.getString(R.string.maintain_msg),
                "OK",
                callback = {
                    finishAffinity()

                }).show(supportFragmentManager, ParcelDetailActivity::class.simpleName)

            else -> showSnackBar(state.message!!)
        }
    }


    // Reload quietly whenever we come back (e.g. from rating), so the order and its rating are
    // always current. The first resume is skipped: onCreate has just loaded it.
    override fun onResume() {
        super.onResume()
        checkGPS()
        if (hasResumedOnce) order_id?.let { viewModel.orderDetailWithRating(it, showLoading = false) }
        hasResumedOnce = true
    }

    private fun checkGPS() {
        var gpsTracker = GpsTracker(this)
        if (!gpsTracker.canGetLocation()) {
            gpsTracker.showSettingsAlert()
        } else {
        }
    }

    override fun attachBaseContext(newBase: Context?) {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.TIRAMISU) {
            super.attachBaseContext(LocaleHelper().onAttach(newBase))
        }else{
            super.attachBaseContext(newBase)
        }
    }

}