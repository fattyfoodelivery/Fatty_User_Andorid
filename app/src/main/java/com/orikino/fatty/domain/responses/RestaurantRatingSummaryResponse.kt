package com.orikino.fatty.domain.responses

import com.orikino.fatty.domain.model.RestaurantRatingSummaryVO

data class RestaurantRatingSummaryResponse(
    var success: Boolean = false,
    var message: String? = null,
    var data: RestaurantRatingSummaryVO? = null
)
