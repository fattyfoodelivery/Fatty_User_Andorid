package com.orikino.fatty.domain.view_model

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.orikino.fatty.data.repository.CustomerRatingRepository
import com.orikino.fatty.domain.model.RatingFormVO
import com.orikino.fatty.domain.model.TargetRatingRequest
import com.orikino.fatty.domain.model.ServiceStarsRequest
import com.orikino.fatty.domain.model.RatingSubmitRequest
import com.orikino.fatty.domain.model.RatingSectionVO
import com.orikino.fatty.domain.model.RatingFormTargetVO
import com.orikino.fatty.utils.Constants
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.json.JSONObject
import retrofit2.Response
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/** State for the Rate Your Experience screen: the form, the star given to each section, and Submit. */
@HiltViewModel
class RateExperienceViewModel @Inject constructor(
    private val repository: CustomerRatingRepository
) : ViewModel() {

    /** What to rate. Set once the form has loaded. */
    val form = MutableLiveData<RatingFormVO>()

    private val stars = mutableMapOf<String, Int>()
    private var loadJob: Job? = null

    /** True while Submit is in flight. */
    val isSubmitting = MutableLiveData(false)

    /** Set to true once the rating was submitted successfully. */
    val submitted = MutableLiveData(false)

    /** Set when the form could not be loaded: a Constants error key or the server's message. */
    val loadError = MutableLiveData<String>()

    fun loadForm(orderId: Int) {
        if (form.value != null || loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            try {
                val response = repository.fetchRatingForm(orderId)
                val body = response.body()
                val data = body?.data
                if (response.isSuccessful && body?.success == true && data != null) {
                    form.value = data
                } else {
                    loadError.value = when (response.code()) {
                        500 -> Constants.SERVER_ISSUE
                        403 -> Constants.DENIED
                        406 -> Constants.ANOTHER_LOGIN
                        else -> body?.message ?: Constants.SERVER_ISSUE
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
                loadError.value = Constants.CONNECTION_ISSUE
            }
        }
    }

    /** Every section starts unrated (0 stars); the user must pick 1-5 for each. */
    fun starsOf(key: String): Int = stars[key] ?: 0

    /** True when any section shown on the form still has no stars. */
    fun hasUnrated(form: RatingFormVO): Boolean =
        listOfNotNull(form.restaurant, form.rider)
            .filter { form.can_rate && it.isRatable }
            .any { target ->
                target.rating_sections.orEmpty().any { starsOf(starKey(target, it)) == 0 }
            }

    fun setStars(key: String, value: Int) {
        stars[key] = value
    }

    /** Set when Submit fails (a Constants error key or the server's message); null once handled. */
    val submitError = MutableLiveData<String?>()

    /** Key under which the stars of one section of one target are kept. */
    fun starKey(target: RatingFormTargetVO, section: RatingSectionVO) =
        "${target.target_type}_${section.rating_service_id}"

    /** The request for everything shown on the form, with the stars currently selected. */
    fun buildRequest(form: RatingFormVO) = RatingSubmitRequest(
        listOfNotNull(form.restaurant, form.rider)
            .filter { form.can_rate && it.isRatable }
            .map { target ->
                TargetRatingRequest(
                    target.target_type.orEmpty(),
                    target.rating_sections.orEmpty().sortedBy { it.sequence_id }.map { section ->
                        ServiceStarsRequest(section.rating_service_id, starsOf(starKey(target, section)))
                    }
                )
            }
    )

    fun submit(orderId: Int) {
        val currentForm = form.value ?: return
        if (isSubmitting.value == true) return
        isSubmitting.value = true
        viewModelScope.launch {
            try {
                val response = repository.submitRatings(orderId, buildRequest(currentForm))
                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    submitted.value = true
                } else {
                    submitError.value = when (response.code()) {
                        500 -> Constants.SERVER_ISSUE
                        403 -> Constants.DENIED
                        406 -> Constants.ANOTHER_LOGIN
                        else -> body?.message ?: errorMessage(response) ?: Constants.SERVER_ISSUE
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
                submitError.value = Constants.CONNECTION_ISSUE
            } finally {
                isSubmitting.value = false
            }
        }
    }

    // A rejected request (e.g. already rated) explains itself in the error body's "message".
    private fun errorMessage(response: Response<*>): String? = try {
        response.errorBody()?.string()?.let { JSONObject(it).optString("message") }
            ?.takeIf { it.isNotBlank() }
    } catch (e: Exception) {
        null
    }

    companion object {
        const val MAX_STARS = 5
    }
}
