package com.orikino.fatty.domain.view_model

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.orikino.fatty.R
import com.orikino.fatty.domain.model.RatingCriterionDef
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

/** State for the Rate Your Experience screen: the star given to each criterion, and Submit. */
@HiltViewModel
class RateExperienceViewModel @Inject constructor() : ViewModel() {

    // TODO: criteria are mock definitions; load them (and their icons) from the API when it exists.
    val restaurantCriteria = listOf(
        RatingCriterionDef("restaurant_taste", R.string.txt_criteria_taste, R.drawable.ic_taste),
        RatingCriterionDef("restaurant_portion_size", R.string.txt_criteria_portion_size, R.drawable.ic_potion_size),
        RatingCriterionDef("restaurant_menu_variety", R.string.txt_criteria_menu_variety, R.drawable.ic_menu_variety)
    )
    val riderCriteria = listOf(
        RatingCriterionDef("rider_delivery_speed", R.string.txt_criteria_delivery_speed, R.drawable.ic_delivery_speed),
        RatingCriterionDef("rider_communication", R.string.txt_criteria_communication, R.drawable.ic_communication),
        RatingCriterionDef("rider_cleanliness", R.string.txt_criteria_cleanliness, R.drawable.ic_cleanliness)
    )

    private val stars = mutableMapOf<String, Int>()

    /** True while Submit is in flight. */
    val isSubmitting = MutableLiveData(false)

    /** Set to true once the rating was submitted successfully. */
    val submitted = MutableLiveData(false)

    /** Every criterion starts at the maximum; the user lowers what they want to. */
    fun starsOf(key: String): Int = stars[key] ?: MAX_STARS

    fun setStars(key: String, value: Int) {
        stars[key] = value
    }

    // TODO: replace the mock with the real submit call once the ratings API exists.
    fun submit() {
        if (isSubmitting.value == true) return
        isSubmitting.value = true
        viewModelScope.launch {
            delay(600) // simulate network latency
            isSubmitting.value = false
            submitted.value = true
        }
    }

    companion object {
        const val MAX_STARS = 5
    }
}
