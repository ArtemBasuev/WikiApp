package com.artem.wikiapp.data

import kotlinx.serialization.Serializable

@Serializable
data class WikiPage(
    val pageid: Long,
    val title: String,
    val extract: String,
    val fullurl: String,
    val length: Int,
    val touched: String,
    val categories: List<Category>,
    val links: List<PageLink>,
)

@Serializable
data class Category(
    val title: String
)

@Serializable
data class PageLink(
    val title: String
)
