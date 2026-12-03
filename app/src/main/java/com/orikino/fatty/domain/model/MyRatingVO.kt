package com.orikino.fatty.domain.model

import com.google.gson.annotations.SerializedName

/** One criterion the user scored (e.g. "Taste"), as a number of stars. */
data class RatingCriteriaVO(
    @SerializedName("name")
    var name: String = "",
    @SerializedName("star")
    var star: Int = 0
)

/** The restaurant or rider that was rated, with the scores given. */
data class RatedPartyVO(
    @SerializedName("name")
    var name: String = "",
    @SerializedName("criteria")
    var criteria: List<RatingCriteriaVO> = emptyList()
)

/**
 * A rated order. Currently fed by mock data
 * (see [com.orikino.fatty.domain.view_model.MyRatingsViewModel]); field names are
 * provisional until the backend contract is defined.
 */
data class MyRatingVO(
    @SerializedName("order_id")
    var order_id: Int = 0,
    /** [TYPE_FOOD] or [TYPE_PARCEL] */
    @SerializedName("order_type")
    var order_type: String = TYPE_FOOD,
    /** Epoch millis */
    @SerializedName("created_at")
    var created_at: Long = 0L,
    @SerializedName("restaurant")
    var restaurant: RatedPartyVO? = null,
    @SerializedName("rider")
    var rider: RatedPartyVO? = null
) {
    companion object {
        const val TYPE_FOOD = "food"
        const val TYPE_PARCEL = "parcel"
    }
}
