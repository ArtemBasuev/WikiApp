package com.artem.wikiapp.list

import com.artem.wikiapp.data.WikiPage

data class WikiListState(
    val query: String = "",
    val favoriteIds: Set<Long> = emptySet(),
    val content: WikiListContent = WikiListContent.Loading,
)

sealed interface WikiListContent {
    data object Loading : WikiListContent

    data object Error : WikiListContent

    data class Success(
        val items: List<WikiPage>,
        val loadMore: LoadMoreStatus,
        val fromCache: Boolean = false,
    ) : WikiListContent
}

enum class LoadMoreStatus {
    Available,
    Loading,
    Failed,
    Exhausted,
}