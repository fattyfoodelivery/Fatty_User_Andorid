package com.orikino.fatty.domain.view_model

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.orikino.fatty.data.repository.CustomerRatingRepository
import com.orikino.fatty.domain.model.MyRatingVO
import com.orikino.fatty.domain.viewstates.MyRatingsViewState
import com.orikino.fatty.utils.Constants
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

@HiltViewModel
class MyRatingsViewModel @Inject constructor(
    private val repository: CustomerRatingRepository
) : ViewModel() {

    /** [query] is the `order_type` the API expects. */
    enum class Filter(val query: String) { ALL("all"), FOOD("food"), PARCEL("parcel") }

    /** [query] is the `sort_by` the API expects. */
    enum class Sort(val query: String) { LATEST("latest"), HIGHEST_RATED("highest_rated") }

    val viewState: MutableLiveData<MyRatingsViewState> = MutableLiveData()

    var filter: Filter = Filter.ALL
        private set
    var sort: Sort = Sort.LATEST
        private set

    private val ratings = mutableListOf<MyRatingVO>()
    private val knownTotals = mutableMapOf<Filter, Int>()

    /** Orders under the selected tab when it was last loaded; 0 if empty or never loaded. */
    val knownTotal: Int get() = knownTotals[filter] ?: 0
    private var currentPage = 0
    private var hasNextPage = false
    private var loadJob: Job? = null

    fun refresh() = load(page = 1)

    fun loadNextPage() {
        if (!hasNextPage || loadJob?.isActive == true) return
        load(currentPage + 1)
    }

    fun setFilter(newFilter: Filter) {
        if (filter == newFilter) return
        filter = newFilter
        refresh()
    }

    fun setSort(newSort: Sort) {
        if (sort == newSort) return
        sort = newSort
        refresh()
    }

    private fun load(page: Int) {
        // A newer request (filter/sort change) must not be overwritten by an older one.
        loadJob?.cancel()
        if (page == 1) {
            ratings.clear()
            hasNextPage = false
            viewState.value = MyRatingsViewState.OnLoadingMyRatings
        }
        loadJob = viewModelScope.launch {
            try {
                val response = repository.fetchMyRatings(filter.query, sort.query, page, PAGE_SIZE)
                val body = response.body()
                val data = body?.data
                if (response.isSuccessful && body?.success == true && data != null) {
                    ratings.addAll(data.orders.orEmpty())
                    knownTotals[filter] = if (ratings.isEmpty()) 0 else data.total_orders
                    currentPage = page
                    hasNextPage = data.pagination?.has_next_page == true
                    viewState.value =
                        MyRatingsViewState.OnSuccessMyRatings(ratings.toList(), data.total_orders)
                } else {
                    viewState.value = MyRatingsViewState.OnFailMyRatings(
                        when (response.code()) {
                            500 -> Constants.SERVER_ISSUE
                            403 -> Constants.DENIED
                            406 -> Constants.ANOTHER_LOGIN
                            else -> body?.message ?: Constants.SERVER_ISSUE
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
                viewState.value = MyRatingsViewState.OnFailMyRatings(Constants.CONNECTION_ISSUE)
            }
        }
    }

    private companion object {
        const val PAGE_SIZE = 10
    }
}
