package com.orikino.fatty.data.apiService

import com.orikino.fatty.domain.model.RatingSubmitRequest
import com.orikino.fatty.domain.responses.RatingSubmitResponse
import com.orikino.fatty.domain.responses.MyRatingsResponse
import com.orikino.fatty.domain.responses.RestaurantRatingsResponse
import com.orikino.fatty.domain.responses.RestaurantRatingSummaryResponse
import com.orikino.fatty.domain.responses.RatingFormResponse
import com.orikino.fatty.utils.helper.ApiRouteConstant
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface CustomerRatingService {

    /** The customer is identified by the headers AuthTokenInterceptor adds. */
    @GET(ApiRouteConstant.routeMyRatings)
    suspend fun fetchMyRatings(
        @Query("order_type") orderType: String,
        @Query("sort_by") sortBy: String,
        @Query("page") page: Int,
        @Query("pageSize") pageSize: Int
    ): Response<MyRatingsResponse>

    /** What can be rated on an order: the restaurant and/or rider, each with its sections. */
    @GET(ApiRouteConstant.routeRatingForm)
    suspend fun fetchRatingForm(@Path("order_id") orderId: Int): Response<RatingFormResponse>

    @POST(ApiRouteConstant.routeSubmitRatings)
    suspend fun submitRatings(
        @Path("order_id") orderId: Int,
        @Body request: RatingSubmitRequest
    ): Response<RatingSubmitResponse>

    @GET(ApiRouteConstant.routeRestaurantRatingSummary)
    suspend fun fetchRestaurantRatingSummary(
        @Path("restaurant_id") restaurantId: Int
    ): Response<RestaurantRatingSummaryResponse>

    @GET(ApiRouteConstant.routeRestaurantRatings)
    suspend fun fetchRestaurantRatings(
        @Path("restaurant_id") restaurantId: Int,
        @Query("sort_by") sortBy: String,
        @Query("page") page: Int,
        @Query("pageSize") pageSize: Int,
        /** Empty means every star value. */
        @Query("stars") stars: String
    ): Response<RestaurantRatingsResponse>

    /** The customer chose not to rate this order, so it stops being offered. */
    @PATCH(ApiRouteConstant.routeSkipRating)
    suspend fun skipRating(@Path("order_id") orderId: Int): Response<RatingSubmitResponse>
}
