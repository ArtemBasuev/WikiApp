package com.artem.wikiapp.store

import android.content.Context
import com.artem.wikiapp.platform.AndroidStoreContext

actual fun createKeyValueStore(): KeyValueStore {
    val context = requireNotNull(AndroidStoreContext.value) {
        "AndroidStoreContext должен быть инициализирован в Application перед использованием KeyValueStore"
    }
    return SharedPreferencesKeyValueStore(
        prefs = context.getSharedPreferences(STORE_NAME, Context.MODE_PRIVATE)
    )
}
