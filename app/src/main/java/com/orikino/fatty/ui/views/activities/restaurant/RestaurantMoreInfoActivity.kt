package com.orikino.fatty.ui.views.activities.restaurant

import android.content.Context
import android.content.Intent
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Build
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import coil.load
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.material.appbar.AppBarLayout
import com.google.gson.Gson
import com.orikino.fatty.R
import com.orikino.fatty.adapters.RestAviableTimeAdapterder
import com.orikino.fatty.adapters.RestaurantTopRatingsAdapter
import com.orikino.fatty.app.FattyApp
import com.orikino.fatty.databinding.ActivityRestaurantMoreInfoBinding
import com.orikino.fatty.domain.model.FoodMenuByRestaurantVO
import com.orikino.fatty.domain.model.RestaurantRatingSummaryVO
import com.orikino.fatty.domain.view_model.RestaurantDetailViewModel
import com.orikino.fatty.domain.view_model.RestaurantRatingsViewModel
import com.orikino.fatty.domain.viewstates.RestaurantDetailViewState
import com.orikino.fatty.ui.views.activities.auth.login.LoginActivity
import com.orikino.fatty.ui.views.activities.base.MainActivity
import com.orikino.fatty.ui.views.activities.rest_detail.RestaurantDetailViewActivity
import com.orikino.fatty.ui.views.activities.splash.SplashActivity
import com.orikino.fatty.utils.ConfirmDialog
import com.orikino.fatty.utils.Constants
import com.orikino.fatty.utils.EqualSpacingItemDecoration
import com.orikino.fatty.utils.FattyMap
import com.orikino.fatty.utils.GpsTracker
import com.orikino.fatty.utils.ImageUrlProvider
import com.orikino.fatty.utils.LoadingProgressDialog
import com.orikino.fatty.utils.LocaleHelper
import com.orikino.fatty.utils.PreferenceUtils
import com.orikino.fatty.utils.VerticalSpaceItemDecoration
import com.orikino.fatty.utils.SuccessDialog
import com.orikino.fatty.utils.WarningDialog
import com.orikino.fatty.utils.helper.bindRatingChip
import com.orikino.fatty.utils.helper.fixCutoutOfEdgeToEdge
import com.orikino.fatty.utils.helper.gone
import com.orikino.fatty.utils.helper.show
import com.orikino.fatty.utils.helper.showSnackBar
import com.orikino.fatty.utils.helper.toDefaultRestaurantAddress
import com.orikino.fatty.utils.helper.toDefaultRestaurantName
import com.orikino.fatty.utils.helper.toHourMinuteString
import dagger.hilt.android.AndroidEntryPoint
import io.nlopez.smartlocation.SmartLocation
import java.lang.Exception
import java.util.Locale
import javax.inject.Inject


@AndroidEntryPoint
class RestaurantMoreInfoActivity : AppCompatActivity(), AppBarLayout.OnOffsetChangedListener {

    private val viewModel : RestaurantDetailViewModel by viewModels()
    private lateinit var _binding : ActivityRestaurantMoreInfoBinding
    @Inject
    lateinit var imageUrlProvider: ImageUrlProvider
    private var restAvailableTimeAdapter : RestAviableTimeAdapterder? = null

    private val ratingsViewModel: RestaurantRatingsViewModel by viewModels()
    private var topRatingsAdapter: RestaurantTopRatingsAdapter? = null
    companion object {
        const val RESTAURANT_ID = "restaurant_id"
        const val RESTAURANT = "restaurant"
    }

    private lateinit var fattyMap: FattyMap
    private var restaurant = FoodMenuByRestaurantVO()
    private var restaurantGson = ""
    private var isCheckAbout = true
    private var restaurant_id : Int = 0
    private var page : Int = 1


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        _binding = ActivityRestaurantMoreInfoBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(_binding.root)
        _binding.root.fixCutoutOfEdgeToEdge(_binding.toolbar, true)

