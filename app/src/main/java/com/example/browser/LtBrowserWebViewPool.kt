package com.example.browser

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.BuildConfig
import com.example.datastore.BrowserSettings

class LtBrowserWebViewPool(
    private val context: Context,
    private val onPageStarted: (tabId: String, url: String) -> Unit,
    private val onPageFinished: (tabId: String, url: String, title: String, canBack: Boolean, canForward: Boolean, isSslSecure: Boolean) -> Unit,
    private val onProgressChanged: (tabId: String, progress: Int) -> Unit,
    private val onTitleReceived: (tabId: String, title: String) -> Unit,
    private val onSslError: (tabId: String, message: String) -> Unit,
    private val onDownloadRequested: (PendingDownload) -> Unit,
    private val onOpenNewTabUrl: (url: String, isPrivate: Boolean) -> Unit,
    private val onTabEvicted: (tabId: String) -> Unit,
    private val onBlockedScheme: (scheme: String) -> Unit,
) {
    private val webViews = LinkedHashMap<String, WebView>()
    private val privateTabIds = HashSet<String>()
    private var defaultMobileUserAgent: String? = null
    private var debuggingInitialized = false

    @SuppressLint("SetJavaScriptEnabled")
    fun getOrCreate(
        tab: BrowserTabState,
        settings: BrowserSettings,
    ): WebView {
        if (!debuggingInitialized) {
            debuggingInitialized = true
            runCatching {
                // Lazily configure debugging only when a real WebView is first opened
                WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)
            }
        }
        val existing = webViews[tab.id]
        if (existing != null) {
            // Touch LRU order
            webViews.remove(tab.id)
            webViews[tab.id] = existing
            applyDynamicSettings(existing, tab, settings)
            return existing
        }

        // Enforce active WebView memory cap (2, 3, or 4)
        evictIfOverLimit(limit = settings.maxActiveWebViews.coerceIn(2, 4))

        val webView = WebView(context)
        if (defaultMobileUserAgent == null) {
            defaultMobileUserAgent = webView.settings.userAgentString
        }
        if (tab.isPrivate) {
            privateTabIds.add(tab.id)
        }

        configureSecureWebView(webView, tab, settings)
        webViews[tab.id] = webView
        return webView
    }

    fun getIfAlive(tabId: String): WebView? = webViews[tabId]

    fun trimToLimit(limit: Int) {
        evictIfOverLimit(limit.coerceIn(2, 4), includeExactOverflow = true)
    }

    private fun evictIfOverLimit(limit: Int, includeExactOverflow: Boolean = false) {
        val threshold = if (includeExactOverflow) limit else (limit - 1).coerceAtLeast(1)
        while (webViews.size > threshold) {
            val oldestKey = webViews.keys.firstOrNull() ?: break
            destroyTabWebView(oldestKey)
            onTabEvicted(oldestKey)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun applyDynamicSettings(
        webView: WebView,
        tab: BrowserTabState,
        settings: BrowserSettings,
    ) {
        webView.settings.javaScriptEnabled = settings.javaScriptEnabled
        webView.settings.userAgentString = if (tab.isDesktopMode) {
            DESKTOP_USER_AGENT
        } else {
            defaultMobileUserAgent ?: webView.settings.userAgentString
        }

        val allowCookies = !tab.isPrivate && settings.cookiesEnabled
        runCatching {
            val cm = CookieManager.getInstance()
            cm.setAcceptCookie(allowCookies)
            cm.setAcceptThirdPartyCookies(webView, allowCookies && settings.thirdPartyCookiesEnabled)
        }

        if (tab.isPrivate) {
            webView.settings.cacheMode = WebSettings.LOAD_NO_CACHE
            webView.settings.domStorageEnabled = false
            webView.settings.databaseEnabled = false
            @Suppress("DEPRECATION")
            webView.settings.saveFormData = false
        } else {
            webView.settings.cacheMode = WebSettings.LOAD_DEFAULT
            webView.settings.domStorageEnabled = true
            webView.settings.databaseEnabled = true
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureSecureWebView(
        webView: WebView,
        tab: BrowserTabState,
        settings: BrowserSettings,
    ) {
        webView.settings.apply {
            javaScriptEnabled = settings.javaScriptEnabled
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            useWideViewPort = true
            loadWithOverviewMode = true
            // Security hardening: never expose local files or content URIs to untrusted web pages
            allowFileAccess = false
            allowContentAccess = false
            @Suppress("DEPRECATION")
            allowFileAccessFromFileURLs = false
            @Suppress("DEPRECATION")
            allowUniversalAccessFromFileURLs = false
            // Enforce strict HTTPS mixed-content blocking
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                safeBrowsingEnabled = true
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                @Suppress("DEPRECATION")
                forceDark = WebSettings.FORCE_DARK_AUTO
            }
        }

        applyDynamicSettings(webView, tab, settings)

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return false
                val scheme = uri.scheme?.lowercase() ?: return true
                if (scheme == "https" || scheme == "http") {
                    return false
                }
                if (scheme == "mailto" || scheme == "tel") {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, uri).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                        )
                    }
                    return true
                }
                onBlockedScheme(scheme)
                return true
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                if (url != null) {
                    onPageStarted(tab.id, url)
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                if (view != null && url != null) {
                    onPageFinished(
                        tab.id,
                        url,
                        view.title.orEmpty().ifBlank { BrowserSecurityUtils.extractHost(url) },
                        view.canGoBack(),
                        view.canGoForward(),
                        url.startsWith("https://", ignoreCase = true),
                    )
                }
            }

            override fun onReceivedSslError(view: WebView?, handler: SslErrorHandler?, error: SslError?) {
                // Security requirement: NEVER ignore SSL certificate errors
                handler?.cancel()
                val reason = when (error?.primaryError) {
                    SslError.SSL_EXPIRED -> "Certificate has expired."
                    SslError.SSL_IDMISMATCH -> "Certificate hostname mismatch."
                    SslError.SSL_UNTRUSTED -> "Untrusted certificate authority."
                    SslError.SSL_NOTYETVALID -> "Certificate is not yet valid."
                    else -> "Invalid SSL/TLS certificate."
                }
                onSslError(tab.id, "Blocked insecure connection: $reason")
            }

            override fun onRenderProcessGone(
                view: WebView?,
                detail: android.webkit.RenderProcessGoneDetail?,
            ): Boolean {
                // Gracefully recover if Android kills the WebView renderer on low-RAM devices
                destroyTabWebView(tab.id)
                onTabEvicted(tab.id)
                return true
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                onProgressChanged(tab.id, newProgress)
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                if (!title.isNullOrBlank()) {
                    onTitleReceived(tab.id, title)
                }
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: android.os.Message?,
            ): Boolean {
                val hit = view?.hitTestResult
                val url = hit?.extra
                if (!url.isNullOrBlank() && BrowserSecurityUtils.isSafeWebUrl(url)) {
                    onOpenNewTabUrl(url, tab.isPrivate)
                }
                return false
            }
        }

        webView.setDownloadListener(
            DownloadListener { url, userAgent, contentDisposition, mimeType, contentLength ->
                if (!BrowserSecurityUtils.isSafeWebUrl(url)) {
                    onBlockedScheme(Uri.parse(url).scheme ?: "unknown")
                    return@DownloadListener
                }
                val fileName = BrowserSecurityUtils.extractSafeFileName(url, contentDisposition, mimeType)
                val dangerous = BrowserSecurityUtils.isDangerousFileName(fileName, mimeType)
                onDownloadRequested(
                    PendingDownload(
                        url = url,
                        userAgent = userAgent,
                        contentDisposition = contentDisposition,
                        mimeType = mimeType,
                        contentLength = contentLength,
                        suggestedFileName = fileName,
                        isDangerous = dangerous,
                        host = BrowserSecurityUtils.extractHost(url),
                    )
                )
            }
        )
    }

    fun destroyTabWebView(tabId: String) {
        val wv = webViews.remove(tabId) ?: return
        val wasPrivate = privateTabIds.remove(tabId)
        runCatching {
            wv.stopLoading()
            (wv.parent as? ViewGroup)?.removeView(wv)
            if (wasPrivate) {
                wv.clearCache(true)
                wv.clearHistory()
                wv.clearFormData()
            }
            wv.loadUrl("about:blank")
            wv.removeAllViews()
            wv.destroy()
        }
    }

    fun clearAllCaches() {
        webViews.values.forEach { wv ->
            runCatching { wv.clearCache(true) }
        }
    }

    fun clearAllCookies() {
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        }
    }

    fun destroyAll() {
        val ids = webViews.keys.toList()
        ids.forEach { destroyTabWebView(it) }
    }

    companion object {
        const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36"
    }
}
