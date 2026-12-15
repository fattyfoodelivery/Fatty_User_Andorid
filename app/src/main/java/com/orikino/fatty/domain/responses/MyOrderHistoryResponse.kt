package com.orikino.fatty.domain.responses

data class MyOrderHistoryResponse(
    val `data`: Data? = null,
    val message: String? = "",
    val success: Boolean? = false
) {
    data class Data(
        val `data`: MutableList<Data> ?= mutableListOf(),
        /** Whether rating is switched on, for the whole list. */
        val setting: Setting? = null,
        val links: Links ? = null,
        val meta: Meta ?= null
    ) {
        data class Data(
            val order_id: Int?,
            val order_type: String?,
            val customer_order_id: String?,
            val order_status_id: Int?,
            val order_status : String?,
            val currency_id: Int?,
            val order_time: String?,
            val total: Double?,
            /** The rating the customer gave; null until the order is rated. */
            val rider_rating: Rating?,
            val restaurant_rating: Rating?,
            /** 1 when the customer skipped the rating dialog; the list still offers Rate Now. */
            val is_rating_skipped: Int?,
            /** False when the backend refuses rating this order; null if the API doesn't say. */
            val can_rate: Boolean?,
            /** Not sent per order: copied from the response's `setting` before display. */
            val setting: Setting? = null,
            val item_count: Int?,
            val from_block : String?,
            val to_block: String?,
            val restaurant_name: String?,
            val restaurant_image: String?,
        )

        data class Setting(
            val is_rider_rating_enabled: Boolean? = false,
            val is_restaurant_rating_enabled: Boolean? = false
        )

        data class Rating(
            val order_rating_id: String?,
            val average_rating: Double?
        )

        data class Links(
            val first: String,
            val last: String,
            val next: String,
            val prev: Any
        )

        data class Meta(
            val current_page: Int,
            val from: Int?,
            val last_page: Int,
            val links: List<Link>,
            val path: String,
            val per_page: Int,
            val to: Int?,
            val total: Int
        ) {
            data class Link(
                val active: Boolean,
                val label: String,
                val url: String
            )
        }
    }
}