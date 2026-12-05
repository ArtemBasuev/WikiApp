package com.artem.wikiapp.store

import kotlinx.browser.localStorage

class LocalStorageKeyValueStore : KeyValueStore {
    override fun getString(key: String): String? = localStorage.getItem(scoped(key))
    override fun putString(key: String, value: String) = localStorage.setItem(scoped(key), value)
    override fun remove(key: String) = localStorage.removeItem(scoped(key))

    private fun scoped(key: String) = "$STORE_NAME.$key"
}
