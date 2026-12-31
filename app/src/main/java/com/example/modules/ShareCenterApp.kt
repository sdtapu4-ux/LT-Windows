package com.example.modules

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.commonui.SettingsSectionCard
import com.example.datastore.BrowserBookmark
import com.example.datastore.NoteItem

@Composable
fun ShareCenterApp(
    notes: List<NoteItem>,
    bookmarks: List<BrowserBookmark>,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    var shareInput by remember { mutableStateOf("") }
    var refreshTick by remember { mutableIntStateOf(0) }

    val workspaceFiles = remember(refreshTick) {
        LtWorkspaceFiles.rootDir(context).walkTopDown().filter { it.isFile }.sortedByDescending { it.lastModified() }.take(30).toList()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("share_center_app"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SettingsSectionCard(title = "Share Text or Link") {
                OutlinedTextField(
                    value = shareInput,
                    onValueChange = { shareInput = it },
                    placeholder = { Text("Type a message, note, or URL to share...") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    enabled = shareInput.isNotBlank(),
                    onClick = { LtWorkspaceFiles.shareText(context, shareInput.trim()) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Share via Android")
                }
            }
        }

        item {
            SettingsSectionCard(title = "Quick Share") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        enabled = notes.isNotEmpty(),
                        onClick = {
                            val summary = notes.take(5).joinToString("\n\n---\n\n") { "${it.title}\n${it.content}" }
                            LtWorkspaceFiles.shareText(context, summary, "LT Notes Export")
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Description, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Notes (${notes.size})")
                    }
                    OutlinedButton(
                        enabled = bookmarks.isNotEmpty(),
                        onClick = {
                            val summary = bookmarks.joinToString("\n") { "${it.title}: ${it.url}" }
                            LtWorkspaceFiles.shareText(context, summary, "LT Browser Bookmarks")
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Bookmark, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Bookmarks (${bookmarks.size})")
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Workspace Files (${workspaceFiles.size})", style = MaterialTheme.typography.titleSmall)
                IconButton(onClick = { refreshTick++ }) { Icon(Icons.Rounded.Refresh, "Refresh files") }
            }
        }

        if (workspaceFiles.isEmpty()) {
            item {
                Text("Save files in LT Paint, LT Photos, Voice Recorder, or ZIP Manager to share them here securely via FileProvider.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(workspaceFiles, key = { it.absolutePath }) { file ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(file.name, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(LtWorkspaceFiles.formatBytes(file.length()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { LtWorkspaceFiles.shareFile(context, file, onToast) }) {
                            Icon(Icons.Rounded.Share, "Share ${file.name}", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
