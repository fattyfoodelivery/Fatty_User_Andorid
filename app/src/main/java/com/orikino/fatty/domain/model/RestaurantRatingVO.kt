package com.orikino.fatty.domain.model

// Parsed by Moshi's reflective adapter, which matches JSON keys by property name,
// so these are named exactly as the API sends them.

/** How many ratings gave a restaurant [stars] stars. */
data class RatingDistributionVO(
    var stars: Int = 0,
    var count: Int = 0,
    /** Share of all ratings, 0-100. */
    var percentage: Double = 0.0
)

/** Overall rating of a restaurant. */
data class RestaurantRatingSummaryVO(
    var restaurant_id: Int = 0,
    var average_rating: Double = 0.0,
    var total_ratings: Int = 0,
    var rating_distribution: List<RatingDistributionVO>? = null
) {
    fun percentageOf(stars: Int): Double =
        rating_distribution?.firstOrNull { it.stars == stars }?.percentage ?: 0.0
}

/** One customer's rating of a restaurant, scored per service. */
data class RestaurantTopRatingVO(
    var order_rating_id: String? = null,
    /** Already masked by the server, e.g. "M***k". */
    var customer_name: String? = null,
    var customer_image: String? = null,
    var average_rating: Double = 0.0,
    /** "yyyy-MM-dd HH:mm:ss" */
    var rated_at: String? = null,
    var rating_details: List<RatingServiceVO>? = null
)
