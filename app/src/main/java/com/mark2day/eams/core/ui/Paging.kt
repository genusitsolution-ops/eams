package com.mark2day.eams.core.ui

import com.mark2day.eams.core.network.ApiResult
import com.mark2day.eams.core.network.Paginated
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PagedState<T>(
    val items: List<T> = emptyList(),
    val page: Int = 0,
    val hasMore: Boolean = true,
    val loading: Boolean = false,
    val error: String? = null,
    val loadedOnce: Boolean = false
) {
    val isInitialLoading: Boolean get() = loading && items.isEmpty()
    val isEmpty: Boolean get() = loadedOnce && items.isEmpty() && error == null
}

/** Page-by-page loader for the API's `{items, pagination}` lists. */
class Pager<T>(
    private val scope: CoroutineScope,
    private val fetch: suspend (page: Int) -> ApiResult<Paginated<T>>
) {
    private val _state = MutableStateFlow(PagedState<T>())
    val state: StateFlow<PagedState<T>> = _state.asStateFlow()
    private var job: Job? = null

    fun refresh() {
        job?.cancel()
        _state.update { it.copy(loading = true, error = null) }
        job = scope.launch { load(page = 1, replace = true) }
    }

    fun loadMore() {
        val s = _state.value
        if (s.loading || !s.hasMore) return
        _state.update { it.copy(loading = true, error = null) }
        job = scope.launch { load(page = s.page + 1, replace = false) }
    }

    private suspend fun load(page: Int, replace: Boolean) {
        when (val r = fetch(page)) {
            is ApiResult.Success -> {
                val items = r.data?.items.orEmpty()
                val pagination = r.data?.pagination
                _state.update {
                    it.copy(
                        items = if (replace) items else it.items + items,
                        page = page,
                        hasMore = pagination?.hasMore ?: false,
                        loading = false,
                        error = null,
                        loadedOnce = true
                    )
                }
            }
            is ApiResult.Failure -> _state.update {
                it.copy(loading = false, error = r.error.userMessage(), loadedOnce = true)
            }
        }
    }
}
