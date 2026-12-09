package com.orikino.fatty.utils.helper

/**
 * `order_status_id` values at which an order is finished. Taken from how the order history list
 * styles each status (delivered = success, cancelled or failed = error).
 */
object OrderStatusIds {
    const val FOOD_DELIVERED = 7
    const val PARCEL_DELIVERED = 15

    private val FOOD_FINISHED = setOf(2, FOOD_DELIVERED, 9, 18, 20)
    private val PARCEL_FINISHED = setOf(PARCEL_DELIVERED, 20)

    /** Still in progress, so worth listening to. */
    fun isFoodOngoing(statusId: Int?) = statusId != null && statusId > 0 && statusId !in FOOD_FINISHED
    fun isParcelOngoing(statusId: Int?) = statusId != null && statusId > 0 && statusId !in PARCEL_FINISHED
}
