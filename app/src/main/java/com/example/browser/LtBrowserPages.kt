package com.example.browser

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.commonui.LtBrowserLogo
import com.example.commonui.SettingsSectionCard
import com.example.datastore.BrowserBookmark
import com.example.datastore.BrowserDownloadRecord
import com.example.datastore.BrowserHistoryItem
import com.example.datastore.BrowserNewTabMode
import com.example.datastore.BrowserSearchEngine
import com.example.datastore.BrowserSettings
import com.example.datastore.BrowserThemeMode
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BrowserNewTabPage(
    isPrivate: Boolean,
    settings: BrowserSettings,
    bookmarks: List<BrowserBookmark>,
    onSearchOrNavigate: (String) -> Unit,
    onSelectEngine: (BrowserSearchEngine) -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    var query by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 20.dp)
            .testTag("lt_browser_new_tab_page"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(if (settings.newTabMode == BrowserNewTabMode.MINIMAL_SEARCH) 48.dp else 18.dp))

        if (isPrivate) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.padding(bottom = 12.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.VisibilityOff, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Private Tab • History & cookies disabled", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        LtBrowserLogo(sizeDp = 56.dp)
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (isPrivate) "LT Browser Private" else "LT Browser",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "Built by LT Tapu Sutradhar",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(18.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search ${settings.defaultSearchEngine.displayName} or enter URL") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = {
                TextButton(onClick = { if (query.isNotBlank()) onSearchOrNavigate(query) }) {
                    Text("Go")
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(26.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                if (query.isNotBlank()) onSearchOrNavigate(query)
            }),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .testTag("lt_browser_home_search_input"),
        )

        Spacer(Modifier.height(10.dp))

        // Quick Search Engine Switcher (all 4 options requested)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BrowserSearchEngine.entries.forEach { engine ->
                FilterChip(
                    selected = settings.defaultSearchEngine == engine,
                    onClick = { onSelectEngine(engine) },
                    label = { Text(engine.displayName) },
                )
            }
        }

        if (settings.newTabMode != BrowserNewTabMode.MINIMAL_SEARCH) {
            Spacer(Modifier.height(22.dp))
            Row(
                modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Speed Dial", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onOpenBookmarks) { Text("Bookmarks") }
                    TextButton(onClick = onOpenHistory) { Text("History") }
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 104.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
                modifier = Modifier.widthIn(max = 560.dp).weight(1f),
            ) {
                items(bookmarks.take(8), key = { it.id }) { bm ->
                    Surface(
                        onClick = { onSearchOrNavigate(bm.url) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = bm.title,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp),
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = bm.title,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = BrowserSecurityUtils.extractHost(bm.url),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BrowserBookmarksPage(
    bookmarks: List<BrowserBookmark>,
    onBack: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onDeleteBookmark: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().padding(14.dp).testTag("lt_browser_bookmarks_page")) {
        InternalPageHeader("Bookmarks", Icons.Rounded.Bookmark, onBack)
        if (bookmarks.isEmpty()) {
            EmptyPageMessage(Icons.Rounded.Bookmark, "No bookmarks yet. Tap the star in the address bar to save pages.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(bookmarks, key = { it.id }) { bm ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth().clickable { onOpenUrl(bm.url) },
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Bookmark, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bm.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(bm.url, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, "Delete bookmark", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BrowserHistoryPage(
    history: List<BrowserHistoryItem>,
    onBack: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onDeleteItem: (String) -> Unit,
    onClearAll: () -> Unit,
) {
    var filter by remember { mutableStateOf("") }
    val filtered = remember(history, filter) {
        val q = filter.trim().lowercase()
        history.filter { q.isEmpty() || it.title.lowercase().contains(q) || it.url.lowercase().contains(q) }
    }
    val fmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp).testTag("lt_browser_history_page")) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.weight(1f)) {
                InternalPageHeader("History", Icons.Rounded.History, onBack)
            }
            if (history.isNotEmpty()) {
                TextButton(onClick = onClearAll) {
                    Icon(Icons.Rounded.DeleteSweep, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Clear all")
                }
            }
        }
        OutlinedTextField(
            value = filter,
            onValueChange = { filter = it },
            placeholder = { Text("Search browsing history") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        )
        if (filtered.isEmpty()) {
            EmptyPageMessage(Icons.Rounded.History, "No browsing history recorded.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth().clickable { onOpenUrl(item.url) },
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${item.url} • ${fmt.format(Date(item.visitedAtMillis))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = { onDeleteItem(item.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, "Remove history item", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BrowserDownloadsPage(
    downloads: List<BrowserDownloadRecord>,
    onBack: () -> Unit,
    onOpenSystemDownloads: () -> Unit,
    onRemoveRecord: (String) -> Unit,
) {
    val fmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }
    Column(modifier = Modifier.fillMaxSize().padding(14.dp).testTag("lt_browser_downloads_page")) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.weight(1f)) {
                InternalPageHeader("Downloads", Icons.Rounded.Download, onBack)
            }
            OutlinedButton(onClick = onOpenSystemDownloads) {
                Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Files")
            }
        }
        Spacer(Modifier.height(6.dp))
        if (downloads.isEmpty()) {
            EmptyPageMessage(Icons.Rounded.Download, "No downloads yet. Approved files are managed via Android DownloadManager.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(downloads, key = { it.id }) { rec ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Download, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.fileName, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${rec.status} • ${fmt.format(Date(rec.timestampMillis))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { onRemoveRecord(rec.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, "Remove record", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BrowserSettingsPage(
    settings: BrowserSettings,
    onBack: () -> Unit,
    onUpdateSettings: (BrowserSettings) -> Unit,
    onClearHistory: () -> Unit,
    onClearCache: () -> Unit,
    onClearAllData: () -> Unit,
) {
    var homepageInput by remember(settings.customHomepageUrl) { mutableStateOf(settings.customHomepageUrl) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("lt_browser_settings_page"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { InternalPageHeader("LT Browser Settings", Icons.Rounded.Shield, onBack) }

        item {
            SettingsSectionCard(title = "Default Search Engine") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BrowserSearchEngine.entries.forEach { engine ->
                        FilterChip(
                            selected = settings.defaultSearchEngine == engine,
                            onClick = { onUpdateSettings(settings.copy(defaultSearchEngine = engine)) },
                            label = { Text(engine.displayName) },
                        )
                    }
                }
            }
        }

        item {
            SettingsSectionCard(title = "New Tab & Homepage Mode") {
                BrowserNewTabMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onUpdateSettings(settings.copy(newTabMode = mode)) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilterChip(
                            selected = settings.newTabMode == mode,
                            onClick = { onUpdateSettings(settings.copy(newTabMode = mode)) },
                            label = { Text(mode.label) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = homepageInput,
                        onValueChange = { homepageInput = it },
                        label = { Text("Custom Homepage URL") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(onClick = {
                        val safe = BrowserSecurityUtils.resolveInputToUrl(homepageInput, settings.defaultSearchEngine)
                        homepageInput = safe
                        onUpdateSettings(settings.copy(customHomepageUrl = safe))
                    }) {
                        Text("Save")
                    }
                }
            }
        }

        item {
            SettingsSectionCard(title = "Low-RAM Tab Memory Cap") {
                Text(
                    "Maximum active WebViews kept loaded in RAM (recommended: 3 for 3 GB RAM devices).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 4).forEach { cap ->
                        FilterChip(
                            selected = settings.maxActiveWebViews == cap,
                            onClick = { onUpdateSettings(settings.copy(maxActiveWebViews = cap)) },
                            label = { Text("$cap active tabs") },
                        )
                    }
                }
            }
        }

        item {
            SettingsSectionCard(title = "Appearance Theme") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BrowserThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onUpdateSettings(settings.copy(themeMode = mode)) },
                            label = { Text(mode.label) },
                        )
                    }
                }
            }
        }

        item {
            SettingsSectionCard(title = "Privacy, Engine & Downloads") {
                BrowserSwitchRow("Enable JavaScript", "Required for most modern websites", settings.javaScriptEnabled) {
                    onUpdateSettings(settings.copy(javaScriptEnabled = it))
                }
                BrowserSwitchRow("Enable cookies", "Allow websites to remember sign-in state (off in Private Tabs)", settings.cookiesEnabled) {
                    onUpdateSettings(settings.copy(cookiesEnabled = it))
                }
                BrowserSwitchRow("Third-party cookies", "Keep off for stronger cross-site privacy", settings.thirdPartyCookiesEnabled) {
                    onUpdateSettings(settings.copy(thirdPartyCookiesEnabled = it))
                }
                BrowserSwitchRow("Confirm file downloads", "Ask before sending files to DownloadManager", settings.confirmDownloads) {
                    onUpdateSettings(settings.copy(confirmDownloads = it))
                }
                BrowserSwitchRow("Default to Desktop site", "Request desktop layouts on new tabs", settings.desktopModeDefault) {
                    onUpdateSettings(settings.copy(desktopModeDefault = it))
                }
                BrowserSwitchRow("Restore tabs on startup", "Reload saved non-private tabs safely", settings.restoreTabsOnStartup) {
                    onUpdateSettings(settings.copy(restoreTabsOnStartup = it))
                }
            }
        }

        item {
            SettingsSectionCard(title = "Clear Browsing Data") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onClearHistory, modifier = Modifier.weight(1f)) {
                        Text("Clear History")
                    }
                    OutlinedButton(onClick = onClearCache, modifier = Modifier.weight(1f)) {
                        Text("Clear Cache")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = onClearAllData, modifier = Modifier.fillMaxWidth()) {
                    Text("Clear All Browsing Data & Cookies")
                }
            }
        }

        item {
            SettingsSectionCard(title = "Security Summary") {
                Text(
                    "• SSL/TLS certificate errors are always blocked (never bypassed).\n" +
                        "• File/content URI access and native JS bridges are disabled.\n" +
                        "• Dangerous executable downloads (.apk, .exe, .sh, etc.) are blocked.\n" +
                        "• Remote WebView debugging is disabled in release builds.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun InternalPageHeader(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back to page")
        }
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun EmptyPageMessage(icon: androidx.compose.ui.graphics.vector.ImageVector, message: String) {
    Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(40.dp))
            Spacer(Modifier.height(10.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun BrowserSwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
