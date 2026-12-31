package com.example.browser

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import com.example.datastore.BrowserBookmark
import com.example.datastore.BrowserDownloadRecord
import com.example.datastore.BrowserHistoryItem
import com.example.datastore.BrowserNewTabMode
import com.example.datastore.BrowserSettings
import com.example.datastore.LauncherPreferencesRepository
import com.example.datastore.SavedBrowserTab
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class LtBrowserUiState(
    val tabs: List<BrowserTabState> = emptyList(),
    val activeTabId: String = "",
    val omniboxText: String = "",
    val isFullScreen: Boolean = false,
    val pendingDownload: PendingDownload? = null,
    val hasRestoredInitialTabs: Boolean = false,
) {
    val activeTab: BrowserTabState?
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull()
}

class LtBrowserController(
    private val context: Context,
    private val prefsRepository: LauncherPreferencesRepository,
    private val scope: CoroutineScope,
    private val currentSettingsProvider: () -> BrowserSettings,
    private val currentBookmarksProvider: () -> List<BrowserBookmark>,
    private val currentHistoryProvider: () -> List<BrowserHistoryItem>,
    private val currentDownloadsProvider: () -> List<BrowserDownloadRecord>,
    private val onToast: (String) -> Unit,
) {
    private val _state = MutableStateFlow(LtBrowserUiState())
    val state: StateFlow<LtBrowserUiState> = _state.asStateFlow()

    val webViewPool = LtBrowserWebViewPool(
        context = context,
        onPageStarted = { tabId, url ->
            updateTab(tabId) {
                it.copy(
                    url = url,
                    isLoading = true,
                    progress = 15,
                    internalPage = BrowserInternalPage.NONE,
                    sslErrorMessage = null,
                    isSslSecure = url.startsWith("https://", ignoreCase = true),
                    isEvicted = false,
                )
            }
            if (_state.value.activeTabId == tabId) {
                _state.update { it.copy(omniboxText = url) }
            }
        },
        onPageFinished = { tabId, url, title, canBack, canForward, isSslSecure ->
            var isPrivateTab = false
            updateTab(tabId) {
                isPrivateTab = it.isPrivate
                it.copy(
                    url = url,
                    title = title.ifBlank { "Untitled" },
                    isLoading = false,
                    progress = 100,
                    canGoBack = canBack,
                    canGoForward = canForward,
                    isSslSecure = isSslSecure,
                    isEvicted = false,
                )
            }
            if (!isPrivateTab && url.startsWith("http")) {
                recordHistory(title, url)
                persistNormalTabs()
            }
        },
        onProgressChanged = { tabId, progress ->
            updateTab(tabId) { it.copy(progress = progress, isLoading = progress in 1..99) }
        },
        onTitleReceived = { tabId, title ->
            updateTab(tabId) { it.copy(title = title) }
        },
        onSslError = { tabId, message ->
            updateTab(tabId) {
                it.copy(
                    isLoading = false,
                    isSslSecure = false,
                    sslErrorMessage = message,
                )
            }
            onToast("Connection blocked due to invalid SSL certificate")
        },
        onDownloadRequested = { pending ->
            if (pending.isDangerous) {
                _state.update { it.copy(pendingDownload = pending) }
            } else if (currentSettingsProvider().confirmDownloads) {
                _state.update { it.copy(pendingDownload = pending) }
            } else {
                startDownload(pending)
            }
        },
        onOpenNewTabUrl = { url, isPrivate ->
            openNewTab(initialUrl = url, isPrivate = isPrivate)
        },
        onTabEvicted = { tabId ->
            updateTab(tabId) { it.copy(isEvicted = true, isLoading = false) }
        },
        onBlockedScheme = { scheme ->
            onToast("Blocked unsafe or unsupported link ($scheme:)")
        },
    )

    fun ensureInitialized(savedTabs: List<SavedBrowserTab>, initialUrl: String? = null) {
        if (_state.value.hasRestoredInitialTabs) {
            if (!initialUrl.isNullOrBlank()) {
                openUrlFromLauncher(initialUrl)
            }
            return
        }
        val settings = currentSettingsProvider()
        val restored = if (settings.restoreTabsOnStartup && savedTabs.isNotEmpty()) {
            savedTabs.map { st ->
                BrowserTabState(
                    title = st.title.ifBlank { "New Tab" },
                    url = st.url,
                    isDesktopMode = st.isDesktopMode,
                    internalPage = if (st.url.isBlank()) BrowserInternalPage.NEW_TAB else BrowserInternalPage.NONE,
                    isEvicted = st.url.isNotBlank(),
                )
            }
        } else {
            emptyList()
        }

        val tabs = if (restored.isNotEmpty()) {
            restored
        } else {
            listOf(createNewTabObject(isPrivate = false, initialUrl = null))
        }

        val activeId = tabs.first().id
        _state.update {
            it.copy(
                tabs = tabs,
                activeTabId = activeId,
                omniboxText = tabs.first().url,
                hasRestoredInitialTabs = true,
            )
        }
        if (!initialUrl.isNullOrBlank()) {
            openUrlFromLauncher(initialUrl)
        }
    }

    private fun createNewTabObject(isPrivate: Boolean, initialUrl: String?): BrowserTabState {
        val settings = currentSettingsProvider()
        val targetUrl = when {
            !initialUrl.isNullOrBlank() -> BrowserSecurityUtils.resolveInputToUrl(initialUrl, settings.defaultSearchEngine)
            !isPrivate && settings.newTabMode == BrowserNewTabMode.CUSTOM_URL && settings.customHomepageUrl.isNotBlank() -> {
                BrowserSecurityUtils.resolveInputToUrl(settings.customHomepageUrl, settings.defaultSearchEngine)
            }
            else -> ""
        }
        return BrowserTabState(
            title = if (isPrivate) "Private Tab" else "New Tab",
            url = targetUrl,
            isPrivate = isPrivate,
            isDesktopMode = settings.desktopModeDefault,
            internalPage = if (targetUrl.isBlank()) BrowserInternalPage.NEW_TAB else BrowserInternalPage.NONE,
        )
    }

    fun openNewTab(initialUrl: String? = null, isPrivate: Boolean = false) {
        val newTab = createNewTabObject(isPrivate = isPrivate, initialUrl = initialUrl)
        _state.update { state ->
            state.copy(
                tabs = state.tabs + newTab,
                activeTabId = newTab.id,
                omniboxText = newTab.url,
                isFullScreen = false,
            )
        }
        if (!isPrivate) persistNormalTabs()
    }

    fun openUrlFromLauncher(url: String) {
        val resolved = BrowserSecurityUtils.resolveInputToUrl(url, currentSettingsProvider().defaultSearchEngine)
        if (_state.value.tabs.isEmpty()) {
            openNewTab(initialUrl = resolved, isPrivate = false)
            return
        }
        val active = _state.value.activeTab
        if (active != null && active.internalPage == BrowserInternalPage.NEW_TAB && active.url.isBlank()) {
            navigateActiveTab(resolved)
        } else {
            openNewTab(initialUrl = resolved, isPrivate = false)
        }
    }

    fun selectTab(tabId: String) {
        val tab = _state.value.tabs.firstOrNull { it.id == tabId } ?: return
        updateTab(tabId) { it.copy(lastActiveAt = System.currentTimeMillis()) }
        _state.update {
            it.copy(
                activeTabId = tabId,
                omniboxText = if (tab.internalPage == BrowserInternalPage.NONE) tab.url else "",
            )
        }
    }

    fun closeTab(tabId: String) {
        webViewPool.destroyTabWebView(tabId)
        _state.update { state ->
            val remaining = state.tabs.filterNot { it.id == tabId }
            if (remaining.isEmpty()) {
                val fresh = createNewTabObject(isPrivate = false, initialUrl = null)
                state.copy(
                    tabs = listOf(fresh),
                    activeTabId = fresh.id,
                    omniboxText = fresh.url,
                )
            } else {
                val newActive = if (state.activeTabId == tabId) remaining.last() else remaining.first { it.id == state.activeTabId }
                state.copy(
                    tabs = remaining,
                    activeTabId = newActive.id,
                    omniboxText = if (newActive.internalPage == BrowserInternalPage.NONE) newActive.url else "",
                )
            }
        }
        persistNormalTabs()
    }

    fun updateOmniboxText(text: String) {
        _state.update { it.copy(omniboxText = text) }
    }

    fun navigateActiveTab(rawInput: String) {
        val active = _state.value.activeTab ?: return
        val resolved = BrowserSecurityUtils.resolveInputToUrl(rawInput, currentSettingsProvider().defaultSearchEngine)
        updateTab(active.id) {
            it.copy(
                url = resolved,
                title = BrowserSecurityUtils.extractHost(resolved),
                internalPage = BrowserInternalPage.NONE,
                isLoading = true,
                sslErrorMessage = null,
                isEvicted = false,
            )
        }
        _state.update { it.copy(omniboxText = resolved) }
        webViewPool.getIfAlive(active.id)?.loadUrl(resolved)
        if (!active.isPrivate) persistNormalTabs()
    }

    fun showInternalPage(page: BrowserInternalPage) {
        val active = _state.value.activeTab ?: return
        updateTab(active.id) { it.copy(internalPage = page) }
        if (page == BrowserInternalPage.NEW_TAB) {
            _state.update { it.copy(omniboxText = "") }
        }
    }

    fun goHome() {
        val settings = currentSettingsProvider()
        if (settings.newTabMode == BrowserNewTabMode.CUSTOM_URL && settings.customHomepageUrl.isNotBlank()) {
            navigateActiveTab(settings.customHomepageUrl)
        } else {
            showInternalPage(BrowserInternalPage.NEW_TAB)
        }
    }

    fun goBack() {
        val active = _state.value.activeTab ?: return
        if (active.internalPage != BrowserInternalPage.NONE && active.url.isNotBlank() && active.internalPage != BrowserInternalPage.NEW_TAB) {
            updateTab(active.id) { it.copy(internalPage = BrowserInternalPage.NONE) }
            return
        }
        val wv = webViewPool.getIfAlive(active.id)
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else if (active.internalPage == BrowserInternalPage.NONE) {
            showInternalPage(BrowserInternalPage.NEW_TAB)
        }
    }

    fun goForward() {
        val active = _state.value.activeTab ?: return
        val wv = webViewPool.getIfAlive(active.id)
        if (wv != null && wv.canGoForward()) {
            updateTab(active.id) { it.copy(internalPage = BrowserInternalPage.NONE) }
            wv.goForward()
        }
    }

    fun reloadOrStop() {
        val active = _state.value.activeTab ?: return
        val wv = webViewPool.getIfAlive(active.id) ?: return
        if (active.isLoading) wv.stopLoading() else wv.reload()
    }

    fun toggleDesktopMode() {
        val active = _state.value.activeTab ?: return
        val next = !active.isDesktopMode
        updateTab(active.id) { it.copy(isDesktopMode = next) }
        val wv = webViewPool.getIfAlive(active.id)
        if (wv != null) {
            webViewPool.applyDynamicSettings(wv, active.copy(isDesktopMode = next), currentSettingsProvider())
            if (active.url.isNotBlank()) wv.reload()
        }
        onToast(if (next) "Desktop site enabled" else "Mobile site enabled")
        if (!active.isPrivate) persistNormalTabs()
    }

    fun toggleFullScreen() {
        _state.update { it.copy(isFullScreen = !it.isFullScreen) }
    }

    fun toggleBookmarkForActiveTab() {
        val active = _state.value.activeTab ?: return
        if (active.url.isBlank() || active.internalPage != BrowserInternalPage.NONE) {
            onToast("Open a website to bookmark it")
            return
        }
        scope.launch {
            val current = currentBookmarksProvider()
            val existing = current.firstOrNull { it.url == active.url }
            if (existing != null) {
                prefsRepository.setBrowserBookmarks(current.filterNot { it.id == existing.id })
                onToast("Bookmark removed")
            } else {
                val bm = BrowserBookmark(
                    id = UUID.randomUUID().toString(),
                    title = active.title.ifBlank { BrowserSecurityUtils.extractHost(active.url) },
                    url = active.url,
                    createdAtMillis = System.currentTimeMillis(),
                )
                prefsRepository.setBrowserBookmarks(listOf(bm) + current)
                onToast("Bookmarked ${bm.title}")
            }
        }
    }

    fun removeBookmark(id: String) {
        scope.launch {
            prefsRepository.setBrowserBookmarks(currentBookmarksProvider().filterNot { it.id == id })
        }
    }

    fun recordHistory(title: String, url: String) {
        scope.launch {
            val current = currentHistoryProvider()
            val entry = BrowserHistoryItem(
                id = UUID.randomUUID().toString(),
                title = title.ifBlank { BrowserSecurityUtils.extractHost(url) },
                url = url,
                visitedAtMillis = System.currentTimeMillis(),
            )
            prefsRepository.setBrowserHistory(listOf(entry) + current.filterNot { it.url == url })
        }
    }

    fun deleteHistoryItem(id: String) {
        scope.launch {
            prefsRepository.setBrowserHistory(currentHistoryProvider().filterNot { it.id == id })
        }
    }

    fun clearHistory() {
        scope.launch {
            prefsRepository.setBrowserHistory(emptyList())
            onToast("Browsing history cleared")
        }
    }

    fun clearCache() {
        webViewPool.clearAllCaches()
        onToast("Web cache cleared")
    }

    fun clearAllBrowsingData() {
        webViewPool.clearAllCaches()
        webViewPool.clearAllCookies()
        scope.launch {
            prefsRepository.setBrowserHistory(emptyList())
            prefsRepository.setSavedBrowserTabs(emptyList())
            onToast("History, cache, and cookies cleared")
        }
    }

    fun dismissPendingDownload() {
        _state.update { it.copy(pendingDownload = null) }
    }

    fun confirmPendingDownload() {
        val pending = _state.value.pendingDownload ?: return
        _state.update { it.copy(pendingDownload = null) }
        if (pending.isDangerous) {
            onToast("Blocked dangerous executable file download for your safety")
            return
        }
        startDownload(pending)
    }

    private fun startDownload(pending: PendingDownload) {
        val ok = runCatching {
            val request = DownloadManager.Request(Uri.parse(pending.url)).apply {
                setMimeType(pending.mimeType.ifBlank { null })
                addRequestHeader("User-Agent", pending.userAgent)
                setTitle(pending.suggestedFileName)
                setDescription("Downloading via LT Browser")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, pending.suggestedFileName)
            }
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val id = dm.enqueue(request)
            scope.launch {
                val rec = BrowserDownloadRecord(
                    id = UUID.randomUUID().toString(),
                    downloadManagerId = id,
                    fileName = pending.suggestedFileName,
                    url = pending.url,
                    mimeType = pending.mimeType,
                    sizeBytes = pending.contentLength,
                    timestampMillis = System.currentTimeMillis(),
                    status = "Queued in DownloadManager",
                )
                prefsRepository.setBrowserDownloads(listOf(rec) + currentDownloadsProvider())
            }
            true
        }.getOrDefault(false)

        onToast(if (ok) "Downloading ${pending.suggestedFileName}" else "Could not start download")
    }

    fun removeDownloadRecord(id: String) {
        scope.launch {
            prefsRepository.setBrowserDownloads(currentDownloadsProvider().filterNot { it.id == id })
        }
    }

    fun openExternalBrowser(url: String) {
        val target = url.ifBlank { currentSettingsProvider().defaultSearchEngine.homeUrl }
        if (!BrowserSecurityUtils.isSafeWebUrl(target)) {
            onToast("Cannot open unsafe URL externally")
            return
        }
        val ok = runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(target)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!ok) onToast("No external browser found")
    }

    fun openSystemDownloadsApp() {
        runCatching {
            context.startActivity(
                Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }.onFailure {
            onToast("Downloads app not available")
        }
    }

    fun updateSettings(settings: BrowserSettings) {
        webViewPool.trimToLimit(settings.maxActiveWebViews)
        _state.value.tabs.forEach { tab ->
            webViewPool.getIfAlive(tab.id)?.let { wv ->
                webViewPool.applyDynamicSettings(wv, tab, settings)
            }
        }
        scope.launch {
            prefsRepository.setBrowserSettings(settings)
        }
    }

    private fun persistNormalTabs() {
        val normalTabs = _state.value.tabs
            .filter { !it.isPrivate && it.url.isNotBlank() }
            .take(8)
            .map { SavedBrowserTab(it.title, it.url, it.isDesktopMode) }
        scope.launch {
            prefsRepository.setSavedBrowserTabs(normalTabs)
        }
    }

    private fun updateTab(tabId: String, transform: (BrowserTabState) -> BrowserTabState) {
        _state.update { state ->
            state.copy(
                tabs = state.tabs.map { if (it.id == tabId) transform(it) else it }
            )
        }
    }

    fun cleanup() {
        webViewPool.destroyAll()
    }
}
