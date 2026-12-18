@file:OptIn(ExperimentalWasmJsInterop::class)

package com.artem.wikiapp.platform

actual fun exportText(fileName: String, content: String): ExportResult = try {
    downloadBlob(fileName, content)
    ExportResult.Handed
} catch (e: Throwable) {
    ExportResult.Failed(e.message ?: "Download failed")
}

private fun downloadBlob(fileName: String, content: String) {
    js(
        """{
        const blob = new Blob([content], { type: 'text/plain;charset=utf-8' });
        const href = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = href;
        link.download = fileName;
        document.body.appendChild(link);
        link.click();
        document.body.removeChild(link);
        URL.revokeObjectURL(href);
        }"""
    )
}
