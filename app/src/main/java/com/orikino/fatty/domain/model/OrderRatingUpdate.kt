package com.orikino.fatty.domain.model

/** Pushed by the backend when a rating for [orderId] is created or changed. */
data class OrderRatingUpdate(val orderId: String)
