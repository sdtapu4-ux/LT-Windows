package com.example.smartsearch

import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.database.ActivityLogEntity
import com.example.database.StickyNoteEntity
import com.example.datastore.LauncherSettings
import com.example.launcher.InstalledAppInfo
import com.example.windowmanager.WindowType

private data class SearchResultItem(
    val id: String,
    val category: String,
    val title: String,
    val subtitle: String,
    val onOpen: () -> Unit,
)

@Composable
fun SmartSearchApp(
    settings: LauncherSettings,
    installedApps: List<InstalledAppInfo>,
    stickyNotes: List<StickyNoteEntity>,
    activityLogs: List<ActivityLogEntity>,
    onSaveRecentSearch: (String) -> Unit,
    onSetIndexedFolderUri: (String?) -> Unit,
    onLaunchKey: (String) -> Unit,
    onOpenWindow: (WindowType, String?) -> Unit,
    onOpenUrlInBrowser: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var indexedDocs by remember { mutableStateOf<List<Pair<String, Uri>>>(emptyList()) }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            onSetIndexedFolderUri(uri.toString())
            onToast("SAF folder indexed for Smart Search")
        }
    }

    LaunchedEffect(settings.indexedFolderUri) {
        val raw = settings.indexedFolderUri ?: run { indexedDocs = emptyList(); return@LaunchedEffect }
        indexedDocs = runCatching {
            val tree = Uri.parse(raw)
            val docId = DocumentsContract.getTreeDocumentId(tree)
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, docId)
            val out = mutableListOf<Pair<String, Uri>>()
            context.contentResolver.query(
                children,
                arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { c ->
                while (c.moveToNext() && out.size < 120) {
                    val id = c.getString(0)
                    val name = c.getString(1) ?: continue
                    out.add(name to DocumentsContract.buildDocumentUriUsingTree(tree, id))
                }
            }
            out
        }.getOrDefault(emptyList())
    }

    val categories = listOf("All", "Apps", "Shortcuts", "Notes", "Bookmarks", "Settings", "Docs", "Activity")
    val settingsItems = listOf("System", "Personalization", "Display", "Taskbar", "Start Menu", "Apps", "Default Launcher", "Accessibility", "About")

    val results = remember(query, selectedCategory, installedApps, settings, stickyNotes, activityLogs, indexedDocs) {
        val q = query.trim().lowercase()
        val list = mutableListOf<SearchResultItem>()
        if (selectedCategory == "All" || selectedCategory == "Apps") {
            WindowType.entries.forEach { wt ->
                if (q.isEmpty() || wt.title.lowercase().contains(q) || wt.summary.lowercase().contains(q)) {
                    list.add(SearchResultItem("wt_${wt.name}", "Apps", wt.title, wt.summary.ifBlank { "Built-in LT app" }) {
                        if (q.isNotEmpty()) onSaveRecentSearch(query.trim())
                        onOpenWindow(wt, null)
                    })
                }
            }
            installedApps.forEach { app ->
                if (q.isNotEmpty() && (app.label.lowercase().contains(q) || app.packageName.lowercase().contains(q))) {
                    list.add(SearchResultItem("app_${app.packageName}", "Apps", app.label, "Installed Android app") {
                        onSaveRecentSearch(query.trim())
                        onLaunchKey(app.packageName)
                    })
                }
            }
        }
        if (selectedCategory == "All" || selectedCategory == "Shortcuts") {
            settings.desktopShortcuts.forEach { sc ->
                if (q.isEmpty() || sc.label.lowercase().contains(q)) {
                    list.add(SearchResultItem("sc_${sc.id}", "Shortcuts", sc.label, "Desktop shortcut") {
                        if (q.isNotEmpty()) onSaveRecentSearch(query.trim())
                        when (sc.kind) {
                            com.example.datastore.ShortcutKind.BUILT_IN -> runCatching { WindowType.valueOf(sc.target) }.getOrNull()?.let { onOpenWindow(it, null) }
                            com.example.datastore.ShortcutKind.ANDROID_APP -> onLaunchKey(sc.target)
                            com.example.datastore.ShortcutKind.FOLDER -> onOpenWindow(WindowType.FILE_EXPLORER, null)
                        }
                    })
                }
            }
        }
        if (selectedCategory == "All" || selectedCategory == "Notes") {
            settings.notes.forEach { n ->
                if (q.isEmpty() || n.title.lowercase().contains(q) || n.content.lowercase().contains(q)) {
                    list.add(SearchResultItem("note_${n.id}", "Notes", n.title, n.content.take(60)) {
                        if (q.isNotEmpty()) onSaveRecentSearch(query.trim())
                        onOpenWindow(WindowType.NOTEPAD, null)
                    })
                }
            }
            stickyNotes.forEach { sn ->
                if (q.isEmpty() || sn.title.lowercase().contains(q) || sn.content.lowercase().contains(q)) {
                    list.add(SearchResultItem("sn_${sn.id}", "Notes", sn.title.ifBlank { "Sticky Note" }, sn.content.take(60)) {
                        if (q.isNotEmpty()) onSaveRecentSearch(query.trim())
                        onOpenWindow(WindowType.STICKY_NOTES, null)
                    })
                }
            }
        }
        if (selectedCategory == "All" || selectedCategory == "Bookmarks") {
            settings.browserBookmarks.forEach { bm ->
                if (q.isEmpty() || bm.title.lowercase().contains(q) || bm.url.lowercase().contains(q)) {
                    list.add(SearchResultItem("bm_${bm.id}", "Bookmarks", bm.title, bm.url) {
                        if (q.isNotEmpty()) onSaveRecentSearch(query.trim())
                        onOpenUrlInBrowser(bm.url)
                    })
                }
            }
        }
        if (selectedCategory == "All" || selectedCategory == "Settings") {
            settingsItems.forEach { cat ->
                if (q.isNotEmpty() && cat.lowercase().contains(q)) {
                    list.add(SearchResultItem("set_$cat", "Settings", "$cat Settings", "Launcher Settings") {
                        onSaveRecentSearch(query.trim())
                        onOpenWindow(WindowType.SETTINGS, cat)
                    })
                }
            }
        }
        if (selectedCategory == "All" || selectedCategory == "Docs") {
            indexedDocs.forEach { (name, uri) ->
                if (q.isEmpty() || name.lowercase().contains(q)) {
                    list.add(SearchResultItem("doc_$uri", "Docs", name, "Authorized SAF document") {
                        if (q.isNotEmpty()) onSaveRecentSearch(query.trim())
                        onToast("Indexed document: $name")
                        onOpenWindow(WindowType.FILE_EXPLORER, null)
                    })
                }
            }
        }
        if (selectedCategory == "All" || selectedCategory == "Activity") {
            activityLogs.take(40).forEach { log ->
                if (q.isNotEmpty() && (log.title.lowercase().contains(q) || log.detail.lowercase().contains(q))) {
                    list.add(SearchResultItem("act_${log.id}", "Activity", log.title, log.category) {
                        onOpenWindow(WindowType.ACTIVITY_CENTER, null)
                    })
                }
            }
        }
        list.take(60)
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp).testTag("smart_search_app")) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search apps, notes, files, bookmarks...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, "Clear") }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(onClick = { folderPicker.launch(null) }) {
                Icon(Icons.Rounded.FolderOpen, "Index SAF folder", modifier = Modifier.size(18.dp))
            }
        }

        if (settings.recentSearches.isNotEmpty() && query.isEmpty()) {
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                settings.recentSearches.take(6).forEach { recent ->
                    SuggestionChip(onClick = { query = recent }, label = { Text(recent) })
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            categories.forEach { cat ->
                FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat) })
            }
        }

        Spacer(Modifier.height(8.dp))
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(results, key = { it.id }) { item ->
                val icon = when (item.category) {
                    "Apps" -> Icons.Rounded.Apps
                    "Notes", "Docs" -> Icons.Rounded.Description
                    "Bookmarks" -> Icons.Rounded.Bookmark
                    "Settings" -> Icons.Rounded.Settings
                    "Activity" -> Icons.Rounded.History
                    else -> Icons.Rounded.Search
                }
                Surface(
                    onClick = item.onOpen,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(highlightedText(item.title, query), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${item.category} • ${item.subtitle}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun highlightedText(text: String, query: String) = buildAnnotatedString {
    append(text)
    val q = query.trim()
    if (q.isNotEmpty()) {
        val idx = text.lowercase().indexOf(q.lowercase())
        if (idx >= 0) {
            addStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold), idx, idx + q.length)
        }
    }
}
