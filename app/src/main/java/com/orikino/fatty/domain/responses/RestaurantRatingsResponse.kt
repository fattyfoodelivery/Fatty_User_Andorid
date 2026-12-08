package com.orikino.fatty.domain.responses

import com.orikino.fatty.domain.model.RestaurantTopRatingVO

/** `pagination` is not parsed: the screen only ever shows the first page. */
data class RestaurantRatingsResponse(
    var success: Boolean = false,
    var message: String? = null,
    var data: RestaurantRatingsData? = null
)

data class RestaurantRatingsData(
    var restaurant_id: Int = 0,
    var ratings: List<RestaurantTopRatingVO>? = null
)
