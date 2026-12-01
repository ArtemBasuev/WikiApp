package com.artem.wikiapp.favorites

import com.artem.wikiapp.data.WikiPage

sealed interface WikiFavoritesState {
    data object Loading : WikiFavoritesState
    data object Error : WikiFavoritesState

    data object Empty : WikiFavoritesState

    data class Content(val pages: List<WikiPage>) : WikiFavoritesState
}

sealed interface WikiFavoritesIntent {
    data class PageClicked(val pageId: Long) : WikiFavoritesIntent
    data object RetryRequested : WikiFavoritesIntent
}

sealed interface WikiFavoritesEffect {
    data class NavigateToDetail(val pageId: Long) : WikiFavoritesEffect
}