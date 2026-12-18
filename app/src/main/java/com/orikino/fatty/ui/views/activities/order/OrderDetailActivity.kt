package com.orikino.fatty.ui.views.activities.order

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.orikino.fatty.R
import com.orikino.fatty.adapters.OrderInfoAdapter
import com.orikino.fatty.app.FattyApp
import com.orikino.fatty.databinding.ActivityOrderDetailBinding
import com.orikino.fatty.domain.model.ActiveOrderVO
import com.orikino.fatty.domain.model.RatingFormVO
import com.orikino.fatty.domain.model.OrderStatusVO
import com.orikino.fatty.domain.model.RecommendRestaurantVO
import com.orikino.fatty.domain.view_model.OrderRatingViewModel
import com.orikino.fatty.domain.view_model.TrackOrderViewModel
import com.orikino.fatty.data.socket.OrderSocketEvent
import com.orikino.fatty.domain.viewstates.OrderDetailWithRatingViewState
import com.orikino.fatty.ui.views.activities.auth.login.LoginActivity
import com.orikino.fatty.ui.views.activities.delivery_rating.DeliveryRatingActivity
import com.orikino.fatty.ui.views.components.DeliveryCompletedDialog
import com.orikino.fatty.ui.views.components.OrderRatingSection
import com.orikino.fatty.utils.Constants
import com.orikino.fatty.utils.EqualSpacingItemDecoration
import com.orikino.fatty.utils.ImageUrlProvider
import com.orikino.fatty.utils.LocaleHelper
import com.orikino.fatty.utils.PreferenceUtils
import com.orikino.fatty.utils.WarningDialog
import com.orikino.fatty.utils.helper.fixCutoutOfEdgeToEdge
import com.orikino.fatty.utils.helper.OrderStatusIds
import com.orikino.fatty.utils.helper.bindRatingChip
import com.orikino.fatty.utils.helper.gone
import com.orikino.fatty.utils.helper.show
import com.orikino.fatty.utils.helper.showSnackBar
import com.orikino.fatty.utils.helper.toDefaultRestaurantName
import com.orikino.fatty.utils.helper.toHourMinuteString
import com.orikino.fatty.utils.helper.toThousandSeparator
import com.squareup.picasso.Picasso
import dagger.hilt.android.AndroidEntryPoint
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject
import androidx.core.net.toUri

