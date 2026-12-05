package com.artem.wikiapp.store

import java.io.File

actual fun createKeyValueStore(): KeyValueStore = FileKeyValueStore(
    File(File(System.getProperty("user.home"), ".$STORE_NAME"), "$STORE_NAME.properties")
)
