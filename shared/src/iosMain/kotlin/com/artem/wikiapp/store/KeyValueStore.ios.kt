package com.artem.wikiapp.store

actual fun createKeyValueStore(): KeyValueStore = UserDefaultsKeyValueStore()
