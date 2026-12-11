package com.artem.wikiapp.platform

import java.io.File

actual fun exportText(fileName: String, content: String): ExportResult = try {
    val file = File(System.getProperty("user.home"), fileName)
    file.writeText(content)
    ExportResult.SavedTo(file.absolutePath)
} catch (e: Exception) {
    ExportResult.Failed(e.message ?: e::class.simpleName.orEmpty())
}
