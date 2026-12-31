package com.example.modules

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.commonui.SettingsSectionCard
import kotlinx.coroutines.launch

@Composable
fun BackupRestoreApp(
    onExportJson: suspend () -> String,
    onImportJson: suspend (String) -> Boolean,
    onResetDefaults: () -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var lastStatus by remember { mutableStateOf("Ready to export or restore launcher settings locally.") }
    var confirmReset by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = onExportJson()
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                        ?: error("Could not open destination file")
                    lastStatus = "Backup exported successfully (${LtWorkspaceFiles.formatBytes(json.length.toLong())})."
                    onToast("Backup exported")
                }.onFailure {
                    lastStatus = "Export failed: ${it.localizedMessage ?: "error"}"
                    onToast("Export failed")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Could not read file")
                    val ok = onImportJson(raw)
                    if (ok) {
                        lastStatus = "Settings, shortcuts, notes, reminders & browser bookmarks restored."
                        onToast("Backup restored successfully")
                    } else {
                        lastStatus = "Invalid backup file. Choose an LT Windows 11 Launcher JSON export."
                        onToast("Invalid backup file")
                    }
                }.onFailure {
                    lastStatus = "Restore failed: ${it.localizedMessage ?: "error"}"
                    onToast("Restore failed")
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("backup_restore_app"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SettingsSectionCard(title = "Export Launcher Backup") {
                Text(
                    "Saves theme, accent color, taskbar layout, Start Menu pins, desktop shortcuts, notes, calendar events, virtual desktops, and LT Browser bookmarks into a portable JSON file.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { exportLauncher.launch("lt_win11_launcher_backup.json") },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.Upload, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Export Settings JSON")
                }
            }
        }

        item {
            SettingsSectionCard(title = "Restore from Backup") {
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Import Settings JSON")
                }
                Spacer(Modifier.height(8.dp))
                Text(lastStatus, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }

        item {
            SettingsSectionCard(title = "Factory Reset") {
                Text("Reset all launcher preferences back to default settings.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { confirmReset = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.RestartAlt, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Reset Launcher Defaults")
                }
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset All Launcher Settings?") },
            text = { Text("This clears customized preferences, pins, and desktop layout. Export a backup first if needed.") },
            confirmButton = {
                Button(onClick = {
                    onResetDefaults()
                    lastStatus = "Launcher reset to defaults."
                    confirmReset = false
                }) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
        )
    }
}
