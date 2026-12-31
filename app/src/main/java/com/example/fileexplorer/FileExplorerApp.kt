package com.example.fileexplorer

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.FluentFolderBody
import com.example.ui.theme.LocalAcrylicColors
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class FileEntry(
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long,
    val localFile: File? = null,
    val safUri: Uri? = null,
    val mimeType: String = "",
)

private data class ClipboardFile(
    val file: File,
    val isCut: Boolean,
)

@Composable
fun FileExplorerApp(
    onOpenImageFile: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val acrylic = LocalAcrylicColors.current
    val rootWorkspace = remember(context) {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        File(base, "LT_Desktop_Files").apply {
            if (!exists()) {
                mkdirs()
                File(this, "Documents").mkdirs()
                File(this, "Downloads").mkdirs()
                File(this, "Pictures").mkdirs()
                File(this, "Documents/README.txt").writeText(
                    "Welcome to LT Windows 11 Launcher File Explorer.\n\n" +
                        "This workspace uses zero broad storage permissions.\n" +
                        "Tap 'Open Folder' in the toolbar to browse any device folder via Android Storage Access Framework (SAF)."
                )
            }
        }
    }

    var currentDir by remember { mutableStateOf(rootWorkspace) }
    var safTreeUri by remember { mutableStateOf<Uri?>(null) }
    var safCurrentDocId by remember { mutableStateOf<String?>(null) }
    var safStack by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

    var entries by remember { mutableStateOf<List<FileEntry>>(emptyList()) }
    var isGridView by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var refreshTick by remember { mutableStateOf(0) }
    var clipboard by remember { mutableStateOf<ClipboardFile?>(null) }

    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<FileEntry?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<FileEntry?>(null) }
    var detailsTarget by remember { mutableStateOf<FileEntry?>(null) }

    val safPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            val docId = DocumentsContract.getTreeDocumentId(uri)
            safTreeUri = uri
            safCurrentDocId = docId
            safStack = listOf(docId to "Selected Storage")
            refreshTick++
        }
    }

    LaunchedEffect(currentDir, safTreeUri, safCurrentDocId, refreshTick) {
        val tree = safTreeUri
        val docId = safCurrentDocId
        entries = if (tree != null && docId != null) {
            loadSafEntries(context, tree, docId)
        } else {
            loadLocalEntries(currentDir)
        }
    }

    val filtered = remember(entries, searchQuery) {
        val q = searchQuery.trim().lowercase()
        entries.filter { q.isEmpty() || it.name.lowercase().contains(q) }
            .sortedWith(compareByDescending<FileEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
    }

    Column(modifier = Modifier.fillMaxSize().testTag("file_explorer_app")) {
        // Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            IconButton(
                onClick = {
                    if (safTreeUri != null) {
                        if (safStack.size > 1) {
                            val next = safStack.dropLast(1)
                            safStack = next
                            safCurrentDocId = next.last().first
                        } else {
                            safTreeUri = null
                            safCurrentDocId = null
                            safStack = emptyList()
                        }
                    } else if (currentDir != rootWorkspace && currentDir.parentFile != null) {
                        currentDir = currentDir.parentFile!!
                    }
                },
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
            }
            IconButton(onClick = {
                safTreeUri = null
                safCurrentDocId = null
                safStack = emptyList()
                currentDir = rootWorkspace
            }) {
                Icon(Icons.Rounded.Home, "Workspace home")
            }
            IconButton(onClick = { safPicker.launch(null) }) {
                Icon(Icons.Rounded.FolderOpen, "Open Android folder via SAF")
            }
            if (safTreeUri == null) {
                IconButton(onClick = {
                    newFolderName = ""
                    showNewFolderDialog = true
                }) {
                    Icon(Icons.Rounded.CreateNewFolder, "New folder")
                }
                if (clipboard != null) {
                    IconButton(onClick = {
                        val clip = clipboard ?: return@IconButton
                        val dest = uniqueFile(File(currentDir, clip.file.name))
                        val ok = runCatching {
                            if (clip.isCut) {
                                clip.file.renameTo(dest) || (clip.file.copyRecursively(dest, true) && clip.file.deleteRecursively())
                            } else {
                                clip.file.copyRecursively(dest, true)
                            }
                        }.getOrDefault(false)
                        if (ok) {
                            onToast(if (clip.isCut) "Moved ${clip.file.name}" else "Copied ${clip.file.name}")
                            if (clip.isCut) clipboard = null
                            refreshTick++
                        } else {
                            onToast("Paste failed")
                        }
                    }) {
                        Icon(Icons.Rounded.ContentPaste, "Paste", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { isGridView = !isGridView }) {
                Icon(
                    if (isGridView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                    "Toggle grid/list view",
                )
            }
        }

        // Breadcrumb & Search
        val breadcrumb = if (safTreeUri != null) {
            safStack.joinToString(" › ") { it.second }
        } else {
            val rel = currentDir.relativeToOrSelf(rootWorkspace).path
            if (rel.isBlank() || rel == ".") "Launcher Files" else "Launcher Files › ${rel.replace('/', '›')}"
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = breadcrumb,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${filtered.size} items",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search current folder") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.FolderOpen, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(38.dp))
                    Spacer(Modifier.height(6.dp))
                    Text("This folder is empty", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (safTreeUri == null) {
                        TextButton(onClick = { safPicker.launch(null) }) {
                            Text("Browse device storage via SAF")
                        }
                    }
                }
            }
        } else if (isGridView) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 104.dp),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(filtered, key = { it.name + it.isDirectory }) { entry ->
                    FileGridCard(
                        entry = entry,
                        onOpen = {
                            handleOpenEntry(
                                entry = entry,
                                safTreeUri = safTreeUri,
                                onEnterLocalDir = { currentDir = it },
                                onEnterSafDir = { id, name ->
                                    safStack = safStack + (id to name)
                                    safCurrentDocId = id
                                },
                                onOpenImageFile = onOpenImageFile,
                                onToast = onToast,
                            )
                        },
                        onActionCopy = { entry.localFile?.let { clipboard = ClipboardFile(it, false); onToast("Copied ${it.name}") } },
                        onActionCut = { entry.localFile?.let { clipboard = ClipboardFile(it, true); onToast("Ready to move ${it.name}") } },
                        onActionRename = { renameTarget = entry; renameText = entry.name },
                        onActionDelete = { deleteTarget = entry },
                        onActionDetails = { detailsTarget = entry },
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
            ) {
                items(filtered, key = { it.name + it.isDirectory }) { entry ->
                    FileListRow(
                        entry = entry,
                        cardBg = acrylic.cardBackground,
                        onOpen = {
                            handleOpenEntry(
                                entry = entry,
                                safTreeUri = safTreeUri,
                                onEnterLocalDir = { currentDir = it },
                                onEnterSafDir = { id, name ->
                                    safStack = safStack + (id to name)
                                    safCurrentDocId = id
                                },
                                onOpenImageFile = onOpenImageFile,
                                onToast = onToast,
                            )
                        },
                        onActionCopy = { entry.localFile?.let { clipboard = ClipboardFile(it, false); onToast("Copied ${it.name}") } },
                        onActionCut = { entry.localFile?.let { clipboard = ClipboardFile(it, true); onToast("Ready to move ${it.name}") } },
                        onActionRename = { renameTarget = entry; renameText = entry.name },
                        onActionDelete = { deleteTarget = entry },
                        onActionDetails = { detailsTarget = entry },
                    )
                }
            }
        }
    }

    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("Create New Folder") },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    label = { Text("Folder name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(onClick = {
                    val safeName = newFolderName.trim().replace('/', '_')
                    if (safeName.isNotEmpty()) {
                        val ok = File(currentDir, safeName).mkdir()
                        if (ok) {
                            onToast("Created folder $safeName")
                            refreshTick++
                        } else onToast("Folder already exists or invalid")
                    }
                    showNewFolderDialog = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") } },
        )
    }

    val rTarget = renameTarget
    if (rTarget != null) {
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(onClick = {
                    val clean = renameText.trim().replace('/', '_')
                    val ok = when {
                        rTarget.localFile != null && clean.isNotEmpty() -> {
                            rTarget.localFile.renameTo(File(rTarget.localFile.parentFile, clean))
                        }
                        rTarget.safUri != null && clean.isNotEmpty() -> runCatching {
                            DocumentsContract.renameDocument(context.contentResolver, rTarget.safUri, clean) != null
                        }.getOrDefault(false)
                        else -> false
                    }
                    onToast(if (ok) "Renamed to $clean" else "Rename failed")
                    refreshTick++
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } },
        )
    }

    val dTarget = deleteTarget
    if (dTarget != null) {
        val isLocal = dTarget.localFile != null
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(if (isLocal) "Move to Recycle Bin?" else "Confirm Delete") },
            text = {
                Text(
                    if (isLocal) "Move \"${dTarget.name}\" to LT Recycle Bin? You can restore it anytime."
                    else "Permanently delete \"${dTarget.name}\"?"
                )
            },
            confirmButton = {
                Button(onClick = {
                    val ok = when {
                        dTarget.localFile != null -> com.example.modules.RecycleBinStore.moveToBin(context, dTarget.localFile)
                        dTarget.safUri != null -> runCatching {
                            DocumentsContract.deleteDocument(context.contentResolver, dTarget.safUri)
                        }.getOrDefault(false)
                        else -> false
                    }
                    onToast(if (ok) (if (isLocal) "Moved ${dTarget.name} to Recycle Bin" else "Deleted ${dTarget.name}") else "Could not delete item")
                    refreshTick++
                    deleteTarget = null
                }) { Text(if (isLocal) "Move to Bin" else "Delete") }
            },
            dismissButton = {
                Row {
                    if (isLocal) {
                        TextButton(onClick = {
                            val ok = dTarget.localFile?.deleteRecursively() == true
                            onToast(if (ok) "Deleted ${dTarget.name} permanently" else "Could not delete item")
                            refreshTick++
                            deleteTarget = null
                        }) { Text("Delete Forever") }
                    }
                    TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
                }
            },
        )
    }

    val info = detailsTarget
    if (info != null) {
        val dateStr = SimpleDateFormat("MMM d, yyyy h:mm a", Locale.getDefault()).format(Date(info.lastModified))
        AlertDialog(
            onDismissRequest = { detailsTarget = null },
            title = { Text("File Details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Name: ${info.name}", style = MaterialTheme.typography.bodyMedium)
                    Text("Type: ${if (info.isDirectory) "Folder" else info.mimeType.ifBlank { "File" }}", style = MaterialTheme.typography.bodySmall)
                    if (!info.isDirectory) {
                        Text("Size: ${formatBytes(info.sizeBytes)}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("Modified: $dateStr", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { detailsTarget = null }) { Text("Close") } },
        )
    }
}

private fun handleOpenEntry(
    entry: FileEntry,
    safTreeUri: Uri?,
    onEnterLocalDir: (File) -> Unit,
    onEnterSafDir: (String, String) -> Unit,
    onOpenImageFile: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    if (entry.isDirectory) {
        if (entry.localFile != null) {
            onEnterLocalDir(entry.localFile)
        } else if (entry.safUri != null && safTreeUri != null) {
            val childDocId = DocumentsContract.getDocumentId(entry.safUri)
            onEnterSafDir(childDocId, entry.name)
        }
    } else {
        val lower = entry.name.lowercase()
        val isImg = lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp")
        if (isImg && entry.localFile != null) {
            onOpenImageFile(entry.localFile.absolutePath)
        } else if (entry.localFile != null && lower.endsWith(".txt")) {
            val preview = runCatching { entry.localFile.readText().take(80) }.getOrDefault("")
            onToast("${entry.name}: $preview")
        } else {
            onToast("Opened details for ${entry.name}")
        }
    }
}

@Composable
private fun FileListRow(
    entry: FileEntry,
    cardBg: androidx.compose.ui.graphics.Color,
    onOpen: () -> Unit,
    onActionCopy: () -> Unit,
    onActionCut: () -> Unit,
    onActionRename: () -> Unit,
    onActionDelete: () -> Unit,
    onActionDetails: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val isImage = entry.name.lowercase().let {
        it.endsWith(".jpg") || it.endsWith(".png") || it.endsWith(".jpeg") || it.endsWith(".webp")
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = cardBg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clickable { onOpen() },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(54.dp).padding(start = 12.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = when {
                    entry.isDirectory -> Icons.Rounded.Folder
                    isImage -> Icons.Rounded.Image
                    else -> Icons.AutoMirrored.Rounded.InsertDriveFile
                },
                contentDescription = null,
                tint = if (entry.isDirectory) FluentFolderBody else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (entry.isDirectory) "Folder" else formatBytes(entry.sizeBytes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Rounded.MoreVert, "File options", modifier = Modifier.size(18.dp))
                }
                FileActionMenu(
                    expanded = menuOpen,
                    isLocal = entry.localFile != null,
                    onDismiss = { menuOpen = false },
                    onCopy = onActionCopy,
                    onCut = onActionCut,
                    onRename = onActionRename,
                    onDelete = onActionDelete,
                    onDetails = onActionDetails,
                )
            }
        }
    }
}

