package com.artem.wikiapp.store

import java.io.File
import java.util.Properties

class FileKeyValueStore(private val file: File) : KeyValueStore {

    private val properties = Properties()

    init {
        reload()
    }

    override fun getString(key: String): String? {
        reload()
        return properties.getProperty(key)
    }

    override fun putString(key: String, value: String) {
        reload()
        properties.setProperty(key, value)
        flush()
    }

    override fun remove(key: String) {
        reload()
        properties.remove(key)
        flush()
    }

    private fun reload() {
        if (file.isFile) {
            try {
                file.inputStream().use { properties.load(it) }
            } catch (_: Exception) {
            }
        }
    }

    private fun flush() {
        try {
            file.parentFile?.mkdirs()
            file.outputStream().use { properties.store(it, STORE_NAME) }
        } catch (_: Exception) {
        }
    }
}
