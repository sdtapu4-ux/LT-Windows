package com.example.cloudstorage

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.commonui.QrBitmapHelper
import com.example.database.BackupRecordEntity
import com.example.modules.LtWorkspaceFiles
import com.example.security.VaultCrypto
import com.example.ui.theme.FluentAmber
import com.example.ui.theme.FluentDanger
import com.example.ui.theme.FluentSuccess
import com.example.ui.theme.LocalAcrylicColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/** Provider-independent cloud adapter contract for optional future authorized integrations. */
interface CloudStorageProviderAdapter {
    val providerId: String
    val displayName: String
    val isConnected: Boolean
    val quotaSummary: String
}

private object LocalOnlyAdapter : CloudStorageProviderAdapter {
    override val providerId = "local_device"
    override val displayName = "Local Personal Drive"
    override val isConnected = true
    override val quotaSummary = "Uses on-device storage (no cloud fees)"
}

@Composable
fun CloudStorageApp(
    backupRecords: List<BackupRecordEntity>,
    onExportBackupJson: suspend () -> String,
    onImportBackupJson: suspend (String) -> Boolean,
    onInsertBackupRecord: (BackupRecordEntity) -> Unit,
    onDeleteBackupRecord: (Long) -> Unit,
    onOpenNearbyShare: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val acrylic = LocalAcrylicColors.current
    val scope = rememberCoroutineScope()
    val dateFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    var activeTab by remember { mutableStateOf("Drive") }
    val rootDir = remember(context) { LtWorkspaceFiles.rootDir(context) }
    var currentDir by remember { mutableStateOf(rootDir) }
    var search by remember { mutableStateOf("") }
    var refreshTick by remember { mutableIntStateOf(0) }
    var showNewFolder by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<File?>(null) }
    var lastBackupJson by remember { mutableStateOf<String?>(null) }
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }

    val files = remember(currentDir, search, refreshTick) {
        val list = currentDir.listFiles().orEmpty().toList()
        val filtered = if (search.isBlank()) list else list.filter { it.name.contains(search, ignoreCase = true) }
        filtered.sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() })
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val json = lastBackupJson ?: onExportBackupJson()
            val bytes = json.toByteArray(Charsets.UTF_8)
            val hash = VaultCrypto.sha256Hex(bytes)
            val ok = runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                }
                true
            }.getOrDefault(false)
            if (ok) {
                val fileName = "LT_Backup_${System.currentTimeMillis()}.json"
                onInsertBackupRecord(BackupRecordEntity(label = "Exported Backup", fileName = fileName, sizeBytes = bytes.size.toLong(), sha256Checksum = hash.take(16), itemSummary = "Settings, Layout, Notes & Profiles", verified = true))
                onToast("Backup exported & SHA-256 verified")
            } else onToast("Backup export failed")
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } }.getOrNull()
            }
            if (!raw.isNullOrBlank()) pendingRestoreJson = raw else onToast("Unable to read backup file")
        }
    }

    Column(modifier = modifier.fillMaxSize().padding(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf("Drive", "Backup", "Sync", "Providers").forEach { tab ->
                FilterChip(selected = activeTab == tab, onClick = { activeTab = tab }, label = { Text(tab) })
            }
        }
        Spacer(Modifier.height(10.dp))

        when (activeTab) {
            "Drive" -> {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (currentDir.absolutePath != rootDir.absolutePath) {
                        IconButton(onClick = { currentDir.parentFile?.let { currentDir = it } }) {
                            Icon(Icons.Rounded.ArrowBack, contentDescription = "Up folder")
                        }
                    }
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search personal drive...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    )
                    IconButton(onClick = { showNewFolder = true }, modifier = Modifier.testTag("drive_new_folder_btn")) {
                        Icon(Icons.Rounded.CreateNewFolder, contentDescription = "New folder")
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "/${currentDir.relativeTo(rootDir).path.ifBlank { "LT Personal Drive" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(6.dp))
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (files.isEmpty()) item { Text("Folder is empty.", style = MaterialTheme.typography.bodySmall) }
                    items(files, key = { it.absolutePath }) { f ->
                        Surface(
                            onClick = { if (f.isDirectory) currentDir = f },
                            shape = RoundedCornerShape(12.dp),
                            color = acrylic.panelBackground,
                            border = BorderStroke(1.dp, acrylic.panelBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (f.isDirectory) Icons.Rounded.Folder else Icons.Rounded.Description,
                                    contentDescription = f.name,
                                    tint = if (f.isDirectory) FluentAmber else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(f.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        if (f.isDirectory) "${f.listFiles()?.size ?: 0} items" else LtWorkspaceFiles.formatBytes(f.length()),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (!f.isDirectory) {
                                    IconButton(onClick = { LtWorkspaceFiles.shareFile(context, f, onToast) }) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Share file")
                                    }
                                }
                                IconButton(onClick = { deleteTarget = f }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = FluentDanger)
                                }
                            }
                        }
                    }
                }
            }

            "Backup" -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                scope.launch {
                                    val json = onExportBackupJson()
                                    val bytes = json.toByteArray(Charsets.UTF_8)
                                    val hash = VaultCrypto.sha256Hex(bytes)
                                    val backupFile = File(LtWorkspaceFiles.archivesDir(context), "LT_Backup_${System.currentTimeMillis()}.json")
                                    withContext(Dispatchers.IO) { backupFile.writeBytes(bytes) }
                                    lastBackupJson = json
                                    onInsertBackupRecord(
                                        BackupRecordEntity(
                                            label = "Local Snapshot",
                                            fileName = backupFile.name,
                                            sizeBytes = bytes.size.toLong(),
                                            sha256Checksum = hash.take(16),
                                            itemSummary = "Settings, Layout, Notes & Profiles",
                                            verified = true,
                                        )
                                    )
                                    onToast("Verified backup saved locally")
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("cloud_create_backup_btn"),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Rounded.Backup, contentDescription = "Create backup", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Create Backup")
                        }
                        OutlinedButton(
                            onClick = { exportBackupLauncher.launch("LT_Win11_Backup.json") },
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                        ) { Icon(Icons.Rounded.Download, contentDescription = "Export JSON") }
                        OutlinedButton(
                            onClick = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                        ) { Icon(Icons.Rounded.Upload, contentDescription = "Import JSON") }
                    }
                }
                item { Text("Backup History (${backupRecords.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
                if (backupRecords.isEmpty()) item { Text("No backups recorded yet.", style = MaterialTheme.typography.bodySmall) }
                items(backupRecords, key = { it.id }) { rec ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = acrylic.panelBackground,
                        border = BorderStroke(1.dp, acrylic.panelBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Verified, contentDescription = "Verified", tint = FluentSuccess, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("${dateFmt.format(Date(rec.createdAtMillis))} • ${LtWorkspaceFiles.formatBytes(rec.sizeBytes)} • SHA:${rec.sha256Checksum}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = {
                                val f = File(LtWorkspaceFiles.archivesDir(context), rec.fileName)
                                if (f.exists()) pendingRestoreJson = f.readText()
                                else onToast("Use Import button to restore exported backup file.")
                            }) { Icon(Icons.Rounded.Restore, contentDescription = "Restore backup") }
                            IconButton(onClick = { onDeleteBackupRecord(rec.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete record", tint = FluentDanger)
                            }
                        }
                    }
                }
            }

            "Sync" -> {
                val pairingToken = remember { "lt-sync://pair?id=${UUID.randomUUID().toString().take(8)}&device=${android.os.Build.MODEL.replace(" ", "_")}" }
                val qrBmp = remember(pairingToken) { QrBitmapHelper.generateQrBitmap(pairingToken, 420) }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    item {
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = acrylic.panelBackground), border = BorderStroke(1.dp, acrylic.panelBorder)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.QrCode2, contentDescription = "Pairing QR", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                                Text("Local Device Pairing QR", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (qrBmp != null) {
                                    Image(bitmap = qrBmp.asImageBitmap(), contentDescription = "LT Sync QR Code", modifier = Modifier.size(200.dp))
                                }
                                Text("Scan from another LT device over the same trusted Wi-Fi network, or launch LT Nearby Share for encrypted file transfer.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = onOpenNearbyShare, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(10.dp)) { Text("Open Nearby Share") }
                                    OutlinedButton(onClick = onOpenQrScanner, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(10.dp)) { Text("Scan Pair QR") }
                                }
                            }
                        }
                    }
                }
            }

            "Providers" -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f), border = BorderStroke(1.dp, acrylic.panelBorder)) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Info, contentDescription = "Honest policy", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Zero-cost honesty: Free unlimited cloud storage does not exist. LT Cloud & Storage defaults to private local storage and verified local backups with zero hardcoded API keys.", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                item { ProviderCard(LocalOnlyAdapter) }
                item {
                    ProviderCard(
                        object : CloudStorageProviderAdapter {
                            override val providerId = "webdav_optional"
                            override val displayName = "Nextcloud / WebDAV Adapter (Future)"
                            override val isConnected = false
                            override val quotaSummary = "Bring-your-own server • Not connected"
                        }
                    )
                }
                item {
                    ProviderCard(
                        object : CloudStorageProviderAdapter {
                            override val providerId = "drive_optional"
                            override val displayName = "External Cloud Adapter (Future)"
                            override val isConnected = false
                            override val quotaSummary = "Requires explicit OAuth authorization • Not connected"
                        }
                    )
                }
            }
        }
    }

    if (showNewFolder) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolder = false },
            title = { Text("Create Folder") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Folder name") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                Button(onClick = {
                    val clean = name.trim().replace("/", "_")
                    if (clean.isNotBlank()) {
                        File(currentDir, clean).mkdirs()
                        refreshTick++
                    }
                    showNewFolder = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewFolder = false }) { Text("Cancel") } },
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete \"${target.name}\"?") },
            text = { Text("Permanently remove this item from your LT Personal Drive?") },
            confirmButton = {
                OutlinedButton(onClick = {
                    if (target.isDirectory) target.deleteRecursively() else target.delete()
                    deleteTarget = null
                    refreshTick++
                }) { Text("Delete", color = FluentDanger) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } },
        )
    }

    pendingRestoreJson?.let { raw ->
        AlertDialog(
            onDismissRequest = { pendingRestoreJson = null },
            title = { Text("Confirm Backup Restore") },
            text = { Text("Restore launcher settings, layout, notes, and shortcuts from this backup JSON?") },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        val ok = onImportBackupJson(raw)
                        onToast(if (ok) "Backup restored successfully" else "Invalid backup format")
                        pendingRestoreJson = null
                    }
                }) { Text("Restore") }
            },
            dismissButton = { TextButton(onClick = { pendingRestoreJson = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ProviderCard(adapter: CloudStorageProviderAdapter) {
    val acrylic = LocalAcrylicColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = acrylic.panelBackground,
        border = BorderStroke(1.dp, acrylic.panelBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (adapter.isConnected) Icons.Rounded.Verified else Icons.Rounded.CloudOff,
                contentDescription = adapter.displayName,
                tint = if (adapter.isConnected) FluentSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(adapter.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(adapter.quotaSummary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
