package com.artem.wikiapp.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.artem.wikiapp.data.PagedResult
import com.artem.wikiapp.data.WikiPage
import com.artem.wikiapp.data.WikiRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PAGE_SIZE = 20
private const val SEARCH_DEBOUNCE_MS = 400L

class WikiListViewModel(
    private val repository: WikiRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(WikiListState())
    val state: StateFlow<WikiListState> = _state.asStateFlow()

    private val _effects = Channel<WikiListEffect>(Channel.BUFFERED)
    val effects: Flow<WikiListEffect> = _effects.receiveAsFlow()

    private var searchJob: Job? = null
    private var loadMoreJob: Job? = null

    private var activeQuery = ""

    private var nextCursor: String? = null

    init {
        repository.favoriteIds
            .onEach { ids -> _state.update { it.copy(favoriteIds = ids) } }
            .launchIn(viewModelScope)

        search(query = "", debounce = false)
    }

    fun onIntent(intent: WikiListIntent) {
        when (intent) {
            is WikiListIntent.PageClicked ->
                _effects.trySend(WikiListEffect.NavigateToDetail(intent.pageId))

            is WikiListIntent.QueryChanged -> onQueryChanged(intent.value)
            WikiListIntent.LoadMore -> loadMore()

            WikiListIntent.RetryRequested -> {
                val content = _state.value.content
                if (content is WikiListContent.Success && content.loadMore == LoadMoreStatus.Failed) {
                    updateSuccess { it.copy(loadMore = LoadMoreStatus.Available) }
                    loadMore()
                } else {
                    search(activeQuery, debounce = false)
                }
            }

            is WikiListIntent.FavoriteToggled -> repository.toggleFavorite(intent.pageId)
        }
    }

    private fun onQueryChanged(value: String) {
        _state.update { it.copy(query = value) }
        val trimmed = value.trim()
        if (trimmed != activeQuery) search(trimmed, debounce = true)
    }

    private fun search(query: String, debounce: Boolean) {
        activeQuery = query
        searchJob?.cancel()
        loadMoreJob?.cancel()
        updateSuccess { it.copy(loadMore = LoadMoreStatus.Exhausted) }

        searchJob = viewModelScope.launch {
            if (debounce) delay(SEARCH_DEBOUNCE_MS)

            _state.update { it.copy(content = WikiListContent.Loading) }

            repository.searchPages(query, cursor = null, limit = PAGE_SIZE).fold(
                onSuccess = { page ->
                    nextCursor = page.nextCursor
                    _state.update {
                        it.copy(content = WikiListContent.Success(page.items, page.toLoadMoreStatus(), fromCache = page.isFromCache))
                    }
                },
                onFailure = { _ ->
                    nextCursor = null
                    _state.update { it.copy(content = WikiListContent.Error) }
                },
            )
        }
    }

    private fun loadMore() {
        val content = _state.value.content as? WikiListContent.Success ?: return
        if (content.loadMore != LoadMoreStatus.Available) return

        loadMoreJob = viewModelScope.launch {
            updateSuccess { it.copy(loadMore = LoadMoreStatus.Loading) }

            repository.searchPages(activeQuery, cursor = nextCursor, limit = PAGE_SIZE).fold(
                onSuccess = { page ->
                    nextCursor = page.nextCursor
                    val merged = withContext(Dispatchers.Default) {
                        (content.items + page.items).distinctBy { it.pageid }
                    }
                    updateSuccess { it.copy(items = merged, loadMore = page.toLoadMoreStatus(), fromCache = content.fromCache || page.isFromCache) }
                },
                onFailure = { _ ->
                    updateSuccess { it.copy(loadMore = LoadMoreStatus.Failed) }
                },
            )
        }
    }

    private fun updateSuccess(transform: (WikiListContent.Success) -> WikiListContent.Success) {
        _state.update { state ->
            val content = state.content
            if (content is WikiListContent.Success) state.copy(content = transform(content)) else state
        }
    }

    private fun PagedResult<WikiPage>.toLoadMoreStatus(): LoadMoreStatus =
        if (hasMore) LoadMoreStatus.Available else LoadMoreStatus.Exhausted
}