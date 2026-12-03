package com.orikino.fatty.domain.model

import com.google.gson.annotations.SerializedName

/**
 * Overall rating of a restaurant: how many ratings it got for each star value.
 * Field names are provisional until the backend contract is defined.
 */
data class RestaurantRatingSummaryVO(
    @SerializedName("count_by_star")
    var countByStar: Map<Int, Int> = emptyMap()
) {
    val totalCount: Int get() = countByStar.values.sum()

    val average: Double
        get() = if (totalCount == 0) 0.0
        else countByStar.entries.sumOf { it.key * it.value }.toDouble() / totalCount
}

/** One customer's rating of a restaurant, scored per criterion. */
data class RestaurantTopRatingVO(
    @SerializedName("customer_name")
    var customerName: String = "",
    @SerializedName("review_date")
    var reviewDate: String = "",
    @SerializedName("criteria")
    var criteria: List<RatingCriteriaVO> = emptyList()
)
