package com.orikino.fatty.domain.viewstates

import com.orikino.fatty.domain.model.MyRatingVO

sealed class MyRatingsViewState {
    object OnLoadingMyRatings : MyRatingsViewState()
    /** [data] is already filtered and sorted for display. */
    data class OnSuccessMyRatings(val data: List<MyRatingVO>) : MyRatingsViewState()
    data class OnFailMyRatings(val message: String) : MyRatingsViewState()
}
