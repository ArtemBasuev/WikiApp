package com.artem.wikiapp.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.artem.wikiapp.data.WikiPage
import com.artem.wikiapp.data.WikiRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private sealed interface DetailLoad {
    data object Loading : DetailLoad
    data object Failed : DetailLoad
    data object Missing : DetailLoad
    data class Ready(val page: WikiPage) : DetailLoad
}

class WikiDetailViewModel(
    private val pageId: Long,
    private val repository: WikiRepository,
) : ViewModel() {

    private val loadState = MutableStateFlow<DetailLoad>(DetailLoad.Loading)
    private val linkError = MutableStateFlow<LinkLookupError?>(null)

    val state: StateFlow<WikiDetailState> = combine(
        loadState,
        repository.favoriteIds,
        linkError,
    ) { loaded, ids, error ->
        when (loaded) {
            DetailLoad.Loading -> WikiDetailState.Loading
            DetailLoad.Failed -> WikiDetailState.Error
            DetailLoad.Missing -> WikiDetailState.NotFound
            is DetailLoad.Ready -> WikiDetailState.Content(
                page = loaded.page,
                isFavorite = pageId in ids,
                linkError = error,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, WikiDetailState.Loading)

    private val _effects = Channel<WikiDetailEffect>(Channel.BUFFERED)
    val effects: Flow<WikiDetailEffect> = _effects.receiveAsFlow()

    private var linkJob: Job? = null

    init {
        load()
    }

    private fun load() {
        loadState.value = DetailLoad.Loading
        viewModelScope.launch {
            loadState.value = repository.getPage(pageId).fold(
                onSuccess = { page -> if (page != null) DetailLoad.Ready(page) else DetailLoad.Missing },
                onFailure = { _ -> DetailLoad.Failed },
            )
        }
    }

    fun onIntent(intent: WikiDetailIntent) {
        when (intent) {
            WikiDetailIntent.FavoriteToggled -> {
                if (loadState.value is DetailLoad.Ready) repository.toggleFavorite(pageId)
            }

            is WikiDetailIntent.LinkClicked -> {
                if (linkJob?.isActive == true) return
                linkJob = viewModelScope.launch {
                    val page = repository.findPageByTitle(intent.title).getOrElse {
                        linkError.value = LinkLookupError.Failed
                        return@launch
                    }
                    if (page != null) {
                        _effects.send(WikiDetailEffect.NavigateToDetail(page.pageid))
                    } else {
                        linkError.value = LinkLookupError.NotFound
                    }
                }
            }

            WikiDetailIntent.RetryRequested -> load()
            WikiDetailIntent.LinkErrorShown -> linkError.value = null
        }
    }
}