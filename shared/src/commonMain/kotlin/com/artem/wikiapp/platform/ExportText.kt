package com.artem.wikiapp.platform

expect fun exportText(fileName: String, content: String): ExportResult

sealed interface ExportResult {
    data class SavedTo(val path: String) : ExportResult
    data object Handed : ExportResult
    data class Failed(val reason: String) : ExportResult
}
