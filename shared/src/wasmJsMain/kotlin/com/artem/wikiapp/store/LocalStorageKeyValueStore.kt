package com.artem.wikiapp.store

import com.artem.wikiapp.platform.localStorageGetItem
import com.artem.wikiapp.platform.localStorageRemoveItem
import com.artem.wikiapp.platform.localStorageSetItem

class LocalStorageKeyValueStore : KeyValueStore {
    override fun getString(key: String): String? = localStorageGetItem(scoped(key))
    override fun putString(key: String, value: String) = localStorageSetItem(scoped(key), value)
    override fun remove(key: String) = localStorageRemoveItem(scoped(key))

    private fun scoped(key: String) = "$STORE_NAME.$key"
}
