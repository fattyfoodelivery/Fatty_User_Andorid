package com.orikino.fatty.domain.model

// Request body for submitting ratings. Moshi writes the property names as the JSON keys.

data class ServiceStarsRequest(
    val rating_service_id: Int,
    val stars: Int
)

data class TargetRatingRequest(
    /** "RESTAURANT" or "RIDER", as sent by the rating form. */
    val target_type: String,
    val services: List<ServiceStarsRequest>
)

data class RatingSubmitRequest(
    val ratings: List<TargetRatingRequest>
)