@AndroidEntryPoint
class OrderDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOrderDetailBinding
    private lateinit var orderInfoAdapter: OrderInfoAdapter

    @Inject
    lateinit var imageUrlProvider: ImageUrlProvider
    private val viewModel: TrackOrderViewModel by viewModels()
    var orderID: String? = ""
    var fromHistory: Boolean = false
    companion object {

        const val ORDER_ID = "order_id"
        const val INTENT_FROM = "from-intent"
    }

    private var hasResumedOnce = false
    private val ratingViewModel: OrderRatingViewModel by viewModels()
    private var deliveredDialog: android.app.AlertDialog? = null

    private val ratingSection by lazy {
        OrderRatingSection(binding.layoutRating, imageUrlProvider, includeRestaurant = true) {
            openRating()
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityOrderDetailBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)
        binding.root.fixCutoutOfEdgeToEdge(binding.root)

        orderID = intent.getIntExtra(ORDER_ID,0).toString()
        fromHistory = intent.getBooleanExtra(INTENT_FROM, false)

        if (fromHistory) {
            binding.tvToolTitle.text = resources.getString(R.string.order_summary)
            binding.llRestaurantContentOrder.gone()
        }
        setUpObserver()
        setUpFoodOrderList()
        onBack()
    }

    private fun onBack() {
        binding.ivBack.setOnClickListener {
            finish()
        }
    }

    private fun setUpObserver() {
        //orderID?.toInt()?.let { viewModel.trackFood(it) }
        orderID?.let { viewModel.orderDetailWithRating(it) }
        viewModel.viewStateOrderDetail.observe(this) { render(it) }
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

    private fun render(state: OrderDetailWithRatingViewState) {
        when (state) {
            is OrderDetailWithRatingViewState.OnLoadingOrderDetailDetailWithRating -> renderOnLoadingOrderDetailDetailWithRating()
            is OrderDetailWithRatingViewState.OnSuccessOrderDetailWithRating -> renderOnSuccessOrderDetailWithRating(state)
            is OrderDetailWithRatingViewState.OnFailOrderDetailWithRating -> renderOnFailOrderDetailWithRating(state)
        }
    }

    private fun renderOnLoadingOrderDetailDetailWithRating() {
        binding.animLoading.show()
        binding.animLoading.isAnimating
    }

    private fun renderOnSuccessOrderDetailWithRating(state: OrderDetailWithRatingViewState.OnSuccessOrderDetailWithRating) {
        binding.animLoading.gone()
        if (state.data.success == true) {
            orderInfoAdapter.setCurrency(if (state.data.data?.currency_id == 1) "MMK" else "¥")
            state.data.data?.foods?.let { orderInfoAdapter.setNewData(it) }
            state.data.data?.let { bindRestaurantInfo(it) }
            state.data.data?.let { bindSendToReceiver(it) }
            state.data.data?.let { bindBillsInfo(it) }
            state.data.data?.let { bindOrderDetailInfo(it) }
            state.data.data?.let { bindRiderInfo(it) }
            state.data.data?.let { bindRatingSection(it) }
            state.data.data?.let { updateSocket(it) }

        }
    }

    private fun setUpFoodOrderList() {
        val linearLayoutManager =
            LinearLayoutManager(FattyApp.getInstance(), LinearLayoutManager.VERTICAL, false)
        binding.rvFoodOrder.layoutManager = linearLayoutManager
        binding.rvFoodOrder.addItemDecoration(
            EqualSpacingItemDecoration(
                24,
                EqualSpacingItemDecoration.VERTICAL
            )
        )
        binding.rvFoodOrder.setHasFixedSize(true)
        binding.rvFoodOrder.isNestedScrollingEnabled = true
        orderInfoAdapter = OrderInfoAdapter(FattyApp.getInstance()) { data, str, pos ->
        }
        binding.rvFoodOrder.adapter = orderInfoAdapter
    }

    private fun bindOrderDetailInfo(data: ActiveOrderVO) {
        binding.tvOrderId.text = resources.getString(R.string.order_id).plus(" ").plus(data.customer_order_id)
        binding.tvOrderEstimatedDate.text = data.order_date.plus(" | ").plus(data.order_time)
        binding.tvDeliverDurationDistance.text = ( data.distance_time?.toHourMinuteString()).plus("/").plus(data.distance.toString().plus(" km"))
        data.order_status?.let { localizeOrderStatus(it) }
    }

    // Only a delivered order can have a rating, and only the rating form API knows whether it does.
    private fun bindRatingSection(data: ActiveOrderVO) {
        isRatingSkipped = data.is_rating_skipped
        val id = orderID?.toIntOrNull()
        if (id != null && data.order_status?.order_status_id == OrderStatusIds.FOOD_DELIVERED) ratingViewModel.load(id)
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
            isParcel = false,
            onLater = { orderID?.toIntOrNull()?.let { ratingViewModel.skip(it) } },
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
        isOngoing = OrderStatusIds.isFoodOngoing(data.order_status?.order_status_id)
        if (isOngoing && lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) listenToOrder()
    }

    private fun listenToOrder() {
        orderID?.let { viewModel.listenToOrder(it) }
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
        orderID?.let { viewModel.orderDetailWithRating(it, showLoading = false) }
    }

    override fun onDestroy() {
        deliveredDialog?.dismiss()
        super.onDestroy()
    }

    private fun openRating() {
        val id = orderID?.toIntOrNull() ?: return
        startActivity(DeliveryRatingActivity.getIntent(this, id, "food"))
    }

    // Reload quietly whenever we come back (e.g. from rating), so the order and its rating are
    // always current. The first resume is skipped: onCreate has just loaded it.
    override fun onResume() {
        super.onResume()
        if (hasResumedOnce) orderID?.let { viewModel.orderDetailWithRating(it, showLoading = false) }
        hasResumedOnce = true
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


    private fun dateFormat(createAt : String) : String {
        val inputDateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSSSS'Z'", Locale.getDefault())
        val outputDateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        val date = inputDateFormat.parse(createAt)
        val formattedDate = outputDateFormat.format(date)
        return formattedDate
    }

    private fun bindRestaurantInfo(data: ActiveOrderVO) {
        val restaurant = data.restaurant
        if (restaurant != null) {
            binding.llRestaurantContentOrder.show()
            Picasso.get()
                .load(imageUrlProvider.get(("/restaurant/").plus(restaurant.restaurant_image)))
                .placeholder(R.drawable.restaurant_default_img)
                .error(R.drawable.restaurant_default_img)
                .into(binding.imvRestaurant)
            binding.tvRestaurantName.text = restaurant.toDefaultRestaurantName()
            binding.tvOrderPrice.text = if (data.currency_id == 1) {
                "${data.item_total_price?.toThousandSeparator()} MMK"
            } else {
                "${data.item_total_price_yuan?.toThousandSeparator()} ¥"
            }
            val qty = data.item_qty ?: data.foods.size
            val itemLabel = getString(if (qty == 1) R.string.txt_item else R.string.txt_items)
            binding.tvItemQty.text = "$qty $itemLabel"
        } else {
            binding.llRestaurantContentOrder.gone()
        }
    }
    private fun bindSendToReceiver(data: ActiveOrderVO) {
        println("cccccc ${data.customer?.customer_name}")
        binding.tvSenderName.text = data.restaurant?.toDefaultRestaurantName()
        val address = if (data.customer_address?.building_system != null){
            "${data.customer_address?.current_address}\n${data.customer_address?.building_system}"
        }else{
            data.current_address
        }
        binding.tvReceiverName.text = PreferenceUtils.readUserVO().customer_name
        binding.tvReceiverAddress.text = address
        if (data.customer_address_secondary_phone == null){
            binding.tvReceiverPhone.text = data.customer_address_phone?.let { convertPhoneNumber(it) }
        }else{
            binding.tvReceiverPhone.text =
                "${data.customer_address_phone?.let { convertPhoneNumber(it) }}, ${convertPhoneNumber(data.customer_address_secondary_phone!!)}"
        }
    }

    fun convertPhoneNumber(input: String): String {
        val formattedNumber = input.removePrefix("+")
        return formattedNumber
    }

    private fun bindBillsInfo(data: ActiveOrderVO) {
        if (!data.order_description.isNullOrEmpty()){
            binding.llNote.show()
            binding.viewSeven.show()
            binding.tvNote.text = data.order_description
        }else{
            binding.llNote.gone()
            binding.viewSeven.gone()
        }
        if (data.currency_id == 1){
            binding.tvBillTotalPrice.text = "${data.bill_total_price?.toThousandSeparator()} MMK"
            binding.tvItemTotal.text = "${data.item_total_price?.toThousandSeparator()} MMK"
            binding.tvDeliveryFee.text =
                "${data.delivery_fee?.toThousandSeparator()} MMK"
            binding.tvAdditionalFee.text = "${data.additional_fee?.toThousandSeparator()} MMK"
        }else{
            binding.tvBillTotalPrice.text = "${data.yuan_price?.toThousandSeparator()} ¥"
            binding.tvItemTotal.text = "${data.item_total_price_yuan?.toThousandSeparator()} ¥"
            binding.tvDeliveryFee.text =
                "${data.delivery_fee_yuan?.toThousandSeparator()} ¥"
            binding.tvAdditionalFee.text = "${data.additional_fee_yuan?.toThousandSeparator()} ¥"
        }
//        if (data.rider != null) {
//            binding.rlAbnormal.show()
//        } else {
//            binding.rlAbnormal.gone()
//        }
        if (data.additional_fee != 0.0 || data.additional_fee_yuan != 0.0){
            binding.rlAdditional.show()
        }else{
            binding.rlAdditional.gone()
        }
        if (data.is_abnormal == true){
            binding.tvDeliveryFeeTitle.text = getString(R.string.delivery_fees_abnormal)
        }else{
            binding.tvDeliveryFeeTitle.text = getString(R.string.delivery_fees)
        }
        if (data.payment_method?.payment_method_id == 1){
            binding.tvPaymentName.text = getString(R.string.cash_on_delivery)
        }else{
            binding.tvPaymentName.text = data.payment_method?.payment_method_name
        }

        if (data.currency_id == 1) {
            if (data.payment_method?.payment_method_id == 1) {
                binding.imvPayment.setImageResource(R.drawable.ic_cash)
            } else {
                binding.imvPayment.setImageResource(R.drawable.kbz_payment)
            }
        }

    }

    private fun localizeOrderStatus(orderStatus: OrderStatusVO) {
        println("status id ${orderStatus.order_status_id}")
        when (orderStatus.order_status_id) {
            1 -> {
                binding.tvOrderStatusMsg.text = orderStatus.order_status_name
            }
            2 -> {
                binding.tvOrderStatusMsg.text = orderStatus.order_status_name
                binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_red_circle_close)
            }
            3 -> {
//                binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_success_20dp)
//                binding.tvOrderStatusMsg.setTextColor(ContextCompat.getColor(this,R.color.success200))
                binding.tvOrderStatusMsg.text = orderStatus.order_status_name
            }
            4 -> {
                binding.tvOrderStatusMsg.text = orderStatus.order_status_name
            }
                5 -> {
                    binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_success_20dp)
    //                binding.tvOrderStatusMsg.setTextColor(ContextCompat.getColor(this,R.color.success200))
                    binding.tvOrderStatusMsg.text = orderStatus.order_status_name
                }
            6 -> {
                binding.tvOrderStatusMsg.text = orderStatus.order_status_name
            }
            7 -> {
                binding.tvOrderStatusMsg.text = orderStatus.order_status_name
                binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_success_20dp)
            }
            8 -> {
                binding.tvOrderStatusMsg.text = orderStatus.order_status_name
            }
            9 -> {
                binding.tvOrderStatusMsg.text = orderStatus.order_status_name
                //binding.tvOrderStatusMsg.setTextColor(ContextCompat.getColor(this,R.color.textError))
                binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_status_error_20dp)
            }
            18 -> {
                binding.tvOrderStatusMsg.text = orderStatus.order_status_name
                //binding.tvOrderStatusMsg.setTextColor(ContextCompat.getColor(this,R.color.textError))
                binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_status_error_20dp)
            }
            19 -> {
                binding.tvOrderStatusMsg.text = orderStatus.order_status_name
                //binding.tvOrderStatusMsg.setTextColor(ContextCompat.getColor(this,R.color.success200))
                binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_success_20dp)
            }
            21 -> {
                binding.tvOrderStatusMsg.text = orderStatus.order_status_name
            }
            20 -> {
                binding.tvOrderStatusMsg.text = orderStatus.order_status_name
                //binding.tvOrderStatusMsg.setTextColor(ContextCompat.getColor(this,R.color.textError))
                binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_status_error_20dp)
            }
            else -> {
                binding.tvOrderStatusMsg.text = orderStatus.order_status_name
                //binding.tvOrderStatusMsg.setTextColor(ContextCompat.getColor(this,R.color.success200))
                binding.ivOrderStatusIcon.setImageResource(R.drawable.ic_order_processing_20dp)
            }
        }
    }

    private fun renderOnFailOrderDetailWithRating(state: OrderDetailWithRatingViewState.OnFailOrderDetailWithRating) {
        binding.animLoading.gone()
        when (state.message) {
            Constants.CONNECTION_ISSUE -> {
                showSnackBar(resources.getString(R.string.no_internet_title))
            }

            Constants.ANOTHER_LOGIN -> startActivity(LoginActivity.getIntent("track_order"))

            Constants.DENIED -> WarningDialog.Builder(
                this,
                resources.getString(R.string.maintain_title),
                resources.getString(R.string.maintain_msg),
                "OK",
                callback = {
                    finishAffinity()
                }
            )
                .show(supportFragmentManager, OrderDetailActivity::class.simpleName)

            Constants.FAILED -> { showSnackBar(state.message) }
            else -> {
                showSnackBar(state.message!!)
            }
        }
    }


    private fun timeConvertDiff(start : String?,end : String?) {
        val dateFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())

        var calendar = Calendar.getInstance()
        val sdate = dateFormat.parse(start)
        val edate = dateFormat.parse((end))
        calendar = Calendar.getInstance().apply {
            time = sdate
        }
        calendar = Calendar.getInstance().apply {
            time = edate
        }
        val startMillis =
            calendar.get(Calendar.HOUR_OF_DAY) * 3600000 +
                    calendar.get(Calendar.MINUTE) * 60000 +
                    calendar.get(Calendar.SECOND) * 1000
        val endMillis =
            calendar.get(Calendar.HOUR_OF_DAY) * 3600000 +
                    calendar.get(Calendar.MINUTE) * 60000 +
                    calendar.get(Calendar.SECOND) * 1000

        val timeDiff = startMillis - endMillis
    }

    override fun attachBaseContext(newBase: Context?) {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.TIRAMISU) {
            super.attachBaseContext(LocaleHelper().onAttach(newBase))
        }else{
            super.attachBaseContext(newBase)
        }
    }
}
