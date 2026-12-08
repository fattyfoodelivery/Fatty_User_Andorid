package com.orikino.fatty.domain.view_model

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.orikino.fatty.data.repository.CustomerRatingRepository
import com.orikino.fatty.domain.model.RestaurantRatingSummaryVO
import com.orikino.fatty.domain.model.RestaurantTopRatingVO
import com.orikino.fatty.utils.Constants
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import retrofit2.Response
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/** Ratings tab of the restaurant info screen: the summary card and the top ratings. */
@HiltViewModel
class RestaurantRatingsViewModel @Inject constructor(
    private val repository: CustomerRatingRepository
) : ViewModel() {

    val summary = MutableLiveData<RestaurantRatingSummaryVO>()
    val topRatings = MutableLiveData<List<RestaurantTopRatingVO>>()

    /** A Constants error key or the server's message; null once handled. */
    val error = MutableLiveData<String?>()

    private var loadJob: Job? = null

    /** Safe to call again: does nothing once loaded, and retries whatever failed. */
    fun load(restaurantId: Int) {
        if (topRatings.value != null || loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            try {
                val loadedSummary = summary.value ?: run {
                    val response = repository.fetchRestaurantRatingSummary(restaurantId)
                    val body = response.body()
                    val data = unwrap(response, body?.success, body?.data, body?.message)
                        ?: return@launch
                    summary.value = data
                    data
                }
                if (loadedSummary.total_ratings == 0) {
                    topRatings.value = emptyList()
                    return@launch
                }
                val response = repository.fetchRestaurantTopRatings(restaurantId)
                val body = response.body()
                val data = unwrap(response, body?.success, body?.data, body?.message) ?: return@launch
                topRatings.value = data.ratings.orEmpty()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
                error.value = Constants.CONNECTION_ISSUE
            }
        }
    }

    /** The payload of a successful call, or null after publishing the error. */
    private fun <T> unwrap(response: Response<*>, success: Boolean?, data: T?, message: String?): T? {
        if (response.isSuccessful && success == true && data != null) return data
        error.value = when (response.code()) {
            500 -> Constants.SERVER_ISSUE
            403 -> Constants.DENIED
            406 -> Constants.ANOTHER_LOGIN
            else -> message ?: Constants.SERVER_ISSUE
        }
        return null
    }
}
