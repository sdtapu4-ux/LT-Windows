package com.example.browser

import android.net.Uri
import android.webkit.URLUtil
import com.example.datastore.BrowserSearchEngine
import java.net.URLEncoder
import java.util.UUID

enum class BrowserInternalPage {
    NONE,
    NEW_TAB,
    BOOKMARKS,
    HISTORY,
    DOWNLOADS,
    SETTINGS,
}

data class BrowserTabState(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New Tab",
    val url: String = "",
    val isPrivate: Boolean = false,
    val isDesktopMode: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isSslSecure: Boolean = true,
    val sslErrorMessage: String? = null,
    val internalPage: BrowserInternalPage = BrowserInternalPage.NEW_TAB,
    val lastActiveAt: Long = System.currentTimeMillis(),
    val isEvicted: Boolean = false,
)

data class PendingDownload(
    val url: String,
    val userAgent: String,
    val contentDisposition: String,
    val mimeType: String,
    val contentLength: Long,
    val suggestedFileName: String,
    val isDangerous: Boolean,
    val host: String,
)

object BrowserSecurityUtils {
    private val blockedSchemes = setOf("javascript", "file", "content", "data", "vbscript", "blob")
    private val dangerousExtensions = setOf(
        "apk", "apks", "xapk", "exe", "msi", "bat", "cmd", "sh", "scr", "com",
        "pif", "vbs", "js", "jse", "jar", "dex", "so", "dll", "reg", "hta", "ps1",
    )

    fun isSafeWebUrl(url: String): Boolean {
        val uri = runCatching { Uri.parse(url.trim()) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme in blockedSchemes) return false
        return scheme == "https" || scheme == "http"
    }

    fun resolveInputToUrl(rawInput: String, searchEngine: BrowserSearchEngine): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return searchEngine.homeUrl

        val lower = trimmed.lowercase()
        val hasScheme = lower.contains("://")
        if (hasScheme) {
            val scheme = lower.substringBefore("://")
            return when (scheme) {
                "https" -> trimmed
                "http" -> trimmed
                else -> buildSearchUrl(trimmed, searchEngine)
            }
        }

        // Explicitly block dangerous inline schemes typed into omnibox
        if (blockedSchemes.any { lower.startsWith("$it:") }) {
            return searchEngine.homeUrl
        }

        val looksLikeDomain = !trimmed.contains(' ') &&
            (trimmed.contains('.') || lower.startsWith("localhost")) &&
            !trimmed.startsWith('.') &&
            !trimmed.endsWith('.')

        return if (looksLikeDomain) {
            "https://$trimmed"
        } else {
            buildSearchUrl(trimmed, searchEngine)
        }
    }

    private fun buildSearchUrl(query: String, engine: BrowserSearchEngine): String {
        val encoded = runCatching { URLEncoder.encode(query, "UTF-8") }.getOrDefault(query)
        return "${engine.queryPrefix}$encoded"
    }

    fun isDangerousFileName(fileName: String, mimeType: String): Boolean {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        if (ext in dangerousExtensions) return true
        val mime = mimeType.lowercase()
        return mime.contains("vnd.android.package-archive") ||
            mime.contains("x-msdownload") ||
            mime.contains("x-executable") ||
            mime.contains("x-sh")
    }

    fun extractSafeFileName(url: String, contentDisposition: String, mimeType: String): String {
        val guessed = runCatching {
            URLUtil.guessFileName(url, contentDisposition, mimeType)
        }.getOrDefault("download_file")
        return guessed
            .replace(Regex("[/\\\\:*?\"<>|]"), "_")
            .take(80)
            .ifBlank { "download_file" }
    }

    fun extractHost(url: String): String =
        runCatching { Uri.parse(url).host.orEmpty() }.getOrDefault("")
            .ifBlank { url.take(40) }
}
