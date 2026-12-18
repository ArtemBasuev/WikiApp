package com.artem.wikiapp.store

import platform.Foundation.NSUserDefaults

class UserDefaultsKeyValueStore : KeyValueStore {
    private val defaults = NSUserDefaults.standardUserDefaults

    override fun getString(key: String): String? = defaults.stringForKey(scoped(key))
    override fun putString(key: String, value: String) = defaults.setObject(value, scoped(key))
    override fun remove(key: String) = defaults.removeObjectForKey(scoped(key))

    private fun scoped(key: String) = "$STORE_NAME.$key"
}
