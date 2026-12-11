package com.artem.wikiapp.data

import com.artem.wikiapp.store.KeyValueStore
import com.artem.wikiapp.store.createKeyValueStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class FavoritesStore(
    private val store: KeyValueStore = createKeyValueStore(),
) {

    private val _ids = MutableStateFlow<Set<Long>>(read())
    val ids: StateFlow<Set<Long>> = _ids.asStateFlow()

    fun toggle(id: Long) {
        _ids.update { current ->
            val next = if (id in current) current - id else current + id
            write(next)
            next
        }
    }

    fun contains(id: Long): Boolean = id in _ids.value

    private fun read(): Set<Long> {
        val raw = store.getString(KEY) ?: return emptySet()
        return try {
            raw.split(",")
                .mapNotNull { it.trim().toLongOrNull() }
                .toSet()
        } catch (_: Exception) {
            store.remove(KEY)
            emptySet()
        }
    }

    private fun write(ids: Set<Long>) {
        if (ids.isEmpty()) {
            store.remove(KEY)
        } else {
            store.putString(KEY, ids.joinToString(","))
        }
    }

    private companion object {
        const val KEY = "favorites"
    }
}
