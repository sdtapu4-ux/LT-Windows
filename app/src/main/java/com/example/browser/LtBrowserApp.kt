package com.example.browser

import android.view.ViewGroup
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.commonui.LtBrowserLogo
import com.example.datastore.BrowserBookmark
import com.example.datastore.BrowserDownloadRecord
import com.example.datastore.BrowserHistoryItem
import com.example.datastore.BrowserSettings
import com.example.datastore.BrowserThemeMode
import com.example.datastore.SavedBrowserTab
import com.example.ui.theme.FluentDanger
import com.example.ui.theme.FluentSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MyApplicationTheme

@Composable
fun LtBrowserApp(
    controller: LtBrowserController,
    settings: BrowserSettings,
    bookmarks: List<BrowserBookmark>,
    history: List<BrowserHistoryItem>,
    downloads: List<BrowserDownloadRecord>,
    savedTabs: List<SavedBrowserTab>,
    initialUrl: String?,
    launcherIsDark: Boolean,
) {
    LaunchedEffect(initialUrl) {
        controller.ensureInitialized(savedTabs = savedTabs, initialUrl = initialUrl)
    }

    val browserState by controller.state.collectAsStateWithLifecycle()
    val useDark = when (settings.themeMode) {
        BrowserThemeMode.FOLLOW_LAUNCHER -> launcherIsDark
        BrowserThemeMode.DARK -> true
        BrowserThemeMode.LIGHT -> false
    }

    MyApplicationTheme(darkTheme = useDark) {
        val activeTab = browserState.activeTab
        val isBookmarked = activeTab != null &&
            activeTab.url.isNotBlank() &&
            bookmarks.any { it.url == activeTab.url }
        var showMenu by remember { mutableStateOf(false) }

        Surface(
            modifier = Modifier.fillMaxSize().testTag("lt_browser_app"),
            color = MaterialTheme.colorScheme.background,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (!browserState.isFullScreen) {
                        // 1. Desktop-style Tab Strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LtBrowserLogo(sizeDp = 22.dp)
                            Spacer(Modifier.width(8.dp))
                            LazyRow(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                items(browserState.tabs, key = { it.id }) { tab ->
                                    val selected = tab.id == activeTab?.id
                                    Surface(
                                        onClick = { controller.selectTab(tab.id) },
                                        shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp),
                                        color = when {
                                            selected && tab.isPrivate -> MaterialTheme.colorScheme.secondaryContainer
                                            selected -> MaterialTheme.colorScheme.surface
                                            tab.isPrivate -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                            else -> Color.Transparent
                                        },
                                        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
                                        modifier = Modifier.widthIn(min = 112.dp, max = 188.dp).height(48.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 10.dp, end = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (tab.isPrivate) {
                                                Icon(
                                                    Icons.Rounded.VisibilityOff,
                                                    contentDescription = "Private tab",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                                Spacer(Modifier.width(4.dp))
                                            }
                                            Text(
                                                text = tab.title.ifBlank { if (tab.isPrivate) "Private" else "New Tab" },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            IconButton(
                                                onClick = { controller.closeTab(tab.id) },
                                                modifier = Modifier.testTag("lt_browser_close_tab_${tab.id}"),
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Close,
                                                    contentDescription = "Close tab",
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            IconButton(
                                onClick = { controller.openNewTab(isPrivate = false) },
                                modifier = Modifier.testTag("lt_browser_new_tab_button"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "New tab")
                            }
                        }

                        // 2. Navigation Toolbar + Omnibox
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = { controller.goBack() },
                                enabled = activeTab?.canGoBack == true || (activeTab != null && activeTab.internalPage != BrowserInternalPage.NEW_TAB),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", modifier = Modifier.size(19.dp))
                            }
                            IconButton(
                                onClick = { controller.goForward() },
                                enabled = activeTab?.canGoForward == true,
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Forward", modifier = Modifier.size(19.dp))
                            }
                            IconButton(onClick = { controller.reloadOrStop() }) {
                                Icon(
                                    imageVector = if (activeTab?.isLoading == true) Icons.Rounded.Close else Icons.Rounded.Refresh,
                                    contentDescription = if (activeTab?.isLoading == true) "Stop loading" else "Reload",
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            IconButton(onClick = { controller.goHome() }) {
                                Icon(Icons.Rounded.Home, "Home", modifier = Modifier.size(19.dp))
                            }

                            // Pill Address & Search Omnibox
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = if (activeTab?.isPrivate == true) {
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.weight(1f).height(44.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(start = 10.dp, end = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    val sslIcon = when {
                                        activeTab?.sslErrorMessage != null -> Icons.Rounded.Warning
                                        activeTab?.url?.startsWith("https://", true) == true -> Icons.Rounded.Lock
                                        else -> Icons.Rounded.Shield
                                    }
                                    val sslTint = when {
                                        activeTab?.sslErrorMessage != null -> FluentDanger
                                        activeTab?.url?.startsWith("https://", true) == true -> FluentSuccess
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    Icon(sslIcon, contentDescription = "Connection status", tint = sslTint, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    BasicTextField(
                                        value = browserState.omniboxText,
                                        onValueChange = { controller.updateOmniboxText(it) },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodySmall.copy(
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontFamily = JetBrainsMonoFontFamily,
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                        keyboardActions = KeyboardActions(onGo = {
                                            controller.navigateActiveTab(browserState.omniboxText)
                                        }),
                                        decorationBox = { innerTextField ->
                                            Box(contentAlignment = Alignment.CenterStart) {
                                                if (browserState.omniboxText.isEmpty()) {
                                                    Text(
                                                        "Search or enter URL",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                innerTextField()
                                            }
                                        },
                                        modifier = Modifier.weight(1f).testTag("lt_browser_omnibox"),
                                    )
                                    IconButton(onClick = { controller.toggleBookmarkForActiveTab() }) {
                                        Icon(
                                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                            contentDescription = if (isBookmarked) "Remove bookmark" else "Add bookmark",
                                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }

                            // Browser Overflow Menu
                            Box {
                                IconButton(
                                    onClick = { showMenu = true },
                                    modifier = Modifier.testTag("lt_browser_menu_button"),
                                ) {
                                    Icon(Icons.Rounded.MoreVert, "Browser menu")
                                }
                                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                    DropdownMenuItem(
                                        text = { Text("New Tab") },
                                        leadingIcon = { Icon(Icons.Rounded.Add, null) },
                                        onClick = { showMenu = false; controller.openNewTab(isPrivate = false) },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("New Private Tab") },
                                        leadingIcon = { Icon(Icons.Rounded.VisibilityOff, null) },
                                        onClick = { showMenu = false; controller.openNewTab(isPrivate = true) },
                                    )
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = { Text(if (activeTab?.isDesktopMode == true) "Switch to Mobile site" else "Desktop site") },
                                        leadingIcon = {
                                            Icon(
                                                if (activeTab?.isDesktopMode == true) Icons.Rounded.PhoneAndroid else Icons.Rounded.DesktopWindows,
                                                null,
                                            )
                                        },
                                        onClick = { showMenu = false; controller.toggleDesktopMode() },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Full-screen browsing") },
                                        leadingIcon = { Icon(Icons.Rounded.Fullscreen, null) },
                                        onClick = { showMenu = false; controller.toggleFullScreen() },
                                    )
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = { Text("Bookmarks") },
                                        leadingIcon = { Icon(Icons.Rounded.Bookmark, null) },
                                        onClick = { showMenu = false; controller.showInternalPage(BrowserInternalPage.BOOKMARKS) },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("History") },
                                        leadingIcon = { Icon(Icons.Rounded.History, null) },
                                        onClick = { showMenu = false; controller.showInternalPage(BrowserInternalPage.HISTORY) },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Downloads") },
                                        leadingIcon = { Icon(Icons.Rounded.Download, null) },
                                        onClick = { showMenu = false; controller.showInternalPage(BrowserInternalPage.DOWNLOADS) },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Browser Settings") },
                                        leadingIcon = { Icon(Icons.Rounded.Settings, null) },
                                        onClick = { showMenu = false; controller.showInternalPage(BrowserInternalPage.SETTINGS) },
                                    )
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = { Text("Open in external browser") },
                                        leadingIcon = { Icon(Icons.Rounded.OpenInNew, null) },
                                        onClick = {
                                            showMenu = false
                                            controller.openExternalBrowser(activeTab?.url.orEmpty())
                                        },
                                    )
                                }
                            }
                        }

                        if (activeTab?.isLoading == true) {
                            LinearProgressIndicator(
                                progress = { (activeTab.progress / 100f).coerceIn(0.05f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(2.dp),
                            )
                        } else {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        }
                    }

                    // 3. SSL Warning Banner (strictly enforces cancelled insecure certificates)
                    val sslWarning = activeTab?.sslErrorMessage
                    if (sslWarning != null && activeTab.internalPage == BrowserInternalPage.NONE) {
                        Surface(
                            color = FluentDanger.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Warning, null, tint = FluentDanger, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(sslWarning, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                TextButton(onClick = { controller.goHome() }) { Text("Go Back") }
                            }
                        }
                    }

                    // 4. Main Content Area (WebView or Internal Compose Pages)
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (activeTab?.internalPage ?: BrowserInternalPage.NEW_TAB) {
                            BrowserInternalPage.NEW_TAB -> BrowserNewTabPage(
                                isPrivate = activeTab?.isPrivate == true,
                                settings = settings,
                                bookmarks = bookmarks,
                                onSearchOrNavigate = { controller.navigateActiveTab(it) },
                                onSelectEngine = { controller.updateSettings(settings.copy(defaultSearchEngine = it)) },
                                onOpenBookmarks = { controller.showInternalPage(BrowserInternalPage.BOOKMARKS) },
                                onOpenHistory = { controller.showInternalPage(BrowserInternalPage.HISTORY) },
                            )
                            BrowserInternalPage.BOOKMARKS -> BrowserBookmarksPage(
                                bookmarks = bookmarks,
                                onBack = {
                                    if (activeTab?.url.isNullOrBlank()) controller.showInternalPage(BrowserInternalPage.NEW_TAB)
                                    else controller.showInternalPage(BrowserInternalPage.NONE)
                                },
                                onOpenUrl = { controller.navigateActiveTab(it) },
                                onDeleteBookmark = { controller.removeBookmark(it) },
                            )
                            BrowserInternalPage.HISTORY -> BrowserHistoryPage(
                                history = history,
                                onBack = {
                                    if (activeTab?.url.isNullOrBlank()) controller.showInternalPage(BrowserInternalPage.NEW_TAB)
                                    else controller.showInternalPage(BrowserInternalPage.NONE)
                                },
                                onOpenUrl = { controller.navigateActiveTab(it) },
                                onDeleteItem = { controller.deleteHistoryItem(it) },
                                onClearAll = { controller.clearHistory() },
                            )
                            BrowserInternalPage.DOWNLOADS -> BrowserDownloadsPage(
                                downloads = downloads,
                                onBack = {
                                    if (activeTab?.url.isNullOrBlank()) controller.showInternalPage(BrowserInternalPage.NEW_TAB)
                                    else controller.showInternalPage(BrowserInternalPage.NONE)
                                },
                                onOpenSystemDownloads = { controller.openSystemDownloadsApp() },
                                onRemoveRecord = { controller.removeDownloadRecord(it) },
                            )
                            BrowserInternalPage.SETTINGS -> BrowserSettingsPage(
                                settings = settings,
                                onBack = {
                                    if (activeTab?.url.isNullOrBlank()) controller.showInternalPage(BrowserInternalPage.NEW_TAB)
                                    else controller.showInternalPage(BrowserInternalPage.NONE)
                                },
                                onUpdateSettings = { controller.updateSettings(it) },
                                onClearHistory = { controller.clearHistory() },
                                onClearCache = { controller.clearCache() },
                                onClearAllData = { controller.clearAllBrowsingData() },
                            )
                            BrowserInternalPage.NONE -> {
                                val tab = activeTab!!
                                key(tab.id, tab.isEvicted) {
                                    var lastSettingsSignature by remember(tab.id) { mutableStateOf("") }
                                    val signature = "${settings.javaScriptEnabled}|${settings.cookiesEnabled}|${settings.thirdPartyCookiesEnabled}|${tab.isDesktopMode}|${tab.isPrivate}"
                                    AndroidView(
                                        factory = { _ ->
                                            val wv = controller.webViewPool.getOrCreate(tab, settings)
                                            (wv.parent as? ViewGroup)?.removeView(wv)
                                            lastSettingsSignature = signature
                                            if (wv.url.isNullOrBlank() && tab.url.isNotBlank()) {
                                                wv.loadUrl(tab.url)
                                            }
                                            wv
                                        },
                                        update = { wv ->
                                            if (lastSettingsSignature != signature) {
                                                controller.webViewPool.applyDynamicSettings(wv, tab, settings)
                                                lastSettingsSignature = signature
                                            }
                                            if (wv.url.isNullOrBlank() && tab.url.isNotBlank()) {
                                                wv.loadUrl(tab.url)
                                            }
                                        },
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                    }
                }

                // Floating Exit Full-Screen Pill
                if (browserState.isFullScreen) {
                    Surface(
                        onClick = { controller.toggleFullScreen() },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .testTag("lt_browser_exit_fullscreen"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.FullscreenExit, "Exit full screen", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Exit", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Download Confirmation & Safety Warning Dialog
        val pending = browserState.pendingDownload
        if (pending != null) {
            AlertDialog(
                onDismissRequest = { controller.dismissPendingDownload() },
                icon = {
                    Icon(
                        imageVector = if (pending.isDangerous) Icons.Rounded.Warning else Icons.Rounded.Download,
                        contentDescription = null,
                        tint = if (pending.isDangerous) FluentDanger else MaterialTheme.colorScheme.primary,
                    )
                },
                title = {
                    Text(if (pending.isDangerous) "Download Blocked" else "Download File?")
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("File: ${pending.suggestedFileName}", style = MaterialTheme.typography.bodyMedium)
                        Text("Source: ${pending.host}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (pending.contentLength > 0L) {
                            Text("Size: ${pending.contentLength / 1024L} KB", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (pending.isDangerous) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "This file type may harm your device and is restricted by LT Browser security policy.",
                                style = MaterialTheme.typography.bodySmall,
                                color = FluentDanger,
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { controller.confirmPendingDownload() },
                        colors = if (pending.isDangerous) ButtonDefaults.buttonColors(containerColor = FluentDanger) else ButtonDefaults.buttonColors(),
                    ) {
                        Text(if (pending.isDangerous) "Keep Blocked" else "Download")
                    }
                },
                dismissButton = {
                    if (!pending.isDangerous) {
                        TextButton(onClick = { controller.dismissPendingDownload() }) { Text("Cancel") }
                    }
                },
            )
        }
    }
}
