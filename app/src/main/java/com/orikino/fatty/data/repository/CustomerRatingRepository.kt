package com.orikino.fatty.data.repository

import com.orikino.fatty.domain.model.RatingSubmitRequest
import com.orikino.fatty.domain.responses.RatingSubmitResponse
import com.orikino.fatty.domain.responses.MyRatingsResponse
import com.orikino.fatty.domain.responses.RestaurantRatingsResponse
import com.orikino.fatty.domain.responses.RestaurantRatingSummaryResponse
import com.orikino.fatty.domain.responses.RatingFormResponse
import retrofit2.Response

interface CustomerRatingRepository {
    suspend fun fetchMyRatings(orderType: String, sortBy: String, page: Int, pageSize: Int): Response<MyRatingsResponse>
    suspend fun fetchRatingForm(orderId: Int): Response<RatingFormResponse>
    suspend fun submitRatings(orderId: Int, request: RatingSubmitRequest): Response<RatingSubmitResponse>
    suspend fun fetchRestaurantRatingSummary(restaurantId: Int): Response<RestaurantRatingSummaryResponse>

    /** The restaurant's highest ratings (first page only). */
    suspend fun fetchRestaurantTopRatings(restaurantId: Int): Response<RestaurantRatingsResponse>
    suspend fun skipRating(orderId: Int): Response<RatingSubmitResponse>
}
