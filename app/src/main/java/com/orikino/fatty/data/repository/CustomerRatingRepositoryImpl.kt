package com.orikino.fatty.data.repository

import com.orikino.fatty.data.apiService.CustomerRatingService
import com.orikino.fatty.domain.model.RatingSubmitRequest
import com.orikino.fatty.domain.responses.RatingSubmitResponse
import com.orikino.fatty.domain.responses.MyRatingsResponse
import com.orikino.fatty.domain.responses.RestaurantRatingsResponse
import com.orikino.fatty.domain.responses.RestaurantRatingSummaryResponse
import com.orikino.fatty.domain.responses.RatingFormResponse
import retrofit2.Response
import javax.inject.Inject

class CustomerRatingRepositoryImpl @Inject constructor(
    private val service: CustomerRatingService
) : CustomerRatingRepository {
    override suspend fun fetchMyRatings(
        orderType: String,
        sortBy: String,
        page: Int,
        pageSize: Int
    ): Response<MyRatingsResponse> = service.fetchMyRatings(orderType, sortBy, page, pageSize)

    override suspend fun fetchRatingForm(orderId: Int): Response<RatingFormResponse> =
        service.fetchRatingForm(orderId)

    override suspend fun submitRatings(
        orderId: Int,
        request: RatingSubmitRequest
    ): Response<RatingSubmitResponse> = service.submitRatings(orderId, request)

    override suspend fun fetchRestaurantRatingSummary(
        restaurantId: Int
    ): Response<RestaurantRatingSummaryResponse> = service.fetchRestaurantRatingSummary(restaurantId)

    override suspend fun fetchRestaurantTopRatings(
        restaurantId: Int
    ): Response<RestaurantRatingsResponse> = service.fetchRestaurantRatings(
        restaurantId, sortBy = "highest_rated", page = 1, pageSize = 10, stars = ""
    )

    override suspend fun skipRating(orderId: Int): Response<RatingSubmitResponse> =
        service.skipRating(orderId)
}
