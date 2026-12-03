package com.orikino.fatty.domain.view_model

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.orikino.fatty.domain.model.MyRatingVO
import com.orikino.fatty.domain.model.RatedPartyVO
import com.orikino.fatty.domain.model.RatingCriteriaVO
import com.orikino.fatty.domain.viewstates.MyRatingsViewState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

@HiltViewModel
class MyRatingsViewModel @Inject constructor() : ViewModel() {

    enum class Filter { ALL, FOOD, PARCEL }
    enum class Sort { LATEST, HIGHEST_RATED }

    val viewState: MutableLiveData<MyRatingsViewState> = MutableLiveData()

    var filter: Filter = Filter.ALL
        private set
    var sort: Sort = Sort.LATEST
        private set

    private var allRatings: List<MyRatingVO> = emptyList()

    // TODO: replace mock data with a repository call once the ratings API exists.
    fun fetchMyRatings() {
        viewModelScope.launch {
            viewState.value = MyRatingsViewState.OnLoadingMyRatings
            delay(600) // simulate network latency
            allRatings = mockRatings()
            publish()
        }
    }

    fun setFilter(newFilter: Filter) {
        if (filter == newFilter) return
        filter = newFilter
        publish()
    }

    fun setSort(newSort: Sort) {
        if (sort == newSort) return
        sort = newSort
        publish()
    }

    private fun publish() {
        val filtered = allRatings.filter {
            when (filter) {
                Filter.ALL -> true
                Filter.FOOD -> it.order_type == MyRatingVO.TYPE_FOOD
                Filter.PARCEL -> it.order_type == MyRatingVO.TYPE_PARCEL
            }
        }
        val sorted = when (sort) {
            Sort.LATEST -> filtered.sortedByDescending { it.created_at }
            Sort.HIGHEST_RATED -> filtered.sortedWith(
                compareByDescending<MyRatingVO> { averageStar(it) }.thenByDescending { it.created_at }
            )
        }
        viewState.value = MyRatingsViewState.OnSuccessMyRatings(sorted)
    }

    private fun averageStar(rating: MyRatingVO): Double {
        val stars = (rating.restaurant?.criteria.orEmpty() + rating.rider?.criteria.orEmpty()).map { it.star }
        return if (stars.isEmpty()) 0.0 else stars.average()
    }

    private fun time(day: Int, hour: Int): Long = Calendar.getInstance().apply {
        set(2024, Calendar.JANUARY, day, hour, 0, 0)
    }.timeInMillis

    private fun mockRatings(): List<MyRatingVO> = listOf(
        MyRatingVO(
            order_id = 6, order_type = MyRatingVO.TYPE_FOOD, created_at = time(16, 15),
            restaurant = RatedPartyVO(
                "The Royals - Pasta & Steak",
                listOf(
                    RatingCriteriaVO("Taste", 2),
                    RatingCriteriaVO("Portion size", 5),
                    RatingCriteriaVO("Menu variety", 5)
                )
            ),
            rider = RatedPartyVO(
                "Aung Thu Min",
                listOf(
                    RatingCriteriaVO("Delivery Speed", 5),
                    RatingCriteriaVO("Communication", 3),
                    RatingCriteriaVO("Cleanliness", 5)
                )
            )
        ),
        MyRatingVO(
            order_id = 4, order_type = MyRatingVO.TYPE_PARCEL, created_at = time(15, 11),
            rider = RatedPartyVO(
                "Zwe Thiha Soe",
                listOf(
                    RatingCriteriaVO("Delivery Speed", 5),
                    RatingCriteriaVO("Communication", 3),
                    RatingCriteriaVO("Cleanliness", 5)
                )
            )
        ),
        MyRatingVO(
            order_id = 7, order_type = MyRatingVO.TYPE_FOOD, created_at = time(14, 9),
            restaurant = RatedPartyVO(
                "Kungfu Noodles",
                listOf(RatingCriteriaVO("Taste", 5))
            ),
            rider = RatedPartyVO(
                "Aung Thu Min",
                listOf(
                    RatingCriteriaVO("Delivery Speed", 5),
                    RatingCriteriaVO("Cleanliness", 5)
                )
            )
        )
    )
}
