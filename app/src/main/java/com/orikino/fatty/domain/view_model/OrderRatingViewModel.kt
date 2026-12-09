package com.orikino.fatty.domain.view_model

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.orikino.fatty.data.repository.CustomerRatingRepository
import com.orikino.fatty.domain.model.RatingFormVO
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/**
 * Whether a delivered order has been rated, for the Rating section of the order and parcel detail
 * screens. The order detail API does not say, so this asks the rating form API.
 */
@HiltViewModel
class OrderRatingViewModel @Inject constructor(
    private val repository: CustomerRatingRepository
) : ViewModel() {

    val form = MutableLiveData<RatingFormVO>()
    private var loadJob: Job? = null

    /**
     * Fetches again on every call, so a just-submitted rating appears. A failure keeps whatever is
     * already shown and says nothing: the order itself loaded, and the next reload retries.
     */
    fun load(orderId: Int) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            try {
                val response = repository.fetchRatingForm(orderId)
                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    body.data?.let { form.value = it }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
