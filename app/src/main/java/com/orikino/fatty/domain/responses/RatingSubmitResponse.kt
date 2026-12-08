package com.orikino.fatty.domain.responses

/** Only the outcome is used; the saved ratings in `data` are not needed by any screen yet. */
data class RatingSubmitResponse(
    var success: Boolean = false,
    var message: String? = null
)
