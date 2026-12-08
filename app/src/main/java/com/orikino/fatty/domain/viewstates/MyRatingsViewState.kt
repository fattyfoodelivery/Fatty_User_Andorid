package com.orikino.fatty.domain.viewstates

import com.orikino.fatty.domain.model.MyRatingVO

sealed class MyRatingsViewState {
    /** A fresh first page is loading (new filter, sort or pull-to-refresh). */
    object OnLoadingMyRatings : MyRatingsViewState()

    /** [data] holds every page loaded so far; [totalOrders] is the server's total for the filter. */
    data class OnSuccessMyRatings(val data: List<MyRatingVO>, val totalOrders: Int) : MyRatingsViewState()
    data class OnFailMyRatings(val message: String) : MyRatingsViewState()
}
