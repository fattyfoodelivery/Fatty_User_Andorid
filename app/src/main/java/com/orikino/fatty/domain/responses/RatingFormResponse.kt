package com.orikino.fatty.domain.responses

import com.orikino.fatty.domain.model.RatingFormVO

data class RatingFormResponse(
    var success: Boolean = false,
    var message: String? = null,
    var data: RatingFormVO? = null
)
