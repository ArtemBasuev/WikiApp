package com.artem.wikiapp.platform

import kotlinx.browser.document
import org.w3c.dom.HTMLAnchorElement
import org.w3c.dom.url.URL
import org.w3c.files.Blob
import org.w3c.files.BlobPropertyBag

actual fun exportText(fileName: String, content: String): ExportResult = try {
    val blob = Blob(arrayOf(content), BlobPropertyBag(type = "text/plain;charset=utf-8"))
    val href = URL.createObjectURL(blob)
    val link = document.createElement("a") as HTMLAnchorElement
    link.href = href
    link.download = fileName
    document.body?.appendChild(link)
    link.click()
    document.body?.removeChild(link)
    URL.revokeObjectURL(href)
    ExportResult.Handed
} catch (e: Throwable) {
    ExportResult.Failed(e.message ?: "Download failed")
}
