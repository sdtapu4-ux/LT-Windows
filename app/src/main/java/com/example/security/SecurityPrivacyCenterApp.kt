package com.example.security

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import android.provider.OpenableColumns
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.database.VaultFileEntity
import com.example.datastore.LauncherSettings
import com.example.launcher.AppRepository
import com.example.modules.LtWorkspaceFiles
import com.example.ui.theme.FluentDanger
import com.example.ui.theme.FluentSuccess
import com.example.ui.theme.LocalAcrylicColors
import com.example.windowmanager.WindowType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun SecurityPrivacyCenterApp(
    settings: LauncherSettings,
    vaultFiles: List<VaultFileEntity>,
    onSaveAppLockConfig: (enabled: Boolean, timeoutMin: Int, modules: Set<String>) -> Unit,
    onUpsertVaultFile: (VaultFileEntity) -> Unit,
    onDeleteVaultFile: (String) -> Unit,
    onClearHistory: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val acrylic = LocalAcrylicColors.current
    val scope = rememberCoroutineScope()
    val appRepo = remember(context) { AppRepository(context) }

    var activeTab by remember { mutableStateOf("Dashboard") }
    val tabs = listOf("Dashboard", "App Lock", "Vault", "Privacy", "Report")
    var vaultUnlocked by remember { mutableStateOf(false) }
    var previewTitle by remember { mutableStateOf<String?>(null) }
    var previewBytes by remember { mutableStateOf<ByteArray?>(null) }
    var previewMime by remember { mutableStateOf("") }
    var pendingExportItem by remember { mutableStateOf<VaultFileEntity?>(null) }
    var pendingDeleteItem by remember { mutableStateOf<VaultFileEntity?>(null) }
    var cacheClearedMsg by remember { mutableStateOf<String?>(null) }

    val (bioReady, bioStatus) = remember(context) { VaultCrypto.canAuthenticateStatus(context) }
    val hasKey = remember(vaultFiles.size) { VaultCrypto.hasKeyInKeystore() }

    val cameraGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else true

    val addVaultLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val (displayName, mime, bytes) = withContext(Dispatchers.IO) {
                    var name = "vault_file_${System.currentTimeMillis()}"
                    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) name = c.getString(0) ?: name
                    }
                    val m = context.contentResolver.getType(uri) ?: "application/octet-stream"
                    val b = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                    Triple(name, m, b)
                }
                if (bytes.size > 25 * 1024 * 1024) {
                    onToast("Vault supports files up to 25 MB on low-RAM devices.")
                    return@launch
                }
                val id = UUID.randomUUID().toString()
                val encName = "$id.enc"
                val ivB64 = withContext(Dispatchers.IO) {
                    val dest = File(VaultCrypto.vaultDir(context), encName)
                    VaultCrypto.encryptToFile(bytes, dest)
                }
                val cat = when {
                    mime.startsWith("image/") -> "IMAGE"
                    mime.contains("pdf") || mime.startsWith("text/") -> "DOCUMENT"
                    else -> "FILE"
                }
                onUpsertVaultFile(VaultFileEntity(id, displayName, mime, cat, encName, bytes.size.toLong(), ivB64))
                onToast("Encrypted & stored \"$displayName\"")
            }.onFailure { onToast("Encryption failed: ${it.localizedMessage ?: "error"}") }
        }
    }

    val exportVaultLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        val item = pendingExportItem
        pendingExportItem = null
        if (uri == null || item == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val plain = withContext(Dispatchers.IO) {
                    VaultCrypto.decryptFromFile(File(VaultCrypto.vaultDir(context), item.encryptedFileName), item.ivBase64)
                }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(plain) }
                }
                onToast("Exported \"${item.displayName}\"")
            }.onFailure { onToast("Export failed: ${it.localizedMessage ?: "error"}") }
        }
    }

    val reportText = remember(settings, vaultFiles, bioStatus, cameraGranted, micGranted, notifGranted) {
        val now = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        buildString {
            appendLine("LT Windows 11 Launcher — Security & Privacy Report")
            appendLine("Developer: LT Tapu Sutradhar")
            appendLine("Generated: $now")
            appendLine("App Version: ${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE})")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Security Patch: ${Build.VERSION.SECURITY_PATCH}")
            appendLine("Biometric / Device Credential: $bioStatus")
            appendLine("")
            appendLine("Permissions:")
            appendLine("- Camera: ${if (cameraGranted) "Granted" else "Denied"}")
            appendLine("- Microphone: ${if (micGranted) "Granted" else "Denied"}")
            appendLine("- Notifications: ${if (notifGranted) "Granted" else "Denied"}")
            appendLine("- Broad Storage: Not requested (SAF zero-permission model)")
            appendLine("")
            appendLine("Security Configuration:")
            appendLine("- Launcher App Lock: ${if (settings.appLockEnabled) "Enabled (${settings.protectedModules.size} module(s), ${settings.appLockTimeoutMinutes}m timeout)" else "Disabled"}")
            appendLine("- AndroidKeyStore AES-256-GCM Key Present: $hasKey")
            appendLine("- Encrypted Vault Files: ${vaultFiles.size}")
            appendLine("- Note: Launcher-level App Lock protects built-in LT modules only.")
        }
    }

    val exportReportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(reportText.toByteArray(Charsets.UTF_8)) }
                onToast("Security report exported as TXT")
            }.onFailure { onToast("Export failed") }
        }
    }

    Column(modifier = modifier.fillMaxSize().padding(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            tabs.forEach { tab ->
                FilterChip(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    label = { Text(tab) },
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        when (activeTab) {
            "Dashboard" -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = FluentSuccess.copy(alpha = 0.14f)),
                        border = BorderStroke(1.dp, acrylic.panelBorder),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Security, contentDescription = "Security status", tint = FluentSuccess, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Local-First Security Active", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Android ${Build.VERSION.RELEASE} • Patch ${Build.VERSION.SECURITY_PATCH}", style = MaterialTheme.typography.bodySmall)
                                Text("App v${BuildConfig.VERSION_NAME} • $bioStatus", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                item {
                    SecurityStatusRow("Device Auth / Biometrics", if (bioReady) "Available" else "Not configured", bioReady)
                }
                item {
                    SecurityStatusRow("Launcher App Lock", if (settings.appLockEnabled) "Enabled (${settings.protectedModules.size} modules)" else "Off", settings.appLockEnabled)
                }
                item {
                    SecurityStatusRow("AES-256-GCM Vault", "${vaultFiles.size} file(s) • Keystore: ${if (hasKey) "Ready" else "Not created yet"}", hasKey)
                }
                item {
                    SecurityStatusRow("Camera Permission", if (cameraGranted) "Granted" else "Not granted", cameraGranted)
                }
                item {
                    SecurityStatusRow("Microphone Permission", if (micGranted) "Granted" else "Not granted", micGranted)
                }
                item {
                    SecurityStatusRow("Notifications Permission", if (notifGranted) "Granted" else "Not granted", notifGranted)
                }
                item {
                    SecurityStatusRow("Storage Model", "Zero broad permissions (SAF only)", true)
                }
            }

            "App Lock" -> {
                var enabled by remember(settings.appLockEnabled) { mutableStateOf(settings.appLockEnabled) }
                var timeout by remember(settings.appLockTimeoutMinutes) { mutableIntStateOf(settings.appLockTimeoutMinutes) }
                var selected by remember(settings.protectedModules) { mutableStateOf(settings.protectedModules) }
                val lockableModules = remember {
                    listOf(
                        WindowType.CLOUD_STORAGE, WindowType.WRITER, WindowType.NOTEPAD,
                        WindowType.STICKY_NOTES, WindowType.FILE_EXPLORER, WindowType.PDF_READER,
                        WindowType.DAILY_PLANNER, WindowType.AI_DESKTOP, WindowType.LOCAL_SERVER,
                    )
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, acrylic.panelBorder),
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Info, contentDescription = "Disclosure", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Honest note: Launcher-level App Lock protects selected built-in LT modules only. It cannot prevent opening external Android apps from outside the launcher.",
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                    item {
                        Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = acrylic.panelBackground), border = BorderStroke(1.dp, acrylic.panelBorder)) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Enable Built-in App Lock", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                    Switch(
                                        checked = enabled,
                                        onCheckedChange = { want ->
                                            if (bioReady) {
                                                VaultCrypto.promptBiometricAuth(
                                                    context = context,
                                                    title = if (want) "Enable LT App Lock" else "Disable LT App Lock",
                                                    subtitle = "Confirm identity to change lock settings",
                                                    onSuccess = {
                                                        enabled = want
                                                        onSaveAppLockConfig(want, timeout, selected)
                                                        onToast(if (want) "App Lock enabled" else "App Lock disabled")
                                                    },
                                                    onError = { onToast(it) },
                                                )
                                            } else {
                                                enabled = want
                                                onSaveAppLockConfig(want, timeout, selected)
                                                onToast("Saved (enroll device lock/biometric for full prompt protection)")
                                            }
                                        },
                                        modifier = Modifier.testTag("applock_toggle"),
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text("Lock timeout: $timeout min", style = MaterialTheme.typography.labelMedium)
                                Slider(
                                    value = timeout.toFloat(),
                                    onValueChange = { timeout = it.toInt() },
                                    onValueChangeFinished = { onSaveAppLockConfig(enabled, timeout, selected) },
                                    valueRange = 0f..30f,
                                )
                            }
                        }
                    }
                    item { Text("Protected Built-in Modules", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
                    items(lockableModules, key = { it.name }) { wt ->
                        val checked = selected.contains(wt.name)
                        Surface(
                            onClick = {
                                selected = if (checked) selected - wt.name else selected + wt.name
                                onSaveAppLockConfig(enabled, timeout, selected)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = acrylic.panelBackground,
                            border = BorderStroke(1.dp, acrylic.panelBorder),
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = checked, onCheckedChange = {
                                    selected = if (it) selected + wt.name else selected - wt.name
                                    onSaveAppLockConfig(enabled, timeout, selected)
                                })
                                Spacer(Modifier.width(8.dp))
                                Text(wt.title, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            "Vault" -> {
                if (!vaultUnlocked) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = acrylic.panelBackground),
                        border = BorderStroke(1.dp, acrylic.panelBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Lock, contentDescription = "Vault Locked", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp))
                            Text("LT Secure Vault Locked", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "AES-256-GCM authenticated encryption backed by Android Keystore. Keys never leave hardware/system keystore, and no bypass recovery exists.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = {
                                    if (bioReady) {
                                        VaultCrypto.promptBiometricAuth(
                                            context = context,
                                            title = "Unlock LT Secure Vault",
                                            subtitle = "Verify identity to decrypt stored files",
                                            onSuccess = { vaultUnlocked = true },
                                            onError = { onToast(it) },
                                        )
                                    } else {
                                        vaultUnlocked = true
                                        onToast("Device has no screen lock enrolled — set one in Android Settings for biometric protection.")
                                    }
                                },
                                modifier = Modifier.height(48.dp).testTag("vault_unlock_btn"),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Rounded.Fingerprint, contentDescription = "Unlock", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (bioReady) "Authenticate & Open" else "Open Vault")
                            }
                        }
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { addVaultLauncher.launch(arrayOf("*/*")) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("vault_add_btn"),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add file", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Encrypt & Add")
                        }
                        OutlinedButton(
                            onClick = { vaultUnlocked = false },
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Rounded.LockOpen, contentDescription = "Lock vault", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Lock")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (vaultFiles.isEmpty()) {
                            item { Text("Vault is empty. Add files, images, or documents to encrypt with AES-256-GCM.", style = MaterialTheme.typography.bodySmall) }
                        }
                        items(vaultFiles, key = { it.id }) { item ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = acrylic.panelBackground,
                                border = BorderStroke(1.dp, acrylic.panelBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.displayName, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${item.category} • ${LtWorkspaceFiles.formatBytes(item.originalSizeBytes)} • AES-GCM", style = MaterialTheme.typography.labelSmall, color = FluentSuccess)
                                    }
                                    IconButton(onClick = {
                                        scope.launch {
                                            runCatching {
                                                val bytes = withContext(Dispatchers.IO) {
                                                    VaultCrypto.decryptFromFile(File(VaultCrypto.vaultDir(context), item.encryptedFileName), item.ivBase64)
                                                }
                                                previewTitle = item.displayName
                                                previewMime = item.mimeType
                                                previewBytes = bytes
                                            }.onFailure { onToast("Unable to decrypt file") }
                                        }
                                    }) { Icon(Icons.Rounded.Visibility, contentDescription = "Preview") }
                                    IconButton(onClick = {
                                        pendingExportItem = item
                                        exportVaultLauncher.launch(item.displayName)
                                    }) { Icon(Icons.Rounded.Download, contentDescription = "Export") }
                                    IconButton(onClick = { pendingDeleteItem = item }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = FluentDanger)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "Privacy" -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = acrylic.panelBackground), border = BorderStroke(1.dp, acrylic.panelBorder)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Privacy Controls", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("LT Launcher stores all notes, tasks, habits, diagrams, and vault files locally on your device. It does not inspect unrelated apps' private permission usage.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = { appRepo.openAppInfo(context.packageName) },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = "App Settings", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open Android App Settings")
                            }
                            OutlinedButton(
                                onClick = {
                                    onClearHistory()
                                    onToast("Cleared launcher activity & timeline history")
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(10.dp),
                            ) { Text("Clear Launcher History") }
                            OutlinedButton(
                                onClick = {
                                    val cleared = runCatching { context.cacheDir.deleteRecursively() }.getOrDefault(false)
                                    cacheClearedMsg = if (cleared) "Temporary launcher cache cleared." else "Cache already clean."
                                    onToast(cacheClearedMsg!!)
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(10.dp),
                            ) { Text("Clear Launcher Cache") }
                            cacheClearedMsg?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = FluentSuccess) }
                        }
                    }
                }
            }

            "Report" -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = acrylic.panelBackground,
                    border = BorderStroke(1.dp, acrylic.panelBorder),
                    modifier = Modifier.fillMaxWidth().weight(1f),
                ) {
                    LazyColumn(contentPadding = PaddingValues(12.dp)) {
                        item { Text(reportText, style = MaterialTheme.typography.bodySmall) }
                    }
                }
                Button(
                    onClick = { exportReportLauncher.launch("LT_Security_Report_${System.currentTimeMillis()}.txt") },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("security_export_report_btn"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = "Export TXT", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export Security Report (TXT)")
                }
            }
        }
    }

    previewBytes?.let { bytes ->
        AlertDialog(
            onDismissRequest = { previewBytes = null },
            title = { Text(previewTitle ?: "Preview") },
            text = {
                if (previewMime.startsWith("image/")) {
                    val bmp = remember(bytes) { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }
                    if (bmp != null) {
                        Image(bitmap = bmp.asImageBitmap(), contentDescription = previewTitle, modifier = Modifier.fillMaxWidth().height(260.dp))
                    } else Text("Unable to decode image.")
                } else if (previewMime.startsWith("text/") || previewMime.contains("json") || previewMime.contains("xml")) {
                    Text(bytes.toString(Charsets.UTF_8).take(2500), style = MaterialTheme.typography.bodySmall)
                } else {
                    Text("Decrypted ${LtWorkspaceFiles.formatBytes(bytes.size.toLong())}. Use Export to open in another app.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { previewBytes = null }) { Text("Close") } },
        )
    }

    pendingDeleteItem?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDeleteItem = null },
            title = { Text("Delete Encrypted File?") },
            text = { Text("Permanently remove \"${item.displayName}\" from the vault? This cannot be undone.") },
            confirmButton = {
                OutlinedButton(onClick = {
                    runCatching { File(VaultCrypto.vaultDir(context), item.encryptedFileName).delete() }
                    onDeleteVaultFile(item.id)
                    pendingDeleteItem = null
                    onToast("Deleted from vault")
                }) { Text("Delete", color = FluentDanger) }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteItem = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun SecurityStatusRow(label: String, value: String, ok: Boolean) {
    val acrylic = LocalAcrylicColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = acrylic.panelBackground,
        border = BorderStroke(1.dp, acrylic.panelBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                contentDescription = label,
                tint = if (ok) FluentSuccess else MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
