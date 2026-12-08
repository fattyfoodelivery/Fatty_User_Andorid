package com.orikino.fatty.domain.model

import com.google.gson.annotations.SerializedName

/** One criterion the user scored (e.g. "Taste"), as a number of stars. Used to draw star rows. */
data class RatingCriteriaVO(
    @SerializedName("name")
    var name: String = "",
    @SerializedName("star")
    var star: Int = 0
)
