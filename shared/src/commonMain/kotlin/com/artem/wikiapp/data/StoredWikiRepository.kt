package com.artem.wikiapp.data

import com.artem.wikiapp.store.KeyValueStore
import com.artem.wikiapp.store.createKeyValueStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json

class StoredWikiRepository(
    private val store: KeyValueStore = createKeyValueStore(),
    private val json: Json = Json { ignoreUnknownKeys = true },
) {

    private val _pages = MutableStateFlow<Map<Long, WikiPage>>(read())
    val pages: StateFlow<Map<Long, WikiPage>> = _pages.asStateFlow()

    fun savePages(newPages: List<WikiPage>) {
        _pages.update { current ->
            val mutable = current.toMutableMap()
            for (page in newPages) {
                val existing = mutable[page.pageid]
                if (existing != null && existing.links.isNotEmpty() && page.links.isEmpty()) {
                    mutable[page.pageid] = page.copy(links = existing.links)
                } else {
                    mutable[page.pageid] = page
                }
            }
            write(mutable.values.toList())
            mutable
        }
    }

    fun getPage(id: Long): WikiPage? = _pages.value[id]

    fun getAllPages(): List<WikiPage> = _pages.value.values.toList()

    private fun read(): Map<Long, WikiPage> {
        val raw = store.getString(KEY) ?: return emptyMap()
        return try {
            json.decodeFromString<List<WikiPage>>(raw).associateBy { it.pageid }
        } catch (_: Exception) {
            store.remove(KEY)
            emptyMap()
        }
    }

    private fun write(items: List<WikiPage>) {
        try {
            store.putString(KEY, json.encodeToString(items))
        } catch (_: Exception) {
        }
    }

    private companion object {
        const val KEY = "pages_cache"
    }
}
