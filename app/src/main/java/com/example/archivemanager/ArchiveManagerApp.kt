package com.example.archivemanager

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.LtPermissionManager
import com.example.core.MediaUtils
import com.example.database.ArchiveHistoryEntity
import com.example.ui.theme.FluentDanger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private data class ArchiveEntryRow(val name: String, val size: Long, val isDir: Boolean, val suspicious: Boolean)

@Composable
fun ArchiveManagerApp(
    history: List<ArchiveHistoryEntity>,
    onInsertHistory: (ArchiveHistoryEntity) -> Unit,
    onClearHistory: () -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf("ARCHIVE") }
    var inspectedEntries by remember { mutableStateOf<List<ArchiveEntryRow>>(emptyList()) }
    var selectedArchiveUri by remember { mutableStateOf<Uri?>(null) }
    var selectedArchiveName by remember { mutableStateOf("") }
    var isWorking by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    val inspectLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = MediaUtils.queryDisplayName(context, uri)
            selectedArchiveUri = uri
            selectedArchiveName = name
            if (!ArchiveSecurity.isFormatSupported(name)) {
                inspectedEntries = emptyList()
                onToast("Format not supported natively (supported: ZIP, GZIP). 7z/RAR require external libraries.")
                return@rememberLauncherForActivityResult
            }
            scope.launch {
                val entries = withContext(Dispatchers.IO) {
                    if (name.lowercase().endsWith(".zip")) {
                        runCatching {
                            val list = mutableListOf<ArchiveEntryRow>()
                            context.contentResolver.openInputStream(uri)?.use { ins ->
                                ZipInputStream(ins).use { zis ->
                                    var e = zis.nextEntry
                                    var c = 0
                                    while (e != null && c < ArchiveSecurity.MAX_ENTRY_COUNT) {
                                        list.add(ArchiveEntryRow(e.name, e.size.coerceAtLeast(0L), e.isDirectory, ArchiveSecurity.isSuspiciousExtension(e.name)))
                                        e = zis.nextEntry
                                        c++
                                    }
                                }
                            }
                            list
                        }.getOrDefault(emptyList())
                    } else {
                        listOf(ArchiveEntryRow(name.removeSuffix(".gz").removeSuffix(".gzip"), 0L, false, false))
                    }
                }
                inspectedEntries = entries
                onToast("Loaded ${entries.size} entry/entries from $name")
            }
        }
    }

    val createZipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            isWorking = true; progress = 0.05f
            scope.launch {
                val outFile = File(MediaUtils.ltRootDir(context, "Archives"), "LT_Archive_${System.currentTimeMillis()}.zip")
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
                            uris.forEachIndexed { idx, uri ->
                                val name = MediaUtils.queryDisplayName(context, uri).replace('/', '_').replace('\\', '_')
                                zos.putNextEntry(ZipEntry(name))
                                context.contentResolver.openInputStream(uri)?.use { ins -> ins.copyTo(zos, 32 * 1024) }
                                zos.closeEntry()
                                progress = (idx + 1).toFloat() / uris.size
                            }
                        }
                        outFile
                    }
                }
                isWorking = false
                res.onSuccess {
                    onInsertHistory(ArchiveHistoryEntity(operation = "CREATE", archiveName = it.name, entryCount = uris.size, sizeBytes = it.length(), status = "SUCCESS", detail = "Created ZIP"))
                    onToast("Created ${it.name} (${MediaUtils.formatBytes(it.length())})")
                }.onFailure {
                    onInsertHistory(ArchiveHistoryEntity(operation = "CREATE", archiveName = outFile.name, status = "FAILED", detail = it.localizedMessage.orEmpty()))
                    onToast("ZIP create failed: ${it.localizedMessage}")
                }
            }
        }
    }

    val gzipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            isWorking = true; progress = 0.5f
            scope.launch {
                val orig = MediaUtils.queryDisplayName(context, uri)
                val outFile = File(MediaUtils.ltRootDir(context, "Archives"), "$orig.gz")
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { ins ->
                            GZIPOutputStream(FileOutputStream(outFile)).use { gz -> ins.copyTo(gz, 32 * 1024) }
                        }
                        outFile
                    }
                }
                isWorking = false
                res.onSuccess {
                    onInsertHistory(ArchiveHistoryEntity(operation = "GZIP", archiveName = it.name, entryCount = 1, sizeBytes = it.length(), status = "SUCCESS", detail = "Compressed with GZIP"))
                    onToast("Compressed ${it.name}")
                }.onFailure { onToast("GZIP failed: ${it.localizedMessage}") }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("LT Archive Manager", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Surface(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f), shape = MaterialTheme.shapes.small) {
            Text(
                "Supports ZIP & GZIP natively with Zip Slip path traversal blocking, extension warnings & 250 MB safety cap. 7z/RAR are not supported natively.",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(8.dp),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = tab == "ARCHIVE", onClick = { tab = "ARCHIVE" }, label = { Text("Manage") })
            FilterChip(selected = tab == "HISTORY", onClick = { tab = "HISTORY" }, label = { Text("History (${history.size})") })
        }

        if (isWorking) LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())

        if (tab == "ARCHIVE") {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = { createZipLauncher.launch(arrayOf("*/*")) }) {
                    Icon(Icons.Rounded.Archive, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Create ZIP", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(onClick = { inspectLauncher.launch(arrayOf("application/zip", "application/gzip", "application/octet-stream", "*/*")) }) {
                    Icon(Icons.Rounded.FolderZip, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Open Archive", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(onClick = { gzipLauncher.launch(arrayOf("*/*")) }) {
                    Text("GZIP", style = MaterialTheme.typography.labelSmall)
                }
            }

            if (selectedArchiveUri != null && ArchiveSecurity.isFormatSupported(selectedArchiveName)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(selectedArchiveName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Button(
                        enabled = !isWorking,
                        onClick = {
                            val uri = selectedArchiveUri ?: return@Button
                            isWorking = true; progress = 0.1f
                            scope.launch {
                                val destDir = File(MediaUtils.ltRootDir(context, "Extracted"), selectedArchiveName.substringBeforeLast('.').replace('/', '_')).apply { mkdirs() }
                                val res = withContext(Dispatchers.IO) {
                                    runCatching {
                                        var count = 0
                                        var totalBytes = 0L
                                        var skippedUnsafe = 0
                                        if (selectedArchiveName.lowercase().endsWith(".zip")) {
                                            context.contentResolver.openInputStream(uri)?.use { ins ->
                                                ZipInputStream(ins).use { zis ->
                                                    var e = zis.nextEntry
                                                    while (e != null && count < ArchiveSecurity.MAX_ENTRY_COUNT) {
                                                        val target = ArchiveSecurity.resolveSafeEntry(destDir, e.name)
                                                        if (target == null) {
                                                            skippedUnsafe++
                                                        } else if (e.isDirectory) {
                                                            target.mkdirs()
                                                        } else {
                                                            target.parentFile?.mkdirs()
                                                            val buf = ByteArray(16 * 1024)
                                                            FileOutputStream(target).use { fos ->
                                                                var n = zis.read(buf)
                                                                while (n > 0) {
                                                                    totalBytes += n
                                                                    if (totalBytes > ArchiveSecurity.MAX_EXTRACTED_BYTES) error("Archive exceeds 250 MB safety extraction limit.")
                                                                    fos.write(buf, 0, n)
                                                                    n = zis.read(buf)
                                                                }
                                                            }
                                                            count++
                                                        }
                                                        e = zis.nextEntry
                                                    }
                                                }
                                            }
                                        } else {
                                            val outFile = ArchiveSecurity.resolveSafeEntry(destDir, selectedArchiveName.removeSuffix(".gz").removeSuffix(".gzip")) ?: error("Unsafe entry name")
                                            context.contentResolver.openInputStream(uri)?.use { ins ->
                                                GZIPInputStream(ins).use { gz ->
                                                    FileOutputStream(outFile).use { fos ->
                                                        totalBytes = gz.copyTo(fos, 32 * 1024)
                                                        count = 1
                                                    }
                                                }
                                            }
                                        }
                                        Triple(count, totalBytes, skippedUnsafe)
                                    }
                                }
                                isWorking = false
                                res.onSuccess { (cnt, sz, skip) ->
                                    onInsertHistory(ArchiveHistoryEntity(operation = "EXTRACT", archiveName = selectedArchiveName, entryCount = cnt, sizeBytes = sz, status = "SUCCESS", detail = "Extracted to ${destDir.name}" + if (skip > 0) " ($skip unsafe blocked)" else ""))
                                    onToast("Extracted $cnt file(s)" + if (skip > 0) ", blocked $skip unsafe path(s)" else "")
                                }.onFailure {
                                    onToast("Extract error: ${it.localizedMessage}")
                                }
                            }
                        },
                    ) {
                        Icon(Icons.Rounded.Unarchive, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Extract Safely", style = MaterialTheme.typography.labelSmall)
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                    items(inspectedEntries) { entry ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(entry.name, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        (if (entry.isDir) "Directory" else MediaUtils.formatBytes(entry.size)) +
                                            if (entry.suspicious) " • ⚠ Executable/script extension" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (entry.suspicious) FluentDanger else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val created = remember(history.size) {
                    MediaUtils.ltRootDir(context, "Archives").listFiles()?.sortedByDescending { it.lastModified() }.orEmpty()
                }
                Text("Created Archives (${created.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    items(created, key = { it.absolutePath }) { f ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(f.name, style = MaterialTheme.typography.bodySmall)
                                    Text(MediaUtils.formatBytes(f.length()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { LtPermissionManager.shareFile(context, f, "application/zip", "Share Archive") }) {
                                    Icon(Icons.Rounded.Share, "Share", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { f.delete(); onToast("Deleted ${f.name}") }) {
                                    Icon(Icons.Rounded.Delete, "Delete", tint = FluentDanger, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                OutlinedButton(enabled = history.isNotEmpty(), onClick = onClearHistory) { Text("Clear History") }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(history, key = { it.id }) { h ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp)) {
                            Text("${h.operation}: ${h.archiveName}", style = MaterialTheme.typography.titleSmall)
                            Text("${h.status} • ${h.entryCount} entries • ${MediaUtils.formatBytes(h.sizeBytes)} • ${h.detail}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
