package com.example.modules

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Composable
fun ZipManagerApp(
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val root = remember(context) { LtWorkspaceFiles.rootDir(context) }
    val archivesDir = remember(context) { LtWorkspaceFiles.archivesDir(context) }
    var tab by remember { mutableStateOf("Create") }
    var archiveName by remember { mutableStateOf("lt_archive_${System.currentTimeMillis() % 10000}") }
    var refreshTick by remember { mutableIntStateOf(0) }
    val selectedPaths = remember { mutableStateListOf<String>() }

    var inspectedLabel by remember { mutableStateOf<String?>(null) }
    var inspectedEntries by remember { mutableStateOf<List<String>>(emptyList()) }
    var inspectedUri by remember { mutableStateOf<Uri?>(null) }
    var inspectedFile by remember { mutableStateOf<File?>(null) }

    val allFiles = remember(refreshTick) {
        root.walkTopDown().filter { it.isFile && !it.absolutePath.endsWith(".zip", ignoreCase = true) }.toList()
    }
    val localZips = remember(refreshTick) {
        root.walkTopDown().filter { it.isFile && it.extension.equals("zip", ignoreCase = true) }.toList()
    }

    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val names = context.contentResolver.openInputStream(uri)?.use(::listZipEntries).orEmpty()
                inspectedUri = uri
                inspectedFile = null
                inspectedLabel = uri.lastPathSegment ?: "Selected archive.zip"
                inspectedEntries = names
            }.onFailure { onToast("Invalid ZIP archive") }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp).testTag("zip_manager_app")) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = tab == "Create",
                onClick = { tab = "Create" },
                leadingIcon = { Icon(Icons.Rounded.Archive, null, modifier = Modifier.size(16.dp)) },
                label = { Text("Create ZIP") },
            )
            FilterChip(
                selected = tab == "Extract",
                onClick = { tab = "Extract" },
                leadingIcon = { Icon(Icons.Rounded.Unarchive, null, modifier = Modifier.size(16.dp)) },
                label = { Text("Extract ZIP") },
            )
        }
        Spacer(Modifier.height(10.dp))

        if (tab == "Create") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = archiveName,
                    onValueChange = { archiveName = it.filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '-' } },
                    label = { Text("Archive name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    enabled = selectedPaths.isNotEmpty() && archiveName.isNotBlank(),
                    onClick = {
                        val dest = File(archivesDir, "${archiveName.trim()}.zip")
                        val chosen = selectedPaths.map { File(it) }.filter { it.exists() }
                        runCatching {
                            createZipArchive(root, chosen, dest)
                            selectedPaths.clear()
                            refreshTick++
                            onToast("Created ${dest.name} (${LtWorkspaceFiles.formatBytes(dest.length())})")
                        }.onFailure { onToast("ZIP creation failed: ${it.localizedMessage ?: "error"}") }
                    },
                ) { Text("Zip (${selectedPaths.size})") }
            }
            Spacer(Modifier.height(8.dp))
            Text("Select files from LT Workspace:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (allFiles.isEmpty()) {
                    item {
                        Text("No workspace files yet. Save a note, photo, drawing, or recording first.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                items(allFiles, key = { it.absolutePath }) { file ->
                    val checked = file.absolutePath in selectedPaths
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth().clickable {
                            if (checked) selectedPaths.remove(file.absolutePath) else selectedPaths.add(file.absolutePath)
                        },
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = checked, onCheckedChange = {
                                if (checked) selectedPaths.remove(file.absolutePath) else selectedPaths.add(file.absolutePath)
                            })
                            Icon(Icons.AutoMirrored.Rounded.InsertDriveFile, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(file.relativeTo(root).path, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(LtWorkspaceFiles.formatBytes(file.length()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        } else {
            OutlinedButton(onClick = { zipPicker.launch(arrayOf("application/zip", "application/x-zip-compressed")) }) {
                Icon(Icons.Rounded.FolderZip, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Open ZIP from Device")
            }
            Spacer(Modifier.height(8.dp))
            if (localZips.isNotEmpty()) {
                Text("Workspace Archives:", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(4.dp))
                localZips.forEach { zf ->
                    Surface(
                        onClick = {
                            runCatching {
                                inspectedEntries = FileInputStream(zf).use(::listZipEntries)
                                inspectedFile = zf
                                inspectedUri = null
                                inspectedLabel = zf.name
                            }.onFailure { onToast("Could not read ${zf.name}") }
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.FolderZip, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(zf.name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Text(LtWorkspaceFiles.formatBytes(zf.length()), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            if (inspectedLabel != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Contents (${inspectedEntries.size})", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Button(onClick = {
                        val safeFolder = (inspectedLabel ?: "extracted").substringBeforeLast('.').replace(Regex("[^a-zA-Z0-9_-]"), "_")
                        val outDir = File(archivesDir, "${safeFolder}_extracted").apply { mkdirs() }
                        runCatching {
                            val count = when {
                                inspectedFile != null -> FileInputStream(inspectedFile!!).use { extractZipSafely(it, outDir) }
                                inspectedUri != null -> context.contentResolver.openInputStream(inspectedUri!!)?.use { extractZipSafely(it, outDir) } ?: 0
                                else -> 0
                            }
                            refreshTick++
                            onToast("Extracted $count item(s) to Archives/${outDir.name}")
                        }.onFailure { onToast("Extraction failed: ${it.localizedMessage ?: "error"}") }
                    }) { Text("Extract Here") }
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    items(inspectedEntries) { entryName ->
                        Text("• $entryName", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

private fun createZipArchive(baseDir: File, files: List<File>, outputZip: File) {
    ZipOutputStream(BufferedOutputStream(FileOutputStream(outputZip))).use { zos ->
        val buffer = ByteArray(8192)
        for (file in files) {
            if (!file.isFile) continue
            val entryName = file.relativeToOrSelf(baseDir).path.replace('\\', '/')
            zos.putNextEntry(ZipEntry(entryName))
            BufferedInputStream(FileInputStream(file)).use { bis ->
                var len: Int
                while (bis.read(buffer).also { len = it } > 0) zos.write(buffer, 0, len)
            }
            zos.closeEntry()
        }
    }
}

private fun listZipEntries(input: InputStream): List<String> {
    val names = mutableListOf<String>()
    ZipInputStream(BufferedInputStream(input)).use { zis ->
        var entry = zis.nextEntry
        while (entry != null) {
            names.add(entry.name)
            zis.closeEntry()
            entry = zis.nextEntry
        }
    }
    return names
}

/**
 * Extracts a ZIP archive with strict Zip Slip path-traversal protection.
 */
private fun extractZipSafely(input: InputStream, targetDir: File): Int {
    val canonicalTarget = targetDir.canonicalPath + File.separator
    val buffer = ByteArray(8192)
    var count = 0
    ZipInputStream(BufferedInputStream(input)).use { zis ->
        var entry = zis.nextEntry
        while (entry != null) {
            val destFile = File(targetDir, entry.name)
            if (!destFile.canonicalPath.startsWith(canonicalTarget)) {
                throw SecurityException("Blocked unsafe ZIP path: ${entry.name}")
            }
            if (entry.isDirectory) {
                destFile.mkdirs()
            } else {
                destFile.parentFile?.mkdirs()
                BufferedOutputStream(FileOutputStream(destFile)).use { bos ->
                    var len: Int
                    while (zis.read(buffer).also { len = it } > 0) bos.write(buffer, 0, len)
                }
                count++
            }
            zis.closeEntry()
            entry = zis.nextEntry
        }
    }
    return count
}
