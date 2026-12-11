@file:OptIn(ExperimentalForeignApi::class)

package com.artem.wikiapp.platform

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDomainMask
import platform.Foundation.writeToFile

actual fun exportText(fileName: String, content: String): ExportResult {
    val dir = NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true)
        .firstOrNull() as? String ?: return ExportResult.Failed("No documents dir")
    val path = "$dir/$fileName"
    @Suppress("CAST_NEVER_SUCCEEDS")
    val ok = (content as NSString).writeToFile(path, atomically = true, encoding = NSUTF8StringEncoding, error = null)
    return if (ok) ExportResult.SavedTo(path) else ExportResult.Failed("Write failed")
}