        restaurant_id = intent.getIntExtra(RESTAURANT_ID,0)
        restaurantGson = intent.getStringExtra(RESTAURANT).toString()
        restaurant = Gson().fromJson(restaurantGson, FoodMenuByRestaurantVO::class.java)

        _binding.appBarLayout.addOnOffsetChangedListener(this)
        setUpMap()
        convertLatLangToAddress()

        onBackPress()

        setUpAboutReview()
        bindRestaurantInfo()
        setUpAvailableTimeRecycler()
        restaurant.available_time.let { restAvailableTimeAdapter?.setNewData(it) }
        setUpTopRatings()
        showAbout()
        // Nothing to show on the Ratings tab until the summary arrives.
        _binding.llContentReview.gone()

        setUpObserver()
        loadRatings()
    }

    private fun loadRatings() {
        ratingsViewModel.load(restaurant.restaurant_id.takeIf { it != 0 } ?: restaurant_id)
    }


    private fun setUpAboutReview() {
        _binding.btnTabAbout.setOnClickListener { showAbout() }
        _binding.btnTabRatings.setOnClickListener { showRatings() }
    }

    private fun showAbout() {
        styleTab(_binding.btnTabAbout, true)
        styleTab(_binding.btnTabRatings, false)
        _binding.rlAbout.show()
        _binding.rlReview.gone()
    }

    private fun showRatings() {
        styleTab(_binding.btnTabAbout, false)
        styleTab(_binding.btnTabRatings, true)
        _binding.rlAbout.gone()
        _binding.rlReview.show()
        loadRatings() // retries if the first attempt failed
    }

    private fun styleTab(tab: TextView, selected: Boolean) {
        tab.backgroundTintList = ContextCompat.getColorStateList(
            this, if (selected) R.color.fattyPrimary else R.color.natural_200
        )
        tab.setTextColor(
            ContextCompat.getColor(this, if (selected) R.color.white else R.color.text_primary_01)
        )
    }

    private fun setUpObserver() {
        viewModel.viewState.observe(this) { render(it) }
        ratingsViewModel.summary.observe(this) { bindRatingSummary(it) }
        ratingsViewModel.topRatings.observe(this) { topRatingsAdapter?.setNewData(it.toMutableList()) }
        ratingsViewModel.error.observe(this) { message ->
            if (message == null) return@observe
            showRatingsError(message)
            ratingsViewModel.error.value = null
        }
    }

    private fun render(state : RestaurantDetailViewState) {
        when(state) {
            is RestaurantDetailViewState.OnLoadingOperateWishList -> renderOnLoadingOperateWishList()
            is RestaurantDetailViewState.OnSuccessOperateList -> renderOnSuccessOperateWishList(
                state
            )
            is RestaurantDetailViewState.OnFailOperateList -> renderOnFailOperateWishList(
                state
            )
            else -> {}
        }
    }

    private fun renderOnLoadingOperateWishList() {
        LoadingProgressDialog.showLoadingProgress(this)
    }
    private fun renderOnFailOperateWishList(state: RestaurantDetailViewState.OnFailOperateList) {
        LoadingProgressDialog.hideLoadingProgress()
        showSnackBar(state.message)
    }
    private fun renderOnSuccessOperateWishList(state: RestaurantDetailViewState.OnSuccessOperateList) {
        LoadingProgressDialog.hideLoadingProgress()
        if (state.data.success) {
            PreferenceUtils.wishListCount.postValue(state.data.data.wishlist_count)
            PreferenceUtils.wishListRestaurant.postValue(
                Pair(
                    state.data.data.restaurant_id,
                    state.data.data.is_wish
                )
            )
            viewModel.fetchFoodRestMenuByRestId(restaurant_id)
        }
    }

    private fun showRatingsError(message: String) {
        when (message) {
            Constants.ANOTHER_LOGIN -> WarningDialog.Builder(this,
                resources.getString(R.string.already_login_title),
                resources.getString(R.string.already_login_msg),
                resources.getString(R.string.force_login),
                callback = {
                    PreferenceUtils.clearCache()
                    finish()
                    startActivity(Intent(this, SplashActivity::class.java))
                }).show(supportFragmentManager, RestaurantMoreInfoActivity::class.simpleName)

            Constants.DENIED -> WarningDialog.Builder(this,
                resources.getString(R.string.maintain_title),
                resources.getString(R.string.maintain_msg),
                "OK",
                callback = { finishAffinity() }
            ).show(supportFragmentManager, RestaurantMoreInfoActivity::class.simpleName)

            else -> showSnackBar(message)
        }
    }

    private fun bindRatingSummary(summary: RestaurantRatingSummaryVO) {
        // The summary is current, so the header chip follows it to match the card below.
        bindRatingChip(_binding.llReview, _binding.imageView4, _binding.tvRatingCount, summary.average_rating)
        if (summary.total_ratings == 0) {
            _binding.llNoReview.show()
            _binding.llContentReview.gone()
            return
        }
        _binding.llNoReview.gone()
        _binding.llContentReview.show()

        _binding.tvAverage.text = String.format(Locale.US, "%.1f", summary.average_rating)
        _binding.tvBasedOn.text =
            getString(R.string.txt_based_on_ratings, String.format(Locale.US, "%,d", summary.total_ratings))

        // Whole stars, filled up to the rounded average.
        val stars = _binding.llAverageStars
        stars.removeAllViews()
        val size = (20 * resources.displayMetrics.density).toInt()
        val filled = Math.round(summary.average_rating).toInt()
        for (i in 1..5) {
            stars.addView(ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(size, size)
                setImageResource(if (i <= filled) R.drawable.ic_star else R.drawable.ic_star_unselected)
            })
        }

        listOf(
            5 to _binding.pbStar5, 4 to _binding.pbStar4, 3 to _binding.pbStar3,
            2 to _binding.pbStar2, 1 to _binding.pbStar1
        ).forEach { (star, bar) ->
            bar.setProgressCompat(Math.round(summary.percentageOf(star)).toInt(), false)
        }
    }

    private fun setUpTopRatings() {
        _binding.rvTopRatings.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false)
        _binding.rvTopRatings.addItemDecoration(
            VerticalSpaceItemDecoration((12 * resources.displayMetrics.density).toInt())
        )
        topRatingsAdapter = RestaurantTopRatingsAdapter(this, imageUrlProvider)
        _binding.rvTopRatings.adapter = topRatingsAdapter
    }


    override fun onResume() {
        super.onResume()
        checkGPS()
    }

    private fun checkGPS(){
        var gpsTracker = GpsTracker(this)
        if (!gpsTracker.canGetLocation()) {
            gpsTracker.showSettingsAlert()
        } else {
        }
    }

    private fun onBackPress() {
        _binding.ivBack.setOnClickListener {
            onBackPressed()
        }
    }

    private fun bindRestaurantInfo() {
        try {
            if (restaurant.is_wish) _binding.imvFav.setImageResource(R.drawable.ic_fav_filled_32dp)
            else _binding.imvFav.setImageResource(R.drawable.ic_favorite_white)
            favourite()
            //tb_restaurant_name.text = it.toDefaultRestaurantName()
            //tb_delivery_time.text = "${it.average_time} Min"
            _binding.tvAddress.text = restaurant.toDefaultRestaurantAddress()
            _binding.tvTitleRestName.text = restaurant.toDefaultRestaurantName()
            _binding.tvTitleDistance.text = restaurant.average_time.toString()
                .plus("mins ・ ").plus(restaurant.distance).plus("km")
            bindRatingChip(_binding.llReview, _binding.imageView4, _binding.tvRatingCount, restaurant.average_rating)
            _binding.tvRestaurantName.text = restaurant.toDefaultRestaurantName()
            _binding.tvRestaurantAddress.text = restaurant.restaurant_address_en
            _binding.tvDurationDistance.text = "${restaurant.distance_time.toHourMinuteString()}・${restaurant.distance} km"
//                restaurant.average_time.toString()
//                .plus("mins ・ ").plus(restaurant.distance).plus("km")
            _binding.imvRestaurant.load(imageUrlProvider.get(("/restaurant/").plus(restaurant.restaurant_image)))

            //restAvailableTimeAdapter?.setNewData(restaurant.available_time)

        } catch (e: Exception) {
            e.printStackTrace()
        }

        //foodMenuAdapter?.setNewData(restaurant.menu)
    }

    private fun favourite() {
        _binding.imvFav.setOnClickListener {
            if (PreferenceUtils.readUserVO()?.customer_id == 0) {
                ConfirmDialog.Builder(
                    this,
                    resources.getString(R.string.hello),
                    resources.getString(R.string.login_message),
                    resources.getString(R.string.login),
                    callback = {
                        PreferenceUtils.clearCache()
                        finishAffinity()
                        //startActivity<SplashActivity>()
                        val intent = Intent(this, LoginActivity::class.java)
                        startActivity(intent)
                    })
                    .show(
                        supportFragmentManager,
                        RestaurantMoreInfoActivity::class.simpleName
                    )
            } else {
                if (!restaurant.is_wish) _binding.imvFav.setImageResource(R.drawable.ic_fav_filled_32dp)
                else _binding.imvFav.setImageResource(R.drawable.ic_favorite_white)
                viewModel.fetchOperateWishList(restaurant_id)
            }
        }
    }
    private fun setUpMap() {
        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map_view) as SupportMapFragment
        mapFragment.getMapAsync {
            fattyMap = FattyMap(this, it)
            fattyMap.drawMaker(
                LatLng(restaurant.restaurant_latitude, restaurant.restaurant_longitude),
                R.layout.item_restaurant_pinpoint
            )
            fattyMap.animateCamera(
                LatLng(
                    restaurant.restaurant_latitude,
                    restaurant.restaurant_longitude
                )
            )
        }
    }

    private fun convertLatLangToAddress() {
        var addresses: List<Address> = listOf()
        val locations = Location("")
        locations.latitude = restaurant.restaurant_latitude
        locations.longitude = restaurant.restaurant_longitude
        var ss = ""
        try {
            val geocoder = Geocoder(this, Locale.US)
            addresses = geocoder.getFromLocation(locations.latitude, locations.longitude, 1)!!
            ss = addresses[0].getAddressLine(0)
            try {
                showAddress(ss)

            } catch (e: kotlin.Exception) {
            }
        } catch (e: kotlin.Exception) {
        }

    }

    private fun showAddress(address: String) {
        try {
            _binding.tvAddress.text = address
        } catch (e: Exception) {
        }
    }

    private fun setUpAvailableTimeRecycler() {
        val linearLayoutManager =
            LinearLayoutManager(FattyApp.getInstance(), LinearLayoutManager.VERTICAL,false)
        _binding.rvRestAvailableTime.layoutManager = linearLayoutManager
        _binding.rvRestAvailableTime.addItemDecoration(
            EqualSpacingItemDecoration(
                24,
                EqualSpacingItemDecoration.VERTICAL
            )
        )
        _binding.rvRestAvailableTime.setHasFixedSize(true)
        _binding.rvRestAvailableTime.isNestedScrollingEnabled = true
        restAvailableTimeAdapter = RestAviableTimeAdapterder(this) { data,str,pos ->
        }

        _binding.rvRestAvailableTime.adapter = restAvailableTimeAdapter
    }


    override fun onOffsetChanged(appBarLayout: AppBarLayout?, verticalOffset: Int) {
    }

    override fun attachBaseContext(newBase: Context?) {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.TIRAMISU) {
            super.attachBaseContext(LocaleHelper().onAttach(newBase))
        }else{
            super.attachBaseContext(newBase)
        }
    }
}