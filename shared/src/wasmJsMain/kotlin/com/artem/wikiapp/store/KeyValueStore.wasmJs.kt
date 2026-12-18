@file:OptIn(ExperimentalWasmJsInterop::class)

package com.artem.wikiapp.store

actual fun createKeyValueStore(): KeyValueStore = LocalStorageKeyValueStore()
