package com.orikino.fatty.domain.view_model

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.orikino.fatty.domain.model.RatingCriteriaVO
import com.orikino.fatty.domain.model.RestaurantRatingSummaryVO
import com.orikino.fatty.domain.model.RestaurantTopRatingVO
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** Ratings tab of the restaurant info screen. Serves mock data until the ratings API exists. */
@HiltViewModel
class RestaurantRatingsViewModel @Inject constructor() : ViewModel() {

    val summary = MutableLiveData<RestaurantRatingSummaryVO>()
    val topRatings = MutableLiveData<List<RestaurantTopRatingVO>>()

    // TODO: replace the mock data with a repository call keyed by restaurantId.
    fun load(@Suppress("UNUSED_PARAMETER") restaurantId: Int) {
        if (summary.value != null) return
        summary.value = RestaurantRatingSummaryVO(
            mapOf(5 to 5100, 4 to 3900, 3 to 1200, 2 to 520, 1 to 253)
        )
        topRatings.value = listOf(
            mockRating("A***a", "10 Jan 2024 | 7:00 PM", 5, 5, 5),
            mockRating("C***y", "10 Jan 2024 | 7:00 PM", 4, 4, 4),
            mockRating("M****e", "10 Jan 2024 | 7:00 PM", 5, 4, 5),
            mockRating("K***o", "9 Jan 2024 | 12:30 PM", 3, 4, 5)
        )
    }

    private fun mockRating(name: String, date: String, taste: Int, portion: Int, variety: Int) =
        RestaurantTopRatingVO(
            name, date,
            listOf(
                RatingCriteriaVO("Taste", taste),
                RatingCriteriaVO("Portion size", portion),
                RatingCriteriaVO("Menu variety", variety)
            )
        )
}
