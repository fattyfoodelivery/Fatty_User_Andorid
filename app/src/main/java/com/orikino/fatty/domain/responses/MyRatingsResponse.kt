package com.orikino.fatty.domain.responses

import com.orikino.fatty.domain.model.MyRatingVO

data class MyRatingsResponse(
    var success: Boolean = false,
    var message: String? = null,
    var data: MyRatingsData? = null
)

data class MyRatingsData(
    var total_orders: Int = 0,
    var orders: List<MyRatingVO>? = null,
    var pagination: PaginationVO? = null
)

data class PaginationVO(
    var page: Int = 1,
    var pageSize: Int = 0,
    var total: Int = 0,
    var total_pages: Int = 0,
    var has_next_page: Boolean = false,
    var has_previous_page: Boolean = false
)