@Composable
private fun FileGridCard(
    entry: FileEntry,
    onOpen: () -> Unit,
    onActionCopy: () -> Unit,
    onActionCut: () -> Unit,
    onActionRename: () -> Unit,
    onActionDelete: () -> Unit,
    onActionDetails: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    ) {
        Box(modifier = Modifier.padding(10.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = if (entry.isDirectory) Icons.Rounded.Folder else Icons.AutoMirrored.Rounded.InsertDriveFile,
                    contentDescription = null,
                    tint = if (entry.isDirectory) FluentFolderBody else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp),
                )
                Spacer(Modifier.height(6.dp))
                Text(entry.name, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(modifier = Modifier.align(Alignment.TopEnd)) {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Rounded.MoreVert, "Options", modifier = Modifier.size(16.dp))
                }
                FileActionMenu(
                    expanded = menuOpen,
                    isLocal = entry.localFile != null,
                    onDismiss = { menuOpen = false },
                    onCopy = onActionCopy,
                    onCut = onActionCut,
                    onRename = onActionRename,
                    onDelete = onActionDelete,
                    onDetails = onActionDetails,
                )
            }
        }
    }
}

@Composable
private fun FileActionMenu(
    expanded: Boolean,
    isLocal: Boolean,
    onDismiss: () -> Unit,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onDetails: () -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        if (isLocal) {
            DropdownMenuItem(text = { Text("Copy") }, leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) }, onClick = { onDismiss(); onCopy() })
            DropdownMenuItem(text = { Text("Move (Cut)") }, leadingIcon = { Icon(Icons.AutoMirrored.Rounded.DriveFileMove, null) }, onClick = { onDismiss(); onCut() })
        }
        DropdownMenuItem(text = { Text("Rename") }, leadingIcon = { Icon(Icons.Rounded.Edit, null) }, onClick = { onDismiss(); onRename() })
        DropdownMenuItem(text = { Text("Details") }, leadingIcon = { Icon(Icons.Rounded.Info, null) }, onClick = { onDismiss(); onDetails() })
        DropdownMenuItem(text = { Text("Delete") }, leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null) }, onClick = { onDismiss(); onDelete() })
    }
}

