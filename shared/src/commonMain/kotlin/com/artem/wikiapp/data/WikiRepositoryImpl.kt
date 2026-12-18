package com.artem.wikiapp.data

import com.artem.wikiapp.data.remote.WikiApi
import com.artem.wikiapp.data.remote.dto.WikiResponseDto
import com.artem.wikiapp.data.remote.toWikiPage
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

private const val IDS_CHUNK = 20

class WikiRepositoryImpl(
    private val api: WikiApi,
    private val favoritesStore: FavoritesStore = FavoritesStore(),
    private val localRepository: StoredWikiRepository = StoredWikiRepository(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : WikiRepository {

    override val favoriteIds: StateFlow<Set<Long>> = favoritesStore.ids

    private val summaries = MutableStateFlow<Map<Long, WikiPage>>(localRepository.pages.value)
    private val details = MutableStateFlow<Map<Long, WikiPage>>(localRepository.pages.value)

    override suspend fun searchPages(
        query: String,
        cursor: String?,
        limit: Int,
    ): Result<PagedResult<WikiPage>> = withContext(dispatcher) {
        val trimmed = query.trim()
        val response = if (trimmed.isEmpty()) {
            api.browse(cursor, limit)
        } else {
            api.search(trimmed, offset = cursor?.toIntOrNull() ?: 0, limit = limit)
        }

        val error = response.exceptionOrNull()
        if (error != null) {
            val cachedList = localRepository.getAllPages()
            val filtered = if (trimmed.isEmpty()) {
                cachedList
            } else {
                cachedList.filter {
                    it.title.contains(trimmed, ignoreCase = true) ||
                            it.extract.contains(trimmed, ignoreCase = true)
                }
            }
            if (filtered.isNotEmpty()) {
                val offset = cursor?.toIntOrNull() ?: 0
                val pageItems = filtered.drop(offset).take(limit)
                val next = if (offset + limit < filtered.size) (offset + limit).toString() else null
                return@withContext Result.success(PagedResult(items = pageItems, nextCursor = next, isFromCache = true))
            }
            return@withContext Result.failure(error)
        }

        response.map { dto ->
            val pages = dto.query?.pages.orEmpty().filter { !it.missing }
            val ordered = if (trimmed.isEmpty()) {
                pages.sortedBy { it.title.replace(' ', '_') }
            } else {
                pages.sortedBy { it.index }
            }
            val items = ordered.map { it.toWikiPage() }
            localRepository.savePages(items)
            summaries.update { it + items.associateBy(WikiPage::pageid) }
            val next = if (trimmed.isEmpty()) {
                dto.continuation?.gapcontinue
            } else {
                dto.continuation?.gsroffset?.toString()
            }
            PagedResult(items = items, nextCursor = next)
        }
    }

    override suspend fun getPage(pageId: Long): Result<WikiPage?> {
        details.value[pageId]?.let {
            if (it.links.isNotEmpty()) return Result.success(it)
        }
        return withContext(dispatcher) {
            val networkResult = api.fetchById(pageId)
            val error = networkResult.exceptionOrNull()
            if (error != null) {
                val cached = details.value[pageId] ?: localRepository.getPage(pageId) ?: summaries.value[pageId]
                if (cached != null) return@withContext Result.success(cached)
                return@withContext Result.failure(error)
            }
            networkResult.map { it.firstPageCached() }
        }
    }

    override suspend fun findPageByTitle(title: String): Result<WikiPage?> =
        withContext(dispatcher) {
            val networkResult = api.fetchByTitle(title)
            val error = networkResult.exceptionOrNull()
            if (error != null) {
                val cached = details.value.values.firstOrNull { it.title.equals(title, ignoreCase = true) }
                    ?: localRepository.getAllPages().firstOrNull { it.title.equals(title, ignoreCase = true) }
                if (cached != null) return@withContext Result.success(cached)
                return@withContext Result.failure(error)
            }
            networkResult.map { it.firstPageCached() }
        }

    override suspend fun getPages(pageIds: Set<Long>): Result<List<WikiPage>> =
        withContext(dispatcher) {
            val known = summaries.value + details.value + localRepository.pages.value
            val missing = pageIds.filter { it !in known }
            if (missing.isEmpty()) {
                return@withContext Result.success(pageIds.mapNotNull { known[it] })
            }

            val fetched = mutableListOf<WikiPage>()
            var fetchError: Throwable? = null
            for (chunk in missing.chunked(IDS_CHUNK)) {
                val result = api.fetchByIds(chunk)
                val error = result.exceptionOrNull()
                if (error != null) {
                    fetchError = error
                    break
                }
                fetched += result.getOrThrow().query?.pages.orEmpty()
                    .filter { !it.missing }
                    .map { it.toWikiPage() }
            }

            if (fetched.isNotEmpty()) {
                localRepository.savePages(fetched)
                summaries.update { it + fetched.associateBy(WikiPage::pageid) }
            }

            val all = known + fetched.associateBy(WikiPage::pageid)
            val resultPages = pageIds.mapNotNull { all[it] }

            if (resultPages.isNotEmpty()) {
                Result.success(resultPages)
            } else if (fetchError != null) {
                Result.failure(fetchError)
            } else {
                Result.success(emptyList())
            }
        }

    override fun toggleFavorite(pageId: Long) {
        favoritesStore.toggle(pageId)
        val page = details.value[pageId] ?: summaries.value[pageId]
        if (page != null) {
            localRepository.savePages(listOf(page))
        }
    }

    private fun WikiResponseDto.firstPageCached(): WikiPage? =
        query?.pages.orEmpty()
            .firstOrNull { !it.missing }
            ?.toWikiPage()
            ?.also { page ->
                localRepository.savePages(listOf(page))
                details.update { it + (page.pageid to page) }
            }
}
