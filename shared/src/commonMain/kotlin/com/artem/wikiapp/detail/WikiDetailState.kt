package com.artem.wikiapp.detail

import com.artem.wikiapp.data.WikiPage

enum class LinkLookupError { NotFound, Failed }

sealed interface WikiDetailState {
    data object Loading : WikiDetailState

    data object Error : WikiDetailState

    data object NotFound : WikiDetailState

    data class Content(
        val page: WikiPage,
        val isFavorite: Boolean,
        val linkError: LinkLookupError? = null,
    ) : WikiDetailState
}