private fun loadLocalEntries(dir: File): List<FileEntry> =
    dir.listFiles()?.map { f ->
        FileEntry(
            name = f.name,
            isDirectory = f.isDirectory,
            sizeBytes = if (f.isFile) f.length() else 0L,
            lastModified = f.lastModified(),
            localFile = f,
        )
    } ?: emptyList()

private fun loadSafEntries(context: Context, treeUri: Uri, parentDocId: String): List<FileEntry> = runCatching {
    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
    val projection = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
        DocumentsContract.Document.COLUMN_SIZE,
        DocumentsContract.Document.COLUMN_LAST_MODIFIED,
    )
    val list = mutableListOf<FileEntry>()
    context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
        while (cursor.moveToNext()) {
            val id = cursor.getString(0)
            val name = cursor.getString(1) ?: "Unnamed"
            val mime = cursor.getString(2) ?: ""
            val size = cursor.getLong(3)
            val mod = cursor.getLong(4)
            list.add(
                FileEntry(
                    name = name,
                    isDirectory = mime == DocumentsContract.Document.MIME_TYPE_DIR,
                    sizeBytes = size,
                    lastModified = mod,
                    safUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, id),
                    mimeType = mime,
                )
            )
        }
    }
    list
}.getOrDefault(emptyList())

private fun uniqueFile(target: File): File {
    if (!target.exists()) return target
    val name = target.nameWithoutExtension
    val ext = target.extension.let { if (it.isNotEmpty()) ".$it" else "" }
    var idx = 1
    while (true) {
        val candidate = File(target.parentFile, "$name ($idx)$ext")
        if (!candidate.exists()) return candidate
        idx++
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_073_741_824L -> "%.1f GB".format(bytes / 1_073_741_824f)
    bytes >= 1_048_576L -> "%.1f MB".format(bytes / 1_048_576f)
    bytes >= 1024L -> "${bytes / 1024L} KB"
    else -> "$bytes B"
}
