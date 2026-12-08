package com.orikino.fatty.domain.model

// Parsed by Moshi's reflective adapter, which matches JSON keys by property name,
// so these are named exactly as the API sends them.

/** One scored service of a rating, e.g. "Taste". */
data class RatingServiceVO(
    var rating_service_id: Int = 0,
    var service_name: String? = null,
    var stars: Int = 0
)

/** What was rated on an order: the restaurant or the rider. */
data class RatingTargetVO(
    var order_rating_id: String? = null,
    /** [TYPE_RESTAURANT] or [TYPE_RIDER] */
    var target_type: String? = null,
    var target_id: Int = 0,
    var target_name: String? = null,
    var target_image: String? = null,
    var average_rating: Double = 0.0,
    var services: List<RatingServiceVO>? = null
) {
    companion object {
        const val TYPE_RESTAURANT = "RESTAURANT"
        const val TYPE_RIDER = "RIDER"
    }
}

/** A rated order in the customer's rating history. */
data class MyRatingVO(
    var order_id: Int = 0,
    /** [TYPE_FOOD] or [TYPE_PARCEL] */
    var order_type: String = TYPE_FOOD,
    var order_status_id: Int = 0,
    var customer_order_id: Int = 0,
    var order_date: String? = null,
    /** "yyyy-MM-dd HH:mm:ss" */
    var rated_at: String? = null,
    var average_rating: Double = 0.0,
    var targets: List<RatingTargetVO>? = null
) {
    fun target(type: String): RatingTargetVO? =
        targets?.firstOrNull { it.target_type.equals(type, ignoreCase = true) }

    companion object {
        const val TYPE_FOOD = "food"
        const val TYPE_PARCEL = "parcel"
    }
}
