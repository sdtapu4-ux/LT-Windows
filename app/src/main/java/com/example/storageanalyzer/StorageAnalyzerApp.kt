package com.example.storageanalyzer

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.modules.LtWorkspaceFiles
import com.example.ui.theme.FluentAmber
import com.example.ui.theme.FluentBlueDarkPrimary
import com.example.ui.theme.FluentCoral
import com.example.ui.theme.FluentDanger
import com.example.ui.theme.FluentPurple
import com.example.ui.theme.FluentSuccess
import com.example.ui.theme.FluentTeal
import com.example.ui.theme.LocalAcrylicColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.coroutineContext

private data class ScannedSafFile(
    val documentUri: Uri,
    val name: String,
    val sizeBytes: Long,
    val mimeType: String,
    val category: String,
)

private data class FolderScanResult(
    val files: List<ScannedSafFile>,
    val totalBytes: Long,
    val categoryTotals: Map<String, Long>,
    val largeFiles: List<ScannedSafFile>,
    val duplicateGroups: Map<String, List<ScannedSafFile>>,
)

@Composable
fun StorageAnalyzerApp(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val acrylic = LocalAcrylicColors.current
    val scope = rememberCoroutineScope()

    var statInfo by remember { mutableStateOf(readDeviceStatFs()) }
    var selectedTreeUri by remember { mutableStateOf<Uri?>(null) }
    var isScanning by remember { mutableStateOf(false) }
    var scanJob by remember { mutableStateOf<Job?>(null) }
    var scanResult by remember { mutableStateOf<FolderScanResult?>(null) }
    var statusMessage by remember { mutableStateOf("Pick any folder with zero broad permissions to analyze files.") }
    var activeTab by remember { mutableStateOf("Categories") } // Categories, Large, Duplicates
    var sortDesc by remember { mutableStateOf(true) }
    var pendingDelete by remember { mutableStateOf<ScannedSafFile?>(null) }

    fun startScan(treeUri: Uri) {
        scanJob?.cancel()
        isScanning = true
        statusMessage = "Scanning selected folder..."
        scanJob = scope.launch {
            try {
                val result = scanSafTree(context, treeUri)
                scanResult = result
                statusMessage = "Analyzed ${result.files.size} file(s) • ${LtWorkspaceFiles.formatBytes(result.totalBytes)}"
            } catch (_: CancellationException) {
                statusMessage = "Scan cancelled."
            } catch (e: Exception) {
                statusMessage = "Scan error: ${e.localizedMessage ?: "unable to read folder"}"
            } finally {
                isScanning = false
            }
        }
    }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            selectedTreeUri = uri
            startScan(uri)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = acrylic.panelBackground),
                border = BorderStroke(1.dp, acrylic.panelBorder),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.DataUsage, contentDescription = "Storage Overview", tint = FluentAmber, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Device Storage (StatFs)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { statInfo = readDeviceStatFs() }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh storage")
                        }
                    }
                    val (usedBytes, totalBytes, freeBytes) = statInfo
                    val progress = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(10.dp), color = FluentAmber)
                    Text(
                        "${LtWorkspaceFiles.formatBytes(usedBytes)} used of ${LtWorkspaceFiles.formatBytes(totalBytes)} • ${LtWorkspaceFiles.formatBytes(freeBytes)} free",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, acrylic.panelBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, contentDescription = "Privacy note", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Uses Android Storage Access Framework only. Does not scan private app directories or claim system cache cleaning.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { folderPicker.launch(null) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("storage_pick_folder_btn"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = "Select folder", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (selectedTreeUri == null) "Select Folder" else "Change Folder")
                }
                if (isScanning) {
                    OutlinedButton(
                        onClick = { scanJob?.cancel() },
                        modifier = Modifier.height(48.dp).testTag("storage_cancel_btn"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel scan", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Cancel")
                    }
                } else if (selectedTreeUri != null) {
                    OutlinedButton(
                        onClick = { selectedTreeUri?.let(::startScan) },
                        modifier = Modifier.height(48.dp).testTag("storage_rescan_btn"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Rescan", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Rescan")
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(statusMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (isScanning) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }

        val result = scanResult
        if (result != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf("Categories", "Large (>5 MB)", "Duplicates").forEach { tab ->
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            label = { Text(tab, maxLines = 1) },
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { sortDesc = !sortDesc }) {
                        Icon(Icons.Rounded.SwapVert, contentDescription = "Toggle sort order")
                    }
                }
            }

            when (activeTab) {
                "Categories" -> {
                    val entries = result.categoryTotals.entries.let {
                        if (sortDesc) it.sortedByDescending { e -> e.value } else it.sortedBy { e -> e.value }
                    }
                    items(entries, key = { it.key }) { (category, bytes) ->
                        val ratio = if (result.totalBytes > 0L) (bytes.toFloat() / result.totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = acrylic.panelBackground),
                            border = BorderStroke(1.dp, acrylic.panelBorder),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(category, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text("${LtWorkspaceFiles.formatBytes(bytes)} (${(ratio * 100).toInt()}%)", style = MaterialTheme.typography.bodySmall)
                                }
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier.fillMaxWidth().height(8.dp),
                                    color = categoryColor(category),
                                )
                            }
                        }
                    }
                }

                "Large (>5 MB)" -> {
                    val list = if (sortDesc) result.largeFiles.sortedByDescending { it.sizeBytes } else result.largeFiles.sortedBy { it.sizeBytes }
                    if (list.isEmpty()) {
                        item { Text("No files over 5 MB found in this folder.", style = MaterialTheme.typography.bodySmall) }
                    } else {
                        items(list, key = { it.documentUri.toString() }) { file ->
                            FileResultRow(file = file, onDelete = { pendingDelete = file })
                        }
                    }
                }

                "Duplicates" -> {
                    val groups = result.duplicateGroups.entries.toList()
                    if (groups.isEmpty()) {
                        item { Text("No same-name + same-size duplicate candidates found.", style = MaterialTheme.typography.bodySmall) }
                    } else {
                        groups.forEach { (key, files) ->
                            item(key = "dup_hdr_$key") {
                                Text(
                                    "${files.first().name} • ${files.size} copies (${LtWorkspaceFiles.formatBytes(files.first().sizeBytes)} each)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = FluentCoral,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            items(files, key = { "dup_${it.documentUri}" }) { file ->
                                FileResultRow(file = file, onDelete = { pendingDelete = file })
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { file ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete File?") },
            text = { Text("Permanently delete \"${file.name}\" (${LtWorkspaceFiles.formatBytes(file.sizeBytes)}) from the authorized folder?") },
            confirmButton = {
                OutlinedButton(onClick = {
                    val ok = runCatching { DocumentsContract.deleteDocument(context.contentResolver, file.documentUri) }.getOrDefault(false)
                    statusMessage = if (ok) "Deleted ${file.name}." else "Could not delete ${file.name} (read-only permission?)."
                    pendingDelete = null
                    if (ok) selectedTreeUri?.let(::startScan)
                }) { Text("Delete", color = FluentDanger) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun FileResultRow(file: ScannedSafFile, onDelete: () -> Unit) {
    val acrylic = LocalAcrylicColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = acrylic.panelBackground,
        border = BorderStroke(1.dp, acrylic.panelBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(file.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${file.category} • ${LtWorkspaceFiles.formatBytes(file.sizeBytes)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = "Delete ${file.name}", tint = FluentDanger)
            }
        }
    }
}

private fun readDeviceStatFs(): Triple<Long, Long, Long> {
    val stat = StatFs(Environment.getDataDirectory().path)
    val total = stat.totalBytes
    val free = stat.availableBytes
    return Triple((total - free).coerceAtLeast(0L), total, free)
}

private fun classifyCategory(name: String, mime: String): String {
    val lower = name.lowercase(Locale.ROOT)
    return when {
        mime.startsWith("image/") || lower.endsWithAny(".jpg", ".jpeg", ".png", ".webp", ".gif", ".bmp") -> "Images"
        mime.startsWith("video/") || lower.endsWithAny(".mp4", ".mkv", ".webm", ".avi", ".mov") -> "Video"
        mime.startsWith("audio/") || lower.endsWithAny(".mp3", ".wav", ".m4a", ".aac", ".ogg", ".flac") -> "Audio"
        lower.endsWithAny(".pdf", ".doc", ".docx", ".txt", ".md", ".csv", ".epub", ".rtf", ".html", ".json", ".xml") -> "Documents"
        lower.endsWithAny(".zip", ".rar", ".7z", ".tar", ".gz") -> "Archives"
        else -> "Other"
    }
}

private fun String.endsWithAny(vararg suffixes: String): Boolean = suffixes.any { this.endsWith(it) }

private fun categoryColor(category: String): Color = when (category) {
    "Images" -> FluentSuccess
    "Video" -> FluentPurple
    "Audio" -> FluentCoral
    "Documents" -> FluentBlueDarkPrimary
    "Archives" -> FluentAmber
    else -> FluentTeal
}

private suspend fun scanSafTree(context: Context, treeUri: Uri): FolderScanResult = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
    val queue = ArrayDeque<String>()
    queue.add(rootDocId)
    val collected = mutableListOf<ScannedSafFile>()
    val projection = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
        DocumentsContract.Document.COLUMN_SIZE,
    )

    var visitedDirs = 0
    while (queue.isNotEmpty() && visitedDirs < 150 && collected.size < 2500) {
        coroutineContext.ensureActive()
        val parentId = queue.removeFirst()
        visitedDirs++
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
        resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                coroutineContext.ensureActive()
                val docId = cursor.getString(0) ?: continue
                val name = cursor.getString(1) ?: "Unknown"
                val mime = cursor.getString(2) ?: ""
                val size = if (cursor.isNull(3)) 0L else cursor.getLong(3)
                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                    queue.add(docId)
                } else {
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    collected.add(ScannedSafFile(docUri, name, size.coerceAtLeast(0L), mime, classifyCategory(name, mime)))
                }
            }
        }
    }

    val total = collected.sumOf { it.sizeBytes }
    val catTotals = collected.groupBy { it.category }.mapValues { (_, list) -> list.sumOf { it.sizeBytes } }
    val large = collected.filter { it.sizeBytes >= 5L * 1024L * 1024L }.sortedByDescending { it.sizeBytes }
    val dupes = collected.groupBy { "${it.name.lowercase(Locale.ROOT)}|${it.sizeBytes}" }
        .filter { it.value.size > 1 && it.value.first().sizeBytes > 0L }

    FolderScanResult(
        files = collected,
        totalBytes = total,
        categoryTotals = catTotals,
        largeFiles = large,
        duplicateGroups = dupes,
    )
}
