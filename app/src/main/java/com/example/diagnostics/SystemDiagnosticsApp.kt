package com.example.diagnostics

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.webkit.WebView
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.database.DiagnosticReportEntity
import com.example.launcher.SystemStatusHelper
import com.example.modules.LtWorkspaceFiles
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

private data class CheckResult(
    val name: String,
    val passed: Boolean,
    val detail: String,
)

@Composable
fun SystemDiagnosticsApp(
    reports: List<DiagnosticReportEntity>,
    workspaceCount: Int,
    officeDocCount: Int,
    openWindowCount: Int,
    activeWorkspaceName: String,
    onSaveReport: (summary: String, reportText: String, passed: Int, total: Int) -> Unit,
    onClearReports: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val acrylic = LocalAcrylicColors.current
    val scope = rememberCoroutineScope()
    val statusHelper = remember(context) { SystemStatusHelper(context) }

    var isRunning by remember { mutableStateOf(false) }
    var lastChecks by remember { mutableStateOf<List<CheckResult>>(emptyList()) }
    var latestReportText by remember { mutableStateOf("") }
    var statusNotice by remember { mutableStateOf("Run checks to verify launcher storage, Room DB, WebView & device health.") }
    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null && latestReportText.isNotBlank()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(latestReportText.toByteArray(Charsets.UTF_8)) }
                statusNotice = "Diagnostic report exported successfully."
            }.onFailure { statusNotice = "Export failed: ${it.localizedMessage ?: "error"}" }
        }
    }

    fun runDiagnostics() {
        isRunning = true
        statusNotice = "Running real diagnostic checks..."
        scope.launch {
            val checks = withContext(Dispatchers.IO) {
                val hw = statusHelper.readHardwareSummary()
                val sys = statusHelper.readStatus()

                val wsDir = LtWorkspaceFiles.rootDir(context)
                val wallpaperDir = File(context.filesDir, "wallpapers")
                val roomOk = workspaceCount >= 0 && officeDocCount >= 0
                val storageOk = hw.freeStorageGb > 0.05f && wsDir.exists() && wsDir.canWrite()
                val wallpaperOk = wallpaperDir.exists() || wallpaperDir.mkdirs()
                val prefsOk = activeWorkspaceName.isNotBlank()
                val webViewPkg = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        WebView.getCurrentWebViewPackage()?.packageName
                    } else "legacy"
                }.getOrNull()
                val webViewOk = !webViewPkg.isNullOrBlank()
                val ramOk = hw.availableRamMb > 100L
                val batteryOk = sys.batteryHealth != "Dead" && sys.batteryHealth != "Overheat"

                listOf(
                    CheckResult("Room Database Layer", roomOk, "Workspaces: $workspaceCount • Office docs: $officeDocCount"),
                    CheckResult("DataStore Preferences", prefsOk, "Active workspace: $activeWorkspaceName"),
                    CheckResult("Workspace Directory", storageOk, "${wsDir.absolutePath} • %.1f GB free".format(hw.freeStorageGb)),
                    CheckResult("Wallpaper Cache", wallpaperOk, wallpaperDir.absolutePath),
                    CheckResult("System WebView Engine", webViewOk, "Package: ${webViewPkg ?: "Unavailable"}"),
                    CheckResult("Memory Headroom", ramOk, "${hw.availableRamMb} MB available / ${hw.totalRamMb} MB total"),
                    CheckResult("Battery Health", batteryOk, "${sys.batteryPercent}% • ${sys.batteryHealth} • ${sys.batteryTempCelsius}°C"),
                )
            }
            val passed = checks.count { it.passed }
            val total = checks.size
            val hw = statusHelper.readHardwareSummary()
            val reportText = buildString {
                appendLine("LT Windows 11 Launcher — Diagnostic Report")
                appendLine("Developer: LT Tapu Sutradhar")
                appendLine("Generated: ${dateFmt.format(Date())}")
                appendLine("App Package: ${context.packageName} (v${BuildConfig.VERSION_NAME} / ${BuildConfig.VERSION_CODE})")
                appendLine("Device: ${hw.manufacturer} ${hw.model}")
                appendLine("Android: ${hw.androidVersion} (API ${hw.apiLevel}) • ${hw.cpuAbi}")
                appendLine("Display: ${hw.screenResolution} @ ${hw.screenDensityDpi} dpi")
                appendLine("Open Windows: $openWindowCount")
                appendLine("Score: $passed / $total checks passed")
                appendLine("")
                checks.forEach { c ->
                    appendLine("[${if (c.passed) "PASS" else "WARN"}] ${c.name}: ${c.detail}")
                }
            }
            lastChecks = checks
            latestReportText = reportText
            onSaveReport("$passed/$total checks passed on ${hw.model}", reportText, passed, total)
            statusNotice = "Completed: $passed / $total checks passed."
            isRunning = false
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
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                border = BorderStroke(1.dp, acrylic.panelBorder),
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.HealthAndSafety, contentDescription = "Diagnostics", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("LT System Diagnostics", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(statusNotice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { runDiagnostics() },
                    enabled = !isRunning,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("diagnostics_run_btn"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    if (isRunning) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Run checks", modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(if (isRunning) "Running..." else "Run Checks")
                }
                OutlinedButton(
                    onClick = {
                        if (latestReportText.isNotBlank()) {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("LT Diagnostics", latestReportText))
                            statusNotice = "Report copied to clipboard."
                        }
                    },
                    enabled = latestReportText.isNotBlank(),
                    modifier = Modifier.height(48.dp).testTag("diagnostics_copy_btn"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy report", modifier = Modifier.size(18.dp))
                }
                OutlinedButton(
                    onClick = { exportLauncher.launch("LT_Diagnostics_${System.currentTimeMillis()}.txt") },
                    enabled = latestReportText.isNotBlank(),
                    modifier = Modifier.height(48.dp).testTag("diagnostics_export_btn"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = "Export TXT", modifier = Modifier.size(18.dp))
                }
            }
        }

        if (lastChecks.isNotEmpty()) {
            item {
                Text("Latest Check Results", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            items(lastChecks, key = { it.name }) { check ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = acrylic.panelBackground,
                    border = BorderStroke(1.dp, acrylic.panelBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (check.passed) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = if (check.passed) "Passed" else "Warning",
                            tint = if (check.passed) FluentSuccess else FluentDanger,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(check.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(check.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Saved Reports (${reports.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                if (reports.isNotEmpty()) {
                    IconButton(onClick = onClearReports, modifier = Modifier.testTag("diagnostics_clear_btn")) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear history", tint = FluentDanger)
                    }
                }
            }
        }

        if (reports.isEmpty()) {
            item {
                Text("No saved diagnostic reports yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(reports, key = { it.id }) { report ->
                Surface(
                    onClick = {
                        latestReportText = report.reportText
                        statusNotice = "Loaded report from ${dateFmt.format(Date(report.timestampMillis))} — ready to copy or export."
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = acrylic.panelBackground,
                    border = BorderStroke(1.dp, acrylic.panelBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(report.summary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(dateFmt.format(Date(report.timestampMillis)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            "${report.passedChecks}/${report.totalChecks}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (report.passedChecks == report.totalChecks) FluentSuccess else FluentDanger,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
